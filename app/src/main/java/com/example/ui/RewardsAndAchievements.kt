package com.example.ui

import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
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
import androidx.compose.material.icons.automirrored.filled.Logout
import androidx.compose.material.icons.filled.Add
import androidx.compose.material.icons.filled.Close
import androidx.compose.material.icons.filled.DeleteOutline
import androidx.compose.material.icons.filled.Edit
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.input.KeyboardType
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.window.Dialog
import com.example.model.PartnerStats
import com.example.model.Redemption
import com.example.model.Reward
import com.example.ui.theme.BlueAccent
import com.example.ui.theme.DangerRed
import com.example.ui.theme.EmeraldOnline
import com.example.ui.theme.NavyBorder
import com.example.ui.theme.NavyCard
import com.example.ui.theme.NavyNight
import com.example.ui.theme.PinkAccent
import com.example.ui.theme.TextMuted
import com.example.ui.theme.TextPrimary
import com.example.ui.theme.TextSecondary
import com.example.ui.theme.VictoryGold

@Composable
fun CoupleHeaderBar(
    myStats: PartnerStats,
    partnerStats: PartnerStats,
    newReceivedCount: Int,
    isOnline: Boolean,
    onEditName: (slot: String, currentName: String) -> Unit,
    onOpenAchievements: () -> Unit,
    onSignOut: () -> Unit,
) {
    val headerTitle = if (newReceivedCount > 0) {
        "($newReceivedCount) Nossas Missões"
    } else {
        "Nossas Missões"
    }

    Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
        Row(
            modifier = Modifier.fillMaxWidth(),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.SpaceBetween,
        ) {
            Column(modifier = Modifier.weight(1f)) {
                Text(
                    text = headerTitle,
                    style = MaterialTheme.typography.titleMedium,
                    color = TextPrimary,
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis,
                )
                Text(
                    text = if (isOnline) "🟢 sincronizado" else "🔴 sem conexão",
                    style = MaterialTheme.typography.labelSmall,
                    color = if (isOnline) EmeraldOnline else DangerRed,
                )
            }

            Row(
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.spacedBy(4.dp),
            ) {
                IconButton(
                    onClick = onOpenAchievements,
                    modifier = Modifier
                        .size(40.dp)
                        .testTag("achievements_button"),
                ) {
                    Text("🏆", style = MaterialTheme.typography.titleMedium)
                }
                IconButton(
                    onClick = onSignOut,
                    modifier = Modifier
                        .size(40.dp)
                        .testTag("sign_out_button"),
                ) {
                    Icon(
                        imageVector = Icons.AutoMirrored.Filled.Logout,
                        contentDescription = "Sair da conta",
                        tint = TextMuted,
                        modifier = Modifier.size(18.dp),
                    )
                }
            }
        }

        Row(
            modifier = Modifier.fillMaxWidth(),
            horizontalArrangement = Arrangement.spacedBy(8.dp),
        ) {
            PartnerScoreChip(
                stats = myStats,
                badge = "Você",
                accent = PinkAccent,
                onEditClick = { onEditName(myStats.slot, myStats.name) },
                modifier = Modifier.weight(1f),
            )
            PartnerScoreChip(
                stats = partnerStats,
                badge = "Par",
                accent = BlueAccent,
                onEditClick = { onEditName(partnerStats.slot, partnerStats.name) },
                modifier = Modifier.weight(1f),
            )
        }
    }
}

@Composable
private fun PartnerScoreChip(
    stats: PartnerStats,
    badge: String,
    accent: Color,
    onEditClick: () -> Unit,
    modifier: Modifier = Modifier,
) {
    Surface(
        shape = RoundedCornerShape(12.dp),
        color = NavyCard,
        modifier = modifier
            .border(1.dp, accent.copy(alpha = 0.4f), RoundedCornerShape(12.dp))
            .clip(RoundedCornerShape(12.dp))
            .clickable(onClick = onEditClick),
    ) {
        Column(modifier = Modifier.padding(horizontal = 10.dp, vertical = 8.dp)) {
            Row(
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.spacedBy(4.dp),
            ) {
                Text(
                    text = stats.name,
                    style = MaterialTheme.typography.labelLarge,
                    color = TextPrimary,
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis,
                    modifier = Modifier.weight(1f),
                )
                Icon(
                    imageVector = Icons.Default.Edit,
                    contentDescription = "Editar nome de ${stats.name}",
                    tint = TextMuted,
                    modifier = Modifier.size(13.dp),
                )
            }
            Text(
                text = "$badge · Nv.${stats.level} ${stats.levelTitle}",
                style = MaterialTheme.typography.labelSmall,
                color = accent,
                maxLines = 1,
            )
            Text(
                text = "Saldo: ${stats.balancePoints} ★ (${stats.earnedPoints} ganhos)",
                style = MaterialTheme.typography.labelSmall,
                color = VictoryGold,
                maxLines = 1,
            )
        }
    }
}


