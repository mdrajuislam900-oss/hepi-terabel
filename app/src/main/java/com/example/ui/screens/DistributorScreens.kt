package com.example.ui.screens

import androidx.activity.compose.BackHandler
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.result.PickVisualMediaRequest
import androidx.activity.result.contract.ActivityResultContracts
import androidx.compose.animation.core.FastOutSlowInEasing
import androidx.compose.animation.core.RepeatMode
import androidx.compose.animation.core.animateFloat
import androidx.compose.animation.core.infiniteRepeatable
import androidx.compose.animation.core.rememberInfiniteTransition
import androidx.compose.animation.core.tween
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.Image
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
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
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.rounded.ArrowBack
import androidx.compose.material.icons.automirrored.rounded.Logout
import androidx.compose.material.icons.rounded.AccountBalanceWallet
import androidx.compose.material.icons.rounded.Badge
import androidx.compose.material.icons.rounded.CameraAlt
import androidx.compose.material.icons.rounded.CheckCircle
import androidx.compose.material.icons.rounded.Close
import androidx.compose.material.icons.rounded.Email
import androidx.compose.material.icons.rounded.Group
import androidx.compose.material.icons.rounded.History
import androidx.compose.material.icons.rounded.LocationOn
import androidx.compose.material.icons.rounded.Lock
import androidx.compose.material.icons.rounded.Payments
import androidx.compose.material.icons.rounded.PersonAdd
import androidx.compose.material.icons.rounded.Phone
import androidx.compose.material.icons.rounded.PhotoLibrary
import androidx.compose.material.icons.rounded.Refresh
import androidx.compose.material.icons.rounded.Storefront
import androidx.compose.material.icons.rounded.Visibility
import androidx.compose.material.icons.rounded.VisibilityOff
import androidx.compose.material3.AlertDialog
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
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.alpha
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.input.KeyboardType
import androidx.compose.ui.text.input.PasswordVisualTransformation
import androidx.compose.ui.text.input.VisualTransformation
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.compose.ui.window.Dialog
import androidx.compose.ui.window.DialogProperties
import com.example.util.ImageBase64Util
import kotlinx.coroutines.launch
import com.example.data.local.CaptainKycEntity
import com.example.data.local.DistributorEarningEntity
import com.example.data.local.DistributorEntity
import com.example.data.local.DistributorWithdrawalEntity
import com.example.data.local.ReportEntity
import com.example.data.local.UserEntity
import com.example.data.model.UserRole
import com.example.data.model.formatPercent
import com.example.data.model.formatRupee
import com.example.data.model.VehicleType
import com.example.ui.DistributorLoginDraft
import com.example.ui.DistributorTab
import com.example.ui.components.BrandLogoImage
import com.example.ui.components.formatTimestamp
import com.example.ui.components.MonoBadge
import com.example.ui.components.icon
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
fun DistributorLoginScreen(
    draft: DistributorLoginDraft,
    onUsernameChange: (String) -> Unit,
    onPasswordChange: (String) -> Unit,
    onSignIn: () -> Unit,
    onCheckKycStatus: () -> Unit = {},
    onBack: () -> Unit,
    modifier: Modifier = Modifier
) {
    var passwordVisible by remember { mutableStateOf(false) }

    BackHandler { onBack() }

    Box(
        modifier = modifier
            .fillMaxSize()
            .background(BrandBlack)
            .windowInsetsPadding(WindowInsets.safeDrawing)
            .imePadding(),
        contentAlignment = Alignment.Center
    ) {
        Column(
            modifier = Modifier
                .fillMaxWidth()
                .widthIn(max = 480.dp)
                .verticalScroll(rememberScrollState())
                .padding(20.dp),
            verticalArrangement = Arrangement.spacedBy(18.dp),
            horizontalAlignment = Alignment.CenterHorizontally
        ) {
            Row(
                modifier = Modifier.fillMaxWidth(),
                verticalAlignment = Alignment.CenterVertically
            ) {
                IconButton(
                    onClick = onBack,
                    modifier = Modifier
                        .clip(CircleShape)
                        .background(Color.White.copy(alpha = 0.1f))
                        .testTag("distributor_login_back_button")
                ) {
                    Icon(
                        imageVector = Icons.AutoMirrored.Rounded.ArrowBack,
                        contentDescription = "Back",
                        tint = BrandYellow
                    )
                }
            }

            BrandLogoImage(
                size = 76.dp,
                cornerRadius = 22.dp,
                showSubtleBorder = true
            )

            Column(horizontalAlignment = Alignment.CenterHorizontally) {
                Surface(
                    shape = RoundedCornerShape(50),
                    color = BrandYellow.copy(alpha = 0.16f)
                ) {
                    Text(
                        text = "DISTRIBUTOR PORTAL",
                        style = MaterialTheme.typography.labelSmall,
                        fontWeight = FontWeight.ExtraBold,
                        color = BrandYellow,
                        letterSpacing = 1.sp,
                        modifier = Modifier.padding(horizontal = 12.dp, vertical = 4.dp)
                    )
                }
                Spacer(modifier = Modifier.height(10.dp))
                Text(
                    text = "Distributor Sign In",
                    style = MaterialTheme.typography.headlineLarge,
                    fontWeight = FontWeight.ExtraBold,
                    color = Color.White
                )
                Spacer(modifier = Modifier.height(4.dp))
                Text(
                    text = "Sign in with the ID & Password assigned by Admin",
                    style = MaterialTheme.typography.bodySmall,
                    color = Color.White.copy(alpha = 0.72f)
                )
            }

            Surface(
                modifier = Modifier.fillMaxWidth(),
                shape = RoundedCornerShape(24.dp),
                color = SurfaceCard,
                shadowElevation = 6.dp
            ) {
                Column(
                    modifier = Modifier.padding(20.dp),
                    verticalArrangement = Arrangement.spacedBy(14.dp)
                ) {
                    OutlinedTextField(
                        value = draft.username,
                        onValueChange = onUsernameChange,
                        label = { Text("Distributor ID (Username)") },
                        leadingIcon = {
                            Icon(
                                imageVector = Icons.Rounded.Badge,
                                contentDescription = null,
                                tint = BrandBlack
                            )
                        },
                        singleLine = true,
                        shape = RoundedCornerShape(14.dp),
                        colors = OutlinedTextFieldDefaults.colors(
                            focusedBorderColor = BrandBlack,
                            unfocusedBorderColor = OutlineLight
                        ),
                        modifier = Modifier
                            .fillMaxWidth()
                            .testTag("distributor_login_username_input")
                    )

                    OutlinedTextField(
                        value = draft.password,
                        onValueChange = onPasswordChange,
                        label = { Text("Password") },
                        leadingIcon = {
                            Icon(
                                imageVector = Icons.Rounded.Lock,
                                contentDescription = null,
                                tint = BrandBlack
                            )
                        },
                        trailingIcon = {
                            IconButton(onClick = { passwordVisible = !passwordVisible }) {
                                Icon(
                                    imageVector = if (passwordVisible) {
                                        Icons.Rounded.VisibilityOff
                                    } else {
                                        Icons.Rounded.Visibility
                                    },
                                    contentDescription = if (passwordVisible) "Hide password" else "Show password"
                                )
                            }
                        },
                        visualTransformation = if (passwordVisible) {
                            VisualTransformation.None
                        } else {
                            PasswordVisualTransformation()
                        },
                        singleLine = true,
                        shape = RoundedCornerShape(14.dp),
                        colors = OutlinedTextFieldDefaults.colors(
                            focusedBorderColor = BrandBlack,
                            unfocusedBorderColor = OutlineLight
                        ),
                        modifier = Modifier
                            .fillMaxWidth()
                            .testTag("distributor_login_password_input")
                    )

                    draft.errorMessage?.let { err ->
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
                        onClick = onSignIn,
                        enabled = !draft.isLoading,
                        shape = RoundedCornerShape(16.dp),
                        colors = ButtonDefaults.buttonColors(
                            containerColor = BrandYellow,
                            contentColor = BrandBlack
                        ),
                        modifier = Modifier
                            .fillMaxWidth()
                            .height(54.dp)
                            .testTag("distributor_login_submit_button")
                    ) {
                        if (draft.isLoading) {
                            CircularProgressIndicator(
                                color = BrandBlack,
                                strokeWidth = 2.5.dp,
                                modifier = Modifier.size(22.dp)
                            )
                        } else {
                            Text(
                                text = "Sign In to Distributor Panel",
                                style = MaterialTheme.typography.titleSmall,
                                fontWeight = FontWeight.ExtraBold
                            )
                        }
                    }

                    OutlinedButton(
                        onClick = onCheckKycStatus,
                        shape = RoundedCornerShape(14.dp),
                        border = BorderStroke(1.2.dp, BrandBlack),
                        modifier = Modifier
                            .fillMaxWidth()
                            .height(48.dp)
                            .testTag("distributor_check_kyc_status_button")
                    ) {
                        Icon(
                            imageVector = Icons.Rounded.Badge,
                            contentDescription = null,
                            tint = BrandBlack,
                            modifier = Modifier.size(18.dp)
                        )
                        Spacer(modifier = Modifier.width(6.dp))
                        Text(
                            text = "Check KYC Status / Re-upload Docs",
                            style = MaterialTheme.typography.labelLarge,
                            fontWeight = FontWeight.Bold,
                            color = BrandBlack
                        )
                    }
                }
            }
        }
    }
}

