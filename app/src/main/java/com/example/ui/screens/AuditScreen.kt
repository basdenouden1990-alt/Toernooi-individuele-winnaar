package com.example.ui.screens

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
import androidx.compose.material.icons.filled.ContentCopy
import androidx.compose.material.icons.filled.Download
import androidx.compose.material.icons.filled.VerifiedUser
import androidx.compose.material3.FilterChip
import androidx.compose.material3.FilterChipDefaults
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import com.example.model.MatchAuditEntry
import com.example.model.Player
import com.example.model.PlayerAuditEntry
import com.example.model.ValidationSeverity
import com.example.ui.components.CiosSectionCard
import com.example.ui.components.LevelBadge
import com.example.ui.components.RoleBadge
import com.example.ui.components.StatusBanner
import com.example.ui.theme.CiosBorder
import com.example.ui.theme.CiosCyan
import com.example.ui.theme.CiosCyanDark
import com.example.ui.theme.CiosIceBlue
import com.example.ui.theme.CiosSurface
import com.example.ui.theme.CiosSurfaceVariant
import com.example.ui.theme.CiosTextPrimary
import com.example.ui.theme.CiosTextSecondary
import com.example.ui.theme.JetBrainsMono
import com.example.viewmodel.TournamentUiState

private enum class AuditSection(val label: String) {
  OVERZICHT("Waarschuwingen & Checks"),
  COMBINATIE("Combinatiecontrole (Spelers)"),
  RONDE_VOOR_RONDE("Ronde voor ronde"),
}

@OptIn(ExperimentalLayoutApi::class)
@Composable
fun AuditScreen(
  uiState: TournamentUiState,
  onExportAudit: () -> Unit,
  onCopyText: () -> Unit,
) {
  val audit = uiState.auditReport
  val playerById = remember(uiState.players) { uiState.players.associateBy { it.id } }
  var selectedSection by remember { mutableStateOf(AuditSection.OVERZICHT) }

  BoxWithConstraints(modifier = Modifier.fillMaxSize(), contentAlignment = Alignment.TopCenter) {
    val isLaptopWide = maxWidth >= 900.dp
    LazyColumn(
      modifier = Modifier.widthIn(max = 1360.dp).fillMaxSize(),
      contentPadding = PaddingValues(16.dp),
      verticalArrangement = Arrangement.spacedBy(14.dp),
    ) {
      item {
        CiosSectionCard(
          title = "Controlepagina",
          subtitle = "Automatisch bijgewerkt bij elke wijziging aan instellingen, spelers, schema of scores",
          icon = Icons.Default.VerifiedUser,
        ) {
          FlowRow(
            horizontalArrangement = Arrangement.spacedBy(8.dp),
            verticalArrangement = Arrangement.spacedBy(8.dp),
          ) {
            OutlinedButton(
              onClick = onExportAudit,
              shape = RoundedCornerShape(10.dp),
              modifier = Modifier.testTag("audit_export_button"),
            ) {
              Icon(Icons.Default.Download, contentDescription = null, modifier = Modifier.size(18.dp))
              Spacer(Modifier.width(6.dp))
              Text("Controle exporteren")
            }
            OutlinedButton(
              onClick = onCopyText,
              shape = RoundedCornerShape(10.dp),
              modifier = Modifier.testTag("audit_copy_button"),
            ) {
              Icon(Icons.Default.ContentCopy, contentDescription = null, modifier = Modifier.size(18.dp))
              Spacer(Modifier.width(6.dp))
              Text("Tekst kopiëren")
            }
          }

          FlowRow(
            horizontalArrangement = Arrangement.spacedBy(8.dp),
            verticalArrangement = Arrangement.spacedBy(6.dp),
          ) {
            AuditSection.entries.forEach { section ->
              FilterChip(
                selected = selectedSection == section,
                onClick = { selectedSection = section },
                label = { Text(section.label) },
                colors =
                  FilterChipDefaults.filterChipColors(
                    selectedContainerColor = CiosCyan,
                    selectedLabelColor = Color.White,
                  ),
                modifier = Modifier.testTag("audit_tab_${section.name.lowercase()}"),
              )
            }
          }
        }
      }

      when (selectedSection) {
        AuditSection.OVERZICHT -> {
          item {
            CiosSectionCard(title = "Systeemcontroles & Regels") {
              Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                audit.checks.forEach { check ->
                  StatusBanner(
                    title = check.title,
                    message = check.detail,
                    severity = check.severity,
                  )
                }
              }
            }
          }

          item {
            CiosSectionCard(title = "Dubbele deelname & Verdelingswaarschuwingen") {
              if (audit.duplicateWarnings.isEmpty() && audit.distributionWarnings.isEmpty()) {
                StatusBanner(
                  message = "Geen dubbele deelname of scheve wedstrijdverdeling gedetecteerd.",
                  severity = ValidationSeverity.OK,
                )
              } else {
                Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                  audit.duplicateWarnings.forEach { warn ->
                    StatusBanner(title = "Dubbele deelname", message = warn, severity = ValidationSeverity.ERROR)
                  }
                  audit.distributionWarnings.forEach { warn ->
                    StatusBanner(title = "Ongelijke verdeling", message = warn, severity = ValidationSeverity.WARNING)
                  }
                }
              }
            }
          }

          item {
            CiosSectionCard(title = "Teamgenoot-waarschuwingen") {
              if (audit.teammateWarnings.isEmpty()) {
                StatusBanner(
                  message = "Teamgenoten zijn goed afgewisseld; geen opvallende herhalingen.",
                  severity = ValidationSeverity.OK,
                )
              } else {
                Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                  audit.teammateWarnings.forEach { warn ->
                    StatusBanner(message = warn, severity = ValidationSeverity.WARNING)
                  }
                }
              }
            }
          }

          item {
            CiosSectionCard(title = "Tegenstander-waarschuwingen") {
              if (audit.opponentWarnings.isEmpty()) {
                StatusBanner(
                  message = "Tegenstanders zijn goed afgewisseld; geen opvallende herhalingen.",
                  severity = ValidationSeverity.OK,
                )
              } else {
                Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                  audit.opponentWarnings.forEach { warn ->
                    StatusBanner(message = warn, severity = ValidationSeverity.WARNING)
                  }
                }
              }
            }
          }
        }

        AuditSection.COMBINATIE -> {
          if (audit.playerEntries.isEmpty()) {
            item {
              CiosSectionCard(title = "Geen spelers om te controleren") {
                Text(
                  text = "Voeg eerst spelers toe bij Instellingen.",
                  style = MaterialTheme.typography.bodyMedium,
                  color = CiosTextSecondary,
                )
              }
            }
          } else if (isLaptopWide) {
            val rows = audit.playerEntries.chunked(2)
            items(rows, key = { pair -> pair.joinToString("_") { it.player.id } }) { pair ->
              Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.spacedBy(14.dp),
                verticalAlignment = Alignment.Top,
              ) {
                pair.forEach { entry ->
                  Box(modifier = Modifier.weight(1f)) {
                    PlayerAuditCard(entry = entry)
                  }
                }
                if (pair.size == 1) Spacer(modifier = Modifier.weight(1f))
              }
            }
          } else {
            items(audit.playerEntries, key = { it.player.id }) { entry ->
              PlayerAuditCard(entry = entry)
            }
          }
        }

        AuditSection.RONDE_VOOR_RONDE -> {
          if (audit.matchEntries.isEmpty()) {
            item {
              CiosSectionCard(title = "Nog geen wedstrijden in het schema") {
                Text(
                  text = "Genereer een speelschema om alle wedstrijden ronde voor ronde te controleren.",
                  style = MaterialTheme.typography.bodyMedium,
                  color = CiosTextSecondary,
                )
              }
            }
          } else if (isLaptopWide) {
            val rows = audit.matchEntries.chunked(2)
            items(rows, key = { pair -> pair.joinToString("_") { it.match.id } }) { pair ->
              Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.spacedBy(14.dp),
                verticalAlignment = Alignment.Top,
              ) {
                pair.forEach { entry ->
                  Box(modifier = Modifier.weight(1f)) {
                    MatchAuditCard(entry = entry, playerById = playerById)
                  }
                }
                if (pair.size == 1) Spacer(modifier = Modifier.weight(1f))
              }
            }
          } else {
            items(audit.matchEntries, key = { it.match.id }) { entry ->
              MatchAuditCard(entry = entry, playerById = playerById)
            }
          }
        }
      }

      item { Spacer(modifier = Modifier.height(16.dp)) }
    }
  }
}

