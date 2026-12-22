package com.example.ui.screens

import androidx.compose.animation.AnimatedVisibility
import androidx.compose.animation.fadeIn
import androidx.compose.animation.fadeOut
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
import androidx.compose.material.icons.automirrored.rounded.ArrowForward
import androidx.compose.material.icons.rounded.AdminPanelSettings
import androidx.compose.material.icons.rounded.Badge
import androidx.compose.material.icons.rounded.Close
import androidx.compose.material.icons.rounded.Email
import androidx.compose.material.icons.rounded.Lock
import androidx.compose.material.icons.rounded.Person
import androidx.compose.material.icons.rounded.PhoneAndroid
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
import com.example.ui.theme.OutlineLight
import androidx.compose.material.icons.rounded.CheckCircle
import com.example.ui.theme.StatusGreen
import com.example.ui.theme.StatusGreenSoft
import com.example.ui.theme.StatusRed
import com.example.ui.theme.SurfaceCard
import com.example.ui.theme.SurfacePage
import com.example.ui.theme.SurfaceVariantLight

import androidx.compose.runtime.LaunchedEffect
import com.example.ui.StaffAuthTab
import kotlinx.coroutines.delay

@Composable
fun LoginScreen(
    draft: LoginDraft,
    onSelectAuthMode: (Boolean) -> Unit,
    onNameChange: (String) -> Unit,
    onPhoneChange: (String) -> Unit,
    onEmailChange: (String) -> Unit,
    onPasswordChange: (String) -> Unit,
    onRoleSelect: (UserRole) -> Unit,
    onSubmitAuth: () -> Unit,
    onAdminIdChange: (String) -> Unit,
    onAdminPasswordChange: (String) -> Unit,
    onAdminSignIn: () -> Unit,
    onDismissAdminModal: () -> Unit,
    onLogoSecretTap: () -> Unit = {},
    onOpenForgotPassword: () -> Unit = {},
    onDismissForgotPassword: () -> Unit = {},
    onForgotPasswordPhoneChange: (String) -> Unit = {},
    onSubmitForgotPassword: () -> Unit = {},
    onSelectStaffAuthTab: (StaffAuthTab) -> Unit = {},
    onStaffEmailChange: (String) -> Unit = {},
    onStaffPhoneChange: (String) -> Unit = {},
    onStaffPasswordChange: (String) -> Unit = {},
    onSubmitStaffAuth: () -> Unit = {},
    onDismissStaffAuthModal: () -> Unit = {},
    onOpenDistributorKycFromStaff: () -> Unit = {},
    modifier: Modifier = Modifier
) {
    var passwordVisible by remember { mutableStateOf(false) }
    var remainingLogoTaps by remember { mutableStateOf<Int?>(null) }

    LaunchedEffect(remainingLogoTaps) {
        if (remainingLogoTaps != null) {
            delay(2_500L)
            remainingLogoTaps = null
        }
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
            // Top Branding Row (5 taps on logo within 2.5s opens hidden Restricted Access modal)
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically
            ) {
                Column(verticalArrangement = Arrangement.spacedBy(2.dp)) {
                    BrandLogoMark(
                        modifier = Modifier.testTag("logo_trigger"),
                        tapWindowMillis = 2_500L,
                        onSecretMultiTap = {
                            remainingLogoTaps = null
                            onLogoSecretTap()
                        },
                        onSecretTapProgress = { remaining ->
                            // Show subtle hint only on taps 2–4 (remaining == 3, 2, or 1)
                            remainingLogoTaps = if (remaining in 1..3) remaining else null
                        }
                    )
                    AnimatedVisibility(
                        visible = remainingLogoTaps != null,
                        enter = fadeIn(),
                        exit = fadeOut()
                    ) {
                        val rem = remainingLogoTaps ?: 0
                        Text(
                            text = "$rem more tap${if (rem == 1) "" else "s"}...",
                            style = MaterialTheme.typography.labelSmall,
                            color = BrandMuted.copy(alpha = 0.72f),
                            modifier = Modifier
                                .padding(start = 60.dp)
                                .testTag("logo_tap_hint")
                        )
                    }
                }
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
                            contentDescription = "No OTP required login",
                            tint = BrandBlack,
                            modifier = Modifier.size(13.dp)
                        )
                        Text(
                            text = "NO OTP LOGIN",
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
                    .height(168.dp)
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
                                startY = 56f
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

            // Main Email/Password Auth Card
            Surface(
                modifier = Modifier.fillMaxWidth(),
                shape = RoundedCornerShape(24.dp),
                color = SurfaceCard,
                shadowElevation = 2.dp
            ) {
                Column(
                    modifier = Modifier
                        .fillMaxWidth()
                        .padding(20.dp),
                    verticalArrangement = Arrangement.spacedBy(16.dp)
                ) {
                    Column(verticalArrangement = Arrangement.spacedBy(4.dp)) {
                        Text(
                            text = if (draft.isCreateAccount) {
                                "Create your account"
                            } else {
                                "Welcome to Hepi Terabel"
                            },
                            style = MaterialTheme.typography.headlineMedium,
                            color = BrandBlack
                        )
                        Text(
                            text = stringResource(R.string.login_subtitle),
                            style = MaterialTheme.typography.bodyMedium,
                            color = BrandMuted
                        )
                    }

                    // Toggle between "Login" and "Create Account"
                    AuthModeToggle(
                        isCreateAccount = draft.isCreateAccount,
                        enabled = !draft.isLoading,
                        onSelect = onSelectAuthMode
                    )

                    // Main Role Selector (Rider / Captain only — Admin & Distributor live behind 5-tap logo)
                    RoleSelectorRow(
                        selectedRole = draft.role,
                        showAdminOption = false,
                        onRoleSelect = onRoleSelect
                    )

                    // Optional Full Name — shown ONLY on Create Account
                    AnimatedVisibility(
                        visible = draft.isCreateAccount,
                        enter = fadeIn(),
                        exit = fadeOut()
                    ) {
                        OutlinedTextField(
                            value = draft.name,
                            onValueChange = onNameChange,
                            enabled = !draft.isLoading,
                            label = { Text("Full Name (Optional)") },
                            placeholder = { Text("e.g., Rahul Sharma") },
                            singleLine = true,
                            leadingIcon = {
                                Icon(
                                    imageVector = Icons.Rounded.Person,
                                    contentDescription = "Full name icon",
                                    tint = BrandBlack
                                )
                            },
                            shape = RoundedCornerShape(16.dp),
                            colors = authTextFieldColors(),
                            modifier = Modifier
                                .fillMaxWidth()
                                .testTag("login_name_input")
                        )
                    }

                    // +91 Mobile Number (10 digits, numeric only, NO OTP) — used on BOTH Login and Create Account
                    OutlinedTextField(
                        value = draft.phone,
                        onValueChange = onPhoneChange,
                        enabled = !draft.isLoading,
                        label = { Text("Mobile Number") },
                        placeholder = { Text("10-digit mobile number") },
                        singleLine = true,
                        keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Number),
                        leadingIcon = {
                            Icon(
                                imageVector = Icons.Rounded.PhoneAndroid,
                                contentDescription = "Mobile number icon",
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
                        colors = authTextFieldColors(),
                        modifier = Modifier
                            .fillMaxWidth()
                            .testTag("login_phone_input")
                    )

                    // Recovery Email — shown ONLY on Create Account
                    AnimatedVisibility(
                        visible = draft.isCreateAccount,
                        enter = fadeIn(),
                        exit = fadeOut()
                    ) {
                        Column(verticalArrangement = Arrangement.spacedBy(4.dp)) {
                            OutlinedTextField(
                                value = draft.email,
                                onValueChange = onEmailChange,
                                enabled = !draft.isLoading,
                                label = { Text("Recovery Email") },
                                placeholder = { Text("you@example.com") },
                                singleLine = true,
                                keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Email),
                                leadingIcon = {
                                    Icon(
                                        imageVector = Icons.Rounded.Email,
                                        contentDescription = "Recovery email icon",
                                        tint = BrandBlack
                                    )
                                },
                                shape = RoundedCornerShape(16.dp),
                                colors = authTextFieldColors(),
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .testTag("login_email_input")
                            )
                            Text(
                                text = "Used for free login lookup and password reset links (no SMS OTP needed).",
                                style = MaterialTheme.typography.labelSmall,
                                color = BrandMuted,
                                modifier = Modifier.padding(horizontal = 4.dp)
                            )
                        }
                    }

                    // Password Field (+ right-aligned "Forgot Password?" on Login mode)
                    Column(modifier = Modifier.fillMaxWidth()) {
                        OutlinedTextField(
                            value = draft.password,
                            onValueChange = onPasswordChange,
                            enabled = !draft.isLoading,
                            label = { Text("Password") },
                            placeholder = {
                                Text(
                                    if (draft.isCreateAccount) "Minimum 6 characters"
                                    else "Enter your password"
                                )
                            },
                            singleLine = true,
                            visualTransformation = if (passwordVisible) {
                                VisualTransformation.None
                            } else {
                                PasswordVisualTransformation()
                            },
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
                                    modifier = Modifier.testTag("login_password_toggle")
                                ) {
                                    Icon(
                                        imageVector = if (passwordVisible) {
                                            Icons.Rounded.VisibilityOff
                                        } else {
                                            Icons.Rounded.Visibility
                                        },
                                        contentDescription = if (passwordVisible) {
                                            "Hide password"
                                        } else {
                                            "Show password"
                                        },
                                        tint = BrandMuted
                                    )
                                }
                            },
                            shape = RoundedCornerShape(16.dp),
                            colors = authTextFieldColors(),
                            modifier = Modifier
                                .fillMaxWidth()
                                .testTag("login_password_input")
                        )

                        if (!draft.isCreateAccount) {
                            Box(
                                modifier = Modifier.fillMaxWidth(),
                                contentAlignment = Alignment.CenterEnd
                            ) {
                                TextButton(
                                    onClick = onOpenForgotPassword,
                                    enabled = !draft.isLoading,
                                    modifier = Modifier
                                        .height(48.dp)
                                        .testTag("login_forgot_password_button")
                                ) {
                                    Text(
                                        text = "Forgot Password?",
                                        style = MaterialTheme.typography.labelMedium,
                                        fontWeight = FontWeight.Bold,
                                        color = BrandBlack
                                    )
                                }
                            }
                        }
                    }

                    draft.errorMessage?.let { error ->
                        Surface(
                            shape = RoundedCornerShape(12.dp),
                            color = StatusRed.copy(alpha = 0.09f),
                            modifier = Modifier
                                .fillMaxWidth()
                                .testTag("login_error_banner")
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

                    val isDarkSubmitButton = draft.isCreateAccount
                    Button(
                        onClick = onSubmitAuth,
                        enabled = !draft.isLoading,
                        shape = RoundedCornerShape(16.dp),
                        colors = ButtonDefaults.buttonColors(
                            containerColor = if (isDarkSubmitButton) BrandBlack else BrandYellow,
                            contentColor = if (isDarkSubmitButton) BrandYellow else BrandBlack,
                            disabledContainerColor = if (isDarkSubmitButton) {
                                BrandBlack.copy(alpha = 0.55f)
                            } else {
                                BrandYellow.copy(alpha = 0.6f)
                            },
                            disabledContentColor = if (isDarkSubmitButton) {
                                BrandYellow.copy(alpha = 0.8f)
                            } else {
                                BrandBlack.copy(alpha = 0.7f)
                            }
                        ),
                        modifier = Modifier
                            .fillMaxWidth()
                            .height(54.dp)
                            .testTag("auth_submit_button")
                    ) {
                        if (draft.isLoading) {
                            CircularProgressIndicator(
                                color = if (isDarkSubmitButton) BrandYellow else BrandBlack,
                                strokeWidth = 2.5.dp,
                                modifier = Modifier.size(18.dp)
                            )
                            Spacer(modifier = Modifier.width(10.dp))
                            Text(
                                text = if (draft.isCreateAccount) {
                                    stringResource(R.string.btn_creating_account)
                                } else {
                                    stringResource(R.string.btn_signing_in)
                                },
                                style = MaterialTheme.typography.labelLarge
                            )
                        } else {
                            Text(
                                text = if (draft.isCreateAccount) {
                                    stringResource(R.string.btn_create_account)
                                } else {
                                    stringResource(R.string.btn_login)
                                },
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

            Spacer(modifier = Modifier.height(8.dp))
        }
    }

    if (draft.isForgotPasswordOpen) {
        ForgotPasswordModalDialog(
            draft = draft,
            onPhoneChange = onForgotPasswordPhoneChange,
            onSubmit = onSubmitForgotPassword,
            onDismiss = onDismissForgotPassword
        )
    }

    if (draft.isStaffAuthModalOpen) {
        StaffAuthModalDialog(
            draft = draft,
            onSelectTab = onSelectStaffAuthTab,
            onEmailChange = onStaffEmailChange,
            onPhoneChange = onStaffPhoneChange,
            onPasswordChange = onStaffPasswordChange,
            onSubmit = onSubmitStaffAuth,
            onOpenDistributorKyc = onOpenDistributorKycFromStaff,
            onDismiss = onDismissStaffAuthModal
        )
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
private fun AuthModeToggle(
    isCreateAccount: Boolean,
    enabled: Boolean,
    onSelect: (Boolean) -> Unit
) {
    Surface(
        shape = RoundedCornerShape(16.dp),
        color = SurfaceVariantLight,
        modifier = Modifier
            .fillMaxWidth()
            .border(1.dp, OutlineLight, RoundedCornerShape(16.dp))
    ) {
        Row(
            modifier = Modifier
                .fillMaxWidth()
                .padding(4.dp),
            horizontalArrangement = Arrangement.spacedBy(4.dp)
        ) {
            AuthModeTab(
                label = stringResource(R.string.btn_login),
                selected = !isCreateAccount,
                enabled = enabled,
                onClick = { onSelect(false) },
                modifier = Modifier
                    .weight(1f)
                    .testTag("auth_mode_login")
            )
            AuthModeTab(
                label = stringResource(R.string.btn_create_account),
                selected = isCreateAccount,
                enabled = enabled,
                onClick = { onSelect(true) },
                modifier = Modifier
                    .weight(1f)
                    .testTag("auth_mode_create_account")
            )
        }
    }
}

@Composable
private fun AuthModeTab(
    label: String,
    selected: Boolean,
    enabled: Boolean,
    onClick: () -> Unit,
    modifier: Modifier = Modifier
) {
    Surface(
        color = if (selected) BrandBlack else Color.Transparent,
        shape = RoundedCornerShape(12.dp),
        modifier = modifier
            .height(48.dp)
            .clip(RoundedCornerShape(12.dp))
            .clickable(enabled = enabled, onClick = onClick)
    ) {
        Box(contentAlignment = Alignment.Center) {
            Text(
                text = label,
                style = MaterialTheme.typography.labelLarge,
                fontWeight = if (selected) FontWeight.Bold else FontWeight.SemiBold,
                color = if (selected) BrandYellow else BrandMuted,
                maxLines = 1,
                overflow = TextOverflow.Ellipsis
            )
        }
    }
}

@Composable
private fun authTextFieldColors() = OutlinedTextFieldDefaults.colors(
    focusedBorderColor = BrandBlack,
    unfocusedBorderColor = OutlineLight,
    focusedContainerColor = SurfaceVariantLight.copy(alpha = 0.5f),
    unfocusedContainerColor = SurfaceVariantLight.copy(alpha = 0.5f),
    cursorColor = BrandBlack
)

@Composable
private fun RoleSelectorRow(
    selectedRole: UserRole,
    showAdminOption: Boolean,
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
            horizontalArrangement = Arrangement.spacedBy(if (showAdminOption) 8.dp else 12.dp)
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
            if (showAdminOption) {
                RoleOptionCard(
                    title = stringResource(R.string.role_admin_title),
                    subtitle = stringResource(R.string.role_admin_subtitle),
                    icon = Icons.Rounded.AdminPanelSettings,
                    selected = selectedRole == UserRole.ADMIN,
                    isDarkAccent = true,
                    onClick = { onRoleSelect(UserRole.ADMIN) },
                    modifier = Modifier
                        .weight(1f)
                        .testTag("role_admin_card")
                )
            }
        }
    }
}

@Composable
private fun StaffAuthModalDialog(
    draft: LoginDraft,
    onSelectTab: (StaffAuthTab) -> Unit,
    onEmailChange: (String) -> Unit,
    onPhoneChange: (String) -> Unit,
    onPasswordChange: (String) -> Unit,
    onSubmit: () -> Unit,
    onOpenDistributorKyc: () -> Unit,
    onDismiss: () -> Unit
) {
    var passwordVisible by remember { mutableStateOf(false) }
    val isAdminTab = draft.staffAuthTab == StaffAuthTab.ADMIN

    Dialog(
        onDismissRequest = onDismiss,
        properties = DialogProperties(usePlatformDefaultWidth = false)
    ) {
        Surface(
            modifier = Modifier
                .fillMaxWidth()
                .padding(horizontal = 20.dp)
                .widthIn(max = 460.dp)
                .testTag("staff_auth_modal"),
            shape = RoundedCornerShape(24.dp),
            color = SurfaceCard,
            shadowElevation = 10.dp
        ) {
            Column(
                modifier = Modifier
                    .fillMaxWidth()
                    .verticalScroll(rememberScrollState())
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
                                .size(42.dp)
                                .clip(CircleShape)
                                .background(BrandBlack),
                            contentAlignment = Alignment.Center
                        ) {
                            Icon(
                                imageVector = if (isAdminTab) {
                                    Icons.Rounded.AdminPanelSettings
                                } else {
                                    Icons.Rounded.Badge
                                },
                                contentDescription = "Restricted access icon",
                                tint = BrandYellow,
                                modifier = Modifier.size(22.dp)
                            )
                        }
                        Column {
                            Text(
                                text = "Restricted Access",
                                style = MaterialTheme.typography.titleLarge,
                                fontWeight = FontWeight.Bold,
                                color = BrandBlack
                            )
                            Text(
                                text = "Authorized staff sign-in only",
                                style = MaterialTheme.typography.bodySmall,
                                color = BrandMuted
                            )
                        }
                    }
                    IconButton(
                        onClick = onDismiss,
                        modifier = Modifier.testTag("staff_auth_close_button")
                    ) {
                        Icon(
                            imageVector = Icons.Rounded.Close,
                            contentDescription = "Close restricted access dialog",
                            tint = BrandMuted
                        )
                    }
                }

                // Two Tabs: Admin Login | Distributor Login
                Surface(
                    shape = RoundedCornerShape(16.dp),
                    color = SurfaceVariantLight,
                    modifier = Modifier
                        .fillMaxWidth()
                        .border(1.dp, OutlineLight, RoundedCornerShape(16.dp))
                ) {
                    Row(
                        modifier = Modifier
                            .fillMaxWidth()
                            .padding(4.dp),
                        horizontalArrangement = Arrangement.spacedBy(4.dp)
                    ) {
                        AuthModeTab(
                            label = "Admin Login",
                            selected = isAdminTab,
                            enabled = !draft.isStaffAuthLoading,
                            onClick = { onSelectTab(StaffAuthTab.ADMIN) },
                            modifier = Modifier
                                .weight(1f)
                                .testTag("staff_tab_admin")
                        )
                        AuthModeTab(
                            label = "Distributor Login",
                            selected = !isAdminTab,
                            enabled = !draft.isStaffAuthLoading,
                            onClick = { onSelectTab(StaffAuthTab.DISTRIBUTOR) },
                            modifier = Modifier
                                .weight(1f)
                                .testTag("staff_tab_distributor")
                        )
                    }
                }

                Text(
                    text = if (isAdminTab) {
                        "Sign in with your Admin email and password. Your Firestore role must be \"admin\"."
                    } else {
                        "Sign in with your Distributor 10-digit mobile number and password. Your Firestore role must be \"distributor\"."
                    },
                    style = MaterialTheme.typography.bodySmall,
                    color = BrandMuted
                )

                if (isAdminTab) {
                    OutlinedTextField(
                        value = draft.staffEmail,
                        onValueChange = onEmailChange,
                        enabled = !draft.isStaffAuthLoading,
                        label = { Text("Email") },
                        placeholder = { Text("admin@example.com") },
                        singleLine = true,
                        keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Email),
                        leadingIcon = {
                            Icon(
                                imageVector = Icons.Rounded.Email,
                                contentDescription = "Admin email icon",
                                tint = BrandBlack
                            )
                        },
                        shape = RoundedCornerShape(16.dp),
                        colors = authTextFieldColors(),
                        modifier = Modifier
                            .fillMaxWidth()
                            .testTag("staff_email_input")
                    )
                } else {
                    OutlinedTextField(
                        value = draft.staffPhone,
                        onValueChange = onPhoneChange,
                        enabled = !draft.isStaffAuthLoading,
                        label = { Text("Mobile Number") },
                        placeholder = { Text("10-digit mobile number") },
                        singleLine = true,
                        keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Number),
                        leadingIcon = {
                            Icon(
                                imageVector = Icons.Rounded.PhoneAndroid,
                                contentDescription = "Staff mobile number icon",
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
                        colors = authTextFieldColors(),
                        modifier = Modifier
                            .fillMaxWidth()
                            .testTag("staff_phone_input")
                    )
                }

                OutlinedTextField(
                    value = draft.staffPassword,
                    onValueChange = onPasswordChange,
                    enabled = !draft.isStaffAuthLoading,
                    label = { Text("Password") },
                    placeholder = { Text("Enter your password") },
                    singleLine = true,
                    visualTransformation = if (passwordVisible) {
                        VisualTransformation.None
                    } else {
                        PasswordVisualTransformation()
                    },
                    keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Password),
                    leadingIcon = {
                        Icon(
                            imageVector = Icons.Rounded.Lock,
                            contentDescription = "Staff password icon",
                            tint = BrandBlack
                        )
                    },
                    trailingIcon = {
                        IconButton(
                            onClick = { passwordVisible = !passwordVisible },
                            modifier = Modifier.testTag("staff_password_toggle")
                        ) {
                            Icon(
                                imageVector = if (passwordVisible) {
                                    Icons.Rounded.VisibilityOff
                                } else {
                                    Icons.Rounded.Visibility
                                },
                                contentDescription = if (passwordVisible) "Hide password" else "Show password",
                                tint = BrandMuted
                            )
                        }
                    },
                    shape = RoundedCornerShape(16.dp),
                    colors = authTextFieldColors(),
                    modifier = Modifier
                        .fillMaxWidth()
                        .testTag("staff_password_input")
                )

                draft.staffAuthError?.let { error ->
                    Surface(
                        shape = RoundedCornerShape(12.dp),
                        color = StatusRed.copy(alpha = 0.09f),
                        modifier = Modifier
                            .fillMaxWidth()
                            .testTag("staff_auth_error_banner")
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

                Column(verticalArrangement = Arrangement.spacedBy(6.dp)) {
                    Button(
                        onClick = onSubmit,
                        enabled = !draft.isStaffAuthLoading,
                        shape = RoundedCornerShape(16.dp),
                        colors = ButtonDefaults.buttonColors(
                            containerColor = if (isAdminTab) BrandBlack else BrandYellow,
                            contentColor = if (isAdminTab) BrandYellow else BrandBlack,
                            disabledContainerColor = if (isAdminTab) {
                                BrandBlack.copy(alpha = 0.55f)
                            } else {
                                BrandYellow.copy(alpha = 0.6f)
                            },
                            disabledContentColor = if (isAdminTab) {
                                BrandYellow.copy(alpha = 0.8f)
                            } else {
                                BrandBlack.copy(alpha = 0.7f)
                            }
                        ),
                        modifier = Modifier
                            .fillMaxWidth()
                            .height(52.dp)
                            .testTag("staff_auth_submit_button")
                    ) {
                        if (draft.isStaffAuthLoading) {
                            CircularProgressIndicator(
                                color = if (isAdminTab) BrandYellow else BrandBlack,
                                strokeWidth = 2.5.dp,
                                modifier = Modifier.size(18.dp)
                            )
                            Spacer(modifier = Modifier.width(10.dp))
                            Text(
                                text = "Verifying Access…",
                                style = MaterialTheme.typography.labelLarge
                            )
                        } else {
                            Text(
                                text = if (isAdminTab) "Sign In as Admin" else "Sign In as Distributor",
                                style = MaterialTheme.typography.labelLarge,
                                fontWeight = FontWeight.Bold
                            )
                        }
                    }

                    if (!isAdminTab) {
                        TextButton(
                            onClick = onOpenDistributorKyc,
                            enabled = !draft.isStaffAuthLoading,
                            modifier = Modifier
                                .fillMaxWidth()
                                .height(48.dp)
                                .testTag("staff_open_distributor_kyc_button")
                        ) {
                            Text(
                                text = "Check Distributor KYC Status",
                                color = BrandBlack,
                                style = MaterialTheme.typography.labelMedium,
                                fontWeight = FontWeight.SemiBold
                            )
                        }
                    }

                    TextButton(
                        onClick = onDismiss,
                        enabled = !draft.isStaffAuthLoading,
                        modifier = Modifier
                            .fillMaxWidth()
                            .height(48.dp)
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
private fun ForgotPasswordModalDialog(
    draft: LoginDraft,
    onPhoneChange: (String) -> Unit,
    onSubmit: () -> Unit,
    onDismiss: () -> Unit
) {
    val hasSuccess = !draft.forgotPasswordSuccessMessage.isNullOrBlank()

    Dialog(
        onDismissRequest = onDismiss,
        properties = DialogProperties(usePlatformDefaultWidth = false)
    ) {
        Surface(
            modifier = Modifier
                .fillMaxWidth()
                .padding(horizontal = 20.dp)
                .widthIn(max = 460.dp)
                .testTag("forgot_password_modal"),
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
                                .background(BrandYellow),
                            contentAlignment = Alignment.Center
                        ) {
                            Icon(
                                imageVector = Icons.Rounded.Lock,
                                contentDescription = "Reset password",
                                tint = BrandBlack,
                                modifier = Modifier.size(20.dp)
                            )
                        }
                        Column {
                            Text(
                                text = "Forgot Password?",
                                style = MaterialTheme.typography.titleLarge,
                                fontWeight = FontWeight.Bold,
                                color = BrandBlack
                            )
                            Text(
                                text = "Free reset link via recovery email",
                                style = MaterialTheme.typography.bodySmall,
                                color = BrandMuted
                            )
                        }
                    }
                    IconButton(
                        onClick = onDismiss,
                        modifier = Modifier.testTag("forgot_password_close_button")
                    ) {
                        Icon(
                            imageVector = Icons.Rounded.Close,
                            contentDescription = "Close forgot password dialog",
                            tint = BrandMuted
                        )
                    }
                }

                Text(
                    text = "Enter your registered 10-digit mobile number. We will look up your recovery email and send a free password reset link.",
                    style = MaterialTheme.typography.bodyMedium,
                    color = BrandMuted
                )

                OutlinedTextField(
                    value = draft.forgotPasswordPhone,
                    onValueChange = onPhoneChange,
                    enabled = !draft.isForgotPasswordLoading,
                    label = { Text("Registered Mobile Number") },
                    placeholder = { Text("10-digit mobile number") },
                    singleLine = true,
                    keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Number),
                    leadingIcon = {
                        Icon(
                            imageVector = Icons.Rounded.PhoneAndroid,
                            contentDescription = "Mobile number icon",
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
                    colors = authTextFieldColors(),
                    modifier = Modifier
                        .fillMaxWidth()
                        .testTag("forgot_password_phone_input")
                )

                draft.forgotPasswordError?.let { error ->
                    Surface(
                        shape = RoundedCornerShape(12.dp),
                        color = StatusRed.copy(alpha = 0.09f),
                        modifier = Modifier
                            .fillMaxWidth()
                            .testTag("forgot_password_error_banner")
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

                draft.forgotPasswordSuccessMessage?.let { message ->
                    Surface(
                        shape = RoundedCornerShape(12.dp),
                        color = StatusGreenSoft,
                        modifier = Modifier
                            .fillMaxWidth()
                            .testTag("forgot_password_success_banner")
                    ) {
                        Row(
                            modifier = Modifier.padding(horizontal = 12.dp, vertical = 10.dp),
                            horizontalArrangement = Arrangement.spacedBy(8.dp),
                            verticalAlignment = Alignment.Top
                        ) {
                            Icon(
                                imageVector = Icons.Rounded.CheckCircle,
                                contentDescription = "Reset link sent",
                                tint = StatusGreen,
                                modifier = Modifier.size(18.dp)
                            )
                            Text(
                                text = message,
                                style = MaterialTheme.typography.bodySmall,
                                color = StatusGreen,
                                fontWeight = FontWeight.SemiBold
                            )
                        }
                    }
                }

                Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                    Button(
                        onClick = if (hasSuccess) onDismiss else onSubmit,
                        enabled = !draft.isForgotPasswordLoading,
                        shape = RoundedCornerShape(16.dp),
                        colors = ButtonDefaults.buttonColors(
                            containerColor = if (hasSuccess) BrandBlack else BrandYellow,
                            contentColor = if (hasSuccess) BrandYellow else BrandBlack,
                            disabledContainerColor = BrandYellow.copy(alpha = 0.6f),
                            disabledContentColor = BrandBlack.copy(alpha = 0.7f)
                        ),
                        modifier = Modifier
                            .fillMaxWidth()
                            .height(52.dp)
                            .testTag("forgot_password_submit_button")
                    ) {
                        if (draft.isForgotPasswordLoading) {
                            CircularProgressIndicator(
                                color = BrandBlack,
                                strokeWidth = 2.5.dp,
                                modifier = Modifier.size(18.dp)
                            )
                            Spacer(modifier = Modifier.width(10.dp))
                            Text(
                                text = "Sending Reset Link…",
                                style = MaterialTheme.typography.labelLarge
                            )
                        } else {
                            Text(
                                text = if (hasSuccess) "Done" else "Send Reset Link",
                                style = MaterialTheme.typography.labelLarge,
                                fontWeight = FontWeight.Bold
                            )
                        }
                    }

                    if (!hasSuccess) {
                        TextButton(
                            onClick = onDismiss,
                            enabled = !draft.isForgotPasswordLoading,
                            modifier = Modifier
                                .fillMaxWidth()
                                .height(48.dp)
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
                    text = "Enter your Admin ID or Admin email and password to manage Hepi Terabel.",
                    style = MaterialTheme.typography.bodyMedium,
                    color = BrandMuted
                )

                OutlinedTextField(
                    value = draft.adminId,
                    onValueChange = onAdminIdChange,
                    enabled = !draft.isAdminLoading,
                    label = { Text("Admin ID or Email") },
                    placeholder = { Text("Admin ID or email") },
                    singleLine = true,
                    keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Email),
                    leadingIcon = {
                        Icon(
                            imageVector = Icons.Rounded.Badge,
                            contentDescription = "Admin ID or email icon",
                            tint = BrandBlack
                        )
                    },
                    shape = RoundedCornerShape(16.dp),
                    colors = authTextFieldColors(),
                    modifier = Modifier
                        .fillMaxWidth()
                        .testTag("admin_id_input")
                )

                OutlinedTextField(
                    value = draft.adminPassword,
                    onValueChange = onAdminPasswordChange,
                    enabled = !draft.isAdminLoading,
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
                    colors = authTextFieldColors(),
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
                        enabled = !draft.isAdminLoading,
                        shape = RoundedCornerShape(16.dp),
                        colors = ButtonDefaults.buttonColors(
                            containerColor = BrandBlack,
                            contentColor = BrandYellow,
                            disabledContainerColor = BrandBlack.copy(alpha = 0.55f),
                            disabledContentColor = BrandYellow.copy(alpha = 0.8f)
                        ),
                        modifier = Modifier
                            .fillMaxWidth()
                            .height(54.dp)
                            .testTag("admin_login_button")
                    ) {
                        if (draft.isAdminLoading) {
                            CircularProgressIndicator(
                                color = BrandYellow,
                                strokeWidth = 2.5.dp,
                                modifier = Modifier.size(18.dp)
                            )
                            Spacer(modifier = Modifier.width(10.dp))
                            Text(
                                text = "Verifying…",
                                style = MaterialTheme.typography.labelLarge
                            )
                        } else {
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
private fun RoleOptionCard(
    title: String,
    subtitle: String,
    icon: ImageVector,
    selected: Boolean,
    onClick: () -> Unit,
    modifier: Modifier = Modifier,
    isDarkAccent: Boolean = false
) {
    val bg = when {
        selected && isDarkAccent -> BrandBlack
        selected -> BrandYellow
        else -> SurfaceVariantLight
    }
    val borderColor = when {
        selected && isDarkAccent -> BrandYellow
        selected -> BrandBlack
        else -> OutlineLight
    }
    val iconBg = when {
        selected && isDarkAccent -> BrandYellow
        selected -> BrandBlack
        else -> Color.White
    }
    val iconTint = when {
        selected && isDarkAccent -> BrandBlack
        selected -> BrandYellow
        else -> BrandBlack
    }
    val textColor = if (selected && isDarkAccent) BrandYellow else BrandBlack
    val subColor = when {
        selected && isDarkAccent -> Color.White.copy(alpha = 0.8f)
        selected -> BrandBlack.copy(alpha = 0.78f)
        else -> BrandMuted
    }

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
            modifier = Modifier.padding(horizontal = 6.dp, vertical = 12.dp),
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
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis
                )
            }
        }
    }
}
