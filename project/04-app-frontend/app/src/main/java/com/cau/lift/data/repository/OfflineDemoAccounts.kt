package com.cau.lift.data.repository

import com.cau.lift.data.model.Course
import com.cau.lift.data.model.Favorite
import com.cau.lift.data.model.validateRegistration
import java.util.Base64
import org.json.JSONArray
import org.json.JSONObject
import java.security.MessageDigest
import java.security.SecureRandom
import javax.crypto.SecretKeyFactory
import javax.crypto.spec.PBEKeySpec

/** 기기 내부에 암호화하여 보관하는 계정 및 사용자 정보. 서버 계정과는 분리한다. */
internal class OfflineDemoAccounts(private val storage: EncryptedTokenStore) {
    class Data {
        val favorites = linkedMapOf<String, Favorite>()
        val courses = linkedMapOf<String, Course>()
    }

    private class Entry(val salt: ByteArray, val verifier: ByteArray, val data: Data = Data())
    private val entries = linkedMapOf<String, Entry>()
    private var loaded = false
    private var lastEncoded: String? = null

    private fun ensureLoaded() {
        if (loaded) return
        val raw = storage.read()
        if (raw != null) {
            val json = JSONObject(raw)
            val restored = linkedMapOf<String, Entry>()
            for (name in json.keys()) {
                restored[name] = decodeEntry(json.getJSONObject(name))
            }
            entries.putAll(restored)
        }
        lastEncoded = raw ?: "{}"
        loaded = true
    }

    private fun decodeEntry(json: JSONObject): Entry {
        val decoder = Base64.getDecoder()
        val salt = decoder.decode(json.getString("salt"))
        val verifier = decoder.decode(json.getString("verifier"))
        require(salt.size == 16 && verifier.size == 32)
        val data = Data()
        val favorites = json.getJSONArray("favorites")
        for (i in 0 until favorites.length()) {
            val item = favorites.getJSONObject(i)
            val id = item.getString("elevatorId")
            val label = if (item.isNull("label")) null else item.getString("label")
            data.favorites[id] = Favorite(id, label)
        }
        val courses = json.getJSONArray("courses")
        for (i in 0 until courses.length()) {
            val course = courses.getJSONObject(i).toCourse()
            data.courses[course.id] = course
        }
        return Entry(salt, verifier, data)
    }

    private fun encodeEntry(entry: Entry): JSONObject {
        val encoder = Base64.getEncoder()
        val favorites = JSONArray()
        for (favorite in entry.data.favorites.values) {
            favorites.put(JSONObject().put("elevatorId", favorite.elevatorId)
                .put("label", favorite.label ?: JSONObject.NULL))
        }
        val courses = JSONArray()
        for (course in entry.data.courses.values) {
            courses.put(course.toBody().put("id", course.id))
        }
        return JSONObject()
            .put("salt", encoder.encodeToString(entry.salt))
            .put("verifier", encoder.encodeToString(entry.verifier))
            .put("favorites", favorites)
            .put("courses", courses)
    }

    private fun persist() {
        val json = JSONObject()
        for ((name, entry) in entries) json.put(name, encodeEntry(entry))
        val encoded = json.toString()
        if (encoded != lastEncoded) {
            storage.write(encoded)
            lastEncoded = encoded
        }
    }

    @Synchronized
    fun <T : Any> transact(data: Data, action: (Data) -> T): T {
        val favorites = LinkedHashMap(data.favorites)
        val courses = LinkedHashMap(data.courses)
        return try {
            val result = action(data)
            if (data.favorites != favorites || data.courses != courses) persist()
            result
        } catch (error: Throwable) {
            data.favorites.clear()
            data.favorites.putAll(favorites)
            data.courses.clear()
            data.courses.putAll(courses)
            throw error
        }
    }

    @Synchronized
    fun register(name: String, password: String) {
        ensureLoaded()
        if (validateRegistration(name, password).hasErrors) throw AccountRequestException(422)
        if (name in entries) throw AccountRequestException(409)
        val salt = ByteArray(16).also { SecureRandom().nextBytes(it) }
        entries[name] = Entry(salt, derive(password, salt))
        try {
            persist()
        } catch (error: Throwable) {
            entries.remove(name)
            throw error
        }
    }

    @Synchronized
    fun authenticate(name: String, password: String): Data {
        ensureLoaded()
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

