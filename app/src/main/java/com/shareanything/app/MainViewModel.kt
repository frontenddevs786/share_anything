package com.shareanything.app

import android.app.Application
import android.net.Uri
import android.os.Build
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.setValue
import androidx.lifecycle.AndroidViewModel
import androidx.lifecycle.viewModelScope
import com.shareanything.app.data.ApiClient
import com.shareanything.app.data.AdminPrefs
import com.shareanything.app.data.ApiException
import com.shareanything.app.data.FileMetadata
import com.shareanything.app.data.SharedFile
import com.shareanything.app.util.Downloader
import com.shareanything.app.util.FileUtils
import com.shareanything.app.util.Format
import com.shareanything.app.util.PickedFile
import kotlinx.coroutines.CancellationException
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.Job
import kotlinx.coroutines.delay
import kotlinx.coroutines.launch
import kotlinx.coroutines.withContext
import java.io.File
import java.io.IOException

enum class Tab { Upload, Files, Admin }

enum class ToastType { Success, Error, Warning, Info }

data class ToastMessage(val id: Long, val type: ToastType, val text: String)

enum class UploadPhase { Idle, Compressing, Uploading }

/** A password protected file that was unlocked and is ready to download (the website's ModelForm). */
data class UnlockedFile(val name: String, val downloadUrl: String)

/** Which action a password prompt is for. */
enum class PromptKind { Unlock, Delete }

data class PasswordPrompt(val kind: PromptKind, val file: SharedFile)

/** A confirmed-pending "delete many" request from the admin tab. */
data class AdminBulkRequest(val files: List<SharedFile>, val label: String)

class MainViewModel(app: Application) : AndroidViewModel(app) {

    private val api = ApiClient()
    private val adminPrefs = AdminPrefs(app)
    private val resolver get() = getApplication<Application>().contentResolver

    // ------------------------------------------------------------------ shell

    var tab by mutableStateOf(Tab.Upload)
        private set

    var toast by mutableStateOf<ToastMessage?>(null)
        private set
    private var toastCounter = 0L

    fun showToast(type: ToastType, text: String) {
        toast = ToastMessage(++toastCounter, type, text)
    }

    fun dismissToast(id: Long) {
        if (toast?.id == id) toast = null
    }

    fun selectTab(newTab: Tab) {
        tab = newTab
        // the admin area locks again as soon as you leave it
        if (newTab != Tab.Admin) lockAdmin()
        if (newTab == Tab.Upload) loadFiles(redirectIfFull = true)
    }

    // ------------------------------------------------------------ files list

    var files by mutableStateOf<List<SharedFile>>(emptyList())
        private set
    var filesLoading by mutableStateOf(true)
        private set
    var refreshing by mutableStateOf(false)
        private set
    var storageFull by mutableStateOf(false)
        private set

    var passwordPrompt by mutableStateOf<PasswordPrompt?>(null)
        private set
    var unlocked by mutableStateOf<UnlockedFile?>(null)
        private set

    /**
     * Fetches /all-files. Like the website this (a) blocks uploads when storage is >= 9.5 GB and
     * sends the user to the files list, and (b) deletes files older than 7 days.
     */
    fun loadFiles(redirectIfFull: Boolean = false, userInitiated: Boolean = false) {
        viewModelScope.launch {
            if (userInitiated) refreshing = true
            try {
                val list = api.fetchAllFiles()
                files = list
                storageFull = Format.isStorageFull(list.map { it.size })
                if (userInitiated) showToast(ToastType.Success, "All file (s) are fetched successfully.")
                if (storageFull && redirectIfFull) {
                    showToast(ToastType.Info, Format.STORAGE_FULL_MESSAGE)
                    tab = Tab.Files
                }
                removeExpired(list)
            } catch (e: CancellationException) {
                throw e
            } catch (e: Exception) {
                showToast(ToastType.Error, e.message ?: "Unable to fetch the files.")
            } finally {
                filesLoading = false
                refreshing = false
            }
        }
    }

    private fun storageKeyOf(file: SharedFile) =
        file.storageKey ?: Format.keyFromDownloadUrl(file.downloadUrl, file.name)

