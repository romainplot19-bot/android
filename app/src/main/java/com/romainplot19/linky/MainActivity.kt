package com.romainplot19.linky

import android.os.Bundle
import android.widget.Button
import android.widget.EditText
import android.widget.TextView
import android.widget.Toast
import androidx.activity.ComponentActivity
import androidx.lifecycle.lifecycleScope
import kotlinx.coroutines.launch
import java.time.format.DateTimeFormatter

class MainActivity : ComponentActivity() {
    private lateinit var credentialStore: ConsoCredentialStore
    private lateinit var repository: ConsoRepository
    private lateinit var stateStore: WidgetStateStore
    private lateinit var prmInput: EditText
    private lateinit var tokenInput: EditText
    private lateinit var powerText: TextView
    private lateinit var statusText: TextView

    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        setContentView(R.layout.activity_main)
        credentialStore = ConsoCredentialStore(this)
        repository = ConsoRepository(this)
        stateStore = WidgetStateStore(this)
        prmInput = findViewById(R.id.prm_input)
        tokenInput = findViewById(R.id.token_input)
        powerText = findViewById(R.id.power_text)
        statusText = findViewById(R.id.status_text)
        findViewById<Button>(R.id.save_button).setOnClickListener { saveConfiguration() }
        findViewById<Button>(R.id.clear_button).setOnClickListener { clearConfiguration() }
        findViewById<Button>(R.id.refresh_button).setOnClickListener { refreshPower() }
        ConsoRefreshWorker.schedule(this)
        loadConfiguration()
        showStoredState()
    }

    private fun loadConfiguration() {
        val credentials = credentialStore.load() ?: return
        prmInput.setText(credentials.pointId)
        stateStore.setConfigured(true)
    }

    private fun saveConfiguration() {
        val existing = credentialStore.load()
        val token = tokenInput.text.toString().trim().ifBlank { existing?.token.orEmpty() }
        val pointId = prmInput.text.toString().trim()
        if (pointId.length != 14 || !pointId.all { it.isDigit() } || token.isBlank()) {
            showMessage(R.string.credentials_required)
            return
        }
        credentialStore.save(ConsoCredentials(token = token, pointId = pointId))
        stateStore.setConfigured(true)
        tokenInput.setText("")
        showMessage(R.string.configuration_saved)
        refreshPower()
    }

    private fun clearConfiguration() {
        credentialStore.clear()
        stateStore.clear()
        prmInput.setText("")
        tokenInput.setText("")
        powerText.setText(R.string.power_unconfigured)
        statusText.setText("")
        LinkyWidgetProvider.updateAll(this)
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
                val reading = repository.fetchLatestReading()
                stateStore.saveReading(reading)
                showReading(reading)
                LinkyWidgetProvider.updateAll(this@MainActivity)
            } catch (error: Exception) {
                stateStore.saveError()
                powerText.setText(R.string.power_error)
                statusText.setText("")
                LinkyWidgetProvider.updateAll(this@MainActivity)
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

    private fun showReading(reading: ConsoPowerPoint) {
        powerText.text = PowerFormatter.formatWatts(reading.averagePowerWatts)
        statusText.text = getString(
            R.string.power_status,
            reading.timestamp.format(DISPLAY_FORMAT)
        )
    }

    private fun showMessage(messageId: Int) {
        Toast.makeText(this, messageId, Toast.LENGTH_SHORT).show()
    }

    private companion object {
        val DISPLAY_FORMAT: DateTimeFormatter = DateTimeFormatter.ofPattern("dd/MM/yyyy HH:mm")
    }
}
