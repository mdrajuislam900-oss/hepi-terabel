package com.example.ui.screens

import androidx.activity.compose.BackHandler
import androidx.compose.animation.AnimatedContent
import androidx.compose.animation.core.tween
import androidx.compose.animation.fadeIn
import androidx.compose.animation.fadeOut
import androidx.compose.animation.togetherWith
import androidx.compose.foundation.Image
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.WindowInsets
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.imePadding
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.safeDrawing
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.layout.widthIn
import androidx.compose.foundation.layout.windowInsetsPadding
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.rounded.ArrowBack
import androidx.compose.material.icons.automirrored.rounded.ArrowForward
import androidx.compose.material.icons.rounded.AdminPanelSettings
import androidx.compose.material.icons.rounded.Badge
import androidx.compose.material.icons.rounded.CheckCircle
import androidx.compose.material.icons.rounded.Close
import androidx.compose.material.icons.rounded.Lock
import androidx.compose.material.icons.rounded.Person
import androidx.compose.material.icons.rounded.PhoneAndroid
import androidx.compose.material.icons.rounded.Sms
import androidx.compose.material.icons.rounded.SportsMotorsports
import androidx.compose.material.icons.rounded.TwoWheeler
import androidx.compose.material.icons.rounded.VerifiedUser
import androidx.compose.material.icons.rounded.Visibility
import androidx.compose.material.icons.rounded.VisibilityOff
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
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
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.input.KeyboardType
import androidx.compose.ui.text.input.PasswordVisualTransformation
import androidx.compose.ui.text.input.VisualTransformation
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.compose.ui.window.Dialog
import androidx.compose.ui.window.DialogProperties
import com.example.R
import com.example.data.model.UserRole
import com.example.ui.LoginDraft
import com.example.ui.components.BrandLogoMark
import com.example.ui.theme.BrandBlack
import com.example.ui.theme.BrandMuted
import com.example.ui.theme.BrandYellow
import com.example.ui.theme.BrandYellowSoft
import com.example.ui.theme.JetBrainsMonoFamily
import com.example.ui.theme.OutlineLight
import com.example.ui.theme.StatusRed
import com.example.ui.theme.SurfaceCard
import com.example.ui.theme.SurfacePage
import com.example.ui.theme.SurfaceVariantLight