    /** Files auto-delete after 7 days (autoDeleteFiles in files/page.js). */
    private suspend fun removeExpired(list: List<SharedFile>) {
        val expired = list.filter { Format.isExpired(it.createdAt) }
        if (expired.isEmpty()) return
        var anyDeleted = false
        for (file in expired) {
            val ok = runCatching { api.autoDelete(file.id, file.name) }.getOrDefault(false)
            if (ok) {
                anyDeleted = true
                runCatching { api.deleteStorageObject(storageKeyOf(file), file.name) }
            }
        }
        if (anyDeleted) {
            runCatching { api.fetchAllFiles() }.getOrNull()?.let {
                files = it
                storageFull = Format.isStorageFull(it.map { f -> f.size })
            }
        }
    }

    // ---------------------------------------------------- unlock / delete

    fun askPassword(kind: PromptKind, file: SharedFile) {
        passwordPrompt = PasswordPrompt(kind, file)
    }

    fun dismissPasswordPrompt() {
        passwordPrompt = null
    }

    fun submitPassword(password: String) {
        val prompt = passwordPrompt ?: return
        passwordPrompt = null
        when (prompt.kind) {
            PromptKind.Unlock -> unlock(prompt.file, password)
            PromptKind.Delete -> delete(prompt.file, password)
        }
    }

    private fun unlock(file: SharedFile, password: String) {
        if (password.isEmpty()) {
            showToast(ToastType.Warning, "Please enter the password to unlock the file.")
            return
        }
        viewModelScope.launch {
            try {
                val result = api.unlock(file.id, password)
                unlocked = UnlockedFile(file.name, result.downloadUrl)
                showToast(ToastType.Success, result.message)
            } catch (e: CancellationException) {
                throw e
            } catch (e: Exception) {
                showToast(ToastType.Error, e.message ?: "You have entered the wrong password.")
            }
        }
    }

    fun closeUnlocked() {
        unlocked = null
    }

    private fun delete(file: SharedFile, password: String) {
        if (password.isEmpty()) {
            showToast(ToastType.Error, "You have entered the wrong password.")
            return
        }
        viewModelScope.launch {
            try {
                val message = api.deleteFile(file.id, file.name, password)
                try {
                    api.deleteStorageObject(storageKeyOf(file), file.name)
                } catch (e: CancellationException) {
                    throw e
                } catch (e: Exception) {
                    showToast(
                        ToastType.Warning,
                        "File metadata was deleted, but Cloudflare R2 cleanup failed: ${e.message}",
                    )
                }
                showToast(ToastType.Success, message)
                files = files.filter { it.id != file.id }
                adminFiles = adminFiles.filter { it.id != file.id }
                loadFiles()
            } catch (e: CancellationException) {
                throw e
            } catch (e: Exception) {
                showToast(ToastType.Error, e.message ?: "Unable to delete the file.")
            }
        }
    }

    // --------------------------------------------------------------- admin

    var adminUnlocked by mutableStateOf(false)
        private set

    /** Every file from /api/v1/admin/all-files (public and password protected). */
    var adminFiles by mutableStateOf<List<SharedFile>>(emptyList())
        private set
    var adminLoading by mutableStateOf(false)
        private set
    var adminRefreshing by mutableStateOf(false)
        private set

    fun loadAdminFiles(userInitiated: Boolean = false) {
        if (userInitiated) adminRefreshing = true else if (adminFiles.isEmpty()) adminLoading = true
        viewModelScope.launch {
            try {
                adminFiles = api.fetchAdminFiles()
                if (userInitiated) showToast(ToastType.Success, "All file (s) are fetched successfully.")
            } catch (e: CancellationException) {
                throw e
            } catch (e: Exception) {
                showToast(ToastType.Error, e.message ?: "Unable to fetch the files.")
            } finally {
                adminLoading = false
                adminRefreshing = false
            }
        }
    }

    private fun onAdminUnlocked() {
        adminUnlocked = true
        loadAdminFiles()
    }
    var adminBiometricEnabled by mutableStateOf(adminPrefs.biometricEnabled)
        private set
    var adminDeleteTarget by mutableStateOf<SharedFile?>(null)
        private set
    /** id of the file currently being deleted from the admin tab. */
    var adminDeletingId by mutableStateOf<String?>(null)
        private set

    /** Multi-select mode + the ids ticked in it. */
    var adminSelecting by mutableStateOf(false)
        private set
    var adminSelection by mutableStateOf<Set<String>>(emptySet())
        private set

