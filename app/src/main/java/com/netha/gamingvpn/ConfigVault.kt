package com.netha.gamingvpn

import android.content.Context
import android.security.keystore.KeyGenParameterSpec
import android.security.keystore.KeyProperties
import java.io.File
import java.io.FileInputStream
import java.io.FileOutputStream
import java.security.KeyStore
import javax.crypto.Cipher
import javax.crypto.KeyGenerator
import javax.crypto.SecretKey
import javax.crypto.spec.GCMParameterSpec

internal object ConfigVault {
    private const val KEY_ALIAS = "netha_gaming_vpn_profile_key"
    private const val FILE_NAME = "wireguard-profile.bin"

    @Synchronized
    fun save(context: Context, plainText: String) {
        val cipher = Cipher.getInstance("AES/GCM/NoPadding")
        cipher.init(Cipher.ENCRYPT_MODE, getOrCreateKey())
        val encrypted = cipher.doFinal(plainText.toByteArray(Charsets.UTF_8))
        val iv = cipher.iv
        val destination = File(context.filesDir, FILE_NAME)
        val temporary = File(context.filesDir, "$FILE_NAME.tmp")
        FileOutputStream(temporary).use { output ->
            output.write(iv.size)
            output.write(iv)
            output.write(encrypted)
            output.fd.sync()
        }
        if (destination.exists() && !destination.delete()) {
            temporary.delete()
            error("Could not replace the previous encrypted profile")
        }
        if (!temporary.renameTo(destination)) {
            temporary.delete()
            error("Could not safely save the encrypted profile")
        }
    }

    @Synchronized
    fun read(context: Context): String? {
        val file = File(context.filesDir, FILE_NAME)
        if (!file.isFile) return null
        val bytes = FileInputStream(file).use { it.readBytes() }
        require(bytes.size > 1) { "Saved profile is incomplete" }
        val ivLength = bytes[0].toInt() and 0xff
        require(ivLength in 1..32 && bytes.size > 1 + ivLength) { "Saved profile is damaged" }
        val iv = bytes.copyOfRange(1, 1 + ivLength)
        val payload = bytes.copyOfRange(1 + ivLength, bytes.size)
        val cipher = Cipher.getInstance("AES/GCM/NoPadding")
        cipher.init(Cipher.DECRYPT_MODE, getOrCreateKey(), GCMParameterSpec(128, iv))
        return cipher.doFinal(payload).toString(Charsets.UTF_8)
    }

    @Synchronized
    fun delete(context: Context) {
        File(context.filesDir, FILE_NAME).delete()
    }

    private fun getOrCreateKey(): SecretKey {
        val store = KeyStore.getInstance("AndroidKeyStore").apply { load(null) }
        val oldKey = store.getKey(KEY_ALIAS, null)
        if (oldKey is SecretKey) return oldKey
        val generator = KeyGenerator.getInstance(KeyProperties.KEY_ALGORITHM_AES, "AndroidKeyStore")
        generator.init(
            KeyGenParameterSpec.Builder(
                KEY_ALIAS,
                KeyProperties.PURPOSE_ENCRYPT or KeyProperties.PURPOSE_DECRYPT
            )
                .setBlockModes(KeyProperties.BLOCK_MODE_GCM)
                .setEncryptionPaddings(KeyProperties.ENCRYPTION_PADDING_NONE)
                .setRandomizedEncryptionRequired(true)
                .build()
        )
        return generator.generateKey()
    }
}