@Composable
private fun PlayerAuditCard(entry: PlayerAuditEntry) {
  Surface(
    shape = RoundedCornerShape(16.dp),
    color = CiosSurface,
    border = BorderStroke(1.dp, CiosBorder),
    modifier = Modifier.fillMaxWidth().testTag("audit_player_${entry.player.id}"),
  ) {
    Column(
      modifier = Modifier.padding(14.dp),
      verticalArrangement = Arrangement.spacedBy(8.dp),
    ) {
      Row(
        modifier = Modifier.fillMaxWidth(),
        horizontalArrangement = Arrangement.SpaceBetween,
        verticalAlignment = Alignment.CenterVertically,
      ) {
        Row(
          verticalAlignment = Alignment.CenterVertically,
          horizontalArrangement = Arrangement.spacedBy(6.dp),
        ) {
          Text(
            text = entry.player.name,
            style = MaterialTheme.typography.titleMedium,
            color = CiosTextPrimary,
            fontWeight = FontWeight.Bold,
          )
          LevelBadge(entry.player.level)
          RoleBadge(
            isSubstitute = entry.isSubstituteInLatestRound,
            isExtraMatch = entry.extraMatches > 0,
          )
        }
        Text(
          text = "${entry.points} pnt",
          style = MaterialTheme.typography.titleMedium.copy(fontFamily = JetBrainsMono),
          color = CiosCyanDark,
          fontWeight = FontWeight.ExtraBold,
        )
      }

      Text(
        text =
          "Team: ${entry.currentTeamLabel} • Meetellende wedstrijden: ${entry.countingMatches} • Extra wedstrijden: ${entry.extraMatches} • Uitslagen: ${entry.wins}W ${entry.draws}G ${entry.losses}V (${entry.goalsFor}-${entry.goalsAgainst})",
        style = MaterialTheme.typography.bodySmall,
        color = CiosTextSecondary,
      )

      HorizontalDivider(color = CiosBorder)

      AuditDetailRow(
        label = "Rondes actief (${entry.activeRoundDetails.size})",
        value = entry.activeRoundDetails.joinToString(", ").ifBlank { "Geen" },
      )
      AuditDetailRow(
        label = "Rondes als wissel (${entry.substituteRoundDetails.size})",
        value = entry.substituteRoundDetails.joinToString(", ").ifBlank { "Geen" },
      )
      AuditDetailRow(
        label = "Teamgenoten",
        value =
          entry.teammateCounts
            .joinToString(", ") { "${it.first} (${it.second}x)" }
            .ifBlank { "Nog geen teamgenoten" },
      )
      AuditDetailRow(
        label = "Tegenstanders",
        value =
          entry.opponentCounts
            .joinToString(", ") { "${it.first} (${it.second}x)" }
            .ifBlank { "Nog geen tegenstanders" },
      )
      if (entry.matchResultSummaries.isNotEmpty()) {
        AuditDetailRow(
          label = "Punten & uitslagen",
          value = entry.matchResultSummaries.joinToString(" | "),
        )
      }
    }
  }
}

