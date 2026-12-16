package com.example.ui.screens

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
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.layout.widthIn
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.CalendarMonth
import androidx.compose.material.icons.filled.ContentCopy
import androidx.compose.material.icons.filled.Download
import androidx.compose.material.icons.filled.Refresh
import androidx.compose.material.icons.filled.SportsSoccer
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.FilterChip
import androidx.compose.material3.FilterChipDefaults
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.remember
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import com.example.model.ValidationSeverity
import com.example.ui.components.CiosSectionCard
import com.example.ui.components.MatchCard
import com.example.ui.components.StatusBanner
import com.example.ui.theme.CiosCyan
import com.example.ui.theme.CiosCyanDark
import com.example.ui.theme.CiosIceBlue
import com.example.ui.theme.CiosTextPrimary
import com.example.ui.theme.CiosTextSecondary
import com.example.viewmodel.TournamentUiState

@OptIn(ExperimentalLayoutApi::class)
@Composable
fun ScheduleScreen(
  uiState: TournamentUiState,
  onSelectRoundFilter: (Int?) -> Unit,
  onRegenerateSchedule: () -> Unit,
  onSaveScore: (matchId: String, scoreA: Int?, scoreB: Int?) -> Unit,
  onClearScore: (matchId: String) -> Unit,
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
