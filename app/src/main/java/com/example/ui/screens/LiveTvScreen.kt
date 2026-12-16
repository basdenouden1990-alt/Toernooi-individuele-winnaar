package com.example.ui.screens

import androidx.activity.compose.BackHandler
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.BoxWithConstraints
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.ExperimentalLayoutApi
import androidx.compose.foundation.layout.FlowRow
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.WindowInsets
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.safeDrawing
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.layout.windowInsetsPadding
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.ArrowBack
import androidx.compose.material.icons.filled.Edit
import androidx.compose.material.icons.filled.Fullscreen
import androidx.compose.material.icons.filled.FullscreenExit
import androidx.compose.material.icons.filled.LiveTv
import androidx.compose.material.icons.filled.Lock
import androidx.compose.material.icons.filled.Pause
import androidx.compose.material.icons.filled.PlayArrow
import androidx.compose.material.icons.filled.Replay
import androidx.compose.material.icons.filled.Tv
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.FilterChip
import androidx.compose.material3.FilterChipDefaults
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.remember
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.example.ui.components.CiosLogoBadge
import com.example.ui.components.MatchCard
import com.example.ui.theme.CiosBackground
import com.example.ui.theme.CiosCyan
import com.example.ui.theme.CiosHeaderBlack
import com.example.ui.theme.CiosHeaderSurface
import com.example.ui.theme.CiosIceBlue
import com.example.ui.theme.CiosSuccess
import com.example.ui.theme.CiosTextPrimary
import com.example.ui.theme.CiosTextSecondary
import com.example.ui.theme.CiosWarning
import com.example.ui.theme.JetBrainsMono
import com.example.viewmodel.TournamentUiState

