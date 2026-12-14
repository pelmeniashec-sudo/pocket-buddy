package com.pocketbuddy.twod

import android.app.*
import android.content.Intent
import android.graphics.PixelFormat
import android.graphics.drawable.Drawable
import android.net.Uri
import android.os.*
import android.view.*
import android.widget.ImageView
import android.widget.Toast
import kotlin.math.abs

class PetOverlayService: Service() {
    private lateinit var wm:WindowManager
    private var pet:ImageView?=null
    private var lp:WindowManager.LayoutParams?=null
    private val handler=Handler(Looper.getMainLooper())
    private var zones=listOf<PetHitbox>()
    private var hitboxes=true
    private var sleeping=false
    private var vx=4
    private var vy=3
    private var size=160

    override fun onStartCommand(intent:Intent?,flags:Int,startId:Int):Int {
        if(intent?.action=="STOP") { stopSelf(); return START_NOT_STICKY }
        removePet()
        val uri=intent?.getStringExtra("image")?:return START_NOT_STICKY
        zones=intent.getStringExtra("zones").orEmpty().split(";").mapNotNull{PetHitbox.decode(it)}
        hitboxes=intent.getBooleanExtra("hitboxes",true)
        size=intent.getIntExtra("size",160).coerceIn(90,270)
        val speed=intent.getIntExtra("speed",5).coerceIn(1,11)
        vx=speed; vy=(speed*.7f).toInt().coerceAtLeast(1)
        makeNotification()
        wm=getSystemService(WINDOW_SERVICE) as WindowManager
        val drawable:Drawable?=contentResolver.openInputStream(Uri.parse(uri))?.use{Drawable.createFromStream(it,null)}
        val v=ImageView(this).apply { setImageDrawable(drawable); scaleType=ImageView.ScaleType.FIT_CENTER }
        val p=WindowManager.LayoutParams(dp(size),dp(size),
            WindowManager.LayoutParams.TYPE_APPLICATION_OVERLAY,
            WindowManager.LayoutParams.FLAG_NOT_FOCUSABLE or WindowManager.LayoutParams.FLAG_LAYOUT_IN_SCREEN,
            PixelFormat.TRANSLUCENT).apply { gravity=Gravity.TOP or Gravity.START; x=dp(30); y=dp(170) }
        var downX=0f; var downY=0f; var baseX=0; var baseY=0; var dragged=false
        v.setOnTouchListener { _,e ->
            when(e.action) {
                MotionEvent.ACTION_DOWN -> { downX=e.rawX; downY=e.rawY; baseX=p.x; baseY=p.y; dragged=false; true }
                MotionEvent.ACTION_MOVE -> {
                    val dx=e.rawX-downX; val dy=e.rawY-downY
                    if(abs(dx)>dp(5)||abs(dy)>dp(5)) dragged=true
                    if(dragged) { p.x=baseX+dx.toInt(); p.y=baseY+dy.toInt(); try{wm.updateViewLayout(v,p)}catch(_:Exception){} }
                    true
                }
                MotionEvent.ACTION_UP -> {
                    if(!dragged) {
                        val nx=(e.x/v.width).coerceIn(0f,1f)
                        val ny=(e.y/v.height).coerceIn(0f,1f)
                        val zone=if(hitboxes) zones.firstOrNull{it.contains(nx,ny)} else null
                        react(zone?.action ?: Actions.JUMP,v)
                    }
                    true
                }
                else -> true
            }
        }
        pet=v; lp=p; wm.addView(v,p); handler.post(loop)
        return START_STICKY
    }

    private fun makeNotification() {
        val channel="pocket_buddy_2d"
        if(Build.VERSION.SDK_INT>=26) {
            val nm=getSystemService(NOTIFICATION_SERVICE) as NotificationManager
            nm.createNotificationChannel(NotificationChannel(channel,"Pocket Buddy",NotificationManager.IMPORTANCE_LOW))
        }
        val stop=Intent(this,PetOverlayService::class.java).apply{action="STOP"}
        val pi=PendingIntent.getService(this,7,stop,PendingIntent.FLAG_UPDATE_CURRENT or
            (if(Build.VERSION.SDK_INT>=23) PendingIntent.FLAG_IMMUTABLE else 0))
        val n=if(Build.VERSION.SDK_INT>=26)
            Notification.Builder(this,channel).setSmallIcon(android.R.drawable.ic_menu_view)
                .setContentTitle("Pocket Buddy работает").setContentText("Твой 2D-питомец на экране.")
                .setOngoing(true).addAction(Notification.Action.Builder(null,"Остановить",pi).build()).build()
        else Notification.Builder(this).setSmallIcon(android.R.drawable.ic_menu_view).setContentTitle("Pocket Buddy работает").build()
        startForeground(19,n)
    }

    private fun react(action:Int,v:ImageView) {
        when(action) {
            Actions.SLEEP -> {
                sleeping=!sleeping
                v.animate().alpha(if(sleeping).45f else 1f).setDuration(250).start()
                Toast.makeText(this,if(sleeping)"Zzz…" else "Питомец проснулся!",Toast.LENGTH_SHORT).show()
            }
            Actions.WAVE -> v.animate().rotation(12f).setDuration(120).withEndAction {
                v.animate().rotation(-12f).setDuration(120).withEndAction{v.animate().rotation(0f).setDuration(120).start()}.start()
            }.start()
            Actions.WALK -> { vx=-vx; vy=-vy }
            Actions.NONE -> Unit
            else -> v.animate().translationY(-dp(36).toFloat()).setDuration(180).withEndAction{
                v.animate().translationY(0f).setDuration(180).start()
            }.start()
        }
    }
    private val loop=object:Runnable {
        override fun run() {
            val v=pet?:return; val p=lp?:return
            if(!sleeping) {
                val d=resources.displayMetrics
                p.x+=vx; p.y+=vy
                if(p.x<0||p.x>d.widthPixels-dp(size)) vx=-vx
                if(p.y<dp(25)||p.y>d.heightPixels-dp(size)-dp(90)) vy=-vy
                try{wm.updateViewLayout(v,p)}catch(_:Exception){return}
            }
            handler.postDelayed(this,55)
        }
    }
    private fun dp(v:Int)=(v*resources.displayMetrics.density).toInt()
    private fun removePet() {
        handler.removeCallbacks(loop)
        pet?.let{try{wm.removeView(it)}catch(_:Exception){}}
        pet=null; lp=null
    }
    override fun onDestroy(){removePet(); try{stopForeground(true)}catch(_:Exception){}; super.onDestroy()}
    override fun onBind(intent:Intent?):IBinder?=null
}