@Composable
fun LoginScreen(
    draft: LoginDraft,
    onNameChange: (String) -> Unit,
    onPhoneChange: (String) -> Unit,
    onRoleSelect: (UserRole) -> Unit,
    onSendOtp: () -> Unit,
    onResendOtp: () -> Unit,
    onOtpChange: (String) -> Unit,
    onVerifyOtp: () -> Unit,
    onBackToCredentials: () -> Unit,
    onAdminIdChange: (String) -> Unit,
    onAdminPasswordChange: (String) -> Unit,
    onAdminSignIn: () -> Unit,
    onDismissAdminModal: () -> Unit,
    onLogoSecretTap: () -> Unit = {},
    modifier: Modifier = Modifier
) {
    if (draft.isOtpStep) {
        BackHandler { onBackToCredentials() }
    }

    Box(
        modifier = modifier
            .fillMaxSize()
            .background(SurfacePage)
            .windowInsetsPadding(WindowInsets.safeDrawing)
            .imePadding(),
        contentAlignment = Alignment.TopCenter
    ) {
        Column(
            modifier = Modifier
                .fillMaxSize()
                .widthIn(max = 560.dp)
                .verticalScroll(rememberScrollState())
                .padding(horizontal = 20.dp, vertical = 16.dp),
            verticalArrangement = Arrangement.spacedBy(20.dp)
        ) {
            // Top Branding Row
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically
            ) {
                BrandLogoMark(onSecretMultiTap = onLogoSecretTap)
                Surface(
                    shape = RoundedCornerShape(50),
                    color = BrandYellowSoft
                ) {
                    Row(
                        modifier = Modifier.padding(horizontal = 10.dp, vertical = 6.dp),
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.spacedBy(4.dp)
                    ) {
                        Icon(
                            imageVector = Icons.Rounded.VerifiedUser,
                            contentDescription = "OTP protected",
                            tint = BrandBlack,
                            modifier = Modifier.size(13.dp)
                        )
                        Text(
                            text = "OTP LOGIN",
                            style = MaterialTheme.typography.labelSmall,
                            color = BrandBlack,
                            letterSpacing = 0.8.sp
                        )
                    }
                }
            }

            // Hero Card with Illustration
            Box(
                modifier = Modifier
                    .fillMaxWidth()
                    .height(176.dp)
                    .clip(RoundedCornerShape(26.dp))
                    .background(BrandBlack)
            ) {
                Image(
                    painter = painterResource(id = R.drawable.img_welcome_hero),
                    contentDescription = "Hepi Terabel bike taxi and auto city ride illustration",
                    contentScale = ContentScale.Crop,
                    modifier = Modifier.fillMaxSize()
                )
                Box(
                    modifier = Modifier
                        .fillMaxSize()
                        .background(
                            Brush.verticalGradient(
                                colors = listOf(
                                    Color.Transparent,
                                    BrandBlack.copy(alpha = 0.88f)
                                ),
                                startY = 60f
                            )
                        )
                )
                Column(
                    modifier = Modifier
                        .align(Alignment.BottomStart)
                        .padding(18.dp)
                ) {
                    Text(
                        text = "Ride smart.\nMove happy.",
                        style = MaterialTheme.typography.headlineMedium,
                        color = Color.White,
                        lineHeight = 28.sp
                    )
                    Spacer(modifier = Modifier.height(4.dp))
                    Text(
                        text = stringResource(R.string.brand_tagline),
                        style = MaterialTheme.typography.bodySmall,
                        color = BrandYellow
                    )
                }
            }

            // Main Interactive Card (Credentials / OTP)
            Surface(
                modifier = Modifier.fillMaxWidth(),
                shape = RoundedCornerShape(24.dp),
                color = SurfaceCard,
                shadowElevation = 2.dp
            ) {
                AnimatedContent(
                    targetState = if (draft.isOtpStep) "OTP" else "USER",
                    transitionSpec = {
                        fadeIn(animationSpec = tween(220)) togetherWith fadeOut(animationSpec = tween(180))
                    },
                    label = "login_step"
                ) { step ->
                    when (step) {
                        "OTP" -> OtpVerificationContent(
                            draft = draft,
                            onOtpChange = onOtpChange,
                            onVerifyOtp = onVerifyOtp,
                            onResendOtp = onResendOtp,
                            onBackToCredentials = onBackToCredentials
                        )

                        else -> CredentialsFormContent(
                            draft = draft,
                            onNameChange = onNameChange,
                            onPhoneChange = onPhoneChange,
                            onRoleSelect = onRoleSelect,
                            onSendOtp = onSendOtp
                        )
                    }
                }
            }

            Spacer(modifier = Modifier.height(8.dp))
        }
    }

    if (draft.isAdminModalOpen) {
        AdminLoginModalDialog(
            draft = draft,
            onAdminIdChange = onAdminIdChange,
            onAdminPasswordChange = onAdminPasswordChange,
            onAdminSignIn = onAdminSignIn,
            onDismiss = onDismissAdminModal
        )
    }
}

@Composable
private fun RoleSelectorRow(
    selectedRole: UserRole,
    onRoleSelect: (UserRole) -> Unit
) {
    Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
        Text(
            text = "Choose your role",
            style = MaterialTheme.typography.labelLarge,
            color = BrandBlack
        )
        Row(
            modifier = Modifier.fillMaxWidth(),
            horizontalArrangement = Arrangement.spacedBy(12.dp)
        ) {
            RoleOptionCard(
                title = stringResource(R.string.role_rider_title),
                subtitle = stringResource(R.string.role_rider_subtitle),
                icon = Icons.Rounded.TwoWheeler,
                selected = selectedRole == UserRole.RIDER,
                onClick = { onRoleSelect(UserRole.RIDER) },
                modifier = Modifier
                    .weight(1f)
                    .testTag("role_rider_card")
            )
            RoleOptionCard(
                title = stringResource(R.string.role_captain_title),
                subtitle = stringResource(R.string.role_captain_subtitle),
                icon = Icons.Rounded.SportsMotorsports,
                selected = selectedRole == UserRole.CAPTAIN,
                onClick = { onRoleSelect(UserRole.CAPTAIN) },
                modifier = Modifier
                    .weight(1f)
                    .testTag("role_captain_card")
            )
        }
    }
}

