package com.nijobenny.carenest.di

import com.nijobenny.carenest.data.AppPrefs
import com.nijobenny.carenest.data.DataMode
import com.nijobenny.carenest.data.FirebaseAuthService
import com.nijobenny.carenest.data.FirestoreDocStore
import com.nijobenny.carenest.data.HealthRepository
import com.nijobenny.carenest.data.LocalAuthService
import com.nijobenny.carenest.data.LocalDocStore
import com.nijobenny.carenest.data.createPreferencesDataStore
import com.nijobenny.carenest.platform.dataStoreFilePath
import com.nijobenny.carenest.platform.firebaseConfigured
import com.nijobenny.carenest.ui.SessionViewModel
import org.koin.core.context.startKoin
import org.koin.core.module.dsl.viewModel
import org.koin.dsl.module

val dataModule = module {
    single { createPreferencesDataStore(dataStoreFilePath()) }
    single { AppPrefs(get()) }
    single {
        // Firebase when the app was built with a Firebase config, otherwise the offline store.
        if (firebaseConfigured()) {
            HealthRepository(FirestoreDocStore(), FirebaseAuthService(), DataMode.FIREBASE)
        } else {
            val store = LocalDocStore(get())
            HealthRepository(store, LocalAuthService(store, get()), DataMode.OFFLINE)
        }
    }
}

val uiModule = module {
    viewModel { SessionViewModel(get(), get()) }
}

private var koinStarted = false

/** Starts Koin once per process (from Android's MainActivity and iOS's MainViewController). */
fun initKoin() {
    if (koinStarted) return
    startKoin { modules(dataModule, uiModule) }
    koinStarted = true
}
