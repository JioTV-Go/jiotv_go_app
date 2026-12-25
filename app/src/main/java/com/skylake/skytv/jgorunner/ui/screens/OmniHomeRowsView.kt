package com.skylake.skytv.jgorunner.ui.screens

import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.layout.wrapContentHeight
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.LazyRow
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.lazy.itemsIndexed
import androidx.compose.foundation.lazy.rememberLazyListState
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.KeyboardArrowDown
import androidx.compose.material.icons.filled.KeyboardArrowUp
import androidx.compose.material.icons.filled.Star
import androidx.compose.material.icons.filled.Visibility
import androidx.compose.material.icons.filled.VisibilityOff
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Surface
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
import androidx.compose.ui.focus.FocusRequester
import androidx.compose.ui.focus.focusRequester
import androidx.compose.ui.focus.onFocusChanged
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.platform.LocalConfiguration
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.compose.ui.window.Dialog
import androidx.compose.ui.window.DialogProperties
import com.skylake.skytv.jgorunner.data.OmniHomeRow
import com.skylake.skytv.jgorunner.data.OmniHomeRows
import com.skylake.skytv.jgorunner.ui.tvhome.OmniChannel

/**
 * Streaming-style home: one horizontal row per group (Favorites, News, Sports, ...).
 * Selecting a channel plays it with that row as the player's channel list.
 */
@Composable
fun OmniHomeRowsView(
    rows: List<OmniHomeRow>,
    favoriteNames: Set<String?>,
    isTv: Boolean,
    firstItemFocusRequester: FocusRequester,
    onPlay: (rowChannels: List<OmniChannel>, index: Int) -> Unit,
    onLongPress: (channel: OmniChannel, row: OmniHomeRow) -> Unit
) {
    val tileWidth = if (isTv) 150.dp else 120.dp

    LazyColumn(
        modifier = Modifier.fillMaxSize(),
        contentPadding = PaddingValues(vertical = 8.dp),
        verticalArrangement = Arrangement.spacedBy(10.dp)
    ) {
        itemsIndexed(rows, key = { _, row -> row.key }) { rowIndex, row ->
            Column(modifier = Modifier.fillMaxWidth()) {
                Row(
                    verticalAlignment = Alignment.CenterVertically,
                    modifier = Modifier.padding(start = 12.dp, bottom = 4.dp)
                ) {
                    if (row.key == OmniHomeRows.FAVORITES_KEY) {
                        Icon(
                            imageVector = Icons.Default.Star,
                            contentDescription = null,
                            tint = Color(0xFFFFB300),
                            modifier = Modifier.size(16.dp)
                        )
                        Spacer(modifier = Modifier.width(4.dp))
                    }
                    Text(
                        text = row.title,
                        color = MaterialTheme.colorScheme.onBackground,
                        fontSize = 15.sp,
                        fontWeight = FontWeight.Bold
                    )
                    Spacer(modifier = Modifier.width(6.dp))
                    Text(
                        text = "${row.channels.size}",
                        color = MaterialTheme.colorScheme.onSurface.copy(alpha = 0.5f),
                        fontSize = 11.sp
                    )
                }
                // Stable keys (not position-based) so a focused channel keeps focus when the
                // favorites are reordered; duplicate names get an occurrence suffix.
                val itemKeys = remember(row.key, row.channels) { stableItemKeys(row) }
                LazyRow(
                    contentPadding = PaddingValues(horizontal = 8.dp),
                    horizontalArrangement = Arrangement.spacedBy(6.dp)
                ) {
                    itemsIndexed(
                        row.channels,
                        key = { index, _ -> itemKeys[index] }
                    ) { index, channel ->
                        val base = Modifier.width(tileWidth)
                        OmniChannelGridItem(
                            channel = channel,
                            isFavorite = favoriteNames.contains(channel.name),
                            modifier = if (rowIndex == 0 && index == 0) {
                                base.focusRequester(firstItemFocusRequester)
                            } else base,
                            onSelected = { onPlay(row.channels, index) },
                            onLongClick = { onLongPress(channel, row) }
                        )
                    }
                }
            }
        }
    }
}

private fun stableItemKeys(row: OmniHomeRow): List<String> {
    val seen = HashMap<String, Int>()
    return row.channels.map { ch ->
        val base = "${row.key}|${ch.name.orEmpty()}|${ch.url.orEmpty()}"
        val count = (seen[base] ?: 0) + 1
        seen[base] = count
        if (count == 1) base else "$base#$count"
    }
}

