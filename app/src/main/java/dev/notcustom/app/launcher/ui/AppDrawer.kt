package dev.notcustom.app.launcher.ui

import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.ui.focus.focusRequester
import androidx.compose.ui.text.TextRange
import androidx.compose.ui.text.input.TextFieldValue
import androidx.compose.ui.layout.onSizeChanged
import kotlinx.coroutines.launch
import androidx.compose.runtime.rememberCoroutineScope
import android.graphics.Rect
import android.os.SystemClock
import androidx.activity.compose.BackHandler
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.gestures.detectDragGesturesAfterLongPress
import androidx.compose.foundation.gestures.detectTapGestures
import androidx.compose.foundation.gestures.detectVerticalDragGestures
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.navigationBarsPadding
import androidx.compose.foundation.layout.offset
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.statusBarsPadding
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items as listItems
import androidx.compose.foundation.lazy.rememberLazyListState
import androidx.compose.foundation.lazy.grid.GridCells
import androidx.compose.foundation.lazy.grid.LazyVerticalGrid
import androidx.compose.foundation.lazy.grid.items as gridItems
import androidx.compose.foundation.lazy.grid.rememberLazyGridState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.text.BasicTextField
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableFloatStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.produceState
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberUpdatedState
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.ImageBitmap
import androidx.compose.ui.graphics.SolidColor
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.ui.input.nestedscroll.NestedScrollConnection
import androidx.compose.ui.input.nestedscroll.NestedScrollSource
import androidx.compose.ui.input.nestedscroll.nestedScroll
import androidx.compose.ui.input.pointer.pointerInput
import androidx.compose.ui.layout.boundsInRoot
import androidx.compose.ui.layout.onGloballyPositioned
import androidx.compose.ui.platform.LocalDensity
import androidx.compose.ui.text.TextStyle
import androidx.compose.ui.text.font.FontFamily
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.compose.ui.zIndex
import dev.notcustom.app.launcher.DrawerMode
import dev.notcustom.app.launcher.LauncherApp
import dev.notcustom.app.launcher.LauncherState
import dev.notcustom.app.launcher.LauncherViewModel
import dev.notcustom.app.ui.theme.Line
import dev.notcustom.app.ui.theme.Muted
import dev.notcustom.app.ui.theme.NothingRed
import dev.notcustom.app.ui.theme.Paper
import dev.notcustom.app.ui.theme.Surface0
import kotlin.math.roundToInt

