package dev.notcustom.app.launcher

import android.content.ComponentName
import android.content.Context
import android.content.Intent
import android.content.ServiceConnection
import android.os.Binder
import android.os.Bundle
import android.os.IBinder
import android.os.Parcel
import android.util.Log
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.update

/**
 * Hosts Nothing OS widgets ("cards") through Nothing's card service, the same way Nothing Launcher does.
 * Cards aren't Android widgets, so this only exists on Nothing phones; elsewhere [available] is false.
 * Card widget ids live at [ID_BASE] and up so they share NotCustom's widget grid with Android widgets.
 */
object NothingCards {
    const val ID_BASE = 1_000_000_000
    fun isCard(id: Int) = id in ID_BASE until BIG_FOLDER_BASE

    private const val TAG = "NothingCards"
    private const val SERVICE_PKG = "com.nothing.cardservice"
    private const val SERVICE = "com.nothing.cardservice.ICardWidgetService"
    private const val CALLBACK = "com.nothing.cardservice.ICardWidgetCallBack"
    private const val HOST_ID = 2024

    // Transaction codes of the card service on Nothing OS (not the older public client library).
    private const val START_LISTENING = 1
    private const val ALLOCATE_ID = 3
    private const val DELETE_ID = 4
    private const val NOTIFY_UPDATE = 7
    private const val UPDATE_OPTIONS = 8
    private const val GET_VIEW_INFO = 12
    private const val BIND_ID = 14
    private const val INSTALLED_WITH_LEVEL = 17

    /** One installed card. [raw] is its parcel form, sent back unchanged when binding. */
    class Meta(
        val raw: ByteArray,
        val cardId: Int,
        val packageName: String,
        val nameRes: Int,
        val previewRes: Int,
        val authority: String,
        val cellWidth: Int,
        val cellHeight: Int,
        val component: ComponentName?
    ) {
        fun label(context: Context): String = runCatching {
            context.packageManager.getResourcesForApplication(packageName).getString(nameRes)
        }.getOrNull()?.takeIf { it.isNotBlank() } ?: component?.shortClassName?.substringAfterLast('.') ?: packageName

        fun appLabel(context: Context): String = runCatching {
            val pm = context.packageManager
            pm.getApplicationLabel(pm.getApplicationInfo(packageName, 0)).toString()
        }.getOrDefault(packageName)
    }

    private var binder: IBinder? = null
    private var connecting = false
    private val _views = MutableStateFlow<Map<Int, String>>(emptyMap())
    /** Latest view JSON per card key (ID_BASE + service id). */
    val views: StateFlow<Map<Int, String>> = _views.asStateFlow()
    private val _connected = MutableStateFlow(false)
    val connected: StateFlow<Boolean> = _connected.asStateFlow()

    /** Only a preinstalled card service counts, so a look-alike app can't feed NotCustom cards. */
    fun available(context: Context): Boolean = !paused(context) && NothingCardRenderer.isSystemApp(context, SERVICE_PKG)

    private const val PREFS = "nothing_cards"

    /** Set after a Nothing view crashed NotCustom, so Home can't crash-loop; cleared when cards are re-enabled. */
    fun paused(context: Context): Boolean =
        context.getSharedPreferences(PREFS, Context.MODE_PRIVATE).getBoolean("paused", false)

    fun setPaused(context: Context, value: Boolean) {
        context.getSharedPreferences(PREFS, Context.MODE_PRIVATE).edit().putBoolean("paused", value).commit()
    }

    /** If a crash comes from Nothing's code, pause cards before the app dies. */
    private var breakerInstalled = false

    fun installCrashBreaker(context: Context) {
        if (breakerInstalled) return
        breakerInstalled = true
        val app = context.applicationContext
        val previous = Thread.getDefaultUncaughtExceptionHandler()
        val own = app.classLoader
        Thread.setDefaultUncaughtExceptionHandler { thread, error ->
            // Card code is obfuscated, so spot it as classes NotCustom itself can't load.
            val fromCards = generateSequence(error) { it.cause }.any { e ->
                e.message?.contains("com/nothing/") == true || e.stackTrace.any { frame ->
                    frame.className.startsWith("com.nothing.") ||
                        runCatching { Class.forName(frame.className, false, own) }.isFailure
                }
            }
            when {
                // A Nothing background task (e.g. its analytics) failed: drop it, keep Home running.
                fromCards && thread !== android.os.Looper.getMainLooper().thread -> Log.w(TAG, "card background error", error)
                fromCards -> { runCatching { setPaused(app, true) }; previous?.uncaughtException(thread, error) }
                else -> previous?.uncaughtException(thread, error)
            }
        }
    }

    private val callback = object : Binder() {
        init { attachInterface(null, CALLBACK) }

        override fun onTransact(code: Int, data: Parcel, reply: Parcel?, flags: Int): Boolean {
            if (code == INTERFACE_TRANSACTION) {
                reply?.writeString(CALLBACK)
                return true
            }
            runCatching {
                data.enforceInterface(CALLBACK)
                when (code) {
                    1 -> { val id = data.readInt(); readViewJson(data)?.let { publish(id, it) }; Log.i(TAG, "update $id") }
                    3 -> { val id = data.readInt(); data.readInt(); readViewJson(data)?.let { publish(id, it) } }
                    4 -> { val id = data.readInt(); _views.update { it - (ID_BASE + id) } }
                }
            }.onFailure { Log.w(TAG, "callback $code", it) }
            reply?.writeNoException()
            return true
        }
    }

