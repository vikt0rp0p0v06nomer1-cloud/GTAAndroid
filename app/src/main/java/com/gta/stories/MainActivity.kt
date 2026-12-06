package com.gta.stories

import android.app.Activity
import android.content.Intent
import android.net.Uri
import android.os.Bundle
import android.view.View
import android.widget.*
import android.graphics.Color
import android.graphics.Typeface

class MainActivity : Activity() {
    private val pickImage = 71
    private val prefs by lazy { getSharedPreferences("gta_stories", MODE_PRIVATE) }
    private fun dp(v: Int) = (v * resources.displayMetrics.density + .5f).toInt()

    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        requestedOrientation = android.content.pm.ActivityInfo.SCREEN_ORIENTATION_SENSOR_LANDSCAPE
        window.decorView.systemUiVisibility = 5894 or 1024 or 512 or 4096
        renderMenu()
    }

    private fun renderMenu() {
        val root = LinearLayout(this).apply {
            orientation = LinearLayout.VERTICAL
            setPadding(dp(22), dp(16), dp(22), dp(16))
            background = android.graphics.drawable.GradientDrawable(
                android.graphics.drawable.GradientDrawable.Orientation.TL_BR,
                intArrayOf(0xff08090c.toInt(), 0xff25262b.toInt(), 0xff090a0d.toInt()))
        }
        val title = TextView(this).apply {
            text = "GRAND THEFT AUTO"
            textSize = 28f; gravity = 17; setTextColor(Color.WHITE)
            typeface = Typeface.create("sans-serif-condensed", Typeface.BOLD); letterSpacing = .12f
        }
        root.addView(title, LinearLayout.LayoutParams(-1, dp(52)))
        val sub = TextView(this).apply {
            text = "STORIES COLLECTION  •  PSP EDITION"
            textSize = 11f; gravity = 17; setTextColor(0xffb9b9bf.toInt()); letterSpacing = .2f
        }
        root.addView(sub, LinearLayout.LayoutParams(-1, dp(28)))
        val row = LinearLayout(this).apply { orientation = LinearLayout.HORIZONTAL; gravity = 17 }
        root.addView(row, LinearLayout.LayoutParams(-1, 0, 1f))
        val games = listOf(
            Triple("lcs", "LIBERTY CITY\nSTORIES", intArrayOf(0xff4a1018.toInt(),0xff10090d.toInt())),
            Triple("vcs", "VICE CITY\nSTORIES", intArrayOf(0xff31313b.toInt(),0xff15151c.toInt())),
            Triple("sindacco", "SINDACCO\nCHRONICLES", intArrayOf(0xff4a3b0b.toInt(),0xff171409.toInt()))
        )
        games.forEach { (key, name, colors) ->
            val panel = LinearLayout(this).apply {
                orientation = LinearLayout.VERTICAL; gravity = 17; setPadding(dp(10), dp(12), dp(10), dp(12))
                background = android.graphics.drawable.GradientDrawable(android.graphics.drawable.GradientDrawable.Orientation.TL_BR, colors).apply {
                    cornerRadius = dp(9).toFloat()
                    setStroke(dp(1), when(key) { "lcs" -> 0xffa52b3d.toInt(); "vcs" -> 0xff8e8ea9.toInt(); else -> 0xffd6b82f.toInt() })
                }
            }
            val lp = LinearLayout.LayoutParams(0, -1, 1f); lp.setMargins(dp(5), dp(8), dp(5), dp(8)); row.addView(panel, lp)
            val heading = TextView(this).apply { text = name; gravity = 17; textSize = 19f; setTextColor(Color.WHITE); typeface = Typeface.DEFAULT_BOLD }
            panel.addView(heading, LinearLayout.LayoutParams(-1, 0, 1f))
            val play = Button(this).apply { text = if (prefs.getString(key, null) == null) "ВЫБРАТЬ ISO / CSO" else "ИГРАТЬ"; isAllCaps = false }
            panel.addView(play, LinearLayout.LayoutParams(-1, dp(54)))
            play.setOnClickListener { activeGame = key; val saved = prefs.getString(key, null); if (saved == null) chooseImage() else launch(Uri.parse(saved)) }
            val change = TextView(this).apply { text = "ЗАМЕНИТЬ ОБРАЗ"; gravity = 17; textSize = 10f; setTextColor(0xffc4c4c9.toInt()) }
            panel.addView(change, LinearLayout.LayoutParams(-1, dp(30)))
            change.setOnClickListener { activeGame = key; chooseImage() }
        }
        val footer = TextView(this).apply {
            text = "ОБРАЗЫ ИГР НЕ ВСТРОЕНЫ • ВЫБЕРИТЕ СОБСТВЕННЫЙ PSP ISO/CSO"
            gravity = 17; textSize = 10f; setTextColor(0xff8c8d94.toInt())
        }
        root.addView(footer, LinearLayout.LayoutParams(-1, dp(24)))
        setContentView(root)
    }

    private var activeGame = "lcs"
    private fun chooseImage() {
        val intent = Intent(Intent.ACTION_OPEN_DOCUMENT).apply {
            addCategory(Intent.CATEGORY_OPENABLE); type = "*/*"
            putExtra(Intent.EXTRA_MIME_TYPES, arrayOf("application/octet-stream", "application/x-iso9660-image"))
            addFlags(Intent.FLAG_GRANT_READ_URI_PERMISSION or Intent.FLAG_GRANT_PERSISTABLE_URI_PERMISSION)
        }
        startActivityForResult(intent, pickImage)
    }

    override fun onActivityResult(requestCode: Int, resultCode: Int, data: Intent?) {
        super.onActivityResult(requestCode, resultCode, data)
        if (requestCode != pickImage || resultCode != RESULT_OK) return
        val uri = data?.data ?: return
        try { contentResolver.takePersistableUriPermission(uri, Intent.FLAG_GRANT_READ_URI_PERMISSION) } catch (_: Exception) {}
        prefs.edit().putString(activeGame, uri.toString()).apply()
        launch(uri)
    }

    private fun launch(uri: Uri) {
        val intent = Intent(this, GameActivity::class.java).apply {
            data = uri
            addFlags(Intent.FLAG_GRANT_READ_URI_PERMISSION)
        }
        startActivity(intent)
    }
}
