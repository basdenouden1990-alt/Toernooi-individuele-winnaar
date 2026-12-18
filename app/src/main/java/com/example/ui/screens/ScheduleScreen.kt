package com.example.ui.screens

import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.BoxWithConstraints
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.ExperimentalLayoutApi
import androidx.compose.foundation.layout.FlowRow
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.layout.widthIn
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.Add
import androidx.compose.material.icons.filled.CalendarMonth
import androidx.compose.material.icons.filled.ContentCopy
import androidx.compose.material.icons.filled.DeleteOutline
import androidx.compose.material.icons.filled.Download
import androidx.compose.material.icons.filled.GroupAdd
import androidx.compose.material.icons.filled.Refresh
import androidx.compose.material.icons.filled.Restore
import androidx.compose.material.icons.filled.SportsSoccer
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.FilterChip
import androidx.compose.material3.FilterChipDefaults
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.material3.minimumInteractiveComponentSize
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import com.example.model.ValidationSeverity
import com.example.ui.components.CiosSectionCard
import com.example.ui.components.InfoHighlightBox
import com.example.ui.components.MatchCard
import com.example.ui.components.StatusBanner
import com.example.ui.theme.CiosBorder
import com.example.ui.theme.CiosCyan
import com.example.ui.theme.CiosCyanDark
import com.example.ui.theme.CiosError
import com.example.ui.theme.CiosIceBlue
import com.example.ui.theme.CiosSurfaceVariant
import com.example.ui.theme.CiosTextPrimary
import com.example.ui.theme.CiosTextSecondary
import com.example.ui.theme.JetBrainsMono
import com.example.viewmodel.TournamentUiState