    private fun publish(serviceId: Int, json: String) {
        _views.update { it + ((ID_BASE + serviceId) to json) }
    }

    private fun readViewJson(p: Parcel): String? {
        if (p.readInt() == 0) return null
        p.readInt(); p.readInt(); p.readInt()
        val json = p.readString()
        p.readInt(); p.readString(); p.readString(); p.readString()
        return json
    }

    fun connect(context: Context) {
        if (binder != null || connecting || !available(context)) return
        connecting = true
        val app = context.applicationContext
        val ok = runCatching {
            app.bindService(
                Intent("com.nothing.cardservice.BIND_SERVICE").setPackage(SERVICE_PKG),
                object : ServiceConnection {
                    override fun onServiceConnected(name: ComponentName, service: IBinder) {
                        binder = service
                        connecting = false
                        Thread {
                            call(START_LISTENING, { writeString(app.packageName); writeInt(HOST_ID); writeStrongBinder(callback) }) { readInt() }
                            _connected.value = true
                        }.start()
                    }

                    override fun onServiceDisconnected(name: ComponentName) {
                        binder = null
                        _connected.value = false
                    }
                },
                Context.BIND_AUTO_CREATE
            )
        }.getOrDefault(false)
        if (!ok) connecting = false
    }

    private fun <T> call(code: Int, write: Parcel.() -> Unit, read: Parcel.() -> T): T? {
        val b = binder ?: return null
        val data = Parcel.obtain()
        val reply = Parcel.obtain()
        return try {
            data.writeInterfaceToken(SERVICE)
            data.write()
            b.transact(code, data, reply, 0)
            reply.readException()
            reply.read()
        } catch (t: Throwable) {
            Log.w(TAG, "call $code failed", t)
            null
        } finally {
            data.recycle()
            reply.recycle()
        }
    }

    /** Every card on the phone (blocking binder call; run off the main thread). */
    fun installed(): List<Meta> = call(INSTALLED_WITH_LEVEL, { writeString(null); writeInt(99) }) {
        val count = readInt()
        val list = ArrayList<Meta>(maxOf(count, 0))
        repeat(count) {
            if (readInt() == 0) return@repeat
            val start = dataPosition()
            val cardId = readInt()
            val pkg = readString().orEmpty()
            val nameRes = readInt()
            val previewRes = readInt()
            readInt(); readInt()
            val authority = readString().orEmpty()
            readInt(); readInt(); readInt() // init layout, group id, group name
            val cellWidth = readInt()
            val cellHeight = readInt()
            repeat(6) { readInt() } // min/max sizes, type, features
            readString() // configure activity
            readInt(); readInt() // resize mode, min sdk
            @Suppress("DEPRECATION") // the typed overload needs Android 13; NotCustom supports 12
            val component = readParcelable<ComponentName>(ComponentName::class.java.classLoader)
            readString(); readString(); readString()
            val end = dataPosition()
            val copy = Parcel.obtain()
            copy.appendFrom(this, start, end - start)
            val raw = copy.marshall()
            copy.recycle()
            list += Meta(raw, cardId, pkg, nameRes, previewRes, authority, cellWidth, cellHeight, component)
        }
        list
    }.orEmpty()
        // The AI widget service lists one entry per suggestion; keep one per authority.
        .distinctBy { it.authority + "#" + if (it.cardId == 0) it.component else "" }

    private fun Parcel.writeOptions(widthPx: Int, heightPx: Int) {
        writeInt(1)
        Bundle().apply { putInt("width", widthPx); putInt("height", heightPx) }.writeToParcel(this, 0)
    }

    /** Creates and binds a card. Returns its NotCustom widget key, or null. Blocking. */
    fun add(context: Context, meta: Meta, widthPx: Int, heightPx: Int): Int? {
        val id = call(ALLOCATE_ID, { writeString(context.packageName); writeInt(HOST_ID) }) { readInt() } ?: return null
        val bound = call(BIND_ID, {
            writeInt(id)
            writeInt(1)
            val p = Parcel.obtain()
            p.unmarshall(meta.raw, 0, meta.raw.size)
            appendFrom(p, 0, meta.raw.size)
            p.recycle()
            writeOptions(widthPx, heightPx)
        }) { readInt() == 1 } ?: false
        if (!bound) {
            call(DELETE_ID, { writeInt(id) }) { }
            return null
        }
        requestUpdate(ID_BASE + id, widthPx, heightPx)
        return ID_BASE + id
    }

    fun requestUpdate(key: Int, widthPx: Int, heightPx: Int) {
        call(NOTIFY_UPDATE, { writeInt(key - ID_BASE); writeOptions(widthPx, heightPx) }) { }
        // Cards that already have content answer through the callback only on change; fetch it directly too.
        call(GET_VIEW_INFO, { writeInt(key - ID_BASE) }) { readViewJson(this) }?.let { publish(key - ID_BASE, it) }
    }

    /** Tells the card its size and fetches its current view (cards only push again when something changes). */
    fun resize(key: Int, widthPx: Int, heightPx: Int) {
        call(UPDATE_OPTIONS, { writeInt(key - ID_BASE); writeOptions(widthPx, heightPx) }) { }
        requestUpdate(key, widthPx, heightPx)
    }

    fun delete(key: Int) {
        call(DELETE_ID, { writeInt(key - ID_BASE) }) { }
        _views.update { it - key }
    }
}
