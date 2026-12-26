package com.romainplot19.weatheragenda

import android.Manifest
import android.annotation.SuppressLint
import android.app.Activity
import android.content.Intent
import android.content.pm.PackageManager
import android.os.Bundle
import android.util.Log
import android.widget.Button
import android.widget.EditText
import android.widget.TextView
import androidx.core.app.ActivityCompat
import androidx.core.content.ContextCompat
import com.google.android.gms.auth.api.signin.GoogleSignIn
import com.google.android.gms.auth.api.signin.GoogleSignInAccount
import com.google.android.gms.auth.api.signin.GoogleSignInOptions
import com.google.android.gms.auth.UserRecoverableAuthException
import com.google.android.gms.common.api.ApiException
import com.google.android.gms.common.api.Scope
import com.google.android.gms.location.LocationServices
import com.google.android.gms.location.Priority
import com.google.api.client.googleapis.extensions.android.gms.auth.UserRecoverableAuthIOException
import com.google.api.client.googleapis.json.GoogleJsonResponseException
import com.google.api.services.calendar.CalendarScopes

class MainActivity : Activity() {
    private lateinit var store: SettingsStore
    private lateinit var cityInput: EditText
    private lateinit var statusText: TextView
    private val calendarScope = Scope(CalendarScopes.CALENDAR_READONLY)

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
        if (BuildConfig.GOOGLE_WEB_CLIENT_ID.isBlank()) {
            statusText.text = "Configuration Google Agenda manquante"
            return
        }
        val options = GoogleSignInOptions.Builder(GoogleSignInOptions.DEFAULT_SIGN_IN)
            .requestEmail()
            .requestIdToken(BuildConfig.GOOGLE_WEB_CLIENT_ID)
            .requestScopes(calendarScope)
            .build()
        val signInIntent = GoogleSignIn.getClient(this, options).signInIntent
        startActivityForResult(signInIntent, REQUEST_GOOGLE_SIGN_IN)
    }

    private fun handleGoogleSignInResult(data: Intent?) {
        try {
            val account = GoogleSignIn.getSignedInAccountFromIntent(data)
                .getResult(ApiException::class.java)
            val accountName = account.account?.name.orEmpty()
            if (accountName.isBlank()) {
                statusText.text = "Connexion Google impossible : compte introuvable"
                return
            }
            store.accountName = accountName
            requestCalendarAccess(account, accountName)
        } catch (exception: ApiException) {
            Log.e(TAG, "Google sign-in failed", exception)
            statusText.text = "Connexion Google impossible (code ${exception.statusCode})"
        }
    }

    private fun requestCalendarAccess(account: GoogleSignInAccount, accountName: String) {
        if (GoogleSignIn.hasPermissions(account, calendarScope)) {
            fetchCalendar(accountName)
        } else {
            GoogleSignIn.requestPermissions(
                this,
                REQUEST_CALENDAR_PERMISSION,
                account,
                calendarScope
            )
        }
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
                Log.e(TAG, "Calendar connection failed", exception)
                val authorizationIntent = findAuthorizationIntent(exception)
                if (authorizationIntent != null) {
                    runOnUiThread {
                        startActivityForResult(authorizationIntent, REQUEST_AUTHORIZATION)
                    }
                } else {
                    val detail = when (exception) {
                        is GoogleJsonResponseException -> {
                            val message = exception.details?.message ?: exception.message
                            "HTTP ${exception.statusCode} · $message"
                        }
                        else -> exception.message ?: exception.javaClass.simpleName
                    }
                    runOnUiThread {
                        statusText.text = "Connexion impossible : $detail"
                    }
                }
            }
        }.start()
    }

    private fun findAuthorizationIntent(error: Throwable): Intent? {
        var current: Throwable? = error
        while (current != null) {
            when (current) {
                is UserRecoverableAuthException -> return current.intent
                is UserRecoverableAuthIOException -> return current.intent
            }
            current = current.cause
        }
        return null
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
        if (requestCode == REQUEST_LOCATION_PERMISSION) {
            val granted = grantResults.isNotEmpty() && grantResults[0] == PackageManager.PERMISSION_GRANTED
            if (granted && hasLocationPermission()) {
                fetchLocation()
            } else {
                statusText.text = "Autorisation de localisation refusée"
            }
        }
    }

    override fun onActivityResult(requestCode: Int, resultCode: Int, data: Intent?) {
        super.onActivityResult(requestCode, resultCode, data)
        when (requestCode) {
            REQUEST_GOOGLE_SIGN_IN -> handleGoogleSignInResult(data)
            REQUEST_CALENDAR_PERMISSION -> {
                val account = GoogleSignIn.getLastSignedInAccount(this)
                val accountName = account?.account?.name.orEmpty()
                if (resultCode == RESULT_OK && account != null && accountName.isNotBlank() && GoogleSignIn.hasPermissions(account, calendarScope)) {
                    store.accountName = accountName
                    fetchCalendar(accountName)
                } else {
                    statusText.text = "Autorisation Google Agenda refusée"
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
        const val TAG = "MainActivity"
        const val REQUEST_LOCATION_PERMISSION = 1001
        const val REQUEST_GOOGLE_SIGN_IN = 1002
        const val REQUEST_AUTHORIZATION = 1003
        const val REQUEST_CALENDAR_PERMISSION = 1004
    }
}
