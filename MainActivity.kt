package com.pocketbuddy.twod

import android.app.Activity
import android.content.Intent
import android.net.Uri
import android.os.Bundle
import android.provider.Settings
import android.graphics.Color
import android.widget.*

class MainActivity : Activity() {
    private var photo: Uri? = null
    private lateinit var editor: HitboxEditor
    private lateinit var action: Spinner
    private lateinit var toggle: Switch
    private lateinit var size: SeekBar
    private lateinit var speed: SeekBar
    private lateinit var info: TextView
    private val orange = Color.rgb(232,125,53)
    private val dark = Color.rgb(91,55,34)

    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        val root = LinearLayout(this).apply {
            orientation=LinearLayout.VERTICAL; setPadding(18,20,18,20)
            setBackgroundColor(Color.rgb(255,247,237))
        }
        val scroll = ScrollView(this).apply { addView(root) }
        root.addView(TextView(this).apply {
            text="POCKET BUDDY 2D 🧡"; textSize=25f; setTextColor(dark)
            setTypeface(null,android.graphics.Typeface.BOLD)
        })
        root.addView(TextView(this).apply {
            text="Твоё изображение. Твои зоны. Твой питомец."
            textSize=14f; setTextColor(dark); setPadding(0,5,0,14)
        })
        root.addView(btn("Выбрать фото / PNG") { choosePhoto() })
        editor=HitboxEditor(this)
        root.addView(editor,LinearLayout.LayoutParams(-1,dp(260)).apply { topMargin=dp(12) })
        root.addView(label("1. Выдели область пальцем. Нажми на готовую область, чтобы выбрать её."))
        action=Spinner(this).apply {
            adapter=ArrayAdapter(this@MainActivity,android.R.layout.simple_spinner_dropdown_item,Actions.labels)
        }
        root.addView(label("2. Действие для выбранного хитбокса"))
        root.addView(action)
        action.onItemSelectedListener=object: android.widget.AdapterView.OnItemSelectedListener {
            override fun onNothingSelected(parent: android.widget.AdapterView<*>?) {}
            override fun onItemSelected(parent: android.widget.AdapterView<*>?,v: android.view.View?,pos:Int,id:Long) {
                editor.setSelectedAction(pos)
            }
        }
        val row=LinearLayout(this).apply { orientation=LinearLayout.HORIZONTAL }
        row.addView(btn("Удалить зону") { editor.deleteSelected(); updateInfo() },LinearLayout.LayoutParams(0,dp(48),1f))
        row.addView(btn("Очистить всё") { editor.clear(); updateInfo() },LinearLayout.LayoutParams(0,dp(48),1f).apply { leftMargin=dp(8) })
        root.addView(row)
        toggle=Switch(this).apply { text="Хитбоксы включены"; isChecked=true; setTextColor(dark) }
        root.addView(toggle)
        root.addView(label("Размер персонажа"))
        size=SeekBar(this).apply { max=180; progress=70 }
        root.addView(size)
        root.addView(label("Скорость передвижения"))
        speed=SeekBar(this).apply { max=10; progress=4 }
        root.addView(speed)
        root.addView(btn("ЗАПУСТИТЬ ПИТОМЦА 🐾") { launch() },LinearLayout.LayoutParams(-1,dp(54)).apply { topMargin=dp(14) })
        root.addView(btn("ОСТАНОВИТЬ ПИТОМЦА") { stopService(Intent(this,PetOverlayService::class.java)); info.text="Питомец остановлен." })
        info=TextView(this).apply { text="Хитбоксов: 0"; setTextColor(dark); setPadding(0,12,0,0) }
        root.addView(info)
        setContentView(scroll)
    }
    private fun updateInfo() { info.text="Хитбоксов: ${editor.count()} · Выбрана зона: ${if(editor.selectedIndex()>=0) editor.selectedIndex()+1 else "нет"}" }
    private fun label(s:String)=TextView(this).apply { text=s; textSize=13f; setTextColor(dark); setPadding(0,dp(10),0,dp(4)) }
    private fun btn(s:String, f:()->Unit)=Button(this).apply {
        text=s; isAllCaps=false; setTextColor(Color.WHITE); setBackgroundColor(orange)
        setOnClickListener { f(); updateInfo() }
    }
    private fun dp(v:Int)=(v*resources.displayMetrics.density).toInt()
    private fun choosePhoto() {
        val i=Intent(Intent.ACTION_OPEN_DOCUMENT).apply {
            type="image/*"; addCategory(Intent.CATEGORY_OPENABLE)
            addFlags(Intent.FLAG_GRANT_READ_URI_PERMISSION or Intent.FLAG_GRANT_PERSISTABLE_URI_PERMISSION)
        }
        startActivityForResult(i,22)
    }
    override fun onActivityResult(req:Int,res:Int,data:Intent?) {
        super.onActivityResult(req,res,data)
        if(req==22 && res==RESULT_OK) data?.data?.let {
            photo=it
            try { contentResolver.takePersistableUriPermission(it,Intent.FLAG_GRANT_READ_URI_PERMISSION) } catch(_:Exception){}
            editor.load(it); updateInfo()
        }
    }
    private fun launch() {
        val uri=photo
        if(uri==null) { info.text="Сначала загрузи 2D-фото или PNG."; return }
        if(!Settings.canDrawOverlays(this)) {
            info.text="Разреши Pocket Buddy показываться поверх других приложений."
            startActivity(Intent(Settings.ACTION_MANAGE_OVERLAY_PERMISSION,Uri.parse("package:$packageName")))
            return
        }
        val i=Intent(this,PetOverlayService::class.java).apply {
            putExtra("image",uri.toString())
            putExtra("zones",editor.allZones().joinToString(";"){it.encode()})
            putExtra("hitboxes",toggle.isChecked)
            putExtra("size",90+size.progress)
            putExtra("speed",speed.progress+1)
        }
        startService(i)
        info.text="Питомец запущен! Перетаскивай его по экрану."
    }
}
