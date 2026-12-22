package com.example.ui.screens

import androidx.activity.compose.BackHandler
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.safeDrawingPadding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.layout.widthIn
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.ArrowBack
import androidx.compose.material.icons.filled.CheckCircle
import androidx.compose.material.icons.filled.EmojiEvents
import androidx.compose.material.icons.filled.MonetizationOn
import androidx.compose.material.icons.filled.PlayArrow
import androidx.compose.material.icons.filled.Timer
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import com.example.data.model.MissionCatalog
import com.example.data.model.MissionRecord
import com.example.data.model.MissionSpec
import com.example.ui.components.CoinBalancePill
import com.example.ui.components.StarRatingRow
import com.example.ui.theme.AsphaltBorder
import com.example.ui.theme.AsphaltDeep
import com.example.ui.theme.AsphaltSurface
import com.example.ui.theme.EmeraldGo
import com.example.ui.theme.GoldAmber
import com.example.ui.theme.PlatinumText
import com.example.ui.theme.SteelMuted
import com.example.ui.theme.TelemetryCyan

@Composable
fun MissionsListScreen(
    coins: Int,
    records: Map<String, MissionRecord>,
    onSelectMission: (MissionSpec) -> Unit,
    onBack: () -> Unit
) {
    BackHandler { onBack() }

    Box(
        modifier = Modifier
            .fillMaxSize()
            .background(AsphaltDeep.copy(alpha = 0.88f))
            .safeDrawingPadding()
            .padding(16.dp)
    ) {
        Column(modifier = Modifier.fillMaxSize()) {
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically
            ) {
                Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                    OutlinedButton(onClick = onBack, modifier = Modifier.height(48.dp)) {
                        Icon(Icons.AutoMirrored.Filled.ArrowBack, contentDescription = "Back", tint = PlatinumText)
                        Spacer(modifier = Modifier.width(4.dp))
                        Text("Back", color = PlatinumText)
                    }
                    Text("MISSIONS", style = MaterialTheme.typography.headlineMedium, color = PlatinumText)
                }
                CoinBalancePill(coins = coins)
            }
            Spacer(modifier = Modifier.height(12.dp))
            LazyColumn(
                verticalArrangement = Arrangement.spacedBy(10.dp),
                modifier = Modifier.fillMaxSize()
            ) {
                items(MissionCatalog.all, key = { it.id }) { m ->
                    val rec = records[m.id]
                    Surface(
                        modifier = Modifier
                            .fillMaxWidth()
                            .testTag("mission_card_${m.id}")
                            .clickable { onSelectMission(m) },
                        shape = RoundedCornerShape(14.dp),
                        color = AsphaltSurface,
                        border = BorderStroke(
                            1.dp,
                            if (rec?.rewardClaimed == true) EmeraldGo.copy(alpha = 0.5f) else AsphaltBorder
                        )
                    ) {
                        Row(
                            modifier = Modifier.fillMaxWidth().padding(14.dp),
                            horizontalArrangement = Arrangement.SpaceBetween,
                            verticalAlignment = Alignment.CenterVertically
                        ) {
                            Column(modifier = Modifier.weight(1f), verticalArrangement = Arrangement.spacedBy(4.dp)) {
                                Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                                    Text(m.type.label.uppercase(), style = MaterialTheme.typography.labelSmall, color = TelemetryCyan)
                                    Text("• ${m.difficulty} • ${m.weather.label}", style = MaterialTheme.typography.labelSmall, color = SteelMuted)
                                }
                                Text(m.title, style = MaterialTheme.typography.titleLarge, color = PlatinumText)
                                Text(m.description, style = MaterialTheme.typography.bodyMedium, color = SteelMuted, maxLines = 2)
                            }
                            Spacer(modifier = Modifier.width(12.dp))
                            Column(horizontalAlignment = Alignment.End, verticalArrangement = Arrangement.spacedBy(4.dp)) {
                                if (rec != null) {
                                    StarRatingRow(stars = rec.stars, size = 16.dp)
                                    Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(4.dp)) {
                                        Icon(Icons.Default.CheckCircle, contentDescription = "Claimed", tint = EmeraldGo, modifier = Modifier.size(14.dp))
                                        Text("CLAIMED", style = MaterialTheme.typography.labelSmall, color = EmeraldGo)
                                    }
                                } else {
                                    Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(4.dp)) {
                                        Icon(Icons.Default.MonetizationOn, contentDescription = "Reward", tint = GoldAmber, modifier = Modifier.size(16.dp))
                                        Text("+%,d".format(m.rewardCoins), style = MaterialTheme.typography.labelMedium, color = GoldAmber, fontWeight = FontWeight.Bold)
                                    }
                                }
                            }
                        }
                    }
                }
            }
        }
    }
}

