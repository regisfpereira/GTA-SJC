package com.example

import android.os.Bundle
import androidx.activity.ComponentActivity
import androidx.activity.compose.setContent
import androidx.activity.enableEdgeToEdge
import androidx.compose.animation.AnimatedVisibility
import androidx.compose.animation.fadeIn
import androidx.compose.animation.fadeOut
import androidx.compose.animation.scaleIn
import androidx.compose.animation.slideInVertically
import androidx.compose.animation.slideOutVertically
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.BoxWithConstraints
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxHeight
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.navigationBarsPadding
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.statusBarsPadding
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.Add
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Surface
import androidx.compose.material3.Tab
import androidx.compose.material3.TabRow
import androidx.compose.material3.TabRowDefaults
import androidx.compose.material3.TabRowDefaults.tabIndicatorOffset
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.key
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.credentials.CredentialManager
import androidx.lifecycle.ViewModelProvider.AndroidViewModelFactory.Companion.APPLICATION_KEY
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import androidx.lifecycle.viewmodel.compose.viewModel
import androidx.lifecycle.viewmodel.initializer
import androidx.lifecycle.viewmodel.viewModelFactory
import com.example.config.CoupleConfig
import com.example.data.MissionsRepository
import com.example.map.LocationInfo
import com.example.map.SjcMapCanvas
import com.example.model.Mission
import com.example.ui.AchievementsDialog
import com.example.ui.AppEffect
import com.example.ui.AuthScreen
import com.example.ui.CompleteMissionDialog
import com.example.ui.CoupleDashboardData
import com.example.ui.CoupleHeaderBar
import com.example.ui.CreateMissionDialog
import com.example.ui.EditNameDialog
import com.example.ui.MissionDetailOverlayCard
import com.example.ui.MissionListItem
import com.example.ui.MissionsViewModel
import com.example.ui.RestrictedAccessScreen
import com.example.ui.RewardsTabContent
import com.example.ui.UiState
import com.example.ui.signOut
import com.example.ui.theme.BlueAccent
import com.example.ui.theme.DangerRed
import com.example.ui.theme.NavyBorder
import com.example.ui.theme.NavyCard
import com.example.ui.theme.NavyNight
import com.example.ui.theme.NavySurface
import com.example.ui.theme.NossasMissoesTheme
import com.example.ui.theme.PinkAccent
import com.example.ui.theme.TextMuted
import com.example.ui.theme.TextPrimary
import com.example.ui.theme.TextSecondary
import com.example.ui.theme.VictoryGold
import com.example.util.NetworkMonitor
import com.example.util.SoundAndHaptics
import com.google.firebase.Firebase
import com.google.firebase.auth.FirebaseAuth
import com.google.firebase.auth.FirebaseUser
import com.google.firebase.auth.auth
import com.google.firebase.firestore.FirebaseFirestore
import kotlinx.coroutines.channels.awaitClose
import kotlinx.coroutines.delay
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.callbackFlow

internal fun FirebaseAuth.authStateFlow(): Flow<FirebaseUser?> = callbackFlow {
    val listener = FirebaseAuth.AuthStateListener { auth ->
        trySend(auth.currentUser)
    }
    addAuthStateListener(listener)
    awaitClose { removeAuthStateListener(listener) }
}

class MainActivity : ComponentActivity() {
    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        enableEdgeToEdge()
        setContent {
            NossasMissoesTheme {
                AppContent()
            }
        }
    }
}

@Composable
fun AppContent(
    auth: FirebaseAuth = Firebase.auth,
) {
    val context = LocalContext.current
    val scope = rememberCoroutineScope()
    val credentialManager = remember(context) { CredentialManager.create(context) }

    val currentUser by auth.authStateFlow().collectAsStateWithLifecycle(initialValue = auth.currentUser)
    val user = currentUser

    if (user == null) {
        AuthScreen(onAuthSuccess = {})
        return
    }

    val mySlot = CoupleConfig.resolveSlot(user.email, user.isEmailVerified)
    if (mySlot == null) {
        RestrictedAccessScreen(
            userEmail = user.email,
            onSignOut = { signOut(credentialManager, scope) },
        )
        return
    }

    key(user.uid, mySlot) {
        val viewModel: MissionsViewModel = viewModel(
            key = "${user.uid}_$mySlot",
            factory = viewModelFactory {
                initializer {
                    val app = checkNotNull(this[APPLICATION_KEY])
                    val databaseId = app.getString(R.string.firestore_database_id)
                    val db = FirebaseFirestore.getInstance(databaseId)
                    MissionsViewModel(
                        repository = MissionsRepository(db, auth),
                        currentUserId = user.uid,
                        mySlot = mySlot,
                    )
                }
            },
        )
        NossasMissoesScreen(
            viewModel = viewModel,
            onSignOut = { signOut(credentialManager, scope) },
        )
    }
}

