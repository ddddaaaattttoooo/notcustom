package dev.notcustom.app.launcher

import android.content.Context
import android.content.Intent
import android.content.res.ColorStateList
import android.graphics.PorterDuff
import android.text.TextUtils
import android.util.Log
import android.view.LayoutInflater
import android.view.View
import android.widget.FrameLayout
import android.widget.ImageView
import org.json.JSONArray
import org.json.JSONObject
import java.lang.reflect.Method

/**
 * Draws a Nothing card from the view JSON its provider sends: inflates the layout from the provider's own
 * app (so the real Nothing view classes run) and calls the listed setters on it, like Nothing Launcher does.
 */
object NothingCardRenderer {
    private const val TAG = "NothingCards"
    private val packageContexts = HashMap<String, Context>()

    private class Shown(val layoutKey: String, val root: View)

    fun render(frame: FrameLayout, key: Int, json: String?) {
        if (json == null) {
            val paused = NothingCards.paused(frame.context)
            return placeholder(frame, if (paused) "Nothing widgets paused after a crash" else "Loading Nothing widget…")
        }
        val card = runCatching { JSONObject(json) }.getOrNull() ?: return placeholder(frame, "Nothing widget")
        val config = card.obj("config_info") ?: return placeholder(frame, "Nothing widget")
        val pkg = config.optString("package_name")
        val layoutId = config.optInt("layout_id")
        val layoutKey = "$pkg/$layoutId"
        val shown = frame.tag as? Shown
        val root = if (shown?.layoutKey == layoutKey) shown.root else {
            val context = packageContext(frame.context, pkg) ?: return placeholder(frame, "Can't show this widget")
            val view = runCatching {
                // cloneInContext so inflated views get the wrapper (with an application context), not the bare package context.
                LayoutInflater.from(context).cloneInContext(context).inflate(layoutId, frame, false)
            }.onFailure { Log.w(TAG, "inflate $layoutKey", it) }.getOrNull()
                ?: return placeholder(frame, "Can't show this widget")
            frame.removeAllViews()
            // Nothing's views load resources through their parent's context, so the parent must be Nothing's too.
            val holder = FrameLayout(context)
            holder.addView(view, FrameLayout.LayoutParams(FrameLayout.LayoutParams.MATCH_PARENT, FrameLayout.LayoutParams.MATCH_PARENT))
            frame.addView(holder, FrameLayout.LayoutParams(FrameLayout.LayoutParams.MATCH_PARENT, FrameLayout.LayoutParams.MATCH_PARENT))
            frame.tag = Shown(layoutKey, view)
            view
        }
        card.array("view_info")?.forEachObject { applyView(root, pkg, it) }
        card.array("action_info")?.forEachObject { applyAction(root, key, config, it) }
    }

    /** A visible stand-in, so a card is never an invisible box you can't long-press to remove. */
    private fun placeholder(frame: FrameLayout, text: String) {
        if ((frame.tag as? String) == text) return
        frame.removeAllViews()
        frame.tag = text
        frame.addView(android.widget.TextView(frame.context).apply {
            this.text = text
            gravity = android.view.Gravity.CENTER
            setTextColor(0xFF8E8E93.toInt())
            textSize = 12f
            background = android.graphics.drawable.GradientDrawable().apply {
                setColor(0xE60B0B0C.toInt())
                cornerRadius = 22f * frame.resources.displayMetrics.density
            }
        }, FrameLayout.LayoutParams(FrameLayout.LayoutParams.MATCH_PARENT, FrameLayout.LayoutParams.MATCH_PARENT))
    }

    /**
     * The provider app's context with its code, so its custom view classes can be inflated here.
     * Loading another app's code runs it inside NotCustom, so only preinstalled system apps qualify.
     */
    private fun packageContext(context: Context, pkg: String): Context? = packageContexts.getOrPut(pkg) {
        if (!isTrustedProvider(context, pkg)) {
            Log.w(TAG, "refusing to load code from non-system package $pkg")
            return null
        }
        runCatching {
            val base = context.createPackageContext(pkg, Context.CONTEXT_INCLUDE_CODE or Context.CONTEXT_IGNORE_SECURITY).apply {
                val theme = packageManager.getApplicationInfo(pkg, 0).theme
                if (theme != 0) setTheme(theme)
            }
            // Package contexts have no application context; Nothing's views ask for one, so hand back this one.
            object : android.content.ContextWrapper(base) {
                override fun getApplicationContext(): Context = this
            }
        }.onFailure { Log.w(TAG, "package context $pkg", it) }.getOrNull() ?: return null
    }