@Composable
private fun MatchAuditCard(
  entry: MatchAuditEntry,
  playerById: Map<String, Player>,
) {
  val m = entry.match
  Surface(
    shape = RoundedCornerShape(16.dp),
    color = CiosSurface,
    border = BorderStroke(1.dp, if (entry.hasDuplicatePlayerInRound) Color(0xFFDC2626) else CiosBorder),
    modifier = Modifier.fillMaxWidth().testTag("audit_match_${m.matchNumber}"),
  ) {
    Column(
      modifier = Modifier.padding(14.dp),
      verticalArrangement = Arrangement.spacedBy(8.dp),
    ) {
      Row(
        modifier = Modifier.fillMaxWidth(),
        horizontalArrangement = Arrangement.SpaceBetween,
        verticalAlignment = Alignment.CenterVertically,
      ) {
        Text(
          text = "Ronde ${m.roundNumber} • Veld ${m.fieldNumber} • Wedstrijd #${m.matchNumber}",
          style = MaterialTheme.typography.titleMedium,
          color = CiosTextPrimary,
          fontWeight = FontWeight.Bold,
        )
        Surface(shape = RoundedCornerShape(8.dp), color = CiosIceBlue) {
          Text(
            text = m.activeOccupancyLabel,
            style = MaterialTheme.typography.labelMedium,
            color = CiosCyanDark,
            fontWeight = FontWeight.Bold,
            modifier = Modifier.padding(horizontal = 8.dp, vertical = 4.dp),
          )
        }
      }

      Text(
        text =
          "Wisselspelers Team A: ${m.teamA.substitutePlayerIds.size} • Wisselspelers Team B: ${m.teamB.substitutePlayerIds.size}${if (m.isExtraRound) " • Extra ronde" else ""}",
        style = MaterialTheme.typography.bodySmall,
        color = CiosTextSecondary,
        fontWeight = FontWeight.SemiBold,
      )

      val teamAList =
        (m.teamA.activePlayerIds.mapNotNull { playerById[it]?.name } +
          m.teamA.substitutePlayerIds.mapNotNull { playerById[it]?.name?.plus(" (wissel)") })
          .joinToString(", ")
      val teamBList =
        (m.teamB.activePlayerIds.mapNotNull { playerById[it]?.name } +
          m.teamB.substitutePlayerIds.mapNotNull { playerById[it]?.name?.plus(" (wissel)") })
          .joinToString(", ")

      Column(
        modifier =
          Modifier
            .fillMaxWidth()
            .background(CiosSurfaceVariant, RoundedCornerShape(10.dp))
            .padding(10.dp),
        verticalArrangement = Arrangement.spacedBy(4.dp),
      ) {
        Text(
          text = "Team A: $teamAList",
          style = MaterialTheme.typography.bodySmall,
          color = CiosTextPrimary,
        )
        Text(
          text = "Team B: $teamBList",
          style = MaterialTheme.typography.bodySmall,
          color = CiosTextPrimary,
        )
      }

      entry.warnings.forEach { warn ->
        StatusBanner(message = warn, severity = if (entry.hasDuplicatePlayerInRound) ValidationSeverity.ERROR else ValidationSeverity.WARNING)
      }
    }
  }
}

@Composable
private fun AuditDetailRow(label: String, value: String) {
  Column(verticalArrangement = Arrangement.spacedBy(2.dp)) {
    Text(
      text = label,
      style = MaterialTheme.typography.labelMedium,
      color = CiosCyanDark,
      fontWeight = FontWeight.Bold,
    )
    Text(
      text = value,
      style = MaterialTheme.typography.bodySmall,
      color = CiosTextPrimary,
    )
  }
}
