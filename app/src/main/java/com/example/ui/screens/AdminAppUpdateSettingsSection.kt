package com.example.ui.screens

import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.foundation.verticalScroll
import androidx.compose.foundation.BorderStroke
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.rounded.ArrowBack
import androidx.compose.material.icons.rounded.CheckCircle
import androidx.compose.material.icons.rounded.Link
import androidx.compose.material.icons.rounded.Refresh
import androidx.compose.material.icons.rounded.Save
import androidx.compose.material.icons.rounded.SystemUpdate
import androidx.compose.material.icons.rounded.Visibility
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.OutlinedTextFieldDefaults
import androidx.compose.material3.Surface
import androidx.compose.material3.Switch
import androidx.compose.material3.SwitchDefaults
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.input.KeyboardType
import androidx.compose.ui.unit.dp
import com.example.BuildConfig
import com.example.data.model.AppUpdateConfig
import com.example.data.model.DEFAULT_UPDATE_APK_URL
import com.example.data.model.DEFAULT_UPDATE_RELEASE_NOTES
import com.example.data.model.isUpdateAvailable
import com.example.ui.components.InAppUpdateDialog
import com.example.ui.theme.BrandBlack
import com.example.ui.theme.BrandMuted
import com.example.ui.theme.BrandYellow
import com.example.ui.theme.BrandYellowSoft
import com.example.ui.theme.OutlineLight
import com.example.ui.theme.StatusAmber
import com.example.ui.theme.StatusAmberSoft
import com.example.ui.theme.StatusGreen
import com.example.ui.theme.StatusGreenSoft
import com.example.ui.theme.StatusRed
import com.example.ui.theme.StatusRedSoft
import com.example.ui.theme.SurfaceCard
import com.example.ui.theme.SurfacePage
import com.example.ui.theme.SurfaceVariantLight

