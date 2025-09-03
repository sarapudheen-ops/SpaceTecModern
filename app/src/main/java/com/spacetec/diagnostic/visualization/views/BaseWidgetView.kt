package com.spacetec.diagnostic.visualization.views

import android.content.Context
import android.util.AttributeSet
import android.view.LayoutInflater
import android.widget.FrameLayout
import android.widget.TextView
import androidx.annotation.LayoutRes
import com.spacetec.diagnostic.R

abstract class BaseWidgetView @JvmOverloads constructor(
    context: Context,
    attrs: AttributeSet? = null,
    defStyleAttr: Int = 0
) : FrameLayout(context, attrs, defStyleAttr) {

    protected var titleView: TextView? = null
    protected var widgetTitle: String = ""

    init {
        LayoutInflater.from(context).inflate(layoutRes, this, true)
        setupView()
    }

    @get:LayoutRes
    protected abstract val layoutRes: Int

    protected open fun setupView() {
        // Default implementation, can be overridden by subclasses
        titleView = findViewById(R.id.widgetTitle)
        titleView?.text = widgetTitle
    }

    open fun setTitle(title: String) {
        widgetTitle = title
        titleView?.text = title
    }

    open fun updateValue(value: Any) {
        // Default implementation, can be overridden by subclasses
    }

    open fun clearData() {
        // Default implementation, can be overridden by subclasses
    }

    abstract fun getWidgetType(): String

    open fun getCurrentData(): String = ""

    open fun onWidgetSelected() {
        // Handle widget selection if needed
    }

    open fun onWidgetDeselected() {
        // Handle widget deselection if needed
    }
}