/** Long-press menu for a channel: play, favorite toggle, and move left/right within favorites. */
@Composable
fun OmniChannelActionsDialog(
    channel: OmniChannel,
    isFavorite: Boolean,
    canMoveLeft: Boolean,
    canMoveRight: Boolean,
    onDismiss: () -> Unit,
    onPlay: () -> Unit,
    onToggleFavorite: () -> Unit,
    onMove: (delta: Int) -> Unit
) {
    val firstFocus = remember { FocusRequester() }
    val moveLeftFocus = remember { FocusRequester() }
    val moveRightFocus = remember { FocusRequester() }
    var lastMove by remember { mutableStateOf(0) }
    OmniDialogShell(title = channel.name ?: "Channel", onDismiss = onDismiss) {
        OmniDialogOption("Play", modifier = Modifier.focusRequester(firstFocus)) { onPlay() }
        OmniDialogOption(if (isFavorite) "Remove from Favorites" else "Add to Favorites") { onToggleFavorite() }
        if (isFavorite) {
            OmniDialogOption("Move Left", modifier = Modifier.focusRequester(moveLeftFocus), enabled = canMoveLeft) {
                lastMove = -1
                onMove(-1)
            }
            OmniDialogOption("Move Right", modifier = Modifier.focusRequester(moveRightFocus), enabled = canMoveRight) {
                lastMove = 1
                onMove(1)
            }
        }
        Spacer(modifier = Modifier.padding(top = 4.dp))
        Row(modifier = Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.End) {
            DialogActionButton(text = "Close", baseColor = Color.Cyan, onClick = onDismiss)
        }
    }
    LaunchedEffect(Unit) {
        try { firstFocus.requestFocus() } catch (_: Exception) {}
    }
    // When the pressed Move button becomes disabled (channel reached an end), keep the
    // remote's focus on the other Move button instead of jumping back to "Play".
    LaunchedEffect(canMoveLeft, canMoveRight) {
        try {
            when {
                lastMove == -1 && !canMoveLeft && canMoveRight -> moveRightFocus.requestFocus()
                lastMove == 1 && !canMoveRight && canMoveLeft -> moveLeftFocus.requestFocus()
            }
        } catch (_: Exception) {}
    }
}

/**
 * Reorder (up/down) and show/hide home rows. [order] lists every available row key in display order.
 */
@Composable
fun OmniManageRowsDialog(
    order: List<String>,
    titles: Map<String, String>,
    hidden: Set<String>,
    onMove: (key: String, delta: Int) -> Unit,
    onToggleHidden: (key: String) -> Unit,
    onReset: () -> Unit,
    onDismiss: () -> Unit
) {
    val listState = rememberLazyListState()
    var lastMovedKey by remember { mutableStateOf<String?>(null) }
    // Lazy lists keep the first visible item anchored by key, so moving the top row down
    // would scroll the row that took its place out of view. Keep the row above visible.
    LaunchedEffect(order) {
        val key = lastMovedKey ?: return@LaunchedEffect
        val target = (order.indexOf(key) - 1).coerceAtLeast(0)
        if (target < listState.firstVisibleItemIndex) listState.scrollToItem(target)
    }
    OmniDialogShell(title = "Manage Home Rows", onDismiss = onDismiss) {
        LazyColumn(
            state = listState,
            modifier = Modifier
                .fillMaxWidth()
                .heightIn(max = (LocalConfiguration.current.screenHeightDp * 0.6f).dp),
            verticalArrangement = Arrangement.spacedBy(4.dp)
        ) {
            items(order, key = { it }) { key ->
                val index = order.indexOf(key)
                val isHidden = key in hidden
                Row(
                    verticalAlignment = Alignment.CenterVertically,
                    modifier = Modifier
                        .fillMaxWidth()
                        .clip(RoundedCornerShape(8.dp))
                        .background(Color.White.copy(alpha = 0.04f))
                        .padding(horizontal = 8.dp, vertical = 2.dp)
                ) {
                    Text(
                        text = titles[key] ?: key,
                        color = if (isHidden) Color.White.copy(alpha = 0.4f) else Color.White,
                        fontSize = 13.sp,
                        fontWeight = FontWeight.Medium,
                        maxLines = 1,
                        overflow = TextOverflow.Ellipsis,
                        modifier = Modifier.weight(1f)
                    )
                    OmniIconAction(Icons.Default.KeyboardArrowUp, "Move up", enabled = index > 0) {
                        lastMovedKey = key
                        onMove(key, -1)
                    }
                    OmniIconAction(Icons.Default.KeyboardArrowDown, "Move down", enabled = index < order.lastIndex) {
                        lastMovedKey = key
                        onMove(key, 1)
                    }
                    OmniIconAction(
                        if (isHidden) Icons.Default.VisibilityOff else Icons.Default.Visibility,
                        if (isHidden) "Show row" else "Hide row"
                    ) { onToggleHidden(key) }
                }
            }
        }
        Spacer(modifier = Modifier.padding(top = 6.dp))
        Row(modifier = Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.SpaceBetween) {
            DialogActionButton(text = "Reset", baseColor = Color(0xFFFF5252), onClick = onReset)
            DialogActionButton(text = "Done", baseColor = Color.Cyan, isFilled = true, onClick = onDismiss)
        }
    }
}