@Composable
fun NossasMissoesScreen(
    viewModel: MissionsViewModel,
    onSignOut: () -> Unit,
) {
    val context = LocalContext.current
    val uiState by viewModel.dashboardState.collectAsStateWithLifecycle()
    val isBusy by viewModel.isBusy.collectAsStateWithLifecycle()
    val isOnline by remember(context) {
        NetworkMonitor.observeIsOnline(context)
    }.collectAsStateWithLifecycle(initialValue = true)

    var selectedTab by remember { mutableIntStateOf(0) }
    var selectedMissionId by remember { mutableStateOf<String?>(null) }
    var inspectedLocation by remember { mutableStateOf<LocationInfo?>(null) }
    var isPickingLocation by remember { mutableStateOf(false) }
    var pendingPickedPoint by remember { mutableStateOf<Triple<Float, Float, LocationInfo>?>(null) }

    var missionToComplete by remember { mutableStateOf<Mission?>(null) }
    var editingNameSlot by remember { mutableStateOf<Pair<String, String>?>(null) }
    var showAchievements by remember { mutableStateOf(false) }

    var bannerMessage by remember { mutableStateOf<String?>(null) }
    var bannerIsError by remember { mutableStateOf(false) }
    var victoryData by remember { mutableStateOf<AppEffect.VictoryCelebration?>(null) }

    LaunchedEffect(viewModel) {
        viewModel.effects.collect { effect ->
            when (effect) {
                is AppEffect.BannerAlert -> {
                    bannerIsError = false
                    bannerMessage = effect.message
                    if (effect.playChime) {
                        SoundAndHaptics.playNotificationChime(context)
                    }
                }
                is AppEffect.VictoryCelebration -> {
                    victoryData = effect
                    SoundAndHaptics.playVictoryFanfare(context)
                }
                is AppEffect.ActionError -> {
                    bannerIsError = true
                    bannerMessage = effect.message
                }
            }
        }
    }

    LaunchedEffect(bannerMessage) {
        if (bannerMessage != null) {
            delay(3600L)
            bannerMessage = null
        }
    }

    LaunchedEffect(victoryData) {
        if (victoryData != null) {
            delay(2500L)
            victoryData = null
        }
    }

    Box(
        modifier = Modifier
            .fillMaxSize()
            .background(NavyNight),
    ) {
        when (val state = uiState) {
            is UiState.Loading -> {
                Box(modifier = Modifier.fillMaxSize(), contentAlignment = Alignment.Center) {
                    Column(
                        horizontalAlignment = Alignment.CenterHorizontally,
                        verticalArrangement = Arrangement.spacedBy(12.dp),
                    ) {
                        CircularProgressIndicator(color = PinkAccent)
                        Text("Sincronizando missões...", color = TextSecondary)
                    }
                }
            }

            is UiState.Error -> {
                Box(
                    modifier = Modifier
                        .fillMaxSize()
                        .padding(24.dp),
                    contentAlignment = Alignment.Center,
                ) {
                    Surface(
                        shape = RoundedCornerShape(18.dp),
                        color = NavyCard,
                        modifier = Modifier.border(1.dp, DangerRed, RoundedCornerShape(18.dp)),
                    ) {
                        Column(
                            modifier = Modifier.padding(20.dp),
                            horizontalAlignment = Alignment.CenterHorizontally,
                            verticalArrangement = Arrangement.spacedBy(10.dp),
                        ) {
                            Text("Erro de sincronização", style = MaterialTheme.typography.titleLarge, color = DangerRed)
                            Text(state.message, color = TextSecondary, textAlign = TextAlign.Center)
                            Button(onClick = onSignOut) {
                                Text("Trocar conta")
                            }
                        }
                    }
                }
            }

            is UiState.Success -> {
                val data = state.data
                val selectedMission = data.allMissions.firstOrNull { it.id == selectedMissionId }

                BoxWithConstraints(modifier = Modifier.fillMaxSize()) {
                    val isWideLayout = maxWidth >= 840.dp

                    val mapSection: @Composable (Modifier) -> Unit = { mapMod ->
                        SjcMapCanvas(
                            missions = data.allMissions,
                            mySlot = data.mySlot,
                            selectedMission = selectedMission,
                            isPickingLocation = isPickingLocation,
                            inspectedLocation = inspectedLocation,
                            onSelectMission = { m -> selectedMissionId = m?.id },
                            onInspectLocation = { loc -> inspectedLocation = loc },
                            onLocationPicked = { x, y, info ->
                                isPickingLocation = false
                                pendingPickedPoint = Triple(x, y, info)
                                inspectedLocation = info
                            },
                            onOutsideMunicipalityTap = {
                                bannerIsError = true
                                bannerMessage = "Escolha um ponto dentro do município de São José dos Campos."
                            },
                            onCancelPicking = { isPickingLocation = false },
                            modifier = mapMod,
                            detailCardOverlay = {
                                if (selectedMission != null) {
                                    MissionDetailOverlayCard(
                                        mission = selectedMission,
                                        mySlot = data.mySlot,
                                        myName = data.myStats.name,
                                        partnerName = data.partnerStats.name,
                                        isBusy = isBusy,
                                        onDismiss = { selectedMissionId = null },
                                        onRespond = { accept ->
                                            viewModel.respondMission(selectedMission.id, accept)
                                        },
                                        onOpenComplete = { missionToComplete = selectedMission },
                                        onApprove = {
                                            viewModel.approveMission(selectedMission)
                                            selectedMissionId = null
                                        },
                                        onRequestRedo = {
                                            viewModel.requestRedoMission(selectedMission.id)
                                        },
                                        onDelete = {
                                            viewModel.deleteMission(selectedMission.id)
                                            selectedMissionId = null
                                        },
                                    )
                                }
                            },
                        )
                    }

                    val sidePanelSection: @Composable (Modifier) -> Unit = { panelMod ->
                        SideListPanel(
                            data = data,
                            isOnline = isOnline,
                            isBusy = isBusy,
                            selectedTab = selectedTab,
                            selectedMissionId = selectedMissionId,
                            isPickingLocation = isPickingLocation,
                            onTabSelected = { selectedTab = it },
                            onStartNewMission = {
                                selectedMissionId = null
                                isPickingLocation = !isPickingLocation
                            },
                            onSelectMission = { mission ->
                                selectedMissionId = mission.id
                                inspectedLocation = LocationInfo(mission.bairro, mission.regiao)
                            },
                            onEditName = { slot, current -> editingNameSlot = slot to current },
                            onOpenAchievements = { showAchievements = true },
                            onSignOut = onSignOut,
                            onRedeemReward = { viewModel.redeemReward(it) },
                            onCreateReward = { title, cost ->
                                viewModel.createReward(title, cost)
                            },
                            onDeleteReward = { viewModel.deleteReward(it) },
                            onMarkDelivered = { viewModel.markRedemptionDelivered(it) },
                            modifier = panelMod,
                        )
                    }

                    if (isWideLayout) {
                        Row(modifier = Modifier.fillMaxSize()) {
                            sidePanelSection(
                                Modifier
                                    .width(400.dp)
                                    .fillMaxHeight()
                                    .statusBarsPadding()
                                    .navigationBarsPadding()
                            )
                            mapSection(
                                Modifier
                                    .weight(1f)
                                    .fillMaxHeight()
                            )
                        }
                    } else {
                        Column(modifier = Modifier.fillMaxSize()) {
                            mapSection(
                                Modifier
                                    .fillMaxWidth()
                                    .weight(0.55f)
                            )
                            sidePanelSection(
                                Modifier
                                    .fillMaxWidth()
                                    .weight(0.45f)
                                    .navigationBarsPadding()
                            )
                        }
                    }
                }

                pendingPickedPoint?.let { (x, y, locInfo) ->
                    CreateMissionDialog(
                        locationInfo = locInfo,
                        partnerName = data.partnerStats.name,
                        isBusy = isBusy,
                        onDismiss = { pendingPickedPoint = null },
                        onSubmit = { titulo, desc, tipo, imp, prazo, rep, recompensa ->
                            viewModel.createMission(
                                titulo = titulo,
                                descricao = desc,
                                tipo = tipo,
                                importancia = imp,
                                prazoIso = prazo,
                                repeticao = rep,
                                recompensa = recompensa,
                                x = x,
                                y = y,
                                bairro = locInfo.neighborhood,
                                regiao = locInfo.region,
                                onCreated = { pendingPickedPoint = null },
                            )
                        },
                    )
                }

                missionToComplete?.let { mission ->
                    CompleteMissionDialog(
                        mission = mission,
                        isBusy = isBusy,
                        onDismiss = { missionToComplete = null },
                        onConfirmComplete = { fotoDataUrl ->
                            viewModel.completeMission(mission.id, fotoDataUrl)
                            missionToComplete = null
                        },
                    )
                }

                editingNameSlot?.let { (slot, currentName) ->
                    EditNameDialog(
                        initialName = currentName,
                        onDismiss = { editingNameSlot = null },
                        onSave = { updated ->
                            viewModel.updateProfileName(data.coupleNames, slot, updated)
                            editingNameSlot = null
                        },
                    )
                }

                if (showAchievements) {
                    AchievementsDialog(
                        myStats = data.myStats,
                        partnerStats = data.partnerStats,
                        onDismiss = { showAchievements = false },
                    )
                }
            }
        }

        AnimatedVisibility(
            visible = bannerMessage != null,
            enter = slideInVertically { -it } + fadeIn(),
            exit = slideOutVertically { -it } + fadeOut(),
            modifier = Modifier
                .align(Alignment.TopCenter)
                .statusBarsPadding()
                .padding(horizontal = 16.dp, vertical = 12.dp),
        ) {
            Surface(
                shape = RoundedCornerShape(14.dp),
                color = if (bannerIsError) DangerRed else NavyCard,
                shadowElevation = 10.dp,
                modifier = Modifier.border(
                    1.5.dp,
                    if (bannerIsError) Color.White else PinkAccent,
                    RoundedCornerShape(14.dp),
                ),
            ) {
                Text(
                    text = bannerMessage.orEmpty(),
                    style = MaterialTheme.typography.titleMedium,
                    color = if (bannerIsError) NavyNight else TextPrimary,
                    modifier = Modifier.padding(horizontal = 16.dp, vertical = 11.dp),
                )
            }
        }

        AnimatedVisibility(
            visible = victoryData != null,
            enter = fadeIn() + scaleIn(initialScale = 0.85f),
            exit = fadeOut(),
        ) {
            val v = victoryData
            if (v != null) {
                Box(
                    modifier = Modifier
                        .fillMaxSize()
                        .background(NavyNight.copy(alpha = 0.88f)),
                    contentAlignment = Alignment.Center,
                ) {
                    Column(
                        horizontalAlignment = Alignment.CenterHorizontally,
                        verticalArrangement = Arrangement.spacedBy(10.dp),
                        modifier = Modifier.padding(24.dp),
                    ) {
                        Text(
                            text = "MISSÃO CUMPRIDA",
                            fontSize = 36.sp,
                            fontWeight = FontWeight.ExtraBold,
                            color = VictoryGold,
                            textAlign = TextAlign.Center,
                        )
                        Text(
                            text = "+${v.points} ★",
                            fontSize = 52.sp,
                            fontWeight = FontWeight.Black,
                            color = VictoryGold,
                        )
                        Text(
                            text = v.missionTitle,
                            style = MaterialTheme.typography.titleLarge,
                            color = TextPrimary,
                            textAlign = TextAlign.Center,
                        )
                    }
                }
            }
        }
    }
}

