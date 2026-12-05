package com.lladlam.melox.core.settings

import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.asStateFlow

/** Lets presentation adapters refresh when a persisted preference changes. */
object MeloXPreferenceSignals {
    private val mutableRevision = MutableStateFlow(0L)
    val revision = mutableRevision.asStateFlow()

    fun notifyChanged() {
        mutableRevision.value += 1L
    }
}
