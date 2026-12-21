package com.romainplot19.android

import android.content.Context
import android.text.format.DateFormat
import android.widget.RemoteViews
import android.widget.RemoteViewsService
import java.util.Date

class TvRemoteViewsFactory(
    private val context: Context
) : RemoteViewsService.RemoteViewsFactory {
    private var schedule: List<TvChannelSchedule> = emptyList()

    override fun onCreate() {
    }

    override fun onDataSetChanged() {
        val json = TvScheduleCache.load(context)
        schedule = json?.let {
            TvJsonParser.parseSchedule(
                json = it,
                channels = TvChannels.all,
                now = System.currentTimeMillis()
            )
        } ?: emptyList()
    }

    override fun getViewTypeCount(): Int = 1

    override fun getLoadingView(): RemoteViews? = null

    override fun getViewAt(position: Int): RemoteViews {
        val views = RemoteViews(context.packageName, R.layout.tv_channel_row)
        val channelSchedule = schedule.getOrNull(position)
        if (channelSchedule == null) {
            views.setTextViewText(
                R.id.tv_row_channel_name,
                context.getString(R.string.tv_error)
            )
            views.setTextViewText(R.id.tv_row_current, "")
            views.setTextViewText(R.id.tv_row_next, "")
            return views
        }
        views.setTextViewText(R.id.tv_row_channel_name, channelSchedule.channelName)
        views.setTextViewText(
            R.id.tv_row_current,
            formatCurrentProgram(channelSchedule.current)
        )
        views.setTextViewText(
            R.id.tv_row_next,
            formatNextProgram(channelSchedule.next)
        )
        return views
    }

    override fun getCount(): Int = schedule.size

    override fun getItemId(position: Int): Long = position.toLong()

    override fun hasStableIds(): Boolean = true

    override fun onDestroy() {
    }

    private fun formatCurrentProgram(program: TvProgram?): String {
        if (program == null) {
            return context.getString(R.string.tv_no_program)
        }
        val time = DateFormat.getTimeFormat(context).format(Date(program.startTime))
        val title = program.title + program.subtitle?.let { " — $it" }.orEmpty()
        return context.getString(R.string.tv_current_format, time, title)
    }

    private fun formatNextProgram(program: TvProgram?): String {
        if (program == null) {
            return ""
        }
        val time = DateFormat.getTimeFormat(context).format(Date(program.startTime))
        val title = program.title + program.subtitle?.let { " — $it" }.orEmpty()
        return context.getString(R.string.tv_next_format, time, title)
    }
}
