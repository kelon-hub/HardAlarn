package com.example.hardalarm

import android.annotation.SuppressLint
import android.app.AlarmManager
import android.app.Notification
import android.app.NotificationChannel
import android.app.NotificationManager
import android.app.PendingIntent
import android.app.Service
import android.bluetooth.BluetoothDevice
import android.bluetooth.BluetoothGatt
import android.bluetooth.BluetoothGattCallback
import android.bluetooth.BluetoothManager
import android.bluetooth.BluetoothProfile
import android.content.BroadcastReceiver
import android.content.Context
import android.content.Intent
import android.content.IntentFilter
import android.content.pm.ServiceInfo
import android.media.AudioAttributes
import android.media.AudioDeviceInfo
import android.media.AudioManager
import android.media.MediaPlayer
import android.media.RingtoneManager
import android.net.Uri
import android.os.Build
import android.os.Handler
import android.os.IBinder
import android.os.Looper
import android.os.SystemClock
import androidx.core.app.NotificationCompat
import kotlin.math.roundToInt

class AlarmService : Service() {

    private var player: MediaPlayer? = null
    private val handler = Handler(Looper.getMainLooper())
    private var escalating = false
    private var phase = 1
    private var alarmId = -1
    private var destroyed = false
    private var currentVolume = 0.8f
    private var finishingCurrentSong = false

    private var targetBeaconMac: String? = null
    private var isNearBed = false
    private var btReceiverRegistered = false
    private var activeGatt: BluetoothGatt? = null

    private val resumeRunnable = Runnable {
        if (!destroyed) {
            forceSpeakerOutput()
            applyStreamVolume(currentVolume)
            play()
        }
    }

    private val finishSongGracefullyRunnable = Runnable {
        if (destroyed || phase != 3) return@Runnable
        cleanupBt()
        val p = player
        if (p != null && p.isPlaying) {
            finishingCurrentSong = true
            p.isLooping = false
            p.setOnCompletionListener {
                stopSelf()
            }
            handler.postDelayed({ stopSelf() }, 5 * 60_000L)
        } else {
            stopSelf()
        }
    }

    private val sleepFadeRunnable = object : Runnable {
        override fun run() {
            if (destroyed || phase != 4) return
            if (currentVolume > 0.05f) {
                currentVolume = (currentVolume - 0.03f).coerceAtLeast(0.02f)
                runCatching { player?.setVolume(currentVolume, currentVolume) }
                handler.postDelayed(this, 3 * 60_000L)
            }
        }
    }

    private val stopSleepRunnable = Runnable {
        stopSelf()
    }
        private val gattCallback = object : BluetoothGattCallback() {
        override fun onConnectionStateChange(gatt: BluetoothGatt, status: Int, newState: Int) {
            if (newState == BluetoothProfile.STATE_CONNECTED) {
                runCatching { gatt.readRemoteRssi() }
            }
        }

        override fun onReadRemoteRssi(gatt: BluetoothGatt, rssi: Int, status: Int) {
            if (status == BluetoothGatt.GATT_SUCCESS && phase == 3 && !destroyed && !finishingCurrentSong) {
                handleRssiUpdate(rssi)
            }
        }
    }

    private val btScanRunnable = object : Runnable {
        @SuppressLint("MissingPermission")
        override fun run() {
            if (destroyed || phase != 3 || finishingCurrentSong) return
            val btManager = getSystemService(Context.BLUETOOTH_SERVICE) as? BluetoothManager
            val adapter = btManager?.adapter
            if (adapter != null && adapter.isEnabled && !targetBeaconMac.isNullOrBlank()) {
                if (activeGatt == null) {
                    runCatching {
                        val dev = adapter.getRemoteDevice(targetBeaconMac)
                        activeGatt = dev.connectGatt(this@AlarmService, true, gattCallback)
                    }
                } else {
                    runCatching { activeGatt?.readRemoteRssi() }
                }
                if (!adapter.isDiscovering) {
                    runCatching { adapter.startDiscovery() }
                }
            }
            handler.postDelayed(this, 4_000L)
        }
    }

