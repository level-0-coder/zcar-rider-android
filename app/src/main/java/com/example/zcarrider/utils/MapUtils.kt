package com.example.zcarrider.utils

import android.content.Context
import android.graphics.Bitmap
import android.graphics.Canvas
import android.view.LayoutInflater
import android.view.View
import android.widget.TextView
import com.example.zcarrider.R

object MapUtils {

    fun viewToBitmap(view: View): Bitmap {
        val spec = View.MeasureSpec.makeMeasureSpec(0, View.MeasureSpec.UNSPECIFIED)
        view.measure(spec, spec)
        view.layout(0, 0, view.measuredWidth, view.measuredHeight)

        val bitmap = Bitmap.createBitmap(
            view.measuredWidth,
            view.measuredHeight,
            Bitmap.Config.ARGB_8888
        )

        val canvas = Canvas(bitmap)
        view.draw(canvas)

        return bitmap
    }

    fun createOriginSymbol(context: Context,duration: Int, place: String): Bitmap{
        val view = LayoutInflater.from(context).inflate(R.layout.origin_info_window, null)

        view.findViewById<TextView>(R.id.duration).text = "${duration}mins"
        view.findViewById<TextView>(R.id.startAddress).text = place

        return viewToBitmap(view)
    }

    fun createDestinationSymbol(context: Context, place: String): Bitmap{
        val view = LayoutInflater.from(context).inflate(R.layout.destination_info_window, null)

        view.findViewById<TextView>(R.id.startAddress).text = place

        return viewToBitmap(view)
    }
}