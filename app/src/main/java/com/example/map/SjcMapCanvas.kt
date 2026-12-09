package com.example.map

import android.graphics.Paint
import android.graphics.Typeface
import androidx.compose.animation.AnimatedVisibility
import androidx.compose.animation.fadeIn
import androidx.compose.animation.fadeOut
import androidx.compose.foundation.Canvas
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.gestures.detectTapGestures
import androidx.compose.foundation.gestures.detectTransformGestures
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.statusBarsPadding
import androidx.compose.foundation.layout.widthIn
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.Add
import androidx.compose.material.icons.filled.Close
import androidx.compose.material.icons.filled.LocationCity
import androidx.compose.material.icons.filled.Map
import androidx.compose.material.icons.filled.Remove
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableFloatStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.Path
import androidx.compose.ui.graphics.StrokeCap
import androidx.compose.ui.graphics.StrokeJoin
import androidx.compose.ui.graphics.drawscope.DrawScope
import androidx.compose.ui.graphics.drawscope.Fill
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.graphics.nativeCanvas
import androidx.compose.ui.graphics.toArgb
import androidx.compose.ui.input.pointer.pointerInput
import androidx.compose.ui.layout.onSizeChanged
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.IntSize
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.example.model.DateHelpers
import com.example.model.Mission
import com.example.model.MissionImportance
import com.example.ui.theme.BlueAccent
import com.example.ui.theme.MapFogFill
import com.example.ui.theme.MapMunicipioFill
import com.example.ui.theme.MapMunicipioStroke
import com.example.ui.theme.MapRegionStroke
import com.example.ui.theme.MapRiverBlue
import com.example.ui.theme.MapRoadOrange
import com.example.ui.theme.MapRoadYellow
import com.example.ui.theme.MapRuralFill
import com.example.ui.theme.MapWater
import com.example.ui.theme.NavyCard
import com.example.ui.theme.NavyNight
import com.example.ui.theme.OverdueGray
import com.example.ui.theme.PinkAccent
import com.example.ui.theme.TextPrimary
import com.example.ui.theme.TextSecondary
import com.example.ui.theme.VictoryGold
import kotlin.math.hypot
import kotlin.math.min

private data class MapCamera(
    val centerX: Float,
    val centerY: Float,
    val baseScale: Float,
)

