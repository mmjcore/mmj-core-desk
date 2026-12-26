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
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.outlined.Description
import androidx.compose.material.icons.outlined.GridOn
import androidx.compose.material.icons.outlined.Info
import androidx.compose.material.icons.outlined.OpenInBrowser
import androidx.compose.material.icons.outlined.Security
import androidx.compose.material.icons.outlined.Slideshow
import androidx.compose.material.icons.outlined.SystemUpdate
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.Button
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.OutlinedTextField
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
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import com.example.BuildConfig
import com.example.R
import com.example.data.DeskFileType
import com.example.engine.ExportAndUpdateHelper
import com.example.ui.UpdateDialogState
import com.example.ui.theme.DocsIndigo
import com.example.ui.theme.DocsIndigoLight
import com.example.ui.theme.SheetsEmerald
import com.example.ui.theme.SheetsEmeraldLight
import com.example.ui.theme.SlidesAmber
import com.example.ui.theme.SlidesAmberLight
import java.text.SimpleDateFormat
import java.util.Date
import java.util.Locale

data class ModuleVisual(
    val label: String,
    val icon: ImageVector,
    val accent: Color,
    val accentSoft: Color,
)

@Composable
fun moduleVisualFor(type: DeskFileType): ModuleVisual {
    return when (type) {
        DeskFileType.DOC -> ModuleVisual(
            label = "Docs",
            icon = Icons.Outlined.Description,
            accent = DocsIndigo,
            accentSoft = DocsIndigoLight.copy(alpha = 0.16f),
        )
        DeskFileType.SHEET -> ModuleVisual(
            label = "Sheets",
            icon = Icons.Outlined.GridOn,
            accent = SheetsEmerald,
            accentSoft = SheetsEmeraldLight.copy(alpha = 0.16f),
        )
        DeskFileType.SLIDE -> ModuleVisual(
            label = "Slides",
            icon = Icons.Outlined.Slideshow,
            accent = SlidesAmber,
            accentSoft = SlidesAmberLight.copy(alpha = 0.18f),
        )
    }
}

@Composable
fun ModuleIconBadge(
    type: DeskFileType,
    modifier: Modifier = Modifier,
    sizeDp: Int = 44,
) {
    val visual = moduleVisualFor(type)
    Box(
        modifier = modifier
            .size(sizeDp.dp)
            .clip(RoundedCornerShape(12.dp))
            .background(visual.accentSoft)
            .border(1.dp, visual.accent.copy(alpha = 0.3f), RoundedCornerShape(12.dp)),
        contentAlignment = Alignment.Center,
    ) {
        Icon(
            imageVector = visual.icon,
            contentDescription = visual.label,
            tint = visual.accent,
            modifier = Modifier.size((sizeDp * 0.52f).dp),
        )
    }
}

fun formatRelativeTime(timestamp: Long): String {
    val diff = System.currentTimeMillis() - timestamp
    val minutes = diff / 60_000L
    val hours = diff / 3_600_000L
    return when {
        minutes < 1 -> "Just now"
        minutes < 60 -> "${minutes}m ago"
        hours < 24 -> "${hours}h ago"
        else -> SimpleDateFormat("MMM d", Locale.getDefault()).format(Date(timestamp))
    }
}

@Composable
fun AboutLegalDialog(onDismiss: () -> Unit) {
    AlertDialog(
        onDismissRequest = onDismiss,
        icon = {
            Icon(
                imageVector = Icons.Outlined.Info,
                contentDescription = null,
                tint = MaterialTheme.colorScheme.primary,
            )
        },
        title = {
            Column(horizontalAlignment = Alignment.CenterHorizontally) {
                Text(
                    text = stringResource(R.string.app_name),
                    style = MaterialTheme.typography.titleLarge,
                )
                Text(
                    text = "${stringResource(R.string.ecosystem_label)} • v${BuildConfig.VERSION_NAME}",
                    style = MaterialTheme.typography.bodySmall,
                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                )
            }
        },
        text = {
            Column(
                modifier = Modifier.verticalScroll(rememberScrollState()),
                verticalArrangement = Arrangement.spacedBy(12.dp),
            ) {
                Surface(
                    shape = RoundedCornerShape(12.dp),
                    color = MaterialTheme.colorScheme.surfaceContainerHigh,
                ) {
                    Column(
                        modifier = Modifier.padding(12.dp),
                        verticalArrangement = Arrangement.spacedBy(6.dp),
                    ) {
                        Row(
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.spacedBy(8.dp),
                        ) {
                            Icon(
                                imageVector = Icons.Outlined.Security,
                                contentDescription = null,
                                tint = MaterialTheme.colorScheme.secondary,
                                modifier = Modifier.size(18.dp),
                            )
                            Text(
                                text = "Non-Affiliation Disclaimer",
                                style = MaterialTheme.typography.labelLarge,
                                fontWeight = FontWeight.SemiBold,
                            )
                        }
                        Text(
                            text = stringResource(R.string.legal_non_affiliation),
                            style = MaterialTheme.typography.bodySmall,
                            color = MaterialTheme.colorScheme.onSurfaceVariant,
                        )
                    }
                }
                HorizontalDivider(color = MaterialTheme.colorScheme.outlineVariant)
                Text(
                    text = "Privacy Policy",
                    style = MaterialTheme.typography.labelLarge,
                    fontWeight = FontWeight.SemiBold,
                )
                Text(
                    text = stringResource(R.string.privacy_policy_body),
                    style = MaterialTheme.typography.bodySmall,
                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                )
            }
        },
        confirmButton = {
            Button(
                onClick = onDismiss,
                modifier = Modifier.testTag("close_about_dialog_button"),
            ) {
                Text("Close")
            }
        },
    )
}

