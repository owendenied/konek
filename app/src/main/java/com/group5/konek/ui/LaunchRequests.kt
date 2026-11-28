package com.group5.konek.ui

import android.content.Intent
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow

/**
 * Process-wide inbox for "start a check now" requests coming from outside the app UI:
 * the Quick Settings tile and the "Check connection" launcher shortcut.
 *
 * Flow:
 * 1. The tile / shortcut launches MainActivity with [EXTRA_START_CHECK] = true.
 * 2. MainActivity calls [handleIntent] from onCreate (first creation only) and onNewIntent,
 *    which sets [pendingCheck] to true.
 * 3. The UI observes `KonekViewModel.launchCheckRequest` and, once it is showing the Check
 *    screen, calls `KonekViewModel.consumeLaunchCheckRequest()`, which clears the flag and
 *    starts the check.
 */
object LaunchRequests {

    /** Boolean intent extra that asks MainActivity to start a check right away. */
    const val EXTRA_START_CHECK = "konek.start_check"

    private val _pendingCheck = MutableStateFlow(false)

    /** True while a start-check request is waiting to be consumed by the UI. */
    val pendingCheck: StateFlow<Boolean> = _pendingCheck.asStateFlow()

    fun requestCheck() {
        _pendingCheck.value = true
    }

    /**
     * Sets [pendingCheck] when [intent] carries [EXTRA_START_CHECK]. The extra is removed so the
     * same intent does not trigger again; relaunches from Recents are ignored.
     *
     * @return true when a request was recorded.
     */
    fun handleIntent(intent: Intent?): Boolean {
        if (intent == null) return false
        if (intent.flags and Intent.FLAG_ACTIVITY_LAUNCHED_FROM_HISTORY != 0) return false
        if (!intent.hasExtra(EXTRA_START_CHECK)) return false
        // The shortcut XML may deliver the value as a boolean or as the string "true".
        val requested = intent.getBooleanExtra(EXTRA_START_CHECK, false) ||
            intent.getStringExtra(EXTRA_START_CHECK).equals("true", ignoreCase = true)
        intent.removeExtra(EXTRA_START_CHECK)
        if (requested) requestCheck()
        return requested
    }

    /** Clears the pending request. Returns true when one was pending. */
    internal fun consume(): Boolean {
        val wasPending = _pendingCheck.value
        _pendingCheck.value = false
        return wasPending
    }
}
