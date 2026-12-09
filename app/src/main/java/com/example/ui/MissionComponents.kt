package com.example.ui

import android.net.Uri
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.result.PickVisualMediaRequest
import androidx.activity.result.contract.ActivityResultContracts
import androidx.compose.foundation.Image
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.horizontalScroll
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.widthIn
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.CalendarToday
import androidx.compose.material.icons.filled.Check
import androidx.compose.material.icons.filled.Close
import androidx.compose.material.icons.filled.DeleteOutline
import androidx.compose.material.icons.filled.PhotoCamera
import androidx.compose.material.icons.filled.Refresh
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.DatePicker
import androidx.compose.material3.DatePickerDialog
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.FilterChip
import androidx.compose.material3.FilterChipDefaults
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.material3.rememberDatePickerState
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.input.KeyboardType
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.window.Dialog
import com.example.map.LocationInfo
import com.example.model.DateHelpers
import com.example.model.Mission
import com.example.model.MissionImportance
import com.example.model.MissionRecurrence
import com.example.model.MissionStatus
import com.example.model.MissionType
import com.example.ui.theme.BlueAccent
import com.example.ui.theme.DangerRed
import com.example.ui.theme.EmeraldOnline
import com.example.ui.theme.NavyBorder
import com.example.ui.theme.NavyCard
import com.example.ui.theme.NavyCardElevated
import com.example.ui.theme.NavyNight
import com.example.ui.theme.OverdueGray
import com.example.ui.theme.PinkAccent
import com.example.ui.theme.TextMuted
import com.example.ui.theme.TextPrimary
import com.example.ui.theme.TextSecondary
import com.example.ui.theme.VictoryGold
import com.example.util.ImageUtils
import kotlinx.coroutines.launch
import java.text.SimpleDateFormat
import java.util.Date
import java.util.Locale
import java.util.TimeZone

