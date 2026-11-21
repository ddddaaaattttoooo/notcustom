## NotCustom 0.4.8-beta

- Long-pressing a big folder opens its folder menu again: OPEN FOLDER, RESIZE and HOME SETTINGS. Long-press and drag still moves it
- Removed the old corner resize button; widgets now resize with the four side handles

## NotCustom 0.4.7-beta

- MAKE BIG FOLDER now says "Big folder made" instead of "Widget added to page 1"
- Typing on a hardware keyboard while a folder is open on Home now closes the folder before opening search
- Narrow widgets (1 column wide or 1 row tall) no longer show an edge resize handle hidden under the corner handle

## NotCustom 0.4.6-beta

- Widgets can be resized from all four sides: long-press a widget and drag any red handle (the corner handle still works too)
- Apps dragged out of the app drawer now sit under your finger from the moment you pick them up
- Apps in the drawer's SUGGESTED row can be dragged onto Home too
- MAKE BIG FOLDER now grows the folder from where it already is instead of moving it to the first free space
- Fixed the on-screen keyboard staying open on Home on phones with a hardware keyboard

## NotCustom 0.4.5-beta

- Phones with a hardware keyboard (like the Unihertz Titan) and external USB or Bluetooth keyboards: typing on Home now opens search instantly with what you typed (thanks to viperxxm103 for reporting and testing)
- The About page no longer mentions Nothing Launcher

## NotCustom 0.4.4-beta

- Fixed the app name under the bottom row of Home icons being cut off when using 6 or more rows; rows now sit slightly closer together so every label fits
- Icons settings: the themed icons description now sits under THEMED ICONS, and LIVE ICONS has its own line explaining what it does
- New screenshots on the project page

## NotCustom 0.4.3-beta

**Home screen**
- New six-row grid with square cells; choose 4 to 8 rows in Settings > Home screen > ROWS (a 2x2 music widget can now be square)
- Big folders: long-press a folder and pick MAKE BIG FOLDER. It becomes a 2x2 block on Home; tap an app inside to open it, tap the folder name or +N to see all of them
- Page overview: pinch in on Home, or long-press > PAGES, to see every page; tap one to open it, move pages left or right, delete or add pages
- Dock options: turn the dock off, or pick 3 to 6 dock slots; apps that no longer fit move to Home
- Gestures: choose what SWIPE DOWN and DOUBLE-TAP on Home do (notifications, app drawer, search, lock screen or nothing)
- Fixed Home getting stuck halfway between two pages after pressing Home
- A two-finger pinch no longer also triggers the swipe-down gesture
- The Home menu closes after ADD PAGE, and empty pages no longer mention the removed - / + buttons

**App drawer**
- The drawer follows your finger when you swipe up to open it or down to close it, with its top edge under your finger, and fades in as it rises
- SUGGESTED row with the apps you open most
- A-Z fast scroll on the side of the drawer
- A red dot marks newly installed apps
- Fixed the drawer sometimes staying half open after a cancelled swipe

**Icons**
- Themed icons now work for every app; apps without their own themed icon get a generated one
- Live icons: Calendar shows today's date and Clock shows the current time (on Home, in the drawer and in folders)
- Rename apps, and set your own icon from a photo (app menu > RENAME, CHANGE ICON, RESET ICON); custom icons are cropped to fit instead of stretched

**Smoother**
- Fast opening and closing of apps is smoother: NotCustom does less work every time you go back to Home

## NotCustom 0.4.2-beta

**Nothing widgets** (Nothing phones only)
- ADD WIDGET has a new NOTHING section with Nothing's own widgets from the Nothing apps on your phone: music player, weather, clocks, battery, photos, quick settings, Playground and more
- They run Nothing's real widget, so they look and animate like on the Nothing Launcher
- Swipe the music widget left or right to change songs; Home page swiping pauses while your finger is on a Nothing widget
- Searching the widget picker also finds Nothing widgets
- Nothing widgets can be long-pressed, moved and removed like other widgets; a widget that is still loading shows a dark placeholder instead of an empty space
- If a Nothing widget ever crashes, Nothing widgets pause instead of breaking Home; turn them back on in Settings > Widgets > RESUME NOTHING WIDGETS
- NotCustom only connects to Nothing's preinstalled widget service and only runs widget code from Nothing's own apps

