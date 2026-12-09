package com.example.map

import androidx.compose.ui.graphics.Color
import com.example.ui.theme.RegionCentralColor
import com.example.ui.theme.RegionLesteColor
import com.example.ui.theme.RegionNorteColor
import com.example.ui.theme.RegionOesteColor
import com.example.ui.theme.RegionSfxColor
import com.example.ui.theme.RegionSudesteColor
import com.example.ui.theme.RegionSulColor
import kotlin.math.hypot

data class MapPoint(val x: Float, val y: Float)

data class MapRegion(
    val name: String,
    val color: Color,
    val polygon: List<MapPoint>,
)

data class NeighborhoodLabel(
    val name: String,
    val x: Float,
    val y: Float,
)

data class HighwayBadge(
    val label: String,
    val x: Float,
    val y: Float,
    val color: Color,
)

data class LocationInfo(
    val neighborhood: String,
    val region: String,
)

object SjcMapData {
    // ViewBoxes in SVG coordinate units
    const val URBAN_VB_X = 170f
    const val URBAN_VB_Y = 335f
    const val URBAN_VB_W = 340f
    const val URBAN_VB_H = 270f

    const val CITY_VB_X = 40f
    const val CITY_VB_Y = 0f
    const val CITY_VB_W = 480f
    const val CITY_VB_H = 600f

    val MUNICIPIO_POLYGON: List<MapPoint> = listOf(
        MapPoint(278f, 8f), MapPoint(262f, 20f), MapPoint(240f, 40f), MapPoint(205f, 62f),
        MapPoint(165f, 82f), MapPoint(135f, 100f), MapPoint(138f, 125f), MapPoint(150f, 150f),
        MapPoint(138f, 185f), MapPoint(124f, 232f), MapPoint(108f, 285f), MapPoint(90f, 338f),
        MapPoint(72f, 380f), MapPoint(63f, 410f), MapPoint(78f, 424f), MapPoint(105f, 428f),
        MapPoint(135f, 440f), MapPoint(165f, 452f), MapPoint(186f, 452f), MapPoint(206f, 490f),
        MapPoint(214f, 512f), MapPoint(232f, 538f), MapPoint(252f, 562f), MapPoint(290f, 585f),
        MapPoint(335f, 596f), MapPoint(375f, 590f), MapPoint(412f, 574f), MapPoint(445f, 552f),
        MapPoint(472f, 528f), MapPoint(492f, 505f), MapPoint(478f, 494f), MapPoint(460f, 488f),
        MapPoint(458f, 468f), MapPoint(466f, 430f), MapPoint(476f, 398f), MapPoint(468f, 368f),
        MapPoint(444f, 350f), MapPoint(412f, 344f), MapPoint(404f, 322f), MapPoint(385f, 295f),
        MapPoint(360f, 272f), MapPoint(332f, 258f), MapPoint(300f, 248f), MapPoint(275f, 262f),
        MapPoint(256f, 258f), MapPoint(247f, 232f), MapPoint(260f, 205f), MapPoint(275f, 170f),
        MapPoint(284f, 135f), MapPoint(296f, 105f), MapPoint(303f, 70f), MapPoint(298f, 36f),
    )

    val AREA_RURAL_POLYGON: List<MapPoint> = listOf(
        MapPoint(222f, 208f), MapPoint(247f, 232f), MapPoint(256f, 258f), MapPoint(275f, 262f),
        MapPoint(300f, 248f), MapPoint(332f, 258f), MapPoint(360f, 272f), MapPoint(385f, 295f),
        MapPoint(404f, 322f), MapPoint(385f, 345f), MapPoint(350f, 342f), MapPoint(320f, 352f),
        MapPoint(290f, 362f), MapPoint(270f, 376f), MapPoint(265f, 400f), MapPoint(268f, 418f),
        MapPoint(240f, 424f), MapPoint(205f, 436f), MapPoint(185f, 448f), MapPoint(175f, 430f),
        MapPoint(165f, 410f), MapPoint(185f, 380f), MapPoint(200f, 335f), MapPoint(215f, 290f),
        MapPoint(215f, 235f),
    )

    val REGION_NORTE = MapRegion(
        name = "Região Norte",
        color = RegionNorteColor,
        polygon = listOf(
            MapPoint(188f, 450f), MapPoint(205f, 436f), MapPoint(240f, 424f), MapPoint(268f, 416f),
            MapPoint(272f, 398f), MapPoint(285f, 375f), MapPoint(320f, 355f), MapPoint(345f, 338f),
            MapPoint(380f, 345f), MapPoint(410f, 346f), MapPoint(405f, 360f), MapPoint(360f, 358f),
            MapPoint(325f, 380f), MapPoint(322f, 415f), MapPoint(312f, 436f), MapPoint(285f, 436f),
            MapPoint(268f, 442f), MapPoint(250f, 442f), MapPoint(218f, 450f), MapPoint(200f, 455f),
        ),
    )

