package com.example.ui.screens

import android.content.Intent
import android.net.Uri
import androidx.activity.compose.BackHandler
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.rounded.ArrowBack
import androidx.compose.material.icons.rounded.Add
import androidx.compose.material.icons.rounded.CloudUpload
import androidx.compose.material.icons.rounded.Email
import androidx.compose.material.icons.rounded.Fingerprint
import androidx.compose.material.icons.rounded.History
import androidx.compose.material.icons.rounded.Lock
import androidx.compose.material.icons.rounded.Android
import androidx.compose.material.icons.rounded.Download
import androidx.compose.material.icons.rounded.Info
import androidx.compose.material.icons.rounded.Restore
import androidx.compose.material.icons.rounded.Share
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.Button
import androidx.compose.material3.Card
import androidx.compose.material3.CardDefaults
import androidx.compose.material3.FilterChip
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Surface
import androidx.compose.material3.Switch
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.example.core.AppPackageHelper
import com.example.core.BiometricHelper
import com.example.core.CompanyConstants
import com.example.core.MoneyMath
import com.example.core.PdfReportGenerator
import com.example.core.SecurityStore
import com.example.data.AuditLog
import com.example.data.BackupRecord
import com.example.data.BackupSchedule
import com.example.data.TeamMember
import com.example.data.UserProfile
import com.example.data.UserRole
import com.example.ui.components.EmptyStateCard
import com.example.ui.components.StatusPill
import com.example.ui.theme.JetBrainsMono
import com.example.ui.theme.LocalGrowColors
import com.example.ui.theme.ThemePreference
import kotlinx.coroutines.launch
import java.io.File