@Composable
fun AppDrawer(
    apps: List<LauncherApp>,
    state: LauncherState,
    viewModel: LauncherViewModel,
    dragActive: Boolean = false,
    onAppDragStart: ((LauncherApp, Rect) -> Unit)? = null,
    onAppDrag: ((Offset) -> Unit)? = null,
    onAppDragEnd: (() -> Unit)? = null,
    onAppDragCancel: (() -> Unit)? = null,
    /** Total px pulled down to close (the drawer follows it); then the release velocity in px/s. */
    onClosePull: (Float) -> Unit = {},
    onCloseRelease: (Float) -> Unit = {}
) {
    val filtered = remember(apps, state.search) {
        if (state.search.isBlank()) {
            apps
        } else {
            apps.filter { it.label.contains(state.search, ignoreCase = true) }
        }
    }
    var openFolder by remember { mutableStateOf<String?>(null) }
    val context = androidx.compose.ui.platform.LocalContext.current
    LaunchedEffect(state.drawerOpen) { if (!state.drawerOpen) openFolder = null }
    BackHandler(enabled = openFolder != null) { openFolder = null }
    val gridState = rememberLazyGridState()
    val scope = rememberCoroutineScope()
    val listState = rememberLazyListState()
    val dismissThreshold = with(LocalDensity.current) { 72.dp.toPx() }
    var dismissDrag by remember { mutableFloatStateOf(0f) }
    val currentClosePull by rememberUpdatedState(onClosePull)
    val currentCloseRelease by rememberUpdatedState(onCloseRelease)
    val pullDownToExit = remember(gridState, listState, state.drawerMode) {
        object : NestedScrollConnection {
            override fun onPreScroll(available: Offset, source: NestedScrollSource): Offset {
                if (source != NestedScrollSource.Drag) return Offset.Zero
                // Already pulling: follow the finger both ways until it lets go.
                if (dismissDrag > 0f) {
                    dismissDrag = (dismissDrag + available.y).coerceAtLeast(0f)
                    currentClosePull(dismissDrag)
                    return Offset(0f, available.y)
                }
                val atTop = if (state.drawerMode == DrawerMode.LIST) {
                    listState.firstVisibleItemIndex == 0 && listState.firstVisibleItemScrollOffset == 0
                } else {
                    gridState.firstVisibleItemIndex == 0 && gridState.firstVisibleItemScrollOffset == 0
                }
                if (atTop && available.y > 0f) {
                    dismissDrag = available.y
                    currentClosePull(dismissDrag)
                    return Offset(0f, available.y)
                }
                return Offset.Zero
            }

            override suspend fun onPreFling(available: androidx.compose.ui.unit.Velocity): androidx.compose.ui.unit.Velocity {
                if (dismissDrag <= 0f) return androidx.compose.ui.unit.Velocity.Zero
                dismissDrag = 0f
                currentCloseRelease(available.y)
                return available
            }
        }
    }

    Surface(
        color = Color(0xFF0A0A0B),
        modifier = Modifier
            .fillMaxSize()
            .graphicsLayer { alpha = if (dragActive) 0f else 1f }
    ) {
        Box(Modifier.fillMaxSize()) {
            Column(
                Modifier
                    .fillMaxSize()
                    .statusBarsPadding()
                    .navigationBarsPadding()
                    .padding(horizontal = 18.dp)
            ) {
                Box(
                    Modifier
                        .fillMaxWidth()
                        .pointerInput(Unit) {
                            var headerPull = 0f
                            detectVerticalDragGestures(
                                onDragStart = { headerPull = 0f },
                                onDragEnd = { currentCloseRelease(0f) },
                                onDragCancel = { currentCloseRelease(0f) },
                                onVerticalDrag = { _, dragAmount ->
                                    headerPull = (headerPull + dragAmount).coerceAtLeast(0f)
                                    currentClosePull(headerPull)
                                }
                            )
                        }
                ) {
                    Column {
                        Spacer(Modifier.height(12.dp))
                        Row(verticalAlignment = Alignment.CenterVertically) {
                            SearchField(
                                state.search,
                                viewModel::setSearch,
                                focusRequest = state.focusSearch,
                                onSearch = {
                                    // Enter opens the only matching app, otherwise searches the web.
                                    val only = filtered.singleOrNull()
                                    if (only != null) viewModel.launch(only) else webSearch(context, state.search.trim())
                                },
                                modifier = Modifier.weight(1f)
                            )
                            Spacer(Modifier.width(8.dp))
                            TextButton(onClick = viewModel::closeDrawer) {
                                Text(
                                    "CLOSE",
                                    style = MaterialTheme.typography.labelSmall,
                                    color = Muted
                                )
                            }
                            TextButton(onClick = {
                                viewModel.closeDrawer()
                                viewModel.openSettings()
                            }) {
                                Text(
                                    "SETTINGS",
                                    style = MaterialTheme.typography.labelSmall,
                                    color = Muted
                                )
                            }
                        }
                        Spacer(Modifier.height(2.dp))
                        Row(horizontalArrangement = Arrangement.spacedBy(7.dp)) {
                            DrawerMode.entries.forEach { mode ->
                                ModeChip(
                                    mode,
                                    state.drawerMode == mode,
                                    Modifier.weight(1f)
                                ) { viewModel.setDrawerMode(mode) }
                            }
                        }
                        Spacer(Modifier.height(6.dp))
                        val suggested = state.suggested.take(state.config.columns)
                        if (state.search.isBlank() && suggested.isNotEmpty()) {
                            Text("SUGGESTED", style = MaterialTheme.typography.labelSmall, color = Muted)
                            Spacer(Modifier.height(6.dp))
                            Row(Modifier.fillMaxWidth()) {
                                suggested.forEach { app ->
                                    AppCell(
                                        app,
                                        state.config,
                                        viewModel,
                                        modifier = Modifier.weight(1f),
                                        showLabel = state.config.showLabels,
                                        fromHome = false,
                                        dragEnabled = true,
                                        iconPackKey = state.iconPack,
                                        onDragStart = { bounds ->
                                            bounds?.let { onAppDragStart?.invoke(app, it) }
                                        },
                                        onDrag = { onAppDrag?.invoke(it) },
                                        onDragEnd = { onAppDragEnd?.invoke() },
                                        onDragCancel = { onAppDragCancel?.invoke() }
                                    )
                                }
                                repeat(state.config.columns - suggested.size) { Spacer(Modifier.weight(1f)) }
                            }
                        } else if (state.search.isBlank()) Text(
                            "Long-press and drag onto Home. Long-press without moving for options.",
                            style = MaterialTheme.typography.labelSmall,
                            color = Muted
                        )
                        Spacer(Modifier.height(10.dp))
                    }
                }
                if (state.search.isNotBlank()) SearchExtras(state.search)
                if (filtered.isEmpty()) {
                    var emptyPull by remember { mutableFloatStateOf(0f) }
                    Box(
                        Modifier
                            .weight(1f)
                            .fillMaxWidth()
                            .pointerInput(Unit) {
                                detectVerticalDragGestures(
                                    onDragStart = { emptyPull = 0f },
                                    onDragEnd = { currentCloseRelease(0f) },
                                    onDragCancel = { currentCloseRelease(0f) },
                                    onVerticalDrag = { _, dragAmount ->
                                        emptyPull = (emptyPull + dragAmount).coerceAtLeast(0f)
                                        currentClosePull(emptyPull)
                                    }
                                )
                            },
                        contentAlignment = Alignment.Center
                    ) {
                        Text(
                            "No apps found",
                            style = MaterialTheme.typography.bodySmall,
                            color = Muted,
                            textAlign = TextAlign.Center
                        )
                    }
                } else {
                    when (state.drawerMode) {
                        DrawerMode.LIST -> Box(Modifier.weight(1f)) { LazyColumn(
                            modifier = Modifier.fillMaxSize().nestedScroll(pullDownToExit),
                            state = listState,
                            contentPadding = PaddingValues(bottom = 16.dp),
                            verticalArrangement = Arrangement.spacedBy(6.dp)
                        ) {
                            listItems(filtered, key = { it.key }, contentType = { "app" }) { app ->
                                DrawerListRow(
                                    app = app,
                                    viewModel = viewModel,
                                    iconPackKey = state.iconPack,
                                    onDragStart = { a, bounds -> onAppDragStart?.invoke(a, bounds) },
                                    onDrag = { onAppDrag?.invoke(it) },
                                    onDragEnd = { onAppDragEnd?.invoke() },
                                    onDragCancel = { onAppDragCancel?.invoke() }
                                )
                            }
                        }
                            if (state.search.isBlank()) AlphabetStrip(filtered, Modifier.align(Alignment.CenterEnd)) { scope.launch { listState.scrollToItem(it) } }
                        }

                        DrawerMode.GRID -> Box(Modifier.weight(1f)) { LazyVerticalGrid(
                            columns = GridCells.Fixed(state.config.columns),
                            modifier = Modifier.fillMaxSize().nestedScroll(pullDownToExit),
                            state = gridState,
                            horizontalArrangement = Arrangement.spacedBy(4.dp),
                            verticalArrangement = Arrangement.spacedBy(10.dp),
                            contentPadding = PaddingValues(bottom = 16.dp)
                        ) {
                            gridItems(filtered, key = { it.key }, contentType = { "app" }) { app ->
                                AppCell(
                                    app,
                                    state.config,
                                    viewModel,
                                    showLabel = state.config.showLabels,
                                    fromHome = false,
                                    dragEnabled = true,
                                    iconPackKey = state.iconPack,
                                    isNew = app.key in state.newApps,
                                    onDragStart = { bounds ->
                                        bounds?.let { onAppDragStart?.invoke(app, it) }
                                    },
                                    onDrag = { onAppDrag?.invoke(it) },
                                    onDragEnd = { onAppDragEnd?.invoke() },
                                    onDragCancel = { onAppDragCancel?.invoke() }
                                )
                            }
                        }
                            if (state.search.isBlank()) AlphabetStrip(filtered, Modifier.align(Alignment.CenterEnd)) { scope.launch { gridState.scrollToItem(it) } }
                        }

                        DrawerMode.SMART -> {
                            if (state.search.isNotBlank()) {
                                LazyVerticalGrid(
                                    columns = GridCells.Fixed(2),
                                    modifier = Modifier.weight(1f).nestedScroll(pullDownToExit),
                                    state = gridState,
                                    horizontalArrangement = Arrangement.spacedBy(8.dp),
                                    verticalArrangement = Arrangement.spacedBy(8.dp),
                                    contentPadding = PaddingValues(bottom = 16.dp)
                                ) {
                                    gridItems(filtered, key = { it.key }, contentType = { "app" }) { app ->
                                        AppCell(
                                            app,
                                            state.config,
                                            viewModel,
                                            showLabel = true,
                                            fromHome = false,
                                            dragEnabled = true,
                                            iconPackKey = state.iconPack,
                                            onDragStart = { bounds ->
                                                bounds?.let { onAppDragStart?.invoke(app, it) }
                                            },
                                            onDrag = { onAppDrag?.invoke(it) },
                                            onDragEnd = { onAppDragEnd?.invoke() },
                                            onDragCancel = { onAppDragCancel?.invoke() }
                                        )
                                    }
                                }
                            } else {
                                val groups = remember(filtered) { smartGroups(filtered) }
                                LazyVerticalGrid(
                                    columns = GridCells.Fixed(2),
                                    modifier = Modifier.weight(1f).nestedScroll(pullDownToExit),
                                    state = gridState,
                                    horizontalArrangement = Arrangement.spacedBy(10.dp),
                                    verticalArrangement = Arrangement.spacedBy(10.dp),
                                    contentPadding = PaddingValues(bottom = 16.dp)
                                ) {
                                    groups.forEach { (category, group) ->
                                        item(key = "smart-$category", contentType = "smart") {
                                            SmartCategoryCard(
                                                category = category,
                                                apps = group,
                                                state = state,
                                                viewModel = viewModel,
                                                onOpenFolder = { openFolder = category },
                                                onAppDragStart = onAppDragStart,
                                                onAppDrag = onAppDrag,
                                                onAppDragEnd = onAppDragEnd,
                                                onAppDragCancel = onAppDragCancel
                                            )
                                        }
                                    }
                                }
                            }
                        }
                    }
                }
            }

            openFolder?.let { folder ->
                val group = remember(filtered, folder) {
                    smartGroups(filtered).firstOrNull { it.first == folder }?.second.orEmpty()
                }
                Box(
                    Modifier
                        .fillMaxSize()
                        .background(Color(0xFA0A0A0B))
                        .pointerInput(folder) {
                            detectTapGestures { openFolder = null }
                        }
                        .statusBarsPadding()
                        .navigationBarsPadding()
                        .padding(horizontal = 18.dp)
                ) {
                    Column(Modifier.fillMaxSize()) {
                        Spacer(Modifier.height(12.dp))
                        Row(verticalAlignment = Alignment.CenterVertically) {
                            Text(
                                folder.uppercase(),
                                style = MaterialTheme.typography.titleMedium,
                                color = Paper,
                                modifier = Modifier.weight(1f)
                            )
                            Text(
                                "${group.size} APPS",
                                style = MaterialTheme.typography.labelSmall,
                                color = Muted
                            )
                            Spacer(Modifier.width(10.dp))
                            TextButton(onClick = { openFolder = null }) {
                                Text("CLOSE", style = MaterialTheme.typography.labelSmall, color = Muted)
                            }
                        }
                        Spacer(Modifier.height(8.dp))
                        LazyVerticalGrid(
                            columns = GridCells.Fixed(state.config.columns),
                            modifier = Modifier.weight(1f),
                            horizontalArrangement = Arrangement.spacedBy(4.dp),
                            verticalArrangement = Arrangement.spacedBy(10.dp),
                            contentPadding = PaddingValues(bottom = 16.dp)
                        ) {
                            gridItems(group, key = { it.key }, contentType = { "app" }) { app ->
                                AppCell(
                                    app,
                                    state.config,
                                    viewModel,
                                    showLabel = state.config.showLabels,
                                    fromHome = false,
                                    dragEnabled = true,
                                    iconPackKey = state.iconPack,
                                    onDragStart = { bounds ->
                                        bounds?.let { onAppDragStart?.invoke(app, it) }
                                    },
                                    onDrag = { onAppDrag?.invoke(it) },
                                    onDragEnd = { onAppDragEnd?.invoke() },
                                    onDragCancel = { onAppDragCancel?.invoke() }
                                )
                            }
                        }
                    }
                }
            }
        }
    }
}