@Composable
fun MissionDetailOverlayCard(
    mission: Mission,
    mySlot: String,
    myName: String,
    partnerName: String,
    isBusy: Boolean,
    onDismiss: () -> Unit,
    onRespond: (Boolean) -> Unit,
    onOpenComplete: () -> Unit,
    onApprove: () -> Unit,
    onRequestRedo: () -> Unit,
    onDelete: () -> Unit,
) {
    val todayIso = remember { DateHelpers.todayIso() }
    val isOverdue = mission.isOverdue(todayIso)
    val isRecipient = mission.para == mySlot
    val isSender = mission.de == mySlot
    val fromName = if (mission.de == mySlot) myName else partnerName
    val toName = if (mission.para == mySlot) myName else partnerName
    val photoBitmap = remember(mission.foto) {
        ImageUtils.decodeDataUrlToImageBitmap(mission.foto)
    }

    Surface(
        shape = RoundedCornerShape(18.dp),
        color = NavyNight.copy(alpha = 0.90f),
        shadowElevation = 10.dp,
        modifier = Modifier
            .fillMaxWidth()
            .border(1.dp, Color.White.copy(alpha = 0.18f), RoundedCornerShape(18.dp))
            .testTag("mission_detail_card"),
    ) {
        Column(
            modifier = Modifier
                .padding(14.dp)
                .verticalScroll(rememberScrollState()),
            verticalArrangement = Arrangement.spacedBy(8.dp),
        ) {
            if (photoBitmap != null) {
                Image(
                    bitmap = photoBitmap,
                    contentDescription = "Foto de comprovação da missão",
                    contentScale = ContentScale.Crop,
                    modifier = Modifier
                        .fillMaxWidth()
                        .height(126.dp)
                        .clip(RoundedCornerShape(12.dp)),
                )
            }

            Row(
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.spacedBy(8.dp),
            ) {
                Text(
                    text = mission.missionType.emoji,
                    style = MaterialTheme.typography.titleLarge,
                )
                Column(modifier = Modifier.weight(1f)) {
                    Text(
                        text = if (mission.missionImportance == MissionImportance.MAIN) {
                            "${mission.titulo} ★"
                        } else {
                            mission.titulo
                        },
                        style = MaterialTheme.typography.titleMedium,
                        color = TextPrimary,
                        maxLines = 2,
                        overflow = TextOverflow.Ellipsis,
                    )
                    Text(
                        text = "📍 ${mission.bairro} · ${mission.regiao}",
                        style = MaterialTheme.typography.labelSmall,
                        color = BlueAccent,
                    )
                }
                if (mission.status != MissionStatus.APPROVED && isSender) {
                    IconButton(
                        onClick = onDelete,
                        enabled = !isBusy,
                        modifier = Modifier
                            .size(36.dp)
                            .testTag("delete_mission_button"),
                    ) {
                        Icon(
                            imageVector = Icons.Default.DeleteOutline,
                            contentDescription = "Apagar missão",
                            tint = DangerRed,
                            modifier = Modifier.size(20.dp),
                        )
                    }
                }
                IconButton(
                    onClick = onDismiss,
                    modifier = Modifier.size(36.dp),
                ) {
                    Icon(
                        imageVector = Icons.Default.Close,
                        contentDescription = "Fechar detalhes",
                        tint = TextSecondary,
                        modifier = Modifier.size(20.dp),
                    )
                }
            }

            val descLine = if (mission.descricao.isNotBlank()) {
                "$fromName → $toName: ${mission.descricao}"
            } else {
                "$fromName → $toName"
            }
            Text(
                text = descLine,
                style = MaterialTheme.typography.bodyMedium,
                color = TextSecondary,
            )

            Row(
                horizontalArrangement = Arrangement.spacedBy(6.dp),
                modifier = Modifier.horizontalScroll(rememberScrollState()),
            ) {
                StatusPill(text = "+${mission.recompensa} ★", color = VictoryGold)
                StatusPill(
                    text = mission.missionImportance.label,
                    color = if (mission.missionImportance == MissionImportance.MAIN) PinkAccent else BlueAccent,
                )
                StatusPill(
                    text = mission.displayStatusLabel(todayIso),
                    color = statusColorFor(mission, todayIso),
                )
                if (!mission.prazo.isNullOrBlank()) {
                    StatusPill(text = "até ${DateHelpers.formatBr(mission.prazo)}", color = TextSecondary)
                }
                if (mission.missionRecurrence == MissionRecurrence.WEEKLY) {
                    StatusPill(text = "Semanal", color = BlueAccent)
                }
            }

            if (!isOverdue) {
                when {
                    mission.status == MissionStatus.PENDING && isRecipient -> {
                        Row(
                            modifier = Modifier.fillMaxWidth(),
                            horizontalArrangement = Arrangement.spacedBy(8.dp),
                        ) {
                            Button(
                                onClick = { onRespond(true) },
                                enabled = !isBusy,
                                colors = ButtonDefaults.buttonColors(
                                    containerColor = PinkAccent,
                                    contentColor = NavyNight,
                                ),
                                shape = RoundedCornerShape(10.dp),
                                modifier = Modifier
                                    .weight(1f)
                                    .height(44.dp)
                                    .testTag("accept_mission_button"),
                            ) {
                                Text("Aceitar", fontWeight = FontWeight.Bold)
                            }
                            OutlinedButton(
                                onClick = { onRespond(false) },
                                enabled = !isBusy,
                                shape = RoundedCornerShape(10.dp),
                                modifier = Modifier
                                    .weight(1f)
                                    .height(44.dp)
                                    .testTag("decline_mission_button"),
                            ) {
                                Text("Recusar", color = TextSecondary)
                            }
                        }
                    }

                    mission.status == MissionStatus.ACCEPTED && isRecipient -> {
                        Button(
                            onClick = onOpenComplete,
                            enabled = !isBusy,
                            colors = ButtonDefaults.buttonColors(
                                containerColor = EmeraldOnline,
                                contentColor = NavyNight,
                            ),
                            shape = RoundedCornerShape(10.dp),
                            modifier = Modifier
                                .fillMaxWidth()
                                .height(44.dp)
                                .testTag("complete_mission_button"),
                        ) {
                            Icon(Icons.Default.Check, contentDescription = null, modifier = Modifier.size(18.dp))
                            Spacer(modifier = Modifier.size(6.dp))
                            Text("Concluir", fontWeight = FontWeight.Bold)
                        }
                    }

                    mission.status == MissionStatus.DONE && isSender -> {
                        Row(
                            modifier = Modifier.fillMaxWidth(),
                            horizontalArrangement = Arrangement.spacedBy(8.dp),
                        ) {
                            Button(
                                onClick = onApprove,
                                enabled = !isBusy,
                                colors = ButtonDefaults.buttonColors(
                                    containerColor = VictoryGold,
                                    contentColor = NavyNight,
                                ),
                                shape = RoundedCornerShape(10.dp),
                                modifier = Modifier
                                    .weight(1f)
                                    .height(44.dp)
                                    .testTag("approve_mission_button"),
                            ) {
                                Text("Aprovar", fontWeight = FontWeight.Bold)
                            }
                            OutlinedButton(
                                onClick = onRequestRedo,
                                enabled = !isBusy,
                                shape = RoundedCornerShape(10.dp),
                                modifier = Modifier
                                    .weight(1f)
                                    .height(44.dp)
                                    .testTag("redo_mission_button"),
                            ) {
                                Icon(
                                    imageVector = Icons.Default.Refresh,
                                    contentDescription = null,
                                    tint = BlueAccent,
                                    modifier = Modifier.size(16.dp),
                                )
                                Spacer(modifier = Modifier.size(4.dp))
                                Text("Refazer", color = BlueAccent)
                            }
                        }
                    }
                }
            }
        }
    }
}

