package com.example.blockify.ui.components

import androidx.compose.animation.animateColorAsState
import androidx.compose.animation.core.Spring
import androidx.compose.animation.core.animateDpAsState
import androidx.compose.animation.core.spring
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.interaction.MutableInteractionSource
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.offset
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.CheckCircle
import androidx.compose.material.icons.filled.Close
import androidx.compose.material.icons.filled.Star
import androidx.compose.material.icons.outlined.StarBorder
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.material3.minimumInteractiveComponentSize
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.draw.shadow
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.semantics.Role
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import com.example.blockify.R
import com.example.blockify.ui.theme.BlockifyBorder
import com.example.blockify.ui.theme.BlockifyBorderSubtle
import com.example.blockify.ui.theme.BlockifyGlowYellow
import com.example.blockify.ui.theme.BlockifyMint
import com.example.blockify.ui.theme.BlockifyObsidian
import com.example.blockify.ui.theme.BlockifySurfaceElevated
import com.example.blockify.ui.theme.BlockifySurfaceHigh
import com.example.blockify.ui.theme.BlockifyTeal
import com.example.blockify.ui.theme.BlockifyTextMuted
import com.example.blockify.ui.theme.BlockifyTextPrimary
import com.example.blockify.ui.theme.BlockifyTextSecondary
import com.example.blockify.ui.theme.BlockifyTrackOff
import java.text.NumberFormat

/**
 * Native Compose recreation of Blockify's signature gradient toggle switch from popup.css
 * (#43C6AC -> #F8FFAE when enabled, crisp 48.dp minimum touch target).
 */
@Composable
fun BlockifyToggleSwitch(
    checked: Boolean,
    onCheckedChange: (Boolean) -> Unit,
    modifier: Modifier = Modifier,
    enabled: Boolean = true,
    testTag: String? = null
) {
    val thumbOffset by animateDpAsState(
        targetValue = if (checked) 24.dp else 0.dp,
        animationSpec = spring(stiffness = Spring.StiffnessMediumLow),
        label = "toggle_thumb_offset"
    )
    val thumbColor by animateColorAsState(
        targetValue = if (checked) Color.White else Color(0xFFCBD5D4),
        label = "toggle_thumb_color"
    )
    val interactionSource = remember { MutableInteractionSource() }

    Box(
        modifier = modifier
            .then(if (testTag != null) Modifier.testTag(testTag) else Modifier)
            .minimumInteractiveComponentSize()
            .clickable(
                enabled = enabled,
                role = Role.Switch,
                interactionSource = interactionSource,
                indication = null
            ) { onCheckedChange(!checked) },
        contentAlignment = Alignment.Center
    ) {
        val trackBrush = if (checked && enabled) {
            Brush.horizontalGradient(listOf(BlockifyTeal, BlockifyGlowYellow))
        } else {
            Brush.horizontalGradient(
                listOf(
                    BlockifyTrackOff.copy(alpha = if (enabled) 1f else 0.45f),
                    BlockifyTrackOff.copy(alpha = if (enabled) 1f else 0.45f)
                )
            )
        }

        Box(
            modifier = Modifier
                .width(50.dp)
                .height(26.dp),
            contentAlignment = Alignment.CenterStart
        ) {
            Box(
                modifier = Modifier
                    .fillMaxWidth()
                    .height(12.dp)
                    .clip(RoundedCornerShape(30.dp))
                    .background(trackBrush)
            )
            Box(
                modifier = Modifier
                    .offset(x = thumbOffset)
                    .size(24.dp)
                    .shadow(4.dp, CircleShape)
                    .clip(CircleShape)
                    .background(thumbColor.copy(alpha = if (enabled) 1f else 0.55f))
                    .border(1.dp, Color.Black.copy(alpha = 0.12f), CircleShape)
            )
        }
    }
}