@Composable
private fun CredentialsFormContent(
    draft: LoginDraft,
    onNameChange: (String) -> Unit,
    onPhoneChange: (String) -> Unit,
    onRoleSelect: (UserRole) -> Unit,
    onSendOtp: () -> Unit
) {
    Column(
        modifier = Modifier
            .fillMaxWidth()
            .padding(20.dp),
        verticalArrangement = Arrangement.spacedBy(16.dp)
    ) {
        Column(verticalArrangement = Arrangement.spacedBy(4.dp)) {
            Text(
                text = "Welcome to Hepi Terabel",
                style = MaterialTheme.typography.headlineMedium,
                color = BrandBlack
            )
            Text(
                text = stringResource(R.string.login_subtitle),
                style = MaterialTheme.typography.bodyMedium,
                color = BrandMuted
            )
        }

        RoleSelectorRow(
            selectedRole = draft.role,
            onRoleSelect = onRoleSelect
        )

        OutlinedTextField(
            value = draft.name,
            onValueChange = onNameChange,
            label = { Text("Full Name") },
            placeholder = { Text("e.g., Rahul Sharma") },
            singleLine = true,
            leadingIcon = {
                Icon(
                    imageVector = Icons.Rounded.Person,
                    contentDescription = "Name icon",
                    tint = BrandBlack
                )
            },
            shape = RoundedCornerShape(16.dp),
            colors = OutlinedTextFieldDefaults.colors(
                focusedBorderColor = BrandBlack,
                unfocusedBorderColor = OutlineLight,
                focusedContainerColor = SurfaceVariantLight.copy(alpha = 0.5f),
                unfocusedContainerColor = SurfaceVariantLight.copy(alpha = 0.5f),
                cursorColor = BrandBlack
            ),
            modifier = Modifier
                .fillMaxWidth()
                .testTag("login_name_input")
        )

        OutlinedTextField(
            value = draft.phone,
            onValueChange = onPhoneChange,
            label = { Text("Mobile Number") },
            placeholder = { Text("10-digit number") },
            singleLine = true,
            keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Number),
            leadingIcon = {
                Icon(
                    imageVector = Icons.Rounded.PhoneAndroid,
                    contentDescription = "Phone icon",
                    tint = BrandBlack
                )
            },
            prefix = {
                Text(
                    text = "+91  ",
                    fontWeight = FontWeight.Bold,
                    color = BrandBlack
                )
            },
            shape = RoundedCornerShape(16.dp),
            colors = OutlinedTextFieldDefaults.colors(
                focusedBorderColor = BrandBlack,
                unfocusedBorderColor = OutlineLight,
                focusedContainerColor = SurfaceVariantLight.copy(alpha = 0.5f),
                unfocusedContainerColor = SurfaceVariantLight.copy(alpha = 0.5f),
                cursorColor = BrandBlack
            ),
            modifier = Modifier
                .fillMaxWidth()
                .testTag("login_phone_input")
        )

        draft.errorMessage?.let { error ->
            Surface(
                shape = RoundedCornerShape(12.dp),
                color = StatusRed.copy(alpha = 0.09f),
                modifier = Modifier.fillMaxWidth()
            ) {
                Text(
                    text = error,
                    style = MaterialTheme.typography.bodySmall,
                    color = StatusRed,
                    fontWeight = FontWeight.SemiBold,
                    modifier = Modifier.padding(horizontal = 12.dp, vertical = 10.dp)
                )
            }
        }

        Button(
            onClick = onSendOtp,
            enabled = !draft.isSendingOtp,
            shape = RoundedCornerShape(16.dp),
            colors = ButtonDefaults.buttonColors(
                containerColor = BrandYellow,
                contentColor = BrandBlack,
                disabledContainerColor = BrandYellow.copy(alpha = 0.6f),
                disabledContentColor = BrandBlack.copy(alpha = 0.7f)
            ),
            modifier = Modifier
                .fillMaxWidth()
                .height(54.dp)
                .testTag("send_otp_button")
        ) {
            if (draft.isSendingOtp) {
                CircularProgressIndicator(
                    color = BrandBlack,
                    strokeWidth = 2.5.dp,
                    modifier = Modifier.size(18.dp)
                )
                Spacer(modifier = Modifier.width(10.dp))
                Text(
                    text = stringResource(R.string.btn_sending_otp),
                    style = MaterialTheme.typography.labelLarge
                )
            } else {
                Text(
                    text = stringResource(R.string.btn_send_otp),
                    style = MaterialTheme.typography.labelLarge
                )
                Spacer(modifier = Modifier.width(8.dp))
                Icon(
                    imageVector = Icons.AutoMirrored.Rounded.ArrowForward,
                    contentDescription = null,
                    modifier = Modifier.size(18.dp)
                )
            }
        }
    }
}