    val REGION_LESTE = MapRegion(
        name = "Região Leste",
        color = RegionLesteColor,
        polygon = listOf(
            MapPoint(322f, 380f), MapPoint(350f, 365f), MapPoint(395f, 362f), MapPoint(410f, 350f),
            MapPoint(445f, 350f), MapPoint(468f, 372f), MapPoint(473f, 400f), MapPoint(463f, 432f),
            MapPoint(455f, 470f), MapPoint(438f, 500f), MapPoint(412f, 524f), MapPoint(385f, 522f),
            MapPoint(352f, 492f), MapPoint(336f, 466f), MapPoint(325f, 440f), MapPoint(322f, 410f),
        ),
    )

    val REGION_SUDESTE = MapRegion(
        name = "Região Sudeste",
        color = RegionSudesteColor,
        polygon = listOf(
            MapPoint(336f, 466f), MapPoint(352f, 492f), MapPoint(385f, 522f), MapPoint(412f, 524f),
            MapPoint(425f, 540f), MapPoint(395f, 555f), MapPoint(370f, 560f), MapPoint(350f, 545f),
            MapPoint(335f, 520f), MapPoint(322f, 497f), MapPoint(325f, 480f),
        ),
    )

    val REGION_CENTRAL = MapRegion(
        name = "Região Central",
        color = RegionCentralColor,
        polygon = listOf(
            MapPoint(262f, 462f), MapPoint(285f, 442f), MapPoint(312f, 440f), MapPoint(325f, 448f),
            MapPoint(325f, 480f), MapPoint(322f, 497f), MapPoint(290f, 497f), MapPoint(268f, 488f),
        ),
    )

    val REGION_OESTE = MapRegion(
        name = "Região Oeste",
        color = RegionOesteColor,
        polygon = listOf(
            MapPoint(210f, 432f), MapPoint(248f, 430f), MapPoint(268f, 444f), MapPoint(262f, 462f),
            MapPoint(268f, 488f), MapPoint(290f, 497f), MapPoint(262f, 508f), MapPoint(250f, 522f),
            MapPoint(235f, 525f), MapPoint(218f, 512f), MapPoint(230f, 494f), MapPoint(226f, 472f),
            MapPoint(210f, 456f),
        ),
    )

    val REGION_SUL = MapRegion(
        name = "Região Sul",
        color = RegionSulColor,
        polygon = listOf(
            MapPoint(262f, 508f), MapPoint(290f, 497f), MapPoint(322f, 497f), MapPoint(335f, 522f),
            MapPoint(352f, 548f), MapPoint(375f, 562f), MapPoint(350f, 580f), MapPoint(320f, 590f),
            MapPoint(290f, 580f), MapPoint(268f, 558f), MapPoint(255f, 530f),
        ),
    )

    val REGION_SFX = MapRegion(
        name = "São Francisco Xavier",
        color = RegionSfxColor,
        polygon = listOf(
            MapPoint(213f, 113f), MapPoint(230f, 105f), MapPoint(255f, 108f), MapPoint(262f, 122f),
            MapPoint(250f, 132f), MapPoint(228f, 133f), MapPoint(215f, 125f),
        ),
    )

    // Ordered exactly as requested: Norte, Leste, Sudeste, Central, Oeste, Sul (SFX drawn above fog)
    val UNDER_FOG_REGIONS: List<MapRegion> = listOf(
        REGION_NORTE,
        REGION_LESTE,
        REGION_SUDESTE,
        REGION_CENTRAL,
        REGION_OESTE,
        REGION_SUL,
    )

    val LEGEND_REGIONS: List<Pair<String, Color>> = listOf(
        "Região Central" to RegionCentralColor,
        "Região Norte" to RegionNorteColor,
        "Região Sul" to RegionSulColor,
        "Região Sudeste" to RegionSudesteColor,
        "Região Leste" to RegionLesteColor,
        "Região Oeste" to RegionOesteColor,
        "São Francisco Xavier" to RegionSfxColor,
    )

    val FOG_POLYGON: List<MapPoint> = listOf(
        MapPoint(278f, 8f), MapPoint(262f, 20f), MapPoint(240f, 40f), MapPoint(205f, 62f),
        MapPoint(165f, 82f), MapPoint(135f, 100f), MapPoint(138f, 125f), MapPoint(150f, 150f),
        MapPoint(138f, 185f), MapPoint(124f, 232f), MapPoint(170f, 236f), MapPoint(222f, 208f),
        MapPoint(247f, 232f), MapPoint(260f, 205f), MapPoint(275f, 170f), MapPoint(284f, 135f),
        MapPoint(296f, 105f), MapPoint(303f, 70f), MapPoint(298f, 36f),
    )