@Composable
fun MissionListItem(
    mission: Mission,
    mySlot: String,
    isSelected: Boolean,
    onClick: () -> Unit,
) {
    val todayIso = remember { DateHelpers.todayIso() }
    val isReceived = mission.para == mySlot
    val accent = if (mission.isOverdue(todayIso)) {
        OverdueGray
    } else if (isReceived) {
        PinkAccent
    } else {
        BlueAccent
    }
    val borderColor = if (isSelected) VictoryGold else NavyBorder

    Surface(
        shape = RoundedCornerShape(14.dp),
        color = if (isSelected) NavyCardElevated else NavyCard,
        modifier = Modifier
            .fillMaxWidth()
            .border(1.dp, borderColor, RoundedCornerShape(14.dp))
            .clip(RoundedCornerShape(14.dp))
            .clickable(onClick = onClick)
            .testTag("mission_item_${mission.id}"),
    ) {
        Row(
            modifier = Modifier.padding(horizontal = 12.dp, vertical = 10.dp),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.spacedBy(10.dp),
        ) {
            Box(
                contentAlignment = Alignment.Center,
                modifier = Modifier
                    .size(40.dp)
                    .clip(CircleShape)
                    .then(
                        if (mission.missionImportance == MissionImportance.MAIN) {
                            Modifier.background(accent.copy(alpha = 0.25f))
                        } else {
                            Modifier
                                .background(NavyNight)
                                .border(2.dp, accent, CircleShape)
                        }
                    ),
            ) {
                Text(text = mission.missionType.emoji, style = MaterialTheme.typography.titleMedium)
            }

            Column(modifier = Modifier.weight(1f)) {
                Text(
                    text = if (mission.missionImportance == MissionImportance.MAIN) {
                        "${mission.titulo} ★"
                    } else {
                        mission.titulo
                    },
                    style = MaterialTheme.typography.titleMedium,
                    color = TextPrimary,
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis,
                )
                val statusPart = mission.displayStatusLabel(todayIso)
                val duePart = if (!mission.prazo.isNullOrBlank()) {
                    " · até ${DateHelpers.formatBr(mission.prazo)}"
                } else {
                    ""
                }
                Text(
                    text = "$statusPart$duePart",
                    style = MaterialTheme.typography.bodyMedium,
                    color = statusColorFor(mission, todayIso),
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis,
                )
            }

            Surface(
                shape = RoundedCornerShape(8.dp),
                color = VictoryGold.copy(alpha = 0.14f),
            ) {
                Text(
                    text = "+${mission.recompensa} ★",
                    style = MaterialTheme.typography.labelLarge,
                    color = VictoryGold,
                    modifier = Modifier.padding(horizontal = 8.dp, vertical = 4.dp),
                )
            }
        }
    }
}

@Composable
private fun StatusPill(text: String, color: Color) {
    Surface(
        shape = RoundedCornerShape(8.dp),
        color = color.copy(alpha = 0.16f),
    ) {
        Text(
            text = text,
            style = MaterialTheme.typography.labelSmall,
            color = color,
            modifier = Modifier.padding(horizontal = 8.dp, vertical = 3.dp),
        )
    }
}

