package com.cau.lift.data.repository

import android.content.Context
import android.security.keystore.KeyGenParameterSpec
import android.security.keystore.KeyProperties
import android.util.AtomicFile
import java.io.File
import java.nio.ByteBuffer
import java.security.KeyStore
import javax.crypto.Cipher
import javax.crypto.KeyGenerator
import javax.crypto.SecretKey
import javax.crypto.spec.GCMParameterSpec

/** 백업되지 않는 내부 파일에 Keystore AES-GCM으로 암호화한 토큰만 저장한다. */
class EncryptedTokenStore(context: Context, val origin: String = BackendConfig.BASE_URL) {
    private val appContext = context.applicationContext
    private val file = AtomicFile(File(appContext.noBackupFilesDir, BackendConfig.sessionFile(origin)))

    // The local account database uses a different encrypted file from the session token.
    internal fun localAccountsStore() = EncryptedTokenStore(appContext, "local-accounts-v1:$origin")
    private val alias = "cau-lift-session-v1"

    private fun key(): SecretKey {
        val store = KeyStore.getInstance("AndroidKeyStore").apply { load(null) }
        (store.getKey(alias, null) as? SecretKey)?.let { return it }
        return KeyGenerator.getInstance(KeyProperties.KEY_ALGORITHM_AES, "AndroidKeyStore").apply {
            init(KeyGenParameterSpec.Builder(alias,
                KeyProperties.PURPOSE_ENCRYPT or KeyProperties.PURPOSE_DECRYPT)
                .setBlockModes(KeyProperties.BLOCK_MODE_GCM)
                .setEncryptionPaddings(KeyProperties.ENCRYPTION_PADDING_NONE).build())
        }.generateKey()
    }

    fun read(): String? {
        if (!file.baseFile.exists()) return null
        val data = ByteBuffer.wrap(file.readFully())
        val ivSize = data.int
        require(ivSize == 12 && data.remaining() > ivSize)
        val iv = ByteArray(ivSize).also { data.get(it) }
        val encrypted = ByteArray(data.remaining()).also { data.get(it) }
        val cipher = Cipher.getInstance("AES/GCM/NoPadding")
        cipher.init(Cipher.DECRYPT_MODE, key(), GCMParameterSpec(128, iv))
        return String(cipher.doFinal(encrypted), Charsets.UTF_8)
    }

    fun write(token: String) {
        val cipher = Cipher.getInstance("AES/GCM/NoPadding")
        cipher.init(Cipher.ENCRYPT_MODE, key())
        val encrypted = cipher.doFinal(token.toByteArray(Charsets.UTF_8))
        val data = ByteBuffer.allocate(4 + cipher.iv.size + encrypted.size)
            .putInt(cipher.iv.size).put(cipher.iv).put(encrypted).array()
        val stream = file.startWrite()
        try {
            stream.write(data)
            file.finishWrite(stream)
        } catch (error: Exception) {
            file.failWrite(stream)
            throw error
        }
    }

    fun clear() = file.delete()
}
