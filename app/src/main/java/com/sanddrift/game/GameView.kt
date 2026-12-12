package com.sanddrift.game

import android.content.Context
import android.graphics.*
import android.view.MotionEvent
import android.view.View
import kotlin.math.*

class GameView(context: Context) : View(context) {
    private val p = Paint(Paint.ANTI_ALIAS_FLAG)
    private var carX = 0f
    private var carY = 0f
    private var angle = -Math.PI.toFloat() / 2f
    private var speed = 0f
    private var lastTime = System.nanoTime()
    private var joyPointer = -1
    private var brakePointer = -1
    private var joyX = 0f
    private var joyY = 0f
    private var brake = false
    private val tracks = ArrayList<Track>()
    private var initialized = false
    private var viewW = 1f
    private var viewH = 1f
    private var cameraX = 0f
    private var cameraY = 0f
    private val density = resources.displayMetrics.density
    private data class Track(val x: Float, val y: Float, val a: Float, var life: Float)

    private fun dp(v: Float) = v * density

    override fun onDraw(canvas: Canvas) {
        super.onDraw(canvas)
        val w = width.toFloat()
        val h = height.toFloat()
        if (!initialized) {
            viewW = w; viewH = h
            carX = 0f; carY = 0f
            initialized = true
        }
        val now = System.nanoTime()
        val dt = min(0.033f, (now - lastTime) / 1_000_000_000f)
        lastTime = now
        update(dt)
        drawWorld(canvas, w, h)
        drawTracks(canvas, w, h)
        drawCar(canvas, w, h)
        drawControls(canvas, w, h)
        postInvalidateOnAnimation()
    }

    private fun update(dt: Float) {
        if (brake) speed *= exp(-8.5f * dt)
        else {
            val throttle = -joyY
            if (throttle > 0.08f) speed += throttle * 125f * dt
            else if (throttle < -0.08f) speed += throttle * 78f * dt
            else speed *= exp(-1.25f * dt)
        }
        speed = speed.coerceIn(-48f, 160f)
        val turn = joyX * (0.25f + min(1f, abs(speed) / 45f))
        angle += turn * 2.0f * dt * if (speed >= 0f) 1f else -1f
        carX += cos(angle) * speed * dt
        carY += sin(angle) * speed * dt
        cameraX += (carX - cameraX) * min(1f, dt * 4f)
        cameraY += (carY - cameraY) * min(1f, dt * 4f)
        if (abs(speed) > 10f && tracks.size < 900) {
            tracks.add(Track(carX - cos(angle) * 13f, carY - sin(angle) * 13f, angle, 1f))
        }
        val it = tracks.iterator()
        while (it.hasNext()) {
            val t = it.next()
            t.life -= dt * 0.012f
            if (t.life <= 0f) it.remove()
        }
    }

    private fun shore(x: Float): Float =
        34f + sin(x * 0.0017f) * 36f + sin(x * 0.00055f + 2f) * 25f

    private fun sx(wx: Float, w: Float) = w / 2f + wx - cameraX
    private fun sy(wy: Float, h: Float) = h / 2f + wy - cameraY

    private fun drawWorld(c: Canvas, w: Float, h: Float) {
        val bg = LinearGradient(0f, 0f, 0f, h,
            intArrayOf(Color.rgb(13,103,119), Color.rgb(68,174,166), Color.rgb(220,198,145), Color.rgb(232,190,111)),
            floatArrayOf(0f, .34f, .405f, 1f), Shader.TileMode.CLAMP)
        p.shader = bg
        c.drawRect(0f, 0f, w, h, p)
        p.shader = null

        val path = Path()
        var x = -30f
        path.moveTo(x, sy(shore(cameraX + x - w/2f), h))
        while (x <= w + 30f) {
            path.lineTo(x, sy(shore(cameraX + x - w/2f), h))
            x += 8f
        }
        x = w + 30f
        while (x >= -30f) {
            path.lineTo(x, sy(shore(cameraX + x - w/2f), h) + dp(18f))
            x -= 8f
        }
        path.close()
        p.color = Color.rgb(222, 198, 145)
        c.drawPath(path, p)

        // Foamy wavelets
        p.color = Color.argb(110, 245, 255, 239)
        p.strokeWidth = dp(2f)
        val start = floor((cameraX - w/2f) / 135f).toInt()
        for (i in start..start + 18) {
            val wx = i * 135f
            val xx = sx(wx, w)
            val yy = sy(shore(wx), h) + dp(9f)
            c.drawLine(xx - dp(18f), yy, xx + dp(18f), yy - dp(3f), p)
        }
        // Sparse tufts of beach grass
        for (i in -2..9) {
            val wx = (floor((cameraX - w/2f) / 300f).toInt() + i) * 300f + 140f
            val xx = sx(wx, w)
            val yy = sy(shore(wx), h) + dp(280f)
            if (xx > -30 && xx < w + 30) {
                p.color = Color.rgb(145, 126, 76)
                p.strokeWidth = dp(2.5f)
                for (j in -1..2) {
                    c.drawLine(xx, yy, xx + j * dp(7f), yy - dp(24f + abs(j)*4f), p)
                }
            }
        }
    }

    private fun drawTracks(c: Canvas, w: Float, h: Float) {
        for (t in tracks) {
            val x = sx(t.x, w); val y = sy(t.y, h)
            p.color = Color.argb((t.life * 55).toInt().coerceIn(0,55), 91, 67, 39)
            p.strokeWidth = dp(3.5f)
            p.strokeCap = Paint.Cap.ROUND
            val len = dp(10f)
            c.drawLine(x, y, x - cos(t.a) * len, y - sin(t.a) * len, p)
        }
    }

