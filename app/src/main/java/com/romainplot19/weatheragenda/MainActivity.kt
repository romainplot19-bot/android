package com.romainplot19.weatheragenda

import android.Manifest
import android.annotation.SuppressLint
import android.app.Activity
import android.content.pm.PackageManager
import android.os.Bundle
import android.util.Log
import android.widget.Button
import android.widget.EditText
import android.widget.TextView
import androidx.core.app.ActivityCompat
import androidx.core.content.ContextCompat
import com.google.android.gms.location.LocationServices
import com.google.android.gms.location.Priority

class MainActivity : Activity() {
    private lateinit var store: SettingsStore
    private lateinit var cityInput: EditText
    private lateinit var statusText: TextView

    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        setContentView(R.layout.activity_main)
        store = SettingsStore(this)
        cityInput = findViewById(R.id.city_input)
        statusText = findViewById(R.id.status_text)
        cityInput.setText(store.cityName.orEmpty())
        if (ContextCompat.checkSelfPermission(this, Manifest.permission.READ_CALENDAR) == PackageManager.PERMISSION_GRANTED) {
            store.calendarEnabled = true
        }

        findViewById<Button>(R.id.save_city_button).setOnClickListener { saveCity() }
        findViewById<Button>(R.id.location_button).setOnClickListener { useLocation() }
        findViewById<Button>(R.id.calendar_button).setOnClickListener { connectCalendar() }
        findViewById<Button>(R.id.repair_calendar_button).setOnClickListener { repairCalendarSync() }
        findViewById<Button>(R.id.diagnostic_button).setOnClickListener {
            statusText.text = "Lecture du diagnostic…"
            Thread {
                try {
                    val diagnostic = CalendarRepository(this).diagnostic()
                    runOnUiThread { statusText.text = diagnostic }
                } catch (exception: Exception) {
                    runOnUiThread { statusText.text = "Diagnostic impossible : ${exception.message}" }
                }
            }.start()
        }