@Composable
fun DistributorDashboardScreen(
    distributor: DistributorEntity,
    teamUsers: List<UserEntity>,
    onlineUsers: List<UserEntity>,
    earnings: List<DistributorEarningEntity>,
    withdrawals: List<DistributorWithdrawalEntity>,
    reports: List<ReportEntity>,
    defaultCommissionPercent: Double,
    allKycs: Map<String, CaptainKycEntity>,
    selectedTab: DistributorTab,
    onSelectTab: (DistributorTab) -> Unit,
    onRegisterCaptain: (
        name: String,
        phone: String,
        email: String,
        vehicleType: VehicleType,
        vehicleNumber: String,
        documentIdNumber: String,
        loginPin: String,
        aadhaarFrontBase64: String,
        aadhaarBackBase64: String,
        dlPhotoBase64: String,
        rcPhotoBase64: String,
        onResult: (String?) -> Unit
    ) -> Unit,
    onRequestWithdrawal: (amount: Double, upiId: String) -> String?,
    onMarkReportResolved: (reportId: String, resolutionNote: String) -> Unit,
    onForwardReportToAdmin: (reportId: String) -> Unit,
    onSyncNow: () -> Unit,
    onLogout: () -> Unit,
    modifier: Modifier = Modifier
) {
    var showRegisterDialog by remember { mutableStateOf(false) }
    var showWithdrawDialog by remember { mutableStateOf(false) }
    var showLogoutDialog by remember { mutableStateOf(false) }

    val pulse = rememberInfiniteTransition(label = "dist_online_pulse")
    val dotAlpha by pulse.animateFloat(
        initialValue = 0.45f,
        targetValue = 1f,
        animationSpec = infiniteRepeatable(
            animation = tween(900, easing = FastOutSlowInEasing),
            repeatMode = RepeatMode.Reverse
        ),
        label = "dist_dot_alpha"
    )

    val displayedUsers = if (selectedTab == DistributorTab.ONLINE) onlineUsers else teamUsers

    Box(
        modifier = modifier
            .fillMaxSize()
            .background(SurfacePage)
            .windowInsetsPadding(WindowInsets.safeDrawing),
        contentAlignment = Alignment.TopCenter
    ) {
        Column(
            modifier = Modifier
                .fillMaxSize()
                .widthIn(max = 620.dp)
                .padding(horizontal = 16.dp, vertical = 14.dp),
            verticalArrangement = Arrangement.spacedBy(14.dp)
        ) {
            // Top Dark Header Card
            Surface(
                modifier = Modifier.fillMaxWidth(),
                shape = RoundedCornerShape(24.dp),
                color = BrandBlack
            ) {
                Row(
                    modifier = Modifier
                        .fillMaxWidth()
                        .padding(16.dp),
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(12.dp)
                ) {
                    BrandLogoImage(
                        size = 44.dp,
                        cornerRadius = 12.dp,
                        showSubtleBorder = true
                    )
                    Column(modifier = Modifier.weight(1f)) {
                        Text(
                            text = distributor.name,
                            style = MaterialTheme.typography.titleMedium,
                            fontWeight = FontWeight.ExtraBold,
                            color = Color.White,
                            maxLines = 1,
                            overflow = TextOverflow.Ellipsis
                        )
                        Row(
                            horizontalArrangement = Arrangement.spacedBy(6.dp),
                            verticalAlignment = Alignment.CenterVertically
                        ) {
                            Text(
                                text = "DISTRIBUTOR",
                                style = MaterialTheme.typography.labelSmall,
                                fontWeight = FontWeight.Bold,
                                color = BrandYellow,
                                letterSpacing = 0.6.sp
                            )
                            if (distributor.area.isNotBlank()) {
                                Text(
                                    text = "· ${distributor.area}",
                                    style = MaterialTheme.typography.labelSmall,
                                    color = Color.White.copy(alpha = 0.72f),
                                    maxLines = 1,
                                    overflow = TextOverflow.Ellipsis
                                )
                            }
                        }
                    }
                    IconButton(
                        onClick = onSyncNow,
                        modifier = Modifier.testTag("distributor_sync_button")
                    ) {
                        Icon(
                            imageVector = Icons.Rounded.Refresh,
                            contentDescription = "Refresh team status",
                            tint = BrandYellow
                        )
                    }
                    Surface(
                        onClick = { showLogoutDialog = true },
                        shape = RoundedCornerShape(12.dp),
                        color = Color.White.copy(alpha = 0.12f),
                        modifier = Modifier.testTag("distributor_logout_button")
                    ) {
                        Row(
                            modifier = Modifier.padding(horizontal = 12.dp, vertical = 10.dp),
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.spacedBy(4.dp)
                        ) {
                            Icon(
                                imageVector = Icons.AutoMirrored.Rounded.Logout,
                                contentDescription = "Logout",
                                tint = BrandYellow,
                                modifier = Modifier.size(16.dp)
                            )
                            Text(
                                text = "Logout",
                                style = MaterialTheme.typography.labelMedium,
                                fontWeight = FontWeight.Bold,
                                color = Color.White
                            )
                        }
                    }
                }
            }

            // Summary Cards Row
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.spacedBy(12.dp)
            ) {
                Surface(
                    modifier = Modifier
                        .weight(1f)
                        .testTag("distributor_total_team_card"),
                    shape = RoundedCornerShape(20.dp),
                    color = BrandYellow,
                    shadowElevation = 2.dp
                ) {
                    Column(
                        modifier = Modifier.padding(16.dp),
                        verticalArrangement = Arrangement.spacedBy(6.dp)
                    ) {
                        Box(
                            modifier = Modifier
                                .size(36.dp)
                                .clip(RoundedCornerShape(10.dp))
                                .background(BrandBlack),
                            contentAlignment = Alignment.Center
                        ) {
                            Icon(
                                imageVector = Icons.Rounded.Group,
                                contentDescription = "Total team",
                                tint = BrandYellow,
                                modifier = Modifier.size(20.dp)
                            )
                        }
                        Text(
                            text = "${teamUsers.size}",
                            style = MaterialTheme.typography.displaySmall,
                            fontWeight = FontWeight.ExtraBold,
                            color = BrandBlack
                        )
                        Text(
                            text = "Total Team Count",
                            style = MaterialTheme.typography.labelSmall,
                            fontWeight = FontWeight.Bold,
                            color = BrandBlack.copy(alpha = 0.8f)
                        )
                    }
                }

                Surface(
                    modifier = Modifier
                        .weight(1f)
                        .border(1.5.dp, StatusGreen.copy(alpha = 0.4f), RoundedCornerShape(20.dp))
                        .testTag("distributor_online_count_card"),
                    shape = RoundedCornerShape(20.dp),
                    color = SurfaceCard,
                    shadowElevation = 2.dp
                ) {
                    Column(
                        modifier = Modifier.padding(16.dp),
                        verticalArrangement = Arrangement.spacedBy(6.dp)
                    ) {
                        Box(
                            modifier = Modifier
                                .size(36.dp)
                                .clip(RoundedCornerShape(10.dp))
                                .background(StatusGreenSoft),
                            contentAlignment = Alignment.Center
                        ) {
                            Box(
                                modifier = Modifier
                                    .size(14.dp)
                                    .alpha(dotAlpha)
                                    .clip(CircleShape)
                                    .background(StatusGreen)
                            )
                        }
                        Text(
                            text = "${onlineUsers.size}",
                            style = MaterialTheme.typography.displaySmall,
                            fontWeight = FontWeight.ExtraBold,
                            color = StatusGreen
                        )
                        Text(
                            text = "Currently Online",
                            style = MaterialTheme.typography.labelSmall,
                            fontWeight = FontWeight.Bold,
                            color = BrandMuted
                        )
                    }
                }
            }

            // Primary Action: Register New Captain ID
            Button(
                onClick = { showRegisterDialog = true },
                shape = RoundedCornerShape(16.dp),
                colors = ButtonDefaults.buttonColors(
                    containerColor = BrandBlack,
                    contentColor = BrandYellow
                ),
                modifier = Modifier
                    .fillMaxWidth()
                    .height(52.dp)
                    .testTag("distributor_register_captain_button")
            ) {
                Icon(
                    imageVector = Icons.Rounded.PersonAdd,
                    contentDescription = "Register Captain",
                    modifier = Modifier.size(20.dp)
                )
                Spacer(modifier = Modifier.width(8.dp))
                Text(
                    text = "+ Register Captain",
                    style = MaterialTheme.typography.titleSmall,
                    fontWeight = FontWeight.ExtraBold
                )
            }

            // Tab Switcher: Online | Team | Wallet | Reports
            val openReportsCount = reports.count {
                !it.isResolved && it.assignedTo.equals(ReportEntity.ROLE_DISTRIBUTOR, ignoreCase = true)
            }
            Row(
                modifier = Modifier
                    .fillMaxWidth()
                    .clip(RoundedCornerShape(14.dp))
                    .background(SurfaceVariantLight)
                    .padding(4.dp),
                horizontalArrangement = Arrangement.spacedBy(3.dp)
            ) {
                DistributorTab.entries.forEach { tab ->
                    val selected = selectedTab == tab
                    val label = when (tab) {
                        DistributorTab.ONLINE -> "Online (${onlineUsers.size})"
                        DistributorTab.TEAM -> "Team (${teamUsers.size})"
                        DistributorTab.WALLET -> "Wallet"
                        DistributorTab.REPORTS -> if (openReportsCount > 0) "Reports ($openReportsCount)" else "Reports"
                    }
                    Surface(
                        onClick = { onSelectTab(tab) },
                        shape = RoundedCornerShape(10.dp),
                        color = if (selected) BrandBlack else Color.Transparent,
                        modifier = Modifier
                            .weight(1f)
                            .height(48.dp)
                            .testTag("distributor_tab_${tab.name.lowercase()}")
                    ) {
                        Box(contentAlignment = Alignment.Center) {
                            Text(
                                text = label,
                                style = MaterialTheme.typography.labelSmall,
                                fontWeight = FontWeight.Bold,
                                color = if (selected) BrandYellow else BrandBlack,
                                maxLines = 1,
                                overflow = TextOverflow.Ellipsis
                            )
                        }
                    }
                }
            }

            if (selectedTab == DistributorTab.WALLET) {
                DistributorWalletContent(
                    distributor = distributor,
                    defaultCommissionPercent = defaultCommissionPercent,
                    earnings = earnings,
                    withdrawals = withdrawals,
                    onOpenWithdrawDialog = { showWithdrawDialog = true },
                    modifier = Modifier.weight(1f)
                )
            } else if (selectedTab == DistributorTab.REPORTS) {
                DistributorReportsContent(
                    reports = reports,
                    onMarkResolved = onMarkReportResolved,
                    onForwardToAdmin = onForwardReportToAdmin,
                    modifier = Modifier.weight(1f)
                )
            } else if (displayedUsers.isEmpty()) {
                Surface(
                    modifier = Modifier.fillMaxWidth(),
                    shape = RoundedCornerShape(22.dp),
                    color = SurfaceCard
                ) {
                    Column(
                        modifier = Modifier
                            .fillMaxWidth()
                            .padding(28.dp),
                        horizontalAlignment = Alignment.CenterHorizontally,
                        verticalArrangement = Arrangement.spacedBy(8.dp)
                    ) {
                        Box(
                            modifier = Modifier
                                .size(54.dp)
                                .clip(CircleShape)
                                .background(BrandYellowSoft),
                            contentAlignment = Alignment.Center
                        ) {
                            Icon(
                                imageVector = Icons.Rounded.Storefront,
                                contentDescription = null,
                                tint = BrandBlack,
                                modifier = Modifier.size(26.dp)
                            )
                        }
                        Text(
                            text = if (selectedTab == DistributorTab.ONLINE) {
                                "No Team Members Online"
                            } else {
                                "Your Team Is Empty"
                            },
                            style = MaterialTheme.typography.titleMedium,
                            fontWeight = FontWeight.Bold,
                            color = BrandBlack
                        )
                        Text(
                            text = if (selectedTab == DistributorTab.ONLINE) {
                                "When Riders or Captains registered under ${distributor.username} go Online, they will appear here live."
                            } else {
                                "Tap \"+ Register Captain\" above to onboard a Captain linked directly to your Distributor ID."
                            },
                            style = MaterialTheme.typography.bodySmall,
                            color = BrandMuted
                        )
                    }
                }
            } else {
                LazyColumn(
                    modifier = Modifier.weight(1f),
                    verticalArrangement = Arrangement.spacedBy(10.dp),
                    contentPadding = PaddingValues(bottom = 24.dp)
                ) {
                    items(displayedUsers, key = { it.phone }) { member ->
                        DistributorTeamMemberCard(
                            user = member,
                            kyc = allKycs[member.phone],
                            showVerificationStatus = selectedTab == DistributorTab.TEAM
                        )
                    }
                }
            }
        }
    }

    if (showRegisterDialog) {
        RegisterCaptainByDistributorDialog(
            distributorName = distributor.name,
            distributorId = distributor.id,
            onDismiss = { showRegisterDialog = false },
            onSubmit = { name, phone, email, vehType, vehNo, docNo, pin, aadhaarFront, aadhaarBack, dlPhoto, rcPhoto, onResult ->
                onRegisterCaptain(
                    name,
                    phone,
                    email,
                    vehType,
                    vehNo,
                    docNo,
                    pin,
                    aadhaarFront,
                    aadhaarBack,
                    dlPhoto,
                    rcPhoto
                ) { err ->
                    onResult(err)
                    if (err == null) showRegisterDialog = false
                }
            }
        )
    }

    if (showWithdrawDialog) {
        DistributorWithdrawDialog(
            availableBalance = distributor.walletBalance,
            onDismiss = { showWithdrawDialog = false },
            onSubmit = { amount, upiId ->
                val err = onRequestWithdrawal(amount, upiId)
                if (err == null) showWithdrawDialog = false
                err
            }
        )
    }

    if (showLogoutDialog) {
        AlertDialog(
            onDismissRequest = { showLogoutDialog = false },
            title = { Text("Logout from Distributor Panel?") },
            text = { Text("You will return to the main app screen and your distributor session will be cleared.") },
            confirmButton = {
                TextButton(
                    onClick = {
                        showLogoutDialog = false
                        onLogout()
                    }
                ) {
                    Text("Logout", color = StatusRed, fontWeight = FontWeight.Bold)
                }
            },
            dismissButton = {
                TextButton(onClick = { showLogoutDialog = false }) {
                    Text("Cancel")
                }
            }
        )
    }
}