    /** Nothing's own card apps; only these may have their code loaded into NotCustom. */
    private val CARD_PACKAGES = setOf(
        "com.nothing.hearthstone", "com.nothing.weather", "com.nothing.communitywidgets", "com.nothing.aiwidget",
        "com.nothing.ntessentialspace", "com.nothing.soundrecorder", "com.nothing.camera", "com.nothing.smartcenter"
    )

    fun isTrustedProvider(context: Context, pkg: String): Boolean = pkg in CARD_PACKAGES && isSystemApp(context, pkg)

    fun isSystemApp(context: Context, pkg: String): Boolean {
        val flags = runCatching { context.packageManager.getApplicationInfo(pkg, 0).flags }.getOrNull() ?: return false
        return flags and (android.content.pm.ApplicationInfo.FLAG_SYSTEM or android.content.pm.ApplicationInfo.FLAG_UPDATED_SYSTEM_APP) != 0
    }

    private fun applyView(root: View, pkg: String, item: JSONObject) {
        val view = root.findViewById<View>(item.optInt("view_id")) ?: return
        item.keys().forEach { name ->
            if (name in META_KEYS) return@forEach
            runCatching {
                if (name == "set_remote_view_service") {
                    val intent = intentFrom(item.obj(name) ?: return@runCatching, pkg)
                    // Same rule as taps: the card may only bind its own app's service.
                    if ((intent.component?.packageName ?: intent.`package`) != pkg) return@runCatching
                    method(view, "setRemoteServiceIntent", Intent::class.java)?.invoke(view, intent)
                } else if (name.startsWith("set")) {
                    invokeSetter(view, name, item.get(name))
                }
            }.onFailure { Log.w(TAG, "apply $name", it) }
        }
    }

    private fun applyAction(root: View, key: Int, config: JSONObject, item: JSONObject) {
        val view = root.findViewById<View>(item.optInt("view_id")) ?: return
        val click = item.obj("on_click") ?: return
        view.setOnClickListener {
            runCatching {
                val pkg = config.optString("package_name")
                if (click.optBoolean("callRemote")) {
                    // The provider handles this tap itself; only call an authority that belongs to it.
                    val owner = it.context.packageManager.resolveContentProvider(config.optString("authority"), 0)?.packageName
                    if (owner != pkg) return@runCatching
                    it.context.contentResolver.call(
                        config.optString("authority"), "actionClick", (key - NothingCards.ID_BASE).toString(),
                        android.os.Bundle().apply { putInt("view_id", item.optInt("view_id")) }
                    )
                    return@runCatching
                }
                val intent = intentFrom(click.obj("intent") ?: return@runCatching, pkg)
                // A card may only start its own app's components, never NotCustom's.
                val target = intent.component?.packageName ?: intent.`package`
                if (target != pkg || target == it.context.packageName) return@runCatching
                when (click.optInt("intentType")) {
                    1 -> it.context.startService(intent)
                    2 -> it.context.startForegroundService(intent)
                    else -> it.context.startActivity(intent.addFlags(Intent.FLAG_ACTIVITY_NEW_TASK))
                }
            }.onFailure { e -> Log.w(TAG, "click", e) }
        }
    }

    private fun intentFrom(info: JSONObject, fallbackPkg: String): Intent {
        val intent = Intent()
        info.optString("action").takeIf { it.isNotEmpty() }?.let(intent::setAction)
        intent.setPackage(info.optString("package").ifEmpty { fallbackPkg })
        info.optString("component").takeIf { it.isNotEmpty() }?.let { flat ->
            android.content.ComponentName.unflattenFromString(flat)?.let(intent::setComponent)
        }
        info.array("category")?.let { cats -> for (i in 0 until cats.length()) intent.addCategory(cats.optString(i)) }
        // Keep launch flags only; URI grant flags could hand NotCustom's access to another app.
        if (info.has("flag")) intent.addFlags(info.optInt("flag") and URI_GRANT_FLAGS.inv())
        info.obj("bundle")?.let { extras ->
            extras.keys().forEach { k ->
                if (k == "item_type") return@forEach
                when (val v = extras.get(k)) {
                    is Int -> intent.putExtra(k, v)
                    is Long -> intent.putExtra(k, v)
                    is Double -> intent.putExtra(k, v)
                    is Boolean -> intent.putExtra(k, v)
                    is String -> intent.putExtra(k, v)
                }
            }
        }
        return intent
    }

