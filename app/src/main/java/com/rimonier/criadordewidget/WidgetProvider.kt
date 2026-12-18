package com.rimonier.criadordewidget

import android.app.PendingIntent
import android.appwidget.*
import android.content.*
import android.media.session.PlaybackState
import android.util.TypedValue
import android.view.View
import android.widget.RemoteViews

class WidgetProvider: AppWidgetProvider() {
    override fun onUpdate(context: Context, manager: AppWidgetManager, ids:IntArray) { ids.forEach { render(context,it) } }
    override fun onAppWidgetOptionsChanged(context:Context, manager:AppWidgetManager,id:Int, options:android.os.Bundle) { render(context,id) }
    override fun onDeleted(context:Context,ids:IntArray) { ids.forEach { Store(context).unbind(it) } }
    companion object {
        fun ids(c:Context)=AppWidgetManager.getInstance(c).getAppWidgetIds(ComponentName(c,WidgetProvider::class.java))
        fun refresh(c:Context) { ids(c).forEach { render(c,it) } }
        fun render(c:Context,id:Int) {
            val store = Store(c)
            val conf = store.bound(id)
            if (conf == null) {
                // Hosts may skip configuration or omit the pin callback. Never render an unrelated default.
                val r = RemoteViews(c.packageName, R.layout.widget_unconfigured)
                val intent = Intent(c, ConfigureActivity::class.java)
                    .setAction(AppWidgetManager.ACTION_APPWIDGET_CONFIGURE)
                    .putExtra(AppWidgetManager.EXTRA_APPWIDGET_ID, id)
                val pending = PendingIntent.getActivity(c, id, intent,
                    PendingIntent.FLAG_UPDATE_CURRENT or PendingIntent.FLAG_IMMUTABLE)
                r.setTextViewText(R.id.title, "Configurar widget")
                r.setTextViewText(R.id.body, "Toque para escolher um modelo salvo")
                r.setOnClickPendingIntent(R.id.root, pending)
                r.setOnClickPendingIntent(R.id.title, pending)
                r.setOnClickPendingIntent(R.id.body, pending)
                AppWidgetManager.getInstance(c).updateAppWidget(id, r)
                return
            }
            val r=RemoteViews(c.packageName,R.layout.widget)
            r.setInt(R.id.root,"setBackgroundColor",conf.color)
            r.setTextViewText(R.id.title,conf.name)
            r.setTextViewText(R.id.body,Sources.content(c,conf))
            r.setViewVisibility(R.id.clock,if(conf.clock) View.VISIBLE else View.GONE)
            r.setViewVisibility(R.id.media,if(conf.media) View.VISIBLE else View.GONE)
            for(v in listOf(R.id.title,R.id.clock,R.id.body,R.id.prev,R.id.play,R.id.next)) r.setTextColor(v,conf.foreground)
            r.setTextViewTextSize(R.id.body,TypedValue.COMPLEX_UNIT_SP,conf.font.toFloat())
            val controller=if(conf.media) Sources.media(c) else null
            r.setTextViewText(R.id.play,if(controller?.playbackState?.state==PlaybackState.STATE_PLAYING) "Pausar" else "Tocar")
            val open=if(conf.shortcut.isNotBlank()) c.packageManager.getLaunchIntentForPackage(conf.shortcut) else null
            val intent=open ?: Intent(c,MainActivity::class.java).putExtra("edit",conf.key)
            r.setOnClickPendingIntent(R.id.title,PendingIntent.getActivity(c,id,intent,PendingIntent.FLAG_UPDATE_CURRENT or PendingIntent.FLAG_IMMUTABLE))
            for((v,action) in listOf(R.id.prev to "prev",R.id.play to "play",R.id.next to "next")) {
                val i=Intent(c,WidgetActions::class.java).setAction(action).putExtra("id",id)
                r.setOnClickPendingIntent(v,PendingIntent.getBroadcast(c,id,i,PendingIntent.FLAG_UPDATE_CURRENT or PendingIntent.FLAG_IMMUTABLE))
            }
            AppWidgetManager.getInstance(c).updateAppWidget(id,r)
        }
    }
}
class WidgetActions: BroadcastReceiver() {
    override fun onReceive(c:Context,i:Intent) {
        if(i.action=="pinned") {
            val id=i.getIntExtra(AppWidgetManager.EXTRA_APPWIDGET_ID,AppWidgetManager.INVALID_APPWIDGET_ID)
            val key=i.getStringExtra("key") ?: return
            if(id in WidgetProvider.ids(c) && Store(c).get(key)!=null) { Store(c).bind(id,key); WidgetProvider.render(c,id) }
        } else {
            val m=Sources.media(c) ?: return
            runCatching { when(i.action) {
                "prev" -> m.transportControls.skipToPrevious()
                "next" -> m.transportControls.skipToNext()
                "play" -> if(m.playbackState?.state==PlaybackState.STATE_PLAYING) m.transportControls.pause() else m.transportControls.play()
            } }
            WidgetProvider.refresh(c)
        }
    }
}