@Composable
private fun DistributorTeamMemberCard(
    user: UserEntity,
    kyc: CaptainKycEntity?,
    showVerificationStatus: Boolean
) {
    val isCaptain = user.userRole() == UserRole.CAPTAIN
    val vehicleEnum = user.vehicleTypeEnum() ?: kyc?.vehicle()

    Surface(
        modifier = Modifier
            .fillMaxWidth()
            .border(
                width = 1.dp,
                color = if (user.isOnline) StatusGreen.copy(alpha = 0.5f) else OutlineLight,
                shape = RoundedCornerShape(18.dp)
            )
            .testTag("distributor_member_card_${user.phone}"),
        shape = RoundedCornerShape(18.dp),
        color = SurfaceCard,
        shadowElevation = 1.dp
    ) {
        Column(
            modifier = Modifier.padding(14.dp),
            verticalArrangement = Arrangement.spacedBy(8.dp)
        ) {
            Row(
                modifier = Modifier.fillMaxWidth(),
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.spacedBy(12.dp)
            ) {
                Box(
                    modifier = Modifier
                        .size(44.dp)
                        .clip(CircleShape)
                        .background(if (isCaptain) BrandBlack else BrandYellowSoft),
                    contentAlignment = Alignment.Center
                ) {
                    if (isCaptain && vehicleEnum != null) {
                        Icon(
                            imageVector = vehicleEnum.icon(),
                            contentDescription = vehicleEnum.displayName,
                            tint = BrandYellow,
                            modifier = Modifier.size(22.dp)
                        )
                    } else {
                        Text(
                            text = user.name.take(1).uppercase(),
                            style = MaterialTheme.typography.titleMedium,
                            fontWeight = FontWeight.Bold,
                            color = BrandBlack
                        )
                    }
                }

                Column(modifier = Modifier.weight(1f)) {
                    Text(
                        text = user.name,
                        style = MaterialTheme.typography.titleSmall,
                        fontWeight = FontWeight.Bold,
                        color = BrandBlack,
                        maxLines = 1,
                        overflow = TextOverflow.Ellipsis
                    )
                    Row(
                        horizontalArrangement = Arrangement.spacedBy(6.dp),
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        Icon(
                            imageVector = Icons.Rounded.Phone,
                            contentDescription = null,
                            tint = BrandMuted,
                            modifier = Modifier.size(13.dp)
                        )
                        Text(
                            text = user.phone,
                            style = MaterialTheme.typography.bodySmall,
                            color = BrandMuted
                        )
                    }
                    if (user.email.isNotBlank()) {
                        Text(
                            text = user.email,
                            style = MaterialTheme.typography.labelSmall,
                            color = BrandMuted,
                            maxLines = 1,
                            overflow = TextOverflow.Ellipsis
                        )
                    }
                }

                Surface(
                    shape = RoundedCornerShape(50),
                    color = if (user.isOnline) StatusGreenSoft else SurfaceVariantLight
                ) {
                    Row(
                        modifier = Modifier.padding(horizontal = 10.dp, vertical = 4.dp),
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.spacedBy(5.dp)
                    ) {
                        Box(
                            modifier = Modifier
                                .size(7.dp)
                                .clip(CircleShape)
                                .background(if (user.isOnline) StatusGreen else BrandMuted)
                        )
                        Text(
                            text = if (user.isOnline) "ONLINE" else "OFFLINE",
                            style = MaterialTheme.typography.labelSmall,
                            fontWeight = FontWeight.ExtraBold,
                            color = if (user.isOnline) StatusGreen else BrandMuted
                        )
                    }
                }
            }

            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.spacedBy(8.dp),
                verticalAlignment = Alignment.CenterVertically
            ) {
                Surface(
                    shape = RoundedCornerShape(8.dp),
                    color = if (isCaptain) BrandYellowSoft else SurfaceVariantLight
                ) {
                    Text(
                        text = if (isCaptain) {
                            "CAPTAIN · ${vehicleEnum?.displayName ?: "Bike"}"
                        } else {
                            "RIDER"
                        },
                        style = MaterialTheme.typography.labelSmall,
                        fontWeight = FontWeight.Bold,
                        color = BrandBlack,
                        modifier = Modifier.padding(horizontal = 8.dp, vertical = 4.dp)
                    )
                }

                if (user.vehicleNumber.isNotBlank()) {
                    MonoBadge(text = user.vehicleNumber)
                }

                if (showVerificationStatus && isCaptain) {
                    val (bg, fg, label) = when (kyc?.kycStatus) {
                        CaptainKycEntity.STATUS_APPROVED -> Triple(StatusGreenSoft, StatusGreen, "Verified")
                        CaptainKycEntity.STATUS_REJECTED -> Triple(StatusRedSoft, StatusRed, "Rejected")
                        else -> Triple(StatusAmberSoft, StatusAmber, "Pending Admin")
                    }
                    Surface(shape = RoundedCornerShape(8.dp), color = bg) {
                        Text(
                            text = label,
                            style = MaterialTheme.typography.labelSmall,
                            fontWeight = FontWeight.Bold,
                            color = fg,
                            modifier = Modifier.padding(horizontal = 8.dp, vertical = 4.dp)
                        )
                    }
                }
            }
        }
    }
}