    /** Pending "delete many" confirmation, and (done, total) while it runs. */
    var adminBulkRequest by mutableStateOf<AdminBulkRequest?>(null)
        private set
    var adminBulkProgress by mutableStateOf<Pair<Int, Int>?>(null)
        private set

    fun unlockAdmin(code: String) {
        if (adminPrefs.verify(code)) {
            onAdminUnlocked()
        } else {
            showToast(ToastType.Error, "Incorrect admin passcode.")
        }
    }

    /** Called after the system fingerprint prompt succeeded. */
    fun unlockAdminWithBiometric() {
        if (adminBiometricEnabled) onAdminUnlocked()
    }

    fun setAdminBiometric(enabled: Boolean) {
        adminPrefs.biometricEnabled = enabled
        adminBiometricEnabled = enabled
        showToast(
            ToastType.Success,
            if (enabled) "Fingerprint unlock enabled." else "Fingerprint unlock turned off.",
        )
    }

    /** Returns an error message to show in the dialog, or null when the passcode was changed. */
    fun changeAdminPasscode(current: String, new: String, confirm: String): String? {
        if (!adminPrefs.verify(current)) return "The current passcode is incorrect."
        if (new.length < 4) return "The new passcode must be at least 4 characters."
        if (new != confirm) return "The new passcodes do not match."
        if (new == current) return "The new passcode must be different from the current one."
        adminPrefs.change(new)
        showToast(ToastType.Success, "Admin passcode changed.")
        return null
    }

    fun lockAdmin() {
        adminUnlocked = false
        adminDeleteTarget = null
        adminBulkRequest = null
        adminBulkDownloadRequest = null
        adminSelecting = false
        adminSelection = emptySet()
    }

    // ---- single delete

    fun askAdminDelete(file: SharedFile) {
        adminDeleteTarget = file
    }

    fun dismissAdminDelete() {
        adminDeleteTarget = null
    }

    /** Removes the metadata record. Works for public and protected files (no password needed). */
    private suspend fun adminDeleteRecord(file: SharedFile): Boolean =
        try {
            api.autoDelete(file.id, file.name)
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            false
        }

    /** Removes the stored object from Cloudflare R2. Returns false if the cleanup failed. */
    private suspend fun adminDeleteStorage(file: SharedFile): Boolean =
        try {
            api.deleteStorageObject(storageKeyOf(file), file.name)
            true
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            false
        }

    /** Deletes any file (public or password protected) without asking for the file's password. */
    fun confirmAdminDelete() {
        val file = adminDeleteTarget ?: return
        adminDeleteTarget = null
        adminDeletingId = file.id
        viewModelScope.launch {
            try {
                if (!adminDeleteRecord(file)) {
                    showToast(ToastType.Error, "The server refused to delete this file.")
                    return@launch
                }
                if (!adminDeleteStorage(file)) {
                    showToast(ToastType.Warning, "File record deleted, but the stored file could not be removed.")
                } else {
                    showToast(ToastType.Success, "File deleted.")
                }
                files = files.filter { it.id != file.id }
                adminFiles = adminFiles.filter { it.id != file.id }
                adminSelection = adminSelection - file.id
                loadFiles()
                loadAdminFiles()
            } finally {
                adminDeletingId = null
            }
        }
    }

    // ---- admin downloads (any file, public or password protected)

    /** id of the file whose download link is being prepared. */
    var adminDownloadingId by mutableStateOf<String?>(null)
        private set
    var adminBulkDownloadRequest by mutableStateOf<AdminBulkRequest?>(null)
        private set
    /** (done, total) while several downloads are being started. */
    var adminDownloadProgress by mutableStateOf<Pair<Int, Int>?>(null)
        private set

    /** The admin route returns every file's download link, with or without a password. */
    private fun adminDownloadUrl(file: SharedFile): String? = file.downloadUrl.ifEmpty { null }

    fun adminDownload(file: SharedFile) {
        if (adminDownloadingId != null || adminDownloadProgress != null) return
        adminDownloadingId = file.id
        viewModelScope.launch {
            try {
                val url = adminDownloadUrl(file)
                if (url == null) {
                    showToast(ToastType.Error, "Unable to get the download link for this file.")
                    return@launch
                }
                showToast(ToastType.Success, "Download started.")
                if (!Downloader.start(getApplication(), url, file.name)) {
                    showToast(ToastType.Error, "Unable to start the download.")
                }
            } finally {
                adminDownloadingId = null
            }
        }
    }

