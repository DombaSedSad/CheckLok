package com.geostamp.checkin.service

import android.app.Notification
import android.app.NotificationChannel
import android.app.NotificationManager
import android.app.PendingIntent
import android.app.Service
import android.content.Context
import android.content.Intent
import android.content.pm.ServiceInfo
import android.os.Build
import android.os.IBinder
import androidx.core.app.NotificationCompat
import com.geostamp.checkin.MainActivity
import com.geostamp.checkin.R
import com.geostamp.checkin.data.CheckinDatabase
import com.geostamp.checkin.data.CheckinEntry
import com.google.android.gms.location.CurrentLocationRequest
import com.google.android.gms.location.LocationServices
import com.google.android.gms.location.Priority
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.Job
import kotlinx.coroutines.SupervisorJob
import kotlinx.coroutines.cancel
import kotlinx.coroutines.delay
import kotlinx.coroutines.launch
import kotlinx.coroutines.tasks.await
import java.text.SimpleDateFormat
import java.util.Date
import java.util.Locale

/**
 * Service ini SENGAJA selalu terlihat. Android mewajibkan foreground service menampilkan
 * notifikasi permanen selama berjalan (notifikasi tidak bisa di-swipe dan tidak disembunyikan) —
 * supaya pemilik HP selalu tahu kalau lokasinya sedang dicatat. Berhenti hanya lewat tombol
 * "Hentikan" di notifikasi ini atau di dalam aplikasi, tidak ada jalur tersembunyi lain.
 */
class LocationCheckinService : Service() {

    companion object {
        const val ACTION_START = "com.geostamp.checkin.action.START"
        const val ACTION_STOP = "com.geostamp.checkin.action.STOP"
        const val EXTRA_INTERVAL_MINUTES = "extra_interval_minutes"
        const val CHANNEL_ID = "checkin_active_channel"
        const val NOTIF_ID = 1001

        var isRunning = false
            private set
    }

    private val job = SupervisorJob()
    private val scope = CoroutineScope(job)
    private var loopJob: Job? = null
    private var intervalMinutes = 30
    private var lastCheckinText = "Belum ada check-in"

    override fun onBind(intent: Intent?): IBinder? = null

    override fun onStartCommand(intent: Intent?, flags: Int, startId: Int): Int {
        when (intent?.action) {
            ACTION_STOP -> {
                stopSelf()
                return START_NOT_STICKY
            }
            else -> {
                intervalMinutes = intent?.getIntExtra(EXTRA_INTERVAL_MINUTES, 30) ?: 30
                createChannel()
                startForeground(NOTIF_ID, buildNotification("Memulai check-in pertama…"), serviceType())
                isRunning = true
                startLoop()
            }
        }
        return START_STICKY
    }

    override fun onDestroy() {
        isRunning = false
        loopJob?.cancel()
        scope.cancel()
        super.onDestroy()
    }

    private fun serviceType(): Int =
        if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.Q)
            ServiceInfo.FOREGROUND_SERVICE_TYPE_LOCATION else 0

    private fun startLoop() {
        loopJob?.cancel()
        loopJob = scope.launch {
            while (isRunning) {
                doCheckin()
                delay(intervalMinutes * 60_000L)
            }
        }
    }

    private suspend fun doCheckin() {
        val fused = LocationServices.getFusedLocationProviderClient(this)
        val entry = try {
            val loc = fused.getCurrentLocation(
                CurrentLocationRequest.Builder()
                    .setPriority(Priority.PRIORITY_HIGH_ACCURACY)
                    .build(),
                null
            ).await()
            CheckinEntry(
                timestampMillis = System.currentTimeMillis(),
                latitude = loc?.latitude,
                longitude = loc?.longitude,
                accuracyMeters = loc?.accuracy
            )
        } catch (_: SecurityException) {
            CheckinEntry(System.currentTimeMillis(), null, null, null)
        } catch (_: Exception) {
            CheckinEntry(System.currentTimeMillis(), null, null, null)
        }

        CheckinDatabase.get(applicationContext).dao().insert(entry)

        val time = SimpleDateFormat("HH:mm", Locale.getDefault()).format(Date(entry.timestampMillis))
        lastCheckinText = if (entry.latitude != null)
            "Check-in terakhir $time — ${"%.5f".format(entry.latitude)}, ${"%.5f".format(entry.longitude)}"
        else
            "Check-in terakhir $time — lokasi tidak tersedia"

        val nextTime = SimpleDateFormat("HH:mm", Locale.getDefault())
            .format(Date(System.currentTimeMillis() + intervalMinutes * 60_000L))
        updateNotification("$lastCheckinText. Berikutnya sekitar $nextTime.")
    }

    private fun createChannel() {
        if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.O) {
            val mgr = getSystemService(NotificationManager::class.java)
            val existing = mgr.getNotificationChannel(CHANNEL_ID)
            if (existing == null) {
                val channel = NotificationChannel(
                    CHANNEL_ID,
                    "Check-in lokasi aktif",
                    NotificationManager.IMPORTANCE_LOW
                ).apply {
                    description = "Notifikasi ini selalu tampil selama check-in lokasi berkala sedang berjalan."
                    setShowBadge(false)
                }
                mgr.createNotificationChannel(channel)
            }
        }
    }

    private fun buildNotification(status: String): Notification {
        val openAppIntent = PendingIntent.getActivity(
            this, 0, Intent(this, MainActivity::class.java),
            PendingIntent.FLAG_IMMUTABLE
        )
        val stopIntent = PendingIntent.getService(
            this, 0,
            Intent(this, LocationCheckinService::class.java).setAction(ACTION_STOP),
            PendingIntent.FLAG_IMMUTABLE
        )

        return NotificationCompat.Builder(this, CHANNEL_ID)
            .setSmallIcon(R.drawable.ic_notification_pin)
            .setContentTitle("Check-in lokasi sedang aktif")
            .setContentText(status)
            .setStyle(NotificationCompat.BigTextStyle().bigText(status))
            .setOngoing(true)
            .setOnlyAlertOnce(true)
            .setContentIntent(openAppIntent)
            .addAction(0, "Buka aplikasi", openAppIntent)
            .addAction(0, "Hentikan", stopIntent)
            .build()
    }

    private fun updateNotification(status: String) {
        val mgr = getSystemService(Context.NOTIFICATION_SERVICE) as NotificationManager
        mgr.notify(NOTIF_ID, buildNotification(status))
    }
}
