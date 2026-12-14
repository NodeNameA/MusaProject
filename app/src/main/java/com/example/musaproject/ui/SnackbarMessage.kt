package com.example.musaproject.ui

import androidx.annotation.StringRes

/** One-off message shown in a Snackbar; [canUndo] adds an "Undo" action. */
data class SnackbarMessage(@StringRes val text: Int, val canUndo: Boolean = false)
