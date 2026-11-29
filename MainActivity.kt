package com.geostamp.checkin

import android.Manifest
import android.content.Intent
import android.content.pm.PackageManager
import android.os.Build
import android.os.Bundle
import android.widget.ArrayAdapter
import androidx.activity.result.contract.ActivityResultContracts
import androidx.appcompat.app.AppCompatActivity
import androidx.core.content.ContextCompat
import androidx.lifecycle.lifecycleScope
import androidx.recyclerview.widget.LinearLayoutManager
import com.geostamp.checkin.data.CheckinDatabase
import com.geostamp.checkin.databinding.ActivityMainBinding
import com.geostamp.checkin.service.LocationCheckinService
import com.geostamp.checkin.util.CsvExporter
import kotlinx.coroutines.launch

class MainActivity : AppCompatActivity() {

    private lateinit var binding: ActivityMainBinding
    private lateinit var adapter: CheckinAdapter

    private val intervalOptions = listOf(5, 30, 60)

    private val requestPermissions = registerForActivityResult(
        ActivityResultContracts.RequestMultiplePermissions()
    ) { results ->
        val fineGranted = results[Manifest.permission.ACCESS_FINE_LOCATION] == true
        if (fineGranted) {
            maybeRequestBackgroundThenStart()
        } else {
            binding.statusSub.text = "Izin lokasi ditolak. Aplikasi tidak bisa mencatat tanpa izin ini."
        }
    }

    private val requestBackground = registerForActivityResult(
        ActivityResultContracts.RequestPermission()
    ) { _ -> startService() } // tetap jalan walau background ditolak; hanya akurat saat aplikasi dibuka

    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        binding = ActivityMainBinding.inflate(layoutInflater)
        setContentView(binding.root)

        adapter = CheckinAdapter()
        binding.list.layoutManager = LinearLayoutManager(this)
        binding.list.adapter = adapter

        binding.intervalSpinner.adapter = ArrayAdapter(
            this, android.R.layout.simple_spinner_dropdown_item,
            intervalOptions.map { "Tiap $it menit" }
        )
        binding.intervalSpinner.setSelection(1) // default 30 menit

        binding.bStart.setOnClickListener { onStartClicked() }
        binding.bStop.setOnClickListener { onStopClicked() }
        binding.bCsv.setOnClickListener {
            lifecycleScope.launch {
                val entries = CheckinDatabase.get(applicationContext).dao().getAllOnce()
                CsvExporter.shareCsv(this@MainActivity, entries)
            }
        }

        observeEntries()
        refreshRunningState()
    }

    override fun onResume() {
        super.onResume()
        refreshRunningState()
    }

    private fun refreshRunningState() {
        val running = LocationCheckinService.isRunning
        binding.bStart.isEnabled = !running
        binding.bStop.isEnabled = running
        binding.intervalSpinner.isEnabled = !running
        binding.statusDot.isSelected = running
        binding.statusTitle.text = if (running) "Aktif — mencatat berkala" else "Tidak aktif"
        binding.statusSub.text = if (running)
            "Lihat notifikasi untuk status check-in terakhir dan berikutnya."
        else
            "Tekan Mulai untuk mengaktifkan check-in berkala."
    }

    private fun onStartClicked() {
        val needed = mutableListOf(
            Manifest.permission.ACCESS_FINE_LOCATION,
            Manifest.permission.ACCESS_COARSE_LOCATION
        )
        if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.TIRAMISU) {
            needed += Manifest.permission.POST_NOTIFICATIONS
        }
        val missing = needed.filter {
            ContextCompat.checkSelfPermission(this, it) != PackageManager.PERMISSION_GRANTED
        }
        if (missing.isNotEmpty()) {
            requestPermissions.launch(missing.toTypedArray())
        } else {
            maybeRequestBackgroundThenStart()
        }
    }

    private fun maybeRequestBackgroundThenStart() {
        if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.Q) {
            val granted = ContextCompat.checkSelfPermission(
                this, Manifest.permission.ACCESS_BACKGROUND_LOCATION
            ) == PackageManager.PERMISSION_GRANTED
            if (!granted) {
                requestBackground.launch(Manifest.permission.ACCESS_BACKGROUND_LOCATION)
                return
            }
        }
        startService()
    }

    private fun startService() {
        val minutes = intervalOptions[binding.intervalSpinner.selectedItemPosition]
        val intent = Intent(this, LocationCheckinService::class.java)
            .setAction(LocationCheckinService.ACTION_START)
            .putExtra(LocationCheckinService.EXTRA_INTERVAL_MINUTES, minutes)
        ContextCompat.startForegroundService(this, intent)
        refreshRunningState()
    }

    private fun onStopClicked() {
        val intent = Intent(this, LocationCheckinService::class.java)
            .setAction(LocationCheckinService.ACTION_STOP)
        startService(intent)
        refreshRunningState()
    }

    private fun observeEntries() {
        lifecycleScope.launch {
            CheckinDatabase.get(applicationContext).dao().observeAll().collect { list ->
                adapter.submit(list)
                binding.count.text = list.size.toString()
            }
        }
    }
}
