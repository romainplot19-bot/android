package com.romainplot19.rerc.widget

import android.app.Activity
import android.os.Bundle
import android.widget.Button
import android.widget.Toast

class MainActivity : Activity() {
    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        setContentView(R.layout.activity_main)
        findViewById<Button>(R.id.refresh_widget_button).setOnClickListener {
            RerCAppWidgetProvider.enqueueUpdate(this)
            Toast.makeText(this, R.string.refresh_done, Toast.LENGTH_SHORT).show()
        }
    }
}
