package com.cau.lift

import com.cau.lift.data.model.isValidFavoriteLabel
import com.cau.lift.data.model.favoriteElevatorName
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertTrue
import org.junit.Test

class FavoriteLabelTest {
    @Test
    fun favoriteNamesUsePlanMappingWithoutLiveDataOrMemo() {
        assertEquals("A 엘리베이터", favoriteElevatorName("mock-elevator-1"))
        assertEquals("2번 엘리베이터", favoriteElevatorName("mock-elevator-2"))
        assertEquals("B 엘리베이터", favoriteElevatorName("mock-elevator-7"))
        assertEquals("unknown-server-id", favoriteElevatorName("unknown-server-id"))
    }
    @Test
    fun labelUsesOneToFortyCharactersAndEmptyRequiresExplicitRemoval() {
        assertFalse(isValidFavoriteLabel(""))
        assertTrue(isValidFavoriteLabel("2번"))
        assertTrue(isValidFavoriteLabel("가".repeat(40)))
        assertFalse(isValidFavoriteLabel("가".repeat(41)))
        assertTrue(isValidFavoriteLabel("🚪".repeat(40)))
        assertFalse(isValidFavoriteLabel("🚪".repeat(41)))
    }
}
