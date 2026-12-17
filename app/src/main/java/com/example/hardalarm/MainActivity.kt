package com.example.hardalarm

import android.Manifest
import android.annotation.SuppressLint
import android.app.AlarmManager
import android.app.AlertDialog
import android.bluetooth.BluetoothManager
import android.content.Context
import android.content.Intent
import android.content.pm.PackageManager
import android.net.Uri
import android.os.Build
import android.os.Bundle
import android.provider.OpenableColumns
import android.provider.Settings
import android.view.View
import android.widget.Button
import android.widget.ImageButton
import android.widget.TextView
import android.widget.TimePicker
import androidx.activity.result.contract.ActivityResultContracts
import androidx.appcompat.app.AppCompatActivity
import androidx.core.app.ActivityCompat
import androidx.core.content.ContextCompat
import java.util.Calendar

class MainActivity : AppCompatActivity() {

    private lateinit var info: TextView
    private val selectedDays = mutableSetOf<Int>()
    private var currentMusicUri: String? = null
    private var currentMusicName: String = "Стандартная мелодия"

    private val pickAudioLauncher = registerForActivityResult(
        ActivityResultContracts.OpenDocument()
    ) { uri: Uri? ->
        if (uri != null) {
            runCatching {
                contentResolver.takePersistableUriPermission(
                    uri, Intent.FLAG_GRANT_READ_URI_PERMISSION
                )
            }
            currentMusicUri = uri.toString()
            currentMusicName = getFileName(uri) ?: "Своя мелодия"
            info.text = "Мелодия будильника: $currentMusicName"
        }
    }

    private val pickSleepAudioLauncher = registerForActivityResult(
        ActivityResultContracts.OpenDocument()
    ) { uri: Uri? ->
        if (uri != null) {
            runCatching {
                contentResolver.takePersistableUriPermission(
                    uri, Intent.FLAG_GRANT_READ_URI_PERMISSION
                )
            }
            getSharedPreferences("hard_alarm", Context.MODE_PRIVATE)
                .edit()
                .putString("sleep_music_uri", uri.toString())
                .apply()
            AlarmService.startSleepMusic(this)
            info.text = "Сон 30 мин. запущен (${getFileName(uri) ?: "трек"})"
        }
    }

    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        setContentView(R.layout.activity_main)

        val picker = findViewById<TimePicker>(R.id.timePicker)
        picker.setIs24HourView(true)
        picker.hour = 8
        picker.minute = 0
        info = findViewById(R.id.info)

        findViewById<View>(R.id.rowMessage).setOnClickListener {
            startActivity(Intent(this, GoalsActivity::class.java))
        }

        findViewById<View>(R.id.rowMelody).setOnClickListener {
            pickAudioLauncher.launch(arrayOf("audio/*"))
        }

        findViewById<Button>(R.id.btnAllAlarms).setOnClickListener {
            startActivity(Intent(this, AlarmsListActivity::class.java))
        }

        findViewById<ImageButton>(R.id.btnAlarmSettings).setOnClickListener {
            openSettingsMenu()
        }
               findViewById<Button>(R.id.btnSet).setOnClickListener {
            requestRequiredPermissions()

            val am = getSystemService(Context.ALARM_SERVICE) as AlarmManager
            if (Build.VERSION.SDK_INT >= 31 && !am.canScheduleExactAlarms()) {
                info.text = "Дай разрешение на точные будильники и нажми ещё раз"
                startActivity(
                    Intent(Settings.ACTION_REQUEST_SCHEDULE_EXACT_ALARM, Uri.parse("package:$packageName"))
                )
                return@setOnClickListener
            }

            val newId = AlarmStorage.generateNextId(this)
            val newAlarm = AlarmItem(
                id = newId,
                hour = picker.hour,
                minute = picker.minute,
                days = selectedDays.toSet(),
                enabled = true,
                musicUri = currentMusicUri,
                musicName = currentMusicName
            )

            val ok = AlarmScheduler.schedule(this, picker.hour, picker.minute, selectedDays, newId)
            if (ok) {
                AlarmStorage.addOrUpdate(this, newAlarm)
                val totalCount = AlarmStorage.loadAll(this).size
                info.text = "Добавлен на %02d:%02d! Всего: $totalCount".format(picker.hour, picker.minute)
                selectedDays.clear()
                currentMusicUri = null
                currentMusicName = "Стандартная мелодия"
            } else {
                info.text = "Не удалось поставить будильник — проверь права"
            }
        }