    /** Calls `view.name(value)`, picking the overload that fits the JSON value's type. */
    private fun invokeSetter(view: View, name: String, raw: Any) {
        val typed = (raw as? JSONObject) ?: (raw as? String)?.takeIf { it.startsWith("{") }?.let { runCatching { JSONObject(it) }.getOrNull() }
        if (typed != null && typed.has("param_type")) {
            val type = typed.getInt("param_type")
            val value = typed.get("param_value")
            val cls = PARAM_TYPES.getOrNull(type) ?: return
            val arg = convert(cls, value) ?: return
            method(view, name, cls)?.invoke(view, arg)
            return
        }
        val candidates = when (raw) {
            is Int -> listOf(Int::class.javaPrimitiveType!! to raw, Long::class.javaPrimitiveType!! to raw.toLong(), Float::class.javaPrimitiveType!! to raw.toFloat())
            is Long -> listOf(Long::class.javaPrimitiveType!! to raw, Int::class.javaPrimitiveType!! to raw.toInt())
            is Double -> listOf(Float::class.javaPrimitiveType!! to raw.toFloat(), Double::class.javaPrimitiveType!! to raw)
            is Boolean -> listOf(Boolean::class.javaPrimitiveType!! to raw)
            is String -> listOf(String::class.java to raw, CharSequence::class.java to raw)
            is JSONArray -> listOf(String::class.java to raw.toString())
            else -> emptyList()
        }
        for ((cls, arg) in candidates) {
            val m = method(view, name, cls) ?: continue
            m.invoke(view, arg)
            return
        }
    }

    private fun convert(cls: Class<*>, value: Any): Any? = when (cls) {
        Boolean::class.javaPrimitiveType -> value as? Boolean ?: value.toString().toBoolean()
        Byte::class.javaPrimitiveType -> (value as Number).toByte()
        Double::class.javaPrimitiveType -> (value as Number).toDouble()
        Float::class.javaPrimitiveType -> (value as Number).toFloat()
        Int::class.javaPrimitiveType -> (value as Number).toInt()
        Long::class.javaPrimitiveType -> (value as Number).toLong()
        Short::class.javaPrimitiveType -> (value as Number).toShort()
        String::class.java, CharSequence::class.java -> value.toString()
        ImageView.ScaleType::class.java -> runCatching { ImageView.ScaleType.valueOf(value.toString()) }.getOrNull()
        TextUtils.TruncateAt::class.java -> runCatching { TextUtils.TruncateAt.valueOf(value.toString()) }.getOrNull()
        PorterDuff.Mode::class.java -> runCatching { PorterDuff.Mode.valueOf(value.toString()) }.getOrNull()
        ColorStateList::class.java -> (value as? Number)?.let { ColorStateList.valueOf(it.toInt()) }
        else -> null // shortcut: blend modes, interpolators, drawables and icons aren't supported yet; add when a card needs one
    }

    /** Public setters only, the same surface Nothing Launcher calls. */
    private fun method(target: Any, name: String, param: Class<*>): Method? =
        runCatching { target.javaClass.getMethod(name, param) }.getOrNull()

    private const val URI_GRANT_FLAGS = Intent.FLAG_GRANT_READ_URI_PERMISSION or Intent.FLAG_GRANT_WRITE_URI_PERMISSION or
        Intent.FLAG_GRANT_PERSISTABLE_URI_PERMISSION or Intent.FLAG_GRANT_PREFIX_URI_PERMISSION

    private val META_KEYS = setOf("item_type", "view_id", "view_type")

    // Index = param_type code used in card JSON (from Nothing's host library).
    private val PARAM_TYPES: List<Class<*>?> = listOf(
        Boolean::class.javaPrimitiveType, Byte::class.javaPrimitiveType, CharSequence::class.java,
        Double::class.javaPrimitiveType, Float::class.javaPrimitiveType, Int::class.javaPrimitiveType,
        Long::class.javaPrimitiveType, Short::class.javaPrimitiveType, String::class.java,
        ImageView.ScaleType::class.java, TextUtils.TruncateAt::class.java, null,
        PorterDuff.Mode::class.java, null, ColorStateList::class.java, null, null
    )

    private fun JSONObject.obj(name: String): JSONObject? = when (val v = opt(name)) {
        is JSONObject -> v
        is String -> runCatching { JSONObject(v) }.getOrNull()
        else -> null
    }

    private fun JSONObject.array(name: String): JSONArray? = when (val v = opt(name)) {
        is JSONArray -> v
        is String -> runCatching { JSONArray(v) }.getOrNull()
        else -> null
    }

    private fun JSONArray.forEachObject(block: (JSONObject) -> Unit) {
        for (i in 0 until length()) {
            when (val v = opt(i)) {
                is JSONObject -> block(v)
                is String -> runCatching { JSONObject(v) }.getOrNull()?.let(block)
            }
        }
    }
}
