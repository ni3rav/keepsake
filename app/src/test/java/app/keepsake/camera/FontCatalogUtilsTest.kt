package app.keepsake.camera

import app.keepsake.camera.fonts.FontCatalogUtils
import org.junit.Assert.assertEquals
import org.junit.Assert.assertNull
import org.junit.Test

class FontCatalogUtilsTest {

    @Test
    fun stripsXssiPrefixAndParsesCatalog() {
        val raw = """
            )]}'
            {
              "familyMetadataList": [
                {"family": "Playfair Display", "category": "Serif", "popularity": 12, "fonts": {"400": {}, "700": {}}},
                {"family": "IBM Plex Mono", "category": "Monospace", "popularity": 42, "fonts": {"400": {}}},
                {"family": "Inter", "category": "Sans Serif", "popularity": 2, "fonts": {"400": {}, "700": {}}}
              ]
            }
        """.trimIndent()

        val parsed = FontCatalogUtils.parseCatalogJson(raw)
        assertEquals(3, parsed.size)
        // Sorted by popularity ascending
        assertEquals("Inter", parsed[0].family)
        assertEquals("Playfair Display", parsed[1].family)
        assertEquals("IBM Plex Mono", parsed[2].family)

        val monoOnly = FontCatalogUtils.filterFonts(parsed, "", category = "Monospace")
        assertEquals(listOf("IBM Plex Mono"), monoOnly.map { it.family })

        val search = FontCatalogUtils.filterFonts(parsed, "playfair")
        assertEquals(listOf("Playfair Display"), search.map { it.family })
    }

    @Test
    fun extractsDirectTtfUrlPreferringBoldNormal() {
        val css = """
            @font-face {
              font-family: 'Playfair Display';
              font-style: normal;
              font-weight: 400;
              src: url(https://fonts.gstatic.com/s/playfair/400.ttf) format('truetype');
            }
            @font-face {
              font-family: 'Playfair Display';
              font-style: normal;
              font-weight: 700;
              src: url(https://fonts.gstatic.com/s/playfair/700.ttf) format('truetype');
            }
        """.trimIndent()

        assertEquals("https://fonts.gstatic.com/s/playfair/700.ttf", FontCatalogUtils.extractTtfUrl(css))
        assertNull(FontCatalogUtils.extractTtfUrl("@font-face { src: url(https://example.com/a.woff2); }"))
    }

    @Test
    fun sanitizesFileNamesSafely() {
        assertEquals("playfair_display", FontCatalogUtils.sanitizeFileName("Playfair Display!"))
        assertEquals("custom_font", FontCatalogUtils.sanitizeFileName("///"))
    }
}
