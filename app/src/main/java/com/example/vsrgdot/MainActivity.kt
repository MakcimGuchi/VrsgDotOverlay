package com.example.vsrgdot

import android.content.Context
import android.content.Intent
import android.graphics.Color
import android.net.Uri
import android.os.Build
import android.os.Bundle
import android.provider.Settings
import android.widget.Button
import android.widget.LinearLayout
import android.widget.ScrollView
import android.widget.SeekBar
import android.widget.TextView
import androidx.appcompat.app.AppCompatActivity

class MainActivity : AppCompatActivity() {

    private val prefs by lazy { getSharedPreferences("dot_prefs", Context.MODE_PRIVATE) }

    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)

        val metrics = resources.displayMetrics
        val screenW = metrics.widthPixels
        val screenH = metrics.heightPixels

        val scroll = ScrollView(this)
        val root = LinearLayout(this).apply {
            orientation = LinearLayout.VERTICAL
            setPadding(48, 48, 48, 48)
        }
        scroll.addView(root)

        val toggleBtn = Button(this).apply {
            text = if (OverlayService.isRunning) "Выключить точку" else "Включить точку"
            setOnClickListener {
                if (!Settings.canDrawOverlays(this@MainActivity)) {
                    startActivity(
                        Intent(
                            Settings.ACTION_MANAGE_OVERLAY_PERMISSION,
                            Uri.parse("package:$packageName")
                        )
                    )
                    return@setOnClickListener
                }

                if (OverlayService.isRunning) {
                    startService(Intent(this@MainActivity, OverlayService::class.java).apply {
                        action = OverlayService.ACTION_STOP
                    })
                    text = "Включить точку"
                } else {
                    val intent = Intent(this@MainActivity, OverlayService::class.java)
                    if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.O) {
                        startForegroundService(intent)
                    } else {
                        startService(intent)
                    }
                    text = "Выключить точку"
                }
            }
        }
        root.addView(toggleBtn)

        fun addSlider(label: String, key: String, min: Int, max: Int, defaultVal: Int) {
            val current = prefs.getInt(key, defaultVal)
            val titleView = TextView(this).apply {
                text = "$label: $current"
                setPadding(0, 32, 0, 8)
            }
            val seekBar = SeekBar(this).apply {
                this.max = max - min
                progress = (current - min).coerceIn(0, max - min)
                setOnSeekBarChangeListener(object : SeekBar.OnSeekBarChangeListener {
                    override fun onProgressChanged(sb: SeekBar?, p: Int, fromUser: Boolean) {
                        val value = p + min
                        titleView.text = "$label: $value"
                        prefs.edit().putInt(key, value).apply()
                        notifyOverlayUpdate()
                    }
                    override fun onStartTrackingTouch(sb: SeekBar?) {}
                    override fun onStopTrackingTouch(sb: SeekBar?) {}
                })
            }
            root.addView(titleView)
            root.addView(seekBar)
        }

        addSlider("Размер точки (px)", "size", 4, 120, 24)
        addSlider("Непрозрачность (%)", "alpha", 1, 100, 80)
        addSlider("Позиция X (px)", "pos_x", 0, screenW, screenW / 2)
        addSlider("Позиция Y (px)", "pos_y", 0, screenH, (screenH * 0.65).toInt())

        root.addView(TextView(this).apply {
            text = "Цвет точки"
            setPadding(0, 32, 0, 12)
        })

        val colorsRow = LinearLayout(this).apply { orientation = LinearLayout.HORIZONTAL }
        val colors = listOf(
            "Зел" to "#00FF88",
            "Бел" to "#FFFFFF",
            "Красн" to "#FF3B30",
            "Голуб" to "#00E5FF",
            "Жёлт" to "#FFD60A"
        )
        for ((name, hex) in colors) {
            val btn = Button(this).apply {
                text = name
                setTextColor(Color.parseColor(hex))
                layoutParams = LinearLayout.LayoutParams(0, LinearLayout.LayoutParams.WRAP_CONTENT, 1f)
                setOnClickListener {
                    prefs.edit().putString("color", hex).apply()
                    notifyOverlayUpdate()
                }
            }
            colorsRow.addView(btn)
        }
        root.addView(colorsRow)

        setContentView(scroll)
    }

    private fun notifyOverlayUpdate() {
        if (OverlayService.isRunning) {
            startService(Intent(this, OverlayService::class.java).apply {
                action = OverlayService.ACTION_UPDATE
            })
        }
    }
}
