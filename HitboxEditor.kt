package com.pocketbuddy.twod

import android.content.Context
import android.graphics.*
import android.net.Uri
import android.view.MotionEvent
import android.view.View
import kotlin.math.min

class HitboxEditor(context: Context) : View(context) {
    private var bitmap: Bitmap? = null
    private val zones = mutableListOf<PetHitbox>()
    private var selected = -1
    private var drawing: RectF? = null
    private var downX = 0f
    private var downY = 0f
    private var imageRect = RectF()
    private val paint = Paint(Paint.ANTI_ALIAS_FLAG)

    fun load(uri: Uri) {
        bitmap = context.contentResolver.openInputStream(uri)?.use { BitmapFactory.decodeStream(it) }
        zones.clear(); selected = -1; invalidate()
    }
    fun allZones() = zones.map { it.copy() }
    fun count() = zones.size
    fun selectedIndex() = selected
    fun setSelectedAction(action: Int) {
        if (selected in zones.indices) zones[selected].action = action
        invalidate()
    }
    fun deleteSelected() {
        if (selected in zones.indices) zones.removeAt(selected)
        selected = -1; invalidate()
    }
    fun clear() { zones.clear(); selected = -1; invalidate() }

    private fun bounds(): RectF {
        val b = bitmap ?: return RectF()
        val scale = min(width.toFloat()/b.width, height.toFloat()/b.height)
        val w = b.width*scale; val h = b.height*scale
        return RectF((width-w)/2f,(height-h)/2f,(width+w)/2f,(height+h)/2f)
    }
    override fun onDraw(c: Canvas) {
        super.onDraw(c)
        c.drawColor(Color.rgb(255,250,244))
        imageRect = bounds()
        bitmap?.let { c.drawBitmap(it,null,imageRect,paint) }
        paint.style = Paint.Style.STROKE
        paint.strokeWidth = 3f
        zones.forEachIndexed { i,z ->
            paint.color = if (i == selected) Color.rgb(240,92,35) else Color.rgb(255,166,70)
            c.drawRect(toScreen(z),paint)
            paint.style = Paint.Style.FILL
            paint.textSize = 12f
            paint.color = Color.rgb(75,45,28)
            val sr = toScreen(z)
            c.drawText("${i+1}. ${Actions.labels[z.action]}",sr.left+4,sr.top+16,paint)
            paint.style = Paint.Style.STROKE
        }
        drawing?.let { paint.color = Color.rgb(220,70,40); c.drawRect(it,paint) }
        paint.style = Paint.Style.FILL
        if (bitmap == null) {
            paint.color = Color.DKGRAY; paint.textSize = 15f
            c.drawText("Здесь будет твоё 2D-изображение",16f,height/2f,paint)
        }
    }
    private fun toScreen(z: PetHitbox) = RectF(
        imageRect.left+z.l*imageRect.width(), imageRect.top+z.t*imageRect.height(),
        imageRect.left+z.r*imageRect.width(), imageRect.top+z.b*imageRect.height()
    )
    override fun onTouchEvent(e: MotionEvent): Boolean {
        when(e.action) {
            MotionEvent.ACTION_DOWN -> {
                downX=e.x; downY=e.y
                val hit = zones.indexOfLast { toScreen(it).contains(e.x,e.y) }
                if (hit >= 0) { selected=hit; drawing=null; invalidate(); return true }
                selected=-1
                drawing=RectF(e.x,e.y,e.x,e.y); invalidate(); return true
            }
            MotionEvent.ACTION_MOVE -> {
                drawing?.set(min(downX,e.x),min(downY,e.y),maxOf(downX,e.x),maxOf(downY,e.y))
                invalidate(); return true
            }
            MotionEvent.ACTION_UP -> {
                drawing?.let { r ->
                    if (r.width()>12 && r.height()>12 && imageRect.width()>0) {
                        val l=((r.left-imageRect.left)/imageRect.width()).coerceIn(0f,1f)
                        val t=((r.top-imageRect.top)/imageRect.height()).coerceIn(0f,1f)
                        val rr=((r.right-imageRect.left)/imageRect.width()).coerceIn(0f,1f)
                        val b=((r.bottom-imageRect.top)/imageRect.height()).coerceIn(0f,1f)
                        if (rr>l && b>t) { zones.add(PetHitbox(l,t,rr,b)); selected=zones.lastIndex }
                    }
                }
                drawing=null; invalidate(); return true
            }
        }
        return true
    }
}
