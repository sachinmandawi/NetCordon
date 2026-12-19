package com.sachinmandawi.netcordon

import com.sachinmandawi.netcordon.themes.ThemeCatalog
import com.sachinmandawi.netcordon.themes.ThemeMode
import com.sachinmandawi.netcordon.themes.themeHasArt
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertNotNull
import org.junit.Assert.assertNull
import org.junit.Assert.assertTrue
import org.junit.Test

class ThemePackTest {

    @Test
    fun testCatalogCountsAndDefaults() {
        assertEquals(16, ThemeCatalog.lightThemes.size)
        assertEquals(30, ThemeCatalog.darkThemes.size)
        assertEquals(46, ThemeCatalog.all.size)
        assertEquals(46, ThemeCatalog.all.map { it.id }.toSet().size)

        val lightDefault = ThemeCatalog.defaultFor(dark = false)
        val darkDefault = ThemeCatalog.defaultFor(dark = true)
        assertEquals("netcordon_light", lightDefault.id)
        assertEquals("netcordon_dark", darkDefault.id)
        assertFalse(lightDefault.dark)
        assertTrue(darkDefault.dark)
        assertTrue(lightDefault.isDefault)
        assertTrue(darkDefault.isDefault)
    }

    @Test
    fun testAllIllustratedThemesHaveArtwork() {
        val illustrated = ThemeCatalog.all.filter { it.hasArt }
        assertEquals(18, illustrated.size)
        assertEquals(7, illustrated.count { !it.dark })
        assertEquals(11, illustrated.count { it.dark })
        illustrated.forEach { spec ->
            assertTrue("Missing artwork for ${spec.id}", themeHasArt(spec.id))
        }
        assertFalse(themeHasArt("netcordon_light"))
        assertFalse(themeHasArt("netcordon_dark"))
        assertFalse(themeHasArt("discord"))
    }

    @Test
    fun testResolveForFallbackAndModeEnum() {
        assertEquals("starry_night", ThemeCatalog.resolveFor("starry_night", dark = true).id)
        assertEquals("netcordon_light", ThemeCatalog.resolveFor("starry_night", dark = false).id)
        assertEquals("netcordon_dark", ThemeCatalog.resolveFor("missing_id", dark = true).id)
        assertEquals("antigem_light", ThemeCatalog.find("antigem_light")?.id)
        assertNull(ThemeCatalog.find("does_not_exist"))
        assertNotNull(ThemeCatalog.find("discord"))
        assertEquals(listOf(ThemeMode.SYSTEM, ThemeMode.LIGHT, ThemeMode.DARK, ThemeMode.MATERIAL), ThemeMode.entries)
    }

    @Test
    fun testContrastAndPaletteGeneration() {
        val light = ThemeCatalog.defaultFor(dark = false)
        val dark = ThemeCatalog.defaultFor(dark = true)
        assertTrue(ThemeCatalog.contrast(light.textColor, light.bgColor) > 4.5f)
        assertTrue(ThemeCatalog.contrast(dark.textColor, dark.bgColor) > 4.5f)
        assertEquals(light.primaryColor, light.toThemePalette().accent)
        assertEquals(dark.primaryColor, dark.toThemePalette().accent)
        assertEquals(light.bgColor, light.toColorScheme().background)
        assertEquals(dark.bgColor, dark.toColorScheme().background)
    }
}
