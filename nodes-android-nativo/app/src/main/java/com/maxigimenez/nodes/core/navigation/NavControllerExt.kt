package com.maxigimenez.nodes.core.navigation

import androidx.lifecycle.Lifecycle
import androidx.navigation.NavController

fun NavController.safePopBackStack(): Boolean {
    val currentEntry = currentBackStackEntry
    if (currentEntry != null && currentEntry.lifecycle.currentState != Lifecycle.State.RESUMED) {
        return false
    }
    return if (previousBackStackEntry != null) {
        popBackStack()
    } else {
        false
    }
}
