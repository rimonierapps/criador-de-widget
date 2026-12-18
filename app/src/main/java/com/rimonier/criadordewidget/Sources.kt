package com.rimonier.criadordewidget

import android.Manifest
import android.appwidget.AppWidgetManager
import android.content.*
import android.content.pm.PackageManager
import android.database.ContentObserver
import android.media.MediaMetadata
import android.media.session.*
import android.os.*
import android.provider.CalendarContract
import android.service.notification.NotificationListenerService
import android.service.notification.StatusBarNotification
import android.app.Notification
import java.text.DateFormat
import java.util.Date

object Sources {
    fun media(ctx: Context): MediaController? = runCatching {
        val manager = ctx.getSystemService(MediaSessionManager::class.java)
        val list = manager.getActiveSessions(ComponentName(ctx, WidgetListener::class.java))
        list.firstOrNull { it.packageName == "com.spotify.music" && it.playbackState?.state == PlaybackState.STATE_PLAYING }
            ?: list.firstOrNull { it.playbackState?.state == PlaybackState.STATE_PLAYING }
            ?: list.firstOrNull { it.packageName == "com.spotify.music" } ?: list.firstOrNull()
    }.getOrNull()
    fun battery(ctx: Context): String {
        val b = ctx.registerReceiver(null, IntentFilter(Intent.ACTION_BATTERY_CHANGED)) ?: return "Bateria indisponível"
        val level = b.getIntExtra(BatteryManager.EXTRA_LEVEL,-1)
        val scale = b.getIntExtra(BatteryManager.EXTRA_SCALE,100)
        val temp = b.getIntExtra(BatteryManager.EXTRA_TEMPERATURE,0)/10.0
        val charging = b.getIntExtra(BatteryManager.EXTRA_PLUGGED,0) != 0
        return "Bateria: ${if (level >= 0 && scale > 0) "${level*100/scale}%" else "—"} · ${if(charging) "Na tomada" else "Na bateria"} · $temp °C"
    }
    fun calendar(ctx: Context): String {
        if(ctx.checkSelfPermission(Manifest.permission.READ_CALENDAR)!=PackageManager.PERMISSION_GRANTED) return "Agenda: autorize no editor"
        return runCatching {
            val now = System.currentTimeMillis()
            val uri = CalendarContract.Instances.CONTENT_URI.buildUpon().apply { ContentUris.appendId(this, now); ContentUris.appendId(this,now+7*86400000L) }.build()
            ctx.contentResolver.query(uri,arrayOf("title","begin","allDay"),null,null,"begin ASC")?.use { c ->
                if(c.moveToFirst()) "Agenda: ${c.getString(0)} · ${if(c.getInt(2)==1) DateFormat.getDateInstance().format(Date(c.getLong(1))) else DateFormat.getDateTimeInstance(DateFormat.SHORT,DateFormat.SHORT).format(Date(c.getLong(1)))}" else "Agenda: nada nos próximos 7 dias"
            } ?: "Agenda indisponível"
        }.getOrDefault("Agenda indisponível")
    }
    fun notifications(pkg: String): String {
        if(pkg.isBlank()) return "Notificações: selecione um aplicativo"
        val listener = WidgetListener.active ?: return "Notificações: conceda acesso"
        val list = runCatching { listener.activeNotifications.filter { it.packageName == pkg }.sortedByDescending { it.postTime } }.getOrDefault(emptyList())
        val n = list.firstOrNull()?.notification
        val title = n?.extras?.getCharSequence(Notification.EXTRA_TITLE)?.toString()?.take(80)
        val body = n?.extras?.getCharSequence(Notification.EXTRA_TEXT)?.toString()?.take(160)
        return if(n==null) "Notificações: nenhuma" else listOf("${list.size} notificação(ões)",title,body).filterNotNull().joinToString(" · ")
    }
    fun content(ctx: Context,c: WidgetConfig): String = buildList {
        if(c.note.isNotBlank()) add(c.note)
        if(c.battery) add(battery(ctx))
        if(c.calendar) add(calendar(ctx))
        if(c.media) {
            val m=media(ctx)?.metadata
            add(if(m==null) "Mídia: sem reprodução disponível" else listOfNotNull(m.getString(MediaMetadata.METADATA_KEY_TITLE),m.getString(MediaMetadata.METADATA_KEY_ARTIST)).joinToString(" — ").ifBlank { "Mídia disponível" })
        }
        if(c.notifications) add(notifications(c.notificationPackage))
    }.joinToString("\n")
}
class WidgetListener : NotificationListenerService() {
    companion object { @Volatile var active: WidgetListener? = null }
    private var manager: MediaSessionManager? = null
    private val handler = Handler(Looper.getMainLooper())
    private var controllers = emptyList<MediaController>()
    private val update = Runnable { WidgetProvider.refresh(this) }
    private fun changed() { handler.removeCallbacks(update); handler.postDelayed(update,400) }
    private val callback = object : MediaController.Callback() {
        override fun onMetadataChanged(metadata: MediaMetadata?) { changed() }
        override fun onPlaybackStateChanged(state: PlaybackState?) { changed() }
    }
    private val sessions = MediaSessionManager.OnActiveSessionsChangedListener { list -> attach(list.orEmpty()); changed() }
    private fun attach(list: List<MediaController>) {
        controllers.forEach { runCatching { it.unregisterCallback(callback) } }
        controllers = list
        controllers.forEach { runCatching { it.registerCallback(callback,handler) } }
    }
    private val battery = object : BroadcastReceiver() { override fun onReceive(c:Context,i:Intent) { changed() } }
    private val agenda = object : ContentObserver(handler) { override fun onChange(selfChange:Boolean) { changed() } }
    override fun onListenerConnected() {
        super.onListenerConnected(); active=this
        manager = getSystemService(MediaSessionManager::class.java)
        runCatching {
            val component=ComponentName(this,WidgetListener::class.java)
            manager?.addOnActiveSessionsChangedListener(sessions,component,handler)
            attach(manager?.getActiveSessions(component).orEmpty())
        }
        runCatching { if(Build.VERSION.SDK_INT>=33) registerReceiver(battery,IntentFilter(Intent.ACTION_BATTERY_CHANGED),Context.RECEIVER_NOT_EXPORTED) else registerReceiver(battery,IntentFilter(Intent.ACTION_BATTERY_CHANGED)) }
        runCatching { contentResolver.registerContentObserver(CalendarContract.Events.CONTENT_URI,true,agenda) }
        changed()
    }
    override fun onNotificationPosted(sbn:StatusBarNotification?) { changed() }
    override fun onNotificationRemoved(sbn:StatusBarNotification?) { changed() }
    private fun disconnect() {
        if(active===this) active=null
        handler.removeCallbacks(update)
        runCatching { manager?.removeOnActiveSessionsChangedListener(sessions) }; attach(emptyList())
        runCatching { unregisterReceiver(battery) }; runCatching { contentResolver.unregisterContentObserver(agenda) }
    }
    override fun onListenerDisconnected() { disconnect(); super.onListenerDisconnected() }
    override fun onDestroy() { disconnect(); super.onDestroy() }
}
