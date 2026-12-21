package com.example.blockify.ui.screens

import androidx.compose.animation.AnimatedVisibility
import androidx.compose.animation.animateContentSize
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.Image
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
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
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.OpenInNew
import androidx.compose.material.icons.filled.BugReport
import androidx.compose.material.icons.filled.Code
import androidx.compose.material.icons.filled.ExpandLess
import androidx.compose.material.icons.filled.ExpandMore
import androidx.compose.material.icons.filled.NewReleases
import androidx.compose.material.icons.filled.RestartAlt
import androidx.compose.material.icons.filled.Star
import androidx.compose.material.icons.outlined.Security
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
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
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.font.FontFamily
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import com.example.blockify.R
import com.example.blockify.data.BlockifyUiState
import com.example.blockify.ui.ChromeLoginHelper
import com.example.blockify.ui.theme.LocalBlockifyPalette

@Composable
fun AboutTabContent(
    uiState: BlockifyUiState,
    onOpenRateDialog: () -> Unit,
    onResetStats: () -> Unit
) {
    val context = LocalContext.current
    val palette = LocalBlockifyPalette.current
    var tipsExpanded by remember { mutableStateOf(false) }
    val cardShape = RoundedCornerShape((palette.cardRadius - 2.dp).coerceAtLeast(14.dp))

    // Hero Brand & Creator Credit Card with subtle gradient
    Surface(
        modifier = Modifier.fillMaxWidth(),
        shape = cardShape,
        color = Color.Transparent,
        border = BorderStroke(1.dp, palette.primary.copy(alpha = 0.35f))
    ) {
        Column(
            modifier = Modifier
                .fillMaxWidth()
                .background(
                    Brush.linearGradient(
                        listOf(
                            palette.primary.copy(alpha = 0.16f),
                            palette.surfaceElevated,
                            palette.secondary.copy(alpha = 0.12f)
                        )
                    )
                )
                .padding(16.dp),
            verticalArrangement = Arrangement.spacedBy(12.dp)
        ) {
            Row(
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.spacedBy(12.dp)
            ) {
                Image(
                    painter = painterResource(R.drawable.blockify_logo_mark),
                    contentDescription = "SpotiAman",
                    modifier = Modifier
                        .size(48.dp)
                        .clip(RoundedCornerShape(14.dp))
                )
                Column(modifier = Modifier.weight(1f)) {
                    Text(
                        text = stringResource(R.string.app_name),
                        style = MaterialTheme.typography.titleLarge.copy(fontWeight = FontWeight.Bold),
                        color = palette.textPrimary
                    )
                    Text(
                        text = "Built by Aman Kumar Yadav",
                        style = MaterialTheme.typography.bodySmall.copy(fontWeight = FontWeight.Medium),
                        color = palette.primary
                    )
                    Text(
                        text = "${stringResource(R.string.blockify_version)} • aman.spotify.noads",
                        style = MaterialTheme.typography.labelSmall.copy(fontFamily = FontFamily.Monospace),
                        color = palette.textMuted
                    )
                }
            }
            Text(
                text = "Ad-protected Spotify Web player with native widgets, media notification, app cloak, custom themes, and direct cookie tools.",
                style = MaterialTheme.typography.bodySmall,
                color = palette.textSecondary
            )
            Button(
                onClick = { ChromeLoginHelper.openExternalUrl(context, ChromeLoginHelper.GITHUB_REPO_URL) },
                colors = ButtonDefaults.buttonColors(
                    containerColor = palette.primary,
                    contentColor = palette.bg
                ),
                shape = RoundedCornerShape(12.dp),
                modifier = Modifier
                    .fillMaxWidth()
                    .testTag("about_github_repo_button")
            ) {
                Icon(Icons.Filled.Code, contentDescription = null, modifier = Modifier.size(18.dp))
                Spacer(modifier = Modifier.width(8.dp))
                Text("GitHub • Aman-Kumar-Yadava/SpotiAman", maxLines = 1)
                Spacer(modifier = Modifier.width(6.dp))
                Icon(Icons.AutoMirrored.Filled.OpenInNew, contentDescription = null, modifier = Modifier.size(15.dp))
            }
        }
    }

    // Contact, Updates & Issues card
    Surface(
        modifier = Modifier.fillMaxWidth(),
        shape = cardShape,
        color = palette.surfaceElevated,
        border = BorderStroke(1.dp, palette.borderSubtle)
    ) {
        Column(modifier = Modifier.fillMaxWidth()) {
            AboutLinkRow(
                icon = Icons.Filled.NewReleases,
                title = "Check for Updates",
                subtitle = "Latest APK releases on GitHub",
                accent = palette.primary,
                onClick = { ChromeLoginHelper.openExternalUrl(context, ChromeLoginHelper.GITHUB_RELEASES_URL) },
                testTag = "about_releases_row"
            )
            AboutLinkRow(
                icon = Icons.Filled.BugReport,
                title = "Contact & Report Issue",
                subtitle = "Send feedback or request features",
                accent = palette.secondary,
                onClick = { ChromeLoginHelper.openExternalUrl(context, ChromeLoginHelper.GITHUB_ISSUES_URL) },
                testTag = "about_issues_row"
            )
        }
    }

    // Collapsible Quick Tips (keeps About clean & clutter-free)
    Surface(
        modifier = Modifier
            .fillMaxWidth()
            .animateContentSize(),
        shape = cardShape,
        color = palette.surfaceElevated,
        border = BorderStroke(1.dp, palette.borderSubtle)
    ) {
        Column(modifier = Modifier.fillMaxWidth()) {
            Row(
                modifier = Modifier
                    .fillMaxWidth()
                    .clickable { tipsExpanded = !tipsExpanded }
                    .padding(horizontal = 14.dp, vertical = 14.dp)
                    .testTag("about_tips_toggle"),
                verticalAlignment = Alignment.CenterVertically
            ) {
                Icon(
                    imageVector = Icons.Outlined.Security,
                    contentDescription = null,
                    tint = palette.secondary,
                    modifier = Modifier.size(20.dp)
                )
                Spacer(modifier = Modifier.width(12.dp))
                Text(
                    text = "Tips & Privacy",
                    style = MaterialTheme.typography.titleSmall.copy(fontWeight = FontWeight.SemiBold),
                    color = palette.textPrimary,
                    modifier = Modifier.weight(1f)
                )
                Icon(
                    imageVector = if (tipsExpanded) Icons.Filled.ExpandLess else Icons.Filled.ExpandMore,
                    contentDescription = null,
                    tint = palette.textSecondary
                )
            }
            AnimatedVisibility(visible = tipsExpanded) {
                Column(
                    modifier = Modifier.padding(start = 14.dp, end = 14.dp, bottom = 14.dp),
                    verticalArrangement = Arrangement.spacedBy(8.dp)
                ) {
                    val tips = listOf(
                        R.string.help_tip_1,
                        R.string.help_tip_2,
                        R.string.help_tip_3,
                        R.string.help_tip_4
                    )
                    tips.forEach { res ->
                        Row(
                            horizontalArrangement = Arrangement.spacedBy(10.dp),
                            verticalAlignment = Alignment.Top
                        ) {
                            Box(
                                modifier = Modifier
                                    .padding(top = 6.dp)
                                    .size(5.dp)
                                    .clip(CircleShape)
                                    .background(palette.primary)
                            )
                            Text(
                                text = stringResource(res),
                                style = MaterialTheme.typography.bodySmall,
                                color = palette.textSecondary
                            )
                        }
                    }
                    Spacer(modifier = Modifier.height(2.dp))
                    Text(
                        text = stringResource(R.string.help_privacy_note),
                        style = MaterialTheme.typography.labelSmall,
                        color = palette.textMuted
                    )
                }
            }
        }
    }

    // Compact actions row
    Row(
        modifier = Modifier.fillMaxWidth(),
        horizontalArrangement = Arrangement.spacedBy(10.dp)
    ) {
        Button(
            onClick = onOpenRateDialog,
            colors = ButtonDefaults.buttonColors(
                containerColor = palette.primary,
                contentColor = palette.bg
            ),
            shape = RoundedCornerShape(12.dp),
            modifier = Modifier
                .weight(1f)
                .testTag("help_rate_button")
        ) {
            Icon(Icons.Filled.Star, contentDescription = null, modifier = Modifier.size(18.dp))
            Spacer(modifier = Modifier.width(6.dp))
            Text(if (uiState.userRating > 0) "Rated ${uiState.userRating}/5" else "Rate App", maxLines = 1)
        }
        OutlinedButton(
            onClick = onResetStats,
            border = BorderStroke(1.dp, palette.border),
            shape = RoundedCornerShape(12.dp),
            modifier = Modifier
                .weight(1f)
                .testTag("reset_stats_button")
        ) {
            Icon(
                Icons.Filled.RestartAlt,
                contentDescription = null,
                tint = palette.textSecondary,
                modifier = Modifier.size(18.dp)
            )
            Spacer(modifier = Modifier.width(6.dp))
            Text("Reset Stats", color = palette.textSecondary, maxLines = 1)
        }
    }
}