private enum class DistributorDocSlot {
    AADHAAR_FRONT,
    AADHAAR_BACK,
    DRIVING_LICENCE,
    VEHICLE_RC
}

@Composable
private fun RegisterCaptainByDistributorDialog(
    distributorName: String,
    distributorId: String,
    onDismiss: () -> Unit,
    onSubmit: (
        name: String,
        phone: String,
        email: String,
        vehicleType: VehicleType,
        vehicleNumber: String,
        documentIdNumber: String,
        loginPin: String,
        aadhaarFrontBase64: String,
        aadhaarBackBase64: String,
        dlPhotoBase64: String,
        rcPhotoBase64: String,
        onResult: (String?) -> Unit
    ) -> Unit
) {
    val context = LocalContext.current
    val scope = rememberCoroutineScope()

    var name by remember { mutableStateOf("") }
    var phone by remember { mutableStateOf("") }
    var email by remember { mutableStateOf("") }
    var selectedVehicle by remember { mutableStateOf(VehicleType.BIKE) }
    var vehicleNumber by remember { mutableStateOf("") }
    var docNumber by remember { mutableStateOf("") }
    var loginPin by remember { mutableStateOf("") }
    var pinVisible by remember { mutableStateOf(false) }

    var aadhaarFrontBase64 by remember { mutableStateOf("") }
    var aadhaarBackBase64 by remember { mutableStateOf("") }
    var dlPhotoBase64 by remember { mutableStateOf("") }
    var rcPhotoBase64 by remember { mutableStateOf("") }

    var activePickerSlot by remember { mutableStateOf<DistributorDocSlot?>(null) }
    var compressingSlot by remember { mutableStateOf<DistributorDocSlot?>(null) }
    var isSubmitting by remember { mutableStateOf(false) }
    var errorMessage by remember { mutableStateOf<String?>(null) }

    fun applyBase64(slot: DistributorDocSlot, encoded: String) {
        when (slot) {
            DistributorDocSlot.AADHAAR_FRONT -> aadhaarFrontBase64 = encoded
            DistributorDocSlot.AADHAAR_BACK -> aadhaarBackBase64 = encoded
            DistributorDocSlot.DRIVING_LICENCE -> dlPhotoBase64 = encoded
            DistributorDocSlot.VEHICLE_RC -> rcPhotoBase64 = encoded
        }
        errorMessage = null
    }

    val galleryLauncher = rememberLauncherForActivityResult(
        contract = ActivityResultContracts.PickVisualMedia()
    ) { uri ->
        val slot = activePickerSlot
        if (uri != null && slot != null) {
            compressingSlot = slot
            scope.launch {
                val encoded = ImageBase64Util.uriToCompressedBase64(
                    context = context,
                    uri = uri,
                    maxDimensionPx = 560,
                    jpegQuality = 65
                )
                compressingSlot = null
                if (encoded != null) {
                    applyBase64(slot, encoded)
                } else {
                    errorMessage = "Could not load selected image. Please try another photo."
                }
            }
        }
    }

    val cameraLauncher = rememberLauncherForActivityResult(
        contract = ActivityResultContracts.TakePicturePreview()
    ) { bitmap ->
        val slot = activePickerSlot
        if (bitmap != null && slot != null) {
            compressingSlot = slot
            scope.launch {
                val encoded = ImageBase64Util.bitmapToCompressedBase64(
                    bitmap = bitmap,
                    maxDimensionPx = 560,
                    jpegQuality = 65
                )
                compressingSlot = null
                if (encoded != null) {
                    applyBase64(slot, encoded)
                } else {
                    errorMessage = "Could not process captured photo. Please try again."
                }
            }
        }
    }

    val uploadedDocsCount = listOf(
        aadhaarFrontBase64,
        aadhaarBackBase64,
        dlPhotoBase64,
        rcPhotoBase64
    ).count { it.isNotBlank() }

    Dialog(
        onDismissRequest = { if (!isSubmitting) onDismiss() },
        properties = DialogProperties(usePlatformDefaultWidth = false)
    ) {
        Surface(
            modifier = Modifier
                .fillMaxWidth()
                .padding(horizontal = 16.dp, vertical = 20.dp),
            shape = RoundedCornerShape(26.dp),
            color = SurfaceCard,
            shadowElevation = 8.dp
        ) {
            Column(
                modifier = Modifier
                    .padding(20.dp)
                    .verticalScroll(rememberScrollState()),
                verticalArrangement = Arrangement.spacedBy(12.dp)
            ) {
                Row(
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(10.dp)
                ) {
                    Box(
                        modifier = Modifier
                            .size(44.dp)
                            .clip(RoundedCornerShape(14.dp))
                            .background(BrandYellow),
                        contentAlignment = Alignment.Center
                    ) {
                        Icon(
                            imageVector = Icons.Rounded.PersonAdd,
                            contentDescription = "Register Captain",
                            tint = BrandBlack,
                            modifier = Modifier.size(22.dp)
                        )
                    }
                    Column(modifier = Modifier.weight(1f)) {
                        Text(
                            text = "Register New Captain",
                            style = MaterialTheme.typography.titleLarge,
                            fontWeight = FontWeight.ExtraBold,
                            color = BrandBlack
                        )
                        Text(
                            text = "Linked to $distributorName ($distributorId)",
                            style = MaterialTheme.typography.bodySmall,
                            color = BrandMuted
                        )
                    }
                }

                OutlinedTextField(
                    value = name,
                    onValueChange = { name = it; errorMessage = null },
                    label = { Text("Captain Full Name") },
                    singleLine = true,
                    enabled = !isSubmitting,
                    shape = RoundedCornerShape(14.dp),
                    colors = OutlinedTextFieldDefaults.colors(
                        focusedBorderColor = BrandBlack,
                        unfocusedBorderColor = OutlineLight
                    ),
                    modifier = Modifier
                        .fillMaxWidth()
                        .testTag("dist_reg_cap_name")
                )

                OutlinedTextField(
                    value = phone,
                    onValueChange = {
                        phone = it.filter { c -> c.isDigit() }.take(10)
                        errorMessage = null
                    },
                    label = { Text("Phone Number (10 digits)") },
                    singleLine = true,
                    enabled = !isSubmitting,
                    keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Phone),
                    shape = RoundedCornerShape(14.dp),
                    colors = OutlinedTextFieldDefaults.colors(
                        focusedBorderColor = BrandBlack,
                        unfocusedBorderColor = OutlineLight
                    ),
                    modifier = Modifier
                        .fillMaxWidth()
                        .testTag("dist_reg_cap_phone")
                )

                OutlinedTextField(
                    value = email,
                    onValueChange = { email = it; errorMessage = null },
                    label = { Text("Email Address (Captain Login)") },
                    placeholder = { Text("e.g., captain@example.com") },
                    leadingIcon = {
                        Icon(
                            imageVector = Icons.Rounded.Email,
                            contentDescription = "Email Address",
                            tint = BrandBlack
                        )
                    },
                    singleLine = true,
                    enabled = !isSubmitting,
                    keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Email),
                    shape = RoundedCornerShape(14.dp),
                    colors = OutlinedTextFieldDefaults.colors(
                        focusedBorderColor = BrandBlack,
                        unfocusedBorderColor = OutlineLight
                    ),
                    modifier = Modifier
                        .fillMaxWidth()
                        .testTag("dist_reg_cap_email")
                )

                Column(verticalArrangement = Arrangement.spacedBy(6.dp)) {
                    Text(
                        text = "Vehicle Type",
                        style = MaterialTheme.typography.labelLarge,
                        fontWeight = FontWeight.Bold,
                        color = BrandBlack
                    )
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.spacedBy(8.dp)
                    ) {
                        VehicleType.entries.forEach { vehicle ->
                            val selected = selectedVehicle == vehicle
                            Surface(
                                onClick = { if (!isSubmitting) selectedVehicle = vehicle },
                                shape = RoundedCornerShape(12.dp),
                                color = if (selected) BrandBlack else SurfaceVariantLight,
                                modifier = Modifier
                                    .weight(1f)
                                    .height(48.dp)
                                    .border(
                                        width = if (selected) 2.dp else 0.dp,
                                        color = BrandYellow,
                                        shape = RoundedCornerShape(12.dp)
                                    )
                                    .testTag("dist_reg_veh_${vehicle.name.lowercase()}")
                            ) {
                                Row(
                                    verticalAlignment = Alignment.CenterVertically,
                                    horizontalArrangement = Arrangement.Center
                                ) {
                                    Icon(
                                        imageVector = vehicle.icon(),
                                        contentDescription = vehicle.displayName,
                                        tint = if (selected) BrandYellow else BrandBlack,
                                        modifier = Modifier.size(18.dp)
                                    )
                                    Spacer(modifier = Modifier.width(4.dp))
                                    Text(
                                        text = vehicle.displayName,
                                        style = MaterialTheme.typography.labelMedium,
                                        fontWeight = FontWeight.Bold,
                                        color = if (selected) Color.White else BrandBlack
                                    )
                                }
                            }
                        }
                    }
                }

                OutlinedTextField(
                    value = vehicleNumber,
                    onValueChange = { vehicleNumber = it.uppercase(); errorMessage = null },
                    label = { Text("Vehicle Number") },
                    placeholder = { Text("e.g., WB 66 AB 1234") },
                    singleLine = true,
                    enabled = !isSubmitting,
                    shape = RoundedCornerShape(14.dp),
                    colors = OutlinedTextFieldDefaults.colors(
                        focusedBorderColor = BrandBlack,
                        unfocusedBorderColor = OutlineLight
                    ),
                    modifier = Modifier
                        .fillMaxWidth()
                        .testTag("dist_reg_cap_vehicle_no")
                )

                OutlinedTextField(
                    value = docNumber,
                    onValueChange = { docNumber = it; errorMessage = null },
                    label = { Text("Aadhaar / Driving Licence No") },
                    singleLine = true,
                    enabled = !isSubmitting,
                    shape = RoundedCornerShape(14.dp),
                    colors = OutlinedTextFieldDefaults.colors(
                        focusedBorderColor = BrandBlack,
                        unfocusedBorderColor = OutlineLight
                    ),
                    modifier = Modifier
                        .fillMaxWidth()
                        .testTag("dist_reg_cap_doc_no")
                )

                OutlinedTextField(
                    value = loginPin,
                    onValueChange = { loginPin = it; errorMessage = null },
                    label = { Text("Login Password (min 6 characters)") },
                    singleLine = true,
                    enabled = !isSubmitting,
                    visualTransformation = if (pinVisible) {
                        VisualTransformation.None
                    } else {
                        PasswordVisualTransformation()
                    },
                    trailingIcon = {
                        IconButton(onClick = { pinVisible = !pinVisible }) {
                            Icon(
                                imageVector = if (pinVisible) {
                                    Icons.Rounded.VisibilityOff
                                } else {
                                    Icons.Rounded.Visibility
                                },
                                contentDescription = if (pinVisible) "Hide Password" else "Show Password"
                            )
                        }
                    },
                    shape = RoundedCornerShape(14.dp),
                    colors = OutlinedTextFieldDefaults.colors(
                        focusedBorderColor = BrandBlack,
                        unfocusedBorderColor = OutlineLight
                    ),
                    modifier = Modifier
                        .fillMaxWidth()
                        .testTag("dist_reg_cap_pin")
                )

                // Document Upload / KYC Photos Section
                Surface(
                    shape = RoundedCornerShape(16.dp),
                    color = SurfaceVariantLight.copy(alpha = 0.55f),
                    modifier = Modifier
                        .fillMaxWidth()
                        .border(1.dp, OutlineLight, RoundedCornerShape(16.dp))
                ) {
                    Column(
                        modifier = Modifier.padding(12.dp),
                        verticalArrangement = Arrangement.spacedBy(10.dp)
                    ) {
                        Row(
                            modifier = Modifier.fillMaxWidth(),
                            horizontalArrangement = Arrangement.SpaceBetween,
                            verticalAlignment = Alignment.CenterVertically
                        ) {
                            Row(
                                verticalAlignment = Alignment.CenterVertically,
                                horizontalArrangement = Arrangement.spacedBy(6.dp)
                            ) {
                                Icon(
                                    imageVector = Icons.Rounded.Badge,
                                    contentDescription = null,
                                    tint = BrandBlack,
                                    modifier = Modifier.size(18.dp)
                                )
                                Text(
                                    text = "KYC Document Photos",
                                    style = MaterialTheme.typography.titleSmall,
                                    fontWeight = FontWeight.ExtraBold,
                                    color = BrandBlack
                                )
                            }
                            Surface(
                                shape = RoundedCornerShape(50),
                                color = if (uploadedDocsCount == 4) StatusGreenSoft else BrandYellowSoft
                            ) {
                                Text(
                                    text = "$uploadedDocsCount/4 Uploaded",
                                    style = MaterialTheme.typography.labelSmall,
                                    fontWeight = FontWeight.Bold,
                                    color = if (uploadedDocsCount == 4) StatusGreen else BrandBlack,
                                    modifier = Modifier.padding(horizontal = 8.dp, vertical = 3.dp)
                                )
                            }
                        }

                        DistributorKycDocUploadCard(
                            title = "Aadhaar Card — Front",
                            subtitle = "Clear front photo with name & number",
                            base64Image = aadhaarFrontBase64,
                            isCompressing = compressingSlot == DistributorDocSlot.AADHAAR_FRONT,
                            enabled = !isSubmitting,
                            tagPrefix = "dist_reg_doc_aadhaar_front",
                            onPickGallery = {
                                activePickerSlot = DistributorDocSlot.AADHAAR_FRONT
                                galleryLauncher.launch(
                                    PickVisualMediaRequest(ActivityResultContracts.PickVisualMedia.ImageOnly)
                                )
                            },
                            onTakeCamera = {
                                activePickerSlot = DistributorDocSlot.AADHAAR_FRONT
                                cameraLauncher.launch(null)
                            },
                            onRemove = { aadhaarFrontBase64 = "" }
                        )

                        DistributorKycDocUploadCard(
                            title = "Aadhaar Card — Back",
                            subtitle = "Clear back photo with address",
                            base64Image = aadhaarBackBase64,
                            isCompressing = compressingSlot == DistributorDocSlot.AADHAAR_BACK,
                            enabled = !isSubmitting,
                            tagPrefix = "dist_reg_doc_aadhaar_back",
                            onPickGallery = {
                                activePickerSlot = DistributorDocSlot.AADHAAR_BACK
                                galleryLauncher.launch(
                                    PickVisualMediaRequest(ActivityResultContracts.PickVisualMedia.ImageOnly)
                                )
                            },
                            onTakeCamera = {
                                activePickerSlot = DistributorDocSlot.AADHAAR_BACK
                                cameraLauncher.launch(null)
                            },
                            onRemove = { aadhaarBackBase64 = "" }
                        )

                        DistributorKycDocUploadCard(
                            title = "Driving Licence Photo",
                            subtitle = "Valid DL showing number & validity",
                            base64Image = dlPhotoBase64,
                            isCompressing = compressingSlot == DistributorDocSlot.DRIVING_LICENCE,
                            enabled = !isSubmitting,
                            tagPrefix = "dist_reg_doc_dl",
                            onPickGallery = {
                                activePickerSlot = DistributorDocSlot.DRIVING_LICENCE
                                galleryLauncher.launch(
                                    PickVisualMediaRequest(ActivityResultContracts.PickVisualMedia.ImageOnly)
                                )
                            },
                            onTakeCamera = {
                                activePickerSlot = DistributorDocSlot.DRIVING_LICENCE
                                cameraLauncher.launch(null)
                            },
                            onRemove = { dlPhotoBase64 = "" }
                        )

                        DistributorKycDocUploadCard(
                            title = "Vehicle RC / Number Plate",
                            subtitle = "RC card or clear vehicle plate photo",
                            base64Image = rcPhotoBase64,
                            isCompressing = compressingSlot == DistributorDocSlot.VEHICLE_RC,
                            enabled = !isSubmitting,
                            tagPrefix = "dist_reg_doc_rc",
                            onPickGallery = {
                                activePickerSlot = DistributorDocSlot.VEHICLE_RC
                                galleryLauncher.launch(
                                    PickVisualMediaRequest(ActivityResultContracts.PickVisualMedia.ImageOnly)
                                )
                            },
                            onTakeCamera = {
                                activePickerSlot = DistributorDocSlot.VEHICLE_RC
                                cameraLauncher.launch(null)
                            },
                            onRemove = { rcPhotoBase64 = "" }
                        )
                    }
                }

                Surface(
                    shape = RoundedCornerShape(12.dp),
                    color = BrandYellowSoft,
                    modifier = Modifier.fillMaxWidth()
                ) {
                    Text(
                        text = "Email login & KYC photos are saved under /users & /captains as \"Pending Admin Verification\" (distributorId: $distributorId).",
                        style = MaterialTheme.typography.labelSmall,
                        color = BrandBlack,
                        modifier = Modifier.padding(horizontal = 12.dp, vertical = 8.dp)
                    )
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

                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.spacedBy(10.dp)
                ) {
                    OutlinedButton(
                        onClick = onDismiss,
                        enabled = !isSubmitting,
                        shape = RoundedCornerShape(14.dp),
                        modifier = Modifier
                            .weight(1f)
                            .height(48.dp)
                    ) {
                        Text("Cancel", color = BrandBlack)
                    }
                    Button(
                        onClick = {
                            if (compressingSlot != null) {
                                errorMessage = "Please wait for photo upload to finish."
                                return@Button
                            }
                            isSubmitting = true
                            errorMessage = null
                            onSubmit(
                                name,
                                phone,
                                email,
                                selectedVehicle,
                                vehicleNumber,
                                docNumber,
                                loginPin,
                                aadhaarFrontBase64,
                                aadhaarBackBase64,
                                dlPhotoBase64,
                                rcPhotoBase64
                            ) { err ->
                                isSubmitting = false
                                errorMessage = err
                            }
                        },
                        enabled = !isSubmitting && compressingSlot == null,
                        shape = RoundedCornerShape(14.dp),
                        colors = ButtonDefaults.buttonColors(
                            containerColor = BrandBlack,
                            contentColor = BrandYellow
                        ),
                        modifier = Modifier
                            .weight(1f)
                            .height(48.dp)
                            .testTag("dist_reg_cap_submit")
                    ) {
                        if (isSubmitting) {
                            CircularProgressIndicator(
                                color = BrandYellow,
                                strokeWidth = 2.dp,
                                modifier = Modifier.size(20.dp)
                            )
                        } else {
                            Text(
                                text = "Register",
                                style = MaterialTheme.typography.labelLarge,
                                fontWeight = FontWeight.Bold
                            )
                        }
                    }
                }
            }
        }
    }
}

