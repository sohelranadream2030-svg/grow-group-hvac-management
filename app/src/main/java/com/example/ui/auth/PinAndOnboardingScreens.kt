package com.example.ui.auth

import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.navigationBarsPadding
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.statusBarsPadding
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.layout.widthIn
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.rounded.Backspace
import androidx.compose.material.icons.automirrored.rounded.Logout
import androidx.compose.material.icons.rounded.Badge
import androidx.compose.material.icons.rounded.Email
import androidx.compose.material.icons.rounded.Fingerprint
import androidx.compose.material.icons.rounded.LockReset
import androidx.compose.material.icons.rounded.Person
import androidx.compose.material.icons.rounded.Phone
import androidx.compose.material.icons.rounded.VerifiedUser
import androidx.compose.material3.Button
import androidx.compose.material3.Card
import androidx.compose.material3.CardDefaults
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.example.core.BiometricHelper
import com.example.core.CompanyConstants
import com.example.core.MoneyMath
import com.example.core.PinVerifyResult
import com.example.core.SecurityStore
import com.example.data.UserProfile
import com.example.ui.components.GrowLogoBadge
import com.example.ui.theme.JetBrainsMono
import kotlinx.coroutines.delay
import kotlinx.coroutines.launch

@Composable
fun RegistrationOnboardingScreen(
    uid: String,
    googleEmail: String,
    googleName: String,
    securityStore: SecurityStore,
    onCompleteRegistration: (UserProfile) -> Unit,
    onSignOut: () -> Unit,
) {
    val scope = rememberCoroutineScope()
    var step by remember { mutableIntStateOf(1) } // 1 = Profile Details, 2 = Create 6-Digit PIN
    var fullName by remember { mutableStateOf(googleName.ifBlank { "" }) }
    var mobile by remember { mutableStateOf("") }
    var designation by remember { mutableStateOf(CompanyConstants.DEFAULT_DESIGNATION) }
    var backupEmail by remember { mutableStateOf(googleEmail) }
    var openingCash by remember { mutableStateOf("0.00") }

    var pinEntry by remember { mutableStateOf("") }
    var pinConfirm by remember { mutableStateOf("") }
    var confirming by remember { mutableStateOf(false) }
    var errorMsg by remember { mutableStateOf<String?>(null) }
    var saving by remember { mutableStateOf(false) }

    Box(
        modifier = Modifier
            .fillMaxSize()
            .background(MaterialTheme.colorScheme.background)
            .statusBarsPadding()
            .navigationBarsPadding(),
        contentAlignment = Alignment.Center,
    ) {
        Column(
            modifier = Modifier
                .widthIn(max = 480.dp)
                .fillMaxWidth()
                .verticalScroll(rememberScrollState())
                .padding(20.dp),
            horizontalAlignment = Alignment.CenterHorizontally,
        ) {
            GrowLogoBadge(height = 56.dp, horizontalPadding = 16.dp, verticalPadding = 10.dp)
            Spacer(Modifier.height(10.dp))
            Text(
                if (step == 1) "Complete Account Registration" else "Create Secure 6-Digit PIN",
                style = MaterialTheme.typography.headlineSmall,
                fontWeight = FontWeight.Bold,
                textAlign = TextAlign.Center,
            )
            Text(
                if (step == 1) "Step 1 of 2 • Verified Company Identity" else "Step 2 of 2 • Encrypted Trusted-Device Unlock",
                style = MaterialTheme.typography.bodySmall,
                color = MaterialTheme.colorScheme.onSurfaceVariant,
            )
            Spacer(Modifier.height(18.dp))

            if (step == 1) {
                Card(
                    modifier = Modifier.fillMaxWidth(),
                    shape = RoundedCornerShape(20.dp),
                    colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surface),
                    border = BorderStroke(1.dp, MaterialTheme.colorScheme.outlineVariant),
                ) {
                    Column(modifier = Modifier.padding(18.dp), verticalArrangement = Arrangement.spacedBy(12.dp)) {
                        Surface(
                            color = MaterialTheme.colorScheme.primaryContainer.copy(alpha = 0.55f),
                            shape = RoundedCornerShape(12.dp),
                            modifier = Modifier.fillMaxWidth(),
                        ) {
                            Row(
                                modifier = Modifier.padding(12.dp),
                                verticalAlignment = Alignment.CenterVertically,
                            ) {
                                Icon(Icons.Rounded.VerifiedUser, contentDescription = null, tint = MaterialTheme.colorScheme.primary)
                                Spacer(Modifier.width(10.dp))
                                Column {
                                    Text("Verified Email", style = MaterialTheme.typography.labelSmall, color = MaterialTheme.colorScheme.onSurfaceVariant)
                                    Text(googleEmail, style = MaterialTheme.typography.bodyMedium, fontWeight = FontWeight.SemiBold)
                                }
                            }
                        }
                        OutlinedTextField(
                            value = fullName,
                            onValueChange = { fullName = it; errorMsg = null },
                            label = { Text("Full Name *") },
                            leadingIcon = { Icon(Icons.Rounded.Person, null) },
                            singleLine = true,
                            modifier = Modifier.fillMaxWidth().testTag("reg_full_name"),
                        )
                        OutlinedTextField(
                            value = mobile,
                            onValueChange = { mobile = it; errorMsg = null },
                            label = { Text("Mobile Number (Maldives +960)") },
                            leadingIcon = { Icon(Icons.Rounded.Phone, null) },
                            singleLine = true,
                            modifier = Modifier.fillMaxWidth().testTag("reg_mobile"),
                        )
                        OutlinedTextField(
                            value = designation,
                            onValueChange = { designation = it },
                            label = { Text("Employee Designation *") },
                            leadingIcon = { Icon(Icons.Rounded.Badge, null) },
                            singleLine = true,
                            modifier = Modifier.fillMaxWidth().testTag("reg_designation"),
                        )
                        OutlinedTextField(
                            value = backupEmail,
                            onValueChange = { backupEmail = it },
                            label = { Text("Backup Notification Email") },
                            leadingIcon = { Icon(Icons.Rounded.Email, null) },
                            singleLine = true,
                            modifier = Modifier.fillMaxWidth(),
                        )
                        OutlinedTextField(
                            value = openingCash,
                            onValueChange = { openingCash = it },
                            label = { Text("Opening Physical Cash (MVR)") },
                            singleLine = true,
                            modifier = Modifier.fillMaxWidth(),
                        )
                        if (errorMsg != null) {
                            Text(errorMsg!!, color = MaterialTheme.colorScheme.error, style = MaterialTheme.typography.bodySmall)
                        }
                        Button(
                            onClick = {
                                if (fullName.trim().length < 2) {
                                    errorMsg = "Please enter your full name."
                                } else {
                                    errorMsg = null
                                    step = 2
                                }
                            },
                            modifier = Modifier.fillMaxWidth().height(50.dp).testTag("reg_next_button"),
                            shape = RoundedCornerShape(14.dp),
                        ) {
                            Text("Continue to 6-Digit PIN Setup")
                        }
                        TextButton(onClick = onSignOut, modifier = Modifier.align(Alignment.CenterHorizontally)) {
                            Icon(Icons.AutoMirrored.Rounded.Logout, contentDescription = null, modifier = Modifier.size(16.dp))
                            Spacer(Modifier.width(6.dp))
                            Text("Use Another Account")
                        }
                    }
                }
            } else {
                Card(
                    modifier = Modifier.fillMaxWidth(),
                    shape = RoundedCornerShape(20.dp),
                    colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surface),
                    border = BorderStroke(1.dp, MaterialTheme.colorScheme.outlineVariant),
                ) {
                    Column(
                        modifier = Modifier.padding(20.dp),
                        horizontalAlignment = Alignment.CenterHorizontally,
                    ) {
                        Text(
                            if (!confirming) "Enter a new 6-digit security PIN" else "Re-enter your 6-digit PIN to confirm",
                            style = MaterialTheme.typography.titleMedium,
                            fontWeight = FontWeight.SemiBold,
                            textAlign = TextAlign.Center,
                        )
                        Spacer(Modifier.height(6.dp))
                        Text(
                            "Stored encrypted with Android Keystore & PBKDF2 hash — never plain text.",
                            style = MaterialTheme.typography.bodySmall,
                            color = MaterialTheme.colorScheme.onSurfaceVariant,
                            textAlign = TextAlign.Center,
                        )
                        Spacer(Modifier.height(16.dp))
                        PinDotsIndicator(filledCount = if (!confirming) pinEntry.length else pinConfirm.length)
                        if (errorMsg != null) {
                            Spacer(Modifier.height(10.dp))
                            Text(errorMsg!!, color = MaterialTheme.colorScheme.error, style = MaterialTheme.typography.bodySmall)
                        }
                        Spacer(Modifier.height(18.dp))
                        NumericPinPad(
                            enabled = !saving,
                            onDigit = { digit ->
                                errorMsg = null
                                if (!confirming) {
                                    if (pinEntry.length < 6) {
                                        pinEntry += digit
                                        if (pinEntry.length == 6) confirming = true
                                    }
                                } else {
                                    if (pinConfirm.length < 6) {
                                        pinConfirm += digit
                                        if (pinConfirm.length == 6) {
                                            if (pinConfirm == pinEntry) {
                                                saving = true
                                                scope.launch {
                                                    securityStore.savePin(uid, pinEntry)
                                                    val cashLaari = MoneyMath.parseMvrToLaari(openingCash) ?: 0L
                                                    onCompleteRegistration(
                                                        UserProfile(
                                                            userId = uid,
                                                            fullName = fullName.trim(),
                                                            email = googleEmail,
                                                            mobileNumber = mobile.trim(),
                                                            designation = designation.trim().ifBlank { CompanyConstants.DEFAULT_DESIGNATION },
                                                            pinConfigured = true,
                                                            themeMode = "SYSTEM",
                                                            emailBackupTo = backupEmail.trim().ifBlank { googleEmail },
                                                            openingCashLaari = cashLaari,
                                                        )
                                                    )
                                                    saving = false
                                                }
                                            } else {
                                                errorMsg = "PINs did not match. Please try again."
                                                pinEntry = ""
                                                pinConfirm = ""
                                                confirming = false
                                            }
                                        }
                                    }
                                }
                            },
                            onBackspace = {
                                if (!confirming) {
                                    if (pinEntry.isNotEmpty()) pinEntry = pinEntry.dropLast(1)
                                } else {
                                    if (pinConfirm.isNotEmpty()) pinConfirm = pinConfirm.dropLast(1)
                                    else confirming = false
                                }
                            },
                        )
                        if (saving) {
                            Spacer(Modifier.height(12.dp))
                            CircularProgressIndicator(modifier = Modifier.size(24.dp))
                        }
                        Spacer(Modifier.height(8.dp))
                        OutlinedButton(onClick = { step = 1; pinEntry = ""; pinConfirm = ""; confirming = false }) {
                            Text("Back to Details")
                        }
                    }
                }
            }
        }
    }
}

