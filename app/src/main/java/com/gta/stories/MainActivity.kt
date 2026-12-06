package com.gta.stories

import android.app.Activity
import android.os.Bundle
import android.content.Intent
import android.net.Uri
import android.view.View
import android.widget.FrameLayout
import android.widget.VideoView
import android.media.MediaPlayer
import android.widget.Toast
import android.os.Handler
import android.os.Looper
import androidx.documentfile.provider.DocumentFile

class MainActivity : Activity() {
    private val pickFolder = 42
    private var selectedGame: Uri? = null
    private var launchStarted = false

    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        requestedOrientation = android.content.pm.ActivityInfo.SCREEN_ORIENTATION_SENSOR_LANDSCAPE
        window.decorView.systemUiVisibility =
            (View.SYSTEM_UI_FLAG_FULLSCREEN or View.SYSTEM_UI_FLAG_HIDE_NAVIGATION or
             View.SYSTEM_UI_FLAG_IMMERSIVE_STICKY or View.SYSTEM_UI_FLAG_LAYOUT_STABLE)

        selectedGame = getSharedPreferences("game", MODE_PRIVATE)
            .getString("uri", null)?.let { Uri.parse(it) }
        if (org.ppsspp.ppsspp.BuildConfig.IS_DUO) {
            showStartupSplash()
            return
        }
        if (selectedGame != null) launchSelectedGameWithIntro() else openFolderPicker()
    }

    // Universal intro playback powered by AndroidX Media3/ExoPlayer.
    // TextureView rendering + decoder fallback + aspect-aware scaling avoid the
    // black SurfaceView/VideoView output seen on some Android device decoders.
    // Universal intro playback powered by AndroidX Media3/ExoPlayer.
    // TextureView rendering + decoder fallback + aspect-aware scaling avoid the
    // black SurfaceView/VideoView output seen on some Android device decoders.
    private fun playIntroThenContinue(onFinished: () -> Unit = { continueAfterIntro() }) {
        val introFile = java.io.File(cacheDir, "psp_intro.mp4")
        try {
            // Copy the bundled video once; subsequent game launches reuse the cached file.
            if (!introFile.isFile || introFile.length() < 1024L) {
                assets.open("intro.mp4").use { input ->
                    java.io.FileOutputStream(introFile).use { output -> input.copyTo(output) }
                }
            }
            if (!introFile.isFile || introFile.length() < 1024L) {
                onFinished()
                return
            }
        } catch (_: Exception) {
            onFinished()
            return
        }

        // Use a plain TextureView as ExoPlayer's output surface. PlayerView does
        // not expose a public TextureView setter in this Media3 version.
        val textureView = android.view.TextureView(this)
        val root = FrameLayout(this).apply {
            setBackgroundColor(android.graphics.Color.BLACK)
            addView(textureView, FrameLayout.LayoutParams(
                FrameLayout.LayoutParams.MATCH_PARENT,
                FrameLayout.LayoutParams.MATCH_PARENT
            ))
        }
        setContentView(root)
        window.addFlags(android.view.WindowManager.LayoutParams.FLAG_KEEP_SCREEN_ON)

        var continued = false
        var prepared = false
        val handler = Handler(Looper.getMainLooper())
        val exoPlayer = try {
            androidx.media3.exoplayer.ExoPlayer.Builder(this)
                .setSeekBackIncrementMs(5000L)
                .setSeekForwardIncrementMs(5000L)
                .build()
        } catch (_: Exception) {
            window.clearFlags(android.view.WindowManager.LayoutParams.FLAG_KEEP_SCREEN_ON)
            onFinished()
            return
        }
        exoPlayer.setVideoTextureView(textureView)

        fun finishIntro() {
            if (continued || isFinishing || isDestroyed) return
            continued = true
            handler.removeCallbacksAndMessages(null)
            try {
                exoPlayer.clearVideoTextureView(textureView)
                exoPlayer.release()
            } catch (_: Exception) {}
            window.clearFlags(android.view.WindowManager.LayoutParams.FLAG_KEEP_SCREEN_ON)
            onFinished()
        }

        // Do not hang the launcher if a device decoder cannot initialize the stream.
        handler.postDelayed({ finishIntro() }, 45000L)
        exoPlayer.addListener(object : androidx.media3.common.Player.Listener {
            override fun onPlaybackStateChanged(playbackState: Int) {
                if (playbackState == androidx.media3.common.Player.STATE_READY) prepared = true
                if (playbackState == androidx.media3.common.Player.STATE_ENDED) finishIntro()
            }

            override fun onPlayerError(error: androidx.media3.common.PlaybackException) {
                finishIntro()
            }
        })
        try {
            exoPlayer.setMediaItem(
                androidx.media3.common.MediaItem.fromUri(Uri.fromFile(introFile))
            )
            exoPlayer.prepare()
            exoPlayer.playWhenReady = true
        } catch (_: Exception) {
            finishIntro()
        }
    }

    private fun launchSelectedGameWithIntro() {
        if (selectedGame == null) { openFolderPicker(); return }
        val prefsName = "gta_audio_video_" + collectionGame
        val introEnabled = getSharedPreferences(prefsName, MODE_PRIVATE)
            .getBoolean("introEnabled", true)
        if (introEnabled) playIntroThenContinue() else launchGame()
    }

    private fun continueAfterIntro() {
        if (selectedGame != null) launchGame() else openFolderPicker()
    }

    private var collectionGame = "lcs"
    private fun dp(v: Int): Int = (v * resources.displayMetrics.density + 0.5f).toInt()

    private fun showStartupSplash() {
        val root = android.widget.LinearLayout(this).apply {
            orientation = android.widget.LinearLayout.VERTICAL
            gravity = android.view.Gravity.CENTER
            setBackgroundColor(0xff080a0e.toInt())
        }
        val title = android.widget.TextView(this).apply {
            text = "GTA STORIES"
            setTextColor(0xfff0d7a1.toInt())
            textSize = 34f
            typeface = android.graphics.Typeface.create("sans-serif-condensed", android.graphics.Typeface.BOLD)
            gravity = android.view.Gravity.CENTER
            letterSpacing = .12f
        }
        root.addView(title, android.widget.LinearLayout.LayoutParams(-1, dp(58)))
        val subtitle = android.widget.TextView(this).apply {
            text = "LIBERTY CITY  •  VICE CITY  •  SINDACCO"
            setTextColor(0xffaeb4bd.toInt())
            textSize = 10f
            gravity = android.view.Gravity.CENTER
            letterSpacing = .14f
        }
        root.addView(subtitle, android.widget.LinearLayout.LayoutParams(-1, dp(28)))
        val progress = android.widget.ProgressBar(this, null, android.R.attr.progressBarStyleHorizontal).apply {
            isIndeterminate = true
            indeterminateTintList = android.content.res.ColorStateList.valueOf(0xffd7a85c.toInt())
        }
        val progressLp = android.widget.LinearLayout.LayoutParams(dp(190), dp(3))
        progressLp.topMargin = dp(25)
        root.addView(progress, progressLp)
        val status = android.widget.TextView(this).apply {
            text = "ЗАГРУЗКА КОЛЛЕКЦИИ…"
            setTextColor(0xff777f89.toInt())
            textSize = 9f
            gravity = android.view.Gravity.CENTER
        }
        val statusLp = android.widget.LinearLayout.LayoutParams(-1, dp(30))
        statusLp.topMargin = dp(9)
        root.addView(status, statusLp)
        setContentView(root)
        // The launcher splash is not the game intro. The cinematic plays only
        // after the user selects a specific title and presses PLAY.
        android.os.Handler(android.os.Looper.getMainLooper()).postDelayed({
            if (!isFinishing && !isDestroyed) showCollectionLauncher()
        }, 650)
    }
    private fun showCollectionLauncher() {
        val root = android.widget.LinearLayout(this).apply {
            orientation = android.widget.LinearLayout.VERTICAL
            setPadding(dp(14), dp(10), dp(14), dp(10))
            background = android.graphics.drawable.GradientDrawable(
                android.graphics.drawable.GradientDrawable.Orientation.TL_BR,
                intArrayOf(0xff08090b.toInt(), 0xff202126.toInt(), 0xff090a0c.toInt())
            )
        }
        val header = android.widget.TextView(this).apply {
            text = "GTA STORIES"
            setTextColor(0xfff0d7a1.toInt())
            textSize = 29f
            typeface = android.graphics.Typeface.create("sans-serif-condensed", android.graphics.Typeface.BOLD)
            gravity = android.view.Gravity.CENTER
            letterSpacing = .10f
            setShadowLayer(dp(5).toFloat(), 0f, dp(2).toFloat(), 0xff000000.toInt())
        }
        root.addView(header, android.widget.LinearLayout.LayoutParams(-1, dp(52)))
        val subtitle = android.widget.TextView(this).apply {
            text = "LIBERTY CITY • VICE CITY • SINDACCO"
            setTextColor(0xffc7c7c7.toInt()); textSize = 10f
            gravity = android.view.Gravity.CENTER; letterSpacing = .20f
        }
        root.addView(subtitle, android.widget.LinearLayout.LayoutParams(-1, dp(20)))
        val row = android.widget.LinearLayout(this).apply { orientation = android.widget.LinearLayout.HORIZONTAL }
        val rowLp = android.widget.LinearLayout.LayoutParams(-1, 0, 1f)
        rowLp.topMargin = dp(10); rowLp.bottomMargin = dp(10)
        root.addView(row, rowLp)

        fun panel(colors: IntArray): android.graphics.drawable.GradientDrawable =
            android.graphics.drawable.GradientDrawable(android.graphics.drawable.GradientDrawable.Orientation.TL_BR, colors).apply {
                cornerRadius = dp(10).toFloat()
                setStroke(dp(1), 0xff777777.toInt())
            }
        fun actionButton(label: String, primary: Boolean, accent: Int): android.widget.Button =
            android.widget.Button(this).apply {
                text = label; isAllCaps = false
                textSize = if (primary) 18f else 12f
                setTextColor(if (primary) android.graphics.Color.WHITE else accent)
                typeface = android.graphics.Typeface.create("sans-serif", android.graphics.Typeface.BOLD)
                background = android.graphics.drawable.GradientDrawable(
                    android.graphics.drawable.GradientDrawable.Orientation.TOP_BOTTOM,
                    if (primary) intArrayOf(0xff34363b.toInt(),0xff111215.toInt())
                    else intArrayOf(0xff292a2e.toInt(),0xff151619.toInt())
                ).apply { cornerRadius = dp(5).toFloat(); setStroke(dp(1), accent) }
                stateListAnimator = null; minHeight = 0; minimumHeight = 0
                setPadding(dp(3), dp(2), dp(3), dp(2))
            }
        fun addGame(key: String, title: String, accent: Int, colors: IntArray) {
            val col = android.widget.LinearLayout(this).apply {
                orientation = android.widget.LinearLayout.VERTICAL
                gravity = android.view.Gravity.CENTER
                setPadding(dp(6), dp(8), dp(6), dp(8))
                background = panel(colors)
            }
            row.addView(col, android.widget.LinearLayout.LayoutParams(0, -1, 1f))
            val crest = android.widget.TextView(this).apply {
                text = "GTA"
                setTextColor(accent); textSize = 25f
                typeface = android.graphics.Typeface.create("sans-serif-condensed", android.graphics.Typeface.BOLD_ITALIC)
                gravity = android.view.Gravity.CENTER
            }
            col.addView(crest, android.widget.LinearLayout.LayoutParams(-1, dp(42)))
            val edition = android.widget.TextView(this).apply {
                text = title; setTextColor(0xfff1f1f1.toInt()); textSize = 11f
                typeface = android.graphics.Typeface.DEFAULT_BOLD
                gravity = android.view.Gravity.CENTER; letterSpacing = .02f
            }
            col.addView(edition, android.widget.LinearLayout.LayoutParams(-1, dp(38)))
            col.addView(android.view.View(this), android.widget.LinearLayout.LayoutParams(1, 0, 1f))
            val play = actionButton("ИГРАТЬ", true, accent)
            col.addView(play, android.widget.LinearLayout.LayoutParams(-1, dp(54)))
            play.setOnClickListener {
                collectionGame = key
                selectedGame = getSharedPreferences("game", MODE_PRIVATE).getString("uri_" + key, null)?.let { Uri.parse(it) }
                getSharedPreferences("game", MODE_PRIVATE).edit().putString("selected_game", key).apply()
                if (selectedGame != null) launchSelectedGameWithIntro() else openFolderPicker()
            }
            val choose = actionButton("ВЫБРАТЬ ISO", false, accent)
            val chooseLp = android.widget.LinearLayout.LayoutParams(-1, dp(42))
            chooseLp.topMargin = dp(7); col.addView(choose, chooseLp)
            choose.setOnClickListener {
                collectionGame = key; selectedGame = null
                getSharedPreferences("game", MODE_PRIVATE).edit().putString("selected_game", key).apply()
                openFolderPicker()
            }
            val saved = getSharedPreferences("game", MODE_PRIVATE).getString("uri_" + key, null)
            val status = android.widget.TextView(this).apply {
                text = if (saved.isNullOrBlank()) "ОБРАЗ НЕ ВЫБРАН" else "ОБРАЗ СОХРАНЁН"
                setTextColor(if (saved.isNullOrBlank()) 0xffaaaaaa.toInt() else accent)
                textSize = 8f; gravity = android.view.Gravity.CENTER
            }
            col.addView(status, android.widget.LinearLayout.LayoutParams(-1, dp(23)))
        }
        addGame("lcs", "LIBERTY CITY STORIES", 0xffe04444.toInt(),
            intArrayOf(0xff260d10.toInt(),0xff10090b.toInt(),0xff1c1013.toInt()))
        val sep1 = android.view.View(this).apply { setBackgroundColor(0xff777777.toInt()) }
        row.addView(sep1, android.widget.LinearLayout.LayoutParams(dp(3), -1))
        addGame("vcs", "VICE CITY STORIES", 0xff57d9e8.toInt(),
            intArrayOf(0xff202b32.toInt(),0xff10171c.toInt(),0xff24242a.toInt()))
        val sep2 = android.view.View(this).apply { setBackgroundColor(0xff777777.toInt()) }
        row.addView(sep2, android.widget.LinearLayout.LayoutParams(dp(3), -1))
        addGame("sindacco", "SINDACCO CHRONICLES", 0xffffd22e.toInt(),
            intArrayOf(0xff30280d.toInt(),0xff151208.toInt(),0xff26200b.toInt()))

        val bottom = android.widget.LinearLayout(this).apply { orientation = android.widget.LinearLayout.HORIZONTAL }
        root.addView(bottom, android.widget.LinearLayout.LayoutParams(-1, dp(42)))
        val options = actionButton("ОПЦИИ", false, 0xffd5d5d5.toInt())
        bottom.addView(options, android.widget.LinearLayout.LayoutParams(0, -1, 1f))
        val exit = actionButton("ВЫХОД", false, 0xffd5d5d5.toInt())
        val exitLp = android.widget.LinearLayout.LayoutParams(0, -1, 1f)
        exitLp.leftMargin = dp(8); bottom.addView(exit, exitLp)
        options.setOnClickListener { showCollectionOptions() }
        exit.setOnClickListener { finishAffinity() }
        setContentView(root)
    }

    private fun showCollectionOptions() {
        val games = arrayOf("Liberty City Stories", "Vice City Stories", "Sindacco Chronicles")
        val keys = arrayOf("lcs", "vcs", "sindacco")
        android.app.AlertDialog.Builder(this)
            .setTitle("ОПЦИИ • GTA STORIES")
            .setItems(games) { _, which -> showGameOptions(keys[which], games[which]) }
            .setNegativeButton("ЗАКРЫТЬ", null)
            .show()
    }

    private fun showGameOptions(key: String, title: String) {
        val prefs = getSharedPreferences("gta_audio_video_" + key, MODE_PRIVATE)
        val buttonPrefs = getSharedPreferences("gta_audio_video", MODE_PRIVATE)
        val layoutPrefs = getSharedPreferences("gta_psp_layout", MODE_PRIVATE)
        val root = android.widget.LinearLayout(this).apply {
            orientation = android.widget.LinearLayout.VERTICAL
            setPadding(dp(18), dp(10), dp(18), dp(4))
        }
        val opacityLabel = android.widget.TextView(this).apply {
            text = "Прозрачность кнопок: " + (buttonPrefs.getFloat("controls_opacity", .82f) * 100).toInt() + "%"
            textSize = 13f
        }
        root.addView(opacityLabel)
        val opacity = android.widget.SeekBar(this).apply {
            max = 80
            progress = (buttonPrefs.getFloat("controls_opacity", .82f) * 100).toInt().minus(20).coerceIn(0,80)
        }
        root.addView(opacity)
        opacity.setOnSeekBarChangeListener(object : android.widget.SeekBar.OnSeekBarChangeListener {
            override fun onProgressChanged(seek: android.widget.SeekBar, value: Int, fromUser: Boolean) {
                opacityLabel.text = "Прозрачность кнопок: ${value + 20}%"
            }
            override fun onStartTrackingTouch(seek: android.widget.SeekBar) {}
            override fun onStopTrackingTouch(seek: android.widget.SeekBar) {}
        })
        fun toggle(label: String, keyName: String, default: Boolean): android.widget.CheckBox {
            val check = android.widget.CheckBox(this).apply {
                text = label; isChecked = prefs.getBoolean(keyName, default)
            }
            root.addView(check)
            return check
        }
        val intro = toggle("Видеозаставка перед игрой", "introEnabled", true)
        val stretch = toggle("Заполнять весь экран", "stretch", true)
        val immersive = toggle("Скрывать системные панели", "immersive", true)
        val fps = toggle("Показывать FPS", "showFps", false)
        val hideL = android.widget.CheckBox(this).apply { text = "Скрыть L"; isChecked = buttonPrefs.getBoolean("hide_l_button", buttonPrefs.getBoolean("hide_lr_buttons", false)) }
        root.addView(hideL)
        val note = android.widget.TextView(this).apply {
            text =  "Раскладка кнопок, их размер и расположение редактируются во время игры через кнопку «МЕНЮ». Настройки управления сохраняются локально."
            textSize = 11f; setTextColor(0xff777777.toInt()); setPadding(0,dp(8),0,0)
        }
        root.addView(note)
        android.app.AlertDialog.Builder(this)
            .setTitle("ОПЦИИ • " + title.uppercase())
            .setView(root)
            .setPositiveButton("СОХРАНИТЬ") { _, _ ->
                prefs.edit()
                    .putBoolean("introEnabled", intro.isChecked)
                    .putBoolean("stretch", stretch.isChecked)
                    .putBoolean("immersive", immersive.isChecked)
                    .putBoolean("showFps", fps.isChecked)
                    .apply()
                buttonPrefs.edit().putFloat("controls_opacity", (opacity.progress + 20) / 100f).putBoolean("hide_l_button", hideL.isChecked).apply()
                layoutPrefs.edit().putBoolean("shared_game_layout", true).apply()
            }
            .setNegativeButton("ОТМЕНА", null)
            .show()
    }
    private fun openFolderPicker() {
        val intent = Intent(Intent.ACTION_OPEN_DOCUMENT_TREE).apply {
            addFlags(Intent.FLAG_GRANT_READ_URI_PERMISSION or Intent.FLAG_GRANT_PERSISTABLE_URI_PERMISSION)
        }
        startActivityForResult(intent, pickFolder)
    }

    private fun findGameImage(folder: Uri): Uri? {
        val root = DocumentFile.fromTreeUri(this, folder) ?: return null
        val queue = java.util.ArrayDeque<Pair<DocumentFile, Int>>()
        queue.add(Pair(root, 0))
        var visited = 0
        val candidates = mutableListOf<DocumentFile>()
        while (queue.isNotEmpty() && visited < 3000) {
            val (dir, depth) = queue.removeFirst()
            if (!dir.isDirectory) continue
            for (child in dir.listFiles()) {
                visited++
                if (visited >= 3000) break
                if (child.isDirectory && depth < 5) queue.add(Pair(child, depth + 1))
                else if (child.isFile) {
                    val name = child.name?.lowercase() ?: continue
                    if (name.endsWith(".iso") || name.endsWith(".cso") || name.endsWith(".pbp")) candidates.add(child)
                }
            }
        }
        // Prefer this build's game when a selected folder contains multiple PSP images.
        fun titleRank(file: DocumentFile): Int {
            val name = file.name?.lowercase() ?: return 10
            return when (collectionGame) {
                "lcs" -> if ("liberty city" in name || "libertyc ity" in name || "lcs" in name) 0 else 10
                "vcs" -> if ("vice city" in name || "vicecity" in name || "vcs" in name) 0 else 10
                "sindacco" -> if ("sindacco" in name || "chronicles" in name) 0 else 10
                else -> 10
            }
        }
        return candidates.sortedWith(
            compareBy<DocumentFile> { titleRank(it) }
                .thenBy {
                    when (it.name?.substringAfterLast('.')?.lowercase()) {
                        "iso" -> 0
                        "cso" -> 1
                        "pbp" -> 2
                        else -> 3
                    }
                }
                .thenBy { it.name ?: "" }
        ).firstOrNull()?.uri
    }

    @Deprecated("Deprecated in Android API but supported for SAF result compatibility")
    override fun onActivityResult(requestCode: Int, resultCode: Int, data: Intent?) {
        super.onActivityResult(requestCode, resultCode, data)
        if (requestCode != pickFolder || resultCode != RESULT_OK) return
        val treeUri = data?.data ?: return
        val flags = data.flags and (Intent.FLAG_GRANT_READ_URI_PERMISSION or Intent.FLAG_GRANT_WRITE_URI_PERMISSION)
        try {
            contentResolver.takePersistableUriPermission(treeUri, flags)
        } catch (_: SecurityException) {
            Toast.makeText(this, "Не удалось сохранить доступ к папке", Toast.LENGTH_LONG).show()
            openFolderPicker()
            return
        }

        Toast.makeText(this, "Ищу образ игры…", Toast.LENGTH_SHORT).show()
        Thread {
            val gameUri = findGameImage(treeUri)
            runOnUiThread {
                if (gameUri != null) {
                    selectedGame = gameUri
                    getSharedPreferences("game", MODE_PRIVATE).edit()
                        .putString("tree_uri_" + collectionGame, treeUri.toString())
                        .putString("uri_" + collectionGame, gameUri.toString())
                        .putString("uri", gameUri.toString())
                        .putString("selected_game", collectionGame).apply()
                    launchSelectedGameWithIntro()
                } else {
                    Toast.makeText(this, "В папке не найден ISO / CSO / PBP", Toast.LENGTH_LONG).show()
                    openFolderPicker()
                }
            }
        }.start()
    }

    private fun launchGame() {
        if (launchStarted) return
        val uri = selectedGame ?: run { openFolderPicker(); return }
        launchStarted = true
        val intent = Intent(Intent.ACTION_VIEW).apply {
            setClassName(packageName, "com.gta.stories.GameActivity")
            addCategory(Intent.CATEGORY_DEFAULT)
            // PPSSPP's shortcut path is also used to register/preserve SAF URI grants.
            // Passing only Intent.data launches its UI but may leave the native loader without
            // a retained document grant on Android's Storage Access Framework.
            setDataAndType(uri, "application/octet-stream")
            putExtra(org.ppsspp.ppsspp.PpssppActivity.SHORTCUT_EXTRA_KEY, uri.toString())
            // Give PPSSPP its own writable memory-stick directory up front. This avoids
            // the first-run "choose PSP data folder" wizard and keeps saves inside this app.
            val pspData = java.io.File(filesDir, "PSP")
            pspData.mkdirs()
            putExtra(org.ppsspp.ppsspp.PpssppActivity.ARGS_EXTRA_KEY, "--memstick=${pspData.absolutePath} --skip-logo")
            clipData = android.content.ClipData.newRawUri("PSP game image", uri)
            addFlags(Intent.FLAG_GRANT_READ_URI_PERMISSION or Intent.FLAG_GRANT_PERSISTABLE_URI_PERMISSION)
        }
        try {
            startActivity(intent)
            if (!org.ppsspp.ppsspp.BuildConfig.IS_DUO) finish()
        } catch (e: Exception) {
            launchStarted = false
            Toast.makeText(this, "Не удалось запустить игру: " + e.message, Toast.LENGTH_LONG).show()
            openFolderPicker()
        }
    }
}
