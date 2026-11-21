package dev.notcustom.app.launcher

import android.content.ComponentName
import android.content.Context
import android.content.Intent
import android.content.res.XmlResourceParser
import android.util.LruCache
import android.util.Xml
import androidx.compose.runtime.Immutable
import androidx.compose.ui.graphics.ImageBitmap
import androidx.compose.ui.graphics.asImageBitmap
import androidx.core.graphics.drawable.toBitmap
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.sync.Semaphore
import kotlinx.coroutines.sync.withPermit
import kotlinx.coroutines.withContext
import org.xmlpull.v1.XmlPullParser
import java.util.concurrent.ConcurrentHashMap

@Immutable
data class IconPackInfo(val packageName: String, val label: String)

class IconLoader(context: Context) {
    private val appContext = context.applicationContext
    private val launcherApps = appContext.getSystemService(android.content.pm.LauncherApps::class.java)
    // Sized in bytes so a large app list can't evict the Home icons it preloaded first.
    private val cache = object : LruCache<String, ImageBitmap>(
        (Runtime.getRuntime().maxMemory() / 8).coerceAtMost(Int.MAX_VALUE.toLong()).toInt()
    ) {
        override fun sizeOf(key: String, value: ImageBitmap) = value.width * value.height * 4
    }
    private val activityInfos = ConcurrentHashMap<String, android.content.pm.LauncherActivityInfo>()
    private val semaphore = Semaphore(6)
    private val appFilters = ConcurrentHashMap<String, Map<String, String>>()

    @Volatile
    private var selectedPack: String? = null

    fun setSelectedPack(packageName: String?) {
        selectedPack = packageName
    }

    @Volatile
    private var themed = false

    fun setThemed(value: Boolean) {
        themed = value
    }

    fun peek(key: String): ImageBitmap? = cache.get(cacheKey(key, selectedPack, themed))

    /** Activity infos already fetched by the app list, so icons skip a system call each. */
    fun remember(key: String, info: android.content.pm.LauncherActivityInfo) {
        activityInfos[key] = info
    }

    fun clear() {
        cache.evictAll()
        activityInfos.clear()
        appFilters.clear()
    }

    @Suppress("DEPRECATION")
    fun availablePacks(): List<IconPackInfo> {
        val intents = listOf(
            Intent("org.adw.ActivityStarter.THEMES"),
            Intent("org.adw.launcher.THEMES"),
            Intent("com.novalauncher.THEME"),
            Intent("com.anddoes.launcher.THEME"),
            Intent("com.teslacoilsw.launcher.THEME"),
            Intent("com.actionlauncher.THEME"),
            Intent("com.dlto.atom.launcher.THEME"),
            Intent("com.gau.go.launcherex.theme"),
            Intent("ch.deletescape.lawnchair.ICONPACK"),
            Intent(Intent.ACTION_MAIN).addCategory("com.anddoes.launcher.THEME"),
            Intent(Intent.ACTION_MAIN).addCategory("home.solo.launcher.free.THEMES"),
            Intent(Intent.ACTION_MAIN).addCategory("com.gridappsinc.launcher.theme.apk_action")
        )
        val pm = appContext.packageManager
        val packages = intents.flatMap { intent ->
            pm.queryIntentActivities(intent, 0).map { it.activityInfo.packageName }
        }.distinct()
        return packages.mapNotNull { packageName ->
            runCatching {
                val label = pm.getApplicationLabel(pm.getApplicationInfo(packageName, 0)).toString()
                IconPackInfo(packageName, label)
            }.getOrNull()
        }.sortedBy { it.label.lowercase() }
    }

    /** Where a user-picked icon for [appKey] is stored. */
    fun customIconFile(appKey: String) = java.io.File(appContext.filesDir, "icons/${appKey.hashCode().toUInt()}.png")

