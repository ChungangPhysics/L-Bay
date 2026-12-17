package com.cau.lift.data.repository

import android.util.Log
import com.cau.lift.data.model.Direction
import com.cau.lift.data.model.DoorStatus
import com.cau.lift.data.model.Elevator
import com.cau.lift.data.model.OperationStatus
import com.cau.lift.data.model.ServerObservationClock
import java.net.HttpURLConnection
import java.net.URL
import kotlinx.coroutines.CancellationException
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.currentCoroutineContext
import kotlinx.coroutines.delay
import kotlinx.coroutines.ensureActive
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.flow
import kotlinx.coroutines.withContext
import org.json.JSONArray
import org.json.JSONObject

/** 선택한 모의 운행 서버의 읽기 전용 조회. */
class HttpElevatorRepository(
    private val tokenProvider: () -> String? = { null },
    private val onUnauthorized: () -> Unit = {},
    private val origin: String = BackendConfig.BASE_URL,
) : ElevatorRepository {
    private val status = MutableStateFlow("모의 데이터 · 첫 응답 대기")
    private val observationClock = ServerObservationClock()
    @Volatile private var latestObservedAt: Long? = null
    private var lastClockLogElapsed = -1_000L

    @Synchronized
    override fun observationNowMillis(): Long? {
        val now = observationClock.nowMillis() ?: return null
        val elapsed = System.nanoTime() / 1_000_000L
        val observedAt = latestObservedAt
        if (observedAt != null && elapsed - lastClockLogElapsed >= 1_000L) {
            lastClockLogElapsed = elapsed
            Log.d("ElevatorClock", "observedAtMillis=$observedAt nowMillis=$now " +
                "ageMillis=${now - observedAt} deviceNowMillis=${System.currentTimeMillis()}")
        }
        return now
    }
    override val connectionStatus = status.asStateFlow()
    override fun getElevators(): List<Elevator> = emptyList()

    override fun observeElevators() = flow {
        while (true) {
            try {
                val elevators = withContext(Dispatchers.IO) { fetchElevators() }
                currentCoroutineContext().ensureActive()
                emit(elevators)
                status.value = "모의 데이터 · 서버 연결됨"
            } catch (cancelled: CancellationException) {
                throw cancelled
            } catch (error: Exception) {
                Log.w("ElevatorApi", "운행 조회 실패: ${error.message}", error)
                // 실패한 응답으로 마지막 성공 데이터와 서버 관측 시각을 덮어쓰지 않는다.
                status.value = "서버 연결 실패 · ⋮ 서버 설정에서 오프라인 데모 선택 가능"
            }
            delay(1_000)
        }
    }

    internal suspend fun testConnection() = withContext(Dispatchers.IO) {
        fetchElevators().size
    }

    private fun fetchElevators(): List<Elevator> {
        val startedAt = System.nanoTime()
        val connection = URL(origin + "/api/v1/elevators")
            .openConnection() as HttpURLConnection
        try {
            connection.requestMethod = "GET"
            connection.connectTimeout = 3_000
            connection.readTimeout = 3_000
            connection.useCaches = false
            connection.instanceFollowRedirects = false
            connection.setRequestProperty("Accept", "application/json")
            tokenProvider()?.let { connection.setRequestProperty("Authorization", "Bearer $it") }
            val responseCode = connection.responseCode
            if (responseCode == 401) onUnauthorized()
            check(responseCode in 200..299) { "운행 조회 실패: HTTP $responseCode" }
            val body = connection.inputStream.bufferedReader(Charsets.UTF_8).use { reader ->
                val buffer = CharArray(4096)
                buildString {
                    while (true) {
                        val count = reader.read(buffer)
                        if (count < 0) break
                        check(length + count <= 128 * 1024)
                        append(buffer, 0, count)
                    }
                }
            }
            val elevators = parseElevators(body)
            observationClock.synchronize(connection.getHeaderFieldDate("Date", -1L),
                (System.nanoTime() - startedAt) / 1_000_000L)
            latestObservedAt = elevators.firstOrNull()?.observedAtMillis
            return elevators
        } finally {
            connection.disconnect()
        }
    }
}

internal fun parseElevators(body: String): List<Elevator> {
    val response = JSONObject(body)
    require(response.getString("buildingId") == "cau-310" &&
        response.getBoolean("simulated") && response.getString("source") == "simulation")
    val array = response.getJSONArray("elevators")
    require(array.length() in 1..12)
    return List(array.length()) { index ->
        val item = array.getJSONObject(index)
        Elevator(
            id = item.getString("id"),
            currentFloor = item.getInt("currentFloor"),
            direction = Direction.valueOf(item.getString("direction")),
            doorStatus = DoorStatus.valueOf(item.getString("doorStatus")),
            operationStatus = OperationStatus.valueOf(item.getString("operationStatus")),
            loadPercent = item.optionalInt("loadPercent", 0..100),
            loadKg = item.optionalInt("loadKg", 0..Int.MAX_VALUE),
            ratedLoadKg = item.optionalInt("ratedLoadKg", 1..Int.MAX_VALUE),
            destinationFloors = item.getJSONArray("destinationFloors").floors(),
            servedFloors = item.getJSONArray("servedFloors").floors(),
            observedAtMillis = if (item.isNull("observedAtMillis")) null
                else item.getLong("observedAtMillis"),
        )
    }.also { values ->
        require(values.all { it.id.isNotBlank() && it.observedAtMillis != null })
        require(values.distinctBy { it.id }.size == values.size)
    }
}

private fun JSONArray.floors(): List<Int> = List(length()) { getInt(it) }

// 이전 서버에는 kg 필드가 없다. 누락되거나 유효하지 않은 수치를 0으로 표시하지 않는다.
private fun JSONObject.optionalInt(key: String, range: IntRange): Int? =
    opt(key)?.toString()?.toIntOrNull()?.takeIf { it in range }