@Composable
fun PinLockScreen(
    uid: String,
    userEmail: String,
    operatorName: String,
    securityStore: SecurityStore,
    onUnlocked: () -> Unit,
    onResetPinWithGoogleReauth: () -> Unit,
    onSignOut: () -> Unit,
) {
    val context = LocalContext.current
    val scope = rememberCoroutineScope()
    var pin by remember { mutableStateOf("") }
    var message by remember { mutableStateOf<String?>(null) }
    var lockSeconds by remember { mutableIntStateOf(0) }
    var bioEnabled by remember { mutableStateOf(false) }

    LaunchedEffect(uid) {
        bioEnabled = securityStore.isBiometricEnabled(uid) && BiometricHelper.isBiometricAvailable(context)
        lockSeconds = securityStore.getLockoutRemainingSeconds(uid)
        if (bioEnabled && lockSeconds == 0) {
            BiometricHelper.authenticate(
                context = context,
                onSuccess = onUnlocked,
                onError = { message = it },
            )
        }
    }

    LaunchedEffect(lockSeconds) {
        if (lockSeconds > 0) {
            delay(1000L)
            lockSeconds = (lockSeconds - 1).coerceAtLeast(0)
        }
    }

    Box(
        modifier = Modifier
            .fillMaxSize()
            .background(MaterialTheme.colorScheme.background)
            .statusBarsPadding()
            .navigationBarsPadding(),
        contentAlignment = Alignment.Center,
    ) {
        Column(
            modifier = Modifier
                .widthIn(max = 420.dp)
                .fillMaxWidth()
                .verticalScroll(rememberScrollState())
                .padding(24.dp),
            horizontalAlignment = Alignment.CenterHorizontally,
        ) {
            GrowLogoBadge(height = 60.dp, horizontalPadding = 18.dp, verticalPadding = 10.dp)
            Spacer(Modifier.height(14.dp))
            Text(
                "Welcome Back, $operatorName",
                style = MaterialTheme.typography.titleLarge,
                fontWeight = FontWeight.Bold,
                textAlign = TextAlign.Center,
            )
            Text(
                userEmail,
                style = MaterialTheme.typography.bodySmall,
                color = MaterialTheme.colorScheme.onSurfaceVariant,
            )
            Spacer(Modifier.height(4.dp))
            Text(
                "TIN: ${CompanyConstants.COMPANY_TIN} • ${CompanyConstants.DEFAULT_DESIGNATION}",
                fontFamily = JetBrainsMono,
                fontSize = 10.sp,
                color = MaterialTheme.colorScheme.onSurfaceVariant,
            )
            Spacer(Modifier.height(22.dp))

            PinDotsIndicator(filledCount = pin.length)
            Spacer(Modifier.height(12.dp))
            if (lockSeconds > 0) {
                Surface(
                    color = MaterialTheme.colorScheme.errorContainer,
                    shape = RoundedCornerShape(12.dp),
                ) {
                    Text(
                        "Locked after failed attempts. Retry in ${lockSeconds}s.",
                        color = MaterialTheme.colorScheme.onErrorContainer,
                        style = MaterialTheme.typography.bodySmall,
                        modifier = Modifier.padding(horizontal = 14.dp, vertical = 8.dp),
                    )
                }
            } else if (message != null) {
                Text(
                    message!!,
                    color = MaterialTheme.colorScheme.error,
                    style = MaterialTheme.typography.bodySmall,
                    textAlign = TextAlign.Center,
                )
            } else {
                Text(
                    "Enter your 6-digit security PIN",
                    style = MaterialTheme.typography.bodyMedium,
                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                )
            }

            Spacer(Modifier.height(20.dp))
            NumericPinPad(
                enabled = lockSeconds == 0,
                showBiometric = bioEnabled,
                onBiometricClick = {
                    BiometricHelper.authenticate(
                        context = context,
                        onSuccess = onUnlocked,
                        onError = { message = it },
                    )
                },
                onDigit = { digit ->
                    if (lockSeconds > 0 || pin.length >= 6) return@NumericPinPad
                    message = null
                    pin += digit
                    if (pin.length == 6) {
                        val candidate = pin
                        scope.launch {
                            when (val res = securityStore.verifyPin(uid, candidate)) {
                                PinVerifyResult.Success -> onUnlocked()
                                PinVerifyResult.NotConfigured -> onResetPinWithGoogleReauth()
                                is PinVerifyResult.Invalid -> {
                                    pin = ""
                                    message = "Incorrect PIN. ${res.remainingAttempts} attempt(s) left before lockout."
                                }
                                is PinVerifyResult.Locked -> {
                                    pin = ""
                                    lockSeconds = res.secondsRemaining
                                    message = null
                                }
                            }
                        }
                    }
                },
                onBackspace = { if (pin.isNotEmpty()) pin = pin.dropLast(1) },
            )
            Spacer(Modifier.height(18.dp))
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceEvenly,
            ) {
                TextButton(onClick = onResetPinWithGoogleReauth) {
                    Icon(Icons.Rounded.LockReset, contentDescription = null, modifier = Modifier.size(16.dp))
                    Spacer(Modifier.width(4.dp))
                    Text("Forgot PIN?")
                }
                TextButton(onClick = onSignOut) {
                    Icon(Icons.AutoMirrored.Rounded.Logout, contentDescription = null, modifier = Modifier.size(16.dp))
                    Spacer(Modifier.width(4.dp))
                    Text("Sign Out")
                }
            }
        }
    }
}