    suspend fun load(app: LauncherApp): ImageBitmap? = withContext(Dispatchers.IO) {
        val pack = selectedPack
        val themedNow = themed && pack == null
        val key = cacheKey(app.key, pack, themedNow)
        cache.get(key)?.let { return@withContext it }
        customIconFile(app.key).takeIf { it.exists() }?.let { file ->
            android.graphics.BitmapFactory.decodeFile(file.path)?.asImageBitmap()?.let {
                cache.put(key, it)
                return@withContext it
            }
        }
        semaphore.withPermit {
            cache.get(key)?.let { return@withPermit it }
            val density = appContext.resources.displayMetrics.densityDpi
            val pm = appContext.packageManager
            val activityInfo = activityInfos[app.key] ?: runCatching {
                launcherApps.getActivityList(app.packageName, app.user)
                    .firstOrNull { it.componentName == app.component }
            }.getOrNull()
            val drawable = pack?.let { iconFromPack(it, app.component) }
                ?: activityInfo?.getIcon(density)
                ?: runCatching { pm.getActivityIcon(app.component) }.getOrNull()
                ?: runCatching { pm.getApplicationIcon(app.packageName) }.getOrNull()
                ?: return@withPermit null
            val shown = if (themedNow) themedIcon(drawable) else drawable
            val badged = runCatching { pm.getUserBadgedIcon(shown, app.user) }
                .getOrNull() ?: drawable
            val bitmap = runCatching {
                badged.toBitmap(width = ICON_PX, height = ICON_PX).asImageBitmap()
            }.getOrNull()
            if (bitmap != null) cache.put(key, bitmap)
            bitmap
        }
    }

    private fun iconFromPack(packageName: String, component: ComponentName): android.graphics.drawable.Drawable? {
        val appFilter = appFilters.getOrPut(packageName) { loadAppFilter(packageName) }
        val componentKey = component.flattenToString()
        val drawableName = appFilter[componentKey]
            ?: appFilter["ComponentInfo{$componentKey}"]
            ?: return null
        val packContext = runCatching {
            appContext.createPackageContext(packageName, Context.CONTEXT_IGNORE_SECURITY)
        }.getOrNull() ?: return null
        val resources = packContext.resources
        val resourceId = sequenceOf("drawable", "mipmap")
            .map { type -> resources.getIdentifier(drawableName, type, packageName) }
            .firstOrNull { it != 0 }
            ?: return null
        return runCatching { resources.getDrawable(resourceId, packContext.theme) }.getOrNull()
    }

    private fun loadAppFilter(packageName: String): Map<String, String> {
        val packContext = runCatching {
            appContext.createPackageContext(packageName, Context.CONTEXT_IGNORE_SECURITY)
        }.getOrNull() ?: return emptyMap()
        val resources = packContext.resources
        val xmlResource = resources.getIdentifier("appfilter", "xml", packageName)
        if (xmlResource != 0) {
            val parsed = runCatching { resources.getXml(xmlResource).useParser(::parseAppFilter) }
                .getOrNull()
            if (!parsed.isNullOrEmpty()) return parsed
        }
        val rawResource = resources.getIdentifier("appfilter", "raw", packageName)
        if (rawResource != 0) {
            val parsed = runCatching {
                resources.openRawResource(rawResource).use { stream ->
                    parseAppFilter(Xml.newPullParser().apply { setInput(stream, "UTF-8") })
                }
            }.getOrNull()
            if (!parsed.isNullOrEmpty()) return parsed
        }
        val parsed = runCatching {
            packContext.assets.open("appfilter.xml").use { stream ->
                parseAppFilter(Xml.newPullParser().apply { setInput(stream, "UTF-8") })
            }
        }.getOrNull()
        return parsed.orEmpty()
    }

    private fun XmlResourceParser.useParser(parse: (XmlPullParser) -> Map<String, String>) =
        try {
            parse(this)
        } finally {
            close()
        }