@Composable
private fun SideListPanel(
    data: CoupleDashboardData,
    isOnline: Boolean,
    isBusy: Boolean,
    selectedTab: Int,
    selectedMissionId: String?,
    isPickingLocation: Boolean,
    onTabSelected: (Int) -> Unit,
    onStartNewMission: () -> Unit,
    onSelectMission: (Mission) -> Unit,
    onEditName: (String, String) -> Unit,
    onOpenAchievements: () -> Unit,
    onSignOut: () -> Unit,
    onRedeemReward: (com.example.model.Reward) -> Unit,
    onCreateReward: (String, Int) -> Unit,
    onDeleteReward: (String) -> Unit,
    onMarkDelivered: (String) -> Unit,
    modifier: Modifier = Modifier,
) {
    Surface(
        color = NavySurface,
        modifier = modifier.border(1.dp, NavyBorder),
    ) {
        Column(
            modifier = Modifier
                .fillMaxSize()
                .padding(horizontal = 12.dp, vertical = 10.dp),
            verticalArrangement = Arrangement.spacedBy(8.dp),
        ) {
            CoupleHeaderBar(
                myStats = data.myStats,
                partnerStats = data.partnerStats,
                newReceivedCount = data.newReceivedCount,
                isOnline = isOnline,
                onEditName = onEditName,
                onOpenAchievements = onOpenAchievements,
                onSignOut = onSignOut,
            )

            Button(
                onClick = onStartNewMission,
                colors = ButtonDefaults.buttonColors(
                    containerColor = if (isPickingLocation) BlueAccent else PinkAccent,
                    contentColor = NavyNight,
                ),
                shape = RoundedCornerShape(12.dp),
                modifier = Modifier
                    .fillMaxWidth()
                    .height(44.dp)
                    .testTag("new_mission_button"),
            ) {
                Icon(Icons.Default.Add, contentDescription = null, modifier = Modifier.size(18.dp))
                Spacer(modifier = Modifier.size(6.dp))
                Text(
                    text = if (isPickingLocation) "Toque no mapa... (Cancelar)" else "+ Nova missão",
                    fontWeight = FontWeight.Bold,
                )
            }

            val receivedLabel = if (data.newReceivedCount > 0) {
                "Recebidas (${data.newReceivedCount})"
            } else {
                "Recebidas"
            }
            val tabs = listOf(receivedLabel, "Enviadas", "Prêmios")

            TabRow(
                selectedTabIndex = selectedTab,
                containerColor = NavyCard,
                contentColor = TextPrimary,
                indicator = { tabPositions ->
                    TabRowDefaults.SecondaryIndicator(
                        modifier = Modifier.tabIndicatorOffset(tabPositions[selectedTab]),
                        color = if (selectedTab == 0) PinkAccent else BlueAccent,
                    )
                },
            ) {
                tabs.forEachIndexed { idx, label ->
                    Tab(
                        selected = selectedTab == idx,
                        onClick = { onTabSelected(idx) },
                        text = {
                            Text(
                                text = label,
                                style = MaterialTheme.typography.labelLarge,
                                maxLines = 1,
                                overflow = TextOverflow.Ellipsis,
                            )
                        },
                        modifier = Modifier.testTag("tab_$idx"),
                    )
                }
            }

            Box(modifier = Modifier.weight(1f)) {
                when (selectedTab) {
                    0 -> MissionListColumn(
                        missions = data.receivedMissions,
                        mySlot = data.mySlot,
                        selectedMissionId = selectedMissionId,
                        emptyMessage = "Nenhuma missão ainda",
                        onSelectMission = onSelectMission,
                    )
                    1 -> MissionListColumn(
                        missions = data.sentMissions,
                        mySlot = data.mySlot,
                        selectedMissionId = selectedMissionId,
                        emptyMessage = "Nenhuma missão ainda",
                        onSelectMission = onSelectMission,
                    )
                    2 -> RewardsTabContent(
                        data = data,
                        isBusy = isBusy,
                        onRedeemReward = onRedeemReward,
                        onCreateReward = onCreateReward,
                        onDeleteReward = onDeleteReward,
                        onMarkDelivered = onMarkDelivered,
                    )
                }
            }
        }
    }
}

@Composable
private fun MissionListColumn(
    missions: List<Mission>,
    mySlot: String,
    selectedMissionId: String?,
    emptyMessage: String,
    onSelectMission: (Mission) -> Unit,
) {
    if (missions.isEmpty()) {
        Box(modifier = Modifier.fillMaxSize(), contentAlignment = Alignment.Center) {
            Text(
                text = emptyMessage,
                style = MaterialTheme.typography.bodyMedium,
                color = TextMuted,
                textAlign = TextAlign.Center,
                modifier = Modifier.padding(16.dp),
            )
        }
    } else {
        LazyColumn(
            modifier = Modifier.fillMaxSize(),
            contentPadding = PaddingValues(vertical = 4.dp),
            verticalArrangement = Arrangement.spacedBy(8.dp),
        ) {
            items(missions, key = { it.id }) { mission ->
                MissionListItem(
                    mission = mission,
                    mySlot = mySlot,
                    isSelected = mission.id == selectedMissionId,
                    onClick = { onSelectMission(mission) },
                )
            }
        }
    }
}