@Composable
fun BlockifyToggleRow(
    title: String,
    subtitle: String? = null,
    icon: ImageVector,
    checked: Boolean,
    onCheckedChange: (Boolean) -> Unit,
    modifier: Modifier = Modifier,
    enabled: Boolean = true,
    accentColor: Color = BlockifyMint,
    switchTestTag: String? = null,
    onTitleClick: (() -> Unit)? = null
) {
    Surface(
        modifier = modifier.fillMaxWidth(),
        shape = RoundedCornerShape(16.dp),
        color = BlockifySurfaceElevated.copy(alpha = if (enabled) 0.92f else 0.55f),
        border = BorderStroke(
            width = 1.dp,
            color = if (checked && enabled) accentColor.copy(alpha = 0.35f) else BlockifyBorderSubtle
        )
    ) {
        Row(
            modifier = Modifier
                .fillMaxWidth()
                .padding(horizontal = 14.dp, vertical = 10.dp),
            verticalAlignment = Alignment.CenterVertically
        ) {
            Box(
                modifier = Modifier
                    .size(38.dp)
                    .clip(RoundedCornerShape(12.dp))
                    .background(
                        if (checked && enabled) accentColor.copy(alpha = 0.14f)
                        else Color.White.copy(alpha = 0.05f)
                    ),
                contentAlignment = Alignment.Center
            ) {
                Icon(
                    imageVector = icon,
                    contentDescription = null,
                    tint = if (checked && enabled) accentColor else BlockifyTextMuted,
                    modifier = Modifier.size(20.dp)
                )
            }
            Spacer(modifier = Modifier.width(12.dp))
            Column(
                modifier = Modifier
                    .weight(1f)
                    .then(
                        if (onTitleClick != null) Modifier.clickable { onTitleClick() } else Modifier
                    )
            ) {
                Text(
                    text = title,
                    style = MaterialTheme.typography.titleMedium,
                    color = if (enabled) BlockifyTextPrimary else BlockifyTextMuted,
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis
                )
                if (!subtitle.isNullOrBlank()) {
                    Spacer(modifier = Modifier.height(2.dp))
                    Text(
                        text = subtitle,
                        style = MaterialTheme.typography.bodySmall,
                        color = BlockifyTextSecondary,
                        maxLines = 2,
                        overflow = TextOverflow.Ellipsis
                    )
                }
            }
            Spacer(modifier = Modifier.width(8.dp))
            BlockifyToggleSwitch(
                checked = checked,
                onCheckedChange = onCheckedChange,
                enabled = enabled,
                testTag = switchTestTag
            )
        }
    }
}

@Composable
fun BlockifyCounterPill(
    label: String,
    count: Int,
    accent: Color = BlockifyMint,
    modifier: Modifier = Modifier
) {
    val formatted = remember(count) {
        NumberFormat.getIntegerInstance().format(count)
    }
    Surface(
        modifier = modifier,
        shape = RoundedCornerShape(16.dp),
        color = BlockifySurfaceHigh.copy(alpha = 0.72f),
        border = BorderStroke(1.dp, BlockifyBorderSubtle)
    ) {
        Column(
            modifier = Modifier.padding(horizontal = 14.dp, vertical = 12.dp),
            verticalArrangement = Arrangement.spacedBy(6.dp)
        ) {
            Text(
                text = label,
                style = MaterialTheme.typography.bodySmall,
                color = BlockifyTextSecondary,
                maxLines = 1,
                overflow = TextOverflow.Ellipsis
            )
            Box(
                modifier = Modifier
                    .clip(RoundedCornerShape(50.dp))
                    .background(accent.copy(alpha = 0.16f))
                    .border(1.dp, accent.copy(alpha = 0.4f), RoundedCornerShape(50.dp))
                    .padding(horizontal = 12.dp, vertical = 4.dp)
            ) {
                Text(
                    text = formatted,
                    style = MaterialTheme.typography.titleMedium.copy(fontWeight = FontWeight.Bold),
                    color = accent
                )
            }
        }
    }
}

