package com.spacetec.diagnostic.utils

import android.util.Log
import timber.log.Timber

/**
 * A logging tree that only logs warnings and errors in release builds.
 */
class TimberReleaseTree : Timber.Tree() {

    override fun log(priority: Int, tag: String?, message: String, t: Throwable?) {
        if (priority == Log.VERBOSE || priority == Log.DEBUG || priority == Log.INFO) {
            return
        }

        // Log warnings, errors, and assertions
        if (t != null) {
            when (priority) {
                Log.WARN -> Timber.tag(tag ?: "SpaceTec").w(t, message)
                Log.ERROR -> Timber.tag(tag ?: "SpaceTec").e(t, message)
                Log.ASSERT -> Timber.tag(tag ?: "SpaceTec").wtf(t, message)
            }
        } else {
            when (priority) {
                Log.WARN -> Timber.tag(tag ?: "SpaceTec").w(message)
                Log.ERROR -> Timber.tag(tag ?: "SpaceTec").e(message)
                Log.ASSERT -> Timber.tag(tag ?: "SpaceTec").wtf(message)
            }
        }
    }
}