@Composable
fun AdminAppUpdateSettingsContent(
    currentConfig: AppUpdateConfig?,
    isSaving: Boolean,
    onRefresh: () -> Unit,
    onSave: (
        versionCode: Int,
        versionName: String,
        updateUrl: String,
        releaseNotes: String,
        forceUpdate: Boolean,
        onError: (String?) -> Unit
    ) -> Unit,
    onBack: () -> Unit,
    modifier: Modifier = Modifier
) {
    var versionCodeInput by remember { mutableStateOf((currentConfig?.versionCode ?: BuildConfig.VERSION_CODE).toString()) }
    var versionNameInput by remember { mutableStateOf(currentConfig?.versionName ?: BuildConfig.VERSION_NAME) }
    var updateUrlInput by remember { mutableStateOf(currentConfig?.updateUrl ?: DEFAULT_UPDATE_APK_URL) }
    var releaseNotesInput by remember { mutableStateOf(currentConfig?.releaseNotes ?: "New features and bug fixes") }
    var forceUpdate by remember { mutableStateOf(currentConfig?.forceUpdate ?: false) }
    var errorMessage by remember { mutableStateOf<String?>(null) }
    var showPreviewDialog by remember { mutableStateOf(false) }

    LaunchedEffect(currentConfig?.updatedAt, currentConfig?.versionCode, currentConfig?.versionName) {
        if (currentConfig != null) {
            versionCodeInput = currentConfig.versionCode.toString()
            versionNameInput = currentConfig.versionName
            updateUrlInput = currentConfig.updateUrl.ifBlank { DEFAULT_UPDATE_APK_URL }
            releaseNotesInput = currentConfig.releaseNotes.ifBlank { "New features and bug fixes" }
            forceUpdate = currentConfig.forceUpdate
        }
    }

    val parsedCode = versionCodeInput.trim().toIntOrNull() ?: 0
    val triggersPopup = isUpdateAvailable(
        installedVersionCode = BuildConfig.VERSION_CODE,
        installedVersionName = BuildConfig.VERSION_NAME,
        remote = AppUpdateConfig(
            versionCode = parsedCode,
            versionName = versionNameInput.trim()
        )
    )

    Column(
        modifier = modifier
            .fillMaxSize()
            .background(SurfacePage)
    ) {
        // Header
        Surface(
            color = BrandBlack,
            modifier = Modifier.fillMaxWidth()
        ) {
            Row(
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(horizontal = 12.dp, vertical = 14.dp),
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.spacedBy(8.dp)
            ) {
                IconButton(
                    onClick = onBack,
                    modifier = Modifier.testTag("admin_updates_back_button")
                ) {
                    Icon(
                        imageVector = Icons.AutoMirrored.Rounded.ArrowBack,
                        contentDescription = "Back to Admin Overview",
                        tint = BrandYellow
                    )
                }
                Column(modifier = Modifier.weight(1f)) {
                    Text(
                        text = "App Update Settings",
                        style = MaterialTheme.typography.titleLarge,
                        fontWeight = FontWeight.ExtraBold,
                        color = BrandYellow
                    )
                    Text(
                        text = "RTDB · /app_config/latest_version_code & latest_update",
                        style = MaterialTheme.typography.labelSmall,
                        color = SurfaceCard.copy(alpha = 0.72f)
                    )
                }
                IconButton(
                    onClick = onRefresh,
                    modifier = Modifier.testTag("admin_updates_refresh_button")
                ) {
                    Icon(
                        imageVector = Icons.Rounded.Refresh,
                        contentDescription = "Refresh update config",
                        tint = BrandYellow
                    )
                }
            }
        }

        Column(
            modifier = Modifier
                .fillMaxSize()
                .verticalScroll(rememberScrollState())
                .padding(16.dp),
            verticalArrangement = Arrangement.spacedBy(14.dp)
        ) {
            // Installed vs Remote Status Card
            Surface(
                shape = RoundedCornerShape(18.dp),
                color = if (triggersPopup) BrandYellowSoft else StatusGreenSoft,
                modifier = Modifier
                    .fillMaxWidth()
                    .border(
                        width = 1.dp,
                        color = if (triggersPopup) BrandYellow else StatusGreen.copy(alpha = 0.4f),
                        shape = RoundedCornerShape(18.dp)
                    )
            ) {
                Row(
                    modifier = Modifier.padding(14.dp),
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(12.dp)
                ) {
                    Box(
                        modifier = Modifier
                            .size(44.dp)
                            .clip(RoundedCornerShape(12.dp))
                            .background(BrandBlack),
                        contentAlignment = Alignment.Center
                    ) {
                        Icon(
                            imageVector = if (triggersPopup) Icons.Rounded.SystemUpdate else Icons.Rounded.CheckCircle,
                            contentDescription = null,
                            tint = BrandYellow,
                            modifier = Modifier.size(22.dp)
                        )
                    }
                    Column(modifier = Modifier.weight(1f), verticalArrangement = Arrangement.spacedBy(2.dp)) {
                        Text(
                            text = "Installed: v${BuildConfig.VERSION_NAME} (Code ${BuildConfig.VERSION_CODE})",
                            style = MaterialTheme.typography.titleSmall,
                            fontWeight = FontWeight.ExtraBold,
                            color = BrandBlack
                        )
                        Text(
                            text = if (triggersPopup) {
                                "Update popup WILL show to users on code ${BuildConfig.VERSION_CODE}"
                            } else {
                                "No popup will show on code ${BuildConfig.VERSION_CODE} (set versionCode > ${BuildConfig.VERSION_CODE} to notify users)"
                            },
                            style = MaterialTheme.typography.bodySmall,
                            color = BrandBlack.copy(alpha = 0.78f)
                        )
                    }
                }
            }

            // Form Card
            Surface(
                shape = RoundedCornerShape(22.dp),
                color = SurfaceCard,
                shadowElevation = 2.dp,
                modifier = Modifier.fillMaxWidth()
            ) {
                Column(
                    modifier = Modifier.padding(16.dp),
                    verticalArrangement = Arrangement.spacedBy(12.dp)
                ) {
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.spacedBy(10.dp)
                    ) {
                        OutlinedTextField(
                            value = versionCodeInput,
                            onValueChange = {
                                versionCodeInput = it.filter { c -> c.isDigit() }
                                errorMessage = null
                            },
                            label = { Text("latest_version_code") },
                            placeholder = { Text("e.g., 2") },
                            singleLine = true,
                            enabled = !isSaving,
                            keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Number),
                            shape = RoundedCornerShape(14.dp),
                            colors = OutlinedTextFieldDefaults.colors(
                                focusedBorderColor = BrandBlack,
                                unfocusedBorderColor = OutlineLight
                            ),
                            modifier = Modifier
                                .weight(1f)
                                .testTag("admin_update_version_code")
                        )

                        OutlinedTextField(
                            value = versionNameInput,
                            onValueChange = {
                                versionNameInput = it
                                errorMessage = null
                            },
                            label = { Text("versionName") },
                            placeholder = { Text("e.g., 1.1") },
                            singleLine = true,
                            enabled = !isSaving,
                            shape = RoundedCornerShape(14.dp),
                            colors = OutlinedTextFieldDefaults.colors(
                                focusedBorderColor = BrandBlack,
                                unfocusedBorderColor = OutlineLight
                            ),
                            modifier = Modifier
                                .weight(1f)
                                .testTag("admin_update_version_name")
                        )
                    }

                    OutlinedTextField(
                        value = updateUrlInput,
                        onValueChange = {
                            updateUrlInput = it
                            errorMessage = null
                        },
                        label = { Text("APK Download URL (updateUrl)") },
                        placeholder = { Text(DEFAULT_UPDATE_APK_URL) },
                        leadingIcon = {
                            Icon(
                                imageVector = Icons.Rounded.Link,
                                contentDescription = "APK download URL",
                                tint = BrandBlack
                            )
                        },
                        enabled = !isSaving,
                        singleLine = true,
                        keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Uri),
                        shape = RoundedCornerShape(14.dp),
                        colors = OutlinedTextFieldDefaults.colors(
                            focusedBorderColor = BrandBlack,
                            unfocusedBorderColor = OutlineLight
                        ),
                        modifier = Modifier
                            .fillMaxWidth()
                            .testTag("admin_update_url")
                    )

                    OutlinedTextField(
                        value = releaseNotesInput,
                        onValueChange = {
                            releaseNotesInput = it
                            errorMessage = null
                        },
                        label = { Text("Release Notes") },
                        placeholder = { Text("New features and bug fixes") },
                        enabled = !isSaving,
                        minLines = 3,
                        maxLines = 6,
                        shape = RoundedCornerShape(14.dp),
                        colors = OutlinedTextFieldDefaults.colors(
                            focusedBorderColor = BrandBlack,
                            unfocusedBorderColor = OutlineLight
                        ),
                        modifier = Modifier
                            .fillMaxWidth()
                            .testTag("admin_update_release_notes")
                    )

                    Surface(
                        shape = RoundedCornerShape(14.dp),
                        color = if (forceUpdate) StatusAmberSoft else SurfaceVariantLight,
                        modifier = Modifier.fillMaxWidth()
                    ) {
                        Row(
                            modifier = Modifier
                                .fillMaxWidth()
                                .padding(horizontal = 14.dp, vertical = 10.dp),
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.SpaceBetween
                        ) {
                            Column(modifier = Modifier.weight(1f)) {
                                Text(
                                    text = "Force Update",
                                    style = MaterialTheme.typography.titleSmall,
                                    fontWeight = FontWeight.Bold,
                                    color = BrandBlack
                                )
                                Text(
                                    text = if (forceUpdate) {
                                        "\"Later\" button hidden — users must update"
                                    } else {
                                        "Optional — users can tap \"Later\""
                                    },
                                    style = MaterialTheme.typography.labelSmall,
                                    color = if (forceUpdate) StatusAmber else BrandMuted
                                )
                            }
                            Switch(
                                checked = forceUpdate,
                                onCheckedChange = { if (!isSaving) forceUpdate = it },
                                colors = SwitchDefaults.colors(
                                    checkedThumbColor = BrandBlack,
                                    checkedTrackColor = BrandYellow
                                ),
                                modifier = Modifier.testTag("admin_update_force_switch")
                            )
                        }
                    }

                    errorMessage?.let { err ->
                        Surface(
                            shape = RoundedCornerShape(12.dp),
                            color = StatusRedSoft,
                            modifier = Modifier.fillMaxWidth()
                        ) {
                            Text(
                                text = err,
                                style = MaterialTheme.typography.bodySmall,
                                fontWeight = FontWeight.SemiBold,
                                color = StatusRed,
                                modifier = Modifier.padding(horizontal = 12.dp, vertical = 8.dp)
                            )
                        }
                    }

                    Button(
                        onClick = {
                            val code = versionCodeInput.trim().toIntOrNull()
                            val name = versionNameInput.trim()
                            val url = updateUrlInput.trim()
                            val notes = releaseNotesInput.trim()
                            when {
                                code == null || code < 1 -> {
                                    errorMessage = "Enter a valid positive integer versionCode."
                                    return@Button
                                }
                                name.isBlank() -> {
                                    errorMessage = "Enter a versionName (e.g., 1.1)."
                                    return@Button
                                }
                                !url.startsWith("http://", ignoreCase = true) &&
                                    !url.startsWith("https://", ignoreCase = true) -> {
                                    errorMessage = "Enter a valid http:// or https:// APK download URL."
                                    return@Button
                                }
                                notes.isBlank() -> {
                                    errorMessage = "Enter release notes for this update."
                                    return@Button
                                }
                            }
                            errorMessage = null
                            onSave(code, name, url, notes, forceUpdate) { err ->
                                errorMessage = err
                            }
                        },
                        enabled = !isSaving,
                        shape = RoundedCornerShape(14.dp),
                        colors = ButtonDefaults.buttonColors(
                            containerColor = BrandBlack,
                            contentColor = BrandYellow
                        ),
                        contentPadding = PaddingValues(vertical = 14.dp),
                        modifier = Modifier
                            .fillMaxWidth()
                            .height(52.dp)
                            .testTag("admin_update_save_button")
                    ) {
                        if (isSaving) {
                            CircularProgressIndicator(
                                color = BrandYellow,
                                strokeWidth = 2.dp,
                                modifier = Modifier.size(20.dp)
                            )
                        } else {
                            Icon(
                                imageVector = Icons.Rounded.Save,
                                contentDescription = null,
                                modifier = Modifier.size(20.dp)
                            )
                            Spacer(modifier = Modifier.width(8.dp))
                            Text(
                                text = "Save Update Settings",
                                style = MaterialTheme.typography.titleSmall,
                                fontWeight = FontWeight.ExtraBold
                            )
                        }
                    }
                    OutlinedButton(
                        onClick = { showPreviewDialog = true },
                        shape = RoundedCornerShape(14.dp),
                        border = BorderStroke(1.5.dp, BrandBlack),
                        colors = ButtonDefaults.outlinedButtonColors(
                            containerColor = BrandYellowSoft,
                            contentColor = BrandBlack
                        ),
                        contentPadding = PaddingValues(vertical = 12.dp),
                        modifier = Modifier
                            .fillMaxWidth()
                            .height(50.dp)
                            .testTag("admin_update_preview_button")
                    ) {
                        Icon(
                            imageVector = Icons.Rounded.Visibility,
                            contentDescription = null,
                            modifier = Modifier.size(20.dp)
                        )
                        Spacer(modifier = Modifier.width(8.dp))
                        Text(
                            text = "Preview Update Popup",
                            style = MaterialTheme.typography.titleSmall,
                            fontWeight = FontWeight.ExtraBold
                        )
                    }
                }
            }
        }
    }

    if (showPreviewDialog) {
        val previewCode = (versionCodeInput.trim().toIntOrNull() ?: (BuildConfig.VERSION_CODE + 1))
            .coerceAtLeast(1)
        val previewName = versionNameInput.trim().ifBlank { "${BuildConfig.VERSION_NAME}.1" }
        val previewUrl = updateUrlInput.trim().ifBlank { DEFAULT_UPDATE_APK_URL }
        val previewNotes = releaseNotesInput.trim().ifBlank { DEFAULT_UPDATE_RELEASE_NOTES }
        InAppUpdateDialog(
            config = AppUpdateConfig(
                versionCode = previewCode,
                versionName = previewName,
                updateUrl = previewUrl,
                releaseNotes = previewNotes,
                forceUpdate = forceUpdate
            ),
            onLater = { showPreviewDialog = false },
            onOpenUrlError = { err ->
                showPreviewDialog = false
                errorMessage = err
            },
            isPreview = true
        )
    }
}
