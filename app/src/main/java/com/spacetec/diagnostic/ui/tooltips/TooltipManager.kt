package com.spacetec.diagnostic.ui.tooltips

import android.content.Context
import android.view.View
import android.widget.PopupWindow
import android.widget.TextView
import com.spacetec.diagnostic.R

class TooltipManager(private val context: Context) {

    fun showTooltip(anchorView: View, message: String, offsetX: Int = 0, offsetY: Int = 0) {
        // Create a simple TextView for tooltip
        val tvTooltip = TextView(context).apply {
            text = message
            setPadding(16, 8, 16, 8)
            setBackgroundResource(android.R.drawable.toast_frame)
        }

        val popupWindow = PopupWindow(
            tvTooltip,
            android.view.ViewGroup.LayoutParams.WRAP_CONTENT,
            android.view.ViewGroup.LayoutParams.WRAP_CONTENT
        )

        popupWindow.isOutsideTouchable = true
        popupWindow.isFocusable = false

        // Show the tooltip
        popupWindow.showAsDropDown(anchorView, offsetX, offsetY)
    }

    fun dismissTooltip() {
        // Placeholder for logic to dismiss tooltips if needed
    }
}
