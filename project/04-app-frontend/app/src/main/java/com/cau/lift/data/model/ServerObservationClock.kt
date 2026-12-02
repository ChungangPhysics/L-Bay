package com.cau.lift.data.model

/** 관측값이 아닌 HTTP Date로 서버 시각을 맞추고, 수신 사이에는 단조 시계로 진행한다. */
class ServerObservationClock(
    private val elapsedMillis: () -> Long = { System.nanoTime() / 1_000_000L },
) {
    private var serverAnchor: Long? = null
    private var elapsedAnchor = 0L
    private var lastServerDate = -1L

    @Synchronized
    fun synchronize(serverDateMillis: Long, roundTripMillis: Long) {
        if (serverDateMillis < 0 || serverDateMillis <= lastServerDate) return
        lastServerDate = serverDateMillis
        // HTTP Date는 초 단위이므로 중간값으로 추정한다. observedAtMillis는 보정하지 않는다.
        serverAnchor = serverDateMillis + 500L + roundTripMillis.coerceAtLeast(0L) / 2
        elapsedAnchor = elapsedMillis()
    }

    @Synchronized
    fun nowMillis(): Long? = serverAnchor?.let {
        it + (elapsedMillis() - elapsedAnchor).coerceAtLeast(0L)
    }
}
