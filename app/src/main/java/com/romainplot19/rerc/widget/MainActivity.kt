package com.romainplot19.rerc.widget

import android.app.Activity
import android.os.Bundle
import android.widget.Button
import android.widget.EditText
import android.widget.Toast

class MainActivity : Activity() {
    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        setContentView(R.layout.activity_main)

        val apiKeyInput = findViewById<EditText>(R.id.api_key_input)
        apiKeyInput.setText(ApiKeyStore.get(this))
        findViewById<Button>(R.id.save_api_key_button).setOnClickListener {
            val apiKey = apiKeyInput.text.toString().trim()
            if (apiKey.isEmpty()) {
                apiKeyInput.error = getString(R.string.api_key_required)
                return@setOnClickListener
            }
            apiKeyInput.error = null
            ApiKeyStore.set(this, apiKey)
            Toast.makeText(this, R.string.api_key_saved, Toast.LENGTH_SHORT).show()
            RerCAppWidgetProvider.enqueueUpdate(this)
        }

        findViewById<Button>(R.id.refresh_widget_button).setOnClickListener {
            RerCAppWidgetProvider.enqueueUpdate(this)
            Toast.makeText(this, R.string.refresh_done, Toast.LENGTH_SHORT).show()
        }
    }
}