@Composable
fun EditNameDialog(
    initialName: String,
    onDismiss: () -> Unit,
    onSave: (String) -> Unit,
) {
    var name by remember { mutableStateOf(initialName) }
    Dialog(onDismissRequest = onDismiss) {
        Surface(
            shape = RoundedCornerShape(20.dp),
            color = NavyCard,
            modifier = Modifier
                .fillMaxWidth()
                .widthIn(max = 360.dp)
                .border(1.dp, NavyBorder, RoundedCornerShape(20.dp)),
        ) {
            Column(
                modifier = Modifier.padding(18.dp),
                verticalArrangement = Arrangement.spacedBy(12.dp),
            ) {
                Text(
                    text = "Editar nome",
                    style = MaterialTheme.typography.titleLarge,
                    color = TextPrimary,
                )
                OutlinedTextField(
                    value = name,
                    onValueChange = { if (it.length <= 30) name = it },
                    label = { Text("Nome (${name.length}/30)") },
                    singleLine = true,
                    modifier = Modifier.fillMaxWidth(),
                )
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.spacedBy(8.dp),
                ) {
                    OutlinedButton(onClick = onDismiss, modifier = Modifier.weight(1f)) {
                        Text("Cancelar")
                    }
                    Button(
                        onClick = { onSave(name) },
                        enabled = name.trim().isNotEmpty(),
                        colors = ButtonDefaults.buttonColors(containerColor = PinkAccent, contentColor = NavyNight),
                        modifier = Modifier.weight(1f),
                    ) {
                        Text("Salvar", fontWeight = FontWeight.Bold)
                    }
                }
            }
        }
    }
}

@Composable
fun AchievementsDialog(
    myStats: PartnerStats,
    partnerStats: PartnerStats,
    onDismiss: () -> Unit,
) {
    Dialog(onDismissRequest = onDismiss) {
        Surface(
            shape = RoundedCornerShape(22.dp),
            color = NavyCard,
            modifier = Modifier
                .fillMaxWidth()
                .widthIn(max = 460.dp)
                .heightIn(max = 620.dp)
                .border(1.dp, VictoryGold.copy(alpha = 0.4f), RoundedCornerShape(22.dp)),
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
                    Text(
                        text = "🏆 Conquistas do Casal",
                        style = MaterialTheme.typography.titleLarge,
                        color = VictoryGold,
                    )
                    IconButton(onClick = onDismiss) {
                        Icon(Icons.Default.Close, contentDescription = "Fechar", tint = TextSecondary)
                    }
                }

                PartnerAchievementsSection(stats = myStats, accent = PinkAccent)
                PartnerAchievementsSection(stats = partnerStats, accent = BlueAccent)
            }
        }
    }
}

@Composable
private fun PartnerAchievementsSection(stats: PartnerStats, accent: Color) {
    Surface(
        shape = RoundedCornerShape(14.dp),
        color = NavyNight.copy(alpha = 0.7f),
        modifier = Modifier
            .fillMaxWidth()
            .border(1.dp, accent.copy(alpha = 0.3f), RoundedCornerShape(14.dp)),
    ) {
        Column(
            modifier = Modifier.padding(12.dp),
            verticalArrangement = Arrangement.spacedBy(6.dp),
        ) {
            Text(
                text = "${stats.name} · Nível ${stats.level} (${stats.levelTitle}) · ${stats.earnedPoints} ★",
                style = MaterialTheme.typography.titleMedium,
                color = accent,
            )
            stats.achievements.forEach { ach ->
                Row(
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(8.dp),
                ) {
                    Text(
                        text = if (ach.unlocked) "✔" else "🔒",
                        style = MaterialTheme.typography.bodyLarge,
                        color = if (ach.unlocked) EmeraldOnline else TextMuted,
                    )
                    Column {
                        Text(
                            text = ach.title,
                            style = MaterialTheme.typography.bodyMedium.copy(fontWeight = FontWeight.SemiBold),
                            color = if (ach.unlocked) TextPrimary else TextMuted,
                        )
                        Text(
                            text = ach.description,
                            style = MaterialTheme.typography.labelSmall,
                            color = TextMuted,
                        )
                    }
                }
            }
        }
    }
}

