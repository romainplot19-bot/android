package com.romainplot19.android

import android.content.Context
import android.graphics.Bitmap
import android.graphics.Canvas
import android.graphics.Paint
import android.graphics.Path

object ChartBitmap {
    fun create(context: Context, quote: IndexQuote): Bitmap {
        val density = context.resources.displayMetrics.density
        val width = (180 * density).toInt().coerceAtLeast(1)
        val height = (44 * density).toInt().coerceAtLeast(1)
        val bitmap = Bitmap.createBitmap(width, height, Bitmap.Config.ARGB_8888)
        val canvas = Canvas(bitmap)
        val paint = Paint(Paint.ANTI_ALIAS_FLAG).apply {
            color = context.getColor(if (quote.change >= 0.0) R.color.positive else R.color.negative)
            style = Paint.Style.STROKE
            strokeWidth = 2 * density
            strokeCap = Paint.Cap.ROUND
            strokeJoin = Paint.Join.ROUND
        }
        val values = quote.prices.map { it.close }
        val minimum = values.minOrNull() ?: return bitmap
        val maximum = values.maxOrNull() ?: return bitmap
        val range = maximum - minimum
        val horizontalPadding = 2 * density
        val verticalPadding = 3 * density
        val path = Path()

        values.forEachIndexed { index, value ->
            val x = if (values.size == 1) {
                width / 2f
            } else {
                horizontalPadding + index.toFloat() / (values.size - 1) * (width - 2 * horizontalPadding)
            }
            val y = if (range == 0.0) {
                height / 2f
            } else {
                height - verticalPadding - ((value - minimum) / range).toFloat() * (height - 2 * verticalPadding)
            }
            if (index == 0) path.moveTo(x, y) else path.lineTo(x, y)
        }

        canvas.drawPath(path, paint)
        return bitmap
    }
}
