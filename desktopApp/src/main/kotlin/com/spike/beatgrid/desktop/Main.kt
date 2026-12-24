package com.spike.beatgrid.desktop

import androidx.compose.ui.window.Window
import androidx.compose.ui.window.application
import com.spike.beatgrid.App

/** Thin desktop shell: the entire UI + logic comes from :shared. */
fun main() = application {
    Window(onCloseRequest = ::exitApplication, title = "Beat Grid — CMP Spike") {
        App()
    }
}