@Composable
private fun DistributorKycDocUploadCard(
    title: String,
    subtitle: String,
    base64Image: String,
    isCompressing: Boolean,
    enabled: Boolean,
    tagPrefix: String,
    onPickGallery: () -> Unit,
    onTakeCamera: () -> Unit,
    onRemove: () -> Unit
) {
    val bitmap = remember(base64Image) { ImageBase64Util.decodeBase64ToImageBitmap(base64Image) }
    val hasPhoto = bitmap != null

    Surface(
        shape = RoundedCornerShape(14.dp),
        color = SurfaceCard,
        modifier = Modifier
            .fillMaxWidth()
            .border(
                width = 1.dp,
                color = if (hasPhoto) StatusGreen else OutlineLight,
                shape = RoundedCornerShape(14.dp)
            )
    ) {
        Column(
            modifier = Modifier.padding(10.dp),
            verticalArrangement = Arrangement.spacedBy(8.dp)
        ) {
            Row(
                modifier = Modifier.fillMaxWidth(),
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.spacedBy(10.dp)
            ) {
                Box(
                    modifier = Modifier
                        .size(54.dp)
                        .clip(RoundedCornerShape(10.dp))
                        .background(if (hasPhoto) BrandBlack else BrandYellowSoft),
                    contentAlignment = Alignment.Center
                ) {
                    when {
                        isCompressing -> CircularProgressIndicator(
                            color = BrandBlack,
                            strokeWidth = 2.dp,
                            modifier = Modifier.size(20.dp)
                        )
                        bitmap != null -> Image(
                            bitmap = bitmap,
                            contentDescription = "$title preview",
                            contentScale = ContentScale.Crop,
                            modifier = Modifier.fillMaxSize()
                        )
                        else -> Icon(
                            imageVector = Icons.Rounded.PhotoLibrary,
                            contentDescription = title,
                            tint = BrandBlack,
                            modifier = Modifier.size(22.dp)
                        )
                    }
                }

                Column(modifier = Modifier.weight(1f)) {
                    Row(
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.spacedBy(6.dp)
                    ) {
                        Text(
                            text = title,
                            style = MaterialTheme.typography.labelLarge,
                            fontWeight = FontWeight.Bold,
                            color = BrandBlack,
                            maxLines = 1,
                            overflow = TextOverflow.Ellipsis,
                            modifier = Modifier.weight(1f, fill = false)
                        )
                        if (hasPhoto) {
                            Icon(
                                imageVector = Icons.Rounded.CheckCircle,
                                contentDescription = "Uploaded",
                                tint = StatusGreen,
                                modifier = Modifier.size(16.dp)
                            )
                        }
                    }
                    Text(
                        text = if (hasPhoto) "Photo ready for Admin review" else subtitle,
                        style = MaterialTheme.typography.labelSmall,
                        color = if (hasPhoto) StatusGreen else BrandMuted,
                        maxLines = 1,
                        overflow = TextOverflow.Ellipsis
                    )
                }

                if (hasPhoto && enabled) {
                    IconButton(
                        onClick = onRemove,
                        modifier = Modifier.testTag("${tagPrefix}_remove")
                    ) {
                        Icon(
                            imageVector = Icons.Rounded.Close,
                            contentDescription = "Remove $title",
                            tint = StatusRed,
                            modifier = Modifier.size(20.dp)
                        )
                    }
                }
            }

            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.spacedBy(8.dp)
            ) {
                OutlinedButton(
                    onClick = onPickGallery,
                    enabled = enabled && !isCompressing,
                    shape = RoundedCornerShape(10.dp),
                    contentPadding = PaddingValues(horizontal = 10.dp, vertical = 0.dp),
                    modifier = Modifier
                        .weight(1f)
                        .height(48.dp)
                        .testTag("${tagPrefix}_gallery")
                ) {
                    Icon(
                        imageVector = Icons.Rounded.PhotoLibrary,
                        contentDescription = null,
                        tint = BrandBlack,
                        modifier = Modifier.size(16.dp)
                    )
                    Spacer(modifier = Modifier.width(6.dp))
                    Text(
                        text = if (hasPhoto) "Replace" else "Gallery",
                        style = MaterialTheme.typography.labelMedium,
                        fontWeight = FontWeight.Bold,
                        color = BrandBlack,
                        maxLines = 1
                    )
                }

                Button(
                    onClick = onTakeCamera,
                    enabled = enabled && !isCompressing,
                    shape = RoundedCornerShape(10.dp),
                    contentPadding = PaddingValues(horizontal = 10.dp, vertical = 0.dp),
                    colors = ButtonDefaults.buttonColors(
                        containerColor = BrandYellow,
                        contentColor = BrandBlack
                    ),
                    modifier = Modifier
                        .weight(1f)
                        .height(48.dp)
                        .testTag("${tagPrefix}_camera")
                ) {
                    Icon(
                        imageVector = Icons.Rounded.CameraAlt,
                        contentDescription = null,
                        tint = BrandBlack,
                        modifier = Modifier.size(16.dp)
                    )
                    Spacer(modifier = Modifier.width(6.dp))
                    Text(
                        text = "Camera",
                        style = MaterialTheme.typography.labelMedium,
                        fontWeight = FontWeight.Bold,
                        color = BrandBlack,
                        maxLines = 1
                    )
                }
            }
        }
    }
}

