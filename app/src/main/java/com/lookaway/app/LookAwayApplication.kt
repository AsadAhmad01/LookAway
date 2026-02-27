package com.lookaway.app

import android.app.Application
import dagger.hilt.android.HiltAndroidApp
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.SupervisorJob

/**
 * LookAway Application class - entry point for Hilt dependency injection.
 */
@HiltAndroidApp
class LookAwayApplication : Application() {

    /** Application-wide coroutine scope for long-running operations. */
    val applicationScope = CoroutineScope(SupervisorJob() + Dispatchers.Default)
}