    val REPRESA_JAGUARI_POLYGON: List<MapPoint> = listOf(
        MapPoint(70f, 395f),
        MapPoint(150f, 380f),
        MapPoint(142f, 412f),
        MapPoint(120f, 432f),
        MapPoint(90f, 428f),
    )

    val SP_050_POINTS: List<MapPoint> = listOf(
        MapPoint(225f, 345f),
        MapPoint(275f, 338f),
        MapPoint(322f, 275f),
    )

    val SP_060_POINTS: List<MapPoint> = listOf(
        MapPoint(300f, 470f),
        MapPoint(345f, 445f),
        MapPoint(400f, 420f),
        MapPoint(470f, 378f),
    )

    val SP_070_POINTS: List<MapPoint> = listOf(
        MapPoint(410f, 525f),
        MapPoint(476f, 494f),
    )

    val HIGHWAY_BADGES: List<HighwayBadge> = listOf(
        HighwayBadge("SP-050", 318f, 271f, Color(0xFFFACC15)),
        HighwayBadge("SP-050", 276f, 347f, Color(0xFFFACC15)),
        HighwayBadge("SP-060", 385f, 427f, Color(0xFFFB923C)),
        HighwayBadge("SP-070", 475f, 493f, Color(0xFFFB923C)),
    )

    val NEIGHBORHOOD_LABELS: List<NeighborhoodLabel> = listOf(
        NeighborhoodLabel("Altos de Santana", 242f, 437f),
        NeighborhoodLabel("Urbanova", 232f, 457f),
        NeighborhoodLabel("Colinas", 266f, 473f),
        NeighborhoodLabel("Aquarius", 277f, 487f),
        NeighborhoodLabel("Jd. Indústrias", 243f, 515f),
        NeighborhoodLabel("Parque Industrial", 303f, 509f),
        NeighborhoodLabel("Satélite", 321f, 491f),
        NeighborhoodLabel("Santana", 325f, 424f),
        NeighborhoodLabel("Bosque dos Eucaliptos", 300f, 532f),
        NeighborhoodLabel("Campo dos Alemães", 310f, 565f),
        NeighborhoodLabel("Interlagos", 358f, 553f),
        NeighborhoodLabel("Vista Verde", 381f, 448f),
        NeighborhoodLabel("Campo de São José", 386f, 477f),
        NeighborhoodLabel("Galo Branco", 413f, 383f),
        NeighborhoodLabel("Novo Horizonte", 438f, 462f),
        NeighborhoodLabel("São Francisco Xavier", 234f, 96f),
    )

    fun isPointInPolygon(x: Float, y: Float, polygon: List<MapPoint>): Boolean {
        if (polygon.size < 3) return false
        var inside = false
        var j = polygon.lastIndex
        for (i in polygon.indices) {
            val xi = polygon[i].x
            val yi = polygon[i].y
            val xj = polygon[j].x
            val yj = polygon[j].y
            val intersect = ((yi > y) != (yj > y)) &&
                (x < (xj - xi) * (y - yi) / ((yj - yi).takeIf { it != 0f } ?: 0.0001f) + xi)
            if (intersect) inside = !inside
            j = i
        }
        return inside
    }

    fun isInsideMunicipality(x: Float, y: Float): Boolean =
        isPointInPolygon(x, y, MUNICIPIO_POLYGON)

    fun detectLocation(x: Float, y: Float): LocationInfo {
        val region = when {
            isPointInPolygon(x, y, REGION_SFX.polygon) -> REGION_SFX.name
            isPointInPolygon(x, y, REGION_CENTRAL.polygon) -> REGION_CENTRAL.name
            isPointInPolygon(x, y, REGION_OESTE.polygon) -> REGION_OESTE.name
            isPointInPolygon(x, y, REGION_SUL.polygon) -> REGION_SUL.name
            isPointInPolygon(x, y, REGION_SUDESTE.polygon) -> REGION_SUDESTE.name
            isPointInPolygon(x, y, REGION_LESTE.polygon) -> REGION_LESTE.name
            isPointInPolygon(x, y, REGION_NORTE.polygon) -> REGION_NORTE.name
            isPointInPolygon(x, y, AREA_RURAL_POLYGON) -> "Área Rural"
            isPointInPolygon(x, y, FOG_POLYGON) -> "Região Norte (Sertão)"
            else -> "São José dos Campos"
        }

        val nearestNeighborhood = NEIGHBORHOOD_LABELS.minByOrNull { label ->
            hypot((x - label.x).toDouble(), (y - label.y).toDouble())
        }?.name ?: "Centro"

        return LocationInfo(
            neighborhood = nearestNeighborhood,
            region = region,
        )
    }
}