@Composable
private fun DistributorWalletContent(
    distributor: DistributorEntity,
    defaultCommissionPercent: Double,
    earnings: List<DistributorEarningEntity>,
    withdrawals: List<DistributorWithdrawalEntity>,
    onOpenWithdrawDialog: () -> Unit,
    modifier: Modifier = Modifier
) {
    val effectiveRate = distributor.effectiveCommissionRate(defaultCommissionPercent)
    val isCustomRate = distributor.commissionRate != null

    LazyColumn(
        modifier = modifier.fillMaxWidth(),
        verticalArrangement = Arrangement.spacedBy(12.dp),
        contentPadding = PaddingValues(bottom = 24.dp)
    ) {
        // Wallet Hero Card
        item {
            Surface(
                modifier = Modifier
                    .fillMaxWidth()
                    .testTag("distributor_wallet_card"),
                shape = RoundedCornerShape(22.dp),
                color = BrandBlack,
                shadowElevation = 3.dp
            ) {
                Column(
                    modifier = Modifier.padding(18.dp),
                    verticalArrangement = Arrangement.spacedBy(14.dp)
                ) {
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.SpaceBetween,
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        Column {
                            Text(
                                text = "Available Wallet Balance",
                                style = MaterialTheme.typography.labelSmall,
                                color = Color.White.copy(alpha = 0.7f)
                            )
                            Text(
                                text = formatRupee(distributor.walletBalance),
                                style = MaterialTheme.typography.displaySmall,
                                fontWeight = FontWeight.ExtraBold,
                                color = BrandYellow
                            )
                        }
                        Box(
                            modifier = Modifier
                                .size(48.dp)
                                .clip(RoundedCornerShape(14.dp))
                                .background(BrandYellow.copy(alpha = 0.16f)),
                            contentAlignment = Alignment.Center
                        ) {
                            Icon(
                                imageVector = Icons.Rounded.AccountBalanceWallet,
                                contentDescription = "Wallet balance",
                                tint = BrandYellow,
                                modifier = Modifier.size(26.dp)
                            )
                        }
                    }

                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.spacedBy(10.dp)
                    ) {
                        Surface(
                            modifier = Modifier.weight(1f),
                            shape = RoundedCornerShape(14.dp),
                            color = Color.White.copy(alpha = 0.08f)
                        ) {
                            Column(modifier = Modifier.padding(12.dp)) {
                                Text(
                                    text = "Total Commission Earned",
                                    style = MaterialTheme.typography.labelSmall,
                                    color = Color.White.copy(alpha = 0.7f)
                                )
                                Text(
                                    text = formatRupee(distributor.totalEarned),
                                    style = MaterialTheme.typography.titleMedium,
                                    fontWeight = FontWeight.ExtraBold,
                                    color = Color.White
                                )
                            }
                        }
                        Surface(
                            modifier = Modifier.weight(1f),
                            shape = RoundedCornerShape(14.dp),
                            color = Color.White.copy(alpha = 0.08f)
                        ) {
                            Column(modifier = Modifier.padding(12.dp)) {
                                Text(
                                    text = "Commission Rate",
                                    style = MaterialTheme.typography.labelSmall,
                                    color = Color.White.copy(alpha = 0.7f)
                                )
                                Text(
                                    text = "${formatPercent(effectiveRate)} ${if (isCustomRate) "(custom)" else "(default)"}",
                                    style = MaterialTheme.typography.titleMedium,
                                    fontWeight = FontWeight.ExtraBold,
                                    color = BrandYellow
                                )
                            }
                        }
                    }

                    Button(
                        onClick = onOpenWithdrawDialog,
                        enabled = distributor.walletBalance > 0.0,
                        shape = RoundedCornerShape(14.dp),
                        colors = ButtonDefaults.buttonColors(
                            containerColor = BrandYellow,
                            contentColor = BrandBlack,
                            disabledContainerColor = Color.White.copy(alpha = 0.14f),
                            disabledContentColor = Color.White.copy(alpha = 0.45f)
                        ),
                        modifier = Modifier
                            .fillMaxWidth()
                            .height(50.dp)
                            .testTag("distributor_withdraw_money_button")
                    ) {
                        Icon(
                            imageVector = Icons.Rounded.Payments,
                            contentDescription = "Withdraw money",
                            modifier = Modifier.size(20.dp)
                        )
                        Spacer(modifier = Modifier.width(8.dp))
                        Text(
                            text = "Withdraw Money",
                            style = MaterialTheme.typography.titleSmall,
                            fontWeight = FontWeight.ExtraBold
                        )
                    }
                }
            }
        }

        // Withdrawal History Header
        item {
            Row(
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.spacedBy(6.dp),
                modifier = Modifier.padding(top = 4.dp)
            ) {
                Icon(
                    imageVector = Icons.Rounded.History,
                    contentDescription = null,
                    tint = BrandBlack,
                    modifier = Modifier.size(18.dp)
                )
                Text(
                    text = "Withdrawal History (${withdrawals.size})",
                    style = MaterialTheme.typography.titleSmall,
                    fontWeight = FontWeight.ExtraBold,
                    color = BrandBlack
                )
            }
        }

        if (withdrawals.isEmpty()) {
            item {
                Surface(
                    modifier = Modifier.fillMaxWidth(),
                    shape = RoundedCornerShape(16.dp),
                    color = SurfaceCard
                ) {
                    Text(
                        text = "No withdrawal requests yet.",
                        style = MaterialTheme.typography.bodySmall,
                        color = BrandMuted,
                        modifier = Modifier.padding(16.dp)
                    )
                }
            }
        } else {
            items(withdrawals, key = { "wd_${it.id}" }) { wd ->
                val isPaid = wd.status.equals(DistributorWithdrawalEntity.STATUS_PAID, ignoreCase = true)
                val isPending = wd.status.equals(DistributorWithdrawalEntity.STATUS_PENDING, ignoreCase = true)
                Surface(
                    modifier = Modifier
                        .fillMaxWidth()
                        .border(1.dp, OutlineLight, RoundedCornerShape(16.dp)),
                    shape = RoundedCornerShape(16.dp),
                    color = SurfaceCard
                ) {
                    Row(
                        modifier = Modifier
                            .fillMaxWidth()
                            .padding(14.dp),
                        horizontalArrangement = Arrangement.SpaceBetween,
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        Column(modifier = Modifier.weight(1f)) {
                            Text(
                                text = formatRupee(wd.amount),
                                style = MaterialTheme.typography.titleMedium,
                                fontWeight = FontWeight.ExtraBold,
                                color = BrandBlack
                            )
                            Text(
                                text = "UPI: ${wd.upiId}",
                                style = MaterialTheme.typography.bodySmall,
                                color = BrandBlack
                            )
                            Text(
                                text = formatTimestamp(wd.requestedAt),
                                style = MaterialTheme.typography.labelSmall,
                                color = BrandMuted
                            )
                        }
                        Surface(
                            shape = RoundedCornerShape(50),
                            color = when {
                                isPaid -> StatusGreenSoft
                                isPending -> BrandYellowSoft
                                else -> StatusRedSoft
                            }
                        ) {
                            Text(
                                text = wd.status,
                                style = MaterialTheme.typography.labelSmall,
                                fontWeight = FontWeight.ExtraBold,
                                color = when {
                                    isPaid -> StatusGreen
                                    isPending -> BrandBlack
                                    else -> StatusRed
                                },
                                modifier = Modifier.padding(horizontal = 10.dp, vertical = 5.dp)
                            )
                        }
                    }
                }
            }
        }

        // Commission Earnings History Header
        item {
            Row(
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.spacedBy(6.dp),
                modifier = Modifier.padding(top = 4.dp)
            ) {
                Icon(
                    imageVector = Icons.Rounded.AccountBalanceWallet,
                    contentDescription = null,
                    tint = BrandBlack,
                    modifier = Modifier.size(18.dp)
                )
                Text(
                    text = "Commission Earnings (${earnings.size})",
                    style = MaterialTheme.typography.titleSmall,
                    fontWeight = FontWeight.ExtraBold,
                    color = BrandBlack
                )
            }
        }

        if (earnings.isEmpty()) {
            item {
                Surface(
                    modifier = Modifier.fillMaxWidth(),
                    shape = RoundedCornerShape(16.dp),
                    color = SurfaceCard
                ) {
                    Text(
                        text = "When your linked Captains complete rides, your ${formatPercent(effectiveRate)} commission will appear here automatically.",
                        style = MaterialTheme.typography.bodySmall,
                        color = BrandMuted,
                        modifier = Modifier.padding(16.dp)
                    )
                }
            }
        } else {
            items(earnings, key = { "earn_${it.id}" }) { entry ->
                Surface(
                    modifier = Modifier
                        .fillMaxWidth()
                        .border(1.dp, OutlineLight, RoundedCornerShape(16.dp)),
                    shape = RoundedCornerShape(16.dp),
                    color = SurfaceCard
                ) {
                    Row(
                        modifier = Modifier
                            .fillMaxWidth()
                            .padding(14.dp),
                        horizontalArrangement = Arrangement.SpaceBetween,
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        Column(modifier = Modifier.weight(1f)) {
                            Text(
                                text = entry.captainName.ifBlank { "Captain" },
                                style = MaterialTheme.typography.titleSmall,
                                fontWeight = FontWeight.Bold,
                                color = BrandBlack
                            )
                            Text(
                                text = "Ride ${entry.rideId} · Fare ₹${entry.rideFare} (${formatPercent(entry.commissionRate)})",
                                style = MaterialTheme.typography.bodySmall,
                                color = BrandMuted
                            )
                            Text(
                                text = formatTimestamp(entry.timestamp),
                                style = MaterialTheme.typography.labelSmall,
                                color = BrandMuted
                            )
                        }
                        Surface(
                            shape = RoundedCornerShape(10.dp),
                            color = StatusGreenSoft
                        ) {
                            Text(
                                text = "+${formatRupee(entry.commissionAmount)}",
                                style = MaterialTheme.typography.labelLarge,
                                fontWeight = FontWeight.ExtraBold,
                                color = StatusGreen,
                                modifier = Modifier.padding(horizontal = 10.dp, vertical = 6.dp)
                            )
                        }
                    }
                }
            }
        }
    }
}

