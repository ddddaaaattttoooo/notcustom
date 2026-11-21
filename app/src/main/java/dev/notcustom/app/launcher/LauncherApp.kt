package dev.notcustom.app.launcher

import android.appwidget.AppWidgetProviderInfo
import android.content.ComponentName
import android.os.Process
import android.os.UserHandle
import androidx.compose.runtime.Immutable

@Immutable
data class LauncherApp(
    val component: ComponentName,
    val label: String,
    val packageName: String,
    val user: UserHandle = Process.myUserHandle(),
    val category: String = "Other",
    val system: Boolean = false,
    /** Set for a pinned deep shortcut placed on Home (e.g. Chrome "Add to Home screen"). */
    val shortcutId: String? = null,
    /** Set for a Home folder. */
    val folderId: String? = null,
    /** Folder contents, carried on the item so the folder icon redraws when they change. */
    val folderApps: List<ComponentName> = emptyList(),
    /** When the app was first installed, for the drawer's NEW mark. */
    val installedAt: Long = 0L
) {
    val key: String get() = "${component.flattenToString()}#${user.hashCode()}"
    val isApp: Boolean get() = shortcutId == null && folderId == null
}

/** Folder on Home or in the dock. [apps] are real app components, in display order. */
@Immutable
data class HomeFolder(val id: String, val name: String, val apps: List<ComponentName>)

// Shortcuts and folders occupy Home slots through synthetic components, so every slot,
// dock and drag path treats them like apps without a second placement model.
const val SHORTCUT_PACKAGE = "notcustom.shortcut"
const val FOLDER_PACKAGE = "notcustom.folder"

fun shortcutComponent(packageName: String, shortcutId: String) =
    ComponentName(SHORTCUT_PACKAGE, "$packageName/$shortcutId")

fun folderComponent(id: String) = ComponentName(FOLDER_PACKAGE, id)

val ComponentName.isFolder: Boolean get() = packageName == FOLDER_PACKAGE
val ComponentName.isShortcut: Boolean get() = packageName == SHORTCUT_PACKAGE

fun HomeFolder.toItem() = LauncherApp(
    component = folderComponent(id),
    label = name,
    packageName = FOLDER_PACKAGE,
    folderId = id,
    folderApps = apps
)

data class WidgetChoice(
    val info: AppWidgetProviderInfo,
    val appLabel: String,
    val label: String,
    val sizeLabel: String
)

@Immutable
data class WidgetSize(val columns: Int, val rows: Int)

@Immutable
data class WidgetPlacement(val column: Int, val row: Int, val page: Int = 0)

/** What a Home gesture does. */
enum class GestureAction(val label: String) {
    NOTIFICATIONS("NOTIFICATIONS"),
    APP_DRAWER("APP DRAWER"),
    SEARCH("SEARCH"),
    LOCK("LOCK SCREEN"),
    NONE("NOTHING")
}

enum class AtAGlanceStyle {
    CLOCK,
    BATTERY,
    NEXT_ALARM
}

@Immutable
data class LauncherConfig(
    val columns: Int = 4,
    val iconSize: Int = 56,
    val showLabels: Boolean = true,
    val showSearch: Boolean = true,
    val use24HourClock: Boolean = true,
    val atAGlanceStyle: AtAGlanceStyle = AtAGlanceStyle.CLOCK,
    val monochrome: Boolean = false,
    val themedIcons: Boolean = false,
    val showEvents: Boolean = false,
    val rows: Int = 6,
    val liveIcons: Boolean = true,
    val showDock: Boolean = true,
    val dockSlots: Int = 5,
    val swipeDownAction: GestureAction = GestureAction.NOTIFICATIONS,
    val doubleTapAction: GestureAction = GestureAction.LOCK
)

const val MIN_HOME_GRID_ROWS = 4
const val MAX_HOME_GRID_ROWS = 8
/** Slot stride per page; one more than the most visible rows. Changing it needs a slot migration (see migrateSlot). */
const val HOME_ROWS = 9 // MAX_HOME_GRID_ROWS + 1

/** Visible Home rows, from the user's ROWS setting. */
// shortcut: a global read by the grid code instead of threading rows through every call; set before each reload, which recomposes Home
@Volatile var homeGridRows = 6
val HOME_GRID_ROWS: Int get() = homeGridRows
/** Most dock slots any setting allows; saved dock positions run -1 down to -MAX_DOCK_ITEMS. */
const val MAX_DOCK_ITEMS = 6

/** Dock slots in use, from the DOCK SLOTS setting. */
// shortcut: a global like homeGridRows; set before each reload
@Volatile var dockSlots = 5
const val MAX_HOME_PAGES = 12

enum class DrawerMode {
    GRID,
    LIST,
    SMART
}

/** Home slot numbers before 0.4.3 used 5 rows per page; this moves a saved slot to the current stride. */
fun migrateSlot(slot: Int, columns: Int, oldRows: Int = 5, newRows: Int = HOME_ROWS): Int {
    if (slot < 0) return slot // dock
    val page = slot / (columns * oldRows)
    return page * columns * newRows + slot % (columns * oldRows)
}

const val MAX_SUGGESTIONS = 6

/** Big folders sit on the widget layer with ids from here up (Nothing cards use 1_000_000_000 until this). */
const val BIG_FOLDER_BASE = 2_000_000_000
fun isBigFolder(id: Int) = id >= BIG_FOLDER_BASE

/** The slot an item lands on when pages [a] and [b] trade places (dock slots and other pages stay). */
fun swapPageSlot(slot: Int, a: Int, b: Int, pageSize: Int): Int {
    if (slot < 0) return slot
    return when (slot / pageSize) {
        a -> b * pageSize + slot % pageSize
        b -> a * pageSize + slot % pageSize
        else -> slot
    }
}
