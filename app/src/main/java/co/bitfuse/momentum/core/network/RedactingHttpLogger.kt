package co.bitfuse.momentum.core.network

import android.util.Log
import okhttp3.logging.HttpLoggingInterceptor

/**
 * Debug HTTP logging WITHOUT secrets (Phase 8A).
 *
 * HttpLoggingInterceptor at BODY level prints every request and response.
 * That's great for learning, but the login body contains the PASSWORD, and
 * login/refresh responses contain TOKENS. Logcat is readable by anyone with
 * the phone on a USB cable, and ends up in bug reports. So values are
 * replaced with "██" before they're logged. (The Authorization header is
 * hidden separately with redactHeader().)
 */
class RedactingHttpLogger : HttpLoggingInterceptor.Logger {
    override fun log(message: String) {
        Log.d("MomentumHttp", redact(message))
    }

    companion object {
        private val JSON_SECRET = Regex("\"(access_token|refresh_token|password)\"\\s*:\\s*\"[^\"]*\"")
        private val FORM_PASSWORD = Regex("(password=)[^&\\s]*")

        fun redact(message: String): String =
            message
                .replace(JSON_SECRET) { match -> "\"${match.groupValues[1]}\":\"██\"" }
                .replace(FORM_PASSWORD, "$1██")
    }
}