@Composable
private fun AdminLoginModalDialog(
    draft: LoginDraft,
    onAdminIdChange: (String) -> Unit,
    onAdminPasswordChange: (String) -> Unit,
    onAdminSignIn: () -> Unit,
    onDismiss: () -> Unit
) {
    var passwordVisible by remember { mutableStateOf(false) }

    Dialog(
        onDismissRequest = onDismiss,
        properties = DialogProperties(usePlatformDefaultWidth = false)
    ) {
        Surface(
            modifier = Modifier
                .fillMaxWidth()
                .padding(horizontal = 20.dp)
                .widthIn(max = 460.dp)
                .testTag("admin_login_modal"),
            shape = RoundedCornerShape(24.dp),
            color = SurfaceCard,
            shadowElevation = 8.dp
        ) {
            Column(
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(20.dp),
                verticalArrangement = Arrangement.spacedBy(16.dp)
            ) {
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.SpaceBetween,
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Row(
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.spacedBy(10.dp),
                        modifier = Modifier.weight(1f)
                    ) {
                        Box(
                            modifier = Modifier
                                .size(40.dp)
                                .clip(CircleShape)
                                .background(BrandBlack),
                            contentAlignment = Alignment.Center
                        ) {
                            Icon(
                                imageVector = Icons.Rounded.AdminPanelSettings,
                                contentDescription = "Admin verification",
                                tint = BrandYellow,
                                modifier = Modifier.size(22.dp)
                            )
                        }
                        Column {
                            Text(
                                text = "Admin Sign In",
                                style = MaterialTheme.typography.titleLarge,
                                fontWeight = FontWeight.Bold,
                                color = BrandBlack
                            )
                            Text(
                                text = "Platform Control Center",
                                style = MaterialTheme.typography.bodySmall,
                                color = BrandMuted
                            )
                        }
                    }
                    IconButton(
                        onClick = onDismiss,
                        modifier = Modifier.testTag("admin_modal_close_button")
                    ) {
                        Icon(
                            imageVector = Icons.Rounded.Close,
                            contentDescription = "Close Admin login modal",
                            tint = BrandMuted
                        )
                    }
                }

                Text(
                    text = "Enter your Admin ID and password to manage Hepi Terabel.",
                    style = MaterialTheme.typography.bodyMedium,
                    color = BrandMuted
                )

                OutlinedTextField(
                    value = draft.adminId,
                    onValueChange = onAdminIdChange,
                    label = { Text("Admin ID") },
                    placeholder = { Text("Enter Admin ID") },
                    singleLine = true,
                    keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Number),
                    leadingIcon = {
                        Icon(
                            imageVector = Icons.Rounded.Badge,
                            contentDescription = "Admin ID icon",
                            tint = BrandBlack
                        )
                    },
                    shape = RoundedCornerShape(16.dp),
                    colors = OutlinedTextFieldDefaults.colors(
                        focusedBorderColor = BrandBlack,
                        unfocusedBorderColor = OutlineLight,
                        focusedContainerColor = SurfaceVariantLight.copy(alpha = 0.5f),
                        unfocusedContainerColor = SurfaceVariantLight.copy(alpha = 0.5f),
                        cursorColor = BrandBlack
                    ),
                    modifier = Modifier
                        .fillMaxWidth()
                        .testTag("admin_id_input")
                )

                OutlinedTextField(
                    value = draft.adminPassword,
                    onValueChange = onAdminPasswordChange,
                    label = { Text("Password") },
                    placeholder = { Text("Enter password") },
                    singleLine = true,
                    visualTransformation = if (passwordVisible) VisualTransformation.None else PasswordVisualTransformation(),
                    keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Password),
                    leadingIcon = {
                        Icon(
                            imageVector = Icons.Rounded.Lock,
                            contentDescription = "Password icon",
                            tint = BrandBlack
                        )
                    },
                    trailingIcon = {
                        IconButton(
                            onClick = { passwordVisible = !passwordVisible },
                            modifier = Modifier.testTag("admin_password_toggle")
                        ) {
                            Icon(
                                imageVector = if (passwordVisible) Icons.Rounded.VisibilityOff else Icons.Rounded.Visibility,
                                contentDescription = if (passwordVisible) "Hide password" else "Show password",
                                tint = BrandMuted
                            )
                        }
                    },
                    shape = RoundedCornerShape(16.dp),
                    colors = OutlinedTextFieldDefaults.colors(
                        focusedBorderColor = BrandBlack,
                        unfocusedBorderColor = OutlineLight,
                        focusedContainerColor = SurfaceVariantLight.copy(alpha = 0.5f),
                        unfocusedContainerColor = SurfaceVariantLight.copy(alpha = 0.5f),
                        cursorColor = BrandBlack
                    ),
                    modifier = Modifier
                        .fillMaxWidth()
                        .testTag("admin_password_input")
                )

                draft.adminErrorMessage?.let { error ->
                    Surface(
                        shape = RoundedCornerShape(12.dp),
                        color = StatusRed.copy(alpha = 0.1f),
                        modifier = Modifier.fillMaxWidth()
                    ) {
                        Text(
                            text = error,
                            style = MaterialTheme.typography.bodySmall,
                            color = StatusRed,
                            fontWeight = FontWeight.SemiBold,
                            modifier = Modifier.padding(horizontal = 12.dp, vertical = 8.dp)
                        )
                    }
                }

                Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                    Button(
                        onClick = onAdminSignIn,
                        shape = RoundedCornerShape(16.dp),
                        colors = ButtonDefaults.buttonColors(
                            containerColor = BrandBlack,
                            contentColor = BrandYellow
                        ),
                        modifier = Modifier
                            .fillMaxWidth()
                            .height(54.dp)
                            .testTag("admin_login_button")
                    ) {
                        Icon(
                            imageVector = Icons.Rounded.AdminPanelSettings,
                            contentDescription = null,
                            modifier = Modifier.size(20.dp)
                        )
                        Spacer(modifier = Modifier.width(8.dp))
                        Text(
                            text = "Sign In as Admin",
                            style = MaterialTheme.typography.labelLarge
                        )
                    }

                    TextButton(
                        onClick = onDismiss,
                        modifier = Modifier
                            .fillMaxWidth()
                            .height(48.dp)
                            .testTag("admin_modal_cancel_button")
                    ) {
                        Text(
                            text = "Cancel",
                            color = BrandMuted,
                            style = MaterialTheme.typography.labelLarge
                        )
                    }
                }
            }
        }
    }
}