private fun statusColorFor(mission: Mission, todayIso: String): Color {
    if (mission.isOverdue(todayIso)) return OverdueGray
    return when (mission.status) {
        MissionStatus.PENDING -> PinkAccent
        MissionStatus.ACCEPTED -> BlueAccent
        MissionStatus.DONE -> VictoryGold
        MissionStatus.APPROVED -> EmeraldOnline
        MissionStatus.DECLINED -> DangerRed
        else -> TextSecondary
    }
}

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun CreateMissionDialog(
    locationInfo: LocationInfo,
    partnerName: String,
    isBusy: Boolean,
    onDismiss: () -> Unit,
    onSubmit: (
        titulo: String,
        descricao: String,
        tipo: MissionType,
        importancia: MissionImportance,
        prazoIso: String?,
        repeticao: MissionRecurrence,
        recompensa: Int,
    ) -> Unit,
) {
    var title by remember { mutableStateOf("") }
    var description by remember { mutableStateOf("") }
    var selectedType by remember { mutableStateOf(MissionType.COMIDA) }
    var importance by remember { mutableStateOf(MissionImportance.MAIN) }
    var recurrence by remember { mutableStateOf(MissionRecurrence.NONE) }
    var pointsText by remember { mutableStateOf("20") }
    var dueDateIso by remember { mutableStateOf<String?>(null) }
    var showDatePicker by remember { mutableStateOf(false) }

    val parsedPoints = pointsText.toIntOrNull()?.coerceIn(1, 500) ?: 0
    val isValid = title.trim().isNotEmpty() && parsedPoints in 1..500

    Dialog(onDismissRequest = onDismiss) {
        Surface(
            shape = RoundedCornerShape(22.dp),
            color = NavyCard,
            modifier = Modifier
                .fillMaxWidth()
                .widthIn(max = 460.dp)
                .heightIn(max = 640.dp)
                .border(1.dp, NavyBorder, RoundedCornerShape(22.dp)),
        ) {
            Column(
                modifier = Modifier
                    .padding(18.dp)
                    .verticalScroll(rememberScrollState()),
                verticalArrangement = Arrangement.spacedBy(12.dp),
            ) {
                Row(
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.SpaceBetween,
                    modifier = Modifier.fillMaxWidth(),
                ) {
                    Column(modifier = Modifier.weight(1f)) {
                        Text(
                            text = "Nova missão para $partnerName",
                            style = MaterialTheme.typography.titleLarge,
                            color = TextPrimary,
                        )
                        Text(
                            text = "📍 ${locationInfo.neighborhood} · ${locationInfo.region}",
                            style = MaterialTheme.typography.bodyMedium,
                            color = BlueAccent,
                        )
                    }
                    IconButton(onClick = onDismiss) {
                        Icon(Icons.Default.Close, contentDescription = "Fechar", tint = TextSecondary)
                    }
                }

                OutlinedTextField(
                    value = title,
                    onValueChange = { if (it.length <= 40) title = it },
                    label = { Text("Título (${title.length}/40)") },
                    singleLine = true,
                    modifier = Modifier
                        .fillMaxWidth()
                        .testTag("mission_title_input"),
                )

                OutlinedTextField(
                    value = description,
                    onValueChange = { if (it.length <= 200) description = it },
                    label = { Text("Descrição (${description.length}/200)") },
                    maxLines = 3,
                    modifier = Modifier
                        .fillMaxWidth()
                        .testTag("mission_description_input"),
                )

                Text("Tipo da missão", style = MaterialTheme.typography.labelLarge, color = TextSecondary)
                Row(
                    modifier = Modifier.horizontalScroll(rememberScrollState()),
                    horizontalArrangement = Arrangement.spacedBy(6.dp),
                ) {
                    MissionType.entries.forEach { type ->
                        FilterChip(
                            selected = selectedType == type,
                            onClick = { selectedType = type },
                            label = { Text("${type.emoji} ${type.label}") },
                            colors = FilterChipDefaults.filterChipColors(
                                selectedContainerColor = PinkAccent.copy(alpha = 0.25f),
                                selectedLabelColor = TextPrimary,
                            ),
                        )
                    }
                }

                Text("Importância", style = MaterialTheme.typography.labelLarge, color = TextSecondary)
                Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                    MissionImportance.entries.forEach { imp ->
                        FilterChip(
                            selected = importance == imp,
                            onClick = { importance = imp },
                            label = {
                                Text(if (imp == MissionImportance.MAIN) "★ Principal" else "Opcional")
                            },
                            colors = FilterChipDefaults.filterChipColors(
                                selectedContainerColor = PinkAccent.copy(alpha = 0.25f),
                                selectedLabelColor = TextPrimary,
                            ),
                        )
                    }
                }

                Text("Repetição", style = MaterialTheme.typography.labelLarge, color = TextSecondary)
                Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                    MissionRecurrence.entries.forEach { rec ->
                        FilterChip(
                            selected = recurrence == rec,
                            onClick = { recurrence = rec },
                            label = { Text(rec.label) },
                            colors = FilterChipDefaults.filterChipColors(
                                selectedContainerColor = BlueAccent.copy(alpha = 0.25f),
                                selectedLabelColor = TextPrimary,
                            ),
                        )
                    }
                }

                Row(
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(8.dp),
                ) {
                    OutlinedButton(
                        onClick = { showDatePicker = true },
                        shape = RoundedCornerShape(10.dp),
                        modifier = Modifier.weight(1f),
                    ) {
                        Icon(
                            imageVector = Icons.Default.CalendarToday,
                            contentDescription = null,
                            tint = BlueAccent,
                            modifier = Modifier.size(16.dp),
                        )
                        Spacer(modifier = Modifier.size(6.dp))
                        Text(
                            text = if (dueDateIso != null) {
                                "Prazo: ${DateHelpers.formatBr(dueDateIso)}"
                            } else {
                                "Prazo (opcional)"
                            },
                            color = TextPrimary,
                        )
                    }
                    if (dueDateIso != null) {
                        TextButton(onClick = { dueDateIso = null }) {
                            Text("Limpar", color = TextMuted)
                        }
                    }
                }

                OutlinedTextField(
                    value = pointsText,
                    onValueChange = { value ->
                        if (value.all { it.isDigit() } && value.length <= 3) {
                            pointsText = value
                        }
                    },
                    label = { Text("Recompensa em pontos (1 a 500)") },
                    singleLine = true,
                    keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Number),
                    modifier = Modifier
                        .fillMaxWidth()
                        .testTag("mission_points_input"),
                )

                Row(
                    horizontalArrangement = Arrangement.spacedBy(6.dp),
                    modifier = Modifier.horizontalScroll(rememberScrollState()),
                ) {
                    listOf(10, 15, 20, 30, 50).forEach { preset ->
                        FilterChip(
                            selected = parsedPoints == preset,
                            onClick = { pointsText = preset.toString() },
                            label = { Text("$preset ★") },
                        )
                    }
                }

                Button(
                    onClick = {
                        onSubmit(
                            title,
                            description,
                            selectedType,
                            importance,
                            dueDateIso,
                            recurrence,
                            parsedPoints,
                        )
                    },
                    enabled = isValid && !isBusy,
                    colors = ButtonDefaults.buttonColors(
                        containerColor = PinkAccent,
                        contentColor = NavyNight,
                    ),
                    shape = RoundedCornerShape(12.dp),
                    modifier = Modifier
                        .fillMaxWidth()
                        .height(48.dp)
                        .testTag("submit_mission_button"),
                ) {
                    Text("Enviar missão", fontWeight = FontWeight.Bold)
                }
            }
        }
    }

    if (showDatePicker) {
        val datePickerState = rememberDatePickerState()
        DatePickerDialog(
            onDismissRequest = { showDatePicker = false },
            confirmButton = {
                TextButton(
                    onClick = {
                        val millis = datePickerState.selectedDateMillis
                        if (millis != null) {
                            val fmt = SimpleDateFormat("yyyy-MM-dd", Locale.US).apply {
                                timeZone = TimeZone.getTimeZone("UTC")
                            }
                            dueDateIso = fmt.format(Date(millis))
                        }
                        showDatePicker = false
                    }
                ) {
                    Text("Confirmar")
                }
            },
            dismissButton = {
                TextButton(onClick = { showDatePicker = false }) {
                    Text("Cancelar")
                }
            },
        ) {
            DatePicker(state = datePickerState)
        }
    }
}