## NotCustom 0.4.1-beta

- About now spells the developer's name correctly: ddddaaaattttoooo
- The widget picker now also lists widgets from apps that have no app icon, which Android was hiding from NotCustom

## NotCustom 0.4.0-beta

**New settings**
- Home Settings is now a full-screen menu with one page per topic: Home screen, Icons, At a Glance, App drawer, Widgets, Gestures & access, Backup & reset and About
- The update checker sits at the top of Settings
- System tweaks open from the bottom of Settings; NotCustom's own icon no longer shows in the drawer, on Home or in search

**Home and drawer**
- Back up your layout to a file and restore it later or on a new phone (pages, dock, folders, hidden apps and settings; widgets need adding again)
- Your next calendar event in the coming 24 hours shows under the date (optional, asks for calendar access, read on the phone only); tap it to open your calendar
- Themed icons: apps that support Android 13 themed icons get a light-on-dark icon
- Search now also finds Android settings pages (Wi-Fi, Bluetooth, Battery and more), does quick maths like 12*3, and can search the web; Enter opens the only matching app
- Haptics when you pick up an app or widget and when a drag snaps to a slot, the dock or a drop target
- The long-press hint in the drawer hides while you search

**Faster**
- Icons load six at a time and reuse the app list instead of asking Android again for each one
- Home icons no longer get pushed out of memory and pop in again when you have many apps
- The app list, shortcuts and icon packs load at the same time

**System tweaks without Shizuku**
- Tweaks work without Shizuku where Android allows it; Shizuku is now optional
- New PHONE card: screen timeout, auto-rotate, touch sounds and touch vibration
- New font weight slider from thin to bold, like on iPhone and Pixel
- Font size and the PHONE card need one ALLOW switch on the phone
- Animation speed and font weight need a one-time grant: `adb shell pm grant dev.notcustom.app android.permission.WRITE_SECURE_SETTINGS`, or connect Shizuku once and NotCustom grants it for good
- Density still needs Shizuku; without it, NotCustom opens Android's Display size
- Presets, RESET and the Quick Settings tile apply what they can and skip the rest
- Fixed: RESET and APPLY preset no longer change your display size. Density only changes when you tap a density option
- The Tweaks screen no longer scrolls under the status bar, and the font size labels have room to breathe

## NotCustom 0.3.27-beta

- Large widgets follow your finger while dragging and can be dropped on REMOVE again
- Dragging an app into the rightmost column no longer throws it onto the next page
- Removing a page also removes its folders, so their apps can be added to Home again
- Fresh screenshots on the project pages

## NotCustom 0.3.26-beta

- Folders: drop an app onto another app on Home to make a folder, rename it, and drag apps back out of an open folder just like on Home
- Notification dots on app icons (turn on in Home Settings and allow notification access)
- Swipe down on Home opens the notification shade without the accessibility service
- Apps can pin shortcuts to Home ("Add to Home screen" from Chrome, Contacts and others)
- Hold an app without moving to open its menu, on Home and in the drawer; long-press inside a folder keeps the folder open behind the menu
- Uninstall from drag-to-uninstall and from the app menu works on Android 9+ instead of being silently ignored
- App menus and settings sheets open fully and stay dark over the navigation bar, even when the phone uses a light system theme
- New setup screen: app logo, a home screen step that shows whether NotCustom is your default, and optional Shizuku tweaks
- One logo everywhere: the app icon now matches the dot grid used in the app, the home menu button and the project page
- New widgets are added at the size their app asks for instead of a single cell, shrinking only if the page is too full
- SMART drawer categories with four or fewer apps no longer show repeated ALL tiles
- Home shows page dots only; add or remove pages from the Home long-press menu, so a stray tap can't delete a page
- Docked apps are spread evenly; empty dock slots only appear while dragging
- Pressing Back on Home no longer reloads the launcher with a blank screen
- Dragging an app away and back no longer opens its menu

## NotCustom 0.3.25-beta

- Long-press a widget to pick it up again; moving your finger keeps the usual drag-to-remove flow
- The resize frame no longer cancels the drag gesture when it appears
- The corner resize handle is larger and easier to grab
- Changing a widget's size updates its Android layout so clock and calendar widgets reflow correctly