@Composable
fun SjcMapCanvas(
    missions: List<Mission>,
    mySlot: String,
    selectedMission: Mission?,
    isPickingLocation: Boolean,
    inspectedLocation: LocationInfo?,
    onSelectMission: (Mission?) -> Unit,
    onInspectLocation: (LocationInfo?) -> Unit,
    onLocationPicked: (Float, Float, LocationInfo) -> Unit,
    onOutsideMunicipalityTap: () -> Unit,
    onCancelPicking: () -> Unit,
    modifier: Modifier = Modifier,
    detailCardOverlay: @Composable () -> Unit = {},
) {
    var canvasSize by remember { mutableStateOf(IntSize.Zero) }
    var showLegend by remember { mutableStateOf(false) }

    // Camera state in SVG coordinates: center point (svgCenterX, svgCenterY) & zoom multiplier
    // Initial viewBox "170 335 340 270" -> center (340, 470), span (340 x 270)
    var svgCenterX by remember { mutableFloatStateOf(SjcMapData.URBAN_VB_X + SjcMapData.URBAN_VB_W / 2f) }
    var svgCenterY by remember { mutableFloatStateOf(SjcMapData.URBAN_VB_Y + SjcMapData.URBAN_VB_H / 2f) }
    var viewSpanW by remember { mutableFloatStateOf(SjcMapData.URBAN_VB_W) }
    var viewSpanH by remember { mutableFloatStateOf(SjcMapData.URBAN_VB_H) }

    fun computeScale(size: IntSize): Float {
        if (size.width <= 0 || size.height <= 0) return 1f
        return min(size.width / viewSpanW, size.height / viewSpanH)
    }

    fun applyUrbanView() {
        svgCenterX = SjcMapData.URBAN_VB_X + SjcMapData.URBAN_VB_W / 2f
        svgCenterY = SjcMapData.URBAN_VB_Y + SjcMapData.URBAN_VB_H / 2f
        viewSpanW = SjcMapData.URBAN_VB_W
        viewSpanH = SjcMapData.URBAN_VB_H
    }

    fun applyCityView() {
        svgCenterX = SjcMapData.CITY_VB_X + SjcMapData.CITY_VB_W / 2f
        svgCenterY = SjcMapData.CITY_VB_Y + SjcMapData.CITY_VB_H / 2f
        viewSpanW = SjcMapData.CITY_VB_W
        viewSpanH = SjcMapData.CITY_VB_H
    }

    fun zoomBy(factor: Float) {
        val newW = (viewSpanW / factor).coerceIn(90f, 700f)
        val newH = (viewSpanH / factor).coerceIn(72f, 760f)
        viewSpanW = newW
        viewSpanH = newH
    }

    val visibleMissions = remember(missions) {
        missions.filter { it.isVisibleOnMap() }
    }
    val todayIso = remember { DateHelpers.todayIso() }

    // Precompute Android Paints once
    val labelStrokePaint = remember {
        Paint(Paint.ANTI_ALIAS_FLAG).apply {
            color = Color(0xFF070B1A).toArgb()
            style = Paint.Style.STROKE
            strokeJoin = Paint.Join.ROUND
            textAlign = Paint.Align.CENTER
            typeface = Typeface.create(Typeface.DEFAULT, Typeface.BOLD)
        }
    }
    val labelFillPaint = remember {
        Paint(Paint.ANTI_ALIAS_FLAG).apply {
            color = Color.White.toArgb()
            style = Paint.Style.FILL
            textAlign = Paint.Align.CENTER
            typeface = Typeface.create(Typeface.DEFAULT, Typeface.BOLD)
        }
    }
    val badgeBgPaint = remember {
        Paint(Paint.ANTI_ALIAS_FLAG).apply {
            style = Paint.Style.FILL
        }
    }
    val badgeTextPaint = remember {
        Paint(Paint.ANTI_ALIAS_FLAG).apply {
            color = Color(0xFF070B1A).toArgb()
            style = Paint.Style.FILL
            textAlign = Paint.Align.CENTER
            typeface = Typeface.create(Typeface.DEFAULT, Typeface.BOLD)
        }
    }
    val emojiPaint = remember {
        Paint(Paint.ANTI_ALIAS_FLAG).apply {
            textAlign = Paint.Align.CENTER
        }
    }

    Box(
        modifier = modifier
            .background(MapWater)
            .onSizeChanged { canvasSize = it }
    ) {
        Canvas(
            modifier = Modifier
                .fillMaxSize()
                .testTag("sjc_map_canvas")
                .pointerInput(visibleMissions, isPickingLocation, canvasSize) {
                    detectTapGestures { tapOffset ->
                        val scale = computeScale(canvasSize)
                        if (scale <= 0f) return@detectTapGestures
                        val screenCx = canvasSize.width / 2f
                        val screenCy = canvasSize.height / 2f
                        val svgX = svgCenterX + (tapOffset.x - screenCx) / scale
                        val svgY = svgCenterY + (tapOffset.y - screenCy) / scale

                        if (isPickingLocation) {
                            if (SjcMapData.isInsideMunicipality(svgX, svgY)) {
                                val info = SjcMapData.detectLocation(svgX, svgY)
                                onLocationPicked(svgX, svgY, info)
                            } else {
                                onOutsideMunicipalityTap()
                            }
                            return@detectTapGestures
                        }

                        // Check mission pin hit (radius in screen pixels = 36px)
                        val hitRadiusSvg = 26f / scale.coerceAtLeast(0.5f)
                        val hitMission = visibleMissions.minByOrNull { m ->
                            hypot(svgX - m.x.toFloat(), svgY - m.y.toFloat())
                        }?.takeIf { m ->
                            val distPx = hypot(svgX - m.x.toFloat(), svgY - m.y.toFloat()) * scale
                            distPx <= 38f || hypot(svgX - m.x.toFloat(), svgY - m.y.toFloat()) <= hitRadiusSvg
                        }

                        if (hitMission != null) {
                            onSelectMission(hitMission)
                            onInspectLocation(LocationInfo(hitMission.bairro, hitMission.regiao))
                        } else {
                            onSelectMission(null)
                            if (SjcMapData.isInsideMunicipality(svgX, svgY)) {
                                onInspectLocation(SjcMapData.detectLocation(svgX, svgY))
                            } else {
                                onInspectLocation(null)
                            }
                        }
                    }
                }
                .pointerInput(canvasSize) {
                    detectTransformGestures { _, pan, zoom, _ ->
                        val scale = computeScale(canvasSize)
                        if (scale > 0f) {
                            if (zoom != 1f) {
                                zoomBy(zoom)
                            }
                            val newScale = computeScale(canvasSize)
                            svgCenterX = (svgCenterX - pan.x / newScale).coerceIn(20f, 540f)
                            svgCenterY = (svgCenterY - pan.y / newScale).coerceIn(-20f, 640f)
                        }
                    }
                }
        ) {
            val scale = computeScale(IntSize(size.width.toInt(), size.height.toInt()))
            val screenCx = size.width / 2f
            val screenCy = size.height / 2f

            fun toScreen(pt: MapPoint): Offset = Offset(
                x = screenCx + (pt.x - svgCenterX) * scale,
                y = screenCy + (pt.y - svgCenterY) * scale,
            )

            fun toScreenXY(x: Float, y: Float): Offset = Offset(
                x = screenCx + (x - svgCenterX) * scale,
                y = screenCy + (y - svgCenterY) * scale,
            )

            // 1. Water background
            drawRect(color = MapWater)

            // Subtle open-world tactical grid lines on water
            val gridStep = 40f * scale
            if (gridStep >= 18f) {
                var gx = (screenCx - svgCenterX * scale) % gridStep
                while (gx < size.width) {
                    drawLine(
                        color = Color(0x186EC1FF),
                        start = Offset(gx, 0f),
                        end = Offset(gx, size.height),
                        strokeWidth = 1f,
                    )
                    gx += gridStep
                }
                var gy = (screenCy - svgCenterY * scale) % gridStep
                while (gy < size.height) {
                    drawLine(
                        color = Color(0x186EC1FF),
                        start = Offset(0f, gy),
                        end = Offset(size.width, gy),
                        strokeWidth = 1f,
                    )
                    gy += gridStep
                }
            }

            // 2. Município base polygon (#1D3A4A, white border 2.5)
            val municipioPath = buildPolygonPath(SjcMapData.MUNICIPIO_POLYGON, ::toScreen)
            drawPath(path = municipioPath, color = MapMunicipioFill, style = Fill)

            // 3. Área Rural (#2D5A45, alpha .55)
            val ruralPath = buildPolygonPath(SjcMapData.AREA_RURAL_POLYGON, ::toScreen)
            drawPath(path = ruralPath, color = MapRuralFill.copy(alpha = 0.55f), style = Fill)

            // 4. Regiões below fog (Norte, Leste, Sudeste, Central, Oeste, Sul)
            for (region in SjcMapData.UNDER_FOG_REGIONS) {
                val rPath = buildPolygonPath(region.polygon, ::toScreen)
                drawPath(path = rPath, color = region.color.copy(alpha = 0.80f), style = Fill)
                drawPath(
                    path = rPath,
                    color = MapRegionStroke,
                    style = Stroke(width = 1.2f * scale, join = StrokeJoin.Round),
                )
            }

            // 5. Represa de Jaguari & Rio Paraíba do Sul
            val represaPath = buildPolygonPath(SjcMapData.REPRESA_JAGUARI_POLYGON, ::toScreen)
            drawPath(path = represaPath, color = MapRiverBlue.copy(alpha = 0.85f), style = Fill)
            drawPath(
                path = represaPath,
                color = Color(0xFF8EC5FF).copy(alpha = 0.6f),
                style = Stroke(width = 0.9f * scale, join = StrokeJoin.Round),
            )

            val riverPath = Path().apply {
                val p0 = toScreenXY(255f, 190f)
                val p1 = toScreenXY(195f, 280f)
                val p2 = toScreenXY(150f, 400f)
                val p3 = toScreenXY(140f, 446f)
                moveTo(p0.x, p0.y)
                cubicTo(p1.x, p1.y, p2.x, p2.y, p3.x, p3.y)
            }
            drawPath(
                path = riverPath,
                color = MapRiverBlue,
                style = Stroke(width = 2.2f * scale, cap = StrokeCap.Round, join = StrokeJoin.Round),
            )

            // 6. Rodovias (SP-050, SP-060 / Carvalho Pinto, SP-070)
            drawPolyline(SjcMapData.SP_050_POINTS, MapRoadYellow, 1.4f * scale, ::toScreen)
            drawPolyline(SjcMapData.SP_060_POINTS, MapRoadOrange, 1.5f * scale, ::toScreen)
            drawPolyline(SjcMapData.SP_070_POINTS, MapRoadOrange, 1.4f * scale, ::toScreen)

            // 7. Fog (#070B1A, alpha .82, white border 2)
            val fogPath = buildPolygonPath(SjcMapData.FOG_POLYGON, ::toScreen)
            drawPath(path = fogPath, color = MapFogFill.copy(alpha = 0.82f), style = Fill)
            drawPath(
                path = fogPath,
                color = Color.White.copy(alpha = 0.85f),
                style = Stroke(width = 2.0f * scale, join = StrokeJoin.Round),
            )

            // 8. São Francisco Xavier (drawn ON TOP of fog)
            val sfxPath = buildPolygonPath(SjcMapData.REGION_SFX.polygon, ::toScreen)
            drawPath(path = sfxPath, color = SjcMapData.REGION_SFX.color.copy(alpha = 0.85f), style = Fill)
            drawPath(
                path = sfxPath,
                color = MapRegionStroke,
                style = Stroke(width = 1.2f * scale, join = StrokeJoin.Round),
            )

            // 9. Contorno branco do município por cima (#EEF3FF, 2.5)
            drawPath(
                path = municipioPath,
                color = MapMunicipioStroke,
                style = Stroke(width = 2.5f * scale, join = StrokeJoin.Round),
            )

            // 10. Placas de rodovias & Rótulos dos bairros
            val nativeCanvas = drawContext.canvas.nativeCanvas
            val highwayTextSize = (4.6f * scale).coerceAtLeast(16f)
            badgeTextPaint.textSize = highwayTextSize
            for (badge in SjcMapData.HIGHWAY_BADGES) {
                val pos = toScreenXY(badge.x, badge.y)
                val halfW = highwayTextSize * 1.9f
                val halfH = highwayTextSize * 0.72f
                badgeBgPaint.color = badge.color.toArgb()
                nativeCanvas.drawRoundRect(
                    pos.x - halfW,
                    pos.y - halfH,
                    pos.x + halfW,
                    pos.y + halfH,
                    halfH * 0.55f,
                    halfH * 0.55f,
                    badgeBgPaint,
                )
                nativeCanvas.drawText(
                    badge.label,
                    pos.x,
                    pos.y + highwayTextSize * 0.34f,
                    badgeTextPaint,
                )
            }

            val labelTextSize = (6.5f * scale).coerceIn(22f, 44f)
            labelStrokePaint.textSize = labelTextSize
            labelStrokePaint.strokeWidth = (labelTextSize * 0.24f).coerceAtLeast(3f)
            labelFillPaint.textSize = labelTextSize
            for (label in SjcMapData.NEIGHBORHOOD_LABELS) {
                val pos = toScreenXY(label.x, label.y)
                nativeCanvas.drawText(label.name, pos.x, pos.y, labelStrokePaint)
                nativeCanvas.drawText(label.name, pos.x, pos.y, labelFillPaint)
            }

            // 11. Mission Pins
            for (mission in visibleMissions) {
                val center = toScreenXY(mission.x.toFloat(), mission.y.toFloat())
                val isSelected = selectedMission?.id == mission.id
                val isOverdue = mission.isOverdue(todayIso)
                val isReceived = mission.para == mySlot
                val isMain = mission.missionImportance == MissionImportance.MAIN

                val pinColor = when {
                    isOverdue -> OverdueGray
                    isReceived -> PinkAccent
                    else -> BlueAccent
                }

                val baseRadius = (if (isMain) 8.5f else 7.5f) * scale.coerceIn(1.3f, 3.0f)
                val radius = if (isSelected) baseRadius * 1.38f else baseRadius

                if (isSelected) {
                    drawCircle(
                        color = VictoryGold.copy(alpha = 0.35f),
                        radius = radius * 1.45f,
                        center = center,
                    )
                    drawCircle(
                        color = VictoryGold,
                        radius = radius * 1.15f,
                        center = center,
                        style = Stroke(width = 3f),
                    )
                }

                if (isMain) {
                    drawCircle(
                        color = pinColor,
                        radius = radius,
                        center = center,
                    )
                    drawCircle(
                        color = Color.White,
                        radius = radius,
                        center = center,
                        style = Stroke(width = 2.2f),
                    )
                } else {
                    // Optional = hollow ring with dark translucent core for readability
                    drawCircle(
                        color = NavyNight.copy(alpha = 0.85f),
                        radius = radius,
                        center = center,
                    )
                    drawCircle(
                        color = pinColor,
                        radius = radius,
                        center = center,
                        style = Stroke(width = 4.2f),
                    )
                }

                emojiPaint.textSize = radius * 1.12f
                val fm = emojiPaint.fontMetrics
                val emojiY = center.y - (fm.ascent + fm.descent) / 2f
                nativeCanvas.drawText(mission.missionType.emoji, center.x, emojiY, emojiPaint)
            }
        }

        // Top-left: "Legenda" button
        Column(
            modifier = Modifier
                .align(Alignment.TopStart)
                .statusBarsPadding()
                .padding(10.dp),
            verticalArrangement = Arrangement.spacedBy(8.dp),
        ) {
            Surface(
                shape = RoundedCornerShape(12.dp),
                color = NavyNight.copy(alpha = 0.88f),
                modifier = Modifier
                    .border(1.dp, Color.White.copy(alpha = 0.16f), RoundedCornerShape(12.dp))
                    .clip(RoundedCornerShape(12.dp))
                    .clickable { showLegend = !showLegend }
                    .testTag("legend_button"),
            ) {
                Row(
                    modifier = Modifier.padding(horizontal = 12.dp, vertical = 9.dp),
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(6.dp),
                ) {
                    Icon(
                        imageVector = Icons.Default.Map,
                        contentDescription = "Legenda do mapa",
                        tint = BlueAccent,
                        modifier = Modifier.size(18.dp),
                    )
                    Text(
                        text = "Legenda",
                        style = MaterialTheme.typography.labelLarge,
                        color = TextPrimary,
                    )
                }
            }

            AnimatedVisibility(
                visible = showLegend,
                enter = fadeIn(),
                exit = fadeOut(),
            ) {
                LegendCard(onDismiss = { showLegend = false })
            }
        }

        // Top-center: Inspected location OR picking-location banner
        if (isPickingLocation) {
            Surface(
                shape = RoundedCornerShape(16.dp),
                color = PinkAccent,
                shadowElevation = 6.dp,
                modifier = Modifier
                    .align(Alignment.TopCenter)
                    .statusBarsPadding()
                    .padding(top = 10.dp, start = 96.dp, end = 96.dp),
            ) {
                Row(
                    modifier = Modifier.padding(horizontal = 14.dp, vertical = 8.dp),
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(8.dp),
                ) {
                    Text(
                        text = "📍 Toque no mapa para escolher o local",
                        style = MaterialTheme.typography.labelLarge.copy(fontWeight = FontWeight.Bold),
                        color = NavyNight,
                    )
                    Icon(
                        imageVector = Icons.Default.Close,
                        contentDescription = "Cancelar escolha de local",
                        tint = NavyNight,
                        modifier = Modifier
                            .size(20.dp)
                            .clickable { onCancelPicking() },
                    )
                }
            }
        } else if (inspectedLocation != null) {
            Surface(
                shape = RoundedCornerShape(14.dp),
                color = NavyNight.copy(alpha = 0.88f),
                modifier = Modifier
                    .align(Alignment.TopCenter)
                    .statusBarsPadding()
                    .padding(top = 10.dp, start = 100.dp, end = 100.dp)
                    .border(1.dp, BlueAccent.copy(alpha = 0.45f), RoundedCornerShape(14.dp)),
            ) {
                Text(
                    text = "📍 ${inspectedLocation.neighborhood} · ${inspectedLocation.region}",
                    style = MaterialTheme.typography.labelLarge,
                    color = TextPrimary,
                    modifier = Modifier.padding(horizontal = 12.dp, vertical = 7.dp),
                )
            }
        }

        // Top-right: Zoom controls (+, −, Urbana, Cidade toda)
        Column(
            modifier = Modifier
                .align(Alignment.TopEnd)
                .statusBarsPadding()
                .padding(10.dp),
            horizontalAlignment = Alignment.End,
            verticalArrangement = Arrangement.spacedBy(6.dp),
        ) {
            Surface(
                shape = RoundedCornerShape(12.dp),
                color = NavyNight.copy(alpha = 0.88f),
                modifier = Modifier.border(1.dp, Color.White.copy(alpha = 0.16f), RoundedCornerShape(12.dp)),
            ) {
                Column(horizontalAlignment = Alignment.CenterHorizontally) {
                    IconButton(
                        onClick = { zoomBy(1.35f) },
                        modifier = Modifier
                            .size(44.dp)
                            .testTag("zoom_in_button"),
                    ) {
                        Icon(
                            imageVector = Icons.Default.Add,
                            contentDescription = "Aproximar zoom",
                            tint = TextPrimary,
                        )
                    }
                    Box(
                        modifier = Modifier
                            .size(width = 28.dp, height = 1.dp)
                            .background(Color.White.copy(alpha = 0.14f)),
                    )
                    IconButton(
                        onClick = { zoomBy(1f / 1.35f) },
                        modifier = Modifier
                            .size(44.dp)
                            .testTag("zoom_out_button"),
                    ) {
                        Icon(
                            imageVector = Icons.Default.Remove,
                            contentDescription = "Afastar zoom",
                            tint = TextPrimary,
                        )
                    }
                }
            }

            Row(horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                MapPresetChip(
                    label = "Urbana",
                    onClick = { applyUrbanView() },
                    testTag = "zoom_urban_button",
                )
                MapPresetChip(
                    label = "Cidade",
                    onClick = { applyCityView() },
                    testTag = "zoom_city_button",
                )
            }
        }

        // Bottom-left: Mission Detail Card overlay
        Box(
            modifier = Modifier
                .align(Alignment.BottomStart)
                .padding(12.dp)
                .widthIn(max = 360.dp),
        ) {
            detailCardOverlay()
        }
    }
}

