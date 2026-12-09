package com.example.model

import androidx.annotation.Keep
import com.example.config.CoupleConfig
import com.google.firebase.Timestamp
import com.google.firebase.firestore.DocumentId
import com.google.firebase.firestore.IgnoreExtraProperties
import com.google.firebase.firestore.ServerTimestamp
import java.text.SimpleDateFormat
import java.util.Calendar
import java.util.Date
import java.util.Locale

enum class MissionType(val emoji: String, val label: String) {
    COMIDA("🍽️", "Comida"),
    PASSEIO("🌳", "Passeio"),
    SURPRESA("🎁", "Surpresa"),
    PRESENTE("💝", "Presente"),
    TAREFA("🧹", "Tarefa"),
    OUTRO("⭐", "Outro");

    companion object {
        fun fromRaw(raw: String?): MissionType =
            entries.firstOrNull { it.name == raw } ?: OUTRO
    }
}

enum class MissionImportance(val wireValue: String, val label: String) {
    MAIN("principal", "Principal"),
    OPTIONAL("opcional", "Opcional");

    companion object {
        fun fromRaw(raw: String?): MissionImportance =
            entries.firstOrNull { it.wireValue == raw || it.name == raw } ?: OPTIONAL
    }
}

enum class MissionRecurrence(val wireValue: String, val label: String) {
    NONE("nenhuma", "Nenhuma"),
    WEEKLY("semanal", "Semanal");

    companion object {
        fun fromRaw(raw: String?): MissionRecurrence =
            entries.firstOrNull { it.wireValue == raw || it.name == raw } ?: NONE
    }
}

object MissionStatus {
    const val PENDING = "pending"
    const val ACCEPTED = "accepted"
    const val DONE = "done"
    const val APPROVED = "approved"
    const val DECLINED = "declined"
}

@Keep
@IgnoreExtraProperties
data class CoupleNames(
    @DocumentId val id: String = "nomes",
    val a: String = CoupleConfig.DEFAULT_NAME_A,
    val b: String = CoupleConfig.DEFAULT_NAME_B,
    val updatedBySlot: String = "a",
    @ServerTimestamp val updatedAt: Timestamp? = null,
)

@Keep
@IgnoreExtraProperties
data class Mission(
    @DocumentId val id: String = "",
    val titulo: String = "",
    val descricao: String = "",
    val tipo: String = MissionType.OUTRO.name,
    val importancia: String = MissionImportance.OPTIONAL.wireValue,
    val prazo: String? = null,
    val repeticao: String = MissionRecurrence.NONE.wireValue,
    val recompensa: Long = 15L,
    val de: String = "a",
    val para: String = "b",
    val x: Double = 277.0,
    val y: Double = 487.0,
    val bairro: String = "Aquarius",
    val regiao: String = "Região Central",
    val status: String = MissionStatus.PENDING,
    val foto: String? = null,
    val updatedBySlot: String = "a",
    val createdByUid: String = "",
    @ServerTimestamp val criadoEm: Timestamp? = null,
    @ServerTimestamp val updatedAt: Timestamp? = null,
    val completedAt: Timestamp? = null,
    val approvedAt: Timestamp? = null,
) {
    val missionType: MissionType get() = MissionType.fromRaw(tipo)
    val missionImportance: MissionImportance get() = MissionImportance.fromRaw(importancia)
    val missionRecurrence: MissionRecurrence get() = MissionRecurrence.fromRaw(repeticao)

    fun isOverdue(todayIso: String = DateHelpers.todayIso()): Boolean {
        val due = prazo?.takeIf { it.length == 10 } ?: return false
        val activeForOverdue = status == MissionStatus.PENDING || status == MissionStatus.ACCEPTED
        return activeForOverdue && due < todayIso
    }

    fun isActiveOnList(): Boolean =
        status == MissionStatus.PENDING || status == MissionStatus.ACCEPTED || status == MissionStatus.DONE

    fun isVisibleOnMap(): Boolean =
        status != MissionStatus.APPROVED && status != MissionStatus.DECLINED

    fun displayStatusLabel(todayIso: String = DateHelpers.todayIso()): String {
        if (isOverdue(todayIso)) return "Vencida"
        return when (status) {
            MissionStatus.PENDING -> "Nova"
            MissionStatus.ACCEPTED -> "Aceita"
            MissionStatus.DONE -> "Aguardando aprovação"
            MissionStatus.APPROVED -> "Cumprida"
            MissionStatus.DECLINED -> "Recusada"
            else -> "Nova"
        }
    }
}

