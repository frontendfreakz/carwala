package com.example.carwelcome

import android.animation.ValueAnimator
import android.app.Activity
import android.content.Context
import android.content.Intent
import android.graphics.*
import android.net.Uri
import android.os.*
import android.provider.Settings
import android.speech.tts.TextToSpeech
import android.view.*
import android.widget.*
import java.io.File
import java.util.Locale

class MainActivity : Activity() {
    private var tts: TextToSpeech? = null
    private val handler = Handler(Looper.getMainLooper())
    private val close = Runnable { finish() }

    override fun onCreate(b: Bundle?) {
        super.onCreate(b)
        if (Build.VERSION.SDK_INT >= 27) { setShowWhenLocked(true); setTurnScreenOn(true) }
        val s = Intent(this, CarService::class.java)
        if (Build.VERSION.SDK_INT >= 26) startForegroundService(s) else startService(s)
        show(intent)
    }

    override fun onNewIntent(i: Intent) { super.onNewIntent(i); setIntent(i); show(i) }

    private fun show(i: Intent) {
        handler.removeCallbacks(close)
        val box = LinearLayout(this).apply {
            orientation = LinearLayout.VERTICAL; gravity = Gravity.CENTER
            setBackgroundColor(Color.BLACK)
        }
        box.addView(CarView(this), LinearLayout.LayoutParams(-1, 0, 1f))
        fun text(t: String, size: Float, color: Int) = box.addView(TextView(this).apply {
            text = t; textSize = size; setTextColor(color); gravity = Gravity.CENTER
            alpha = 0f; animate().alpha(1f).setStartDelay(1500).setDuration(800)
        })
        val prefs = getSharedPreferences("car", Context.MODE_PRIVATE)
        val name = prefs.getString("name", "") ?: ""
        val logo = BitmapFactory.decodeFile(File(filesDir, "logo").path)
        if (logo != null) box.addView(ImageView(this).apply {
            setImageBitmap(logo); adjustViewBounds = true
            alpha = 0f; scaleX = 0f; scaleY = 0f; rotationY = -360f
            animate().alpha(1f).scaleX(1f).scaleY(1f).rotationY(0f).setStartDelay(800).setDuration(1500)
                .setInterpolator(android.view.animation.OvershootInterpolator())
        }, LinearLayout.LayoutParams(-2, (80 * resources.displayMetrics.density).toInt()))
        text("Welcome to Maruti Swift", 36f, Color.WHITE)
        if (name.isNotEmpty()) text(name, 32f, Color.CYAN)
        text("Please wear your seat belts", 24f, Color.YELLOW)

        if (!Settings.canDrawOverlays(this)) {
            box.addView(Button(this).apply {
                text = "Auto-start ke liye permission dein"
                setOnClickListener {
                    startActivity(Intent(Settings.ACTION_MANAGE_OVERLAY_PERMISSION,
                        Uri.parse("package:$packageName")))
                }
            })
        }
        if (!i.getBooleanExtra("auto", false)) {
            val input = EditText(this).apply {
                hint = "Apna naam likhein"; setText(name); setSingleLine()
                setTextColor(Color.WHITE); setHintTextColor(Color.GRAY); gravity = Gravity.CENTER
            }
            box.addView(input, LinearLayout.LayoutParams(-1, -2))
            box.addView(Button(this).apply {
                this.text = "Naam save karein"
                setOnClickListener {
                    prefs.edit().putString("name", input.text.toString().trim()).apply()
                    show(intent)
                }
            })
            box.addView(Button(this).apply {
                this.text = "Logo image chunein"
                setOnClickListener {
                    try {
                        startActivityForResult(Intent(Intent.ACTION_GET_CONTENT).setType("image/*"), 1)
                    } catch (e: Exception) {
                        Toast.makeText(context, "File picker nahi mila", Toast.LENGTH_LONG).show()
                    }
                }
            })
        }
        setContentView(box)
        speak(name)
        if (i.getBooleanExtra("auto", false)) handler.postDelayed(close, 8000)
    }

    override fun onActivityResult(req: Int, result: Int, data: Intent?) {
        val uri = data?.data ?: return
        if (req != 1 || result != RESULT_OK) return
        contentResolver.openInputStream(uri)?.use { input ->
            File(filesDir, "logo").outputStream().use { input.copyTo(it) }
        }
        show(intent)
    }

    private fun speak(name: String) {
        tts?.shutdown()
        tts = TextToSpeech(this) { status ->
            if (status == TextToSpeech.SUCCESS) {
                tts?.language = Locale("en", "IN")
                handler.postDelayed({
                    tts?.speak("Welcome to Maruti Swift, $name. Please wear your seat belts.",
                        TextToSpeech.QUEUE_FLUSH, null, "hi")
                }, 1500)
            }
        }
    }

    override fun onDestroy() { handler.removeCallbacksAndMessages(null); tts?.shutdown(); super.onDestroy() }
}

// Animated car: left se aati hai, pahiye ghoomte hain
class CarView(c: Context) : View(c) {
    private val p = Paint(Paint.ANTI_ALIAS_FLAG)
    private var t = 0f
    private val anim = ValueAnimator.ofFloat(0f, 1f).apply {
        duration = 2000
        addUpdateListener { t = it.animatedValue as Float; invalidate() }
    }

    override fun onAttachedToWindow() { super.onAttachedToWindow(); anim.start() }
    override fun onDetachedFromWindow() { anim.cancel(); super.onDetachedFromWindow() }

    override fun onDraw(cv: Canvas) {
        val k = minOf(width / 400f, height / 200f)
        cv.translate(width / 2f - 200 * k - (1 - t) * width, height / 2f - 100 * k)
        cv.scale(k, k)
        p.style = Paint.Style.FILL
        p.color = Color.WHITE
        cv.drawRoundRect(RectF(45f, 88f, 360f, 150f), 28f, 28f, p)
        cv.drawPath(Path().apply {
            moveTo(55f, 95f); lineTo(75f, 45f); quadTo(170f, 22f, 245f, 45f); lineTo(310f, 92f); close()
        }, p)
        p.color = Color.rgb(60, 90, 120)
        cv.drawPath(Path().apply {
            moveTo(88f, 86f); lineTo(100f, 52f); quadTo(175f, 36f, 236f, 52f); lineTo(285f, 86f); close()
        }, p)
        p.color = Color.WHITE
        cv.drawRect(172f, 42f, 182f, 88f, p)
        p.color = Color.YELLOW
        cv.drawCircle(350f, 110f, 9f, p)
        for (x in floatArrayOf(110f, 290f)) {
            p.color = Color.DKGRAY; cv.drawCircle(x, 150f, 34f, p)
            p.color = Color.LTGRAY; cv.drawCircle(x, 150f, 17f, p)
            cv.save(); cv.rotate(t * 1080, x, 150f)
            p.color = Color.BLACK; p.strokeWidth = 4f
            cv.drawLine(x - 17, 150f, x + 17, 150f, p); cv.drawLine(x, 133f, x, 167f, p)
            cv.restore()
        }
    }
}
