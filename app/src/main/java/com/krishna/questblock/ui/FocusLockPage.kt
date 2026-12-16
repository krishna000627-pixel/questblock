package com.krishna.questblock.ui

import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect

/**
 * Simple Focus blocker for SmarterPhone: when trying to open a non-allowed app during Focus,
 * directly send the user to Home with no frustrating blocker screen.
 */
@Composable
fun FocusLockPage(pkg: String, onHome: () -> Unit, onQuests: () -> Unit) {
    LaunchedEffect(pkg) {
        onHome()
    }
}