@Composable
fun BlockifyUpdateNoticeCard(
    onLearnMore: () -> Unit,
    onDismiss: () -> Unit,
    modifier: Modifier = Modifier
) {
    Surface(
        modifier = modifier.fillMaxWidth(),
        shape = RoundedCornerShape(16.dp),
        color = Color.Transparent,
        border = BorderStroke(1.dp, BlockifyBorder)
    ) {
        Box(
            modifier = Modifier
                .background(
                    Brush.horizontalGradient(
                        listOf(BlockifyMint.copy(alpha = 0.14f), BlockifySurfaceElevated)
                    )
                )
                .padding(14.dp)
        ) {
            IconButton(
                onClick = onDismiss,
                modifier = Modifier
                    .align(Alignment.TopEnd)
                    .offset(x = 8.dp, y = (-8).dp)
                    .testTag("update_notice_close")
            ) {
                Icon(
                    imageVector = Icons.Filled.Close,
                    contentDescription = stringResource(R.string.cd_close),
                    tint = BlockifyTextSecondary,
                    modifier = Modifier.size(18.dp)
                )
            }
            Column(modifier = Modifier.padding(end = 36.dp)) {
                Row(
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(6.dp)
                ) {
                    Icon(
                        imageVector = Icons.Filled.CheckCircle,
                        contentDescription = null,
                        tint = BlockifyMint,
                        modifier = Modifier.size(18.dp)
                    )
                    Text(
                        text = stringResource(R.string.update_notice_title),
                        style = MaterialTheme.typography.titleSmall.copy(fontWeight = FontWeight.SemiBold),
                        color = BlockifyTextPrimary
                    )
                }
                Spacer(modifier = Modifier.height(6.dp))
                Text(
                    text = stringResource(R.string.update_notice_body),
                    style = MaterialTheme.typography.bodySmall,
                    color = BlockifyTextSecondary
                )
                Spacer(modifier = Modifier.height(10.dp))
                Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                    Button(
                        onClick = onLearnMore,
                        colors = ButtonDefaults.buttonColors(
                            containerColor = BlockifyMint,
                            contentColor = BlockifyObsidian
                        ),
                        shape = RoundedCornerShape(10.dp),
                        modifier = Modifier.testTag("update_notice_details")
                    ) {
                        Text(
                            text = "How it works",
                            style = MaterialTheme.typography.labelLarge
                        )
                    }
                    TextButton(
                        onClick = onDismiss,
                        modifier = Modifier.testTag("update_notice_dismiss")
                    ) {
                        Text(
                            text = stringResource(R.string.close),
                            color = BlockifyTextSecondary
                        )
                    }
                }
            }
        }
    }
}

@Composable
fun RateUsDialog(
    initialRating: Int,
    onSubmit: (Int) -> Unit,
    onDismiss: () -> Unit
) {
    var selected by remember(initialRating) { mutableIntStateOf(initialRating) }

    AlertDialog(
        onDismissRequest = onDismiss,
        containerColor = BlockifySurfaceElevated,
        titleContentColor = BlockifyTextPrimary,
        textContentColor = BlockifyTextSecondary,
        title = {
            Text(
                text = stringResource(R.string.rate_title),
                style = MaterialTheme.typography.titleLarge
            )
        },
        text = {
            Column(
                horizontalAlignment = Alignment.CenterHorizontally,
                modifier = Modifier.fillMaxWidth()
            ) {
                Text(
                    text = stringResource(R.string.rate_subtitle),
                    style = MaterialTheme.typography.bodyMedium
                )
                Spacer(modifier = Modifier.height(16.dp))
                Row(
                    horizontalArrangement = Arrangement.spacedBy(2.dp),
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    for (star in 1..5) {
                        IconButton(
                            onClick = { selected = star },
                            modifier = Modifier.testTag("rate_star_$star")
                        ) {
                            Icon(
                                imageVector = if (star <= selected) Icons.Filled.Star else Icons.Outlined.StarBorder,
                                contentDescription = stringResource(R.string.cd_star_rating, star),
                                tint = if (star <= selected) BlockifyGlowYellow else BlockifyTextMuted,
                                modifier = Modifier.size(30.dp)
                            )
                        }
                    }
                }
            }
        },
        confirmButton = {
            Button(
                onClick = { if (selected > 0) onSubmit(selected) else onDismiss() },
                enabled = selected > 0,
                colors = ButtonDefaults.buttonColors(
                    containerColor = BlockifyMint,
                    contentColor = BlockifyObsidian
                ),
                modifier = Modifier.testTag("rate_submit_button")
            ) {
                Text("Save rating")
            }
        },
        dismissButton = {
            TextButton(onClick = onDismiss) {
                Text(stringResource(R.string.close), color = BlockifyTextSecondary)
            }
        }
    )
}
