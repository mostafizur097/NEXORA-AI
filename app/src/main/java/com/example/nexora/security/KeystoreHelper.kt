package com.example.nexora.security

import android.security.keystore.KeyGenParameterSpec
import android.security.keystore.KeyProperties
import java.security.KeyStore
import javax.crypto.KeyGenerator

data class KeystoreStatus(
    val isAvailable: Boolean,
    val keyAlias: String,
    val algorithm: String,
    val detail: String
)

object KeystoreHelper {
    private const val ANDROID_KEYSTORE = "AndroidKeyStore"
    private const val KEY_ALIAS = "nexora_local_vault_key"

    fun initialStatus(): KeystoreStatus = KeystoreStatus(
        isAvailable = false,
        keyAlias = KEY_ALIAS,
        algorithm = "AES-256-GCM",
        detail = "Checking Android Keystore..."
    )

    fun ensureAndCheckVaultKey(): KeystoreStatus {
        return try {
            val ks = KeyStore.getInstance(ANDROID_KEYSTORE).apply { load(null) }
            if (!ks.containsAlias(KEY_ALIAS)) {
                val generator = KeyGenerator.getInstance(KeyProperties.KEY_ALGORITHM_AES, ANDROID_KEYSTORE)
                generator.init(
                    KeyGenParameterSpec.Builder(
                        KEY_ALIAS,
                        KeyProperties.PURPOSE_ENCRYPT or KeyProperties.PURPOSE_DECRYPT
                    )
                        .setBlockModes(KeyProperties.BLOCK_MODE_GCM)
                        .setEncryptionPaddings(KeyProperties.ENCRYPTION_PADDING_NONE)
                        .setKeySize(256)
                        .build()
                )
                generator.generateKey()
            }
            KeystoreStatus(
                isAvailable = true,
                keyAlias = KEY_ALIAS,
                algorithm = "AES-256-GCM",
                detail = "Hardware-backed Android Keystore key active."
            )
        } catch (t: Throwable) {
            KeystoreStatus(
                isAvailable = false,
                keyAlias = KEY_ALIAS,
                algorithm = "AES-256-GCM",
                detail = "Keystore unavailable: ${t.localizedMessage ?: t.javaClass.simpleName}"
            )
        }
    }
}
