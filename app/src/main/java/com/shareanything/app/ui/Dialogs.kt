package com.shareanything.app.ui

import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.ui.draw.clip
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.outlined.Close
import androidx.compose.material.icons.outlined.Download
import androidx.compose.material.icons.outlined.LockOpen
import androidx.compose.material.icons.outlined.Visibility
import androidx.compose.material.icons.outlined.VisibilityOff
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.OutlinedTextFieldDefaults
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.input.KeyboardType
import androidx.compose.ui.text.input.PasswordVisualTransformation
import androidx.compose.ui.text.input.VisualTransformation
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.compose.ui.window.Dialog
import com.shareanything.app.PasswordPrompt
import com.shareanything.app.PromptKind
import com.shareanything.app.UnlockedFile
import com.shareanything.app.ui.theme.AppColors

/** Replaces the website's `window.prompt(...)` for the unlock / delete password. */
@Composable
fun PasswordDialog(
    prompt: PasswordPrompt,
    onSubmit: (String) -> Unit,
    onDismiss: () -> Unit,
) {
    var text by remember(prompt) { mutableStateOf("") }
    var show by remember(prompt) { mutableStateOf(false) }

    AlertDialog(
        onDismissRequest = onDismiss,
        containerColor = Color.White,
        shape = RoundedCornerShape(24.dp),
        title = {
            Text(
                text = when (prompt.kind) {
                    PromptKind.Unlock -> "Please enter the password to unlock the file."
                    PromptKind.Delete -> "Please enter the password to delete the file."
                },
                fontSize = 17.sp,
                lineHeight = 23.sp,
                fontWeight = FontWeight.SemiBold,
                color = AppColors.TextPrimary,
            )
        },
        text = {
            OutlinedTextField(
                value = text,
                onValueChange = { text = it },
                singleLine = true,
                shape = RoundedCornerShape(14.dp),
                colors = OutlinedTextFieldDefaults.colors(
                    focusedBorderColor = AppColors.Primary,
                    unfocusedBorderColor = AppColors.SurfaceBorder,
                    cursorColor = AppColors.Primary,
                ),
                placeholder = { Text("Enter password") },
                visualTransformation = if (show) VisualTransformation.None else PasswordVisualTransformation(),
                keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Password),
                trailingIcon = {
                    IconButton(onClick = { show = !show }) {
                        Icon(
                            imageVector = if (show) Icons.Outlined.VisibilityOff else Icons.Outlined.Visibility,
                            contentDescription = if (show) "Hide Password" else "Show Password",
                        )
                    }
                },
                modifier = Modifier.fillMaxWidth(),
            )
        },
        confirmButton = {
            TextButton(onClick = { onSubmit(text) }) { Text("Confirm", color = AppColors.Primary, fontWeight = FontWeight.SemiBold) }
        },
        dismissButton = {
            TextButton(onClick = onDismiss) { Text("Cancel", color = AppColors.TextSecondary) }
        },
    )
}

/** The website's "The file is ready to download." modal (ModelForm.js). */
@Composable
fun UnlockedDialog(
    file: UnlockedFile,
    onDownload: () -> Unit,
    onClose: () -> Unit,
) {
    Dialog(onDismissRequest = onClose) {
        Surface(
            shape = RoundedCornerShape(24.dp),
            color = Color.White,
            shadowElevation = 0.dp,
        ) {
            Box {
                Icon(
                    Icons.Outlined.Close,
                    contentDescription = "Close",
                    tint = AppColors.TextSecondary,
                    modifier = Modifier
                        .align(Alignment.TopEnd)
                        .padding(10.dp)
                        .size(32.dp)
                        .clip(CircleShape)
                        .clickable(onClick = onClose)
                        .padding(5.dp),
                )
                Column(
                    horizontalAlignment = Alignment.CenterHorizontally,
                    modifier = Modifier.padding(horizontal = 28.dp, vertical = 32.dp),
                ) {
                    IconTile(
                        icon = Icons.Outlined.LockOpen,
                        size = 64.dp,
                        shape = CircleShape,
                        tint = AppColors.SuccessText,
                        background = AppColors.SuccessSoft,
                    )
                    Text(
                        text = "File unlocked",
                        fontSize = 20.sp,
                        fontWeight = FontWeight.SemiBold,
                        color = AppColors.TextPrimary,
                        modifier = Modifier.padding(top = 18.dp),
                    )
                    Text(
                        text = "The file is ready to download.",
                        fontSize = 14.sp,
                        textAlign = TextAlign.Center,
                        color = AppColors.TextSecondary,
                        modifier = Modifier.padding(top = 6.dp),
                    )
                    Spacer(Modifier.height(22.dp))
                    PillButton(
                        text = "Download",
                        icon = Icons.Outlined.Download,
                        onClick = onDownload,
                        modifier = Modifier.fillMaxWidth(),
                    )
                }
            }
        }
    }
}

