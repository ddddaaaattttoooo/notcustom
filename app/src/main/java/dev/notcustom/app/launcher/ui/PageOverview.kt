package dev.notcustom.app.launcher.ui

import androidx.activity.compose.BackHandler
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.gestures.detectTapGestures
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.BoxWithConstraints
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.aspectRatio
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.navigationBarsPadding
import androidx.compose.foundation.layout.offset
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.statusBarsPadding
import androidx.compose.foundation.lazy.grid.GridCells
import androidx.compose.foundation.lazy.grid.LazyVerticalGrid
import androidx.compose.foundation.lazy.grid.items
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.input.pointer.pointerInput
import androidx.compose.ui.unit.dp
import dev.notcustom.app.launcher.HOME_GRID_ROWS
import dev.notcustom.app.launcher.HOME_ROWS
import dev.notcustom.app.launcher.LauncherState
import dev.notcustom.app.launcher.LauncherViewModel
import dev.notcustom.app.launcher.MAX_HOME_PAGES
import dev.notcustom.app.ui.theme.Ink
import dev.notcustom.app.ui.theme.Line
import dev.notcustom.app.ui.theme.Muted
import dev.notcustom.app.ui.theme.NothingRed
import dev.notcustom.app.ui.theme.Paper

/** Every Home page as a small preview: tap to open, move left/right, delete, or add one. */
@Composable
fun PageOverview(state: LauncherState, viewModel: LauncherViewModel) {
    BackHandler(onBack = viewModel::closePages)
    val columns = state.config.columns
    val rows = HOME_GRID_ROWS
    val pageSize = columns * HOME_ROWS
    Box(
        Modifier
            .fillMaxSize()
            .background(Ink)
            .pointerInput(Unit) { detectTapGestures { } }
            .statusBarsPadding()
            .navigationBarsPadding()
            .padding(horizontal = 16.dp)
    ) {
        Column(Modifier.fillMaxSize()) {
            Row(Modifier.fillMaxWidth().padding(vertical = 12.dp), verticalAlignment = Alignment.CenterVertically) {
                Text("PAGES", style = MaterialTheme.typography.titleMedium, color = Paper, modifier = Modifier.weight(1f))
                TextButton(onClick = viewModel::closePages) { Text("DONE", style = MaterialTheme.typography.labelSmall) }
            }
            LazyVerticalGrid(
                columns = GridCells.Fixed(2),
                horizontalArrangement = Arrangement.spacedBy(14.dp),
                verticalArrangement = Arrangement.spacedBy(14.dp)
            ) {
                items((0 until state.pageCount).toList()) { page ->
                    Column {
                        BoxWithConstraints(
                            Modifier
                                .fillMaxWidth()
                                .aspectRatio(columns.toFloat() / rows * 1.15f)
                                .clip(RoundedCornerShape(18.dp))
                                .background(Color.White.copy(alpha = 0.06f))
                                .border(
                                    2.dp,
                                    if (page == state.currentPage) NothingRed else Line,
                                    RoundedCornerShape(18.dp)
                                )
                                .clickable {
                                    viewModel.setCurrentPage(page)
                                    viewModel.closePages()
                                }
                                .padding(8.dp)
                        ) {
                            val cellW = maxWidth / columns
                            val cellH = maxHeight / rows
                            state.widgets.filter { state.widgetPlacements[it]?.page == page }.forEach { id ->
                                val p = state.widgetPlacements[id] ?: return@forEach
                                val s = state.widgetSizes[id] ?: return@forEach
                                Box(
                                    Modifier
                                        .offset(cellW * p.column, cellH * p.row)
                                        .size(cellW * s.columns - 3.dp, cellH * s.rows - 3.dp)
                                        .clip(RoundedCornerShape(6.dp))
                                        .background(Color.White.copy(alpha = 0.16f))
                                )
                            }
                            state.pinPositions.forEach { (component, slot) ->
                                if (slot < 0 || slot / pageSize != page) return@forEach
                                val inPage = slot % pageSize
                                val app = viewModel.appFor(component) ?: return@forEach
                                Box(Modifier.offset(cellW * (inPage % columns), cellH * (inPage / columns))) {
                                    MiniPageIcon(app, minOf(cellW, cellH) * 0.7f, viewModel, state.iconPack.orEmpty() + "#" + state.iconRevision)
                                }
                            }
                        }
                        Row(Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.SpaceBetween) {
                            TextButton(enabled = page > 0, onClick = { viewModel.swapPages(page, page - 1) }) { Text("◀") }
                            TextButton(enabled = state.pageCount > 1, onClick = { viewModel.removePage(page) }) {
                                Text("DELETE", style = MaterialTheme.typography.labelSmall, color = NothingRed)
                            }
                            TextButton(enabled = page < state.pageCount - 1, onClick = { viewModel.swapPages(page, page + 1) }) { Text("▶") }
                        }
                    }
                }
                if (state.pageCount < MAX_HOME_PAGES) item {
                    Box(
                        Modifier
                            .fillMaxWidth()
                            .aspectRatio(columns.toFloat() / rows * 1.15f)
                            .clip(RoundedCornerShape(18.dp))
                            .border(1.dp, Line, RoundedCornerShape(18.dp))
                            .clickable { viewModel.addPage() },
                        contentAlignment = Alignment.Center
                    ) { Text("+ ADD PAGE", style = MaterialTheme.typography.labelSmall, color = Muted) }
                }
                item { Spacer(Modifier.height(24.dp)) }
            }
        }
    }
}

@Composable
private fun MiniPageIcon(
    app: dev.notcustom.app.launcher.LauncherApp,
    size: androidx.compose.ui.unit.Dp,
    viewModel: LauncherViewModel,
    iconKey: String
) {
    val icon = androidx.compose.runtime.produceState(viewModel.cachedIcon(app), app.key, iconKey) {
        value = viewModel.loadIcon(app)
    }.value
    AppIcon(icon, size.value.toInt().coerceAtLeast(8), false)
}