// ──────────────────────────────────────────────────────────────────────────────
// Small building blocks (match the existing Omni dialog look)
// ──────────────────────────────────────────────────────────────────────────────

@Composable
private fun OmniDialogShell(
    title: String,
    onDismiss: () -> Unit,
    content: @Composable () -> Unit
) {
    val screenWidth = LocalConfiguration.current.screenWidthDp
    val widthFraction = when {
        screenWidth >= 900 -> 0.4f
        screenWidth >= 600 -> 0.6f
        else -> 0.9f
    }
    Dialog(onDismissRequest = onDismiss, properties = DialogProperties(usePlatformDefaultWidth = false)) {
        Box(
            modifier = Modifier
                .fillMaxWidth(widthFraction)
                .wrapContentHeight()
                .clip(RoundedCornerShape(16.dp))
                .background(
                    Brush.verticalGradient(
                        listOf(Color(0xFF1B1D22).copy(alpha = 0.98f), Color(0xFF101216).copy(alpha = 0.98f))
                    )
                )
                .border(1.dp, Color.Cyan.copy(alpha = 0.25f), RoundedCornerShape(16.dp))
        ) {
            Column(
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(horizontal = 14.dp, vertical = 12.dp),
                verticalArrangement = Arrangement.spacedBy(6.dp)
            ) {
                Text(
                    text = title,
                    fontSize = 16.sp,
                    color = Color.Cyan,
                    fontWeight = FontWeight.Bold,
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis
                )
                content()
            }
        }
    }
}

@Composable
private fun OmniDialogOption(
    text: String,
    modifier: Modifier = Modifier,
    enabled: Boolean = true,
    onClick: () -> Unit
) {
    var isFocused by remember { mutableStateOf(false) }
    Surface(
        modifier = modifier
            .fillMaxWidth()
            .onFocusChanged { isFocused = it.isFocused }
            .clickable(enabled = enabled) { onClick() },
        shape = RoundedCornerShape(8.dp),
        color = if (isFocused) Color.Cyan.copy(alpha = 0.28f) else Color.White.copy(alpha = 0.04f),
        border = BorderStroke(
            if (isFocused) 2.dp else 0.5.dp,
            if (isFocused) Color.Cyan else Color.White.copy(alpha = 0.12f)
        )
    ) {
        Text(
            text = text,
            color = when {
                !enabled -> Color.White.copy(alpha = 0.3f)
                isFocused -> Color.Cyan
                else -> Color.White
            },
            fontSize = 13.sp,
            fontWeight = if (isFocused) FontWeight.Bold else FontWeight.Medium,
            modifier = Modifier.padding(horizontal = 12.dp, vertical = 10.dp)
        )
    }
}

@Composable
private fun OmniIconAction(
    icon: ImageVector,
    description: String,
    enabled: Boolean = true,
    onClick: () -> Unit
) {
    var isFocused by remember { mutableStateOf(false) }
    Box(
        contentAlignment = Alignment.Center,
        modifier = Modifier
            .padding(2.dp)
            .size(34.dp)
            .clip(RoundedCornerShape(6.dp))
            .onFocusChanged { isFocused = it.isFocused }
            .background(if (isFocused) Color.Cyan.copy(alpha = 0.28f) else Color.Transparent)
            .border(
                if (isFocused) 1.5.dp else 0.dp,
                if (isFocused) Color.Cyan else Color.Transparent,
                RoundedCornerShape(6.dp)
            )
            .clickable(enabled = enabled) { onClick() }
    ) {
        Icon(
            imageVector = icon,
            contentDescription = description,
            tint = when {
                !enabled -> Color.White.copy(alpha = 0.25f)
                isFocused -> Color.Cyan
                else -> Color.White.copy(alpha = 0.8f)
            },
            modifier = Modifier.size(20.dp)
        )
    }
}
