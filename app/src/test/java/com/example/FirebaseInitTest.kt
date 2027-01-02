package com.example

import android.content.Context
import androidx.test.core.app.ApplicationProvider
import com.example.nexora.core.ensureFirebaseInitialized
import com.example.nexora.core.getFirebaseInitDiagnostic
import com.google.firebase.FirebaseApp
import org.junit.Assert.assertEquals
import org.junit.Assert.assertNotNull
import org.junit.Assert.assertNull
import org.junit.Test
import org.junit.runner.RunWith
import org.robolectric.RobolectricTestRunner
import org.robolectric.annotation.Config

@RunWith(RobolectricTestRunner::class)
@Config(sdk = [36])
class FirebaseInitTest {

    @Test
    fun firebaseInitializesCleanlyForBhabonaAi() {
        val ctx = ApplicationProvider.getApplicationContext<Context>()
        val app = ensureFirebaseInitialized(ctx)
        assertNotNull("Expected FirebaseApp to initialize. Diagnostic: ${getFirebaseInitDiagnostic()}", app)
        assertNull(getFirebaseInitDiagnostic())
        assertEquals("gen-lang-client-0998174631", FirebaseApp.getInstance().options.projectId)
    }
}