        updateStatus()
        WidgetUpdateWorker.enqueue(this)
    }

    private fun saveCity() {
        val city = cityInput.text.toString().trim()
        if (city.isEmpty()) {
            statusText.text = "Saisissez une ville"
            return
        }
        statusText.text = "Recherche de $city…"
        Thread {
            try {
                val point = WeatherRepository().geocode(city)
                store.saveLocation(point.latitude, point.longitude, point.displayName)
                runOnUiThread {
                    statusText.text = "Ville enregistrée : ${point.displayName}"
                    WidgetUpdateWorker.enqueue(this@MainActivity)
                }
            } catch (exception: Exception) {
                runOnUiThread {
                    statusText.text = "Ville introuvable ou réseau indisponible"
                }
            }
        }.start()
    }

    private fun useLocation() {
        if (!hasLocationPermission()) {
            ActivityCompat.requestPermissions(
                this,
                arrayOf(
                    Manifest.permission.ACCESS_FINE_LOCATION,
                    Manifest.permission.ACCESS_COARSE_LOCATION
                ),
                REQUEST_LOCATION_PERMISSION
            )
            return
        }
        fetchLocation()
    }

    @SuppressLint("MissingPermission")
    private fun fetchLocation() {
        statusText.text = "Localisation en cours…"
        LocationServices.getFusedLocationProviderClient(this)
            .getCurrentLocation(Priority.PRIORITY_BALANCED_POWER_ACCURACY, null)
            .addOnSuccessListener { location ->
                if (location == null) {
                    statusText.text = "Position indisponible"
                } else {
                    store.saveLocation(location.latitude, location.longitude, "Ma position")
                    cityInput.setText("Ma position")
                    statusText.text = "Position enregistrée"
                    WidgetUpdateWorker.enqueue(this)
                }
            }
            .addOnFailureListener {
                statusText.text = "Localisation indisponible"
            }
    }

    private fun connectCalendar() {
        if (ContextCompat.checkSelfPermission(this, Manifest.permission.READ_CALENDAR) == PackageManager.PERMISSION_GRANTED) {
            store.calendarEnabled = true
            fetchCalendar()
            return
        }
        ActivityCompat.requestPermissions(
            this,
            arrayOf(Manifest.permission.READ_CALENDAR),
            REQUEST_CALENDAR_PERMISSION
        )
    }

    private fun fetchCalendar() {
        statusText.text = "Lecture de Google Agenda…"
        Thread {
            try {
                val event = CalendarRepository(this).nextEvent()
                runOnUiThread {
                    statusText.text = if (event == null) {
                        "Calendrier synchronisé · aucun événement à venir"
                    } else {
                        "Calendrier synchronisé · ${event.title}"
                    }
                    WidgetUpdateWorker.enqueue(this@MainActivity)
                }
            } catch (exception: Exception) {
                Log.e(TAG, "Calendar read failed", exception)
                val detail = exception.message ?: exception.javaClass.simpleName
                runOnUiThread {
                    statusText.text = "Lecture impossible : $detail"
                }
            }
        }.start()
    }

    private fun repairCalendarSync() {
        if (!hasWriteCalendarPermission()) {
            ActivityCompat.requestPermissions(
                this,
                arrayOf(Manifest.permission.WRITE_CALENDAR),
                REQUEST_WRITE_CALENDAR_PERMISSION
            )
            return
        }
        statusText.text = "Réparation de la synchro…"
        Thread {
            try {
                val repaired = CalendarRepository(this).repairSync()
                runOnUiThread {
                    statusText.text = if (repaired > 0) {
                        "Synchro réactivée pour $repaired calendrier. Ouvrez Google Agenda, laissez synchroniser, puis refaites le diagnostic."
                    } else {
                        "Aucun calendrier principal à réparer"
                    }
                    WidgetUpdateWorker.enqueue(this@MainActivity)
                }
            } catch (exception: Exception) {
                runOnUiThread { statusText.text = "Réparation impossible : ${exception.message}" }
            }
        }.start()
    }

    private fun hasWriteCalendarPermission(): Boolean {
        return ContextCompat.checkSelfPermission(
            this,
            Manifest.permission.WRITE_CALENDAR
        ) == PackageManager.PERMISSION_GRANTED
    }

    private fun hasLocationPermission(): Boolean {
        return ContextCompat.checkSelfPermission(
            this,
            Manifest.permission.ACCESS_FINE_LOCATION
        ) == PackageManager.PERMISSION_GRANTED || ContextCompat.checkSelfPermission(
            this,
            Manifest.permission.ACCESS_COARSE_LOCATION
        ) == PackageManager.PERMISSION_GRANTED
    }

    private fun updateStatus() {
        val location = if (store.hasLocation) {
            store.cityName ?: "Position enregistrée"
        } else {
            "Aucune ville configurée"
        }
        val calendar = if (store.calendarEnabled) {
            "Calendrier synchronisé"
        } else {
            "Calendrier non connecté"
        }
        statusText.text = "$location\n$calendar"
    }

    override fun onRequestPermissionsResult(
        requestCode: Int,
        permissions: Array<out String>,
        grantResults: IntArray
    ) {
        super.onRequestPermissionsResult(requestCode, permissions, grantResults)
        val granted = grantResults.isNotEmpty() && grantResults[0] == PackageManager.PERMISSION_GRANTED
        when (requestCode) {
            REQUEST_LOCATION_PERMISSION -> {
                if (granted && hasLocationPermission()) {
                    fetchLocation()
                } else {
                    statusText.text = "Autorisation de localisation refusée"
                }
            }
            REQUEST_CALENDAR_PERMISSION -> {
                store.calendarEnabled = granted
                if (granted) {
                    fetchCalendar()
                } else {
                    statusText.text = "Autorisation du calendrier refusée"
                }
            }
            REQUEST_WRITE_CALENDAR_PERMISSION -> {
                if (granted) {
                    repairCalendarSync()
                } else {
                    statusText.text = "Autorisation d’écriture calendrier refusée"
                }
            }
        }
    }

    private companion object {
        const val TAG = "MainActivity"
        const val REQUEST_LOCATION_PERMISSION = 1001
        const val REQUEST_CALENDAR_PERMISSION = 1002
        const val REQUEST_WRITE_CALENDAR_PERMISSION = 1003
    }
}