@Composable
private fun ModeChip(
    mode: DrawerMode,
    selected: Boolean,
    modifier: Modifier = Modifier,
    onClick: () -> Unit
) {
    Surface(
        onClick = onClick,
        modifier = modifier,
        color = if (selected) Color.White.copy(alpha = 0.14f) else Color.Transparent,
        shape = CircleShape,
        border = BorderStroke(1.dp, if (selected) NothingRed else Line)
    ) {
        Text(
            when (mode) {
                DrawerMode.GRID -> "GRID"
                DrawerMode.LIST -> "LIST"
                DrawerMode.SMART -> "SMART"
            },
            style = MaterialTheme.typography.labelSmall,
            color = if (selected) Paper else Muted,
            textAlign = TextAlign.Center,
            modifier = Modifier.padding(vertical = 8.dp, horizontal = 4.dp)
        )
    }
}

@Composable
private fun DrawerListRow(
    app: LauncherApp,
    viewModel: LauncherViewModel,
    iconPackKey: String?,
    onDragStart: (LauncherApp, Rect) -> Unit,
    onDrag: (Offset) -> Unit,
    onDragEnd: () -> Unit,
    onDragCancel: () -> Unit
) {
    val icon by produceState<ImageBitmap?>(initialValue = viewModel.cachedIcon(app), app.key, iconPackKey) {
        value = viewModel.loadIcon(app)
    }
    var bounds by remember(app.key) { mutableStateOf(Rect()) }
    var coords by remember(app.key) { mutableStateOf<androidx.compose.ui.layout.LayoutCoordinates?>(null) }
    var suppressClickUntil by remember(app.key) { mutableStateOf(0L) }
    val currentStart by rememberUpdatedState(onDragStart)
    val currentDrag by rememberUpdatedState(onDrag)
    val currentEnd by rememberUpdatedState(onDragEnd)
    val currentCancel by rememberUpdatedState(onDragCancel)
    Row(
        Modifier
            .fillMaxWidth()
            .onGloballyPositioned { coordinates ->
                coords = coordinates
                val b = coordinates.boundsInRoot()
                bounds = Rect(
                    b.left.roundToInt(),
                    b.top.roundToInt(),
                    b.right.roundToInt(),
                    b.bottom.roundToInt()
                )
            }
            .clip(RoundedCornerShape(16.dp))
            .background(Surface0.copy(alpha = 0.78f))
            .pointerInput(app.key) {
                detectDragGesturesAfterLongPress(
                    onDragStart = { start ->
                        suppressClickUntil = SystemClock.uptimeMillis() + 800
                        // Icon-sized ghost centred under the finger, not the whole row.
                        val row = coords?.takeIf { it.isAttached }?.boundsInRoot()
                        val side = bounds.height()
                        val x = (row?.left?.roundToInt() ?: bounds.left) + start.x.roundToInt()
                        val y = (row?.top?.roundToInt() ?: bounds.top) + start.y.roundToInt()
                        currentStart(app, Rect(x - side / 2, y - side / 2, x + side / 2, y + side / 2))
                    },
                    onDragEnd = {
                        suppressClickUntil = SystemClock.uptimeMillis() + 800
                        currentEnd()
                    },
                    onDragCancel = {
                        suppressClickUntil = SystemClock.uptimeMillis() + 800
                        currentCancel()
                    },
                    onDrag = { change, amount ->
                        change.consume()
                        currentDrag(amount)
                    }
                )
            }
            .clickable {
                if (SystemClock.uptimeMillis() >= suppressClickUntil) {
                    viewModel.launch(app, fromHome = false)
                }
            }
            .padding(horizontal = 13.dp, vertical = 9.dp),
        verticalAlignment = Alignment.CenterVertically
    ) {
        AppIconOrLive(app, icon, 42, false, viewModel)
        Spacer(Modifier.width(14.dp))
        Column(Modifier.weight(1f)) {
            Text(app.label, style = MaterialTheme.typography.bodyMedium, color = Paper)
            Text(
                app.packageName,
                style = MaterialTheme.typography.labelSmall,
                color = Muted,
                maxLines = 1,
                overflow = TextOverflow.Ellipsis
            )
        }
        DotGlyph(Modifier.size(12.dp), tint = Muted, center = NothingRed)
    }
}

