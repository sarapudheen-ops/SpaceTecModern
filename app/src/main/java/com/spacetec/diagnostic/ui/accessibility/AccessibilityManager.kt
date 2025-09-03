package com.spacetec.diagnostic.ui.accessibility

import android.content.Context
import android.view.View
import android.view.accessibility.AccessibilityManager
import android.widget.TextView
import androidx.core.view.AccessibilityDelegateCompat
import androidx.core.view.ViewCompat
import androidx.core.view.accessibility.AccessibilityNodeInfoCompat
import com.spacetec.diagnostic.utils.PreferenceManager
import javax.inject.Inject
import javax.inject.Singleton

@Singleton
class AccessibilityManager @Inject constructor(
    private val preferenceManager: PreferenceManager
) {

    private var systemAccessibilityManager: AccessibilityManager? = null

    fun initialize(context: Context) {
        systemAccessibilityManager = context.getSystemService(Context.ACCESSIBILITY_SERVICE) as AccessibilityManager
    }

    fun isAccessibilityEnabled(): Boolean {
        return systemAccessibilityManager?.isEnabled == true
    }

    fun isTalkBackEnabled(): Boolean {
        return systemAccessibilityManager?.isTouchExplorationEnabled == true
    }

    fun setContentDescription(view: View, description: String) {
        view.contentDescription = description
    }

    fun setAccessibilityLabel(view: View, label: String) {
        ViewCompat.setAccessibilityDelegate(
            view,
            object : AccessibilityDelegateCompat() {
                override fun onInitializeAccessibilityNodeInfo(host: View, info: AccessibilityNodeInfoCompat) {
                    super.onInitializeAccessibilityNodeInfo(host, info)
                    info.text = label
                }
            }
        )
    }

    fun announceForAccessibility(view: View, announcement: String) {
        view.announceForAccessibility(announcement)
    }

    fun setAccessibilityFocusable(view: View, focusable: Boolean) {
        view.isFocusable = focusable
        ViewCompat.setImportantForAccessibility(
            view,
            if (focusable) {
                ViewCompat.IMPORTANT_FOR_ACCESSIBILITY_YES
            } else {
                ViewCompat.IMPORTANT_FOR_ACCESSIBILITY_NO
            }
        )
    }

    fun enableHighContrastMode(textView: TextView) {
        if (preferenceManager.isHighContrastEnabled()) {
            textView.setTextColor(android.graphics.Color.WHITE)
            textView.setBackgroundColor(android.graphics.Color.BLACK)
        }
    }

    fun enableLargeTextMode(textView: TextView) {
        if (preferenceManager.isLargeTextEnabled()) {
            textView.textSize = textView.textSize * 1.3f
        }
    }

    fun setupAccessibilityForButton(button: View, label: String, action: String) {
        button.contentDescription = "$label, $action"
        ViewCompat.setAccessibilityDelegate(
            button,
            object : AccessibilityDelegateCompat() {
                override fun onInitializeAccessibilityNodeInfo(host: View, info: AccessibilityNodeInfoCompat) {
                    super.onInitializeAccessibilityNodeInfo(host, info)
                    info.className = "android.widget.Button"
                    info.addAction(AccessibilityNodeInfoCompat.AccessibilityActionCompat.ACTION_CLICK)
                }
            }
        )
    }

    fun setupAccessibilityForList(view: View, itemCount: Int, currentPosition: Int) {
        val description = "List item $currentPosition of $itemCount"
        view.contentDescription = description
        ViewCompat.setAccessibilityDelegate(
            view,
            object : AccessibilityDelegateCompat() {
                override fun onInitializeAccessibilityNodeInfo(host: View, info: AccessibilityNodeInfoCompat) {
                    super.onInitializeAccessibilityNodeInfo(host, info)
                    info.setCollectionItemInfo(
                        AccessibilityNodeInfoCompat.CollectionItemInfoCompat.obtain(
                            currentPosition,
                            1,
                            0,
                            1,
                            false
                        )
                    )
                }
            }
        )
    }

    fun isHighContrastEnabled(): Boolean {
        return preferenceManager.isHighContrastEnabled()
    }

    fun isLargeTextEnabled(): Boolean {
        return preferenceManager.isLargeTextEnabled()
    }

    fun setHighContrastEnabled(enabled: Boolean) {
        preferenceManager.setHighContrastEnabled(enabled)
    }

    fun setLargeTextEnabled(enabled: Boolean) {
        preferenceManager.setLargeTextEnabled(enabled)
    }

    fun setReduceMotionEnabled(enabled: Boolean) {
        preferenceManager.setReduceMotionEnabled(enabled)
    }

    fun isReduceMotionEnabled(): Boolean {
        return preferenceManager.isReduceMotionEnabled()
    }
}
