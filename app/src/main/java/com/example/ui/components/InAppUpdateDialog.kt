package com.example.ui.components

import android.content.Intent
import android.net.Uri
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.rounded.Download
import androidx.compose.material.icons.rounded.SystemUpdate
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.compose.ui.window.DialogProperties
import com.example.BuildConfig
import com.example.data.model.AppUpdateConfig
import com.example.ui.theme.UpdateDialogBlack
import com.example.ui.theme.UpdateDialogYellow

@Composable
fun InAppUpdateDialog(
    config: AppUpdateConfig,
    onLater: () -> Unit,
    onOpenUrlError: (String) -> Unit
) {
    val context = LocalContext.current

    AlertDialog(
        onDismissRequest = {
            if (!config.forceUpdate) onLater()
        },
        properties = DialogProperties(
            dismissOnBackPress = !config.forceUpdate,
            dismissOnClickOutside = !config.forceUpdate
        ),
        containerColor = UpdateDialogYellow,
        titleContentColor = UpdateDialogBlack,
        textContentColor = UpdateDialogBlack,
        shape = RoundedCornerShape(24.dp),
        modifier = Modifier
            .border(2.dp, UpdateDialogBlack, RoundedCornerShape(24.dp))
            .testTag("in_app_update_dialog"),
        icon = {
            Box(
                modifier = Modifier
                    .size(56.dp)
                    .clip(RoundedCornerShape(16.dp))
                    .background(UpdateDialogBlack),
                contentAlignment = Alignment.Center
            ) {
                Icon(
                    imageVector = Icons.Rounded.SystemUpdate,
                    contentDescription = "App update available",
                    tint = UpdateDialogYellow,
                    modifier = Modifier.size(30.dp)
                )
            }
        },
        title = {
            Text(
                text = "New Update Available! (v${config.versionName})",
                style = MaterialTheme.typography.titleLarge,
                fontWeight = FontWeight.ExtraBold,
                color = UpdateDialogBlack
            )
        },
        text = {
            Column(verticalArrangement = Arrangement.spacedBy(12.dp)) {
                Surface(
                    shape = RoundedCornerShape(12.dp),
                    color = UpdateDialogBlack.copy(alpha = 0.08f),
                    modifier = Modifier.fillMaxWidth()
                ) {
                    Column(
                        modifier = Modifier.padding(12.dp),
                        verticalArrangement = Arrangement.spacedBy(6.dp)
                    ) {
                        Text(
                            text = config.releaseNotes.ifBlank { "New features and bug fixes" },
                            style = MaterialTheme.typography.bodyMedium,
                            color = UpdateDialogBlack
                        )
                    }
                }

                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.SpaceBetween,
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Text(
                        text = "Installed: v${BuildConfig.VERSION_NAME} (${BuildConfig.VERSION_CODE})",
                        style = MaterialTheme.typography.labelSmall,
                        fontWeight = FontWeight.SemiBold,
                        color = UpdateDialogBlack.copy(alpha = 0.78f)
                    )
                    Surface(
                        shape = RoundedCornerShape(50),
                        color = UpdateDialogBlack
                    ) {
                        Text(
                            text = if (config.forceUpdate) "REQUIRED" else "v${config.versionName}",
                            style = MaterialTheme.typography.labelSmall,
                            fontWeight = FontWeight.ExtraBold,
                            color = UpdateDialogYellow,
                            modifier = Modifier.padding(horizontal = 8.dp, vertical = 3.dp)
                        )
                    }
                }
            }
        },
        confirmButton = {
            Button(
                onClick = {
                    val trimmedUrl = config.updateUrl.trim()
                    if (trimmedUrl.startsWith("http://", ignoreCase = true) ||
                        trimmedUrl.startsWith("https://", ignoreCase = true)
                    ) {
                        runCatching {
                            val intent = Intent(Intent.ACTION_VIEW, Uri.parse(trimmedUrl)).apply {
                                addFlags(Intent.FLAG_ACTIVITY_NEW_TASK)
                            }
                            context.startActivity(intent)
                        }.onFailure {
                            onOpenUrlError("Could not open browser for update download.")
                        }
                    } else {
                        onOpenUrlError("Invalid update download link configured.")
                    }
                },
                shape = RoundedCornerShape(14.dp),
                colors = ButtonDefaults.buttonColors(
                    containerColor = UpdateDialogBlack,
                    contentColor = UpdateDialogYellow
                ),
                modifier = Modifier
                    .height(48.dp)
                    .testTag("update_dialog_update_now_button")
            ) {
                Icon(
                    imageVector = Icons.Rounded.Download,
                    contentDescription = null,
                    modifier = Modifier.size(18.dp)
                )
                Spacer(modifier = Modifier.width(6.dp))
                Text(
                    text = "Update Now",
                    style = MaterialTheme.typography.labelLarge,
                    fontWeight = FontWeight.ExtraBold
                )
            }
        },
        dismissButton = if (!config.forceUpdate) {
            {
                OutlinedButton(
                    onClick = onLater,
                    shape = RoundedCornerShape(14.dp),
                    border = androidx.compose.foundation.BorderStroke(1.5.dp, UpdateDialogBlack),
                    modifier = Modifier
                        .height(48.dp)
                        .testTag("update_dialog_later_button")
                ) {
                    Text(
                        text = "Later",
                        style = MaterialTheme.typography.labelLarge,
                        fontWeight = FontWeight.Bold,
                        color = UpdateDialogBlack
                    )
                }
            }
        } else {
            null
        }
    )
}