    private fun parseAppFilter(parser: XmlPullParser): Map<String, String> {
        val result = HashMap<String, String>()
        while (parser.next() != XmlPullParser.END_DOCUMENT) {
            if (parser.eventType != XmlPullParser.START_TAG || parser.name != "item") continue
            val rawComponent = parser.getAttributeValue(null, "component") ?: continue
            val drawable = parser.getAttributeValue(null, "drawable") ?: continue
            val component = rawComponent
                .removePrefix("ComponentInfo{")
                .removeSuffix("}")
            val key = ComponentName.unflattenFromString(component)?.flattenToString() ?: component
            result[key] = drawable
        }
        return result
    }

    private fun cacheKey(appKey: String, pack: String?, themed: Boolean): String =
        "${pack.orEmpty()}:${if (themed) "t" else ""}:$appKey"

    /**
     * Themed icon: light-on-dark like Pixel. Uses the app's Android 13 monochrome layer when it has one; otherwise
     * makes one, so every app matches: an adaptive icon's foreground becomes a light silhouette, an old-style icon
     * turns greyscale inside the circle.
     */
    private fun themedIcon(drawable: android.graphics.drawable.Drawable): android.graphics.drawable.Drawable {
        val size = ICON_PX
        val bitmap = android.graphics.Bitmap.createBitmap(size, size, android.graphics.Bitmap.Config.ARGB_8888)
        val canvas = android.graphics.Canvas(bitmap)
        val paint = android.graphics.Paint(android.graphics.Paint.ANTI_ALIAS_FLAG).apply { color = 0xFF1C1C1E.toInt() }
        canvas.drawCircle(size / 2f, size / 2f, size / 2f, paint)
        val adaptive = drawable as? android.graphics.drawable.AdaptiveIconDrawable
        val mono = if (android.os.Build.VERSION.SDK_INT >= android.os.Build.VERSION_CODES.TIRAMISU) adaptive?.monochrome else null
        // Adaptive layers are 108dp with the middle 72dp visible, so draw the layer 1.5x and centred.
        val bleed = size / 4
        val layer = mono ?: adaptive?.foreground
        if (layer != null) {
            layer.mutate().apply {
                // Tinting keeps only the layer's shape: the app's own mono icon, or its foreground's silhouette.
                setTint(0xFFF4F4F2.toInt())
                setTintMode(android.graphics.PorterDuff.Mode.SRC_IN)
                setBounds(-bleed, -bleed, size + bleed, size + bleed)
                draw(canvas)
            }
        }
        // A foreground that fills the whole icon makes a plain white disc; greyscale says more for those apps.
        if (layer == null || (mono == null && lightCoverage(bitmap) > 0.7f)) {
            canvas.drawColor(0, android.graphics.PorterDuff.Mode.CLEAR)
            canvas.drawCircle(size / 2f, size / 2f, size / 2f, paint)
            val inset = if (adaptive != null) 0 else size / 5
            val grey = android.graphics.ColorMatrix().apply { setSaturation(0f) }
            drawable.mutate().apply {
                colorFilter = android.graphics.ColorMatrixColorFilter(grey)
                setBounds(inset, inset, size - inset, size - inset)
                draw(canvas)
            }
        }
        return android.graphics.drawable.BitmapDrawable(appContext.resources, bitmap)
    }
}

private const val ICON_PX = 168

/** Share of the icon circle covered by light pixels (sampled), to spot silhouettes that became solid discs. */
private fun lightCoverage(bitmap: android.graphics.Bitmap): Float {
    val size = bitmap.width
    var inside = 0
    var light = 0
    val r = size / 2f
    for (y in 0 until size step 6) for (x in 0 until size step 6) {
        val dx = x - r
        val dy = y - r
        if (dx * dx + dy * dy > r * r * 0.8f) continue
        inside++
        if (android.graphics.Color.red(bitmap.getPixel(x, y)) > 200) light++
    }
    return if (inside == 0) 0f else light.toFloat() / inside
}
