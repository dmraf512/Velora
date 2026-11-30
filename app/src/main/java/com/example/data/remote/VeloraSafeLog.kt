package com.example.data.remote

import android.util.Log

/**
 * JVM-safe logging wrapper around [android.util.Log] so shared parser/sync logic
 * never crashes plain JUnit unit tests with "Method ... in android.util.Log not mocked".
 */
internal object VeloraSafeLog {
    fun d(tag: String, msg: String) {
        runCatching { Log.d(tag, msg) }
    }

    fun w(tag: String, msg: String) {
        runCatching { Log.w(tag, msg) }
    }

    fun e(tag: String, msg: String, throwable: Throwable? = null) {
        runCatching {
            if (throwable != null) Log.e(tag, msg, throwable) else Log.e(tag, msg)
        }
    }
}