        val stubTabs = listOf(R.id.tabTimer, R.id.tabStopwatch, R.id.tabWorldClock, R.id.tabWeather)
        stubTabs.forEach { tabId ->
            findViewById<Button>(tabId).setOnClickListener { btn ->
                info.text = "Раздел «${(btn as Button).text}» скоро появится!"
            }
        }
    }

    private fun openSettingsMenu() {
        val prefs = getSharedPreferences("hard_alarm", Context.MODE_PRIVATE)
        val currentStyle = prefs.getString("phase1_style", "NIGHT_CLOCK")
        val styleLabel = if (currentStyle == "SUNRISE") "Фаза 1: Световой рассвет" else "Фаза 1: Ночные часы"
        val sleepUri = prefs.getString("sleep_music_uri", null)

        val menuItems = arrayOf(
            "Дни недели повтора",
            styleLabel,
            "Маячок кровати (Bluetooth)",
            if (sleepUri != null) "Запустить сон 30 мин. (лёгкая музыка)" else "Выбрать музыку и запустить сон (30 мин.)",
            "Сменить музыку для сна",
            "Остановить музыку сна"
        )

        AlertDialog.Builder(this)
            .setTitle("Настройки будильника и сна")
            .setItems(menuItems) { _, which ->
                when (which) {
                    0 -> showDaysPickerDialog()
                    1 -> {
                        val next = if (currentStyle == "SUNRISE") "NIGHT_CLOCK" else "SUNRISE"
                        prefs.edit().putString("phase1_style", next).apply()
                        info.text = if (next == "SUNRISE") "Фаза 1: Световой рассвет" else "Фаза 1: Ночные часы"
                    }
                    2 -> showBeaconPickerDialog()
                    3 -> {
                        if (sleepUri != null) {
                            AlarmService.startSleepMusic(this)
                            info.text = "Режим сна запущен на 30 мин. (лёгкая музыка)"
                        } else {
                            pickSleepAudioLauncher.launch(arrayOf("audio/*"))
                        }
                    }
                    4 -> pickSleepAudioLauncher.launch(arrayOf("audio/*"))
                    5 -> {
                        AlarmService.stop(this)
                        info.text = "Музыка сна остановлена"
                    }
                }
            }
            .show()
    }

    private fun showDaysPickerDialog() {
        val dayNames = arrayOf("Пн", "Вт", "Ср", "Чт", "Пт", "Сб", "Вс")
        val dayCodes = intArrayOf(
            Calendar.MONDAY, Calendar.TUESDAY, Calendar.WEDNESDAY,
            Calendar.THURSDAY, Calendar.FRIDAY, Calendar.SATURDAY, Calendar.SUNDAY
        )
        val checked = BooleanArray(7) { i -> selectedDays.contains(dayCodes[i]) }

        AlertDialog.Builder(this)
            .setTitle("Дни недели")
            .setMultiChoiceItems(dayNames, checked) { _, which, isChecked ->
                if (isChecked) selectedDays.add(dayCodes[which])
                else selectedDays.remove(dayCodes[which])
            }
            .setPositiveButton("Готово", null)
            .show()
    }

    private fun requestRequiredPermissions() {
        val needed = mutableListOf<String>()
        if (Build.VERSION.SDK_INT >= 33 &&
            ContextCompat.checkSelfPermission(this, Manifest.permission.POST_NOTIFICATIONS) != PackageManager.PERMISSION_GRANTED
        ) {
            needed.add(Manifest.permission.POST_NOTIFICATIONS)
        }
        if (Build.VERSION.SDK_INT >= 31) {
            if (ContextCompat.checkSelfPermission(this, Manifest.permission.BLUETOOTH_SCAN) != PackageManager.PERMISSION_GRANTED) {
                needed.add(Manifest.permission.BLUETOOTH_SCAN)
            }
            if (ContextCompat.checkSelfPermission(this, Manifest.permission.BLUETOOTH_CONNECT) != PackageManager.PERMISSION_GRANTED) {
                needed.add(Manifest.permission.BLUETOOTH_CONNECT)
            }
        } else {
            if (ContextCompat.checkSelfPermission(this, Manifest.permission.ACCESS_FINE_LOCATION) != PackageManager.PERMISSION_GRANTED) {
                needed.add(Manifest.permission.ACCESS_FINE_LOCATION)
            }
        }
        if (needed.isNotEmpty()) {
            ActivityCompat.requestPermissions(this, needed.toTypedArray(), 101)
        }
    }

    @SuppressLint("MissingPermission")
    private fun showBeaconPickerDialog() {
        requestRequiredPermissions()
        val btManager = getSystemService(Context.BLUETOOTH_SERVICE) as? BluetoothManager
        val adapter = btManager?.adapter
        if (adapter == null || !adapter.isEnabled) {
            info.text = "Включи Bluetooth для выбора наушников-маячка"
            return
        }

        val devices = runCatching { adapter.bondedDevices?.toList() ?: emptyList() }.getOrDefault(emptyList())
        if (devices.isEmpty()) {
            info.text = "Нет сопряжённых Bluetooth-устройств"
            return
        }

        val names = devices.map { "${it.name ?: "Устройство"} (${it.address})" }.toTypedArray()
        AlertDialog.Builder(this)
            .setTitle("Выбери наушники у кровати")
            .setItems(names) { _, which ->
                val chosen = devices[which]
                getSharedPreferences("hard_alarm", Context.MODE_PRIVATE)
                    .edit()
                    .putString("bed_beacon_mac", chosen.address)
                    .putString("bed_beacon_name", chosen.name ?: chosen.address)
                    .apply()
                info.text = "Маячок кровати: ${chosen.name ?: chosen.address}"
            }
            .setNeutralButton("Отключить маячок") { _, _ ->
                getSharedPreferences("hard_alarm", Context.MODE_PRIVATE)
                    .edit()
                    .remove("bed_beacon_mac")
                    .remove("bed_beacon_name")
                    .apply()
                info.text = "Маячок кровати отключён"
            }
            .show()
    }

    private fun getFileName(uri: Uri): String? {
        var result: String? = null
        if (uri.scheme == "content") {
            contentResolver.query(uri, null, null, null, null)?.use { cursor ->
                if (cursor.moveToFirst()) {
                    val idx = cursor.getColumnIndex(OpenableColumns.DISPLAY_NAME)
                    if (idx >= 0) result = cursor.getString(idx)
                }
            }
        }
        return result ?: uri.lastPathSegment
    }
}