    private val btReceiver = object : BroadcastReceiver() {
        @SuppressLint("MissingPermission")
        override fun onReceive(context: Context, intent: Intent) {
            if (phase != 3 || destroyed || finishingCurrentSong) return
            if (BluetoothDevice.ACTION_FOUND == intent.action) {
                val device: BluetoothDevice? = if (Build.VERSION.SDK_INT >= 33) {
                    intent.getParcelableExtra(BluetoothDevice.EXTRA_DEVICE, BluetoothDevice::class.java)
                } else {
                    @Suppress("DEPRECATION")
                    intent.getParcelableExtra(BluetoothDevice.EXTRA_DEVICE)
                }
                val rssi = intent.getShortExtra(BluetoothDevice.EXTRA_RSSI, Short.MIN_VALUE).toInt()
                val mac = device?.address ?: return

                if (!targetBeaconMac.isNullOrBlank() && mac.equals(targetBeaconMac, ignoreCase = true)) {
                    handleRssiUpdate(rssi)
                }
            }
        }
    }

    private fun handleRssiUpdate(rssi: Int) {
        val near = rssi >= -64
        if (near != isNearBed) {
            isNearBed = near
            currentVolume = if (isNearBed) 1.0f else 0.2f
            forceSpeakerOutput()
            applyStreamVolume(currentVolume)
        }
    }

    override fun onBind(intent: Intent?): IBinder? = null

    override fun onStartCommand(intent: Intent?, flags: Int, startId: Int): Int {
        if (intent?.action == ACTION_MUTE) {
            handler.removeCallbacks(resumeRunnable)
            stopPlaying()
            handler.postDelayed(resumeRunnable, MUTE_MS)
            return START_STICKY
        }

        val newPhase = intent?.getIntExtra(EXTRA_PHASE, 1) ?: 1
        val newAlarmId = intent?.getIntExtra(EXTRA_ALARM_ID, -1) ?: -1

        if (player?.isPlaying == true && newPhase == phase && newAlarmId == alarmId) {
            broadcastVolume(currentVolume)
            return START_STICKY
        }

        if (newPhase != phase) {
            escalating = false
            finishingCurrentSong = false
            handler.removeCallbacksAndMessages(null)
            cleanupBt()
        }
        phase = newPhase
        alarmId = newAlarmId

        handler.removeCallbacks(resumeRunnable)

        if (phase == 3) {
            setupPhase3Locator()
            return START_STICKY
        }

        if (phase == 4) {
            setupPhase4SleepMusic()
            return START_NOT_STICKY
        }

        currentVolume = if (phase == 1) 0.8f else 0.3f
        startAsForeground("The Death Clocks", if (phase == 1) "Фаза 1: вставай" else "Фаза 2: реши 5 примеров")
        forceSpeakerOutput()
        applyStreamVolume(currentVolume)
        play()

        if (phase == 2) startEscalation()
        return START_STICKY
    }

    override fun onTaskRemoved(rootIntent: Intent?) {
        val prefs = getSharedPreferences("hard_alarm", Context.MODE_PRIVATE)
        val unresolvedId = prefs.getInt("unresolved_alarm_id", -1)
        val unresolvedPhase = prefs.getInt("unresolved_phase", 1)

        if (unresolvedId != -1) {
            val restartIntent = Intent(applicationContext, AlarmReceiver::class.java)
                .setAction(if (unresolvedPhase == 2) AlarmScheduler.ACTION_PHASE_2 else AlarmScheduler.ACTION_PHASE_1)
                .putExtra("alarm_id", unresolvedId)

            val pi = PendingIntent.getBroadcast(
                applicationContext, 7777, restartIntent,
                PendingIntent.FLAG_UPDATE_CURRENT or PendingIntent.FLAG_IMMUTABLE
            )
            val am = getSystemService(Context.ALARM_SERVICE) as AlarmManager
            am.setExactAndAllowWhileIdle(
                AlarmManager.ELAPSED_REALTIME_WAKEUP,
                SystemClock.elapsedRealtime() + 1000L,
                pi
            )
        }
        super.onTaskRemoved(rootIntent)
    }
        private fun setupPhase3Locator() {
        val prefs = getSharedPreferences("hard_alarm", Context.MODE_PRIVATE)
        targetBeaconMac = prefs.getString("bed_beacon_mac", null)
        val phase1Start = prefs.getLong("phase1_start_ms", System.currentTimeMillis())

        val fifteenMinDeadline = (phase1Start + 15 * 60_000L) - System.currentTimeMillis()
        val durationMs = minOf(10 * 60_000L, fifteenMinDeadline)

        if (durationMs <= 1000L) {
            stopSelf()
            return
        }

        isNearBed = false
        finishingCurrentSong = false
        currentVolume = 0.2f
        startAsForeground("Утренний плейлист + Локатор", "Играет до конца трека после 10–15 мин.")
        forceSpeakerOutput()
        applyStreamVolume(currentVolume)
        play()

        if (!targetBeaconMac.isNullOrBlank()) {
            if (!btReceiverRegistered) {
                runCatching {
                    registerReceiver(btReceiver, IntentFilter(BluetoothDevice.ACTION_FOUND))
                    btReceiverRegistered = true
                }
            }
            handler.post(btScanRunnable)
        }

        handler.postDelayed(finishSongGracefullyRunnable, durationMs)
    }

