package com.example.util

import androidx.compose.ui.focus.FocusManager
import androidx.compose.ui.platform.SoftwareKeyboardController

object KeyboardUtils {
    fun hideKeyboardAndClearFocus(
        keyboardController: SoftwareKeyboardController?,
        focusManager: FocusManager?
    ) {
        try {
            keyboardController?.hide()
            focusManager?.clearFocus(force = true)
        } catch (_: Exception) {
            // Ignore if already detached
        }
    }
}
