package com.gta5.mobilelauncher

import android.app.AlertDialog
import android.content.Context
import android.content.Intent
import android.graphics.Color
import android.net.Uri
import android.os.Bundle
import android.view.View
import android.widget.Button
import android.widget.ImageView
import android.widget.TextView
import android.widget.Toast
import androidx.activity.result.contract.ActivityResultContracts
import androidx.appcompat.app.AppCompatActivity
import androidx.documentfile.provider.DocumentFile

class MainActivity : AppCompatActivity() {

    private lateinit var btnMainAction: Button
    private lateinit var btnTabOnline: Button
    private lateinit var btnTabStory: Button
    private lateinit var tvFolderPath: TextView
    private lateinit var tvStatusBadge: TextView
    private lateinit var tvModeDesc: TextView
    private lateinit var ivBackground: ImageView

    private var isOnlineMode = false
    private var savedFolderUri: String? = null

    // Системный выбор папки (Storage Access Framework)
    private val folderPickerLauncher = registerForActivityResult(
        ActivityResultContracts.OpenDocumentTree()
    ) { uri: Uri? ->
        if (uri != null) {
            // Закрепляем постоянные права на чтение выбранной папки
            contentResolver.takePersistableUriPermission(
                uri,
                Intent.FLAG_GRANT_READ_URI_PERMISSION or Intent.FLAG_GRANT_WRITE_URI_PERMISSION
            )
            saveGameFolder(uri.toString())
            updateLauncherState()
            Toast.makeText(this, "Папка GTA 5 успешно привязана!", Toast.LENGTH_SHORT).show()
        }
    }

    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        enableFullScreen()
        setContentView(R.layout.activity_main)

        btnMainAction = findViewById(R.id.btnMainAction)
        btnTabOnline = findViewById(R.id.btnTabOnline)
        btnTabStory = findViewById(R.id.btnTabStory)
        tvFolderPath = findViewById(R.id.tvFolderPath)
        tvStatusBadge = findViewById(R.id.tvStatusBadge)
        tvModeDesc = findViewById(R.id.tvModeDesc)
        ivBackground = findViewById(R.id.ivBackground)

        // Загружаем сохранённый путь при запуске
        val prefs = getSharedPreferences("gta_launcher_prefs", Context.MODE_PRIVATE)
        savedFolderUri = prefs.getString("game_folder_uri", null)

