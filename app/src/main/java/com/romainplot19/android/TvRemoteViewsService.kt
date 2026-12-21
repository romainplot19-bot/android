package com.romainplot19.android

import android.content.Intent
import android.widget.RemoteViewsService

class TvRemoteViewsService : RemoteViewsService() {
    override fun onGetViewFactory(intent: Intent): RemoteViewsFactory {
        return TvRemoteViewsFactory(this)
    }
}