@OptIn(ExperimentalLayoutApi::class)
@Composable
fun LiveTvScreen(
  uiState: TournamentUiState,
  onBack: () -> Unit,
  onToggleTvMode: () -> Unit,
  onToggleFullscreen: () -> Unit,
  onStartTimer: () -> Unit,
  onPauseTimer: () -> Unit,
  onResetTimer: () -> Unit,
  onSelectRound: (Int) -> Unit,
  onSelectField: (Int?) -> Unit,
  onSaveScore: (matchId: String, scoreA: Int?, scoreB: Int?) -> Unit,
  onClearScore: (matchId: String) -> Unit,
) {
  BackHandler(onBack = onBack)

  val darkMode = uiState.isTvMode
  val bg = if (darkMode) CiosHeaderBlack else CiosBackground
  val textPrimary = if (darkMode) Color.White else CiosTextPrimary
  val textSecondary = if (darkMode) Color(0xFF94A3B8) else CiosTextSecondary

  val playerById = remember(uiState.players) { uiState.players.associateBy { it.id } }
  val rounds = remember(uiState.matches) { uiState.matches.map { it.roundNumber }.distinct().sorted() }
  val activeRound = uiState.timerState.activeRoundNumber.coerceIn(1, (rounds.maxOrNull() ?: 1))
  val roundMatches =
    remember(uiState.matches, activeRound, uiState.timerState.activeFieldFilter) {
      uiState.matches
        .filter { it.roundNumber == activeRound }
        .filter {
          uiState.timerState.activeFieldFilter == null ||
            it.fieldNumber == uiState.timerState.activeFieldFilter
        }
        .sortedBy { it.fieldNumber }
    }
  val fieldsInRound =
    remember(uiState.matches, activeRound) {
      uiState.matches.filter { it.roundNumber == activeRound }.map { it.fieldNumber }.distinct().sorted()
    }

  val mins = uiState.timerState.remainingSeconds / 60
  val secs = uiState.timerState.remainingSeconds % 60
  val formattedTimer = "%02d:%02d".format(mins, secs)

  Surface(
    color = bg,
    modifier = Modifier.fillMaxSize().windowInsetsPadding(WindowInsets.safeDrawing),
  ) {
    BoxWithConstraints(modifier = Modifier.fillMaxSize()) {
      val wideLayout = maxWidth >= 840.dp

      Column(modifier = Modifier.fillMaxSize()) {
        // Bovenste Live/TV balk
        Surface(color = CiosHeaderBlack, contentColor = Color.White) {
          Column(
            modifier = Modifier.fillMaxWidth().padding(horizontal = 16.dp, vertical = 10.dp),
            verticalArrangement = Arrangement.spacedBy(8.dp),
          ) {
            Row(
              modifier = Modifier.fillMaxWidth(),
              verticalAlignment = Alignment.CenterVertically,
              horizontalArrangement = Arrangement.SpaceBetween,
            ) {
              Row(
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.spacedBy(10.dp),
                modifier = Modifier.weight(1f),
              ) {
                OutlinedButton(
                  onClick = onBack,
                  shape = RoundedCornerShape(10.dp),
                  border = BorderStroke(1.dp, Color.White.copy(alpha = 0.35f)),
                  modifier = Modifier.testTag("live_back_button"),
                ) {
                  Icon(
                    imageVector = Icons.AutoMirrored.Filled.ArrowBack,
                    contentDescription = "Terug naar beheer",
                    tint = Color.White,
                    modifier = Modifier.size(18.dp),
                  )
                  Spacer(Modifier.width(4.dp))
                  Text("Beheer", color = Color.White)
                }

                CiosLogoBadge(
                  customLogoPath = uiState.customLogoPath,
                  organizationName = uiState.settings.organizationName,
                  isCompactWidth = !wideLayout,
                )

                Column {
                  Row(
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(6.dp),
                  ) {
                    Icon(
                      imageVector = Icons.Default.LiveTv,
                      contentDescription = null,
                      tint = CiosCyan,
                      modifier = Modifier.size(18.dp),
                    )
                    Text(
                      text = "${uiState.settings.tournamentTitle} — LIVE",
                      style = MaterialTheme.typography.titleMedium,
                      color = Color.White,
                      fontWeight = FontWeight.Bold,
                    )
                  }
                  Text(
                    text = "${uiState.settings.organizationName} • Ronde $activeRound",
                    style = MaterialTheme.typography.bodySmall,
                    color = Color.White.copy(alpha = 0.7f),
                  )
                }
              }

              Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                Button(
                  onClick = onToggleTvMode,
                  colors =
                    ButtonDefaults.buttonColors(
                      containerColor = if (uiState.isTvMode) CiosCyan else CiosHeaderSurface,
                    ),
                  shape = RoundedCornerShape(10.dp),
                  modifier = Modifier.testTag("toggle_tv_mode_button"),
                ) {
                  Icon(Icons.Default.Tv, contentDescription = null, modifier = Modifier.size(18.dp))
                  Spacer(Modifier.width(6.dp))
                  Text(if (uiState.isTvMode) "TV-modus aan" else "TV-modus")
                }

                OutlinedButton(
                  onClick = onToggleFullscreen,
                  border = BorderStroke(1.dp, Color.White.copy(alpha = 0.35f)),
                  shape = RoundedCornerShape(10.dp),
                  modifier = Modifier.testTag("toggle_fullscreen_button"),
                ) {
                  Icon(
                    imageVector =
                      if (uiState.isFullscreen) Icons.Default.FullscreenExit else Icons.Default.Fullscreen,
                    contentDescription =
                      if (uiState.isFullscreen) "Volledig scherm sluiten" else "Volledig scherm openen",
                    tint = Color.White,
                  )
                }
              }
            }

            // Alleen-lezen melding
            Surface(
              shape = RoundedCornerShape(10.dp),
              color = CiosHeaderSurface,
              border = BorderStroke(1.dp, CiosCyan.copy(alpha = 0.4f)),
              modifier = Modifier.fillMaxWidth(),
            ) {
              Row(
                modifier = Modifier.padding(horizontal = 12.dp, vertical = 8.dp),
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.spacedBy(8.dp),
              ) {
                Icon(
                  imageVector = if (darkMode) Icons.Default.Lock else Icons.Default.Edit,
                  contentDescription = null,
                  tint = CiosCyan,
                  modifier = Modifier.size(16.dp),
                )
                Text(
                  text =
                    if (darkMode) {
                      "TV-modus (alleen-lezen): toont live scores en standen zonder invoervelden."
                    } else {
                      "Live-weergave: vul direct uitslagen in; het klassement werkt meteen bij (spelers en instellingen zijn vergrendeld)."
                    },
                  style = MaterialTheme.typography.bodySmall,
                  color = Color.White.copy(alpha = 0.9f),
                )
              }
            }
          }
        }

        // Hoofdinhoud: Timer + Wedstrijden + Klassement
        LazyColumn(
          modifier = Modifier.fillMaxSize(),
          contentPadding = PaddingValues(16.dp),
          verticalArrangement = Arrangement.spacedBy(16.dp),
        ) {
          // Ronde-timer + Ronde/Veld selectie
          item {
            Surface(
              shape = RoundedCornerShape(20.dp),
              color = if (darkMode) CiosHeaderSurface else Color.White,
              border = BorderStroke(1.dp, if (darkMode) CiosCyan else CiosIceBlue),
              modifier = Modifier.fillMaxWidth(),
            ) {
              Column(
                modifier = Modifier.padding(18.dp),
                verticalArrangement = Arrangement.spacedBy(14.dp),
              ) {
                Row(
                  modifier = Modifier.fillMaxWidth(),
                  horizontalArrangement = Arrangement.SpaceBetween,
                  verticalAlignment = Alignment.CenterVertically,
                ) {
                  Column {
                    Text(
                      text = "RONDE-TIMER • RONDE $activeRound",
                      style = MaterialTheme.typography.labelLarge,
                      color = CiosCyan,
                      fontWeight = FontWeight.Bold,
                    )
                    Text(
                      text =
                        when {
                          uiState.timerState.remainingSeconds == 0 -> "Tijd verstreken — wisselen"
                          uiState.timerState.isRunning -> "Wedstrijd bezig"
                          else -> "Gepauzeerd / klaar voor start"
                        },
                      style = MaterialTheme.typography.bodySmall,
                      color =
                        when {
                          uiState.timerState.remainingSeconds == 0 -> CiosWarning
                          uiState.timerState.isRunning -> CiosSuccess
                          else -> textSecondary
                        },
                    )
                  }

                  Text(
                    text = formattedTimer,
                    style =
                      MaterialTheme.typography.displayLarge.copy(
                        fontFamily = JetBrainsMono,
                        fontSize = if (wideLayout) 54.sp else 42.sp,
                      ),
                    color =
                      if (uiState.timerState.remainingSeconds == 0) CiosWarning
                      else textPrimary,
                    fontWeight = FontWeight.ExtraBold,
                    modifier = Modifier.testTag("live_timer_display"),
                  )
                }

                FlowRow(
                  horizontalArrangement = Arrangement.spacedBy(10.dp),
                  verticalArrangement = Arrangement.spacedBy(8.dp),
                ) {
                  Button(
                    onClick = if (uiState.timerState.isRunning) onPauseTimer else onStartTimer,
                    colors = ButtonDefaults.buttonColors(containerColor = CiosCyan),
                    shape = RoundedCornerShape(12.dp),
                    modifier = Modifier.testTag("live_timer_start_pause_button"),
                  ) {
                    Icon(
                      imageVector =
                        if (uiState.timerState.isRunning) Icons.Default.Pause else Icons.Default.PlayArrow,
                      contentDescription = null,
                    )
                    Spacer(Modifier.width(6.dp))
                    Text(if (uiState.timerState.isRunning) "Pauzeren" else "Starten")
                  }

                  OutlinedButton(
                    onClick = onResetTimer,
                    shape = RoundedCornerShape(12.dp),
                    modifier = Modifier.testTag("live_timer_reset_button"),
                  ) {
                    Icon(
                      imageVector = Icons.Default.Replay,
                      contentDescription = null,
                      tint = textPrimary,
                    )
                    Spacer(Modifier.width(6.dp))
                    Text("Resetten", color = textPrimary)
                  }
                }

                if (rounds.isNotEmpty()) {
                  Column(verticalArrangement = Arrangement.spacedBy(6.dp)) {
                    Text(
                      text = "Actuele ronde:",
                      style = MaterialTheme.typography.labelMedium,
                      color = textSecondary,
                    )
                    FlowRow(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                      rounds.forEach { r ->
                        FilterChip(
                          selected = r == activeRound,
                          onClick = { onSelectRound(r) },
                          label = { Text("Ronde $r") },
                          colors =
                            FilterChipDefaults.filterChipColors(
                              selectedContainerColor = CiosCyan,
                              selectedLabelColor = Color.White,
                            ),
                          modifier = Modifier.testTag("live_round_chip_$r"),
                        )
                      }
                    }
                  }
                }

                if (fieldsInRound.size > 1) {
                  Column(verticalArrangement = Arrangement.spacedBy(6.dp)) {
                    Text(
                      text = "Actueel veld:",
                      style = MaterialTheme.typography.labelMedium,
                      color = textSecondary,
                    )
                    FlowRow(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                      FilterChip(
                        selected = uiState.timerState.activeFieldFilter == null,
                        onClick = { onSelectField(null) },
                        label = { Text("Alle velden") },
                        colors =
                          FilterChipDefaults.filterChipColors(
                            selectedContainerColor = CiosCyan,
                            selectedLabelColor = Color.White,
                          ),
                      )
                      fieldsInRound.forEach { f ->
                        FilterChip(
                          selected = uiState.timerState.activeFieldFilter == f,
                          onClick = { onSelectField(f) },
                          label = { Text("Veld $f") },
                          colors =
                            FilterChipDefaults.filterChipColors(
                              selectedContainerColor = CiosCyan,
                              selectedLabelColor = Color.White,
                            ),
                        )
                      }
                    }
                  }
                }
              }
            }
          }

          if (uiState.matches.isEmpty()) {
            item {
              Box(
                modifier =
                  Modifier
                    .fillMaxWidth()
                    .background(
                      if (darkMode) CiosHeaderSurface else Color.White,
                      RoundedCornerShape(16.dp),
                    )
                    .padding(24.dp),
                contentAlignment = Alignment.Center,
              ) {
                Text(
                  text = "Nog geen wedstrijden ingepland. Ga terug naar Beheer → Instellingen om het speelschema te genereren.",
                  style = MaterialTheme.typography.bodyLarge,
                  color = textSecondary,
                )
              }
            }
          } else if (wideLayout) {
            // Op brede schermen / TV: wedstrijden links, live klassement rechts
            item {
              Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.spacedBy(16.dp),
                verticalAlignment = Alignment.Top,
              ) {
                Column(
                  modifier = Modifier.weight(1.25f),
                  verticalArrangement = Arrangement.spacedBy(12.dp),
                ) {
                  Text(
                    text = "Wedstrijden — Ronde $activeRound",
                    style = MaterialTheme.typography.titleLarge,
                    color = textPrimary,
                    fontWeight = FontWeight.Bold,
                  )
                  roundMatches.forEach { match ->
                    MatchCard(
                      match = match,
                      playerById = playerById,
                      readOnly = darkMode,
                      darkTvStyle = darkMode,
                      onSaveScore = onSaveScore,
                      onClearScore = onClearScore,
                    )
                  }
                }
                Column(
                  modifier = Modifier.weight(1f),
                  verticalArrangement = Arrangement.spacedBy(12.dp),
                ) {
                  Text(
                    text = "Actueel Klassement",
                    style = MaterialTheme.typography.titleLarge,
                    color = textPrimary,
                    fontWeight = FontWeight.Bold,
                  )
                  StandingsTableCard(
                    standings = uiState.standings,
                    darkTvStyle = darkMode,
                  )
                }
              }
            }
          } else {
            item {
              Text(
                text = "Wedstrijden — Ronde $activeRound",
                style = MaterialTheme.typography.titleLarge,
                color = textPrimary,
                fontWeight = FontWeight.Bold,
              )
            }
            items(roundMatches, key = { it.id }) { match ->
              MatchCard(
                match = match,
                playerById = playerById,
                readOnly = darkMode,
                darkTvStyle = darkMode,
                onSaveScore = onSaveScore,
                onClearScore = onClearScore,
              )
            }
            item {
              Spacer(modifier = Modifier.height(6.dp))
              Text(
                text = "Actueel Klassement",
                style = MaterialTheme.typography.titleLarge,
                color = textPrimary,
                fontWeight = FontWeight.Bold,
              )
              Spacer(modifier = Modifier.height(8.dp))
              StandingsTableCard(
                standings = uiState.standings,
                darkTvStyle = darkMode,
              )
            }
          }

          item { Spacer(modifier = Modifier.height(24.dp)) }
        }
      }
    }
  }
}