@Composable
private fun SmartCategoryCard(
    category: String,
    apps: List<LauncherApp>,
    state: LauncherState,
    viewModel: LauncherViewModel,
    onOpenFolder: () -> Unit,
    onAppDragStart: ((LauncherApp, Rect) -> Unit)?,
    onAppDrag: ((Offset) -> Unit)?,
    onAppDragEnd: (() -> Unit)?,
    onAppDragCancel: (() -> Unit)?
) {
    val miniConfig = remember(state.config) {
        state.config.copy(iconSize = 38, showLabels = false)
    }
    Surface(
        color = Surface0.copy(alpha = 0.86f),
        shape = RoundedCornerShape(22.dp),
        border = BorderStroke(1.dp, Color.White.copy(alpha = 0.08f)),
        modifier = Modifier.fillMaxWidth()
    ) {
        Column(Modifier.padding(12.dp)) {
            Row(verticalAlignment = Alignment.CenterVertically) {
                Text(
                    category.uppercase(),
                    style = MaterialTheme.typography.labelMedium,
                    color = Paper,
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis,
                    modifier = Modifier.weight(1f)
                )
                Text(
                    apps.size.toString(),
                    style = MaterialTheme.typography.labelSmall,
                    color = NothingRed
                )
            }
            Spacer(Modifier.height(8.dp))
            Column(verticalArrangement = Arrangement.spacedBy(2.dp)) {
                repeat(2) { row ->
                    Row(
                        horizontalArrangement = Arrangement.spacedBy(4.dp),
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        repeat(2) { column ->
                            val index = row * 2 + column
                            val app = apps.getOrNull(index)
                            // Up to four apps launch directly; with more, the fourth slot opens the rest.
                            val overflow = apps.size > 4 && index == 3
                            if (app == null) {
                                Spacer(Modifier.weight(1f).height(50.dp))
                            } else if (!overflow) {
                                AppCell(
                                    app = app,
                                    config = miniConfig,
                                    viewModel = viewModel,
                                    modifier = Modifier.weight(1f),
                                    showLabel = false,
                                    fromHome = false,
                                    dragEnabled = true,
                                    iconPackKey = state.iconPack,
                                    onDragStart = { bounds ->
                                        bounds?.let { onAppDragStart?.invoke(app, it) }
                                    },
                                    onDrag = { onAppDrag?.invoke(it) },
                                    onDragEnd = { onAppDragEnd?.invoke() },
                                    onDragCancel = { onAppDragCancel?.invoke() }
                                )
                            } else {
                                FolderTile(
                                    apps = apps,
                                    viewModel = viewModel,
                                    iconPackKey = state.iconPack,
                                    modifier = Modifier.weight(1f),
                                    onClick = onOpenFolder
                                )
                            }
                        }
                    }
                }
            }
        }
    }
}

