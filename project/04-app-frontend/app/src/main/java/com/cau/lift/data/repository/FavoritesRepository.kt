package com.cau.lift.data.repository

import com.cau.lift.data.model.Favorite
import java.net.URLEncoder
import org.json.JSONObject

class FavoritesRepository(private val account: AccountRepository) {
    suspend fun list(token: String): List<Favorite> {
        account.withDemoData(token) { it.favorites.values.toList() }?.let { return it }
        val array = account.authenticatedRequest("/api/v1/favorites", "GET", token)
            .getJSONArray("favorites")
        return List(array.length()) { parseFavorite(array.getJSONObject(it)) }
    }

    suspend fun add(token: String, elevatorId: String): Favorite {
        account.withDemoData(token) { data ->
            if (elevatorId in data.favorites) throw AccountRequestException(409)
            Favorite(elevatorId, null).also { data.favorites[elevatorId] = it }
        }?.let { return it }
        val body = JSONObject().put("elevatorId", elevatorId)
        val response = account.authenticatedRequest("/api/v1/favorites", "POST", token, body)
        return parseFavorite(response)
    }

    suspend fun update(token: String, elevatorId: String, label: String?): Favorite {
        account.withDemoData(token) { data ->
            val item = data.favorites[elevatorId] ?: throw AccountRequestException(404)
            item.copy(label = label).also { data.favorites[elevatorId] = it }
        }?.let { return it }
        val body = JSONObject().put("label", label ?: JSONObject.NULL)
        val response = account.authenticatedRequest(favoritePath(elevatorId), "PATCH", token, body)
        return parseFavorite(response)
    }

    suspend fun delete(token: String, elevatorId: String) {
        account.withDemoData(token) { it.favorites.remove(elevatorId) != null }?.let { return }
        account.authenticatedRequest(favoritePath(elevatorId), "DELETE", token)
    }

    private fun favoritePath(elevatorId: String) =
        "/api/v1/favorites/" + URLEncoder.encode(elevatorId, "UTF-8").replace("+", "%20")

    private fun parseFavorite(item: JSONObject) = Favorite(
        elevatorId = item.getString("elevatorId"),
        label = if (item.isNull("label")) null else item.getString("label"),
    )
}