    private fun drawCar(c: Canvas, w: Float, h: Float) {
        c.save()
        c.translate(w/2f, h/2f)
        c.rotate(Math.toDegrees(angle.toDouble()).toFloat())
        p.color = Color.argb(65, 30, 25, 18)
        c.drawOval(-dp(24f), -dp(10f), dp(29f), dp(18f), p)
        p.color = Color.rgb(35, 38, 39)
        c.drawRoundRect(-dp(21f), -dp(15f), -dp(9f), -dp(7f), dp(2f), dp(2f), p)
        c.drawRoundRect(dp(9f), -dp(15f), dp(21f), -dp(7f), dp(2f), dp(2f), p)
        c.drawRoundRect(-dp(21f), dp(7f), -dp(9f), dp(15f), dp(2f), dp(2f), p)
        c.drawRoundRect(dp(9f), dp(7f), dp(21f), dp(15f), dp(2f), dp(2f), p)
        p.color = Color.rgb(235, 237, 232)
        c.drawRoundRect(-dp(26f), -dp(11f), dp(26f), dp(11f), dp(6f), dp(6f), p)
        p.color = Color.rgb(100, 139, 145)
        c.drawRoundRect(-dp(11f), -dp(8f), dp(13f), dp(8f), dp(4f), dp(4f), p)
        p.color = Color.rgb(250, 248, 226)
        c.drawRect(dp(20f), -dp(7f), dp(25f), -dp(2f), p)
        c.drawRect(dp(20f), dp(2f), dp(25f), dp(7f), p)
        p.color = Color.rgb(55, 55, 55)
        c.drawRect(-dp(25f), -dp(7f), -dp(22f), dp(7f), p)
        c.restore()
    }

    private fun drawControls(c: Canvas, w: Float, h: Float) {
        val r = dp(65f)
        val cx = dp(88f)
        val cy = h - dp(88f)
        p.color = Color.argb(65, 10, 28, 32)
        c.drawCircle(cx, cy, r, p)
        p.color = Color.argb(155, 255, 255, 255)
        p.style = Paint.Style.STROKE; p.strokeWidth = dp(2f)
        c.drawCircle(cx, cy, r, p); p.style = Paint.Style.FILL
        p.color = Color.argb(225, 255, 255, 255)
        c.drawCircle(cx + joyX*r*.65f, cy + joyY*r*.65f, dp(27f), p)

        val bx = w - dp(83f); val by = h - dp(83f); val br = dp(48f)
        p.color = if (brake) Color.rgb(135,35,27) else Color.argb(220,185,54,40)
        c.drawCircle(bx, by, br, p)
        p.color = Color.WHITE; p.style = Paint.Style.STROKE; p.strokeWidth = dp(3f)
        c.drawCircle(bx, by, br, p); p.style = Paint.Style.FILL
        p.textAlign = Paint.Align.CENTER; p.typeface = Typeface.create("sans-serif-black", Typeface.BOLD)
        p.textSize = dp(13f); c.drawText("ТОРМОЗ", bx, by + dp(5f), p)
        p.textAlign = Paint.Align.LEFT
        p.color = Color.WHITE; p.textSize = dp(16f)
        c.drawText("SAND-DRIFT", dp(18f), dp(28f), p)
        p.textAlign = Paint.Align.RIGHT; p.textSize = dp(18f)
        c.drawText("${(abs(speed)*0.62f).roundToInt()} км/ч", w-dp(18f), dp(28f), p)
        p.textAlign = Paint.Align.LEFT
    }

    override fun onTouchEvent(event: MotionEvent): Boolean {
        val joyCx = dp(88f)
        val joyCy = height - dp(88f)
        val brakeCx = width - dp(83f)
        val brakeCy = height - dp(83f)
        val joyR = dp(80f)
        val brakeR = dp(65f)
        fun updateJoy(x: Float, y: Float) {
            val dx = x - joyCx; val dy = y - joyCy
            val len = max(1f, hypot(dx, dy))
            val scale = min(1f, joyR / len)
            joyX = (dx * scale / joyR).coerceIn(-1f,1f)
            joyY = (dy * scale / joyR).coerceIn(-1f,1f)
        }
        when (event.actionMasked) {
            MotionEvent.ACTION_DOWN, MotionEvent.ACTION_POINTER_DOWN -> {
                val i = event.actionIndex
                val x = event.getX(i); val y = event.getY(i); val id = event.getPointerId(i)
                if (hypot(x-brakeCx, y-brakeCy) < brakeR) { brakePointer = id; brake = true }
                else if (hypot(x-joyCx, y-joyCy) < joyR*1.6f || x < width*.42f) {
                    joyPointer = id; updateJoy(x,y)
                }
            }
            MotionEvent.ACTION_MOVE -> {
                for (i in 0 until event.pointerCount) {
                    val id = event.getPointerId(i)
                    if (id == joyPointer) updateJoy(event.getX(i), event.getY(i))
                }
            }
            MotionEvent.ACTION_UP, MotionEvent.ACTION_POINTER_UP, MotionEvent.ACTION_CANCEL -> {
                val i = if (event.actionMasked == MotionEvent.ACTION_CANCEL) 0 else event.actionIndex
                val id = if (event.actionMasked == MotionEvent.ACTION_CANCEL) -1 else event.getPointerId(i)
                if (id == joyPointer || id == -1) { joyPointer = -1; joyX = 0f; joyY = 0f }
                if (id == brakePointer || id == -1) { brakePointer = -1; brake = false }
            }
        }
        return true
    }
}
