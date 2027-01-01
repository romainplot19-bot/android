package com.romainplot19.water

import android.app.Activity
import android.content.ActivityNotFoundException
import android.content.Intent
import android.net.Uri
import android.os.Bundle
import android.widget.Button
import android.widget.EditText
import android.widget.TextView
import android.widget.Toast
import java.text.DateFormat
import java.util.Date
import java.util.Locale

class MainActivity : Activity() {
    private lateinit var store: WaterConsumptionStore
    private lateinit var deepLinkInput: EditText

    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        setContentView(R.layout.activity_main)
        store = WaterConsumptionStore(this)
        deepLinkInput = findViewById(R.id.deep_link)
        deepLinkInput.setText(store.httpShortcutsDeepLink.orEmpty())
        findViewById<Button>(R.id.save_deep_link).setOnClickListener {
            saveDeepLink()
        }
        findViewById<Button>(R.id.refresh_consumption).setOnClickListener {
            if (saveDeepLink()) {
                openHttpShortcuts()
            }
        }
    }

    override fun onResume() {
        super.onResume()
        updateCurrentConsumption()
    }

    private fun saveDeepLink(): Boolean {
        val deepLink = deepLinkInput.text.toString().trim()
        if (deepLink.isEmpty()) {
            deepLinkInput.error = getString(R.string.deep_link_required)
            return false
        }
        store.httpShortcutsDeepLink = deepLink
        Toast.makeText(this, R.string.deep_link_saved, Toast.LENGTH_SHORT).show()
        return true
    }

    private fun openHttpShortcuts() {
        val deepLink = store.httpShortcutsDeepLink ?: return
        try {
            startActivity(Intent(Intent.ACTION_VIEW, Uri.parse(deepLink)))
        } catch (exception: ActivityNotFoundException) {
            Toast.makeText(this, R.string.http_shortcuts_not_found, Toast.LENGTH_SHORT).show()
        }
    }

    private fun updateCurrentConsumption() {
        val consumption = store.consumption
        val textView = findViewById<TextView>(R.id.current_consumption)
        if (consumption == null) {
            textView.setText(R.string.no_consumption)
            return
        }
        val value = String.format(Locale.getDefault(), "%.2f", consumption.value)
        val date = DateFormat.getDateTimeInstance(DateFormat.SHORT, DateFormat.SHORT)
            .format(Date(consumption.timestamp))
        textView.text = getString(
            R.string.current_consumption,
            "$value ${consumption.unit} · $date"
        )
    }
}
