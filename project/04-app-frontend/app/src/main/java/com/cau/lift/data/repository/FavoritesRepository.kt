package com.cau.lift.data.repository

import com.cau.lift.data.model.Favorite
import java.net.URLEncoder
import org.json.JSONObject

class FavoritesRepository(private val account: AccountRepository) {
    suspend fun list(token: String): List<Favorite> {
        val array = account.authenticatedRequest("/api/v1/favorites", "GET", token)
            .getJSONArray("favorites")
        return List(array.length()) { parseFavorite(array.getJSONObject(it)) }
    }

    suspend fun add(token: String, elevatorId: String): Favorite {
        val body = JSONObject().put("elevatorId", elevatorId)
        val response = account.authenticatedRequest("/api/v1/favorites", "POST", token, body)
        return parseFavorite(response)
    }

    suspend fun update(token: String, elevatorId: String, label: String?): Favorite {
        val body = JSONObject().put("label", label ?: JSONObject.NULL)
        val response = account.authenticatedRequest(favoritePath(elevatorId), "PATCH", token, body)
        return parseFavorite(response)
    }

    suspend fun delete(token: String, elevatorId: String) {
        account.authenticatedRequest(favoritePath(elevatorId), "DELETE", token)
    }

    private fun favoritePath(elevatorId: String) =
        "/api/v1/favorites/" + URLEncoder.encode(elevatorId, "UTF-8").replace("+", "%20")

    private fun parseFavorite(item: JSONObject) = Favorite(
        elevatorId = item.getString("elevatorId"),
        label = if (item.isNull("label")) null else item.getString("label"),
    )
}