/** Confirmation before the admin deletes a file. */
@Composable
fun AdminDeleteDialog(
    fileName: String,
    onConfirm: () -> Unit,
    onDismiss: () -> Unit,
) {
    AlertDialog(
        onDismissRequest = onDismiss,
        containerColor = Color.White,
        shape = RoundedCornerShape(24.dp),
        title = {
            Text(
                text = "Delete this file?",
                fontSize = 18.sp,
                fontWeight = FontWeight.SemiBold,
                color = AppColors.TextPrimary,
            )
        },
        text = {
            Text(
                text = "\"$fileName\" will be permanently deleted. This cannot be undone.",
                fontSize = 14.sp,
                lineHeight = 20.sp,
                color = AppColors.TextSecondary,
            )
        },
        confirmButton = {
            TextButton(onClick = onConfirm) {
                Text("Delete", color = AppColors.DangerText, fontWeight = FontWeight.SemiBold)
            }
        },
        dismissButton = {
            TextButton(onClick = onDismiss) { Text("Cancel", color = AppColors.TextSecondary) }
        },
    )
}

/** Confirmation before the admin deletes several files at once. */
@Composable
fun AdminBulkDeleteDialog(
    count: Int,
    label: String,
    onConfirm: () -> Unit,
    onDismiss: () -> Unit,
) {
    val noun = if (count == 1) "file" else "files"
    AlertDialog(
        onDismissRequest = onDismiss,
        containerColor = Color.White,
        shape = RoundedCornerShape(24.dp),
        title = {
            Text(
                text = "Delete $count $noun?",
                fontSize = 18.sp,
                fontWeight = FontWeight.SemiBold,
                color = AppColors.TextPrimary,
            )
        },
        text = {
            Text(
                text = "$label ($count $noun) will be permanently deleted. This cannot be undone.",
                fontSize = 14.sp,
                lineHeight = 20.sp,
                color = AppColors.TextSecondary,
            )
        },
        confirmButton = {
            TextButton(onClick = onConfirm) {
                Text("Delete $count", color = AppColors.DangerText, fontWeight = FontWeight.SemiBold)
            }
        },
        dismissButton = {
            TextButton(onClick = onDismiss) { Text("Cancel", color = AppColors.TextSecondary) }
        },
    )
}

/** Confirmation before the admin downloads several files at once. */
@Composable
fun AdminBulkDownloadDialog(
    count: Int,
    label: String,
    totalSize: String,
    onConfirm: () -> Unit,
    onDismiss: () -> Unit,
) {
    val noun = if (count == 1) "file" else "files"
    AlertDialog(
        onDismissRequest = onDismiss,
        containerColor = Color.White,
        shape = RoundedCornerShape(24.dp),
        title = {
            Text(
                text = "Download $count $noun?",
                fontSize = 18.sp,
                fontWeight = FontWeight.SemiBold,
                color = AppColors.TextPrimary,
            )
        },
        text = {
            Text(
                text = "$label ($count $noun, about $totalSize) will be saved to your Downloads folder.",
                fontSize = 14.sp,
                lineHeight = 20.sp,
                color = AppColors.TextSecondary,
            )
        },
        confirmButton = {
            TextButton(onClick = onConfirm) {
                Text("Download", color = AppColors.Primary, fontWeight = FontWeight.SemiBold)
            }
        },
        dismissButton = {
            TextButton(onClick = onDismiss) { Text("Cancel", color = AppColors.TextSecondary) }
        },
    )
}