@Composable
private fun FolderTile(
    apps: List<LauncherApp>,
    viewModel: LauncherViewModel,
    iconPackKey: String?,
    modifier: Modifier = Modifier,
    onClick: () -> Unit
) {
    val hidden = (apps.size - 3).coerceAtLeast(0)
    Column(
        modifier
            .height(50.dp)
            .clip(RoundedCornerShape(14.dp))
            .background(Color.White.copy(alpha = 0.06f))
            .clickable(onClick = onClick),
        verticalArrangement = Arrangement.Center,
        horizontalAlignment = Alignment.CenterHorizontally
    ) {
        Box(Modifier.size(26.dp)) {
            apps.take(3).forEachIndexed { index, app ->
                MiniAppIcon(
                    app = app,
                    viewModel = viewModel,
                    iconPackKey = iconPackKey,
                    modifier = Modifier
                        .offset(x = (index * 6).dp, y = (index * 2).dp)
                        .size(22.dp)
                        .zIndex((3 - index).toFloat())
                )
            }
        }
        Spacer(Modifier.height(2.dp))
        Text(
            if (hidden > 0) "+$hidden" else "ALL",
            style = MaterialTheme.typography.labelSmall,
            color = if (hidden > 0) NothingRed else Muted,
            maxLines = 1
        )
    }
}