@Composable
private fun AboutLinkRow(
    icon: ImageVector,
    title: String,
    subtitle: String,
    accent: Color,
    onClick: () -> Unit,
    testTag: String
) {
    val palette = LocalBlockifyPalette.current
    Row(
        modifier = Modifier
            .fillMaxWidth()
            .clickable { onClick() }
            .padding(horizontal = 14.dp, vertical = 12.dp)
            .testTag(testTag),
        verticalAlignment = Alignment.CenterVertically
    ) {
        Box(
            modifier = Modifier
                .size(36.dp)
                .clip(RoundedCornerShape(10.dp))
                .background(accent.copy(alpha = 0.14f)),
            contentAlignment = Alignment.Center
        ) {
            Icon(
                imageVector = icon,
                contentDescription = null,
                tint = accent,
                modifier = Modifier.size(19.dp)
            )
        }
        Spacer(modifier = Modifier.width(12.dp))
        Column(modifier = Modifier.weight(1f)) {
            Text(
                text = title,
                style = MaterialTheme.typography.titleSmall.copy(fontWeight = FontWeight.SemiBold),
                color = palette.textPrimary
            )
            Text(
                text = subtitle,
                style = MaterialTheme.typography.bodySmall,
                color = palette.textSecondary
            )
        }
        Icon(
            imageVector = Icons.AutoMirrored.Filled.OpenInNew,
            contentDescription = null,
            tint = palette.textMuted,
            modifier = Modifier.size(17.dp)
        )
    }
}
