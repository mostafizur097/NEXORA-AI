package com.example

import android.app.Application
import com.example.nexora.core.CrashGuard

class NexoraApplication : Application() {
    override fun onCreate() {
        super.onCreate()
        // Note: Firebase App Check must stay in MainActivity.onCreate(savedInstanceState) with intent.
        CrashGuard.install(this)
    }
}