@Composable
private fun MapPresetChip(
    label: String,
    onClick: () -> Unit,
    testTag: String,
) {
    Surface(
        shape = RoundedCornerShape(10.dp),
        color = NavyNight.copy(alpha = 0.88f),
        modifier = Modifier
            .border(1.dp, Color.White.copy(alpha = 0.16f), RoundedCornerShape(10.dp))
            .clip(RoundedCornerShape(10.dp))
            .clickable(onClick = onClick)
            .testTag(testTag),
    ) {
        Row(
            modifier = Modifier.padding(horizontal = 10.dp, vertical = 7.dp),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.spacedBy(4.dp),
        ) {
            Icon(
                imageVector = Icons.Default.LocationCity,
                contentDescription = label,
                tint = BlueAccent,
                modifier = Modifier.size(14.dp),
            )
            Text(
                text = label,
                style = MaterialTheme.typography.labelSmall,
                color = TextPrimary,
            )
        }
    }
}

@Composable
private fun LegendCard(onDismiss: () -> Unit) {
    Surface(
        shape = RoundedCornerShape(16.dp),
        color = NavyCard.copy(alpha = 0.95f),
        shadowElevation = 8.dp,
        modifier = Modifier
            .widthIn(max = 260.dp)
            .border(1.dp, Color.White.copy(alpha = 0.18f), RoundedCornerShape(16.dp)),
    ) {
        Column(modifier = Modifier.padding(12.dp), verticalArrangement = Arrangement.spacedBy(6.dp)) {
            Row(
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.SpaceBetween,
            ) {
                Text(
                    text = "Regiões e Pinos",
                    style = MaterialTheme.typography.titleMedium,
                    color = TextPrimary,
                    modifier = Modifier.weight(1f),
                )
                Icon(
                    imageVector = Icons.Default.Close,
                    contentDescription = "Fechar legenda",
                    tint = TextSecondary,
                    modifier = Modifier
                        .size(20.dp)
                        .clickable { onDismiss() },
                )
            }

            SjcMapData.LEGEND_REGIONS.forEach { (name, color) ->
                Row(
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(8.dp),
                ) {
                    Box(
                        modifier = Modifier
                            .size(12.dp)
                            .clip(RoundedCornerShape(3.dp))
                            .background(color),
                    )
                    Text(
                        text = name,
                        style = MaterialTheme.typography.bodyMedium,
                        color = TextSecondary,
                    )
                }
            }

            Spacer(modifier = Modifier.height(4.dp))
            Box(
                modifier = Modifier
                    .height(1.dp)
                    .fillMaxWidth()
                    .background(Color.White.copy(alpha = 0.1f)),
            )

            LegendPinRow(color = PinkAccent, filled = true, label = "Pino cheio = principal")
            LegendPinRow(color = PinkAccent, filled = false, label = "Pino vazado = opcional")
            LegendPinRow(color = PinkAccent, filled = true, label = "Rosa = recebida")
            LegendPinRow(color = BlueAccent, filled = true, label = "Azul = enviada")
            LegendPinRow(color = OverdueGray, filled = true, label = "Cinza = vencida")
        }
    }
}