@Composable
fun MissionDetailScreen(
    mission: MissionSpec,
    record: MissionRecord?,
    onStartMission: () -> Unit,
    onBack: () -> Unit
) {
    BackHandler { onBack() }

    Box(
        modifier = Modifier
            .fillMaxSize()
            .background(AsphaltDeep.copy(alpha = 0.78f))
            .safeDrawingPadding()
            .padding(20.dp),
        contentAlignment = Alignment.Center
    ) {
        Surface(
            modifier = Modifier.fillMaxWidth().widthIn(max = 520.dp),
            shape = RoundedCornerShape(20.dp),
            color = AsphaltSurface.copy(alpha = 0.96f),
            border = BorderStroke(1.5.dp, GoldAmber.copy(alpha = 0.65f))
        ) {
            Column(
                modifier = Modifier.padding(22.dp),
                verticalArrangement = Arrangement.spacedBy(12.dp)
            ) {
                Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                    Icon(Icons.Default.EmojiEvents, contentDescription = null, tint = GoldAmber, modifier = Modifier.size(28.dp))
                    Text(mission.title, style = MaterialTheme.typography.headlineMedium, color = PlatinumText)
                }
                Text(mission.description, style = MaterialTheme.typography.bodyLarge, color = SteelMuted)

                Row(horizontalArrangement = Arrangement.spacedBy(14.dp)) {
                    Surface(shape = RoundedCornerShape(8.dp), color = AsphaltDeep) {
                        Text(
                            "Weather: ${mission.weather.label}",
                            modifier = Modifier.padding(horizontal = 10.dp, vertical = 6.dp),
                            style = MaterialTheme.typography.labelMedium,
                            color = TelemetryCyan
                        )
                    }
                    if (mission.timeLimitSec > 0) {
                        Surface(shape = RoundedCornerShape(8.dp), color = AsphaltDeep) {
                            Row(
                                modifier = Modifier.padding(horizontal = 10.dp, vertical = 6.dp),
                                verticalAlignment = Alignment.CenterVertically,
                                horizontalArrangement = Arrangement.spacedBy(4.dp)
                            ) {
                                Icon(Icons.Default.Timer, contentDescription = null, tint = GoldAmber, modifier = Modifier.size(16.dp))
                                Text("${mission.timeLimitSec}s Limit", style = MaterialTheme.typography.labelMedium, color = PlatinumText)
                            }
                        }
                    }
                }

                Surface(shape = RoundedCornerShape(10.dp), color = AsphaltDeep) {
                    Row(
                        modifier = Modifier.fillMaxWidth().padding(12.dp),
                        horizontalArrangement = Arrangement.SpaceBetween,
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        Column {
                            Text("REWARD", style = MaterialTheme.typography.labelSmall, color = SteelMuted)
                            Text(
                                if (record?.rewardClaimed == true) "Already Claimed (Replay for Stars)"
                                else "+%,d Virtual Coins • +${mission.rewardXp} XP".format(mission.rewardCoins),
                                style = MaterialTheme.typography.labelMedium,
                                color = if (record?.rewardClaimed == true) EmeraldGo else GoldAmber
                            )
                        }
                        if (record != null) StarRatingRow(stars = record.stars)
                    }
                }

                Row(modifier = Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.spacedBy(12.dp)) {
                    OutlinedButton(onClick = onBack, modifier = Modifier.weight(1f).height(50.dp)) {
                        Text("Back", color = PlatinumText)
                    }
                    Button(
                        onClick = onStartMission,
                        modifier = Modifier.weight(1.6f).height(50.dp).testTag("start_mission_button"),
                        colors = ButtonDefaults.buttonColors(containerColor = GoldAmber, contentColor = AsphaltDeep)
                    ) {
                        Icon(Icons.Default.PlayArrow, contentDescription = null)
                        Spacer(modifier = Modifier.width(6.dp))
                        Text("START MISSION", fontWeight = FontWeight.Bold)
                    }
                }
            }
        }
    }
}
