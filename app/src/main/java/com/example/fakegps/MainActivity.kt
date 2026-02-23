package com.example.fakegps

import android.Manifest
import android.app.AlertDialog
import android.app.AppOpsManager
import android.content.Intent
import android.content.pm.PackageManager
import android.location.Location
import android.location.LocationManager
import android.os.*
import android.provider.Settings
import android.widget.RadioGroup
import com.google.android.material.switchmaterial.SwitchMaterial
import android.widget.Toast
import androidx.appcompat.app.AppCompatActivity
import androidx.core.app.ActivityCompat

class MainActivity : AppCompatActivity() {

    private lateinit var locationManager: LocationManager
    private val handler = Handler(Looper.getMainLooper())

    private var isMocking = false

    // ==============================
    // 2 LOCATION CỐ ĐỊNH
    // ==============================
    private val location1 = Pair(20.9955339, 105.8512831)
    private val location2 = Pair(21.0193898, 105.8494054)

    private var currentLatitude = location1.first
    private var currentLongitude = location1.second

    private val providers = mutableListOf<String>()

    private val mockRunnable = object : Runnable {
        override fun run() {
            if (isMocking) {
                pushMockLocation()
                handler.postDelayed(this, 1000)
            }
        }
    }

    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        setContentView(R.layout.activity_main)

        locationManager = getSystemService(LOCATION_SERVICE) as LocationManager

        requestPermission()

        val switchMock = findViewById<SwitchMaterial>(R.id.switchMock)
        val radioGroup = findViewById<RadioGroup>(R.id.radioGroupLocation)

        // Chọn location
        radioGroup.setOnCheckedChangeListener { _, checkedId ->
            when (checkedId) {
                R.id.radioLocation1 -> {
                    currentLatitude = location1.first
                    currentLongitude = location1.second
                }
                R.id.radioLocation2 -> {
                    currentLatitude = location2.first
                    currentLongitude = location2.second
                }
            }
        }

        // Switch bật/tắt
        switchMock.setOnCheckedChangeListener { _, isChecked ->
            if (isChecked) {
                startMocking()
            } else {
                stopMocking()
            }
        }
    }

    override fun onResume() {
        super.onResume()
        if (!isMockLocationEnabled()) {
            showEnableMockDialog()
        }
    }

    // ==============================
    // Permission
    // ==============================
    private fun requestPermission() {
        if (ActivityCompat.checkSelfPermission(
                this,
                Manifest.permission.ACCESS_FINE_LOCATION
            ) != PackageManager.PERMISSION_GRANTED
        ) {
            ActivityCompat.requestPermissions(
                this,
                arrayOf(Manifest.permission.ACCESS_FINE_LOCATION),
                1
            )
        }
    }

    // ==============================
    // Mock check
    // ==============================
    private fun isMockLocationEnabled(): Boolean {
        val appOps = getSystemService(APP_OPS_SERVICE) as AppOpsManager
        val mode = appOps.checkOpNoThrow(
            AppOpsManager.OPSTR_MOCK_LOCATION,
            android.os.Process.myUid(),
            packageName
        )
        return mode == AppOpsManager.MODE_ALLOWED
    }

    private fun showEnableMockDialog() {
        AlertDialog.Builder(this)
            .setTitle("Mock Location chưa bật")
            .setMessage("Bạn cần chọn app này làm Mock Location App trong Developer Options.")
            .setCancelable(false)
            .setPositiveButton("Mở Developer Options") { _, _ ->
                try {
                    startActivity(Intent(Settings.ACTION_APPLICATION_DEVELOPMENT_SETTINGS))
                } catch (e: Exception) {
                    Toast.makeText(
                        this,
                        "Không mở được Developer Options",
                        Toast.LENGTH_LONG
                    ).show()
                }
            }
            .setNegativeButton("Huỷ", null)
            .show()
    }

    // ==============================
    // Start / Stop Mock
    // ==============================
    private fun startMocking() {

        if (!isMockLocationEnabled()) {
            showEnableMockDialog()
            return
        }

        tryAddProvider(LocationManager.GPS_PROVIDER)
        tryAddProvider(LocationManager.NETWORK_PROVIDER)

        if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.S) {
            tryAddProvider(LocationManager.FUSED_PROVIDER)
        }

        isMocking = true
        handler.post(mockRunnable)

        Toast.makeText(this, "Fake vị trí thành công", Toast.LENGTH_SHORT).show()
    }

    private fun stopMocking() {
        isMocking = false
        handler.removeCallbacks(mockRunnable)

        for (provider in providers) {
            try {
                locationManager.removeTestProvider(provider)
            } catch (_: Exception) {}
        }

        providers.clear()

        Toast.makeText(this, "Tắt fake vị trí", Toast.LENGTH_SHORT).show()
    }

    // ==============================
    // Provider setup
    // ==============================
    private fun tryAddProvider(name: String) {
        try {
            locationManager.addTestProvider(
                name,
                false, false, false, false,
                true, true, true,
                1, 1
            )
            locationManager.setTestProviderEnabled(name, true)
            providers.add(name)
        } catch (_: Exception) {}
    }

    private fun pushMockLocation() {
        for (provider in providers) {
            val location = Location(provider).apply {
                latitude = currentLatitude
                longitude = currentLongitude
                altitude = 3.0
                accuracy = 3f
                time = System.currentTimeMillis()
                elapsedRealtimeNanos = SystemClock.elapsedRealtimeNanos()
                speed = 0.01f
                bearing = 1f
            }

            locationManager.setTestProviderLocation(provider, location)
        }
    }
}