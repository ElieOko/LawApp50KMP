package emy.partners.lawapp

import emy.partners.lawapp.data.remote.contenu.TypeContenuDto
import emy.partners.lawapp.data.remote.contenu.parseTypeContenuList
import kotlin.test.Test
import kotlin.test.assertEquals
import kotlin.test.assertTrue

class TypeContenuMappingTest {

    @Test
    fun parsesProtectedTypeContenuListAndLabels() {
        val body = """
            {"typeContenus":[
              {"id":1,"name":"TEXTE","active":true},
              {"id":2,"name":"IMAGE","active":true},
              {"id":3,"name":"VIDEO","active":true},
              {"id":9,"name":"Masque","active":false}
            ]}
        """.trimIndent()
        val types = parseTypeContenuList(body)
        assertEquals(3, types.size)
        assertEquals(listOf(1L, 2L, 3L), types.map { it.id })
        assertEquals("Texte", types.first().displayLabel())
        assertEquals("Text", types.first().displayLabel(english = true))
        assertEquals("Image", types[1].displayLabel())
        assertEquals("Vidéo", types[2].displayLabel())
        assertEquals("Video", types[2].displayLabel(english = true))
        assertTrue(types.none { it.id == 9L })
    }

    @Test
    fun keepsUnknownTypeNames() {
        val type = TypeContenuDto(id = 8, name = "PODCAST", active = true)
        assertEquals("PODCAST", type.displayLabel())
        assertEquals("Link", TypeContenuDto(id = 4, name = "LIEN", active = true).displayLabel(english = true))
        assertEquals("Lien", TypeContenuDto(id = 4, name = "LIEN", active = true).displayLabel())
    }
}
