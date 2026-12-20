package org.iosclone.keyboard.settings.ui

import androidx.compose.animation.AnimatedVisibility
import androidx.compose.animation.fadeIn
import androidx.compose.animation.fadeOut
import androidx.compose.animation.slideInVertically
import androidx.compose.animation.slideOutVertically
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.isSystemInDarkTheme
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.imePadding
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.statusBarsPadding
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.text.BasicTextField
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.KeyboardArrowRight
import androidx.compose.material.icons.outlined.Close
import androidx.compose.material.icons.outlined.Search
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.Icon
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.draw.shadow
import androidx.compose.ui.focus.FocusRequester
import androidx.compose.ui.focus.focusRequester
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.SolidColor
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.TextStyle
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import org.iosclone.keyboard.i18n.tr

/** One searchable setting entry indexed for live fuzzy search across KhanKeys. */
data class SearchSettingItem(
    val title: String,
    val subtitle: String,
    val section: String,
    val keywords: String = "",
    val onOpen: () -> Unit
)

/**
 * Full-screen frosted Liquid Glass Settings Search overlay.
 * Triggered by tapping the detached floating Search button on the dock.
 */
@Composable
fun SettingsSearchOverlay(
    visible: Boolean,
    items: List<SearchSettingItem>,
    onDismiss: () -> Unit
) {
    AnimatedVisibility(
        visible = visible,
        enter = fadeIn() + slideInVertically { it / 18 },
        exit = fadeOut() + slideOutVertically { it / 22 }
    ) {
        val dark = isAppDarkTheme()
        var query by remember { mutableStateOf("") }
        val focusRequester = remember { FocusRequester() }
        val textPrimary = if (dark) Color.White else Color(0xFF141418)
        val textSecondary = if (dark) Color(0xFFA0A0B0) else Color(0xFF6B6B78)
        val cardBg = if (dark) Color(0xCC1E1E28) else Color(0xEEFFFFFF)
        val cardEdge = if (dark) Color(0x2EFFFFFF) else Color(0xFFFFFFFF)

        val filtered = remember(query, items) {
            val q = query.trim().lowercase()
            if (q.isEmpty()) items
            else items.filter {
                it.title.lowercase().contains(q) ||
                    it.subtitle.lowercase().contains(q) ||
                    it.section.lowercase().contains(q) ||
                    it.keywords.lowercase().contains(q)
            }
        }

        LaunchedEffect(visible) {
            if (visible) {
                query = ""
                try { focusRequester.requestFocus() } catch (_: Exception) {}
            }
        }

        Box(
            modifier = Modifier
                .fillMaxSize()
                .background(if (dark) Color(0xEC0C0C12) else Color(0xECF3F3F9))
                .statusBarsPadding()
                .imePadding()
                .testTag("settings_search_overlay")
        ) {
            Column(
                modifier = Modifier
                    .fillMaxSize()
                    .padding(horizontal = 16.dp, vertical = 10.dp)
            ) {
                // Frosted pill search bar + circular close button
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(10.dp)
                ) {
                    Row(
                        modifier = Modifier
                            .weight(1f)
                            .height(50.dp)
                            .shadow(if (dark) 6.dp else 14.dp, RoundedCornerShape(26.dp), ambientColor = Color(0x24302970))
                            .clip(RoundedCornerShape(26.dp))
                            .background(
                                Brush.verticalGradient(
                                    if (dark) listOf(Color(0xEE22222D), Color(0xDD1A1A24))
                                    else listOf(Color(0xFFFFFFFF), Color(0xEEF7F7FC))
                                )
                            )
                            .border(1.dp, cardEdge, RoundedCornerShape(26.dp))
                            .padding(horizontal = 14.dp),
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        Icon(Icons.Outlined.Search, contentDescription = null, tint = textSecondary, modifier = Modifier.size(20.dp))
                        Spacer(Modifier.width(10.dp))
                        Box(Modifier.weight(1f), contentAlignment = Alignment.CenterStart) {
                            if (query.isEmpty()) {
                                Text(tr("Search settings…"), fontSize = 15.5.sp, color = textSecondary)
                            }
                            BasicTextField(
                                value = query,
                                onValueChange = { query = it },
                                singleLine = true,
                                textStyle = TextStyle(color = textPrimary, fontSize = 15.5.sp),
                                cursorBrush = SolidColor(LiquidLavenderDeep),
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .focusRequester(focusRequester)
                                    .testTag("settings_search_input")
                            )
                        }
                        if (query.isNotEmpty()) {
                            Box(
                                modifier = Modifier
                                    .size(30.dp)
                                    .clip(CircleShape)
                                    .background(if (dark) Color(0x33FFFFFF) else Color(0x18000000))
                                    .clickable { query = "" },
                                contentAlignment = Alignment.Center
                            ) {
                                Icon(Icons.Outlined.Close, contentDescription = tr("Clear"), tint = textSecondary, modifier = Modifier.size(16.dp))
                            }
                        }
                    }

                    LiquidCircleButton(
                        icon = Icons.Outlined.Close,
                        contentDescription = tr("Close search"),
                        onClick = onDismiss,
                        sizeDp = 46,
                        testTag = "close_settings_search_button"
                    )
                }

                Spacer(Modifier.height(14.dp))

                Text(
                    if (query.isBlank()) tr("All Settings") else "${filtered.size} ${tr("results")}",
                    fontSize = 13.sp,
                    fontWeight = FontWeight.SemiBold,
                    color = textSecondary,
                    modifier = Modifier.padding(start = 6.dp, bottom = 8.dp)
                )

                if (filtered.isEmpty()) {
                    Box(
                        modifier = Modifier
                            .fillMaxWidth()
                            .clip(RoundedCornerShape(22.dp))
                            .background(cardBg)
                            .border(0.8.dp, cardEdge, RoundedCornerShape(22.dp))
                            .padding(24.dp),
                        contentAlignment = Alignment.Center
                    ) {
                        Column(horizontalAlignment = Alignment.CenterHorizontally) {
                            Icon(Icons.Outlined.Search, contentDescription = null, tint = textSecondary, modifier = Modifier.size(28.dp))
                            Spacer(Modifier.height(8.dp))
                            Text(tr("No matching settings found"), fontSize = 15.sp, fontWeight = FontWeight.SemiBold, color = textPrimary)
                            Text(tr("Try searching for \"glass\", \"theme\", \"emoji\", \"sound\", or \"clipboard\""), fontSize = 12.5.sp, color = textSecondary)
                        }
                    }
                } else {
                    Column(
                        modifier = Modifier
                            .fillMaxWidth()
                            .weight(1f)
                            .verticalScroll(rememberScrollState())
                            .padding(bottom = 24.dp)
                    ) {
                        Column(
                            modifier = Modifier
                                .fillMaxWidth()
                                .clip(RoundedCornerShape(22.dp))
                                .background(cardBg)
                                .border(0.8.dp, cardEdge, RoundedCornerShape(22.dp))
                        ) {
                            filtered.forEachIndexed { idx, item ->
                                Row(
                                    modifier = Modifier
                                        .fillMaxWidth()
                                        .heightIn(min = 56.dp)
                                        .clickable {
                                            onDismiss()
                                            item.onOpen()
                                        }
                                        .padding(horizontal = 14.dp, vertical = 10.dp)
                                        .testTag("search_result_${idx}"),
                                    verticalAlignment = Alignment.CenterVertically
                                ) {
                                    Box(
                                        modifier = Modifier
                                            .size(36.dp)
                                            .clip(RoundedCornerShape(10.dp))
                                            .background(if (dark) Color(0x28FFFFFF) else Color(0xFFF3F3F8)),
                                        contentAlignment = Alignment.Center
                                    ) {
                                        RowIconBadge(rowIconFor(item.title), if (dark) Color.White else Color(0xFF1F1F28))
                                    }
                                    Spacer(Modifier.width(12.dp))
                                    Column(Modifier.weight(1f)) {
                                        Text(tr(item.title), fontSize = 15.sp, fontWeight = FontWeight.Medium, color = textPrimary, maxLines = 1, overflow = TextOverflow.Ellipsis)
                                        Text(
                                            "${tr(item.section)} · ${tr(item.subtitle)}",
                                            fontSize = 12.sp,
                                            color = textSecondary,
                                            maxLines = 1,
                                            overflow = TextOverflow.Ellipsis
                                        )
                                    }
                                    Icon(Icons.AutoMirrored.Filled.KeyboardArrowRight, contentDescription = null, tint = textSecondary, modifier = Modifier.size(18.dp))
                                }
                                if (idx != filtered.lastIndex) {
                                    HorizontalDivider(
                                        modifier = Modifier.padding(start = 62.dp),
                                        thickness = 0.5.dp,
                                        color = if (dark) Color(0x22FFFFFF) else Color(0x14000000)
                                    )
                                }
                            }
                        }
                    }
                }
            }
        }
    }
}
