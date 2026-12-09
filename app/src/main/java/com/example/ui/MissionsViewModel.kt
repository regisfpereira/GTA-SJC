package com.example.ui

import android.util.Log
import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import com.example.data.MissionsRepository
import com.example.model.CoupleNames
import com.example.model.GameRules
import com.example.model.Mission
import com.example.model.MissionImportance
import com.example.model.MissionRecurrence
import com.example.model.MissionStatus
import com.example.model.MissionType
import com.example.model.PartnerStats
import com.example.model.Redemption
import com.example.model.Reward
import com.google.firebase.Timestamp
import com.google.firebase.firestore.FirebaseFirestoreException
import kotlinx.coroutines.CancellationException
import kotlinx.coroutines.flow.MutableSharedFlow
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.SharedFlow
import kotlinx.coroutines.flow.SharingStarted
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asSharedFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.catch
import kotlinx.coroutines.flow.combine
import kotlinx.coroutines.flow.stateIn
import kotlinx.coroutines.launch

sealed interface UiState<out T> {
    data object Loading : UiState<Nothing>
    data class Success<T>(val data: T) : UiState<T>
    data class Error(val message: String) : UiState<Nothing>
}

sealed interface AppEffect {
    data class BannerAlert(val message: String, val playChime: Boolean = true) : AppEffect
    data class VictoryCelebration(val points: Int, val missionTitle: String) : AppEffect
    data class ActionError(val message: String) : AppEffect
}

data class CoupleDashboardData(
    val coupleNames: CoupleNames,
    val mySlot: String,
    val partnerSlot: String,
    val myStats: PartnerStats,
    val partnerStats: PartnerStats,
    val receivedMissions: List<Mission>,
    val sentMissions: List<Mission>,
    val allMissions: List<Mission>,
    val newReceivedCount: Int,
    val rewardsOfferedToMe: List<Reward>,
    val rewardsOfferedByMe: List<Reward>,
    val redemptions: List<Redemption>,
)

