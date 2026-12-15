package com.cau.lift.data.repository

import com.cau.lift.data.model.Course
import com.cau.lift.data.model.Favorite
import com.cau.lift.data.model.validateRegistration
import java.security.MessageDigest
import java.security.SecureRandom
import javax.crypto.SecretKeyFactory
import javax.crypto.spec.PBEKeySpec

/** 계정 화면을 시연하는 동안에만 사용한다. 서버 계정과 기기 저장소는 건드리지 않는다. */
internal class OfflineDemoAccounts {
    class Data {
        val favorites = linkedMapOf<String, Favorite>()
        val courses = linkedMapOf<String, Course>()
    }

    private class Entry(val salt: ByteArray, val verifier: ByteArray, val data: Data = Data())
    private val entries = mutableMapOf<String, Entry>()

    @Synchronized
    fun register(name: String, password: String) {
        if (validateRegistration(name, password).hasErrors) throw AccountRequestException(422)
        if (name in entries) throw AccountRequestException(409)
        val salt = ByteArray(16).also { SecureRandom().nextBytes(it) }
        entries[name] = Entry(salt, derive(password, salt))
    }

    @Synchronized
    fun authenticate(name: String, password: String): Data {
        val entry = entries[name] ?: throw AccountRequestException(401)
        if (!MessageDigest.isEqual(entry.verifier, derive(password, entry.salt))) {
            throw AccountRequestException(401)
        }
        return entry.data
    }

    private fun derive(password: String, salt: ByteArray): ByteArray {
        val chars = password.toCharArray()
        val spec = PBEKeySpec(chars, salt, 100_000, 256)
        chars.fill('\u0000')
        return try {
            SecretKeyFactory.getInstance("PBKDF2WithHmacSHA256").generateSecret(spec).encoded
        } finally {
            spec.clearPassword()
        }
    }
}