    fun askAdminBulkDownload(targets: List<SharedFile>, label: String) {
        if (targets.isEmpty() || adminDownloadProgress != null || adminBulkProgress != null) return
        if (Build.VERSION.SDK_INT < Build.VERSION_CODES.Q) {
            showToast(ToastType.Warning, "Downloading several files at once needs Android 10 or newer.")
            return
        }
        adminBulkDownloadRequest = AdminBulkRequest(targets, label)
    }

    fun dismissAdminBulkDownload() {
        adminBulkDownloadRequest = null
    }

    fun confirmAdminBulkDownload() {
        val request = adminBulkDownloadRequest ?: return
        adminBulkDownloadRequest = null
        if (adminDownloadProgress != null) return
        val targets = request.files
        adminDownloadProgress = 0 to targets.size
        viewModelScope.launch {
            var started = 0
            var failed = 0
            try {
                for ((index, file) in targets.withIndex()) {
                    val url = adminDownloadUrl(file)
                    if (url != null && Downloader.start(getApplication(), url, file.name)) started++ else failed++
                    adminDownloadProgress = (index + 1) to targets.size
                    delay(150)
                }
            } finally {
                adminDownloadProgress = null
                adminSelecting = false
                adminSelection = emptySet()
            }
            val noun = if (started == 1) "file" else "files"
            if (failed > 0) {
                showToast(ToastType.Warning, "Started $started $noun, $failed could not be downloaded.")
            } else {
                showToast(ToastType.Success, "Started downloading $started $noun. Check your notifications.")
            }
        }
    }

    // ---- multi-select + bulk delete

    fun startAdminSelect() {
        adminSelecting = true
        adminSelection = emptySet()
    }

    fun stopAdminSelect() {
        adminSelecting = false
        adminSelection = emptySet()
    }

    fun toggleAdminSelected(id: String) {
        adminSelection = if (id in adminSelection) adminSelection - id else adminSelection + id
    }

    fun selectAdminFiles(ids: Collection<String>) {
        adminSelection = ids.toSet()
    }

    fun askAdminBulkDelete(targets: List<SharedFile>, label: String) {
        if (targets.isEmpty() || adminBulkProgress != null || adminDownloadProgress != null) return
        adminBulkRequest = AdminBulkRequest(targets, label)
    }

    fun dismissAdminBulkDelete() {
        adminBulkRequest = null
    }

    fun confirmAdminBulkDelete() {
        val request = adminBulkRequest ?: return
        adminBulkRequest = null
        if (adminBulkProgress != null) return
        val targets = request.files
        adminBulkProgress = 0 to targets.size
        viewModelScope.launch {
            var deleted = 0
            var failed = 0
            var storageFailed = 0
            try {
                for ((index, file) in targets.withIndex()) {
                    if (adminDeleteRecord(file)) {
                        deleted++
                        if (!adminDeleteStorage(file)) storageFailed++
                        files = files.filter { it.id != file.id }
                adminFiles = adminFiles.filter { it.id != file.id }
                    } else {
                        failed++
                    }
                    adminBulkProgress = (index + 1) to targets.size
                }
            } finally {
                adminBulkProgress = null
                adminSelecting = false
                adminSelection = emptySet()
            }
            val noun = if (deleted == 1) "file" else "files"
            when {
                failed > 0 -> showToast(ToastType.Warning, "Deleted $deleted $noun, $failed could not be deleted.")
                storageFailed > 0 -> showToast(
                    ToastType.Warning,
                    "Deleted $deleted $noun, but $storageFailed stored file(s) could not be removed.",
                )
                else -> showToast(ToastType.Success, "Deleted $deleted $noun.")
            }
            loadFiles()
            loadAdminFiles()
        }
    }

    // ----------------------------------------------------------- uploading

    var picked by mutableStateOf<List<PickedFile>>(emptyList())
        private set
    var password by mutableStateOf("")
        private set
    var showPassword by mutableStateOf(false)
        private set
    var phase by mutableStateOf(UploadPhase.Idle)
        private set
    /** 0..100 */
    var progress by mutableStateOf(0f)
        private set

    val totalPickedSize: Long get() = picked.sumOf { it.size }
    val isBusy: Boolean get() = phase != UploadPhase.Idle

    private var uploadJob: Job? = null