    private fun setupPhase4SleepMusic() {
        currentVolume = 0.3f
        startAsForeground("Режим сна (30 мин.)", "Лёгкая музыка с плавным затуханием...")
        playSleepTrack()
        handler.postDelayed(sleepFadeRunnable, 3 * 60_000L)
        handler.postDelayed(stopSleepRunnable, 30 * 60_000L)
    }

    private fun playSleepTrack() {
        if (destroyed) return
        stopPlaying()
        val prefs = getSharedPreferences("hard_alarm", Context.MODE_PRIVATE)
        val sleepUriStr = prefs.getString("sleep_music_uri", null)
        val customUri = sleepUriStr?.let { runCatching { Uri.parse(it) }.getOrNull() }
        val fallbackUri = RingtoneManager.getDefaultUri(RingtoneManager.TYPE_NOTIFICATION)
            ?: RingtoneManager.getDefaultUri(RingtoneManager.TYPE_RINGTONE)

        val uriToPlay = customUri ?: fallbackUri ?: return
        runCatching {
            player = MediaPlayer().apply {
                setDataSource(this@AlarmService, uriToPlay)
                setAudioAttributes(
                    AudioAttributes.Builder()
                        .setUsage(AudioAttributes.USAGE_MEDIA)
                        .setContentType(AudioAttributes.CONTENT_TYPE_MUSIC)
                        .build()
                )
                isLooping = true
                prepare()
                setVolume(currentVolume, currentVolume)
                start()
            }
        }
    }

    private fun forceSpeakerOutput() {
        val audio = getSystemService(Context.AUDIO_SERVICE) as AudioManager
        runCatching {
            @Suppress("DEPRECATION")
            audio.isSpeakerphoneOn = true
        }
        if (Build.VERSION.SDK_INT >= 28) {
            val speaker = audio.getDevices(AudioManager.GET_DEVICES_OUTPUTS)
                .firstOrNull { it.type == AudioDeviceInfo.TYPE_BUILTIN_SPEAKER }
            if (speaker != null) {
                runCatching { player?.setPreferredDevice(speaker) }
            }
        }
    }

    private fun applyStreamVolume(fraction: Float) {
        val audio = getSystemService(Context.AUDIO_SERVICE) as AudioManager
        val max = audio.getStreamMaxVolume(AudioManager.STREAM_ALARM)
        val target = (max * fraction).roundToInt().coerceIn(1, max)
        runCatching {
            audio.setStreamVolume(AudioManager.STREAM_ALARM, target, 0)
        }
        runCatching {
            player?.setVolume(fraction, fraction)
        }
        broadcastVolume(fraction)
    }

    private fun broadcastVolume(fraction: Float) {
        sendBroadcast(
            Intent("com.example.hardalarm.VOLUME_UPDATE")
                .setPackage(packageName)
                .putExtra("volume", fraction)
        )
    }

    private fun startAsForeground(titleText: String, contentText: String) {
        val nm = getSystemService(Context.NOTIFICATION_SERVICE) as NotificationManager
        nm.createNotificationChannel(
            NotificationChannel(CHANNEL_ID, "Будильник", NotificationManager.IMPORTANCE_HIGH)
        )

        val openIntent = Intent(this, AlarmActivity::class.java)
            .addFlags(Intent.FLAG_ACTIVITY_NEW_TASK or Intent.FLAG_ACTIVITY_SINGLE_TOP)
            .putExtra("phase", phase)
            .putExtra("alarm_id", alarmId)

        val fsPending = PendingIntent.getActivity(
            this, 999, openIntent,
            PendingIntent.FLAG_UPDATE_CURRENT or PendingIntent.FLAG_IMMUTABLE
        )

        val notif: Notification = NotificationCompat.Builder(this, CHANNEL_ID)
            .setSmallIcon(android.R.drawable.ic_lock_idle_alarm)
            .setContentTitle(titleText)
            .setContentText(contentText)
            .setOngoing(true)
            .setCategory(NotificationCompat.CATEGORY_ALARM)
            .apply {
                if (phase == 1 || phase == 2) setFullScreenIntent(fsPending, true)
            }
            .build()

        if (Build.VERSION.SDK_INT >= 29) {
            startForeground(NOTIF_ID, notif, ServiceInfo.FOREGROUND_SERVICE_TYPE_MEDIA_PLAYBACK)
        } else {
            startForeground(NOTIF_ID, notif)
        }
    }

