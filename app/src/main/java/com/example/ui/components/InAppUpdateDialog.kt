package com.example.ui.components

import android.content.Context
import android.content.Intent
import android.net.Uri
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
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
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.window.DialogProperties
import com.example.BuildConfig
import com.example.R
import com.example.data.model.AppUpdateConfig
import com.example.data.model.DEFAULT_UPDATE_APK_URL
import com.example.data.model.DEFAULT_UPDATE_RELEASE_NOTES
import com.example.ui.theme.UpdateDialogBlack
import com.example.ui.theme.UpdateDialogYellow

fun openUpdateApkUrl(
    context: Context,
    rawUrl: String,
    onOpenUrlError: (String) -> Unit
) {
    val targetUrl = rawUrl.trim().ifBlank { DEFAULT_UPDATE_APK_URL }
    if (targetUrl.startsWith("http://", ignoreCase = true) ||
        targetUrl.startsWith("https://", ignoreCase = true)
    ) {
        runCatching {
            val intent = Intent(Intent.ACTION_VIEW, Uri.parse(targetUrl)).apply {
                addFlags(Intent.FLAG_ACTIVITY_NEW_TASK)
            }
            context.startActivity(intent)
        }.onFailure {
            onOpenUrlError("Could not open browser for update download.")
        }
    } else {
        onOpenUrlError("Invalid update download link configured.")
    }
}