@Composable
fun BackupScreen(
    profile: UserProfile?,
    backups: List<BackupRecord>,
    onSaveSettings: (String, String) -> Unit,
    onCreateBackup: (String, String) -> Unit,
    onRestoreBackup: (BackupRecord) -> Unit,
    onBack: () -> Unit,
    onMessage: (String) -> Unit,
) {
    BackHandler(onBack = onBack)
    val context = LocalContext.current
    var emailTo by remember(profile?.emailBackupTo) { mutableStateOf(profile?.emailBackupTo ?: profile?.email ?: "") }
    var schedule by remember(profile?.backupSchedule) { mutableStateOf(profile?.resolvedBackupSchedule ?: BackupSchedule.DAILY) }
    var label by remember { mutableStateOf("Grow Backup ${MoneyMath.currentMvtDate()}") }
    var confirmingRestore by remember { mutableStateOf<BackupRecord?>(null) }

    LazyColumn(
        modifier = Modifier.fillMaxSize(),
        contentPadding = PaddingValues(16.dp),
        verticalArrangement = Arrangement.spacedBy(12.dp),
    ) {
        item {
            Row(verticalAlignment = Alignment.CenterVertically) {
                IconButton(onClick = onBack) { Icon(Icons.AutoMirrored.Rounded.ArrowBack, "Back") }
                Column {
                    Text("Cloud Backup & Recovery", style = MaterialTheme.typography.headlineSmall, fontWeight = FontWeight.Bold)
                    Text("Versioned Firestore archive + email notification dispatch", style = MaterialTheme.typography.bodySmall, color = MaterialTheme.colorScheme.onSurfaceVariant)
                }
            }
        }

        item {
            Card(
                modifier = Modifier.fillMaxWidth(),
                shape = RoundedCornerShape(18.dp),
                colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surface),
                border = BorderStroke(1.dp, MaterialTheme.colorScheme.outlineVariant),
            ) {
                Column(modifier = Modifier.padding(16.dp), verticalArrangement = Arrangement.spacedBy(10.dp)) {
                    Text("Backup Schedule & Notification Email", style = MaterialTheme.typography.titleMedium, fontWeight = FontWeight.Bold)
                    Row(horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                        BackupSchedule.entries.forEach { s ->
                            FilterChip(selected = schedule == s, onClick = { schedule = s }, label = { Text(s.name) })
                        }
                    }
                    OutlinedTextField(
                        value = emailTo,
                        onValueChange = { emailTo = it },
                        label = { Text("Authorized Notification Email(s)") },
                        singleLine = true,
                        modifier = Modifier.fillMaxWidth(),
                    )
                    OutlinedButton(onClick = { onSaveSettings(emailTo, schedule.name) }, modifier = Modifier.fillMaxWidth()) {
                        Text("Save Backup Preferences")
                    }
                }
            }
        }

        item {
            Card(
                modifier = Modifier.fillMaxWidth(),
                shape = RoundedCornerShape(18.dp),
                colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surface),
                border = BorderStroke(1.dp, MaterialTheme.colorScheme.outlineVariant),
            ) {
                Column(modifier = Modifier.padding(16.dp), verticalArrangement = Arrangement.spacedBy(10.dp)) {
                    Text("Create Instant Cloud Backup", style = MaterialTheme.typography.titleMedium, fontWeight = FontWeight.Bold)
                    OutlinedTextField(value = label, onValueChange = { label = it }, label = { Text("Archive Label") }, singleLine = true, modifier = Modifier.fillMaxWidth())
                    Button(
                        onClick = { onCreateBackup(label.trim(), "MANUAL") },
                        modifier = Modifier.fillMaxWidth().height(50.dp),
                    ) {
                        Icon(Icons.Rounded.CloudUpload, null)
                        Spacer(Modifier.width(8.dp))
                        Text("Save Encrypted Cloud Snapshot")
                    }
                    Text(
                        "Backups store transactions, banks, and HVAC projects in Cloud Firestore. Use Email Notify to send a completion summary to management.",
                        style = MaterialTheme.typography.bodySmall,
                        color = MaterialTheme.colorScheme.onSurfaceVariant,
                    )
                }
            }
        }

        item { Text("Backup Archive (${backups.size} versions)", style = MaterialTheme.typography.titleMedium, fontWeight = FontWeight.Bold) }

        if (backups.isEmpty()) {
            item {
                EmptyStateCard(
                    icon = Icons.Rounded.CloudUpload,
                    title = "No backups created yet",
                    message = "Create your first versioned cloud backup snapshot for instant recovery.",
                )
            }
        } else {
            items(backups, key = { it.id }) { rec ->
                Card(
                    modifier = Modifier.fillMaxWidth(),
                    shape = RoundedCornerShape(14.dp),
                    colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surface),
                    border = BorderStroke(1.dp, MaterialTheme.colorScheme.outlineVariant),
                ) {
                    Column(modifier = Modifier.padding(14.dp), verticalArrangement = Arrangement.spacedBy(6.dp)) {
                        Row(modifier = Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.SpaceBetween) {
                            Text(rec.label, style = MaterialTheme.typography.titleSmall, fontWeight = FontWeight.Bold, modifier = Modifier.weight(1f))
                            StatusPill(rec.scheduleType, MaterialTheme.colorScheme.primary, MaterialTheme.colorScheme.primaryContainer)
                        }
                        Text("${rec.timestampLabel} • ${rec.txCount} tx / ${rec.bankCount} banks / ${rec.projectCount} projects", style = MaterialTheme.typography.bodySmall, color = MaterialTheme.colorScheme.onSurfaceVariant)
                        Text("Balance Snapshot: ${MoneyMath.formatMvr(rec.totalBalanceLaari)}", fontFamily = JetBrainsMono, fontSize = 12.sp, fontWeight = FontWeight.SemiBold)
                        Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                            OutlinedButton(
                                onClick = { confirmingRestore = rec },
                                modifier = Modifier.weight(1f),
                            ) {
                                Icon(Icons.Rounded.Restore, null)
                                Spacer(Modifier.width(4.dp))
                                Text("Restore")
                            }
                            OutlinedButton(
                                onClick = {
                                    runCatching {
                                        val dir = File(context.filesDir, "backups").apply { mkdirs() }
                                        val f = File(dir, "grow_backup_${rec.id.take(8)}.json")
                                        f.writeText(rec.snapshotJson)
                                        PdfReportGenerator.shareFile(context, f, "application/json", "Grow Group Backup — ${rec.label}")
                                    }.onFailure { onMessage("Share failed: ${it.message}") }
                                },
                                modifier = Modifier.weight(1f),
                            ) {
                                Icon(Icons.Rounded.Share, null)
                                Spacer(Modifier.width(4.dp))
                                Text("Export JSON")
                            }
                        }
                        TextButton(
                            onClick = {
                                val intent = Intent(Intent.ACTION_SENDTO).apply {
                                    data = Uri.parse("mailto:")
                                    putExtra(Intent.EXTRA_EMAIL, emailTo.split(",").map { it.trim() }.filter { it.contains("@") }.toTypedArray())
                                    putExtra(Intent.EXTRA_SUBJECT, "Grow Group Backup Completed — ${rec.timestampLabel}")
                                    putExtra(
                                        Intent.EXTRA_TEXT,
                                        "${CompanyConstants.COMPANY_NAME}\nTIN: ${CompanyConstants.COMPANY_TIN}\n\n" +
                                            "Cloud Backup Label: ${rec.label}\n" +
                                            "Date & Time: ${rec.timestampLabel}\n" +
                                            "Records: ${rec.txCount} transactions, ${rec.bankCount} bank accounts, ${rec.projectCount} HVAC projects\n" +
                                            "Closing Balance Snapshot: ${MoneyMath.formatMvr(rec.totalBalanceLaari)}\n\n" +
                                            "Stored securely in Cloud Firestore."
                                    )
                                }
                                runCatching { context.startActivity(intent) }.onFailure { onMessage("No email app found.") }
                            }
                        ) {
                            Icon(Icons.Rounded.Email, null)
                            Spacer(Modifier.width(4.dp))
                            Text("Send Email Backup Notification")
                        }
                    }
                }
            }
        }
        item { Spacer(Modifier.height(60.dp)) }
    }

    confirmingRestore?.let { rec ->
        AlertDialog(
            onDismissRequest = { confirmingRestore = null },
            title = { Text("Restore Backup Archive?") },
            text = { Text("Restores missing transactions, bank accounts, and HVAC projects from '${rec.label}' without erasing newer entries.") },
            confirmButton = {
                Button(onClick = { onRestoreBackup(rec); confirmingRestore = null }) { Text("Restore Now") }
            },
            dismissButton = {
                TextButton(onClick = { confirmingRestore = null }) { Text("Cancel") }
            }
        )
    }
}

