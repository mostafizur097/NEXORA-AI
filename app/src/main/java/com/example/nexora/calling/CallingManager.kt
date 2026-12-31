package com.example.nexora.calling

import android.Manifest
import android.app.role.RoleManager
import android.content.Context
import android.content.Intent
import android.content.pm.PackageManager
import android.media.AudioDeviceInfo
import android.media.AudioManager
import android.net.Uri
import android.os.Build
import android.provider.ContactsContract
import android.telecom.TelecomManager
import androidx.core.content.ContextCompat
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.withContext

data class DeviceContact(
    val id: String,
    val name: String,
    val phoneNumber: String
)

object CallingManager {

    fun hasContactsPermission(context: Context): Boolean =
        ContextCompat.checkSelfPermission(context, Manifest.permission.READ_CONTACTS) == PackageManager.PERMISSION_GRANTED

    fun hasCallPermission(context: Context): Boolean =
        ContextCompat.checkSelfPermission(context, Manifest.permission.CALL_PHONE) == PackageManager.PERMISSION_GRANTED

    fun isDefaultDialer(context: Context): Boolean {
        return try {
            val tm = context.getSystemService(Context.TELECOM_SERVICE) as TelecomManager
            tm.defaultDialerPackage == context.packageName
        } catch (_: Exception) {
            false
        }
    }

    fun buildRequestDefaultDialerIntent(context: Context): Intent? {
        return if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.Q) {
            val roleManager = context.getSystemService(Context.ROLE_SERVICE) as? RoleManager
            if (roleManager != null && roleManager.isRoleAvailable(RoleManager.ROLE_DIALER) &&
                !roleManager.isRoleHeld(RoleManager.ROLE_DIALER)
            ) {
                roleManager.createRequestRoleIntent(RoleManager.ROLE_DIALER)
            } else null
        } else {
            @Suppress("DEPRECATION")
            Intent(TelecomManager.ACTION_CHANGE_DEFAULT_DIALER).apply {
                putExtra(TelecomManager.EXTRA_CHANGE_DEFAULT_DIALER_PACKAGE_NAME, context.packageName)
            }
        }
    }

    suspend fun searchContacts(context: Context, query: String): List<DeviceContact> = withContext(Dispatchers.IO) {
        if (!hasContactsPermission(context)) return@withContext emptyList()
        val results = mutableListOf<DeviceContact>()
        val selection = if (query.isBlank()) null else {
            "${ContactsContract.CommonDataKinds.Phone.DISPLAY_NAME} LIKE ? OR ${ContactsContract.CommonDataKinds.Phone.NUMBER} LIKE ?"
        }
        val selectionArgs = if (query.isBlank()) null else arrayOf("%$query%", "%$query%")
        try {
            context.contentResolver.query(
                ContactsContract.CommonDataKinds.Phone.CONTENT_URI,
                arrayOf(
                    ContactsContract.CommonDataKinds.Phone.CONTACT_ID,
                    ContactsContract.CommonDataKinds.Phone.DISPLAY_NAME,
                    ContactsContract.CommonDataKinds.Phone.NUMBER
                ),
                selection,
                selectionArgs,
                "${ContactsContract.CommonDataKinds.Phone.DISPLAY_NAME} ASC"
            )?.use { cursor ->
                val seen = mutableSetOf<String>()
                while (cursor.moveToNext() && results.size < 60) {
                    val id = cursor.getString(0).orEmpty()
                    val name = cursor.getString(1).orEmpty()
                    val num = cursor.getString(2).orEmpty().trim()
                    val key = "$name:$num"
                    if (num.isNotBlank() && seen.add(key)) {
                        results.add(DeviceContact(id = id, name = name, phoneNumber = num))
                    }
                }
            }
        } catch (_: Exception) {
        }
        results
    }

    fun openDialer(context: Context, phoneNumber: String = ""): Boolean {
        return try {
            val uri = if (phoneNumber.isBlank()) Uri.parse("tel:") else Uri.parse("tel:${Uri.encode(phoneNumber)}")
            val intent = Intent(Intent.ACTION_DIAL, uri).addFlags(Intent.FLAG_ACTIVITY_NEW_TASK)
            context.startActivity(intent)
            true
        } catch (_: Exception) {
            false
        }
    }

    fun placeDirectCall(context: Context, phoneNumber: String): Result<Unit> {
        if (phoneNumber.isBlank()) return Result.failure(IllegalArgumentException("Enter a phone number."))
        if (!hasCallPermission(context)) {
            openDialer(context, phoneNumber)
            return Result.failure(IllegalStateException("CALL_PHONE permission not granted. Opened dialer instead."))
        }
        return try {
            val intent = Intent(Intent.ACTION_CALL, Uri.parse("tel:${Uri.encode(phoneNumber)}")).apply {
                addFlags(Intent.FLAG_ACTIVITY_NEW_TASK)
            }
            context.startActivity(intent)
            Result.success(Unit)
        } catch (e: SecurityException) {
            openDialer(context, phoneNumber)
            Result.failure(e)
        } catch (e: Exception) {
            Result.failure(e)
        }
    }

    fun toggleSpeakerphone(context: Context, enabled: Boolean): Boolean {
        return try {
            val audio = context.getSystemService(Context.AUDIO_SERVICE) as AudioManager
            if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.S) {
                if (enabled) {
                    val speaker = audio.availableCommunicationDevices
                        .firstOrNull { it.type == AudioDeviceInfo.TYPE_BUILTIN_SPEAKER }
                    if (speaker != null) audio.setCommunicationDevice(speaker) else false
                } else {
                    audio.clearCommunicationDevice()
                    true
                }
            } else {
                @Suppress("DEPRECATION")
                audio.isSpeakerphoneOn = enabled
                true
            }
        } catch (_: Exception) {
            false
        }
    }
}