@Composable
fun InAppUpdateDialog(
    config: AppUpdateConfig,
    onLater: () -> Unit,
    onOpenUrlError: (String) -> Unit,
    isPreview: Boolean = false
) {
    val context = LocalContext.current
    val notes = config.releaseNotes.ifBlank { DEFAULT_UPDATE_RELEASE_NOTES }
    val hasBengaliInNotes = notes.any { it in '\u0980'..'\u09FF' }
    val canDismiss = isPreview || !config.forceUpdate
    val newVersionLabel = if (config.versionCode > 0) {
        "v${config.versionName} (Code ${config.versionCode})"
    } else {
        "v${config.versionName}"
    }

    AlertDialog(
        onDismissRequest = {
            if (canDismiss) onLater()
        },
        properties = DialogProperties(
            dismissOnBackPress = canDismiss,
            dismissOnClickOutside = canDismiss
        ),
        containerColor = UpdateDialogYellow,
        titleContentColor = UpdateDialogBlack,
        textContentColor = UpdateDialogBlack,
        shape = RoundedCornerShape(24.dp),
        modifier = Modifier
            .border(2.dp, UpdateDialogBlack, RoundedCornerShape(24.dp))
            .testTag(if (isPreview) "in_app_update_preview_dialog" else "in_app_update_dialog"),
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
                    contentDescription = "Update your app",
                    tint = UpdateDialogYellow,
                    modifier = Modifier.size(30.dp)
                )
            }
        },
        title = {
            Column(
                horizontalAlignment = Alignment.CenterHorizontally,
                verticalArrangement = Arrangement.spacedBy(2.dp)
            ) {
                if (isPreview) {
                    Surface(
                        shape = RoundedCornerShape(50),
                        color = UpdateDialogBlack,
                        modifier = Modifier.padding(bottom = 4.dp)
                    ) {
                        Text(
                            text = "PREVIEW MODE",
                            style = MaterialTheme.typography.labelSmall,
                            fontWeight = FontWeight.ExtraBold,
                            color = UpdateDialogYellow,
                            modifier = Modifier.padding(horizontal = 10.dp, vertical = 2.dp)
                        )
                    }
                }
                Text(
                    text = stringResource(R.string.update_dialog_title),
                    style = MaterialTheme.typography.titleLarge,
                    fontWeight = FontWeight.ExtraBold,
                    color = UpdateDialogBlack
                )
                Text(
                    text = stringResource(R.string.update_dialog_subtitle_bn),
                    style = MaterialTheme.typography.titleSmall,
                    fontWeight = FontWeight.Bold,
                    color = UpdateDialogBlack.copy(alpha = 0.82f)
                )
            }
        },
        text = {
            Column(verticalArrangement = Arrangement.spacedBy(10.dp)) {
                // Current version vs New version comparison block
                Surface(
                    shape = RoundedCornerShape(14.dp),
                    color = UpdateDialogBlack,
                    modifier = Modifier.fillMaxWidth()
                ) {
                    Row(
                        modifier = Modifier
                            .fillMaxWidth()
                            .padding(horizontal = 12.dp, vertical = 10.dp),
                        horizontalArrangement = Arrangement.SpaceBetween,
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        Column(verticalArrangement = Arrangement.spacedBy(2.dp)) {
                            Text(
                                text = "Current Version",
                                style = MaterialTheme.typography.labelSmall,
                                color = UpdateDialogYellow.copy(alpha = 0.72f)
                            )
                            Text(
                                text = "v${BuildConfig.VERSION_NAME} (Code ${BuildConfig.VERSION_CODE})",
                                style = MaterialTheme.typography.labelLarge,
                                fontWeight = FontWeight.Bold,
                                color = UpdateDialogYellow.copy(alpha = 0.9f)
                            )
                        }
                        Text(
                            text = "→",
                            style = MaterialTheme.typography.titleMedium,
                            fontWeight = FontWeight.ExtraBold,
                            color = UpdateDialogYellow
                        )
                        Column(
                            horizontalAlignment = Alignment.End,
                            verticalArrangement = Arrangement.spacedBy(2.dp)
                        ) {
                            Text(
                                text = "New Version",
                                style = MaterialTheme.typography.labelSmall,
                                color = UpdateDialogYellow.copy(alpha = 0.72f)
                            )
                            Text(
                                text = newVersionLabel,
                                style = MaterialTheme.typography.labelLarge,
                                fontWeight = FontWeight.ExtraBold,
                                color = UpdateDialogYellow
                            )
                        }
                    }
                }

                Surface(
                    shape = RoundedCornerShape(14.dp),
                    color = UpdateDialogBlack.copy(alpha = 0.08f),
                    border = BorderStroke(1.dp, UpdateDialogBlack.copy(alpha = 0.14f)),
                    modifier = Modifier.fillMaxWidth()
                ) {
                    Column(
                        modifier = Modifier.padding(12.dp),
                        verticalArrangement = Arrangement.spacedBy(6.dp)
                    ) {
                        Text(
                            text = notes,
                            style = MaterialTheme.typography.bodyMedium,
                            fontWeight = FontWeight.Medium,
                            color = UpdateDialogBlack
                        )
                        if (!hasBengaliInNotes) {
                            Text(
                                text = stringResource(R.string.update_dialog_helper_bn),
                                style = MaterialTheme.typography.bodySmall,
                                color = UpdateDialogBlack.copy(alpha = 0.8f)
                            )
                        }
                    }
                }

                if (config.forceUpdate) {
                    Surface(
                        shape = RoundedCornerShape(50),
                        color = UpdateDialogBlack,
                        modifier = Modifier.align(Alignment.End)
                    ) {
                        Text(
                            text = stringResource(R.string.update_required_badge),
                            style = MaterialTheme.typography.labelSmall,
                            fontWeight = FontWeight.ExtraBold,
                            color = UpdateDialogYellow,
                            modifier = Modifier.padding(horizontal = 10.dp, vertical = 4.dp)
                        )
                    }
                }
            }
        },
        confirmButton = {
            Button(
                onClick = {
                    openUpdateApkUrl(context, config.updateUrl, onOpenUrlError)
                },
                shape = RoundedCornerShape(14.dp),
                colors = ButtonDefaults.buttonColors(
                    containerColor = UpdateDialogBlack,
                    contentColor = UpdateDialogYellow
                ),
                contentPadding = PaddingValues(horizontal = 14.dp, vertical = 0.dp),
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
                    text = stringResource(R.string.update_dialog_btn_now),
                    style = MaterialTheme.typography.labelLarge,
                    fontWeight = FontWeight.ExtraBold,
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis
                )
            }
        },
        dismissButton = if (canDismiss) {
            {
                OutlinedButton(
                    onClick = onLater,
                    shape = RoundedCornerShape(14.dp),
                    border = BorderStroke(1.5.dp, UpdateDialogBlack),
                    contentPadding = PaddingValues(horizontal = 14.dp, vertical = 0.dp),
                    modifier = Modifier
                        .height(48.dp)
                        .testTag("update_dialog_later_button")
                ) {
                    Text(
                        text = if (isPreview) "Close" else stringResource(R.string.update_dialog_btn_later),
                        style = MaterialTheme.typography.labelLarge,
                        fontWeight = FontWeight.Bold,
                        color = UpdateDialogBlack,
                        maxLines = 1
                    )
                }
            }
        } else {
            null
        }
    )
}