## NotCustom 0.3.24-beta

- Resize any Home widget: long-press it to select, then drag the corner handle to change its width and height in grid cells
- Widget sizes are remembered per widget, including after a restart
- Widgets now start at a sensible cell size instead of stretching across the whole Home screen
- Home no longer scrolls when a large widget is added; grid rows shrink to keep every page on one screen
- Tap outside a selected widget or press Back to deselect it
- Dragging a selected widget still removes it, and normal widget taps continue to work

## NotCustom 0.3.23-beta

- Release APKs now use a stable signing key, so updates install over older versions instead of failing with a package conflict
- SMART drawer puts TBC, BOG, and Keepz under Finance
- Taobao, Pinduoduo, 1688, Goofish, Trendyol, AliExpress, Alibaba.com, and KiwiPost go under Shopping
- Steam goes under Games
- Category matching now checks package IDs and localized labels, so Chinese-named shopping apps no longer fall into Other

## NotCustom 0.3.22-beta

- Widgets bind reliably on any phone: if the system needs permission, the standard bind prompt appears, then the widget's configuration screen still opens
- Widgets pinned from other apps (for example Appbar) are accepted through Android's confirm-pin request
- Long-press any widget in the picker and drag it onto Home; the sheet fades away and Home shows the target slots
- Dragging apps out of GRID, LIST, and SMART drawers now highlights the exact Home slot and dock position before release
- The app list refreshes immediately after installs, updates, and removals, including icon changes
- Work profile and cloned apps are listed with profile badges and launch in the correct profile
- POP-UP VIEW in the app menu opens an app in a centered freeform window on devices that support freeform
- SMART drawer now matches Nothing OS: category cards in a two-column grid, three apps launch directly, and the folder tile opens the rest
- Categories use Android's own app categories plus package and name heuristics
- App menus show the app's dynamic shortcuts
- Wallpaper pager parallax, spring-based animations, and a pre-composed drawer that opens without first-open jank

## NotCustom 0.3.21-beta

- Check for NotCustom updates from Home Settings (GitHub first, GitLab as fallback)
- Install an available update from inside the launcher; the APK downloads and opens Android's installer
- Uninstall is only offered for apps that can actually be removed; system apps and device-administrator apps show APP INFO instead
- Automatic update check runs shortly after the launcher starts

## NotCustom 0.3.20-beta

- Remove an app or widget the mainstream way: pick it up and drop it on the REMOVE target at the top of the screen
- Apps can be dropped on UNINSTALL while still holding them; system apps that cannot be uninstalled show APP INFO instead
- Uninstall is hidden for apps that cannot be removed in the app long-press menu too
- Widgets can be dragged to REMOVE instead of tapping a button
- Releasing an app without moving it still opens its usual options menu

## NotCustom 0.3.19-beta

- Add widgets for a specific app from its long-press menu; the picker filters to just that app's widgets
- Picking up or long-pressing an app or widget on Home now shows REMOVE (and UNINSTALL for apps) actions
- Home screen gently scales back while editing a placement
- Release asset label in the GitLab pipeline is now "Download NotCustom APK"

## NotCustom 0.3.18-beta

This beta brings the Home screen and dock together while keeping the dock compact and fixed along the bottom edge.

- Persistent bottom dock with drag-and-drop between dock, Home pages, and the app drawer
- More usable Home placement area and page switching while dragging
- Clock header choices: clock/date, battery status, or next alarm
- 12-hour and 24-hour clock formats
- App launch and return animation improvements
- Shizuku shell execution updates for supported system tweaks

### Requirements

- Android 12 or newer
- The launcher is intended for Android phones from different manufacturers; verified so far on a Nothing Phone 3a Lite running Nothing OS 4.x.
- Shizuku is optional and only needed for protected system tweaks.

### Install or update

Download the APK attached to this release and install it on the phone. Android can update an existing copy only when its signing key matches.

This beta is signed with an Android debug key. Android may reject an update if the installed copy was signed with a different key. Uninstalling first removes saved launcher settings; a stable release-signing key is needed for seamless updates between releases.
