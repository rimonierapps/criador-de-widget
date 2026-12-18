package com.rimonier.criadordewidget

import android.Manifest
import android.app.*
import android.appwidget.*
import android.content.*
import android.graphics.Color
import android.graphics.Typeface
import android.graphics.drawable.GradientDrawable
import android.os.Bundle
import android.provider.Settings
import android.view.View
import android.view.WindowInsets
import android.widget.*

open class MainActivity : Activity() {
    protected lateinit var store:Store
    protected lateinit var root:LinearLayout
    protected var configuring = AppWidgetManager.INVALID_APPWIDGET_ID
    private var editing:WidgetConfig?=null
    private val bg=0xFF111716.toInt()
    private val surface=0xFF20312E.toInt()
    private val mint=0xFFAAE4C9.toInt()
    override fun onCreate(savedInstanceState:Bundle?) {
        super.onCreate(savedInstanceState)
        store=Store(this)
        configuring=if(this is ConfigureActivity) intent.getIntExtra(AppWidgetManager.EXTRA_APPWIDGET_ID,AppWidgetManager.INVALID_APPWIDGET_ID) else AppWidgetManager.INVALID_APPWIDGET_ID
        if(this is ConfigureActivity) {
            setResult(RESULT_CANCELED)
            if(configuring==AppWidgetManager.INVALID_APPWIDGET_ID || configuring !in WidgetProvider.ids(this)) { finish();return }
            widgetPicker()
        } else {
            val key=intent.getStringExtra("edit")
            val c=key?.let(store::get)
            if(c!=null) editor(c) else home()
        }
    }
    override fun onResume() { super.onResume(); WidgetProvider.refresh(this); if(editing==null && ::root.isInitialized && this !is ConfigureActivity) home() }
    private fun dp(x:Int)=(x*resources.displayMetrics.density).toInt()
    private fun shape(color:Int,r:Int=18)=GradientDrawable().apply { setColor(color);cornerRadius=dp(r).toFloat() }
    private fun layout() {
        val sc=ScrollView(this).apply { isFillViewport=true;setBackgroundColor(bg) }
        root=LinearLayout(this).apply { orientation=LinearLayout.VERTICAL;setPadding(dp(20),dp(20),dp(20),dp(20)) }
        sc.addView(root)
        sc.setOnApplyWindowInsetsListener { v,insets ->
            val top=if(android.os.Build.VERSION.SDK_INT>=30) insets.getInsets(WindowInsets.Type.systemBars()).top else insets.systemWindowInsetTop
            val bottom=if(android.os.Build.VERSION.SDK_INT>=30) insets.getInsets(WindowInsets.Type.systemBars()).bottom else insets.systemWindowInsetBottom
            v.setPadding(0,top,0,bottom);insets
        }
        setContentView(sc)
    }
    private fun text(value:String,size:Int=16,color:Int=Color.WHITE,bold:Boolean=false)=TextView(this).apply {
        text=value;textSize=size.toFloat();setTextColor(color);if(bold)setTypeface(null,Typeface.BOLD);setPadding(0,dp(5),0,dp(5))
    }
    private fun button(label:String,action:()->Unit)=Button(this).apply { text=label;isAllCaps=false;setTextColor(mint);setOnClickListener{ action() } }
    private fun row()=LinearLayout(this).apply { orientation=LinearLayout.HORIZONTAL }
    private fun home() {
        editing=null;layout()
        root.addView(text("Criador de Widget",28,bold=true))
        root.addView(text("V3 · Meus widgets",14,mint))
        root.addView(button("+ Criar widget"){ editor(WidgetConfig()) })
        root.addView(button("Permissões"){ permissions() })
        val pending = WidgetProvider.ids(this).filter { store.bound(it)==null }
        if(pending.isNotEmpty()) {
            root.addView(text("Widgets na tela inicial sem modelo",18,bold=true))
            pending.forEach { id ->
                root.addView(button("Configurar widget #$id") {
                    startActivity(Intent(this, ConfigureActivity::class.java)
                        .putExtra(AppWidgetManager.EXTRA_APPWIDGET_ID,id))
                })
            }
        }
        val list=store.all()
        if(list.isEmpty()) root.addView(text("Nenhum widget criado. Toque em Criar widget para começar.",16))
        list.forEach { c ->
            val card=LinearLayout(this).apply { orientation=LinearLayout.VERTICAL;background=shape(c.color);setPadding(dp(14),dp(12),dp(14),dp(8)) }
            card.addView(text(c.name,19,c.foreground,true))
            if(c.clock) card.addView(TextClock(this).apply { textSize=30f;setTextColor(c.foreground);format24Hour="HH:mm";format12Hour="HH:mm" })
            card.addView(text(Sources.content(this,c).ifBlank{"Widget sem conteúdo"},c.font,c.foreground))
            val bar=row()
            bar.addView(button("Editar"){ editor(c) },LinearLayout.LayoutParams(0,dp(48),1f))
            bar.addView(button("Adicionar"){ pin(c) },LinearLayout.LayoutParams(0,dp(48),1f))
            bar.addView(button("Excluir"){ confirmDelete(c) },LinearLayout.LayoutParams(0,dp(48),1f))
            card.addView(bar)
            root.addView(card,LinearLayout.LayoutParams(-1,-2).apply { topMargin=dp(12) })
        }
    }
    private fun confirmDelete(c:WidgetConfig) {
        AlertDialog.Builder(this).setTitle("Excluir modelo?").setMessage("Remova também da tela inicial os widgets vinculados a este modelo.").setNegativeButton("Cancelar",null).setPositiveButton("Excluir"){_,_->store.remove(c.key);WidgetProvider.refresh(this);home()}.show()
    }
    private fun permissions() {
        AlertDialog.Builder(this).setTitle("Permissões").setItems(arrayOf("Acesso às notificações e reprodução de mídia","Acesso à agenda do Android")) { _,which ->
            if(which==0) startActivity(Intent(Settings.ACTION_NOTIFICATION_LISTENER_SETTINGS))
            else requestPermissions(arrayOf(Manifest.permission.READ_CALENDAR),10)
        }.show()
    }
    private fun pin(c:WidgetConfig) {
        val m=AppWidgetManager.getInstance(this)
        if(!m.isRequestPinAppWidgetSupported) {
            Toast.makeText(this,"Adicione pelo menu de widgets da tela inicial e escolha este modelo. Se necessário, toque no widget para configurar.",Toast.LENGTH_LONG).show()
            return
        }
        val i=Intent(this,WidgetActions::class.java).setAction("pinned").putExtra("key",c.key)
        val flags=PendingIntent.FLAG_UPDATE_CURRENT or PendingIntent.FLAG_MUTABLE
        if(!m.requestPinAppWidget(ComponentName(this,WidgetProvider::class.java),null,PendingIntent.getBroadcast(this,c.key.hashCode(),i,flags))) {
            Toast.makeText(this,"Use o menu de widgets da tela inicial e escolha o modelo.",Toast.LENGTH_LONG).show()
        }
    }
    private fun widgetPicker() {
        editing=null
        layout()
        root.addView(text("Escolher widget",26,bold=true))
        val current=store.bound(configuring)
        if(current!=null) {
            root.addView(text("Modelo atual: ${current.name}",16,mint,true))
            root.addView(button("Manter modelo atual"){ bindAndFinish(current) })
            root.addView(button("Editar modelo atual"){ editor(current) })
        }
        val models=store.all()
        if(models.isNotEmpty()) {
            root.addView(text("Modelos salvos",18,bold=true))
            models.forEach { model ->
                root.addView(button(model.name){ bindAndFinish(model) })
            }
        } else {
            root.addView(text("Nenhum modelo salvo. Crie um para este widget.",16))
        }
        root.addView(button("+ Criar novo modelo"){ editor(WidgetConfig()) })
        root.addView(button("Cancelar"){ finish() })
    }
    private fun editor(initial:WidgetConfig) {
        editing=initial
        layout()
        root.addView(text("Editar widget",26,bold=true))
        if(configuring!=AppWidgetManager.INVALID_APPWIDGET_ID) {
            root.addView(button("Voltar aos modelos salvos"){ widgetPicker() })
        }
        var current=initial
        val preview=LinearLayout(this).apply { orientation=LinearLayout.VERTICAL;setPadding(dp(14),dp(14),dp(14),dp(14)) }
        val heading=text("",19,bold=true)
        val clock=TextClock(this).apply { textSize=28f;format24Hour="HH:mm";format12Hour="HH:mm" }
        val body=text("")
        preview.addView(heading);preview.addView(clock);preview.addView(body)
        root.addView(text("Prévia",14,mint,true));root.addView(preview)
        fun show() {
            preview.background=shape(current.color);heading.text=current.name;heading.setTextColor(current.foreground)
            clock.visibility=if(current.clock) View.VISIBLE else View.GONE;clock.setTextColor(current.foreground)
            body.text=Sources.content(this,current);body.textSize=current.font.toFloat();body.setTextColor(current.foreground)
        }
        fun edit(label:String,value:String,onChange:(String)->Unit) {
            root.addView(text(label,14,mint,true))
            val field=EditText(this).apply { setText(value);setTextColor(Color.WHITE);hint=label;setSingleLine(label!="Anotação") }
            field.addTextChangedListener(object:android.text.TextWatcher {
                override fun beforeTextChanged(s:CharSequence?,start:Int,count:Int,after:Int){}
                override fun onTextChanged(s:CharSequence?,start:Int,before:Int,count:Int){onChange(s.toString());show()}
                override fun afterTextChanged(s:android.text.Editable?){}
            })
            root.addView(field)
        }
        edit("Nome do widget",current.name){current=current.copy(name=it)}
        edit("Anotação",current.note){current=current.copy(note=it)}
        root.addView(text("Fontes de dados",20,bold=true))
        fun toggle(label:String,checked:Boolean,change:(Boolean)->Unit) {
            root.addView(CheckBox(this).apply {text=label;isChecked=checked;setOnCheckedChangeListener{_,v->change(v);show()} })
        }
        toggle("Relógio",current.clock){current=current.copy(clock=it)}
        toggle("Bateria e temperatura",current.battery){current=current.copy(battery=it)}
        toggle("Música e controles (Spotify e outros)",current.media){current=current.copy(media=it)}
        toggle("Próximo compromisso",current.calendar){current=current.copy(calendar=it)}
        toggle("Notificações de um aplicativo",current.notifications){current=current.copy(notifications=it)}
        root.addView(text("Notificações aparecem na tela inicial. Não selecione conteúdo privado se outras pessoas tiverem acesso ao aparelho.",13,mint))
        val apps=packageManager.queryIntentActivities(Intent(Intent.ACTION_MAIN).addCategory(Intent.CATEGORY_LAUNCHER),0)
            .map { it.activityInfo.packageName to it.loadLabel(packageManager).toString() }.distinctBy { it.first }.sortedBy { it.second.lowercase() }
        fun appPicker(label:String,selected:String,change:(String)->Unit) {
            root.addView(text(label,14,mint,true))
            val choices=listOf("" to "Nenhum")+apps
            val spin=Spinner(this).apply {
                adapter=ArrayAdapter(this@MainActivity,android.R.layout.simple_spinner_dropdown_item,choices.map{it.second})
                setSelection(choices.indexOfFirst{it.first==selected}.coerceAtLeast(0))
                onItemSelectedListener=object:AdapterView.OnItemSelectedListener {
                    override fun onNothingSelected(parent:AdapterView<*>?){}
                    override fun onItemSelected(parent:AdapterView<*>?,v:View?,pos:Int,id:Long){change(choices[pos].first);show()}
                }
            }
            root.addView(spin)
        }
        appPicker("Aplicativo das notificações",current.notificationPackage){current=current.copy(notificationPackage=it)}
        appPicker("Abrir ao tocar no título",current.shortcut){current=current.copy(shortcut=it)}
        root.addView(button("Configurar permissões"){permissions()})
        root.addView(text("Aparência",20,bold=true))
        val palette=listOf("Verde escuro" to 0x182524,"Preto" to 0x000000,"Azul" to 0x203657,"Creme" to 0xF5E5BC,"Cinza" to 0x424242)
        fun colors(label:String,choices:List<Pair<String,Int>>,set:(Int)->Unit) {
            root.addView(text(label,14,mint,true));root.addView(button("Escolher $label"){
                AlertDialog.Builder(this).setItems(choices.map{it.first}.toTypedArray()){_,which->set(choices[which].second);show()}.show()
            })
        }
        colors("cor de fundo",palette){current=current.copy(color=(current.color and 0xFF000000.toInt()) or it)}
        colors("cor do texto",listOf("Branco" to Color.WHITE,"Preto" to Color.BLACK,"Verde" to mint)){current=current.copy(foreground=it)}
        fun slider(label:String,max:Int,start:Int,change:(Int)->Unit) {
            val t=text(label,14,mint,true);root.addView(t)
            val s=SeekBar(this).apply { this.max=max;progress=start;setOnSeekBarChangeListener(object:SeekBar.OnSeekBarChangeListener {
                override fun onStartTrackingTouch(s:SeekBar?){}
                override fun onStopTrackingTouch(s:SeekBar?){}
                override fun onProgressChanged(s:SeekBar?,value:Int,fromUser:Boolean){change(value);show()}
            }) };root.addView(s)
        }
        slider("Opacidade do fundo",255,current.color ushr 24){current=current.copy(color=(it shl 24) or (current.color and 0xFFFFFF))}
        slider("Tamanho do texto",12,current.font-12){current=current.copy(font=12+it)}
        root.addView(button("Salvar widget") {
            current=current.copy(name=current.name.trim().ifBlank{"Meu widget"})
            store.save(current)
            if(configuring!=AppWidgetManager.INVALID_APPWIDGET_ID) bindAndFinish(current)
            else { WidgetProvider.refresh(this);home() }
        })
        root.addView(button("Cancelar"){if(configuring!=AppWidgetManager.INVALID_APPWIDGET_ID) finish() else home()})
        show()
    }
    private fun bindAndFinish(c:WidgetConfig) {
        if(configuring !in WidgetProvider.ids(this) || store.get(c.key)==null) {
            Toast.makeText(this,"Widget ou modelo indisponível. Tente novamente.",Toast.LENGTH_LONG).show()
            finish()
            return
        }
        store.bind(configuring,c.key)
        WidgetProvider.refresh(this)
        setResult(RESULT_OK,Intent().putExtra(AppWidgetManager.EXTRA_APPWIDGET_ID,configuring));finish()
    }
}
class ConfigureActivity:MainActivity()
