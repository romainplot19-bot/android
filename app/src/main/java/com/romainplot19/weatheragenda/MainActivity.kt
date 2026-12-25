package com.romainplot19.weatheragenda

import android.Manifest
import android.accounts.AccountManager
import android.annotation.SuppressLint
import android.app.Activity
import android.content.Intent
import android.content.pm.PackageManager
import android.os.Bundle
import android.widget.Button
import android.widget.EditText
import android.widget.TextView
import androidx.core.app.ActivityCompat
import androidx.core.content.ContextCompat
import com.google.android.gms.location.LocationServices
import com.google.android.gms.location.Priority
import com.google.android.gms.auth.UserRecoverableAuthException
import com.google.api.client.googleapis.extensions.android.gms.auth.UserRecoverableAuthIOException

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

        findViewById<Button>(R.id.save_city_button).setOnClickListener { saveCity() }
        findViewById<Button>(R.id.location_button).setOnClickListener { useLocation() }
        findViewById<Button>(R.id.calendar_button).setOnClickListener { connectCalendar() }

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
        if (ContextCompat.checkSelfPermission(
                this,
                Manifest.permission.GET_ACCOUNTS
            ) != PackageManager.PERMISSION_GRANTED
        ) {
            ActivityCompat.requestPermissions(
                this,
                arrayOf(Manifest.permission.GET_ACCOUNTS),
                REQUEST_ACCOUNT_PERMISSION
            )
            return
        }
        val intent = AccountManager.newChooseAccountIntent(
            null,
            null,
            arrayOf("com.google"),
            true,
            null,
            null,
            null,
            null
        )
        startActivityForResult(intent, REQUEST_CHOOSE_ACCOUNT)
    }

    private fun fetchCalendar(accountName: String) {
        statusText.text = "Connexion à Google Agenda…"
        Thread {
            try {
                val event = CalendarRepository(this).nextEvent(accountName)
                runOnUiThread {
                    statusText.text = if (event == null) {
                        "Google Agenda connecté · aucun événement à venir"
                    } else {
                        "Google Agenda connecté · ${event.title}"
                    }
                    WidgetUpdateWorker.enqueue(this@MainActivity)
                }
            } catch (exception: Exception) {
                val authorizationIntent = when (exception) {
                    is UserRecoverableAuthException -> exception.intent
                    is UserRecoverableAuthIOException -> exception.intent
                    else -> null
                }
                if (authorizationIntent != null) {
                    runOnUiThread {
                        startActivityForResult(authorizationIntent, REQUEST_AUTHORIZATION)
                    }
                } else {
                    runOnUiThread {
                        statusText.text = "Connexion Google Agenda impossible"
                    }
                }
            }
        }.start()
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
        val calendar = store.accountName ?: "Google Agenda non connecté"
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
            REQUEST_ACCOUNT_PERMISSION -> {
                if (granted) {
                    connectCalendar()
                } else {
                    statusText.text = "Autorisation des comptes refusée"
                }
            }
        }
    }

    override fun onActivityResult(requestCode: Int, resultCode: Int, data: Intent?) {
        super.onActivityResult(requestCode, resultCode, data)
        when (requestCode) {
            REQUEST_CHOOSE_ACCOUNT -> {
                val accountName = data?.getStringExtra(AccountManager.KEY_ACCOUNT_NAME)
                if (resultCode == RESULT_OK && !accountName.isNullOrBlank()) {
                    store.accountName = accountName
                    fetchCalendar(accountName)
                } else {
                    updateStatus()
                }
            }
            REQUEST_AUTHORIZATION -> {
                val accountName = store.accountName
                if (resultCode == RESULT_OK && accountName != null) {
                    fetchCalendar(accountName)
                } else {
                    statusText.text = "Autorisation Google Agenda refusée"
                }
            }
        }
    }

    private companion object {
        const val REQUEST_LOCATION_PERMISSION = 1001
        const val REQUEST_ACCOUNT_PERMISSION = 1002
        const val REQUEST_CHOOSE_ACCOUNT = 1003
        const val REQUEST_AUTHORIZATION = 1004
    }
}