@Composable
private fun MiniAppIcon(
    app: LauncherApp,
    viewModel: LauncherViewModel,
    iconPackKey: String?,
    modifier: Modifier = Modifier
) {
    val icon by produceState<ImageBitmap?>(initialValue = viewModel.cachedIcon(app), app.key, iconPackKey) {
        value = viewModel.loadIcon(app)
    }
    AppIcon(icon, 22, false, modifier)
}

private val SMART_ORDER = listOf(
    "Communication", "Social", "Entertainment", "Games", "Tools", "Productivity",
    "Finance", "Photography", "Shopping", "Travel", "System", "Other"
)

private fun smartGroups(apps: List<LauncherApp>): List<Pair<String, List<LauncherApp>>> =
    apps.groupBy { it.category }
        .toList()
        .sortedBy { (category, _) ->
            SMART_ORDER.indexOf(category).let { if (it < 0) SMART_ORDER.size else it }
        }

@Composable
private fun SearchField(
    value: String,
    onChange: (String) -> Unit,
    onSearch: () -> Unit,
    focusRequest: Int = 0,
    modifier: Modifier = Modifier
) {
    val focus = remember { androidx.compose.ui.focus.FocusRequester() }
    LaunchedEffect(focusRequest) { if (focusRequest > 0) runCatching { focus.requestFocus() } }
    // Text set from outside (a key typed on Home) puts the cursor at the end, so the next key follows it.
    var field by remember { mutableStateOf(TextFieldValue(value, TextRange(value.length))) }
    if (field.text != value) field = TextFieldValue(value, TextRange(value.length))
    BasicTextField(
        value = field,
        onValueChange = { field = it; if (it.text != value) onChange(it.text) },
        singleLine = true,
        keyboardOptions = androidx.compose.foundation.text.KeyboardOptions(
            imeAction = androidx.compose.ui.text.input.ImeAction.Search
        ),
        keyboardActions = androidx.compose.foundation.text.KeyboardActions(
            onSearch = { if (value.isNotBlank()) onSearch() }
        ),
        cursorBrush = SolidColor(Paper),
        textStyle = TextStyle(
            color = Paper,
            fontSize = 15.sp,
            fontFamily = FontFamily.Monospace
        ),
        modifier = modifier.focusRequester(focus),
        decorationBox = { innerTextField ->
            Row(
                Modifier
                    .fillMaxWidth()
                    .background(Color.White.copy(alpha = 0.08f), CircleShape)
                    .border(1.dp, Color.White.copy(alpha = 0.14f), CircleShape)
                    .padding(horizontal = 16.dp, vertical = 12.dp),
                verticalAlignment = Alignment.CenterVertically
            ) {
                DotGlyph(
                    Modifier.size(14.dp),
                    tint = Color.White.copy(alpha = 0.7f),
                    center = Color.White.copy(alpha = 0.7f)
                )
                Spacer(Modifier.width(10.dp))
                Box(Modifier.weight(1f)) {
                    if (value.isEmpty()) {
                        Text(
                            "Search apps, settings and web",
                            style = MaterialTheme.typography.bodySmall,
                            color = Color.White.copy(alpha = 0.45f)
                        )
                    }
                    innerTextField()
                }
            }
        }
    )
}

