package com.sipun.downly.presentation.screens

import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.text.BasicTextField
import androidx.compose.foundation.text.input.TextFieldLineLimits
import androidx.compose.foundation.text.input.rememberTextFieldState
import androidx.compose.foundation.text.input.setTextAndPlaceCursorAtEnd
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.rounded.Add
import androidx.compose.material.icons.rounded.Close
import androidx.compose.material.icons.rounded.DeleteOutline
import androidx.compose.material.icons.rounded.Refresh
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberUpdatedState
import androidx.compose.runtime.setValue
import androidx.compose.runtime.snapshotFlow
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.Shape
import androidx.compose.ui.graphics.SolidColor
import androidx.compose.ui.text.TextStyle
import androidx.compose.ui.text.font.FontFamily
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.sipun.downly.browser.AdBlockDecision
import com.sipun.downly.browser.AdBlockLogEntry
import com.sipun.downly.browser.AdBlockSubscribeLink
import com.sipun.downly.browser.FilterListSource
import com.sipun.downly.presentation.theme.DownlyConcentricButton
import com.sipun.downly.presentation.theme.DownlySwitch
import com.sipun.downly.presentation.theme.LocalLiquidGlassEnabled
import com.sipun.downly.presentation.theme.rememberGlassInnerContainerColor
import java.text.NumberFormat
import androidx.compose.ui.platform.LocalLocale
import java.text.SimpleDateFormat
import java.util.Date

