package com.example.ui.screens

import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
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
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.rounded.ArrowForwardIos
import androidx.compose.material.icons.automirrored.rounded.Logout
import androidx.compose.material.icons.rounded.Calculate
import androidx.compose.material.icons.rounded.CloudUpload
import androidx.compose.material.icons.rounded.DarkMode
import androidx.compose.material.icons.rounded.Group
import androidx.compose.material.icons.rounded.History
import androidx.compose.material.icons.rounded.Lock
import androidx.compose.material.icons.rounded.PictureAsPdf
import androidx.compose.material3.Card
import androidx.compose.material3.CardDefaults
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.example.core.CompanyConstants
import com.example.data.UserProfile
import com.example.ui.components.GrowLogoBadge
import com.example.ui.components.StatusPill
import com.example.ui.theme.JetBrainsMono
import com.example.ui.theme.LocalGrowColors

@Composable
fun MoreScreen(
    profile: UserProfile?,
    onOpenReports: () -> Unit,
    onOpenBackup: () -> Unit,
    onOpenAudit: () -> Unit,
    onOpenTeam: () -> Unit,
    onOpenSettings: () -> Unit,
    onOpenCalculator: () -> Unit,
    onLockNow: () -> Unit,
    onSignOut: () -> Unit,
) {
    val semantic = LocalGrowColors.current

    LazyColumn(
        modifier = Modifier.fillMaxSize(),
        contentPadding = PaddingValues(16.dp),
        verticalArrangement = Arrangement.spacedBy(12.dp),
    ) {
        item {
            Card(
                modifier = Modifier.fillMaxWidth(),
                shape = RoundedCornerShape(20.dp),
                colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surface),
                border = BorderStroke(1.dp, MaterialTheme.colorScheme.outlineVariant),
            ) {
                Column(modifier = Modifier.padding(18.dp), verticalArrangement = Arrangement.spacedBy(8.dp)) {
                    GrowLogoBadge(height = 46.dp, horizontalPadding = 12.dp, verticalPadding = 8.dp)
                    Text(CompanyConstants.COMPANY_NAME, style = MaterialTheme.typography.titleMedium, fontWeight = FontWeight.ExtraBold)
                    Text("TIN: ${CompanyConstants.COMPANY_TIN} • ${CompanyConstants.COMPANY_LOCATION}", fontFamily = JetBrainsMono, fontSize = 10.sp, color = MaterialTheme.colorScheme.onSurfaceVariant)
                    Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                        Text(profile?.fullName?.ifBlank { CompanyConstants.DEFAULT_DESIGNATION } ?: CompanyConstants.DEFAULT_DESIGNATION, style = MaterialTheme.typography.bodyMedium, fontWeight = FontWeight.SemiBold)
                        StatusPill(profile?.resolvedRole?.label ?: "Head of Operation", semantic.info, semantic.infoContainer)
                    }
                    Text(profile?.email.orEmpty(), style = MaterialTheme.typography.bodySmall, color = MaterialTheme.colorScheme.onSurfaceVariant)
                }
            }
        }

        item {
            MoreMenuRow(Icons.Rounded.PictureAsPdf, "PDF & Excel Reports", "12 official Grow Group templates, print & share", "more_reports", onOpenReports)
        }
        item {
            MoreMenuRow(Icons.Rounded.CloudUpload, "Cloud Backup & Recovery", "Daily/Weekly/Monthly snapshots & email alerts", "more_backup", onOpenBackup)
        }
        item {
            MoreMenuRow(Icons.Rounded.Calculate, "Built-in Financial Calculator", "Exact BigDecimal +, -, ×, ÷ tool", "more_calc", onOpenCalculator)
        }
        item {
            MoreMenuRow(Icons.Rounded.History, "Transaction Audit Logs", "Immutable record of edits, reversals & restores", "more_audit", onOpenAudit)
        }
        item {
            MoreMenuRow(Icons.Rounded.Group, "User & Role Management", "Super Admin, Head of Operation & Viewers", "more_team", onOpenTeam)
        }
        item {
            MoreMenuRow(Icons.Rounded.DarkMode, "Settings & Android APK", "Dark/Light mode, PIN, APK download & build info", "more_settings", onOpenSettings)
        }
        item {
            MoreMenuRow(Icons.Rounded.Lock, "Lock App with PIN", "Require 6-digit PIN to resume session", "more_lock", onLockNow)
        }
        item {
            MoreMenuRow(Icons.AutoMirrored.Rounded.Logout, "Sign Out", "Securely disconnect this session", "more_signout", onSignOut, isDestructive = true)
        }
        item { Spacer(Modifier.height(80.dp)) }
    }
}

@Composable
private fun MoreMenuRow(
    icon: ImageVector,
    title: String,
    subtitle: String,
    tag: String,
    onClick: () -> Unit,
    isDestructive: Boolean = false,
) {
    Surface(
        modifier = Modifier.fillMaxWidth().clickable(onClick = onClick).testTag(tag),
        color = MaterialTheme.colorScheme.surface,
        shape = RoundedCornerShape(16.dp),
        border = BorderStroke(1.dp, MaterialTheme.colorScheme.outlineVariant),
    ) {
        Row(
            modifier = Modifier.padding(16.dp),
            verticalAlignment = Alignment.CenterVertically,
        ) {
            Icon(
                icon,
                contentDescription = null,
                tint = if (isDestructive) MaterialTheme.colorScheme.error else MaterialTheme.colorScheme.primary,
                modifier = Modifier.size(24.dp),
            )
            Spacer(Modifier.width(14.dp))
            Column(modifier = Modifier.weight(1f)) {
                Text(
                    title,
                    style = MaterialTheme.typography.titleSmall,
                    fontWeight = FontWeight.Bold,
                    color = if (isDestructive) MaterialTheme.colorScheme.error else MaterialTheme.colorScheme.onSurface,
                )
                Text(subtitle, style = MaterialTheme.typography.bodySmall, color = MaterialTheme.colorScheme.onSurfaceVariant)
            }
            Icon(Icons.AutoMirrored.Rounded.ArrowForwardIos, contentDescription = null, tint = MaterialTheme.colorScheme.onSurfaceVariant, modifier = Modifier.size(16.dp))
        }
    }
}