/** A-Z strip on the drawer's edge: touch or slide over a letter to jump to the first app starting with it. */
@Composable
private fun AlphabetStrip(apps: List<LauncherApp>, modifier: Modifier = Modifier, onJump: (Int) -> Unit) {
    val letters = remember(apps) {
        apps.mapIndexedNotNull { i, app ->
            app.label.firstOrNull()?.uppercaseChar()?.let { c -> (if (c.isLetter()) c else '#') to i }
        }.distinctBy { it.first }
    }
    if (letters.size < 2) return
    var active by remember { mutableStateOf<Char?>(null) }
    var height by remember { mutableIntStateOf(1) }
    fun pick(y: Float) {
        val i = (y / height * letters.size).toInt().coerceIn(0, letters.lastIndex)
        if (letters[i].first != active) {
            active = letters[i].first
            onJump(letters[i].second)
        }
    }
    Column(
        modifier
            .width(22.dp)
            .onSizeChanged { height = it.height.coerceAtLeast(1) }
            .pointerInput(letters) {
                detectVerticalDragGestures(
                    onDragStart = { pick(it.y) },
                    onDragEnd = { active = null },
                    onDragCancel = { active = null }
                ) { change, _ -> pick(change.position.y) }
            }
            .pointerInput(letters) { detectTapGestures(onPress = { pick(it.y); tryAwaitRelease(); active = null }) },
        horizontalAlignment = Alignment.CenterHorizontally
    ) {
        letters.forEach { (c, _) ->
            Text(
                c.toString(),
                style = MaterialTheme.typography.labelSmall,
                color = if (c == active) NothingRed else Muted,
                modifier = Modifier.padding(vertical = 1.dp)
            )
        }
    }
}