@Composable
private fun DistributorWithdrawDialog(
    availableBalance: Double,
    onDismiss: () -> Unit,
    onSubmit: (amount: Double, upiId: String) -> String?
) {
    var amountText by remember { mutableStateOf("") }
    var upiIdText by remember { mutableStateOf("") }
    var errorMsg by remember { mutableStateOf<String?>(null) }

    Dialog(
        onDismissRequest = onDismiss,
        properties = DialogProperties(usePlatformDefaultWidth = false)
    ) {
        Surface(
            modifier = Modifier
                .fillMaxWidth()
                .padding(horizontal = 20.dp),
            shape = RoundedCornerShape(24.dp),
            color = SurfaceCard,
            shadowElevation = 8.dp
        ) {
            Column(
                modifier = Modifier.padding(20.dp),
                verticalArrangement = Arrangement.spacedBy(12.dp)
            ) {
                Text(
                    text = "Withdraw Commission",
                    style = MaterialTheme.typography.titleLarge,
                    fontWeight = FontWeight.ExtraBold,
                    color = BrandBlack
                )
                Surface(
                    shape = RoundedCornerShape(12.dp),
                    color = BrandYellowSoft,
                    modifier = Modifier.fillMaxWidth()
                ) {
                    Text(
                        text = "Available Balance: ${formatRupee(availableBalance)}",
                        style = MaterialTheme.typography.labelLarge,
                        fontWeight = FontWeight.Bold,
                        color = BrandBlack,
                        modifier = Modifier.padding(horizontal = 12.dp, vertical = 10.dp)
                    )
                }

                OutlinedTextField(
                    value = amountText,
                    onValueChange = {
                        amountText = it.filter { c -> c.isDigit() || c == '.' }.take(8)
                        errorMsg = null
                    },
                    label = { Text("Amount (₹)") },
                    placeholder = { Text("Max ${formatRupee(availableBalance)}") },
                    singleLine = true,
                    keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Decimal),
                    shape = RoundedCornerShape(14.dp),
                    colors = OutlinedTextFieldDefaults.colors(
                        focusedBorderColor = BrandBlack,
                        unfocusedBorderColor = OutlineLight
                    ),
                    modifier = Modifier
                        .fillMaxWidth()
                        .testTag("dist_withdraw_amount_input")
                )

                OutlinedTextField(
                    value = upiIdText,
                    onValueChange = {
                        upiIdText = it.trim()
                        errorMsg = null
                    },
                    label = { Text("UPI ID") },
                    placeholder = { Text("e.g., name@ybl or name@oksbi") },
                    singleLine = true,
                    shape = RoundedCornerShape(14.dp),
                    colors = OutlinedTextFieldDefaults.colors(
                        focusedBorderColor = BrandBlack,
                        unfocusedBorderColor = OutlineLight
                    ),
                    modifier = Modifier
                        .fillMaxWidth()
                        .testTag("dist_withdraw_upi_input")
                )

                errorMsg?.let { err ->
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

                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.spacedBy(10.dp)
                ) {
                    OutlinedButton(
                        onClick = onDismiss,
                        shape = RoundedCornerShape(14.dp),
                        modifier = Modifier
                            .weight(1f)
                            .height(48.dp)
                    ) {
                        Text("Cancel", color = BrandBlack)
                    }
                    Button(
                        onClick = {
                            val parsed = amountText.toDoubleOrNull()
                            if (parsed == null) {
                                errorMsg = "Enter a valid amount in ₹"
                            } else {
                                errorMsg = onSubmit(parsed, upiIdText)
                            }
                        },
                        shape = RoundedCornerShape(14.dp),
                        colors = ButtonDefaults.buttonColors(
                            containerColor = BrandBlack,
                            contentColor = BrandYellow
                        ),
                        modifier = Modifier
                            .weight(1f)
                            .height(48.dp)
                            .testTag("dist_withdraw_submit_button")
                    ) {
                        Text("Submit", fontWeight = FontWeight.Bold)
                    }
                }
            }
        }
    }
}
