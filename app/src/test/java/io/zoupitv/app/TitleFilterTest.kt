package io.zoupitv.app

import io.zoupitv.app.data.ConfigStore
import io.zoupitv.app.data.TitleFilter
import io.zoupitv.app.data.Whitelist
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertNotEquals
import org.junit.Assert.assertTrue
import org.junit.Test

/** The parent's blocked-words rule: matching and sync. */
class TitleFilterTest {

    @Test
    fun `matches whole words regardless of case and accents`() {
        val f = TitleFilter(listOf("prank", "évadé", "  "))
        assertTrue(f.blocks("PRANK WARS: the finale"))
        assertTrue(f.blocks("Best prank!"))
        assertTrue(f.blocks("L'evade du zoo"))
        assertFalse(f.blocks("Pranksters of the sea"))
        assertFalse(f.blocks("Cooking with grandma"))
    }

    @Test
    fun `phrases match as a unit and special characters are literal`() {
        val f = TitleFilter(listOf("try not to laugh", "c++"))
        assertTrue(f.blocks("Try Not To Laugh challenge #4"))
        assertFalse(f.blocks("Try to not laugh"))
        assertTrue(f.blocks("Learn C++ in 10 minutes"))
        assertFalse(f.blocks("Learn C in 10 minutes"))
    }

    @Test
    fun `empty filter blocks nothing`() {
        assertFalse(TitleFilter(emptyList()).blocks("anything"))
    }

    @Test
    fun `blocked words round-trip, are omitted when unset, and move the fingerprint`() {
        val plain = Whitelist(emptyList(), emptySet())
        assertFalse(ConfigStore.toJson(plain).contains("blockedWords"))
        assertEquals(emptyList<String>(), ConfigStore.fromJson(ConfigStore.toJson(plain)).blockedWords)

        val ruled = plain.copy(blockedWords = listOf("prank", "try not to laugh"))
        assertEquals(ruled.blockedWords, ConfigStore.fromJson(ConfigStore.toJson(ruled)).blockedWords)
        assertNotEquals(ConfigStore.fingerprint(plain), ConfigStore.fingerprint(ruled))
    }
}