@Composable
fun RewardsTabContent(
    data: CoupleDashboardData,
    isBusy: Boolean,
    onRedeemReward: (Reward) -> Unit,
    onCreateReward: (titulo: String, custo: Int) -> Unit,
    onDeleteReward: (String) -> Unit,
    onMarkDelivered: (String) -> Unit,
) {
    var rewardTitle by remember { mutableStateOf("") }
    var rewardCostText by remember { mutableStateOf("20") }
    val parsedCost = rewardCostText.toIntOrNull()?.coerceIn(1, 2000) ?: 0

    Column(
        modifier = Modifier
            .fillMaxWidth()
            .verticalScroll(rememberScrollState()),
        verticalArrangement = Arrangement.spacedBy(12.dp),
    ) {
        Surface(
            shape = RoundedCornerShape(14.dp),
            color = VictoryGold.copy(alpha = 0.14f),
            modifier = Modifier
                .fillMaxWidth()
                .border(1.dp, VictoryGold.copy(alpha = 0.4f), RoundedCornerShape(14.dp)),
        ) {
            Row(
                modifier = Modifier.padding(horizontal = 14.dp, vertical = 10.dp),
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.SpaceBetween,
            ) {
                Text("Seu saldo atual", style = MaterialTheme.typography.titleMedium, color = TextPrimary)
                Text("${data.myStats.balancePoints} ★", style = MaterialTheme.typography.titleLarge, color = VictoryGold)
            }
        }

        Text(
            text = "Prêmios que ${data.partnerStats.name} oferece",
            style = MaterialTheme.typography.titleMedium,
            color = PinkAccent,
        )
        if (data.rewardsOfferedToMe.isEmpty()) {
            Text(
                text = "Nenhum prêmio oferecido ainda.",
                style = MaterialTheme.typography.bodyMedium,
                color = TextMuted,
            )
        } else {
            data.rewardsOfferedToMe.forEach { reward ->
                val canAfford = data.myStats.balancePoints >= reward.custo.toInt()
                Surface(
                    shape = RoundedCornerShape(12.dp),
                    color = NavyCard,
                    modifier = Modifier
                        .fillMaxWidth()
                        .border(1.dp, NavyBorder, RoundedCornerShape(12.dp)),
                ) {
                    Row(
                        modifier = Modifier.padding(12.dp),
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.spacedBy(8.dp),
                    ) {
                        Column(modifier = Modifier.weight(1f)) {
                            Text(reward.titulo, style = MaterialTheme.typography.titleMedium, color = TextPrimary)
                            Text("${reward.custo} ★", style = MaterialTheme.typography.labelLarge, color = VictoryGold)
                        }
                        Button(
                            onClick = { onRedeemReward(reward) },
                            enabled = canAfford && !isBusy,
                            colors = ButtonDefaults.buttonColors(
                                containerColor = PinkAccent,
                                contentColor = NavyNight,
                            ),
                            shape = RoundedCornerShape(10.dp),
                            modifier = Modifier.testTag("redeem_reward_${reward.id}"),
                        ) {
                            Text("Resgatar", fontWeight = FontWeight.Bold)
                        }
                    }
                }
            }
        }

        Spacer(modifier = Modifier.height(4.dp))
        Text(
            text = "Prêmios que eu ofereço",
            style = MaterialTheme.typography.titleMedium,
            color = BlueAccent,
        )
        data.rewardsOfferedByMe.forEach { reward ->
            Surface(
                shape = RoundedCornerShape(12.dp),
                color = NavyCard,
                modifier = Modifier
                    .fillMaxWidth()
                    .border(1.dp, NavyBorder, RoundedCornerShape(12.dp)),
            ) {
                Row(
                    modifier = Modifier.padding(horizontal = 12.dp, vertical = 8.dp),
                    verticalAlignment = Alignment.CenterVertically,
                ) {
                    Column(modifier = Modifier.weight(1f)) {
                        Text(reward.titulo, style = MaterialTheme.typography.titleMedium, color = TextPrimary)
                        Text("${reward.custo} ★", style = MaterialTheme.typography.labelLarge, color = VictoryGold)
                    }
                    IconButton(
                        onClick = { onDeleteReward(reward.id) },
                        enabled = !isBusy,
                        modifier = Modifier.testTag("delete_reward_${reward.id}"),
                    ) {
                        Icon(
                            imageVector = Icons.Default.DeleteOutline,
                            contentDescription = "Apagar prêmio",
                            tint = DangerRed,
                        )
                    }
                }
            }
        }

        Surface(
            shape = RoundedCornerShape(14.dp),
            color = NavyCard,
            modifier = Modifier
                .fillMaxWidth()
                .border(1.dp, BlueAccent.copy(alpha = 0.35f), RoundedCornerShape(14.dp)),
        ) {
            Column(
                modifier = Modifier.padding(12.dp),
                verticalArrangement = Arrangement.spacedBy(8.dp),
            ) {
                Text("Adicionar prêmio", style = MaterialTheme.typography.labelLarge, color = BlueAccent)
                Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                    OutlinedTextField(
                        value = rewardTitle,
                        onValueChange = { if (it.length <= 50) rewardTitle = it },
                        label = { Text("Nome do prêmio") },
                        singleLine = true,
                        modifier = Modifier
                            .weight(1.7f)
                            .testTag("reward_title_input"),
                    )
                    OutlinedTextField(
                        value = rewardCostText,
                        onValueChange = { v -> if (v.all { it.isDigit() } && v.length <= 4) rewardCostText = v },
                        label = { Text("Pontos") },
                        singleLine = true,
                        keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Number),
                        modifier = Modifier
                            .weight(1f)
                            .testTag("reward_cost_input"),
                    )
                }
                Button(
                    onClick = {
                        onCreateReward(rewardTitle, parsedCost)
                        rewardTitle = ""
                        rewardCostText = "20"
                    },
                    enabled = rewardTitle.trim().isNotEmpty() && parsedCost in 1..2000 && !isBusy,
                    colors = ButtonDefaults.buttonColors(containerColor = BlueAccent, contentColor = NavyNight),
                    shape = RoundedCornerShape(10.dp),
                    modifier = Modifier
                        .fillMaxWidth()
                        .testTag("add_reward_button"),
                ) {
                    Icon(Icons.Default.Add, contentDescription = null, modifier = Modifier.size(18.dp))
                    Spacer(modifier = Modifier.size(6.dp))
                    Text("Adicionar prêmio", fontWeight = FontWeight.Bold)
                }
            }
        }

        Spacer(modifier = Modifier.height(4.dp))
        Text(
            text = "Resgates",
            style = MaterialTheme.typography.titleMedium,
            color = TextPrimary,
        )
        if (data.redemptions.isEmpty()) {
            Text(
                text = "Nenhum resgate realizado ainda.",
                style = MaterialTheme.typography.bodyMedium,
                color = TextMuted,
            )
        } else {
            data.redemptions.forEach { redemption: Redemption ->
                val whoRedeemed = if (redemption.resgatadoPor == data.mySlot) {
                    data.myStats.name
                } else {
                    data.partnerStats.name
                }
                val offeredByMe = redemption.oferecidoPor == data.mySlot
                val isDelivered = redemption.status == "delivered"

                Surface(
                    shape = RoundedCornerShape(12.dp),
                    color = NavyCard,
                    modifier = Modifier
                        .fillMaxWidth()
                        .border(1.dp, NavyBorder, RoundedCornerShape(12.dp)),
                ) {
                    Row(
                        modifier = Modifier.padding(12.dp),
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.spacedBy(8.dp),
                    ) {
                        Column(modifier = Modifier.weight(1f)) {
                            Text(redemption.premioTitulo, style = MaterialTheme.typography.titleMedium, color = TextPrimary)
                            Text(
                                text = "Resgatado por $whoRedeemed · ${redemption.statusLabel}",
                                style = MaterialTheme.typography.bodyMedium,
                                color = if (isDelivered) EmeraldOnline else VictoryGold,
                            )
                        }
                        if (offeredByMe && !isDelivered) {
                            Button(
                                onClick = { onMarkDelivered(redemption.id) },
                                enabled = !isBusy,
                                colors = ButtonDefaults.buttonColors(containerColor = EmeraldOnline, contentColor = NavyNight),
                                shape = RoundedCornerShape(10.dp),
                                modifier = Modifier.testTag("deliver_redemption_${redemption.id}"),
                            ) {
                                Text("Entregue", fontWeight = FontWeight.Bold)
                            }
                        }
                    }
                }
            }
        }
        Spacer(modifier = Modifier.height(12.dp))
    }
}