@Composable
private fun OtpVerificationContent(
    draft: LoginDraft,
    onOtpChange: (String) -> Unit,
    onVerifyOtp: () -> Unit,
    onResendOtp: () -> Unit,
    onBackToCredentials: () -> Unit
) {
    Column(
        modifier = Modifier
            .fillMaxWidth()
            .padding(20.dp),
        verticalArrangement = Arrangement.spacedBy(16.dp)
    ) {
        Row(
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.spacedBy(4.dp)
        ) {
            IconButton(
                onClick = onBackToCredentials,
                enabled = !draft.isVerifyingOtp,
                modifier = Modifier.testTag("otp_back_button")
            ) {
                Icon(
                    imageVector = Icons.AutoMirrored.Rounded.ArrowBack,
                    contentDescription = "Back to mobile number",
                    tint = BrandBlack
                )
            }
            Column {
                Text(
                    text = "Verify Hepi Terabel OTP",
                    style = MaterialTheme.typography.headlineSmall,
                    fontWeight = FontWeight.Bold,
                    color = BrandBlack
                )
                Text(
                    text = "Sent to +91 ${draft.phone} · ${draft.role.label} mode",
                    style = MaterialTheme.typography.bodySmall,
                    color = BrandMuted
                )
            }
        }

        Surface(
            shape = RoundedCornerShape(14.dp),
            color = BrandYellowSoft,
            modifier = Modifier.fillMaxWidth()
        ) {
            Row(
                modifier = Modifier.padding(horizontal = 14.dp, vertical = 10.dp),
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.spacedBy(10.dp)
            ) {
                Icon(
                    imageVector = Icons.Rounded.Sms,
                    contentDescription = "SMS verification",
                    tint = BrandBlack,
                    modifier = Modifier.size(18.dp)
                )
                Text(
                    text = stringResource(R.string.otp_verification_prompt),
                    style = MaterialTheme.typography.bodySmall,
                    color = BrandBlack,
                    fontWeight = FontWeight.Medium
                )
            }
        }

        OutlinedTextField(
            value = draft.otpDigits,
            onValueChange = onOtpChange,
            enabled = !draft.isVerifyingOtp,
            placeholder = {
                Text(
                    text = "● ● ● ● ● ●",
                    modifier = Modifier.fillMaxWidth(),
                    textAlign = TextAlign.Center,
                    color = OutlineLight
                )
            },
            singleLine = true,
            keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Number),
            textStyle = MaterialTheme.typography.headlineMedium.copy(
                fontFamily = JetBrainsMonoFamily,
                letterSpacing = 10.sp,
                textAlign = TextAlign.Center,
                color = BrandBlack
            ),
            shape = RoundedCornerShape(18.dp),
            colors = OutlinedTextFieldDefaults.colors(
                focusedBorderColor = BrandBlack,
                unfocusedBorderColor = OutlineLight,
                focusedContainerColor = SurfaceVariantLight,
                unfocusedContainerColor = SurfaceVariantLight,
                cursorColor = BrandBlack
            ),
            modifier = Modifier
                .fillMaxWidth()
                .testTag("login_otp_input")
        )

        draft.errorMessage?.let { error ->
            Surface(
                shape = RoundedCornerShape(12.dp),
                color = StatusRed.copy(alpha = 0.09f),
                modifier = Modifier.fillMaxWidth()
            ) {
                Text(
                    text = error,
                    style = MaterialTheme.typography.bodySmall,
                    color = StatusRed,
                    fontWeight = FontWeight.SemiBold,
                    modifier = Modifier.padding(horizontal = 12.dp, vertical = 10.dp)
                )
            }
        }

        Button(
            onClick = onVerifyOtp,
            enabled = !draft.isVerifyingOtp && !draft.isSendingOtp && draft.otpDigits.length == 6,
            shape = RoundedCornerShape(16.dp),
            colors = ButtonDefaults.buttonColors(
                containerColor = BrandBlack,
                contentColor = BrandYellow,
                disabledContainerColor = BrandBlack.copy(alpha = 0.45f),
                disabledContentColor = BrandYellow.copy(alpha = 0.7f)
            ),
            modifier = Modifier
                .fillMaxWidth()
                .height(54.dp)
                .testTag("verify_login_button")
        ) {
            if (draft.isVerifyingOtp) {
                CircularProgressIndicator(
                    color = BrandYellow,
                    strokeWidth = 2.5.dp,
                    modifier = Modifier.size(18.dp)
                )
                Spacer(modifier = Modifier.width(10.dp))
                Text(
                    text = stringResource(R.string.btn_verifying_otp),
                    style = MaterialTheme.typography.labelLarge
                )
            } else {
                Text(
                    text = stringResource(R.string.btn_verify_login),
                    style = MaterialTheme.typography.labelLarge
                )
                Spacer(modifier = Modifier.width(8.dp))
                Icon(
                    imageVector = Icons.Rounded.CheckCircle,
                    contentDescription = null,
                    modifier = Modifier.size(18.dp)
                )
            }
        }

        Row(
            modifier = Modifier.fillMaxWidth(),
            horizontalArrangement = Arrangement.SpaceBetween,
            verticalAlignment = Alignment.CenterVertically
        ) {
            Text(
                text = "Didn't receive SMS?",
                style = MaterialTheme.typography.bodySmall,
                color = BrandMuted
            )
            if (draft.resendSecondsRemaining > 0) {
                Text(
                    text = "Resend OTP in ${draft.resendSecondsRemaining}s",
                    style = MaterialTheme.typography.labelMedium,
                    fontWeight = FontWeight.SemiBold,
                    color = BrandMuted,
                    modifier = Modifier
                        .padding(vertical = 12.dp, horizontal = 4.dp)
                        .testTag("resend_otp_countdown")
                )
            } else {
                TextButton(
                    onClick = onResendOtp,
                    enabled = !draft.isSendingOtp && !draft.isVerifyingOtp,
                    modifier = Modifier
                        .height(48.dp)
                        .testTag("resend_otp_button")
                ) {
                    Text(
                        text = if (draft.isSendingOtp) "Sending OTP…" else stringResource(R.string.btn_resend_otp),
                        style = MaterialTheme.typography.labelLarge,
                        fontWeight = FontWeight.Bold,
                        color = BrandBlack
                    )
                }
            }
        }
    }
}