@Keep
@IgnoreExtraProperties
data class Reward(
    @DocumentId val id: String = "",
    val titulo: String = "",
    val custo: Long = 15L,
    val oferecidoPor: String = "a",
    val createdByUid: String = "",
    @ServerTimestamp val criadoEm: Timestamp? = null,
    @ServerTimestamp val updatedAt: Timestamp? = null,
)

@Keep
@IgnoreExtraProperties
data class Redemption(
    @DocumentId val id: String = "",
    val premioId: String = "",
    val premioTitulo: String = "",
    val custo: Long = 0L,
    val oferecidoPor: String = "a",
    val resgatadoPor: String = "b",
    val status: String = "waiting",
    val updatedBySlot: String = "b",
    val createdByUid: String = "",
    @ServerTimestamp val criadoEm: Timestamp? = null,
    @ServerTimestamp val updatedAt: Timestamp? = null,
) {
    val statusLabel: String
        get() = if (status == "delivered") "Entregue" else "Aguardando entrega"
}

data class AchievementProgress(
    val id: String,
    val title: String,
    val description: String,
    val unlocked: Boolean,
)

data class PartnerStats(
    val slot: String,
    val name: String,
    val earnedPoints: Int,
    val spentPoints: Int,
    val balancePoints: Int,
    val level: Int,
    val levelTitle: String,
    val achievements: List<AchievementProgress>,
)

object GameRules {
    fun computeStats(
        slot: String,
        name: String,
        missions: List<Mission>,
        redemptions: List<Redemption>,
    ): PartnerStats {
        val approvedForPerson = missions.filter {
            it.para == slot && it.status == MissionStatus.APPROVED
        }
        val earned = approvedForPerson.sumOf { it.recompensa.toInt() }
        val spent = redemptions
            .filter { it.resgatadoPor == slot }
            .sumOf { it.custo.toInt() }
        val balance = earned - spent
        val level = 1 + (earned / 50)
        val levelTitle = when {
            level <= 1 -> "Novato"
            level == 2 -> "Aprendiz"
            level == 3 -> "Parceiro"
            level == 4 -> "Cúmplice"
            level == 5 -> "Lenda"
            else -> "Mito"
        }

        val completedCount = approvedForPerson.size
        val hasPhotoProof = approvedForPerson.any { !it.foto.isNullOrBlank() }
        val distinctTypes = approvedForPerson.map { it.missionType }.distinct().size

        val achievements = listOf(
            AchievementProgress(
                id = "first",
                title = "Primeira missão cumprida",
                description = "Completar e ter 1 missão aprovada",
                unlocked = completedCount >= 1,
            ),
            AchievementProgress(
                id = "five",
                title = "5 missões cumpridas",
                description = "Alcançar 5 missões aprovadas",
                unlocked = completedCount >= 5,
            ),
            AchievementProgress(
                id = "ten",
                title = "10 missões cumpridas",
                description = "Alcançar 10 missões aprovadas",
                unlocked = completedCount >= 10,
            ),
            AchievementProgress(
                id = "photographer",
                title = "Fotógrafo",
                description = "Enviou uma prova com foto aprovada",
                unlocked = hasPhotoProof,
            ),
            AchievementProgress(
                id = "explorer",
                title = "Explorador",
                description = "4 tipos diferentes de missão cumpridos",
                unlocked = distinctTypes >= 4,
            ),
            AchievementProgress(
                id = "hundred",
                title = "100 pontos ganhos",
                description = "Acumular 100 pontos no total",
                unlocked = earned >= 100,
            ),
        )

        return PartnerStats(
            slot = slot,
            name = name,
            earnedPoints = earned,
            spentPoints = spent,
            balancePoints = balance,
            level = level,
            levelTitle = levelTitle,
            achievements = achievements,
        )
    }
}

object DateHelpers {
    private val isoFormat = SimpleDateFormat("yyyy-MM-dd", Locale.US)
    private val brFormat = SimpleDateFormat("dd/MM/yyyy", Locale("pt", "BR"))

    fun todayIso(): String = isoFormat.format(Date())

    fun formatBr(isoDate: String?): String {
        if (isoDate.isNullOrBlank()) return ""
        return try {
            val parsed = isoFormat.parse(isoDate)
            if (parsed != null) brFormat.format(parsed) else isoDate
        } catch (_: Exception) {
            isoDate
        }
    }

    fun addDaysIso(baseIso: String?, days: Int): String {
        val baseDate = try {
            if (!baseIso.isNullOrBlank()) isoFormat.parse(baseIso) else null
        } catch (_: Exception) {
            null
        } ?: Date()
        val cal = Calendar.getInstance()
        cal.time = baseDate
        cal.add(Calendar.DAY_OF_YEAR, days)
        return isoFormat.format(cal.time)
    }
}
