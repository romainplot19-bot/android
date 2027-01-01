package com.romainplot19.atome

import android.os.Bundle
import android.widget.Button
import android.widget.EditText
import android.widget.TextView
import android.widget.Toast
import androidx.activity.ComponentActivity
import androidx.lifecycle.lifecycleScope
import kotlinx.coroutines.launch
import java.text.DateFormat
import java.util.Date

class MainActivity : ComponentActivity() {
    private lateinit var credentialStore: CredentialStore
    private lateinit var repository: AtomeRepository
    private lateinit var stateStore: WidgetStateStore
    private lateinit var emailInput: EditText
    private lateinit var passwordInput: EditText
    private lateinit var userIdInput: EditText
    private lateinit var accountIdInput: EditText
    private lateinit var powerText: TextView
    private lateinit var statusText: TextView

    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        setContentView(R.layout.activity_main)
        credentialStore = CredentialStore(this)
        repository = AtomeRepository(this)
        stateStore = WidgetStateStore(this)
        emailInput = findViewById(R.id.email_input)
        passwordInput = findViewById(R.id.password_input)
        userIdInput = findViewById(R.id.user_id_input)
        accountIdInput = findViewById(R.id.account_id_input)
        powerText = findViewById(R.id.power_text)
        statusText = findViewById(R.id.status_text)
        findViewById<Button>(R.id.save_button).setOnClickListener { saveConfiguration() }
        findViewById<Button>(R.id.clear_button).setOnClickListener { clearConfiguration() }
        findViewById<Button>(R.id.refresh_button).setOnClickListener { refreshPower() }
        AtomeRefreshWorker.schedule(this)
        loadConfiguration()
        showStoredState()
    }

    private fun loadConfiguration() {
        val credentials = credentialStore.load() ?: return
        emailInput.setText(credentials.username)
        userIdInput.setText(credentials.userId)
        accountIdInput.setText(credentials.accountId)
        stateStore.setConfigured(true)
    }

    private fun saveConfiguration() {
        val existing = credentialStore.load()
        val password = passwordInput.text.toString().ifBlank { existing?.password.orEmpty() }
        val credentials = AtomeCredentials(
            username = emailInput.text.toString().trim(),
            password = password,
            userId = userIdInput.text.toString().trim(),
            accountId = accountIdInput.text.toString().trim()
        )
        if (credentials.username.isBlank() || credentials.password.isBlank() ||
            credentials.userId.isBlank() || credentials.accountId.isBlank()
        ) {
            showMessage(R.string.credentials_required)
            return
        }
        credentialStore.save(credentials)
        stateStore.setConfigured(true)
        passwordInput.setText("")
        showMessage(R.string.configuration_saved)
        refreshPower()
    }

    private fun clearConfiguration() {
        credentialStore.clear()
        stateStore.clear()
        emailInput.setText("")
        passwordInput.setText("")
        userIdInput.setText("")
        accountIdInput.setText("")
        powerText.setText(R.string.power_unconfigured)
        statusText.setText("")
        PowerWidgetProvider.updateAll(this)
        showMessage(R.string.configuration_cleared)
    }

    private fun refreshPower() {
        if (credentialStore.load() == null) {
            showMessage(R.string.credentials_required)
            return
        }
        powerText.setText(R.string.power_loading)
        statusText.setText("")
        lifecycleScope.launch {
            try {
                val reading = repository.fetchLiveReading()
                stateStore.saveReading(reading)
                showReading(reading)
                PowerWidgetProvider.updateAll(this@MainActivity)
            } catch (error: Exception) {
                stateStore.saveError()
                powerText.setText(R.string.power_error)
                statusText.setText("")
                PowerWidgetProvider.updateAll(this@MainActivity)
            }
        }
    }

    private fun showStoredState() {
        if (!stateStore.isConfigured()) {
            powerText.setText(R.string.power_unconfigured)
            return
        }
        val reading = stateStore.loadReading()
        when {
            stateStore.hasError() -> powerText.setText(R.string.power_error)
            reading != null -> showReading(reading)
            else -> powerText.setText(R.string.power_loading)
        }
    }

    private fun showReading(reading: AtomeLiveReading) {
        powerText.text = PowerFormatter.formatWatts(reading.powerWatts)
        val status = StringBuilder()
        status.append(
            if (reading.isConnected) {
                getString(R.string.power_connected)
            } else {
                getString(R.string.power_disconnected)
            }
        )
        reading.subscribedPowerWatts?.let {
            status.append('\n')
            status.append(getString(R.string.power_subscribed, PowerFormatter.formatWatts(it)))
        }
        val timestamp = stateStore.loadTimestamp()
        if (timestamp > 0) {
            status.append('\n')
            status.append(
                getString(
                    R.string.last_updated,
                    DateFormat.getTimeInstance(DateFormat.SHORT).format(Date(timestamp))
                )
            )
        }
        statusText.text = status.toString()
    }

    private fun showMessage(messageId: Int) {
        Toast.makeText(this, messageId, Toast.LENGTH_SHORT).show()
    }
}