/**
 * Slim persistent reminder banner shown when an optional update dialog was dismissed with "Later".
 */
@Composable
fun InAppUpdateBanner(
    config: AppUpdateConfig,
    onReopenDialog: () -> Unit,
    onOpenUrlError: (String) -> Unit,
    modifier: Modifier = Modifier
) {
    val context = LocalContext.current

    Surface(
        color = UpdateDialogBlack,
        shape = RoundedCornerShape(16.dp),
        border = BorderStroke(1.5.dp, UpdateDialogYellow),
        modifier = modifier
            .fillMaxWidth()
            .padding(horizontal = 12.dp, vertical = 6.dp)
            .clip(RoundedCornerShape(16.dp))
            .clickable(onClick = onReopenDialog)
            .testTag("in_app_update_banner")
    ) {
        Row(
            modifier = Modifier
                .fillMaxWidth()
                .padding(horizontal = 12.dp, vertical = 8.dp),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.spacedBy(10.dp)
        ) {
            Box(
                modifier = Modifier
                    .size(36.dp)
                    .clip(RoundedCornerShape(10.dp))
                    .background(UpdateDialogYellow),
                contentAlignment = Alignment.Center
            ) {
                Icon(
                    imageVector = Icons.Rounded.SystemUpdate,
                    contentDescription = "Update available",
                    tint = UpdateDialogBlack,
                    modifier = Modifier.size(20.dp)
                )
            }
            Column(
                modifier = Modifier.weight(1f),
                verticalArrangement = Arrangement.spacedBy(1.dp)
            ) {
                Text(
                    text = stringResource(R.string.update_banner_title),
                    style = MaterialTheme.typography.labelLarge,
                    fontWeight = FontWeight.ExtraBold,
                    color = UpdateDialogYellow,
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis
                )
                Text(
                    text = "v${BuildConfig.VERSION_NAME} → v${config.versionName}",
                    style = MaterialTheme.typography.labelSmall,
                    color = UpdateDialogYellow.copy(alpha = 0.8f)
                )
            }
            Button(
                onClick = { openUpdateApkUrl(context, config.updateUrl, onOpenUrlError) },
                shape = RoundedCornerShape(12.dp),
                colors = ButtonDefaults.buttonColors(
                    containerColor = UpdateDialogYellow,
                    contentColor = UpdateDialogBlack
                ),
                contentPadding = PaddingValues(horizontal = 12.dp, vertical = 0.dp),
                modifier = Modifier
                    .height(48.dp)
                    .testTag("update_banner_update_now_button")
            ) {
                Text(
                    text = stringResource(R.string.update_banner_action),
                    style = MaterialTheme.typography.labelMedium,
                    fontWeight = FontWeight.ExtraBold,
                    maxLines = 1
                )
            }
        }
    }
}