@Composable
private fun LegendPinRow(color: Color, filled: Boolean, label: String) {
    Row(
        verticalAlignment = Alignment.CenterVertically,
        horizontalArrangement = Arrangement.spacedBy(8.dp),
    ) {
        Box(
            modifier = Modifier
                .size(12.dp)
                .clip(CircleShape)
                .then(
                    if (filled) Modifier.background(color)
                    else Modifier.border(2.5.dp, color, CircleShape)
                ),
        )
        Text(
            text = label,
            style = MaterialTheme.typography.labelSmall,
            color = TextSecondary,
            fontSize = 11.sp,
        )
    }
}

private fun buildPolygonPath(
    points: List<MapPoint>,
    toScreen: (MapPoint) -> Offset,
): Path = Path().apply {
    if (points.isEmpty()) return@apply
    val first = toScreen(points.first())
    moveTo(first.x, first.y)
    for (i in 1 until points.size) {
        val pt = toScreen(points[i])
        lineTo(pt.x, pt.y)
    }
    close()
}

private fun DrawScope.drawPolyline(
    points: List<MapPoint>,
    color: Color,
    strokeWidth: Float,
    toScreen: (MapPoint) -> Offset,
) {
    if (points.size < 2) return
    val path = Path().apply {
        val first = toScreen(points.first())
        moveTo(first.x, first.y)
        for (i in 1 until points.size) {
            val pt = toScreen(points[i])
            lineTo(pt.x, pt.y)
        }
    }
    drawPath(
        path = path,
        color = color,
        style = Stroke(width = strokeWidth, cap = StrokeCap.Round, join = StrokeJoin.Round),
    )
}