    private fun play() {
        if (destroyed) return
        stopPlaying()

        val item = if (alarmId > 0) AlarmStorage.getById(this, alarmId) else null
        val customUri = item?.musicUri?.let { runCatching { Uri.parse(it) }.getOrNull() }
        val fallbackUri = RingtoneManager.getDefaultUri(RingtoneManager.TYPE_ALARM)
            ?: RingtoneManager.getDefaultUri(RingtoneManager.TYPE_RINGTONE)
            ?: RingtoneManager.getDefaultUri(RingtoneManager.TYPE_NOTIFICATION)

        val started = (customUri != null && tryPlayUri(customUri)) ||
            (fallbackUri != null && tryPlayUri(fallbackUri))

        if (!started && fallbackUri != null) {
            tryPlayUri(fallbackUri)
        }
        forceSpeakerOutput()
    }

    private fun tryPlayUri(uri: Uri): Boolean {
        return runCatching {
            player = MediaPlayer().apply {
                setDataSource(this@AlarmService, uri)
                setAudioAttributes(
                    AudioAttributes.Builder()
                        .setUsage(AudioAttributes.USAGE_ALARM)
                        .setContentType(AudioAttributes.CONTENT_TYPE_SONIFICATION)
                        .build()
                )
                isLooping = true
                prepare()
                setVolume(currentVolume, currentVolume)
                start()
            }
            player?.isPlaying == true
        }.getOrDefault(false)
    }

    private fun startEscalation() {
        if (escalating) return
        escalating = true
        val step = object : Runnable {
            override fun run() {
                if (destroyed || phase != 2) return
                if (currentVolume < 1.0f) {
                    currentVolume = (((currentVolume + 0.1f) * 10).roundToInt() / 10f)
                        .coerceAtMost(1.0f)
                    forceSpeakerOutput()
                    applyStreamVolume(currentVolume)
                    if (currentVolume < 1.0f) {
                        handler.postDelayed(this, STEP_MS)
                    }
                }
            }
        }
        handler.postDelayed(step, STEP_MS)
    }

    private fun stopPlaying() {
        player?.let { runCatching { it.stop() }; runCatching { it.release() } }
        player = null
    }

    @SuppressLint("MissingPermission")
    private fun cleanupBt() {
        if (btReceiverRegistered) {
            runCatching { unregisterReceiver(btReceiver) }
            btReceiverRegistered = false
        }
        runCatching {
            activeGatt?.disconnect()
            activeGatt?.close()
        }
        activeGatt = null
        val btManager = getSystemService(Context.BLUETOOTH_SERVICE) as? BluetoothManager
        runCatching {
            if (btManager?.adapter?.isDiscovering == true) {
                btManager.adapter.cancelDiscovery()
            }
        }
    }

    override fun onDestroy() {
        destroyed = true
        handler.removeCallbacksAndMessages(null)
        cleanupBt()
        stopPlaying()
        val audio = getSystemService(Context.AUDIO_SERVICE) as AudioManager
        @Suppress("DEPRECATION")
        runCatching { audio.isSpeakerphoneOn = false }
        super.onDestroy()
    }

    companion object {
        const val CHANNEL_ID = "hard_alarm"
        const val EXTRA_PHASE = "phase"
        const val EXTRA_ALARM_ID = "alarm_id"
        const val ACTION_MUTE = "com.example.hardalarm.MUTE"
        private const val NOTIF_ID = 2
        private const val STEP_MS = 30_000L
        private const val MUTE_MS = 20_000L

        fun start(context: Context, phase: Int, alarmId: Int = -1) {
            runCatching {
                context.startForegroundService(
                    Intent(context, AlarmService::class.java)
                        .putExtra(EXTRA_PHASE, phase)
                        .putExtra(EXTRA_ALARM_ID, alarmId)
                )
            }
        }

        fun startPhase3Locator(context: Context, alarmId: Int = -1) {
            start(context, 3, alarmId)
        }

        fun startSleepMusic(context: Context) {
            start(context, 4, -1)
        }

        fun muteTemporarily(context: Context) {
            runCatching {
                context.startService(
                    Intent(context, AlarmService::class.java).setAction(ACTION_MUTE)
                )
            }
        }

        fun stop(context: Context) {
            runCatching {
                context.stopService(Intent(context, AlarmService::class.java))
            }
        }
    }
}