@Composable
fun AuditAndTeamScreen(
    mode: String, // "audit", "team", "settings"
    profile: UserProfile?,
    auditLogs: List<AuditLog>,
    teamMembers: List<TeamMember>,
    themePreference: ThemePreference,
    securityStore: SecurityStore,
    onAddTeamMember: (TeamMember) -> Unit,
    onToggleMember: (TeamMember, Boolean) -> Unit,
    onThemeChange: (ThemePreference) -> Unit,
    onLockNow: () -> Unit,
    onBack: () -> Unit,
    onMessage: (String) -> Unit,
) {
    BackHandler(onBack = onBack)
    val context = LocalContext.current
    val scope = rememberCoroutineScope()
    val semantic = LocalGrowColors.current
    var showAddMember by remember { mutableStateOf(false) }
    var showChangePin by remember { mutableStateOf(false) }
    var showInstallGuide by remember { mutableStateOf(false) }
    var bioEnabled by remember { mutableStateOf(false) }
    val bioAvailable = remember { BiometricHelper.isBiometricAvailable(context) }
    val apkInfo = remember(context) { AppPackageHelper.readBuildInfo(context) }

    LaunchedEffect(profile?.userId) {
        profile?.userId?.takeIf { it.isNotBlank() }?.let {
            bioEnabled = securityStore.isBiometricEnabled(it)
        }
    }

    LazyColumn(
        modifier = Modifier.fillMaxSize(),
        contentPadding = PaddingValues(16.dp),
        verticalArrangement = Arrangement.spacedBy(12.dp),
    ) {
        item {
            Row(verticalAlignment = Alignment.CenterVertically) {
                IconButton(onClick = onBack) { Icon(Icons.AutoMirrored.Rounded.ArrowBack, "Back") }
                Text(
                    when (mode) {
                        "audit" -> "Transaction Audit Logs"
                        "team" -> "User & Role Management"
                        else -> "Appearance & Security"
                    },
                    style = MaterialTheme.typography.headlineSmall,
                    fontWeight = FontWeight.Bold,
                )
            }
        }

        when (mode) {
            "audit" -> {
                if (auditLogs.isEmpty()) {
                    item {
                        EmptyStateCard(
                            icon = Icons.Rounded.History,
                            title = "No audit records yet",
                            message = "Every creation, modification, reversal, restoration, and backup is permanently logged here.",
                        )
                    }
                } else {
                    items(auditLogs, key = { it.id.ifBlank { "${it.txCode}-${it.timestampLabel}" } }) { log ->
                        Surface(
                            color = MaterialTheme.colorScheme.surface,
                            shape = RoundedCornerShape(14.dp),
                            border = BorderStroke(1.dp, MaterialTheme.colorScheme.outlineVariant),
                            modifier = Modifier.fillMaxWidth(),
                        ) {
                            Column(modifier = Modifier.padding(14.dp), verticalArrangement = Arrangement.spacedBy(4.dp)) {
                                Row(modifier = Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.SpaceBetween) {
                                    Text("${log.action} • ${log.txCode}", fontFamily = JetBrainsMono, fontSize = 11.sp, fontWeight = FontWeight.Bold, color = MaterialTheme.colorScheme.primary)
                                    Text(log.timestampLabel, style = MaterialTheme.typography.labelSmall, color = MaterialTheme.colorScheme.onSurfaceVariant)
                                }
                                Text(log.reason, style = MaterialTheme.typography.bodyMedium, fontWeight = FontWeight.SemiBold)
                                Text("Before: ${log.beforeSummary}", style = MaterialTheme.typography.bodySmall, color = MaterialTheme.colorScheme.onSurfaceVariant)
                                Text("After: ${log.afterSummary}", style = MaterialTheme.typography.bodySmall)
                                Text("User: ${log.actorName}", style = MaterialTheme.typography.labelSmall, color = MaterialTheme.colorScheme.onSurfaceVariant)
                            }
                        }
                    }
                }
            }

            "team" -> {
                item {
                    Button(onClick = { showAddMember = true }, modifier = Modifier.fillMaxWidth()) {
                        Icon(Icons.Rounded.Add, null)
                        Spacer(Modifier.width(6.dp))
                        Text("Add Authorized Team Member")
                    }
                }
                if (teamMembers.isEmpty()) {
                    item {
                        EmptyStateCard(
                            icon = Icons.Rounded.Lock,
                            title = "Role directory empty",
                            message = "Record authorized Super Admin, Head of Operation, or Management / Viewer personnel.",
                        )
                    }
                } else {
                    items(teamMembers, key = { it.id }) { m ->
                        Surface(
                            color = MaterialTheme.colorScheme.surface,
                            shape = RoundedCornerShape(14.dp),
                            border = BorderStroke(1.dp, MaterialTheme.colorScheme.outlineVariant),
                            modifier = Modifier.fillMaxWidth(),
                        ) {
                            Row(
                                modifier = Modifier.padding(14.dp),
                                verticalAlignment = Alignment.CenterVertically,
                                horizontalArrangement = Arrangement.SpaceBetween,
                            ) {
                                Column(modifier = Modifier.weight(1f)) {
                                    Text(m.fullName, style = MaterialTheme.typography.titleSmall, fontWeight = FontWeight.Bold)
                                    Text("${m.designation} • ${m.email}", style = MaterialTheme.typography.bodySmall, color = MaterialTheme.colorScheme.onSurfaceVariant)
                                    Spacer(Modifier.height(4.dp))
                                    StatusPill(m.resolvedRole.label, semantic.info, semantic.infoContainer)
                                }
                                Switch(checked = m.active, onCheckedChange = { onToggleMember(m, it) })
                            }
                        }
                    }
                }
            }

            else -> {
                item {
                    Card(
                        modifier = Modifier.fillMaxWidth(),
                        shape = RoundedCornerShape(18.dp),
                        colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surface),
                        border = BorderStroke(1.dp, MaterialTheme.colorScheme.outlineVariant),
                    ) {
                        Column(modifier = Modifier.padding(16.dp), verticalArrangement = Arrangement.spacedBy(10.dp)) {
                            Text("Theme Mode (Auto Dark / Light)", style = MaterialTheme.typography.titleMedium, fontWeight = FontWeight.Bold)
                            Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                                ThemePreference.entries.forEach { pref ->
                                    FilterChip(
                                        selected = themePreference == pref,
                                        onClick = { onThemeChange(pref) },
                                        label = { Text(pref.label.substringBefore(" ")) },
                                    )
                                }
                            }
                        }
                    }
                }
                item {
                    Card(
                        modifier = Modifier.fillMaxWidth(),
                        shape = RoundedCornerShape(18.dp),
                        colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surface),
                        border = BorderStroke(1.dp, MaterialTheme.colorScheme.outlineVariant),
                    ) {
                        Column(modifier = Modifier.padding(16.dp), verticalArrangement = Arrangement.spacedBy(10.dp)) {
                            Text("Security & PIN Lock", style = MaterialTheme.typography.titleMedium, fontWeight = FontWeight.Bold)
                            if (bioAvailable && profile?.userId?.isNotBlank() == true) {
                                Row(
                                    modifier = Modifier.fillMaxWidth(),
                                    horizontalArrangement = Arrangement.SpaceBetween,
                                    verticalAlignment = Alignment.CenterVertically,
                                ) {
                                    Row(verticalAlignment = Alignment.CenterVertically) {
                                        Icon(Icons.Rounded.Fingerprint, null, tint = MaterialTheme.colorScheme.primary)
                                        Spacer(Modifier.width(8.dp))
                                        Text("Biometric / Fingerprint Unlock")
                                    }
                                    Switch(
                                        checked = bioEnabled,
                                        onCheckedChange = { checked ->
                                            bioEnabled = checked
                                            scope.launch { securityStore.setBiometricEnabled(profile.userId, checked) }
                                        }
                                    )
                                }
                            }
                            Button(onClick = { showChangePin = true }, modifier = Modifier.fillMaxWidth()) {
                                Icon(Icons.Rounded.Lock, null)
                                Spacer(Modifier.width(6.dp))
                                Text("Change 6-Digit Security PIN")
                            }
                            OutlinedButton(onClick = onLockNow, modifier = Modifier.fillMaxWidth()) {
                                Text("Lock Session Now")
                            }
                        }
                    }
                }
                item {
                    Card(
                        modifier = Modifier.fillMaxWidth(),
                        shape = RoundedCornerShape(18.dp),
                        colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surface),
                        border = BorderStroke(1.dp, MaterialTheme.colorScheme.outlineVariant),
                    ) {
                        Column(modifier = Modifier.padding(16.dp), verticalArrangement = Arrangement.spacedBy(8.dp)) {
                            Row(verticalAlignment = Alignment.CenterVertically) {
                                Icon(Icons.Rounded.Android, null, tint = semantic.positive)
                                Spacer(Modifier.width(8.dp))
                                Text("Android APK & Build Details", style = MaterialTheme.typography.titleMedium, fontWeight = FontWeight.Bold)
                            }
                            Text(
                                "Native Android build • Compatible with Galaxy S25 Ultra, Android 14, 15 & 16+",
                                style = MaterialTheme.typography.bodySmall,
                                color = MaterialTheme.colorScheme.onSurfaceVariant,
                            )
                            HorizontalDivider()
                            ApkInfoLine("App Name", apkInfo.appName)
                            ApkInfoLine("Package Name", apkInfo.packageName)
                            ApkInfoLine("App Version", "v${apkInfo.versionName} (Build ${apkInfo.versionCode})")
                            ApkInfoLine("Build Date", apkInfo.buildDateMvt)
                            ApkInfoLine("APK File Size", apkInfo.apkSizeLabel)
                            ApkInfoLine("Android SDK", "API ${apkInfo.minSdk}–${apkInfo.targetSdk}")
                            Spacer(Modifier.height(4.dp))
                            Button(
                                onClick = {
                                    scope.launch {
                                        AppPackageHelper.shareInstalledApk(context)
                                            .onSuccess { onMessage("Ready to save or share GROW_GROUP_HVAC.apk") }
                                            .onFailure { onMessage("APK export failed: ${it.message}") }
                                    }
                                },
                                modifier = Modifier.fillMaxWidth().height(50.dp).testTag("download_android_apk_button"),
                                shape = RoundedCornerShape(12.dp),
                            ) {
                                Icon(Icons.Rounded.Download, null)
                                Spacer(Modifier.width(8.dp))
                                Text("DOWNLOAD ANDROID APK", fontWeight = FontWeight.Bold)
                            }
                            OutlinedButton(
                                onClick = { showInstallGuide = true },
                                modifier = Modifier.fillMaxWidth().height(48.dp),
                            ) {
                                Icon(Icons.Rounded.Info, null)
                                Spacer(Modifier.width(6.dp))
                                Text("Install Instructions (Galaxy S25 Ultra)")
                            }
                        }
                    }
                }
            }
        }
        item { Spacer(Modifier.height(60.dp)) }
    }

    if (showInstallGuide) {
        AlertDialog(
            onDismissRequest = { showInstallGuide = false },
            title = { Text("Install Instructions (Android 14–16+)") },
            text = {
                Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                    Text("1. Tap DOWNLOAD ANDROID APK above or export the APK from AI Studio's menu to save GROW_GROUP_HVAC.apk to your device.", style = MaterialTheme.typography.bodySmall)
                    Text("2. On Samsung Galaxy S25 Ultra, open My Files → Downloads and tap GROW_GROUP_HVAC.apk.", style = MaterialTheme.typography.bodySmall)
                    Text("3. If prompted, tap Settings → enable 'Allow from this source' for My Files (or Chrome).", style = MaterialTheme.typography.bodySmall)
                    Text("4. Tap Install, then open Grow Group HVAC, sign in with Google, and set your 6-digit PIN. All cloud data syncs automatically.", style = MaterialTheme.typography.bodySmall)
                }
            },
            confirmButton = {
                TextButton(onClick = { showInstallGuide = false }) { Text("Got It") }
            }
        )
    }

    if (showAddMember) {
        var name by remember { mutableStateOf("") }
        var email by remember { mutableStateOf("") }
        var desig by remember { mutableStateOf("HVAC Supervisor") }
        var role by remember { mutableStateOf(UserRole.MANAGEMENT_VIEWER) }
        AlertDialog(
            onDismissRequest = { showAddMember = false },
            title = { Text("Add Authorized User") },
            text = {
                Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                    OutlinedTextField(value = name, onValueChange = { name = it }, label = { Text("Full Name *") }, singleLine = true)
                    OutlinedTextField(value = email, onValueChange = { email = it }, label = { Text("Email Address *") }, singleLine = true)
                    OutlinedTextField(value = desig, onValueChange = { desig = it }, label = { Text("Designation") }, singleLine = true)
                    Row(horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                        listOf(UserRole.HEAD_OF_OPERATION, UserRole.MANAGEMENT_VIEWER).forEach { r ->
                            FilterChip(selected = role == r, onClick = { role = r }, label = { Text(r.label.substringBefore(" ")) })
                        }
                    }
                }
            },
            confirmButton = {
                Button(onClick = {
                    if (name.trim().length >= 2 && email.contains("@")) {
                        onAddTeamMember(TeamMember(fullName = name.trim(), email = email.trim(), designation = desig.trim(), role = role.name, active = true))
                        showAddMember = false
                    }
                }) { Text("Save") }
            },
            dismissButton = { TextButton(onClick = { showAddMember = false }) { Text("Cancel") } }
        )
    }

    if (showChangePin && profile?.userId?.isNotBlank() == true) {
        var newPin by remember { mutableStateOf("") }
        var confirmPin by remember { mutableStateOf("") }
        var err by remember { mutableStateOf<String?>(null) }
        AlertDialog(
            onDismissRequest = { showChangePin = false },
            title = { Text("Change 6-Digit PIN") },
            text = {
                Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                    OutlinedTextField(value = newPin, onValueChange = { if (it.length <= 6 && it.all(Char::isDigit)) newPin = it }, label = { Text("New 6-Digit PIN") }, singleLine = true)
                    OutlinedTextField(value = confirmPin, onValueChange = { if (it.length <= 6 && it.all(Char::isDigit)) confirmPin = it }, label = { Text("Confirm New PIN") }, singleLine = true)
                    if (err != null) Text(err!!, color = MaterialTheme.colorScheme.error, style = MaterialTheme.typography.bodySmall)
                }
            },
            confirmButton = {
                Button(onClick = {
                    if (newPin.length != 6 || newPin != confirmPin) {
                        err = "Enter matching 6-digit PINs."
                    } else {
                        scope.launch {
                            securityStore.savePin(profile.userId, newPin)
                            onMessage("6-digit PIN updated securely.")
                            showChangePin = false
                        }
                    }
                }) { Text("Update PIN") }
            },
            dismissButton = { TextButton(onClick = { showChangePin = false }) { Text("Cancel") } }
        )
    }
}

@Composable
private fun ApkInfoLine(label: String, value: String) {
    Row(
        modifier = Modifier.fillMaxWidth(),
        horizontalArrangement = Arrangement.SpaceBetween,
        verticalAlignment = Alignment.CenterVertically,
    ) {
        Text(
            label,
            style = MaterialTheme.typography.bodySmall,
            color = MaterialTheme.colorScheme.onSurfaceVariant,
        )
        Spacer(Modifier.width(12.dp))
        Text(
            value,
            fontFamily = JetBrainsMono,
            fontSize = 11.sp,
            fontWeight = FontWeight.SemiBold,
        )
    }
}