class MissionsViewModel(
    private val repository: MissionsRepository,
    val currentUserId: String,
    val mySlot: String,
) : ViewModel() {

    private val partnerSlot = if (mySlot == "a") "b" else "a"

    private val _effects = MutableSharedFlow<AppEffect>(extraBufferCapacity = 16)
    val effects: SharedFlow<AppEffect> = _effects.asSharedFlow()

    private val _isBusy = MutableStateFlow(false)
    val isBusy: StateFlow<Boolean> = _isBusy.asStateFlow()

    private var hasInitializedMissionsSnapshot = false
    private var previousMissionsById: Map<String, Mission> = emptyMap()

    val dashboardState: StateFlow<UiState<CoupleDashboardData>> = combine(
        repository.observeCoupleNames(),
        repository.observeMissions(),
        repository.observeRewards(),
        repository.observeRedemptions(),
    ) { coupleNames, missions, rewards, redemptions ->
        processPartnerNotifications(missions, coupleNames)

        val myName = if (mySlot == "a") coupleNames.a else coupleNames.b
        val partnerName = if (partnerSlot == "a") coupleNames.a else coupleNames.b

        val myStats = GameRules.computeStats(mySlot, myName, missions, redemptions)
        val partnerStats = GameRules.computeStats(partnerSlot, partnerName, missions, redemptions)

        val sortedMissions = missions.sortedWith(
            compareByDescending<Mission> { it.isActiveOnList() }
                .thenByDescending { it.criadoEm ?: Timestamp(0, 0) }
        )

        val received = sortedMissions.filter { it.para == mySlot }
        val sent = sortedMissions.filter { it.de == mySlot }
        val newCount = received.count { it.status == MissionStatus.PENDING }

        val rewardsToMe = rewards.filter { it.oferecidoPor == partnerSlot }
            .sortedBy { it.custo }
        val rewardsByMe = rewards.filter { it.oferecidoPor == mySlot }
            .sortedBy { it.custo }
        val sortedRedemptions = redemptions.sortedByDescending {
            it.criadoEm ?: Timestamp(0, 0)
        }

        UiState.Success(
            CoupleDashboardData(
                coupleNames = coupleNames,
                mySlot = mySlot,
                partnerSlot = partnerSlot,
                myStats = myStats,
                partnerStats = partnerStats,
                receivedMissions = received,
                sentMissions = sent,
                allMissions = sortedMissions,
                newReceivedCount = newCount,
                rewardsOfferedToMe = rewardsToMe,
                rewardsOfferedByMe = rewardsByMe,
                redemptions = sortedRedemptions,
            )
        ) as UiState<CoupleDashboardData>
    }
        .catch { error ->
            val fsError = generateSequence(error) { it.cause }
                .filterIsInstance<FirebaseFirestoreException>()
                .firstOrNull()
            if (fsError == null && error is CancellationException) throw error
            val rootError = fsError ?: error
            Log.w(TAG, "Erro ao observar dados compartilhados", rootError)
            emit(UiState.Error(rootError.localizedMessage ?: "Falha ao sincronizar com o Firestore."))
        }
        .stateIn(
            scope = viewModelScope,
            started = SharingStarted.WhileSubscribed(5000L),
            initialValue = UiState.Loading,
        )

    private fun processPartnerNotifications(
        currentMissions: List<Mission>,
        coupleNames: CoupleNames,
    ) {
        val currentMap = currentMissions.associateBy { it.id }
        if (!hasInitializedMissionsSnapshot) {
            hasInitializedMissionsSnapshot = true
            previousMissionsById = currentMap
            return
        }

        val partnerName = if (partnerSlot == "a") coupleNames.a else coupleNames.b

        for (mission in currentMissions) {
            if (mission.updatedBySlot != partnerSlot) continue
            val prev = previousMissionsById[mission.id]

            if (prev == null) {
                if (mission.para == mySlot && mission.status == MissionStatus.PENDING) {
                    _effects.tryEmit(
                        AppEffect.BannerAlert("Nova missão de $partnerName: ${mission.titulo}")
                    )
                }
            } else if (prev.status != mission.status) {
                when {
                    mission.para == mySlot && mission.status == MissionStatus.APPROVED -> {
                        _effects.tryEmit(
                            AppEffect.VictoryCelebration(mission.recompensa.toInt(), mission.titulo)
                        )
                    }
                    mission.de == mySlot && mission.status == MissionStatus.DONE -> {
                        _effects.tryEmit(
                            AppEffect.BannerAlert("$partnerName concluiu: ${mission.titulo}. Aprove na lista!")
                        )
                    }
                    mission.de == mySlot && mission.status == MissionStatus.ACCEPTED -> {
                        _effects.tryEmit(
                            AppEffect.BannerAlert("👍 $partnerName aceitou: ${mission.titulo}")
                        )
                    }
                    mission.de == mySlot && mission.status == MissionStatus.DECLINED -> {
                        _effects.tryEmit(
                            AppEffect.BannerAlert("✖ $partnerName recusou: ${mission.titulo}")
                        )
                    }
                }
            }
        }

        previousMissionsById = currentMap
    }

    fun updateProfileName(currentNames: CoupleNames, targetSlot: String, newName: String) {
        viewModelScope.launch {
            repository.updatePartnerName(currentNames, targetSlot, newName, mySlot)
                .onFailure { emitError(it) }
        }
    }

    fun createMission(
        titulo: String,
        descricao: String,
        tipo: MissionType,
        importancia: MissionImportance,
        prazoIso: String?,
        repeticao: MissionRecurrence,
        recompensa: Int,
        x: Float,
        y: Float,
        bairro: String,
        regiao: String,
        onCreated: () -> Unit,
    ) {
        viewModelScope.launch {
            _isBusy.value = true
            repository.createMission(
                titulo = titulo,
                descricao = descricao,
                tipo = tipo,
                importancia = importancia,
                prazoIso = prazoIso,
                repeticao = repeticao,
                recompensa = recompensa,
                de = mySlot,
                para = partnerSlot,
                x = x.toDouble(),
                y = y.toDouble(),
                bairro = bairro,
                regiao = regiao,
            ).onSuccess {
                onCreated()
            }.onFailure {
                emitError(it)
            }
            _isBusy.value = false
        }
    }

    fun respondMission(missionId: String, accept: Boolean) {
        viewModelScope.launch {
            _isBusy.value = true
            repository.respondMission(missionId, accept, mySlot)
                .onFailure { emitError(it) }
            _isBusy.value = false
        }
    }

    fun completeMission(missionId: String, fotoDataUrl: String?) {
        viewModelScope.launch {
            _isBusy.value = true
            repository.completeMission(missionId, fotoDataUrl, mySlot)
                .onFailure { emitError(it) }
            _isBusy.value = false
        }
    }

    fun approveMission(mission: Mission) {
        viewModelScope.launch {
            _isBusy.value = true
            repository.approveMission(mission, mySlot)
                .onFailure { emitError(it) }
            _isBusy.value = false
        }
    }

    fun requestRedoMission(missionId: String) {
        viewModelScope.launch {
            _isBusy.value = true
            repository.requestRedoMission(missionId, mySlot)
                .onFailure { emitError(it) }
            _isBusy.value = false
        }
    }

    fun deleteMission(missionId: String) {
        viewModelScope.launch {
            _isBusy.value = true
            repository.deleteMission(missionId)
                .onFailure { emitError(it) }
            _isBusy.value = false
        }
    }

    fun createReward(titulo: String, custo: Int) {
        viewModelScope.launch {
            _isBusy.value = true
            repository.createReward(titulo, custo, mySlot)
                .onFailure { emitError(it) }
            _isBusy.value = false
        }
    }

    fun deleteReward(rewardId: String) {
        viewModelScope.launch {
            _isBusy.value = true
            repository.deleteReward(rewardId)
                .onFailure { emitError(it) }
            _isBusy.value = false
        }
    }

    fun redeemReward(reward: Reward) {
        viewModelScope.launch {
            _isBusy.value = true
            repository.redeemReward(reward, mySlot)
                .onSuccess {
                    _effects.tryEmit(
                        AppEffect.BannerAlert("🎁 Prêmio resgatado: ${reward.titulo}", playChime = false)
                    )
                }
                .onFailure { emitError(it) }
            _isBusy.value = false
        }
    }

    fun markRedemptionDelivered(redemptionId: String) {
        viewModelScope.launch {
            _isBusy.value = true
            repository.markRedemptionDelivered(redemptionId, mySlot)
                .onFailure { emitError(it) }
            _isBusy.value = false
        }
    }

    private fun emitError(throwable: Throwable) {
        _effects.tryEmit(
            AppEffect.ActionError(throwable.localizedMessage ?: "Erro ao salvar no servidor.")
        )
    }

    private companion object {
        const val TAG = "MissionsVM"
    }
}