        updateLauncherState()
        setupClickListeners()
    }

    private fun updateLauncherState() {
        if (savedFolderUri.isNullOrEmpty()) {
            // ПЕРВЫЙ ЗАХОД: папки ещё нет
            btnMainAction.text = "НАЙТИ ПАПКУ GTA 5"
            btnMainAction.setBackgroundResource(R.drawable.btn_folder_gradient)
            tvFolderPath.text = "Путь: папка не выбрана"
            tvFolderPath.setTextColor(Color.parseColor("#F5A623"))
            tvStatusBadge.text = "HD • Ожидание папки"
        } else {
            // ПАПКА НАЙДЕНА: показываем кнопку ИГРАТЬ
            val docFile = DocumentFile.fromTreeUri(this, Uri.parse(savedFolderUri))
            val folderName = docFile?.name ?: "GTA5_Mobile"

            btnMainAction.text = if (isOnlineMode) "ИГРАТЬ В ОНЛАЙН" else "ИГРАТЬ"
            btnMainAction.setBackgroundResource(R.drawable.btn_play_gradient)
            tvFolderPath.text = "Папка: /$folderName (Готова к запуску)"
            tvFolderPath.setTextColor(Color.parseColor("#4CD964"))
            tvStatusBadge.text = "HD • Готово"
        }
    }

    private fun setupClickListeners() {
        // Главная кнопка: либо ищем папку, либо запускаем игру
        btnMainAction.setOnClickListener {
            if (savedFolderUri.isNullOrEmpty()) {
                folderPickerLauncher.launch(null)
            } else {
                launchGame()
            }
        }

        // Кнопка принудительной смены папки
        findViewById<Button>(R.id.btnChangeFolder).setOnClickListener {
            folderPickerLauncher.launch(null)
        }

        // Вкладка СЮЖЕТ
        btnTabStory.setOnClickListener {
            isOnlineMode = false
            btnTabStory.setBackgroundColor(Color.WHITE)
            btnTabStory.setTextColor(Color.BLACK)
            btnTabOnline.setBackgroundColor(Color.TRANSPARENT)
            btnTabOnline.setTextColor(Color.parseColor("#AAAAAA"))
            tvModeDesc.text = "Сюжетный режим • Лос-Сантос"
            updateLauncherState()
        }

        // Вкладка ОНЛАЙН
        btnTabOnline.setOnClickListener {
            isOnlineMode = true
            btnTabOnline.setBackgroundColor(Color.WHITE)
            btnTabOnline.setTextColor(Color.BLACK)
            btnTabStory.setBackgroundColor(Color.TRANSPARENT)
            btnTabStory.setTextColor(Color.parseColor("#AAAAAA"))
            tvModeDesc.text = "GTA Online • Мультиплеер и сессии"
            updateLauncherState()
        }

        // Кнопка MODS
        findViewById<Button>(R.id.btnMods).setOnClickListener {
            val mods = arrayOf("Меню спавна авто (Mod Menu)", "Улучшенные текстуры дорог", "Реалистичная физика")
            val checked = booleanArrayOf(true, false, false)
            AlertDialog.Builder(this)
                .setTitle("Менеджер модов GTA 5")
                .setMultiChoiceItems(mods, checked) { _, which, isChecked ->
                    checked[which] = isChecked
                }
                .setPositiveButton("Сохранить") { _, _ ->
                    Toast.makeText(this, "Настройки модов применены", Toast.LENGTH_SHORT).show()
                }
                .setNegativeButton("Отмена", null)
                .show()
        }

        // Кнопка НАСТРОЙКИ
        findViewById<Button>(R.id.btnSettings).setOnClickListener {
            val presets = arrayOf("Низкие (60 FPS)", "Средние (Баланс)", "Высокие (HD Графика)")
            AlertDialog.Builder(this)
                .setTitle("Настройки графики")
                .setItems(presets) { _, which ->
                    tvStatusBadge.text = "${presets[which]} • Готово"
                }
                .show()
        }
    }

    private fun launchGame() {
        val mode = if (isOnlineMode) "Online" else "Story"
        Toast.makeText(this, "Запуск GTA V ($mode) из выбранной папки...", Toast.LENGTH_LONG).show()

        // Здесь указывается packageName установленного движка/порта игры (например, com.rockstargames.gtav)
        val launchIntent = packageManager.getLaunchIntentForPackage("com.rockstargames.gtav")
        if (launchIntent != null) {
            launchIntent.putExtra("game_folder_uri", savedFolderUri)
            launchIntent.putExtra("launch_mode", mode)
            startActivity(launchIntent)
        } else {
            AlertDialog.Builder(this)
                .setTitle("Папка подключена")
                .setMessage("Путь к кэшу передан: $savedFolderUri\n\nДля прямого запуска установите основной игровой клиент или укажите его packageName в коде.")
                .setPositiveButton("ОК", null)
                .show()
        }
    }

    private fun saveGameFolder(uriString: String) {
        savedFolderUri = uriString
        getSharedPreferences("gta_launcher_prefs", Context.MODE_PRIVATE)
            .edit()
            .putString("game_folder_uri", uriString)
            .apply()
    }

    private fun enableFullScreen() {
        @Suppress("DEPRECATION")
        window.decorView.systemUiVisibility = (
            View.SYSTEM_UI_FLAG_IMMERSIVE_STICKY
            or View.SYSTEM_UI_FLAG_FULLSCREEN
            or View.SYSTEM_UI_FLAG_HIDE_NAVIGATION
        )
    }
}