@Composable
internal fun AdBlockSheetContent(
    filterLists: List<FilterListSource>,
    manualFilters: String,
    resourceLog: List<AdBlockLogEntry>,
    activeRuleCount: Int,
    updatingLists: Boolean,
    pendingSubscribe: AdBlockSubscribeLink?,
    onConsumePendingSubscribe: () -> Unit,
    onToggleList: (String, Boolean) -> Unit,
    onDeleteList: (String) -> Unit,
    onAddList: (url: String, title: String) -> Unit,
    onUpdateAll: () -> Unit,
    onSaveManualFilters: (String) -> Unit,
    onClearLog: () -> Unit,
    onClose: () -> Unit
) {
    var tabIndex by remember { mutableIntStateOf(0) }
    var showAddForm by remember { mutableStateOf(false) }
    var newListUrl by remember { mutableStateOf("") }
    var newListTitle by remember { mutableStateOf("") }
    var manualDraft by remember(manualFilters) { mutableStateOf(manualFilters) }

    LaunchedEffect(pendingSubscribe) {
        if (pendingSubscribe != null) {
            tabIndex = 0
            showAddForm = true
            newListUrl = pendingSubscribe.location
            newListTitle = pendingSubscribe.title.orEmpty()
            onConsumePendingSubscribe()
        }
    }

    val liquidGlass = LocalLiquidGlassEnabled.current
    val divider = MaterialTheme.colorScheme.onSurface.copy(alpha = 0.08f)
    val innerBg = rememberGlassInnerContainerColor()
    val innerBorder = browserSheetInnerBorder(divider)
    val fieldBg = MaterialTheme.colorScheme.onSurface.copy(alpha = if (liquidGlass) 0.055f else 0.04f)
    val enabledCount = filterLists.count { it.enabled }
    val numFmt = remember { NumberFormat.getIntegerInstance() }

    Column(
        modifier = Modifier
            .fillMaxWidth()
            .padding(horizontal = 16.dp, vertical = 14.dp),
        verticalArrangement = Arrangement.spacedBy(10.dp)
    ) {
        Row(
            modifier = Modifier.fillMaxWidth(),
            horizontalArrangement = Arrangement.SpaceBetween,
            verticalAlignment = Alignment.CenterVertically
        ) {
            Column(modifier = Modifier.weight(1f)) {
                Text("AdBlock filters", style = MaterialTheme.typography.titleMedium, fontWeight = FontWeight.Bold)
                Text(
                    "$enabledCount lists enabled · ${numFmt.format(activeRuleCount)} rules loaded",
                    style = MaterialTheme.typography.labelSmall,
                    color = MaterialTheme.colorScheme.onSurfaceVariant
                )
            }
            IconButton(onClick = onClose, modifier = Modifier.size(34.dp)) {
                Icon(Icons.Rounded.Close, "Close")
            }
        }

        Row(
            modifier = Modifier
                .fillMaxWidth()
                .clip(CircleShape)
                .background(innerBg)
                .border(innerBorder, CircleShape)
                .padding(4.dp),
            horizontalArrangement = Arrangement.spacedBy(4.dp)
        ) {
            listOf("Lists", "Manual", "Resources (${resourceLog.size})").forEachIndexed { idx, label ->
                val selected = tabIndex == idx
                Box(
                    modifier = Modifier
                        .weight(1f)
                        .clip(CircleShape)
                        .background(
                            when {
                                !selected -> Color.Transparent
                                liquidGlass -> MaterialTheme.colorScheme.primary.copy(alpha = 0.16f)
                                else -> MaterialTheme.colorScheme.primary
                            }
                        )
                        .let { mod ->
                            if (selected && liquidGlass) {
                                mod.border(0.75.dp, MaterialTheme.colorScheme.primary.copy(alpha = 0.30f), CircleShape)
                            } else mod
                        }
                        .clickable { tabIndex = idx }
                        .padding(vertical = 8.dp),
                    contentAlignment = Alignment.Center
                ) {
                    Text(
                        label,
                        style = MaterialTheme.typography.labelMedium,
                        fontWeight = FontWeight.SemiBold,
                        color = when {
                            !selected -> MaterialTheme.colorScheme.onSurfaceVariant
                            liquidGlass -> MaterialTheme.colorScheme.primary
                            else -> MaterialTheme.colorScheme.onPrimary
                        },
                        maxLines = 1,
                        overflow = TextOverflow.Ellipsis
                    )
                }
            }
        }

        when (tabIndex) {
            0 -> {
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.spacedBy(8.dp)
                ) {
                    DownlyConcentricButton(
                        onClick = onUpdateAll,
                        enabled = !updatingLists,
                        modifier = Modifier.weight(1.6f),
                        height = 46.dp,
                        primaryFill = true
                    ) {
                        if (updatingLists) {
                            CircularProgressIndicator(
                                modifier = Modifier.size(16.dp),
                                strokeWidth = 2.dp,
                                color = MaterialTheme.colorScheme.onPrimary
                            )
                        } else {
                            Icon(Icons.Rounded.Refresh, null, modifier = Modifier.size(17.dp))
                        }
                        Text(if (updatingLists) "Updating…" else "Update all", fontWeight = FontWeight.SemiBold, fontSize = 13.sp, maxLines = 1, overflow = TextOverflow.Ellipsis)
                    }
                    DownlyConcentricButton(
                        onClick = { showAddForm = !showAddForm },
                        modifier = Modifier.weight(1f),
                        height = 46.dp,
                        neutral = true
                    ) {
                        Icon(Icons.Rounded.Add, null, modifier = Modifier.size(17.dp))
                        Text("Add", fontWeight = FontWeight.SemiBold, fontSize = 13.sp, maxLines = 1)
                    }
                }

                if (showAddForm) {
                    val trimmedUrl = newListUrl.trim()
                    val validUrl = trimmedUrl.startsWith("https://", ignoreCase = true) ||
                        trimmedUrl.startsWith("http://", ignoreCase = true)
                    Surface(
                        modifier = Modifier.fillMaxWidth(),
                        shape = RoundedCornerShape(18.dp),
                        color = innerBg,
                        border = innerBorder
                    ) {
                        Column(
                            modifier = Modifier.padding(12.dp),
                            verticalArrangement = Arrangement.spacedBy(8.dp)
                        ) {
                            Text("Subscribe to filter list", style = MaterialTheme.typography.labelLarge, fontWeight = FontWeight.SemiBold)
                            AdBlockGlassInput(
                                value = newListUrl,
                                onValueChange = { newListUrl = it },
                                placeholder = "List URL (https://...)",
                                background = fieldBg,
                                border = innerBorder,
                                modifier = Modifier.fillMaxWidth()
                            )
                            AdBlockGlassInput(
                                value = newListTitle,
                                onValueChange = { newListTitle = it },
                                placeholder = "Name (optional)",
                                background = fieldBg,
                                border = innerBorder,
                                modifier = Modifier.fillMaxWidth()
                            )
                            if (trimmedUrl.startsWith("http://", ignoreCase = true)) {
                                Text(
                                    "Warning: http:// lists are unencrypted.",
                                    style = MaterialTheme.typography.labelSmall,
                                    color = Color(0xFFD97706)
                                )
                            }
                            Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                                DownlyConcentricButton(
                                    onClick = {
                                        showAddForm = false
                                        newListUrl = ""
                                        newListTitle = ""
                                    },
                                    modifier = Modifier.weight(1f),
                                    height = 44.dp,
                                    neutral = true
                                ) {
                                    Text("Cancel", fontWeight = FontWeight.SemiBold, fontSize = 13.sp)
                                }
                                DownlyConcentricButton(
                                    onClick = {
                                        onAddList(trimmedUrl, newListTitle.trim())
                                        showAddForm = false
                                        newListUrl = ""
                                        newListTitle = ""
                                    },
                                    enabled = validUrl && !updatingLists,
                                    modifier = Modifier.weight(1f),
                                    height = 44.dp,
                                    primaryFill = true
                                ) {
                                    Text("Add & fetch", fontWeight = FontWeight.SemiBold, fontSize = 13.sp)
                                }
                            }
                        }
                    }
                }

                LazyColumn(
                    modifier = Modifier
                        .fillMaxWidth()
                        .heightIn(max = 320.dp),
                    verticalArrangement = Arrangement.spacedBy(6.dp)
                ) {
                    items(filterLists, key = { it.id }) { source ->
                        Surface(
                            modifier = Modifier.fillMaxWidth(),
                            shape = RoundedCornerShape(16.dp),
                            color = innerBg,
                            border = innerBorder
                        ) {
                            Row(
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .padding(horizontal = 12.dp, vertical = 10.dp),
                                verticalAlignment = Alignment.CenterVertically,
                                horizontalArrangement = Arrangement.spacedBy(10.dp)
                            ) {
                                Column(modifier = Modifier.weight(1f)) {
                                    Text(
                                        source.title,
                                        style = MaterialTheme.typography.bodyMedium,
                                        fontWeight = FontWeight.Medium,
                                        maxLines = 1,
                                        overflow = TextOverflow.Ellipsis
                                    )
                                    val meta = buildString {
                                        if (source.ruleCount > 0) append("${numFmt.format(source.ruleCount)} rules")
                                        else append("Not downloaded yet")
                                        if (source.lastUpdatedAt > 0L) {
                                            val fmt = SimpleDateFormat("MMM d, HH:mm", LocalLocale.current.platformLocale)
                                            append(" · ${fmt.format(Date(source.lastUpdatedAt))}")
                                        }
                                    }
                                    Text(
                                        meta,
                                        style = MaterialTheme.typography.labelSmall,
                                        color = MaterialTheme.colorScheme.onSurfaceVariant,
                                        maxLines = 1,
                                        overflow = TextOverflow.Ellipsis
                                    )
                                    if (!source.lastError.isNullOrBlank()) {
                                        Text(
                                            source.lastError,
                                            style = MaterialTheme.typography.labelSmall,
                                            color = Color(0xFFEF4444),
                                            maxLines = 1,
                                            overflow = TextOverflow.Ellipsis
                                        )
                                    }
                                }
                                if (!source.builtIn) {
                                    IconButton(
                                        onClick = { onDeleteList(source.id) },
                                        modifier = Modifier.size(32.dp)
                                    ) {
                                        Icon(
                                            Icons.Rounded.DeleteOutline,
                                            contentDescription = "Remove list",
                                            tint = MaterialTheme.colorScheme.onSurfaceVariant,
                                            modifier = Modifier.size(18.dp)
                                        )
                                    }
                                }
                                DownlySwitch(
                                    checked = source.enabled,
                                    onCheckedChange = { onToggleList(source.id, it) }
                                )
                            }
                        }
                    }
                }
            }

            1 -> {
                Text(
                    "One rule per line: 0.0.0.0 domain, ||domain^, @@||domain^, *\$popup,domain=site.com, or site.com##.banner",
                    style = MaterialTheme.typography.labelSmall,
                    color = MaterialTheme.colorScheme.onSurfaceVariant
                )
                AdBlockGlassInput(
                    value = manualDraft,
                    onValueChange = { manualDraft = it },
                    placeholder = "! Custom rules\n||ads.example.net^\n@@||cdn.example.com/player.js\$script\nexample.com##.sticky-banner",
                    background = innerBg,
                    border = innerBorder,
                    shape = RoundedCornerShape(16.dp),
                    singleLine = false,
                    textStyle = TextStyle(fontFamily = FontFamily.Monospace, fontSize = 12.sp, color = MaterialTheme.colorScheme.onSurface),
                    modifier = Modifier
                        .fillMaxWidth()
                        .height(190.dp)
                )
                DownlyConcentricButton(
                    onClick = { onSaveManualFilters(manualDraft) },
                    modifier = Modifier.fillMaxWidth(),
                    height = 46.dp,
                    primaryFill = true
                ) {
                    Text("Save & apply", fontWeight = FontWeight.SemiBold, fontSize = 13.sp)
                }
            }

            else -> {
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.SpaceBetween,
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Text(
                        "Recent requests on this tab",
                        style = MaterialTheme.typography.labelMedium,
                        color = MaterialTheme.colorScheme.onSurfaceVariant
                    )
                    if (resourceLog.isNotEmpty()) {
                        Text(
                            "Clear",
                            style = MaterialTheme.typography.labelMedium,
                            fontWeight = FontWeight.SemiBold,
                            color = MaterialTheme.colorScheme.primary,
                            modifier = Modifier
                                .clip(CircleShape)
                                .clickable(onClick = onClearLog)
                                .padding(horizontal = 8.dp, vertical = 4.dp)
                        )
                    }
                }
                HorizontalDivider(color = divider)
                if (resourceLog.isEmpty()) {
                    Text(
                        "Reload the page to inspect blocked and allowed requests.",
                        style = MaterialTheme.typography.bodySmall,
                        color = MaterialTheme.colorScheme.onSurfaceVariant,
                        modifier = Modifier.padding(vertical = 20.dp)
                    )
                } else {
                    LazyColumn(
                        modifier = Modifier
                            .fillMaxWidth()
                            .heightIn(max = 300.dp),
                        verticalArrangement = Arrangement.spacedBy(6.dp)
                    ) {
                        items(resourceLog) { entry ->
                            val (badge, badgeColor) = when (entry.decision) {
                                AdBlockDecision.BLOCKED -> "Blocked" to Color(0xFFEF4444)
                                AdBlockDecision.ALLOWED_EXCEPTION -> "Allowed (W)" to Color(0xFF2563EB)
                                AdBlockDecision.ALLOWED -> "Allowed" to MaterialTheme.colorScheme.onSurfaceVariant
                            }
                            Surface(
                                modifier = Modifier.fillMaxWidth(),
                                shape = RoundedCornerShape(14.dp),
                                color = innerBg,
                                border = innerBorder
                            ) {
                                Column(
                                    modifier = Modifier.padding(horizontal = 10.dp, vertical = 8.dp),
                                    verticalArrangement = Arrangement.spacedBy(2.dp)
                                ) {
                                    Row(
                                        horizontalArrangement = Arrangement.spacedBy(6.dp),
                                        verticalAlignment = Alignment.CenterVertically
                                    ) {
                                        Text(
                                            badge,
                                            style = MaterialTheme.typography.labelSmall,
                                            fontWeight = FontWeight.Bold,
                                            color = badgeColor
                                        )
                                        Text(
                                            entry.resourceType.label,
                                            style = MaterialTheme.typography.labelSmall,
                                            color = MaterialTheme.colorScheme.onSurfaceVariant
                                        )
                                    }
                                    Text(
                                        entry.url,
                                        style = MaterialTheme.typography.bodySmall,
                                        maxLines = 1,
                                        overflow = TextOverflow.Ellipsis
                                    )
                                    if (!entry.matchedRule.isNullOrBlank()) {
                                        Text(
                                            entry.matchedRule,
                                            style = MaterialTheme.typography.labelSmall.copy(fontFamily = FontFamily.Monospace),
                                            color = MaterialTheme.colorScheme.onSurfaceVariant,
                                            maxLines = 1,
                                            overflow = TextOverflow.Ellipsis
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
}

@Composable
private fun AdBlockGlassInput(
    value: String,
    onValueChange: (String) -> Unit,
    placeholder: String,
    background: Color,
    border: BorderStroke,
    modifier: Modifier = Modifier,
    shape: Shape = RoundedCornerShape(14.dp),
    singleLine: Boolean = true,
    textStyle: TextStyle = MaterialTheme.typography.bodySmall.copy(color = MaterialTheme.colorScheme.onSurface)
) {
    val state = rememberTextFieldState(initialText = value)
    val latestValue by rememberUpdatedState(value)
    val latestOnChange by rememberUpdatedState(onValueChange)
    LaunchedEffect(value) {
        if (value != state.text.toString()) state.setTextAndPlaceCursorAtEnd(value)
    }
    LaunchedEffect(state) {
        snapshotFlow { state.text.toString() }.collect { current ->
            if (current != latestValue) latestOnChange(current)
        }
    }
    BasicTextField(
        state = state,
        lineLimits = if (singleLine) TextFieldLineLimits.SingleLine else TextFieldLineLimits.MultiLine(),
        textStyle = textStyle,
        cursorBrush = SolidColor(MaterialTheme.colorScheme.primary),
        modifier = modifier
            .clip(shape)
            .background(background, shape)
            .border(border, shape)
            .padding(horizontal = 12.dp, vertical = 10.dp),
        decorator = { inner ->
            Box {
                if (state.text.isEmpty()) {
                    Text(
                        placeholder,
                        style = textStyle.copy(color = MaterialTheme.colorScheme.onSurfaceVariant)
                    )
                }
                inner()
            }
        }
    )
}
