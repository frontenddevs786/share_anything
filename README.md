# Share Anything – Android (Kotlin + Jetpack Compose)

Native Android version of the **Share Anything** website. It talks to the *same* backends as the
website, so a file uploaded from the app shows up on the website and the other way round.

## Screens (footer navigation, minimal light UI)

| Tab | Website equivalent | What it does |
|---|---|---|
| **Upload** | `/` (`src/app/page.js`) | Pick files or a whole folder, optional password (strength bar + random generator), 1 file → uploaded as-is, several files/folder → zipped, circular progress + cancel |
| **My Files** | `/files` (`src/app/files/page.js`) | List with type / size / "Expire In" ribbon, download, copy link, unlock with password, delete (password), refresh, 7-day auto delete |
| **ADMIN** | – | Passcode-protected (optional fingerprint unlock). Lists *every* file (public and password protected) with filters, shows/copies the stored password, deletes any file without its password, and can **select several files** or **delete all** at once. Settings (gear icon) → change passcode / turn fingerprint unlock on or off. The default passcode is `AppConfig.ADMIN_PASSCODE` (`admin@123`) until you change it in the app; it is then stored on the device as a salted hash. |

Same behaviour as the website: 9.5 GB storage limit (uploads blocked + banner), file names get a
random `-xxxxx` suffix, zip name uses the first file's name, copied link is the website's
`/file?name=…&id=…` link, same indigo `#3F51B5` theme, background art, Work Sans + Srisakdi fonts.

## Run it

1. Install **Android Studio** (Ladybug / 2024.2 or newer, JDK 17 is bundled).
2. *File → Open…* and choose this `ShareAnything` folder. Studio downloads Gradle 8.9 and all
   dependencies by itself (the wrapper properties are included).
3. Press **Run ▶** on a device/emulator (Android 8.0 / API 26 or newer).

To build an APK from the command line: `./gradlew assembleDebug`
(output: `app/build/outputs/apk/debug/app-debug.apk`).

## Configuration

All endpoints are in one file: `app/src/main/java/com/shareanything/app/AppConfig.kt`

* `METADATA_BASE_URL` – `https://share-anything-server.vercel.app/api/v1` (file records)
* `WEB_BASE_URL` – `https://share-anything.netlify.app` (provides `/api/storage` → Cloudflare R2
  presigned URLs). **No Cloudflare keys are stored in the app** – the website's server signs the URLs.

## Project layout

```
app/src/main/java/com/shareanything/app/
  AppConfig.kt            endpoints
  MainActivity.kt         edge-to-edge activity
  MainViewModel.kt        all state + website logic (upload, zip, list, unlock, delete, auto-delete)
  data/ApiClient.kt       OkHttp calls (metadata server + R2 presigned upload/delete)
  data/Models.kt, Parsing.kt
  util/Format.kt          ports of the website helpers (sizes, expiry, password strength, keys…)
  util/FileUtils.kt       file/folder picking metadata + zip creation
  util/Downloader.kt      DownloadManager (Downloads folder + notification)
  ui/                     Compose UI: UploadScreen, FilesScreen, dialogs, theme, footer tabs
app/src/test/…/FormatTest.kt   unit tests for the ported logic
```

## Notes

* Downloads go to the public **Downloads** folder via `DownloadManager` (Android 10+). On Android
  8/9 the link opens in the browser, like `window.open()` on the website.
* Like the website, an upload stops if the app is closed mid-way. For very large files a
  foreground service would be the next step.