@Composable
private fun RoleOptionCard(
    title: String,
    subtitle: String,
    icon: ImageVector,
    selected: Boolean,
    onClick: () -> Unit,
    modifier: Modifier = Modifier
) {
    val bg = if (selected) BrandYellow else SurfaceVariantLight
    val borderColor = if (selected) BrandBlack else OutlineLight
    val iconBg = if (selected) BrandBlack else Color.White
    val iconTint = if (selected) BrandYellow else BrandBlack
    val textColor = BrandBlack
    val subColor = if (selected) BrandBlack.copy(alpha = 0.78f) else BrandMuted

    Surface(
        modifier = modifier
            .clip(RoundedCornerShape(16.dp))
            .border(
                width = if (selected) 2.dp else 1.dp,
                color = borderColor,
                shape = RoundedCornerShape(16.dp)
            )
            .clickable(onClick = onClick),
        color = bg,
        shape = RoundedCornerShape(16.dp)
    ) {
        Column(
            modifier = Modifier.padding(horizontal = 10.dp, vertical = 12.dp),
            verticalArrangement = Arrangement.spacedBy(6.dp),
            horizontalAlignment = Alignment.CenterHorizontally
        ) {
            Box(
                modifier = Modifier
                    .size(34.dp)
                    .clip(CircleShape)
                    .background(iconBg),
                contentAlignment = Alignment.Center
            ) {
                Icon(
                    imageVector = icon,
                    contentDescription = title,
                    tint = iconTint,
                    modifier = Modifier.size(19.dp)
                )
            }
            Column(horizontalAlignment = Alignment.CenterHorizontally) {
                Text(
                    text = title,
                    style = MaterialTheme.typography.titleSmall,
                    fontWeight = FontWeight.Bold,
                    color = textColor,
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis
                )
                Text(
                    text = subtitle,
                    style = MaterialTheme.typography.labelSmall,
                    color = subColor,
                    maxLines = 1
                )
            }
        }
    }
}