@Composable
fun CheckUpdatesDialog(
    currentOwner: String,
    currentRepo: String,
    updateState: UpdateDialogState,
    onSaveRepo: (String, String) -> Unit,
    onCheckNow: (String, String) -> Unit,
    onDismiss: () -> Unit,
) {
    val context = LocalContext.current
    var owner by remember(currentOwner) { mutableStateOf(currentOwner) }
    var repo by remember(currentRepo) { mutableStateOf(currentRepo) }

    AlertDialog(
        onDismissRequest = onDismiss,
        icon = {
            Icon(
                imageVector = Icons.Outlined.SystemUpdate,
                contentDescription = null,
                tint = MaterialTheme.colorScheme.primary,
            )
        },
        title = { Text("Check for Updates") },
        text = {
            Column(
                modifier = Modifier.verticalScroll(rememberScrollState()),
                verticalArrangement = Arrangement.spacedBy(10.dp),
            ) {
                Text(
                    text = "Installed version: v${BuildConfig.VERSION_NAME}",
                    style = MaterialTheme.typography.bodySmall,
                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                )
                OutlinedTextField(
                    value = owner,
                    onValueChange = { owner = it },
                    label = { Text("GitHub Repo Owner") },
                    singleLine = true,
                    modifier = Modifier
                        .fillMaxWidth()
                        .testTag("update_owner_input"),
                )
                OutlinedTextField(
                    value = repo,
                    onValueChange = { repo = it },
                    label = { Text("GitHub Repo Name") },
                    singleLine = true,
                    modifier = Modifier
                        .fillMaxWidth()
                        .testTag("update_repo_input"),
                )
                when (updateState) {
                    UpdateDialogState.Idle -> {
                        Text(
                            text = "Checks GitHub Releases API for a newer APK asset.",
                            style = MaterialTheme.typography.bodySmall,
                            color = MaterialTheme.colorScheme.onSurfaceVariant,
                        )
                    }
                    UpdateDialogState.Checking -> {
                        Row(
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.spacedBy(12.dp),
                            modifier = Modifier.padding(top = 6.dp),
                        ) {
                            CircularProgressIndicator(modifier = Modifier.size(20.dp), strokeWidth = 2.dp)
                            Text("Querying GitHub Releases...", style = MaterialTheme.typography.bodyMedium)
                        }
                    }
                    is UpdateDialogState.Result -> {
                        val res = updateState.result
                        Surface(
                            shape = RoundedCornerShape(12.dp),
                            color = if (res.error != null) {
                                MaterialTheme.colorScheme.errorContainer
                            } else if (res.hasUpdate) {
                                MaterialTheme.colorScheme.primaryContainer
                            } else {
                                MaterialTheme.colorScheme.secondaryContainer
                            },
                            modifier = Modifier.fillMaxWidth(),
                        ) {
                            Column(
                                modifier = Modifier.padding(12.dp),
                                verticalArrangement = Arrangement.spacedBy(6.dp),
                            ) {
                                if (res.error != null) {
                                    Text(
                                        text = res.error,
                                        style = MaterialTheme.typography.bodySmall,
                                        color = MaterialTheme.colorScheme.onErrorContainer,
                                    )
                                } else {
                                    Text(
                                        text = if (res.hasUpdate) {
                                            "Update available: ${res.latestVersion}"
                                        } else {
                                            "You are up to date (${res.latestVersion})"
                                        },
                                        style = MaterialTheme.typography.labelLarge,
                                        fontWeight = FontWeight.SemiBold,
                                    )
                                    if (res.releaseNotes.isNotBlank()) {
                                        Text(
                                            text = res.releaseNotes.take(400),
                                            style = MaterialTheme.typography.bodySmall,
                                        )
                                    }
                                    if (res.hasUpdate && ExportAndUpdateHelper.isAllowedGitHubDownloadUrl(res.downloadUrl)) {
                                        Spacer(modifier = Modifier.height(4.dp))
                                        OutlinedButton(
                                            onClick = {
                                                val safeUrl = res.downloadUrl ?: return@OutlinedButton
                                                if (!ExportAndUpdateHelper.isAllowedGitHubDownloadUrl(safeUrl)) return@OutlinedButton
                                                runCatching {
                                                    val intent = Intent(Intent.ACTION_VIEW, Uri.parse(safeUrl))
                                                    context.startActivity(intent)
                                                }
                                            },
                                            modifier = Modifier.fillMaxWidth(),
                                        ) {
                                            Icon(
                                                imageVector = Icons.Outlined.OpenInBrowser,
                                                contentDescription = null,
                                                modifier = Modifier.size(18.dp),
                                            )
                                            Spacer(modifier = Modifier.width(6.dp))
                                            Text("Download APK / Release")
                                        }
                                    }
                                }
                            }
                        }
                    }
                }
            }
        },
        dismissButton = {
            TextButton(onClick = onDismiss) {
                Text("Close")
            }
        },
        confirmButton = {
            Button(
                onClick = {
                    onSaveRepo(owner, repo)
                    onCheckNow(owner, repo)
                },
                enabled = updateState != UpdateDialogState.Checking,
                modifier = Modifier.testTag("check_updates_now_button"),
            ) {
                Text("Check Now")
            }
        },
    )
}
