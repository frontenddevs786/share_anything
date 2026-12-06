package com.shareanything.app.ui

import androidx.compose.foundation.Image
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.outlined.Visibility
import androidx.compose.material.icons.outlined.VisibilityOff
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.OutlinedTextField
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
import androidx.compose.ui.res.painterResource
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
import com.shareanything.app.R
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
        title = {
            Text(
                text = when (prompt.kind) {
                    PromptKind.Unlock -> "Please enter the password to unlock the file."
                    PromptKind.Delete -> "Please enter the password to delete the file."
                },
                fontSize = 17.sp,
                fontWeight = FontWeight.Medium,
            )
        },
        text = {
            OutlinedTextField(
                value = text,
                onValueChange = { text = it },
                singleLine = true,
                placeholder = { Text("Enter Password ..") },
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
            TextButton(onClick = { onSubmit(text) }) { Text("OK", color = AppColors.Primary) }
        },
        dismissButton = {
            TextButton(onClick = onDismiss) { Text("Cancel", color = AppColors.Primary) }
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
            shape = RoundedCornerShape(5.dp),
            color = Color.White,
            shadowElevation = 10.dp,
        ) {
            Box {
                Image(
                    painter = painterResource(R.drawable.close_icon),
                    contentDescription = "Close Model Form",
                    modifier = Modifier
                        .align(Alignment.TopEnd)
                        .padding(5.dp)
                        .size(30.dp)
                        .clickable(onClick = onClose),
                )
                Column(
                    horizontalAlignment = Alignment.CenterHorizontally,
                    modifier = Modifier.padding(horizontal = 30.dp, vertical = 30.dp),
                ) {
                    Spacer(Modifier.height(10.dp))
                    Text(
                        text = "The file is ready to download.",
                        fontSize = 18.sp,
                        textAlign = TextAlign.Center,
                        color = Color.Black,
                    )
                    Spacer(Modifier.height(15.dp))
                    PillButton(text = "Download", uppercase = false, onClick = onDownload)
                }
            }
        }
    }
}
