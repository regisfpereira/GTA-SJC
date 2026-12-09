package com.example

import com.example.config.CoupleConfig
import com.example.map.SjcMapData
import com.example.model.GameRules
import com.example.model.Mission
import com.example.model.MissionStatus
import com.example.model.MissionType
import com.example.model.Redemption
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertNull
import org.junit.Assert.assertTrue
import org.junit.Test

class ExampleUnitTest {
    @Test
    fun `authorized couple email resolution allows only Régis and Inara with verified emails`() {
        assertEquals("a", CoupleConfig.resolveSlot("regisfpereira@yahoo.com.br", true))
        assertEquals("a", CoupleConfig.resolveSlot(" REGISFPEREIRA@YAHOO.COM.BR ", true))
        assertEquals("b", CoupleConfig.resolveSlot("xeniainara@gmail.com", true))
        assertNull(CoupleConfig.resolveSlot("regisfpereira@yahoo.com.br", false))
        assertNull(CoupleConfig.resolveSlot("outro@gmail.com", true))
        assertNull(CoupleConfig.resolveSlot(null, true))
    }

    @Test
    fun `map polygon accepts Aquarius and Urbanova and rejects outside points`() {
        assertTrue(SjcMapData.isInsideMunicipality(277f, 487f))
        assertTrue(SjcMapData.isInsideMunicipality(232f, 457f))
        assertFalse(SjcMapData.isInsideMunicipality(10f, 10f))

        val aquarius = SjcMapData.detectLocation(277f, 487f)
        assertEquals("Aquarius", aquarius.neighborhood)
        assertEquals("Região Central", aquarius.region)

        val urbanova = SjcMapData.detectLocation(232f, 457f)
        assertEquals("Urbanova", urbanova.neighborhood)
        assertEquals("Região Oeste", urbanova.region)
    }

    @Test
    fun `points balance levels and achievements compute accurately`() {
        val missions = listOf(
            Mission(id = "1", para = "a", status = MissionStatus.APPROVED, recompensa = 30, tipo = MissionType.COMIDA.name, foto = "data:image/jpeg;base64,abc"),
            Mission(id = "2", para = "a", status = MissionStatus.APPROVED, recompensa = 25, tipo = MissionType.PASSEIO.name),
            Mission(id = "3", para = "a", status = MissionStatus.DONE, recompensa = 40, tipo = MissionType.SURPRESA.name),
        )
        val redemptions = listOf(
            Redemption(id = "r1", resgatadoPor = "a", custo = 15)
        )
        val stats = GameRules.computeStats("a", "Régis", missions, redemptions)
        assertEquals(55, stats.earnedPoints)
        assertEquals(15, stats.spentPoints)
        assertEquals(40, stats.balancePoints)
        assertEquals(2, stats.level)
        assertEquals("Aprendiz", stats.levelTitle)
        assertTrue(stats.achievements.first { it.id == "first" }.unlocked)
        assertTrue(stats.achievements.first { it.id == "photographer" }.unlocked)
        assertFalse(stats.achievements.first { it.id == "hundred" }.unlocked)
    }
}