    fun onFilesPicked(uris: List<Uri>) {
        if (storageFull || uris.isEmpty()) return
        viewModelScope.launch {
            val described = withContext(Dispatchers.IO) { uris.mapNotNull { FileUtils.describe(resolver, it) } }
            addPicked(described)
        }
    }

    fun onFolderPicked(treeUri: Uri?) {
        if (storageFull || treeUri == null) return
        viewModelScope.launch {
            val listed = withContext(Dispatchers.IO) { FileUtils.listFolder(getApplication(), treeUri) }
            if (listed.isEmpty()) {
                showToast(ToastType.Warning, "The selected folder has no files.")
            } else {
                addPicked(listed)
            }
        }
    }

    private fun addPicked(newFiles: List<PickedFile>) {
        val existing = picked.map { it.relativePath }.toSet()
        picked = picked + newFiles.filter { it.relativePath !in existing }
    }

    fun removePicked(id: String) {
        picked = picked.filter { it.id != id }
        if (picked.isEmpty()) resetPickedState()
    }

    fun clearPicked() = resetPickedState()

    private fun resetPickedState() {
        picked = emptyList()
        password = ""
        showPassword = false
    }

    fun onPasswordChange(value: String) {
        password = value
    }

    fun toggleShowPassword() {
        showPassword = !showPassword
    }

    fun generatePassword() {
        password = Format.randomPassword(20)
    }

    fun cancelUpload() {
        if (phase != UploadPhase.Uploading) return
        uploadJob?.cancel()
    }

    fun startUpload() {
        if (isBusy) return
        val toUpload = picked
        if (toUpload.isEmpty()) {
            showToast(ToastType.Warning, "You Haven't uploaded any file (s).")
            return
        }
        uploadJob = viewModelScope.launch {
            var tempFile: File? = null
            try {
                progress = 0f
                if (toUpload.size == 1) {
                    val file = toUpload.first()
                    phase = UploadPhase.Uploading // stays at 0% while the file is being read
                    val target = File(getApplication<Application>().cacheDir, "upload-${Format.nanoId(8)}.tmp")
                    tempFile = target
                    FileUtils.copyToFile(resolver, file, target)
                    uploadOne(
                        displayName = Format.uniqueUploadName(file.name),
                        mimeType = file.mimeType,
                        size = target.length(),
                        opener = { target.inputStream() },
                    )
                } else {
                    phase = UploadPhase.Compressing
                    val name = Format.zipUploadName(toUpload.first().name)
                    val target = File(getApplication<Application>().cacheDir, "upload-${Format.nanoId(8)}.zip")
                    tempFile = target
                    FileUtils.createZip(resolver, toUpload, target) { progress = it.toFloat() }
                    progress = 0f
                    uploadOne(
                        displayName = name,
                        mimeType = "application/x-zip-compressed",
                        size = target.length(),
                        opener = { target.inputStream() },
                    )
                }
            } catch (e: CancellationException) {
                resetPickedState()
                showToast(ToastType.Info, "File Upload Cancelled.")
            } catch (e: Exception) {
                showToast(ToastType.Error, "Error uploading the file: " + (e.message ?: "unknown error"))
            } finally {
                tempFile?.delete()
                phase = UploadPhase.Idle
                progress = 0f
            }
        }
    }

    private suspend fun uploadOne(
        displayName: String,
        mimeType: String,
        size: Long,
        opener: () -> java.io.InputStream,
    ) {
        if (size <= 0L) {
            resetPickedState()
            showToast(ToastType.Warning, "The file is empty or too large to upload.")
            return
        }

        phase = UploadPhase.Uploading
        progress = 0f
        val config = api.createUpload(displayName, mimeType)
        api.putFile(config.uploadUrl, mimeType, size, opener) { progress = it }

        val saved = api.saveMetadata(
            FileMetadata(
                name = displayName,
                size = Format.fileSizeConverter(size),
                type = mimeType,
                downloadUrl = config.downloadUrl,
                storageKey = config.key,
                password = password,
            )
        )
        if (saved) {
            resetPickedState()
            tab = Tab.Files
            loadFiles()
            showToast(ToastType.Success, "All file (s) are uploaded.")
        } else {
            showToast(ToastType.Error, "Error while uploading the file metadata.")
        }
    }

    // Declared last on purpose: every property above must exist before the first load starts.
    init {
        loadFiles(redirectIfFull = true)
    }
}