@Composable
fun CompleteMissionDialog(
    mission: Mission,
    isBusy: Boolean,
    onDismiss: () -> Unit,
    onConfirmComplete: (String?) -> Unit,
) {
    val context = LocalContext.current
    val scope = rememberCoroutineScope()
    var compressedDataUrl by remember { mutableStateOf<String?>(null) }
    var photoError by remember { mutableStateOf<String?>(null) }
    var isCompressing by remember { mutableStateOf(false) }

    val photoPickerLauncher = rememberLauncherForActivityResult(
        contract = ActivityResultContracts.PickVisualMedia()
    ) { uri: Uri? ->
        if (uri != null) {
            isCompressing = true
            photoError = null
            scope.launch {
                val result = ImageUtils.compressUriToDataUrl(context, uri)
                if (result == null) {
                    photoError = "A imagem ultrapassou 700 KB mesmo comprimida. Escolha outra foto."
                }
                compressedDataUrl = result
                isCompressing = false
            }
        }
    }

    val previewBitmap = remember(compressedDataUrl) {
        ImageUtils.decodeDataUrlToImageBitmap(compressedDataUrl)
    }

    Dialog(onDismissRequest = onDismiss) {
        Surface(
            shape = RoundedCornerShape(22.dp),
            color = NavyCard,
            modifier = Modifier
                .fillMaxWidth()
                .widthIn(max = 420.dp)
                .border(1.dp, NavyBorder, RoundedCornerShape(22.dp)),
        ) {
            Column(
                modifier = Modifier.padding(18.dp),
                verticalArrangement = Arrangement.spacedBy(12.dp),
            ) {
                Text(
                    text = "Concluir missão",
                    style = MaterialTheme.typography.titleLarge,
                    color = TextPrimary,
                )
                Text(
                    text = "${mission.missionType.emoji} ${mission.titulo}",
                    style = MaterialTheme.typography.bodyLarge,
                    color = BlueAccent,
                )
                Text(
                    text = "Foto opcional (reduzida para no máximo 640 px, JPEG 60% e até 700 KB).",
                    style = MaterialTheme.typography.bodyMedium,
                    color = TextSecondary,
                )

                if (photoError != null) {
                    Text(
                        text = photoError!!,
                        style = MaterialTheme.typography.bodyMedium,
                        color = DangerRed,
                    )
                }

                if (previewBitmap != null) {
                    Image(
                        bitmap = previewBitmap,
                        contentDescription = "Prévia da foto",
                        contentScale = ContentScale.Crop,
                        modifier = Modifier
                            .fillMaxWidth()
                            .height(160.dp)
                            .clip(RoundedCornerShape(12.dp)),
                    )
                }

                OutlinedButton(
                    onClick = {
                        photoPickerLauncher.launch(
                            PickVisualMediaRequest(ActivityResultContracts.PickVisualMedia.ImageOnly)
                        )
                    },
                    enabled = !isCompressing && !isBusy,
                    shape = RoundedCornerShape(12.dp),
                    modifier = Modifier
                        .fillMaxWidth()
                        .height(48.dp)
                        .testTag("pick_proof_photo_button"),
                ) {
                    if (isCompressing) {
                        CircularProgressIndicator(modifier = Modifier.size(18.dp), strokeWidth = 2.dp)
                        Spacer(modifier = Modifier.size(8.dp))
                        Text("Comprimindo foto...")
                    } else {
                        Icon(
                            imageVector = Icons.Default.PhotoCamera,
                            contentDescription = null,
                            tint = BlueAccent,
                            modifier = Modifier.size(18.dp),
                        )
                        Spacer(modifier = Modifier.size(8.dp))
                        Text(
                            text = if (compressedDataUrl == null) "Anexar foto (opcional)" else "Trocar foto",
                            color = BlueAccent,
                        )
                    }
                }

                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.spacedBy(8.dp),
                ) {
                    OutlinedButton(
                        onClick = onDismiss,
                        enabled = !isBusy,
                        modifier = Modifier.weight(1f),
                    ) {
                        Text("Cancelar")
                    }
                    Button(
                        onClick = { onConfirmComplete(compressedDataUrl) },
                        enabled = !isBusy && !isCompressing,
                        colors = ButtonDefaults.buttonColors(
                            containerColor = EmeraldOnline,
                            contentColor = NavyNight,
                        ),
                        modifier = Modifier
                            .weight(1f)
                            .testTag("confirm_complete_button"),
                    ) {
                        Text("Enviar", fontWeight = FontWeight.Bold)
                    }
                }
            }
        }
    }
}