@OptIn(ExperimentalLayoutApi::class)
@Composable
fun ScheduleScreen(
  uiState: TournamentUiState,
  onSelectRoundFilter: (Int?) -> Unit,
  onRegenerateSchedule: () -> Unit,
  onSaveScore: (matchId: String, scoreA: Int?, scoreB: Int?) -> Unit,
  onClearScore: (matchId: String) -> Unit,
  onAddPlayerMidTournament: (String, Int) -> Unit,
  onRemovePlayerMidTournament: (String) -> Unit,
  onReactivatePlayerMidTournament: (String) -> Unit,
  onExportCsv: () -> Unit,
  onCopyText: () -> Unit,
  onGoToSettings: () -> Unit,
) {
  val playerById = remember(uiState.players) { uiState.players.associateBy { it.id } }
  val rounds = remember(uiState.matches) { uiState.matches.map { it.roundNumber }.distinct().sorted() }
  val visibleMatches =
    remember(uiState.matches, uiState.selectedRoundFilter) {
      val sorted = uiState.matches.sortedWith(compareBy({ it.roundNumber }, { it.fieldNumber }))
      if (uiState.selectedRoundFilter == null) sorted
      else sorted.filter { it.roundNumber == uiState.selectedRoundFilter }
    }

  var showMidTournamentDialog by remember { mutableStateOf(false) }
  var latePlayerName by remember { mutableStateOf("") }
  var latePlayerLevel by remember { mutableIntStateOf(3) }

  if (showMidTournamentDialog) {
    val activeList = uiState.players.filter { !it.isWithdrawn }
    val withdrawnList = uiState.players.filter { it.isWithdrawn }
    val lockedRound =
      maxOf(
        uiState.matches.filter { it.hasScore }.maxOfOrNull { it.roundNumber } ?: 0,
        if (uiState.timerState.isRunning) uiState.timerState.activeRoundNumber else 0,
      )
    AlertDialog(
      onDismissRequest = { showMidTournamentDialog = false },
      title = {
        Text(
          text = "Deelnemer toevoegen of uitschrijven",
          fontWeight = FontWeight.Bold,
        )
      },
      text = {
        Column(
          modifier = Modifier.fillMaxWidth().heightIn(max = 440.dp).verticalScroll(rememberScrollState()),
          verticalArrangement = Arrangement.spacedBy(12.dp),
        ) {
          InfoHighlightBox(
            text =
              if (lockedRound > 0) {
                "Ronde 1 t/m $lockedRound blijft ongewijzigd. Alleen resterende rondes worden opnieuw ingedeeld binnen de toernooi-instellingen."
              } else {
                "Er zijn nog geen uitslagen opgeslagen; het schema wordt direct bijgewerkt."
              },
          )

          Text(
            text = "Nieuwe speler toevoegen",
            style = MaterialTheme.typography.titleSmall,
            color = CiosTextPrimary,
            fontWeight = FontWeight.Bold,
          )
          OutlinedTextField(
            value = latePlayerName,
            onValueChange = { latePlayerName = it },
            label = { Text("Naam nieuwe deelnemer") },
            singleLine = true,
            shape = RoundedCornerShape(10.dp),
            modifier = Modifier.fillMaxWidth().testTag("mid_add_player_name_input"),
          )
          Row(
            modifier = Modifier.fillMaxWidth(),
            horizontalArrangement = Arrangement.SpaceBetween,
            verticalAlignment = Alignment.CenterVertically,
          ) {
            Text("Niveau:", style = MaterialTheme.typography.labelMedium, color = CiosTextSecondary)
            Row(horizontalArrangement = Arrangement.spacedBy(6.dp)) {
              (1..5).forEach { lvl ->
                val active = lvl == latePlayerLevel
                Surface(
                  shape = CircleShape,
                  color = if (active) CiosCyan else CiosSurfaceVariant,
                  border = BorderStroke(1.dp, if (active) CiosCyan else CiosBorder),
                  modifier =
                    Modifier
                      .minimumInteractiveComponentSize()
                      .size(34.dp)
                      .clip(CircleShape)
                      .clickable { latePlayerLevel = lvl },
                ) {
                  Box(contentAlignment = Alignment.Center) {
                    Text(
                      text = "$lvl",
                      style = MaterialTheme.typography.labelMedium.copy(fontFamily = JetBrainsMono),
                      color = if (active) Color.White else CiosTextPrimary,
                      fontWeight = FontWeight.Bold,
                    )
                  }
                }
              }
            }
          }
          Button(
            onClick = {
              if (latePlayerName.isNotBlank()) {
                onAddPlayerMidTournament(latePlayerName, latePlayerLevel)
                latePlayerName = ""
              }
            },
            enabled = latePlayerName.isNotBlank(),
            colors = ButtonDefaults.buttonColors(containerColor = CiosCyan),
            shape = RoundedCornerShape(10.dp),
            modifier = Modifier.fillMaxWidth().testTag("mid_add_player_confirm_button"),
          ) {
            Icon(Icons.Default.Add, contentDescription = null, modifier = Modifier.size(18.dp))
            Spacer(Modifier.width(6.dp))
            Text("Speler toevoegen & rondes bijwerken")
          }

          HorizontalDivider(color = CiosBorder)

          Text(
            text = "Speler uit toernooi halen (${activeList.size} actief)",
            style = MaterialTheme.typography.titleSmall,
            color = CiosTextPrimary,
            fontWeight = FontWeight.Bold,
          )
          activeList.forEach { player ->
            Surface(
              shape = RoundedCornerShape(10.dp),
              color = CiosSurfaceVariant,
              border = BorderStroke(1.dp, CiosBorder),
              modifier = Modifier.fillMaxWidth(),
            ) {
              Row(
                modifier = Modifier.padding(horizontal = 10.dp, vertical = 4.dp),
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.SpaceBetween,
              ) {
                Text(
                  text = player.name,
                  style = MaterialTheme.typography.bodyMedium,
                  color = CiosTextPrimary,
                  fontWeight = FontWeight.Medium,
                  modifier = Modifier.weight(1f),
                )
                IconButton(
                  onClick = { onRemovePlayerMidTournament(player.id) },
                  modifier = Modifier.testTag("mid_withdraw_player_${player.id}"),
                ) {
                  Icon(
                    imageVector = Icons.Default.DeleteOutline,
                    contentDescription = "Uit toernooi halen",
                    tint = CiosError,
                  )
                }
              }
            }
          }

          if (withdrawnList.isNotEmpty()) {
            Text(
              text = "Uitgeschreven spelers (${withdrawnList.size})",
              style = MaterialTheme.typography.labelLarge,
              color = CiosTextSecondary,
              fontWeight = FontWeight.Bold,
            )
            withdrawnList.forEach { player ->
              Row(
                modifier = Modifier.fillMaxWidth().padding(vertical = 2.dp),
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.SpaceBetween,
              ) {
                Text(
                  text = "${player.name} (uitgeschreven)",
                  style = MaterialTheme.typography.bodySmall,
                  color = CiosTextSecondary,
                  modifier = Modifier.weight(1f),
                )
                TextButton(onClick = { onReactivatePlayerMidTournament(player.id) }) {
                  Icon(Icons.Default.Restore, contentDescription = null, modifier = Modifier.size(16.dp))
                  Spacer(Modifier.width(4.dp))
                  Text("Heractiveren")
                }
              }
            }
          }
        }
      },
      confirmButton = {
        TextButton(onClick = { showMidTournamentDialog = false }) {
          Text("Sluiten")
        }
      },
    )
  }

  BoxWithConstraints(modifier = Modifier.fillMaxSize(), contentAlignment = Alignment.TopCenter) {
    val isLaptopWide = maxWidth >= 900.dp
    LazyColumn(
      modifier = Modifier.widthIn(max = 1360.dp).fillMaxSize(),
      contentPadding = PaddingValues(16.dp),
      verticalArrangement = Arrangement.spacedBy(14.dp),
    ) {
      item {
        CiosSectionCard(
          title = "Speelschema & Uitslagen",
          subtitle =
            if (uiState.matches.isEmpty()) "Nog geen wedstrijden ingepland"
            else "${uiState.matches.size} wedstrijden over ${rounds.size} ronde(s) • ${uiState.matches.count { it.hasScore }} uitslagen opgeslagen",
          icon = Icons.Default.CalendarMonth,
        ) {
          FlowRow(
            horizontalArrangement = Arrangement.spacedBy(8.dp),
            verticalArrangement = Arrangement.spacedBy(8.dp),
          ) {
            Button(
              onClick = onRegenerateSchedule,
              colors = ButtonDefaults.buttonColors(containerColor = CiosCyan),
              shape = RoundedCornerShape(10.dp),
              modifier = Modifier.testTag("schedule_regenerate_button"),
            ) {
              Icon(Icons.Default.Refresh, contentDescription = null, modifier = Modifier.size(18.dp))
              Spacer(Modifier.width(6.dp))
              Text(if (uiState.matches.isEmpty()) "Schema genereren" else "Opnieuw genereren")
            }

            if (uiState.matches.isNotEmpty()) {
              OutlinedButton(
                onClick = { showMidTournamentDialog = true },
                shape = RoundedCornerShape(10.dp),
                modifier = Modifier.testTag("schedule_manage_players_button"),
              ) {
                Icon(Icons.Default.GroupAdd, contentDescription = null, modifier = Modifier.size(18.dp))
                Spacer(Modifier.width(6.dp))
                Text("Speler toevoegen / uitschrijven")
              }
              OutlinedButton(
                onClick = onExportCsv,
                shape = RoundedCornerShape(10.dp),
                modifier = Modifier.testTag("schedule_export_csv_button"),
              ) {
                Icon(Icons.Default.Download, contentDescription = null, modifier = Modifier.size(18.dp))
                Spacer(Modifier.width(6.dp))
                Text("CSV-export")
              }
              OutlinedButton(
                onClick = onCopyText,
                shape = RoundedCornerShape(10.dp),
                modifier = Modifier.testTag("schedule_copy_text_button"),
              ) {
                Icon(Icons.Default.ContentCopy, contentDescription = null, modifier = Modifier.size(18.dp))
                Spacer(Modifier.width(6.dp))
                Text("Tekst kopiëren")
              }
            }
          }

          if (rounds.isNotEmpty()) {
            FlowRow(
              horizontalArrangement = Arrangement.spacedBy(8.dp),
              verticalArrangement = Arrangement.spacedBy(6.dp),
            ) {
              FilterChip(
                selected = uiState.selectedRoundFilter == null,
                onClick = { onSelectRoundFilter(null) },
                label = { Text("Alle rondes") },
                colors =
                  FilterChipDefaults.filterChipColors(
                    selectedContainerColor = CiosCyan,
                    selectedLabelColor = Color.White,
                  ),
                modifier = Modifier.testTag("round_filter_all"),
              )
              rounds.forEach { r ->
                FilterChip(
                  selected = uiState.selectedRoundFilter == r,
                  onClick = { onSelectRoundFilter(r) },
                  label = { Text("Ronde $r") },
                  colors =
                    FilterChipDefaults.filterChipColors(
                      selectedContainerColor = CiosIceBlue,
                      selectedLabelColor = CiosCyanDark,
                    ),
                  modifier = Modifier.testTag("round_filter_$r"),
                )
              }
            }
          }
        }
      }

      if (uiState.schedulerError != null) {
        item {
          StatusBanner(
            title = "Fout bij plannen",
            message = uiState.schedulerError,
            severity = ValidationSeverity.ERROR,
          )
        }
      }

      if (uiState.schedulerNotices.isNotEmpty()) {
        item {
          StatusBanner(
            title = "Planningsinformatie",
            message = uiState.schedulerNotices.joinToString("\n• ", prefix = "• "),
            severity = ValidationSeverity.OK,
          )
        }
      }

      if (uiState.matches.isEmpty()) {
        item {
          CiosSectionCard(
            title = "Nog geen speelschema",
            icon = Icons.Default.SportsSoccer,
          ) {
            Text(
              text = "Voeg spelers toe bij Instellingen, kies hoe ongelijke aantallen worden afgehandeld en tik op 'Schema genereren'.",
              style = MaterialTheme.typography.bodyMedium,
              color = CiosTextSecondary,
            )
            Button(
              onClick = onGoToSettings,
              colors = ButtonDefaults.buttonColors(containerColor = CiosCyanDark),
              shape = RoundedCornerShape(10.dp),
              modifier = Modifier.testTag("go_to_settings_button"),
            ) {
              Text("Naar Instellingen")
            }
          }
        }
      } else if (isLaptopWide) {
        val rows = visibleMatches.chunked(2)
        items(rows, key = { pair -> pair.joinToString("_") { it.id } }) { pair ->
          Row(
            modifier = Modifier.fillMaxWidth(),
            horizontalArrangement = Arrangement.spacedBy(14.dp),
            verticalAlignment = Alignment.Top,
          ) {
            pair.forEach { match ->
              MatchCard(
                match = match,
                playerById = playerById,
                readOnly = false,
                darkTvStyle = false,
                onSaveScore = onSaveScore,
                onClearScore = onClearScore,
                modifier = Modifier.weight(1f),
              )
            }
            if (pair.size == 1) {
              Spacer(modifier = Modifier.weight(1f))
            }
          }
        }
      } else {
        items(visibleMatches, key = { it.id }) { match ->
          MatchCard(
            match = match,
            playerById = playerById,
            readOnly = false,
            darkTvStyle = false,
            onSaveScore = onSaveScore,
            onClearScore = onClearScore,
          )
        }
      }

      item { Spacer(modifier = Modifier.height(16.dp)) }
    }
  }
}