@Composable
fun PinDotsIndicator(filledCount: Int) {
    Row(horizontalArrangement = Arrangement.spacedBy(14.dp), verticalAlignment = Alignment.CenterVertically) {
        repeat(6) { idx ->
            val filled = idx < filledCount
            Box(
                modifier = Modifier
                    .size(16.dp)
                    .clip(CircleShape)
                    .background(
                        if (filled) MaterialTheme.colorScheme.primary
                        else MaterialTheme.colorScheme.outlineVariant
                    )
            )
        }
    }
}

@Composable
fun NumericPinPad(
    enabled: Boolean,
    showBiometric: Boolean = false,
    onBiometricClick: (() -> Unit)? = null,
    onDigit: (String) -> Unit,
    onBackspace: () -> Unit,
) {
    val rows = listOf(
        listOf("1", "2", "3"),
        listOf("4", "5", "6"),
        listOf("7", "8", "9"),
    )
    Column(verticalArrangement = Arrangement.spacedBy(12.dp), horizontalAlignment = Alignment.CenterHorizontally) {
        rows.forEach { row ->
            Row(horizontalArrangement = Arrangement.spacedBy(18.dp)) {
                row.forEach { digit ->
                    PinKeyButton(label = digit, enabled = enabled) { onDigit(digit) }
                }
            }
        }
        Row(horizontalArrangement = Arrangement.spacedBy(18.dp), verticalAlignment = Alignment.CenterVertically) {
            if (showBiometric && onBiometricClick != null) {
                IconButton(
                    onClick = onBiometricClick,
                    enabled = enabled,
                    modifier = Modifier
                        .size(68.dp)
                        .clip(CircleShape)
                        .background(MaterialTheme.colorScheme.primaryContainer),
                ) {
                    Icon(Icons.Rounded.Fingerprint, contentDescription = "Unlock with biometrics", tint = MaterialTheme.colorScheme.primary, modifier = Modifier.size(30.dp))
                }
            } else {
                Spacer(Modifier.size(68.dp))
            }
            PinKeyButton(label = "0", enabled = enabled) { onDigit("0") }
            IconButton(
                onClick = onBackspace,
                enabled = enabled,
                modifier = Modifier
                    .size(68.dp)
                    .clip(CircleShape)
                    .background(MaterialTheme.colorScheme.surfaceVariant),
            ) {
                Icon(Icons.AutoMirrored.Rounded.Backspace, contentDescription = "Delete digit", modifier = Modifier.size(24.dp))
            }
        }
    }
}

@Composable
private fun PinKeyButton(label: String, enabled: Boolean, onClick: () -> Unit) {
    Surface(
        modifier = Modifier
            .size(68.dp)
            .clip(CircleShape)
            .clickable(enabled = enabled, onClick = onClick)
            .testTag("pin_key_$label"),
        shape = CircleShape,
        color = MaterialTheme.colorScheme.surface,
        border = BorderStroke(1.dp, MaterialTheme.colorScheme.outline),
        tonalElevation = 1.dp,
    ) {
        Box(contentAlignment = Alignment.Center) {
            Text(
                text = label,
                fontFamily = JetBrainsMono,
                fontSize = 22.sp,
                fontWeight = FontWeight.Bold,
                color = if (enabled) MaterialTheme.colorScheme.onSurface else MaterialTheme.colorScheme.onSurfaceVariant,
            )
        }
    }
}
