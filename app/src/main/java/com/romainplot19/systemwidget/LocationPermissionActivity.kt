package com.romainplot19.systemwidget

import android.Manifest
import android.app.Activity
import android.appwidget.AppWidgetManager
import android.content.Context
import android.content.Intent
import android.content.pm.PackageManager
import android.location.LocationManager
import android.net.Uri
import android.os.Build
import android.os.Bundle
import android.provider.Settings

@Suppress("DEPRECATION")
class LocationPermissionActivity : Activity() {
    private var locationServicesRequested = false
    private var appSettingsRequested = false

    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        continuePermissionFlow()
    }

    private fun continuePermissionFlow() {
        if (Build.VERSION.SDK_INT < Build.VERSION_CODES.Q) {
            updateWidgetAndFinish()
            return
        }

        if (!isLocationEnabled()) {
            if (!locationServicesRequested) {
                locationServicesRequested = true
                startActivityForResult(
                    Intent(Settings.ACTION_LOCATION_SOURCE_SETTINGS),
                    REQUEST_LOCATION_SERVICES
                )
            } else {
                updateWidgetAndFinish()
            }
            return
        }

        if (Build.VERSION.SDK_INT == Build.VERSION_CODES.Q) {
            if (!hasAllPermissions()) {
                requestPermissions(
                    arrayOf(
                        Manifest.permission.ACCESS_FINE_LOCATION,
                        Manifest.permission.ACCESS_COARSE_LOCATION,
                        Manifest.permission.ACCESS_BACKGROUND_LOCATION
                    ),
                    REQUEST_LOCATION_PERMISSION
                )
            } else {
                updateWidgetAndFinish()
            }
            return
        }

        if (!hasForegroundPermission()) {
            requestPermissions(
                arrayOf(
                    Manifest.permission.ACCESS_FINE_LOCATION,
                    Manifest.permission.ACCESS_COARSE_LOCATION
                ),
                REQUEST_LOCATION_PERMISSION
            )
            return
        }

        if (!hasBackgroundPermission()) {
            if (!appSettingsRequested) {
                appSettingsRequested = true
                startActivityForResult(
                    Intent(
                        Settings.ACTION_APPLICATION_DETAILS_SETTINGS,
                        Uri.parse("package:$packageName")
                    ),
                    REQUEST_APP_SETTINGS
                )
            } else {
                updateWidgetAndFinish()
            }
            return
        }

        updateWidgetAndFinish()
    }

    override fun onRequestPermissionsResult(
        requestCode: Int,
        permissions: Array<out String>,
        grantResults: IntArray
    ) {
        super.onRequestPermissionsResult(requestCode, permissions, grantResults)
        if (requestCode != REQUEST_LOCATION_PERMISSION) return

        if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.R &&
            grantResults.firstOrNull() == PackageManager.PERMISSION_GRANTED
        ) {
            continuePermissionFlow()
        } else {
            updateWidgetAndFinish()
        }
    }

    override fun onActivityResult(requestCode: Int, resultCode: Int, data: Intent?) {
        super.onActivityResult(requestCode, resultCode, data)
        if (requestCode == REQUEST_LOCATION_SERVICES || requestCode == REQUEST_APP_SETTINGS) {
            continuePermissionFlow()
        }
    }

    private fun isLocationEnabled(): Boolean {
        if (Build.VERSION.SDK_INT < Build.VERSION_CODES.P) return true
        val locationManager = getSystemService(Context.LOCATION_SERVICE) as LocationManager
        return locationManager.isLocationEnabled
    }

    private fun hasForegroundPermission(): Boolean {
        return checkSelfPermission(Manifest.permission.ACCESS_FINE_LOCATION) ==
            PackageManager.PERMISSION_GRANTED
    }

    private fun hasBackgroundPermission(): Boolean {
        return checkSelfPermission(Manifest.permission.ACCESS_BACKGROUND_LOCATION) ==
            PackageManager.PERMISSION_GRANTED
    }

    private fun hasAllPermissions(): Boolean {
        return hasForegroundPermission() && hasBackgroundPermission()
    }

    private fun updateWidgetAndFinish() {
        sendBroadcast(
            Intent(this, SystemWidgetProvider::class.java).apply {
                action = AppWidgetManager.ACTION_APPWIDGET_UPDATE
            }
        )
        finish()
    }

    companion object {
        private const val REQUEST_LOCATION_PERMISSION = 1
        private const val REQUEST_LOCATION_SERVICES = 2
        private const val REQUEST_APP_SETTINGS = 3
    }
}
