package com.nijobenny.carenest

import androidx.compose.ui.window.ComposeUIViewController
import com.nijobenny.carenest.di.initKoin
import platform.UIKit.UIViewController

fun MainViewController(): UIViewController {
    initKoin()
    return ComposeUIViewController { App() }
}
