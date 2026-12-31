package com.angelic.client.screens

import androidx.compose.foundation.layout.*
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.background
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.rounded.*
import androidx.compose.material3.Icon
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.angelic.client.theme.*
import com.angelic.core.DeviceAndGameStatus

private data class ToolEntry(
    val title: String,
    val subtitle: String,
    val icon: ImageVector,
    val badge: String?,
    val onClick: () -> Unit
)

@Composable
fun LauncherToolsScreen(
    device: DeviceAndGameStatus,
    onOpenInstances: () -> Unit,
    onOpenContent: () -> Unit,
    onOpenPackages: () -> Unit,
    onOpenAccounts: () -> Unit,
    onOpenModsManager: () -> Unit,
    onOpenClassicSettings: () -> Unit,
    onCheckUpdates: () -> Unit,
    onExportDiagnosticLog: () -> Unit
) {
    val p = LocalAngelicPalette.current
    val tools = listOf(
        ToolEntry(
            title = "Versions & APKs",
            subtitle = "Detect, isolate, or import Minecraft Bedrock builds",
            icon = Icons.Rounded.Layers,
            badge = "${device.instanceCount} saved",
            onClick = onOpenInstances
        ),
        ToolEntry(
            title = "Worlds & Packs",
            subtitle = "Manage worlds, NBT, resource & behavior packs",
            icon = Icons.Rounded.Public,
            badge = null,
            onClick = onOpenContent
        ),
        ToolEntry(
            title = "Packages",
            subtitle = "Browse and install community packages & add-ons",
            icon = Icons.Rounded.Inventory2,
            badge = null,
            onClick = onOpenPackages
        ),
        ToolEntry(
            title = "Accounts",
            subtitle = device.accountGamertag?.let { "Signed in as $it" } ?: "Manage Xbox & Microsoft sign-in",
            icon = Icons.Rounded.ManageAccounts,
            badge = if (device.accountCount > 0) "${device.accountCount} linked" else "Offline",
            onClick = onOpenAccounts
        ),
        ToolEntry(
            title = "Native Mods",
            subtitle = "Load ARM64 .so mods and configure inbuilt hooks",
            icon = Icons.Rounded.Extension,
            badge = null,
            onClick = onOpenModsManager
        ),
        ToolEntry(
            title = "Check Updates",
            subtitle = "Check GitHub Releases for newer ANGELIC builds",
            icon = Icons.Rounded.SystemUpdate,
            badge = null,
            onClick = onCheckUpdates
        ),
        ToolEntry(
            title = "Engine Settings",
            subtitle = "Advanced LeviLauncher storage & launch options",
            icon = Icons.Rounded.Tune,
            badge = null,
            onClick = onOpenClassicSettings
        ),
        ToolEntry(
            title = "Save Crash Log",
            subtitle = "Export diagnostic report to Downloads/ANGELIC_Logs/",
            icon = Icons.Rounded.BugReport,
            badge = null,
            onClick = onExportDiagnosticLog
        )
    )

    BoxWithConstraints(modifier = Modifier.fillMaxSize()) {
        val cols = when {
            maxWidth >= 820.dp -> 4
            maxWidth >= 500.dp -> 2
            else -> 1
        }
        Column(
            modifier = Modifier
                .fillMaxSize()
                .verticalScroll(rememberScrollState())
                .padding(bottom = 20.dp),
            verticalArrangement = Arrangement.spacedBy(12.dp)
        ) {
            Column(verticalArrangement = Arrangement.spacedBy(2.dp)) {
                Text(
                    "Launcher Tools",
                    color = p.textPrimary,
                    fontSize = 21.sp,
                    fontWeight = FontWeight.Bold
                )
                Text(
                    "Manage Minecraft installations, worlds, packs, mods, and diagnostics.",
                    color = p.textSecondary,
                    fontSize = 12.sp
                )
            }

            tools.chunked(cols).forEach { rowItems ->
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.spacedBy(10.dp)
                ) {
                    rowItems.forEach { tool ->
                        GlassPanel(
                            cornerRadius = 16.dp,
                            padding = PaddingValues(14.dp),
                            modifier = Modifier
                                .weight(1f)
                                .clip(RoundedCornerShape(16.dp))
                        ) {
                            Column(
                                modifier = Modifier
                                    .fillMaxWidth(),
                                verticalArrangement = Arrangement.spacedBy(8.dp)
                            ) {
                                Row(
                                    modifier = Modifier.fillMaxWidth(),
                                    horizontalArrangement = Arrangement.SpaceBetween,
                                    verticalAlignment = Alignment.CenterVertically
                                ) {
                                    Box(
                                        modifier = Modifier
                                            .size(38.dp)
                                            .clip(RoundedCornerShape(11.dp))
                                            .background(p.accent.copy(alpha = 0.22f)),
                                        contentAlignment = Alignment.Center
                                    ) {
                                        Icon(
                                            tool.icon,
                                            contentDescription = tool.title,
                                            tint = p.accentBright,
                                            modifier = Modifier.size(20.dp)
                                        )
                                    }
                                    if (tool.badge != null) {
                                        AngelicStatusBadge(tool.badge, p.accentBright)
                                    }
                                }
                                Text(
                                    tool.title,
                                    color = p.textPrimary,
                                    fontSize = 14.sp,
                                    fontWeight = FontWeight.SemiBold,
                                    maxLines = 1,
                                    overflow = TextOverflow.Ellipsis
                                )
                                Text(
                                    tool.subtitle,
                                    color = p.textMuted,
                                    fontSize = 11.sp,
                                    lineHeight = 15.sp,
                                    maxLines = 2,
                                    overflow = TextOverflow.Ellipsis
                                )
                                GlassRow(
                                    cornerRadius = 10.dp,
                                    padding = PaddingValues(horizontal = 10.dp, vertical = 7.dp),
                                    onClick = tool.onClick
                                ) {
                                    Text(
                                        "Open",
                                        color = p.textPrimary,
                                        fontSize = 12.sp,
                                        fontWeight = FontWeight.Medium,
                                        modifier = Modifier.weight(1f)
                                    )
                                    Icon(
                                        Icons.Rounded.ArrowForward,
                                        contentDescription = null,
                                        tint = p.accentBright,
                                        modifier = Modifier.size(15.dp)
                                    )
                                }
                            }
                        }
                    }
                    repeat(cols - rowItems.size) {
                        Spacer(modifier = Modifier.weight(1f))
                    }
                }
            }
        }
    }
}
