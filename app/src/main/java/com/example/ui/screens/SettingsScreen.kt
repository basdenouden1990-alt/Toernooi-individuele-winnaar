package com.example.ui.screens

import androidx.compose.animation.AnimatedVisibility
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
import androidx.compose.foundation.layout.fillMaxHeight
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.layout.widthIn
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.LazyListScope
import androidx.compose.foundation.lazy.itemsIndexed
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.text.KeyboardActions
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.Add
import androidx.compose.material.icons.filled.Badge
import androidx.compose.material.icons.filled.Check
import androidx.compose.material.icons.filled.CheckCircle
import androidx.compose.material.icons.filled.Clear
import androidx.compose.material.icons.filled.ContentCopy
import androidx.compose.material.icons.filled.Delete
import androidx.compose.material.icons.filled.DeleteSweep
import androidx.compose.material.icons.filled.Download
import androidx.compose.material.icons.filled.Edit
import androidx.compose.material.icons.filled.FileUpload
import androidx.compose.material.icons.filled.Group
import androidx.compose.material.icons.filled.Image
import androidx.compose.material.icons.filled.Info
import androidx.compose.material.icons.filled.LaptopMac
import androidx.compose.material.icons.filled.PlayArrow
import androidx.compose.material.icons.filled.Refresh
import androidx.compose.material.icons.filled.Restore
import androidx.compose.material.icons.filled.Save
import androidx.compose.material.icons.filled.Schedule
import androidx.compose.material.icons.filled.Search
import androidx.compose.material.icons.filled.Settings
import androidx.compose.material.icons.filled.Share
import androidx.compose.material.icons.filled.SwapHoriz
import androidx.compose.material.icons.filled.Warning
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.Checkbox
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.RadioButton
import androidx.compose.material3.Surface
import androidx.compose.material3.Switch
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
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
import androidx.compose.ui.platform.LocalFocusManager
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.input.ImeAction
import androidx.compose.ui.text.input.KeyboardType
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import com.example.model.Player
import com.example.model.TournamentSettings
import com.example.model.UnevenHandlingMode
import com.example.model.ValidationSeverity
import com.example.ui.components.CiosSectionCard
import com.example.ui.components.CompactStepperTile
import com.example.ui.components.InfoHighlightBox
import com.example.ui.components.IntStepperField
import com.example.ui.components.StatusBanner
import com.example.ui.theme.CiosBorder
import com.example.ui.theme.CiosCyan
import com.example.ui.theme.CiosCyanDark
import com.example.ui.theme.CiosError
import com.example.ui.theme.CiosErrorContainer
import com.example.ui.theme.CiosIceBlue
import com.example.ui.theme.CiosSuccess
import com.example.ui.theme.CiosSuccessContainer
import com.example.ui.theme.CiosSurface
import com.example.ui.theme.CiosSurfaceVariant
import com.example.ui.theme.CiosTextPrimary
import com.example.ui.theme.CiosTextSecondary
import com.example.ui.theme.CiosWarning
import com.example.ui.theme.CiosWarningContainer
import com.example.ui.theme.JetBrainsMono
import com.example.viewmodel.TournamentUiState

private enum class SettingsSectionFilter(val label: String) {
  ALL("Alles"),
  SETUP("1. Opzet"),
  PLAYERS("2. Spelers"),
  EXPORT("3. Logo & Export"),
}

@OptIn(ExperimentalLayoutApi::class)
@Composable
fun SettingsScreen(
  uiState: TournamentUiState,
  onUpdateSettings: ((TournamentSettings) -> TournamentSettings) -> Unit,
  onSetTargetPlayerCount: (Int) -> Unit,
  onAddPlayer: (String, Int) -> Unit,
  onRemovePlayer: (String) -> Unit,
  onReactivatePlayer: (String) -> Unit,
  onUpdatePlayerName: (String, String) -> Unit,
  onUpdatePlayerLevel: (String, Int) -> Unit,
  onSearchQueryChange: (String) -> Unit,
  onImportFileClick: (replaceExisting: Boolean) -> Unit,
  onImportPastedText: (String, Boolean) -> Unit,
  onPickLogoClick: () -> Unit,
  onResetLogoClick: () -> Unit,
  onGenerateSchedule: () -> Unit,
  onSaveTournament: () -> Unit,
  onResumeTournament: () -> Unit,
  onExportSnapshot: () -> Unit,
  onImportSnapshot: () -> Unit,
  onExportCsv: () -> Unit,
  onExportAudit: () -> Unit,
  onExportLaptopHtml: () -> Unit,
  onShareWebHtml: () -> Unit,
  onCopyText: () -> Unit,
) {
  val settings = uiState.settings
  val focusManager = LocalFocusManager.current
  val activePlayers = remember(uiState.players) { uiState.players.filter { !it.isWithdrawn } }
  val filteredPlayers =
    remember(uiState.players, uiState.playerSearchQuery) {
      val q = uiState.playerSearchQuery.trim().lowercase()
      val base =
        if (q.isEmpty()) uiState.players
        else {
          uiState.players.filter {
            it.name.lowercase().contains(q) || "niveau ${it.level}".contains(q) || it.level.toString() == q
          }
        }
      base.sortedBy { it.isWithdrawn }
    }

  var activeFilter by remember { mutableStateOf(SettingsSectionFilter.ALL) }
  var showTeamSizeHelp by remember { mutableStateOf(false) }
  var showUnevenHelp by remember { mutableStateOf(false) }
  var showImportPanel by remember { mutableStateOf(false) }
  var showPasteCsvPanel by remember { mutableStateOf(false) }

  var newPlayerName by remember { mutableStateOf("") }
  var newPlayerLevel by remember { mutableIntStateOf(3) }
  var replaceOnImport by remember { mutableStateOf(true) }
  var pastedCsvText by remember { mutableStateOf("") }

  var totalTimeText by remember(settings.totalTournamentMinutes) {
    mutableStateOf(settings.totalTournamentMinutes.toString())
  }
  var transitionTimeText by remember(settings.totalTransitionMinutes) {
    mutableStateOf(settings.totalTransitionMinutes.toString())
  }

  val previewRounds = uiState.matches.maxOfOrNull { it.roundNumber } ?: settings.countingRounds
  val matchDuration = settings.effectiveMatchDurationMinutes(previewRounds)
  val transPerRound = settings.effectiveTransitionPerRoundMinutes(previewRounds)
  val activeSlotsPerRound = settings.fieldCount * settings.teamSize * 2
  val hasError = uiState.schedulerError != null
  val hasWarning = uiState.validationErrors.isNotEmpty()

  val submitNewPlayer = {
    if (newPlayerName.isNotBlank()) {
      onAddPlayer(newPlayerName, newPlayerLevel)
      newPlayerName = ""
    } else {
      onAddPlayer("", newPlayerLevel)
    }
  }

  fun LazyListScope.bannersItems() {
    if (uiState.schedulerError != null) {
      item {
        StatusBanner(
          title = "Kan schema niet genereren",
          message = uiState.schedulerError,
          severity = ValidationSeverity.ERROR,
        )
      }
    } else if (uiState.validationErrors.isNotEmpty()) {
      item {
        StatusBanner(
          title = "Aandachtspunt bij instellingen",
          message = uiState.validationErrors.joinToString("\n• ", prefix = "• "),
          severity = ValidationSeverity.WARNING,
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
  }

  fun LazyListScope.setupItems() {
    // 1. Basisinstellingen & Tijdschema (meest gebruikte parameters bovenaan)
    item {
      CiosSectionCard(
        title = "Basisinstellingen & Tijd",
        subtitle = "Stel aantallen, velden en rondes in — direct live berekend",
        icon = Icons.Default.Settings,
        headerAction = {
          Surface(
            shape = RoundedCornerShape(10.dp),
            color = if (showTeamSizeHelp) CiosCyan else CiosIceBlue,
            modifier =
              Modifier
                .clip(RoundedCornerShape(10.dp))
                .clickable { showTeamSizeHelp = !showTeamSizeHelp },
          ) {
            Row(
              modifier = Modifier.padding(horizontal = 10.dp, vertical = 6.dp),
              verticalAlignment = Alignment.CenterVertically,
              horizontalArrangement = Arrangement.spacedBy(4.dp),
            ) {
              Icon(
                imageVector = Icons.Default.Info,
                contentDescription = "Uitleg teamgrootte",
                tint = if (showTeamSizeHelp) Color.White else CiosCyanDark,
                modifier = Modifier.size(16.dp),
              )
              Text(
                text = if (showTeamSizeHelp) "Verberg uitleg" else "Uitleg",
                style = MaterialTheme.typography.labelMedium,
                color = if (showTeamSizeHelp) Color.White else CiosCyanDark,
                fontWeight = FontWeight.Bold,
              )
            }
          }
        },
      ) {
        AnimatedVisibility(visible = showTeamSizeHelp) {
          InfoHighlightBox(
            text =
              "Teamgrootte betekent het aantal spelers dat daadwerkelijk tegelijk speelt. Teamgrootte 6 betekent dus een actieve wedstrijdbezetting van 6 tegen 6. Wisselspelers komen boven op de teamgrootte. Bij teamgrootte 6 en maximaal 1 wissel kan een team dus uit 7 spelers bestaan: 6 actieve spelers en 1 wisselspeler.",
          )
        }

        // 2x2 compacte tegels voor directe invoer
        Row(
          modifier = Modifier.fillMaxWidth(),
          horizontalArrangement = Arrangement.spacedBy(10.dp),
        ) {
          CompactStepperTile(
            label = "Aantal spelers",
            value = activePlayers.size,
            minValue = 0,
            maxValue = 120,
            onValueChange = onSetTargetPlayerCount,
            helperText = "Past lijst aan",
            commitOnEachKeystroke = false,
            testTagPrefix = "player_count",
            modifier = Modifier.weight(1f),
          )
          CompactStepperTile(
            label = "Teamgrootte",
            value = settings.teamSize,
            minValue = 1,
            maxValue = 22,
            onValueChange = { valNext -> onUpdateSettings { it.copy(teamSize = valNext) } },
            helperText = "${settings.teamSize} tegen ${settings.teamSize} actief",
            testTagPrefix = "team_size",
            modifier = Modifier.weight(1f),
          )
        }

        Row(
          modifier = Modifier.fillMaxWidth(),
          horizontalArrangement = Arrangement.spacedBy(10.dp),
        ) {
          CompactStepperTile(
            label = "Aantal velden",
            value = settings.fieldCount,
            minValue = 1,
            maxValue = 20,
            onValueChange = { valNext -> onUpdateSettings { it.copy(fieldCount = valNext) } },
            helperText = "Max $activeSlotsPerRound actief",
            testTagPrefix = "field_count",
            modifier = Modifier.weight(1f),
          )
          CompactStepperTile(
            label = "Meetellende rondes",
            value = settings.countingRounds,
            minValue = 1,
            maxValue = 30,
            onValueChange = { valNext -> onUpdateSettings { it.copy(countingRounds = valNext) } },
            helperText = "Telt voor stand",
            testTagPrefix = "counting_rounds",
            modifier = Modifier.weight(1f),
          )
        }

        // Compacte rij voor tijdsinstellingen
        BoxWithConstraints(modifier = Modifier.fillMaxWidth()) {
          val singleTimeRow = maxWidth >= 460.dp
          if (singleTimeRow) {
            Row(
              modifier = Modifier.fillMaxWidth(),
              horizontalArrangement = Arrangement.spacedBy(10.dp),
            ) {
              OutlinedTextField(
                value = totalTimeText,
                onValueChange = { raw ->
                  val digits = raw.filter(Char::isDigit).take(4)
                  totalTimeText = digits
                  digits.toIntOrNull()?.let { mins ->
                    onUpdateSettings { it.copy(totalTournamentMinutes = mins) }
                  }
                },
                label = { Text("Totale tijd (min)") },
                singleLine = true,
                keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Number),
                shape = RoundedCornerShape(12.dp),
                modifier = Modifier.weight(1f).testTag("total_minutes_input"),
              )
              OutlinedTextField(
                value = transitionTimeText,
                onValueChange = { raw ->
                  val digits = raw.filter(Char::isDigit).take(4)
                  transitionTimeText = digits
                  digits.toIntOrNull()?.let { mins ->
                    onUpdateSettings { it.copy(totalTransitionMinutes = mins) }
                  }
                },
                label = { Text("Wisseltijd (min)") },
                singleLine = true,
                keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Number),
                shape = RoundedCornerShape(12.dp),
                modifier = Modifier.weight(1f).testTag("transition_minutes_input"),
              )
              OutlinedTextField(
                value = settings.firstRoundStartTime,
                onValueChange = { v -> onUpdateSettings { it.copy(firstRoundStartTime = v) } },
                label = { Text("Starttijd (UU:MM)") },
                placeholder = { Text("09:30") },
                singleLine = true,
                shape = RoundedCornerShape(12.dp),
                modifier = Modifier.weight(1f).testTag("start_time_input"),
              )
            }
          } else {
            Column(verticalArrangement = Arrangement.spacedBy(10.dp)) {
              Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.spacedBy(10.dp),
              ) {
                OutlinedTextField(
                  value = totalTimeText,
                  onValueChange = { raw ->
                    val digits = raw.filter(Char::isDigit).take(4)
                    totalTimeText = digits
                    digits.toIntOrNull()?.let { mins ->
                      onUpdateSettings { it.copy(totalTournamentMinutes = mins) }
                    }
                  },
                  label = { Text("Totale tijd (min)") },
                  singleLine = true,
                  keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Number),
                  shape = RoundedCornerShape(12.dp),
                  modifier = Modifier.weight(1f).testTag("total_minutes_input"),
                )
                OutlinedTextField(
                  value = transitionTimeText,
                  onValueChange = { raw ->
                    val digits = raw.filter(Char::isDigit).take(4)
                    transitionTimeText = digits
                    digits.toIntOrNull()?.let { mins ->
                      onUpdateSettings { it.copy(totalTransitionMinutes = mins) }
                    }
                  },
                  label = { Text("Wisseltijd (min)") },
                  singleLine = true,
                  keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Number),
                  shape = RoundedCornerShape(12.dp),
                  modifier = Modifier.weight(1f).testTag("transition_minutes_input"),
                )
              }
              OutlinedTextField(
                value = settings.firstRoundStartTime,
                onValueChange = { v -> onUpdateSettings { it.copy(firstRoundStartTime = v) } },
                label = { Text("Optionele starttijd eerste ronde (UU:MM, bijv. 09:30)") },
                placeholder = { Text("09:30") },
                singleLine = true,
                shape = RoundedCornerShape(12.dp),
                modifier = Modifier.fillMaxWidth().testTag("start_time_input"),
              )
            }
          }
        }

        Surface(
          shape = RoundedCornerShape(12.dp),
          color = CiosIceBlue,
          border = BorderStroke(1.dp, CiosCyan.copy(alpha = 0.28f)),
        ) {
          Row(
            modifier = Modifier.fillMaxWidth().padding(horizontal = 12.dp, vertical = 10.dp),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.spacedBy(8.dp),
          ) {
            Icon(
              imageVector = Icons.Default.Schedule,
              contentDescription = null,
              tint = CiosCyanDark,
              modifier = Modifier.size(18.dp),
            )
            Text(
              text =
                "Speelduur: $matchDuration min/ronde • Doordraaitijd: $transPerRound min • Min. ${settings.teamSize * 2} spelers per wedstrijd",
              style = MaterialTheme.typography.bodySmall,
              color = CiosCyanDark,
              fontWeight = FontWeight.Bold,
            )
          }
        }
      }
    }

    // 2. Ongelijke aantallen (compacte keuzekaarten + optionele verdieping)
    item {
      CiosSectionCard(
        title = "Ongelijke aantallen afhandelen",
        subtitle = "Kies wat er gebeurt als het spelersaantal niet exact past",
        icon = Icons.Default.SwapHoriz,
        headerAction = {
          Surface(
            shape = RoundedCornerShape(10.dp),
            color = if (showUnevenHelp) CiosCyan else CiosIceBlue,
            modifier =
              Modifier
                .clip(RoundedCornerShape(10.dp))
                .clickable { showUnevenHelp = !showUnevenHelp },
          ) {
            Row(
              modifier = Modifier.padding(horizontal = 10.dp, vertical = 6.dp),
              verticalAlignment = Alignment.CenterVertically,
              horizontalArrangement = Arrangement.spacedBy(4.dp),
            ) {
              Icon(
                imageVector = Icons.Default.Info,
                contentDescription = "Uitleg ongelijke aantallen",
                tint = if (showUnevenHelp) Color.White else CiosCyanDark,
                modifier = Modifier.size(16.dp),
              )
              Text(
                text = if (showUnevenHelp) "Minder info" else "Details",
                style = MaterialTheme.typography.labelMedium,
                color = if (showUnevenHelp) Color.White else CiosCyanDark,
                fontWeight = FontWeight.Bold,
              )
            }
          }
        },
      ) {
        BoxWithConstraints(modifier = Modifier.fillMaxWidth()) {
          val sideBySide = maxWidth >= 480.dp
          if (sideBySide) {
            Row(
              modifier = Modifier.fillMaxWidth(),
              horizontalArrangement = Arrangement.spacedBy(10.dp),
            ) {
              CompactModeChoiceChip(
                selected = settings.unevenMode == UnevenHandlingMode.EXTRA_ROUND,
                title = "Optie 1: Extra ronde",
                shortHint = "Max 1 extra wedstrijd • 0 wissels",
                onClick = {
                  onUpdateSettings {
                    it.copy(
                      unevenMode = UnevenHandlingMode.EXTRA_ROUND,
                      maxSubstitutesPerTeam = 0,
                      maxExtraMatchesPerPlayer = 1,
                    )
                  }
                },
                testTag = "mode_extra_round",
                modifier = Modifier.weight(1f),
              )
              CompactModeChoiceChip(
                selected = settings.unevenMode == UnevenHandlingMode.SUBSTITUTES,
                title = "Optie 2: Wissels in team",
                shortHint = "Wissels boven op teamgrootte",
                onClick = {
                  onUpdateSettings {
                    it.copy(
                      unevenMode = UnevenHandlingMode.SUBSTITUTES,
                      maxExtraMatchesPerPlayer = 0,
                      maxSubstitutesPerTeam = if (it.maxSubstitutesPerTeam == 0) 1 else it.maxSubstitutesPerTeam,
                    )
                  }
                },
                testTag = "mode_substitutes",
                modifier = Modifier.weight(1f),
              )
            }
          } else {
            Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
              CompactModeChoiceChip(
                selected = settings.unevenMode == UnevenHandlingMode.EXTRA_ROUND,
                title = "Optie 1: Extra ronde voor geselecteerde spelers",
                shortHint = "Max 1 extra wedstrijd • Wissels automatisch op 0",
                onClick = {
                  onUpdateSettings {
                    it.copy(
                      unevenMode = UnevenHandlingMode.EXTRA_ROUND,
                      maxSubstitutesPerTeam = 0,
                      maxExtraMatchesPerPlayer = 1,
                    )
                  }
                },
                testTag = "mode_extra_round",
                modifier = Modifier.fillMaxWidth(),
              )
              CompactModeChoiceChip(
                selected = settings.unevenMode == UnevenHandlingMode.SUBSTITUTES,
                title = "Optie 2: Wissels binnen teams",
                shortHint = "Wissels boven op teamgrootte • Geen extra wedstrijden",
                onClick = {
                  onUpdateSettings {
                    it.copy(
                      unevenMode = UnevenHandlingMode.SUBSTITUTES,
                      maxExtraMatchesPerPlayer = 0,
                      maxSubstitutesPerTeam = if (it.maxSubstitutesPerTeam == 0) 1 else it.maxSubstitutesPerTeam,
                    )
                  }
                },
                testTag = "mode_substitutes",
                modifier = Modifier.fillMaxWidth(),
              )
            }
          }
        }

        AnimatedVisibility(visible = showUnevenHelp) {
          InfoHighlightBox(
            text =
              if (settings.unevenMode == UnevenHandlingMode.EXTRA_ROUND) {
                "Bij Optie 1 kunnen sommige spelers maximaal 1 extra wedstrijd spelen. Deze telt niet mee voor spelers die hem als extra spelen, maar wel voor spelers die nog een reguliere wedstrijd moesten. Wisselspelers staan uit (0)."
              } else {
                "Bij Optie 2 bepaalt teamgrootte het actieve aantal (${settings.teamSize} tegen ${settings.teamSize}). Wissels komen boven op de teamgrootte, worden alleen toegevoegd als het nodig is en krijgen dezelfde punten als hun team."
              },
          )
        }

        // Alleen de actieve optie-instellingen tonen
        Surface(
          shape = RoundedCornerShape(12.dp),
          color = CiosIceBlue.copy(alpha = 0.6f),
          border = BorderStroke(1.dp, CiosCyan.copy(alpha = 0.25f)),
          modifier = Modifier.fillMaxWidth(),
        ) {
          Column(
            modifier = Modifier.padding(12.dp),
            verticalArrangement = Arrangement.spacedBy(10.dp),
          ) {
            if (settings.unevenMode == UnevenHandlingMode.EXTRA_ROUND) {
              IntStepperField(
                label = "Maximaal extra wedstrijden per speler",
                value = settings.maxExtraMatchesPerPlayer.coerceIn(0, 1),
                minValue = 0,
                maxValue = 1,
                onValueChange = { v ->
                  onUpdateSettings { it.copy(maxExtraMatchesPerPlayer = v.coerceIn(0, 1)) }
                },
                helperText = "Bovengrens is 1 extra wedstrijd. Wissels staan automatisch op 0.",
                testTagPrefix = "max_extra_matches",
              )
            } else {
              IntStepperField(
                label = "Maximaal aantal wissels per team",
                value = settings.maxSubstitutesPerTeam,
                minValue = 0,
                maxValue = 10,
                onValueChange = { v ->
                  onUpdateSettings { it.copy(maxSubstitutesPerTeam = v.coerceAtLeast(0)) }
                },
                helperText =
                  "${settings.teamSize} actief + max ${settings.maxSubstitutesPerTeam} wissel(s) = max ${settings.teamSize + settings.maxSubstitutesPerTeam} spelers/team",
                testTagPrefix = "max_subs",
              )

              Row(
                modifier =
                  Modifier
                    .fillMaxWidth()
                    .clip(RoundedCornerShape(10.dp))
                    .background(CiosSurface)
                    .clickable {
                      onUpdateSettings {
                        it.copy(allowSafetyNetSubstitute = !it.allowSafetyNetSubstitute)
                      }
                    }
                    .padding(horizontal = 12.dp, vertical = 8.dp),
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.SpaceBetween,
              ) {
                Column(modifier = Modifier.weight(1f).padding(end = 8.dp)) {
                  Text(
                    text = "Extra wissel mogelijk als vangnet",
                    style = MaterialTheme.typography.bodyMedium,
                    color = CiosTextPrimary,
                    fontWeight = FontWeight.SemiBold,
                  )
                  Text(
                    text = "Alleen als indeling anders niet passend te maken is.",
                    style = MaterialTheme.typography.bodySmall,
                    color = CiosTextSecondary,
                  )
                }
                Switch(
                  checked = settings.allowSafetyNetSubstitute,
                  onCheckedChange = { checked ->
                    onUpdateSettings { it.copy(allowSafetyNetSubstitute = checked) }
                  },
                  modifier = Modifier.testTag("safety_net_switch"),
                )
              }
            }
          }
        }
      }
    }
  }

  fun LazyListScope.playerItems() {
    // 3. Spelersbeheer & Snelle invoer
    item {
      CiosSectionCard(
        title = "Spelersbeheer (${activePlayers.size} actief)",
        subtitle = "Niveau 1 is het laagst en niveau 5 het hoogst — balanceert teams automatisch",
        icon = Icons.Default.Group,
        headerAction = {
          Row(horizontalArrangement = Arrangement.spacedBy(2.dp), verticalAlignment = Alignment.CenterVertically) {
            TextButton(
              onClick = { onSetTargetPlayerCount(14) },
              modifier = Modifier.testTag("quick_seed_14_button"),
            ) {
              Text("Snel 14")
            }
            if (uiState.players.isNotEmpty()) {
              IconButton(
                onClick = { onSetTargetPlayerCount(0) },
                modifier = Modifier.testTag("clear_players_button"),
              ) {
                Icon(
                  imageVector = Icons.Default.DeleteSweep,
                  contentDescription = "Spelerslijst leegmaken",
                  tint = CiosError,
                  modifier = Modifier.size(20.dp),
                )
              }
            }
          }
        },
      ) {
        if (uiState.matches.isNotEmpty()) {
          InfoHighlightBox(
            text =
              "Toernooi actief: als je nu een speler toevoegt of uitschrijft, worden alleen de nog te spelen rondes aangepast. Gespeelde uitslagen en standen blijven behouden.",
          )
        }
        // Snelle één-regel speler toevoegen met Enter/Gereed ondersteuning
        Column(
          modifier =
            Modifier
              .fillMaxWidth()
              .background(CiosSurfaceVariant, RoundedCornerShape(14.dp))
              .padding(10.dp),
          verticalArrangement = Arrangement.spacedBy(8.dp),
        ) {
          Row(
            modifier = Modifier.fillMaxWidth(),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.spacedBy(8.dp),
          ) {
            OutlinedTextField(
              value = newPlayerName,
              onValueChange = { newPlayerName = it },
              label = { Text("Nieuwe speler (typ naam + Enter)") },
              singleLine = true,
              keyboardOptions = KeyboardOptions(imeAction = ImeAction.Done),
              keyboardActions = KeyboardActions(onDone = { submitNewPlayer() }),
              shape = RoundedCornerShape(12.dp),
              modifier = Modifier.weight(1f).testTag("new_player_name_input"),
            )
            Button(
              onClick = submitNewPlayer,
              colors = ButtonDefaults.buttonColors(containerColor = CiosCyan),
              shape = RoundedCornerShape(12.dp),
              contentPadding = PaddingValues(horizontal = 14.dp, vertical = 14.dp),
              modifier = Modifier.height(52.dp).testTag("add_player_button"),
            ) {
              Icon(Icons.Default.Add, contentDescription = "Speler toevoegen", modifier = Modifier.size(20.dp))
              Spacer(Modifier.width(4.dp))
              Text("Voeg toe")
            }
          }

          Row(
            modifier = Modifier.fillMaxWidth(),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.SpaceBetween,
          ) {
            Text(
              text = "Startniveau:",
              style = MaterialTheme.typography.labelMedium,
              color = CiosTextSecondary,
              fontWeight = FontWeight.SemiBold,
            )
            LevelSelectorChips(
              selectedLevel = newPlayerLevel,
              onSelect = { newPlayerLevel = it },
              tagPrefix = "new_player_level",
            )
          }
        }

        // Compacte zoekbalk + uitklapbare CSV/Excel importknoppen
        Row(
          modifier = Modifier.fillMaxWidth(),
          verticalAlignment = Alignment.CenterVertically,
          horizontalArrangement = Arrangement.spacedBy(8.dp),
        ) {
          OutlinedTextField(
            value = uiState.playerSearchQuery,
            onValueChange = onSearchQueryChange,
            label = { Text("Zoek speler of niveau") },
            leadingIcon = { Icon(Icons.Default.Search, contentDescription = null) },
            trailingIcon = {
              if (uiState.playerSearchQuery.isNotEmpty()) {
                IconButton(onClick = { onSearchQueryChange("") }) {
                  Icon(Icons.Default.Clear, contentDescription = "Zoekopdracht wissen")
                }
              }
            },
            singleLine = true,
            shape = RoundedCornerShape(12.dp),
            modifier = Modifier.weight(1f).testTag("player_search_input"),
          )
          OutlinedButton(
            onClick = { showImportPanel = !showImportPanel },
            shape = RoundedCornerShape(12.dp),
            contentPadding = PaddingValues(horizontal = 12.dp, vertical = 14.dp),
            modifier = Modifier.height(52.dp).testTag("toggle_import_panel_button"),
          ) {
            Icon(Icons.Default.FileUpload, contentDescription = null, modifier = Modifier.size(18.dp))
            Spacer(Modifier.width(6.dp))
            Text("CSV / Excel")
          }
        }

        AnimatedVisibility(visible = showImportPanel) {
          Column(
            modifier =
              Modifier
                .fillMaxWidth()
                .background(CiosIceBlue.copy(alpha = 0.65f), RoundedCornerShape(14.dp))
                .padding(12.dp),
            verticalArrangement = Arrangement.spacedBy(8.dp),
          ) {
            Text(
              text = "Importeren uit CSV of Excel (.csv, .xlsx)",
              style = MaterialTheme.typography.labelLarge,
              color = CiosTextPrimary,
              fontWeight = FontWeight.Bold,
            )
            Text(
              text = "Kolom 1 = naam, optioneel kolom 2 = niveau (1–5). Na import direct per speler aanpasbaar.",
              style = MaterialTheme.typography.bodySmall,
              color = CiosTextSecondary,
            )
            Row(
              verticalAlignment = Alignment.CenterVertically,
              modifier = Modifier.clickable { replaceOnImport = !replaceOnImport },
            ) {
              Checkbox(
                checked = replaceOnImport,
                onCheckedChange = { replaceOnImport = it },
                modifier = Modifier.testTag("replace_on_import_checkbox"),
              )
              Text(
                text = "Bestaande spelerslijst vervangen bij import",
                style = MaterialTheme.typography.bodySmall,
                color = CiosTextPrimary,
              )
            }
            FlowRow(
              horizontalArrangement = Arrangement.spacedBy(8.dp),
              verticalArrangement = Arrangement.spacedBy(8.dp),
            ) {
              Button(
                onClick = { onImportFileClick(replaceOnImport) },
                colors = ButtonDefaults.buttonColors(containerColor = CiosCyanDark),
                shape = RoundedCornerShape(10.dp),
                modifier = Modifier.testTag("import_csv_excel_button"),
              ) {
                Icon(Icons.Default.FileUpload, contentDescription = null, modifier = Modifier.size(18.dp))
                Spacer(Modifier.width(6.dp))
                Text("Bestand kiezen (.csv / .xlsx)")
              }
              OutlinedButton(
                onClick = { showPasteCsvPanel = !showPasteCsvPanel },
                shape = RoundedCornerShape(10.dp),
                modifier = Modifier.testTag("toggle_paste_csv_button"),
              ) {
                Text(if (showPasteCsvPanel) "Plakvak sluiten" else "Namen / CSV plakken")
              }
            }

            AnimatedVisibility(visible = showPasteCsvPanel) {
              Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                OutlinedTextField(
                  value = pastedCsvText,
                  onValueChange = { pastedCsvText = it },
                  label = { Text("Plak namen of CSV (bijv. Lisa;4)") },
                  minLines = 3,
                  maxLines = 6,
                  shape = RoundedCornerShape(12.dp),
                  modifier = Modifier.fillMaxWidth().testTag("paste_csv_input"),
                )
                Button(
                  onClick = {
                    onImportPastedText(pastedCsvText, replaceOnImport)
                    pastedCsvText = ""
                    showPasteCsvPanel = false
                  },
                  colors = ButtonDefaults.buttonColors(containerColor = CiosCyan),
                  shape = RoundedCornerShape(10.dp),
                  modifier = Modifier.testTag("confirm_paste_csv_button"),
                ) {
                  Text("Geplakte spelers importeren")
                }
              }
            }
          }
        }

        if (uiState.players.isEmpty()) {
          Box(
            modifier =
              Modifier
                .fillMaxWidth()
                .background(CiosSurfaceVariant, RoundedCornerShape(12.dp))
                .padding(16.dp),
            contentAlignment = Alignment.Center,
          ) {
            Text(
              text = "Nog geen spelers toegevoegd. Typ hierboven een naam, importeer CSV/Excel of tik op 'Snel 14'.",
              style = MaterialTheme.typography.bodyMedium,
              color = CiosTextSecondary,
            )
          }
        } else if (filteredPlayers.isEmpty()) {
          Text(
            text = "Geen spelers gevonden voor '${uiState.playerSearchQuery}'.",
            style = MaterialTheme.typography.bodyMedium,
            color = CiosTextSecondary,
          )
        }
      }
    }

    itemsIndexed(filteredPlayers, key = { _, p -> p.id }) { idx, player ->
      PlayerManageRow(
        index = idx + 1,
        player = player,
        hasActiveSchedule = uiState.matches.isNotEmpty(),
        onUpdateName = { newName -> onUpdatePlayerName(player.id, newName) },
        onUpdateLevel = { newLevel -> onUpdatePlayerLevel(player.id, newLevel) },
        onRemove = { onRemovePlayer(player.id) },
        onReactivate = { onReactivatePlayer(player.id) },
      )
    }
  }

  fun LazyListScope.identityAndExportItems() {
    // 4. Toernooi-identiteit & Configureerbaar CIOS-logo
    item {
      CiosSectionCard(
        title = "Toernooi-identiteit & CIOS-logo",
        subtitle = "Standaard met het officiële CIOS Zuidwest-Nederland logo; optioneel aanpasbaar",
        icon = Icons.Default.Badge,
      ) {
        BoxWithConstraints(modifier = Modifier.fillMaxWidth()) {
          val sideBySideInputs = maxWidth >= 480.dp
          if (sideBySideInputs) {
            Row(
              modifier = Modifier.fillMaxWidth(),
              horizontalArrangement = Arrangement.spacedBy(10.dp),
            ) {
              OutlinedTextField(
                value = settings.tournamentTitle,
                onValueChange = { v -> onUpdateSettings { it.copy(tournamentTitle = v) } },
                label = { Text("Toernooinaam") },
                singleLine = true,
                shape = RoundedCornerShape(12.dp),
                modifier = Modifier.weight(1f).testTag("tournament_title_input"),
              )
              OutlinedTextField(
                value = settings.organizationName,
                onValueChange = { v -> onUpdateSettings { it.copy(organizationName = v) } },
                label = { Text("Organisatienaam") },
                singleLine = true,
                shape = RoundedCornerShape(12.dp),
                modifier = Modifier.weight(1f).testTag("organization_name_input"),
              )
            }
          } else {
            Column(verticalArrangement = Arrangement.spacedBy(10.dp)) {
              OutlinedTextField(
                value = settings.tournamentTitle,
                onValueChange = { v -> onUpdateSettings { it.copy(tournamentTitle = v) } },
                label = { Text("Toernooinaam") },
                singleLine = true,
                shape = RoundedCornerShape(12.dp),
                modifier = Modifier.fillMaxWidth().testTag("tournament_title_input"),
              )
              OutlinedTextField(
                value = settings.organizationName,
                onValueChange = { v -> onUpdateSettings { it.copy(organizationName = v) } },
                label = { Text("Organisatienaam (standaard CIOS Zuidwest-Nederland)") },
                singleLine = true,
                shape = RoundedCornerShape(12.dp),
                modifier = Modifier.fillMaxWidth().testTag("organization_name_input"),
              )
            }
          }
        }
        FlowRow(
          horizontalArrangement = Arrangement.spacedBy(8.dp),
          verticalArrangement = Arrangement.spacedBy(8.dp),
        ) {
          OutlinedButton(
            onClick = onPickLogoClick,
            shape = RoundedCornerShape(10.dp),
            modifier = Modifier.testTag("pick_custom_logo_button"),
          ) {
            Icon(Icons.Default.Image, contentDescription = null, modifier = Modifier.size(18.dp))
            Spacer(Modifier.width(6.dp))
            Text(if (uiState.customLogoPath != null) "Ander logo kiezen" else "Eigen logo uploaden")
          }
          if (uiState.customLogoPath != null) {
            TextButton(
              onClick = onResetLogoClick,
              modifier = Modifier.testTag("reset_logo_button"),
            ) {
              Text("Officieel CIOS-logo herstellen")
            }
          }
        }
      }
    }

    // 5. Opslag, Delen & Webversie
    item {
      CiosSectionCard(
        title = "Opslag, Delen & Webversie",
        subtitle = "Bewaar lokaal, deel momentopnames of open de webversie in elke browser",
        icon = Icons.Default.Save,
      ) {
        FlowRow(
          horizontalArrangement = Arrangement.spacedBy(8.dp),
          verticalArrangement = Arrangement.spacedBy(8.dp),
          modifier = Modifier.fillMaxWidth(),
        ) {
          OutlinedButton(
            onClick = onSaveTournament,
            shape = RoundedCornerShape(10.dp),
            modifier = Modifier.testTag("save_tournament_button"),
          ) {
            Icon(Icons.Default.Save, contentDescription = null, modifier = Modifier.size(18.dp))
            Spacer(Modifier.width(6.dp))
            Text("Opslaan")
          }

          OutlinedButton(
            onClick = onResumeTournament,
            enabled = uiState.hasSavedSnapshot,
            shape = RoundedCornerShape(10.dp),
            modifier = Modifier.testTag("resume_tournament_button"),
          ) {
            Icon(Icons.Default.Restore, contentDescription = null, modifier = Modifier.size(18.dp))
            Spacer(Modifier.width(6.dp))
            Text("Hervatten")
          }

          OutlinedButton(
            onClick = onExportSnapshot,
            shape = RoundedCornerShape(10.dp),
            modifier = Modifier.testTag("export_snapshot_button"),
          ) {
            Icon(Icons.Default.Download, contentDescription = null, modifier = Modifier.size(18.dp))
            Spacer(Modifier.width(6.dp))
            Text("Momentopname (.json)")
          }

          OutlinedButton(
            onClick = onImportSnapshot,
            shape = RoundedCornerShape(10.dp),
            modifier = Modifier.testTag("import_snapshot_button"),
          ) {
            Icon(Icons.Default.FileUpload, contentDescription = null, modifier = Modifier.size(18.dp))
            Spacer(Modifier.width(6.dp))
            Text("Momentopname hervatten")
          }

          OutlinedButton(
            onClick = onExportCsv,
            shape = RoundedCornerShape(10.dp),
            modifier = Modifier.testTag("export_csv_button"),
          ) {
            Icon(Icons.Default.Download, contentDescription = null, modifier = Modifier.size(18.dp))
            Spacer(Modifier.width(6.dp))
            Text("CSV-export")
          }

          OutlinedButton(
            onClick = onExportAudit,
            shape = RoundedCornerShape(10.dp),
            modifier = Modifier.testTag("export_audit_button"),
          ) {
            Icon(Icons.Default.Download, contentDescription = null, modifier = Modifier.size(18.dp))
            Spacer(Modifier.width(6.dp))
            Text("Controle exporteren")
          }

          OutlinedButton(
            onClick = onCopyText,
            shape = RoundedCornerShape(10.dp),
            modifier = Modifier.testTag("copy_text_button"),
          ) {
            Icon(Icons.Default.ContentCopy, contentDescription = null, modifier = Modifier.size(18.dp))
            Spacer(Modifier.width(6.dp))
            Text("Tekst kopiëren")
          }

          Button(
            onClick = onExportLaptopHtml,
            colors = ButtonDefaults.buttonColors(containerColor = CiosCyanDark),
            shape = RoundedCornerShape(10.dp),
            modifier = Modifier.testTag("export_laptop_html_button"),
          ) {
            Icon(Icons.Default.LaptopMac, contentDescription = null, modifier = Modifier.size(18.dp))
            Spacer(Modifier.width(6.dp))
            Text("Webversie opslaan (.html)")
          }

          OutlinedButton(
            onClick = onShareWebHtml,
            shape = RoundedCornerShape(10.dp),
            modifier = Modifier.testTag("share_web_html_button"),
          ) {
            Icon(Icons.Default.Share, contentDescription = null, modifier = Modifier.size(18.dp))
            Spacer(Modifier.width(6.dp))
            Text("Webversie delen")
          }
        }
      }
    }
  }

  Column(modifier = Modifier.fillMaxSize()) {
    BoxWithConstraints(
      modifier = Modifier.weight(1f).fillMaxWidth(),
      contentAlignment = Alignment.TopCenter,
    ) {
      val isLaptopWide = maxWidth >= 920.dp
      Column(
        modifier = Modifier.widthIn(max = 1360.dp).fillMaxSize(),
      ) {
        // Live compact samenvattingsstrip + (op smalle schermen) snelle sectie-tabs
        Surface(
          color = CiosSurface,
          border = BorderStroke(1.dp, CiosBorder),
          modifier = Modifier.fillMaxWidth().padding(horizontal = 16.dp, vertical = 10.dp),
          shape = RoundedCornerShape(16.dp),
        ) {
          Column(
            modifier = Modifier.padding(horizontal = 12.dp, vertical = 10.dp),
            verticalArrangement = Arrangement.spacedBy(8.dp),
          ) {
            FlowRow(
              horizontalArrangement = Arrangement.spacedBy(6.dp),
              verticalArrangement = Arrangement.spacedBy(6.dp),
              modifier = Modifier.fillMaxWidth(),
            ) {
              QuickStatBadge("${activePlayers.size} actief", CiosIceBlue, CiosCyanDark)
              QuickStatBadge("${settings.teamSize} tegen ${settings.teamSize}", CiosSurfaceVariant, CiosTextPrimary)
              QuickStatBadge("${settings.fieldCount} veld(en)", CiosSurfaceVariant, CiosTextPrimary)
              QuickStatBadge("$matchDuration min/ronde", CiosSurfaceVariant, CiosTextPrimary)
              QuickStatBadge(
                text =
                  if (settings.unevenMode == UnevenHandlingMode.EXTRA_ROUND) {
                    "Extra ronde"
                  } else {
                    "Max ${settings.maxSubstitutesPerTeam} wissel(s)"
                  },
                bg = CiosSurfaceVariant,
                fg = CiosTextPrimary,
              )
              Surface(
                shape = RoundedCornerShape(8.dp),
                color =
                  when {
                    hasError -> CiosErrorContainer
                    hasWarning -> CiosWarningContainer
                    else -> CiosSuccessContainer
                  },
              ) {
                Row(
                  modifier = Modifier.padding(horizontal = 8.dp, vertical = 4.dp),
                  verticalAlignment = Alignment.CenterVertically,
                  horizontalArrangement = Arrangement.spacedBy(4.dp),
                ) {
                  Icon(
                    imageVector = if (hasError || hasWarning) Icons.Default.Warning else Icons.Default.CheckCircle,
                    contentDescription = null,
                    tint =
                      when {
                        hasError -> CiosError
                        hasWarning -> CiosWarning
                        else -> CiosSuccess
                      },
                    modifier = Modifier.size(14.dp),
                  )
                  Text(
                    text =
                      when {
                        hasError -> "Fout"
                        hasWarning -> "${uiState.validationErrors.size} aandachtspunt"
                        else -> "Klaar"
                      },
                    style = MaterialTheme.typography.labelSmall,
                    color =
                      when {
                        hasError -> CiosError
                        hasWarning -> CiosWarning
                        else -> CiosSuccess
                      },
                    fontWeight = FontWeight.Bold,
                  )
                }
              }
            }

            if (!isLaptopWide) {
              FlowRow(
                horizontalArrangement = Arrangement.spacedBy(6.dp),
                verticalArrangement = Arrangement.spacedBy(6.dp),
              ) {
                SettingsSectionFilter.entries.forEach { filter ->
                  val selected = activeFilter == filter
                  val labelText =
                    if (filter == SettingsSectionFilter.PLAYERS) {
                      "${filter.label} (${uiState.players.size})"
                    } else {
                      filter.label
                    }
                  Surface(
                    shape = RoundedCornerShape(10.dp),
                    color = if (selected) CiosCyan else CiosSurfaceVariant,
                    border = BorderStroke(1.dp, if (selected) CiosCyan else CiosBorder),
                    modifier =
                      Modifier
                        .clip(RoundedCornerShape(10.dp))
                        .clickable {
                          focusManager.clearFocus()
                          activeFilter = filter
                        }
                        .testTag("settings_filter_${filter.name.lowercase()}"),
                  ) {
                    Text(
                      text = labelText,
                      style = MaterialTheme.typography.labelMedium,
                      color = if (selected) Color.White else CiosTextPrimary,
                      fontWeight = FontWeight.Bold,
                      modifier = Modifier.padding(horizontal = 12.dp, vertical = 8.dp),
                    )
                  }
                }
              }
            }
          }
        }

        if (isLaptopWide) {
          Row(
            modifier = Modifier.weight(1f).fillMaxWidth().padding(horizontal = 16.dp),
            horizontalArrangement = Arrangement.spacedBy(16.dp),
          ) {
            LazyColumn(
              modifier = Modifier.weight(1f).fillMaxHeight(),
              contentPadding = PaddingValues(bottom = 16.dp),
              verticalArrangement = Arrangement.spacedBy(14.dp),
            ) {
              bannersItems()
              setupItems()
              item { Spacer(Modifier.height(8.dp)) }
            }
            LazyColumn(
              modifier = Modifier.weight(1.05f).fillMaxHeight(),
              contentPadding = PaddingValues(bottom = 16.dp),
              verticalArrangement = Arrangement.spacedBy(10.dp),
            ) {
              playerItems()
              identityAndExportItems()
              item { Spacer(Modifier.height(8.dp)) }
            }
          }
        } else {
          LazyColumn(
            modifier = Modifier.weight(1f).fillMaxWidth(),
            contentPadding = PaddingValues(horizontal = 16.dp, vertical = 4.dp),
            verticalArrangement = Arrangement.spacedBy(12.dp),
          ) {
            bannersItems()
            if (activeFilter == SettingsSectionFilter.ALL || activeFilter == SettingsSectionFilter.SETUP) {
              setupItems()
            }
            if (activeFilter == SettingsSectionFilter.ALL || activeFilter == SettingsSectionFilter.PLAYERS) {
              playerItems()
            }
            if (activeFilter == SettingsSectionFilter.ALL || activeFilter == SettingsSectionFilter.EXPORT) {
              identityAndExportItems()
            }
            item { Spacer(Modifier.height(12.dp)) }
          }
        }
      }
    }

    // Altijd bereikbare onderbalk met directe "Speelschema genereren"-knop
    Surface(
      color = CiosSurface,
      shadowElevation = 6.dp,
      border = BorderStroke(1.dp, CiosBorder),
      modifier = Modifier.fillMaxWidth(),
    ) {
      Box(modifier = Modifier.fillMaxWidth(), contentAlignment = Alignment.Center) {
        Row(
          modifier =
            Modifier
              .widthIn(max = 1360.dp)
              .fillMaxWidth()
              .padding(horizontal = 16.dp, vertical = 10.dp),
          verticalAlignment = Alignment.CenterVertically,
          horizontalArrangement = Arrangement.spacedBy(10.dp),
        ) {
          Column(modifier = Modifier.weight(1f)) {
            Text(
              text =
                "${activePlayers.size} spelers • ${settings.teamSize}v${settings.teamSize} • $matchDuration min/ronde",
              style = MaterialTheme.typography.labelLarge,
              color = CiosTextPrimary,
              fontWeight = FontWeight.Bold,
              maxLines = 1,
              overflow = TextOverflow.Ellipsis,
            )
            Text(
              text =
                if (hasWarning) {
                  uiState.validationErrors.first()
                } else {
                  "${settings.countingRounds} ronde(s) op ${settings.fieldCount} veld(en)"
                },
              style = MaterialTheme.typography.bodySmall,
              color = if (hasWarning) CiosWarning else CiosTextSecondary,
              maxLines = 1,
              overflow = TextOverflow.Ellipsis,
            )
          }

          Button(
            onClick = {
              focusManager.clearFocus()
              onGenerateSchedule()
            },
            enabled = !uiState.isGenerating,
            colors = ButtonDefaults.buttonColors(containerColor = CiosCyan),
            shape = RoundedCornerShape(12.dp),
            contentPadding = PaddingValues(horizontal = 18.dp, vertical = 12.dp),
            modifier = Modifier.height(48.dp).testTag("generate_schedule_button"),
          ) {
            Icon(
              imageVector = if (uiState.matches.isEmpty()) Icons.Default.PlayArrow else Icons.Default.Refresh,
              contentDescription = null,
              modifier = Modifier.size(20.dp),
            )
            Spacer(Modifier.width(6.dp))
            Text(
              text =
                when {
                  uiState.isGenerating -> "Bezig..."
                  uiState.matches.isEmpty() -> "Speelschema genereren"
                  else -> "Opnieuw genereren"
                },
              style = MaterialTheme.typography.labelLarge,
              fontWeight = FontWeight.Bold,
            )
          }
        }
      }
    }
  }
}

@Composable
private fun QuickStatBadge(text: String, bg: Color, fg: Color) {
  Surface(
    shape = RoundedCornerShape(8.dp),
    color = bg,
    border = BorderStroke(1.dp, CiosBorder),
  ) {
    Text(
      text = text,
      style = MaterialTheme.typography.labelSmall,
      color = fg,
      fontWeight = FontWeight.Bold,
      modifier = Modifier.padding(horizontal = 8.dp, vertical = 4.dp),
    )
  }
}

@Composable
private fun CompactModeChoiceChip(
  selected: Boolean,
  title: String,
  shortHint: String,
  onClick: () -> Unit,
  testTag: String,
  modifier: Modifier = Modifier,
) {
  Surface(
    shape = RoundedCornerShape(14.dp),
    color = if (selected) CiosIceBlue else CiosSurfaceVariant,
    border = BorderStroke(if (selected) 2.dp else 1.dp, if (selected) CiosCyan else CiosBorder),
    modifier = modifier.clip(RoundedCornerShape(14.dp)).clickable(onClick = onClick).testTag(testTag),
  ) {
    Row(
      modifier = Modifier.padding(horizontal = 12.dp, vertical = 10.dp),
      verticalAlignment = Alignment.CenterVertically,
      horizontalArrangement = Arrangement.spacedBy(8.dp),
    ) {
      RadioButton(selected = selected, onClick = onClick)
      Column(verticalArrangement = Arrangement.spacedBy(2.dp)) {
        Text(
          text = title,
          style = MaterialTheme.typography.labelLarge,
          color = CiosTextPrimary,
          fontWeight = FontWeight.Bold,
        )
        Text(
          text = shortHint,
          style = MaterialTheme.typography.bodySmall,
          color = CiosTextSecondary,
        )
      }
    }
  }
}

@Composable
private fun LevelSelectorChips(
  selectedLevel: Int,
  onSelect: (Int) -> Unit,
  tagPrefix: String,
) {
  Row(horizontalArrangement = Arrangement.spacedBy(5.dp)) {
    (1..5).forEach { lvl ->
      val active = lvl == selectedLevel
      Surface(
        shape = CircleShape,
        color = if (active) CiosCyan else CiosSurface,
        border = BorderStroke(1.dp, if (active) CiosCyan else CiosBorder),
        modifier =
          Modifier
            .size(34.dp)
            .clip(CircleShape)
            .clickable { onSelect(lvl) }
            .testTag("${tagPrefix}_$lvl"),
      ) {
        Box(contentAlignment = Alignment.Center) {
          Text(
            text = lvl.toString(),
            style = MaterialTheme.typography.labelLarge.copy(fontFamily = JetBrainsMono),
            color = if (active) Color.White else CiosTextPrimary,
            fontWeight = FontWeight.Bold,
          )
        }
      }
    }
  }
}

@Composable
private fun PlayerManageRow(
  index: Int,
  player: Player,
  hasActiveSchedule: Boolean,
  onUpdateName: (String) -> Unit,
  onUpdateLevel: (Int) -> Unit,
  onRemove: () -> Unit,
  onReactivate: () -> Unit,
) {
  var editingName by remember(player.id) { mutableStateOf(false) }
  var draftName by remember(player.id, player.name) { mutableStateOf(player.name) }

  val commitName = {
    if (draftName.isNotBlank()) {
      onUpdateName(draftName)
    }
    editingName = false
  }

  Surface(
    shape = RoundedCornerShape(12.dp),
    color = if (player.isWithdrawn) CiosSurfaceVariant else CiosSurface,
    border = BorderStroke(1.dp, CiosBorder),
    modifier = Modifier.fillMaxWidth().testTag("player_row_${player.id}"),
  ) {
    BoxWithConstraints(modifier = Modifier.fillMaxWidth().padding(horizontal = 10.dp, vertical = 8.dp)) {
      val singleRow = maxWidth >= 430.dp && !editingName
      if (singleRow) {
        Row(
          modifier = Modifier.fillMaxWidth(),
          verticalAlignment = Alignment.CenterVertically,
          horizontalArrangement = Arrangement.spacedBy(8.dp),
        ) {
          Surface(
            shape = CircleShape,
            color = if (player.isWithdrawn) Color(0xFFE2E8F0) else CiosIceBlue,
            modifier = Modifier.size(26.dp),
          ) {
            Box(contentAlignment = Alignment.Center) {
              Text(
                text = index.toString(),
                style = MaterialTheme.typography.labelSmall.copy(fontFamily = JetBrainsMono),
                color = if (player.isWithdrawn) CiosTextSecondary else CiosCyanDark,
                fontWeight = FontWeight.Bold,
              )
            }
          }
          Row(
            modifier =
              Modifier
                .weight(1f)
                .clip(RoundedCornerShape(8.dp))
                .clickable(enabled = !player.isWithdrawn) { editingName = true }
                .padding(horizontal = 4.dp, vertical = 4.dp),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.spacedBy(6.dp),
          ) {
            Text(
              text = player.name,
              style = MaterialTheme.typography.bodyLarge,
              color = if (player.isWithdrawn) CiosTextSecondary else CiosTextPrimary,
              fontWeight = FontWeight.SemiBold,
              maxLines = 1,
              overflow = TextOverflow.Ellipsis,
              modifier = Modifier.weight(1f, fill = false),
            )
            if (player.isWithdrawn) {
              Surface(shape = RoundedCornerShape(6.dp), color = Color(0xFFE2E8F0)) {
                Text(
                  text = "Uitgeschreven",
                  style = MaterialTheme.typography.labelSmall,
                  color = CiosTextSecondary,
                  modifier = Modifier.padding(horizontal = 6.dp, vertical = 2.dp),
                )
              }
            } else {
              Icon(
                imageVector = Icons.Default.Edit,
                contentDescription = "Naam wijzigen",
                tint = CiosCyanDark,
                modifier = Modifier.size(15.dp),
              )
            }
          }
          if (!player.isWithdrawn) {
            LevelSelectorChips(
              selectedLevel = player.level,
              onSelect = onUpdateLevel,
              tagPrefix = "player_lvl_${player.id}",
            )
            IconButton(
              onClick = onRemove,
            ) {
              Icon(
                imageVector = Icons.Default.Delete,
                contentDescription = if (hasActiveSchedule) "Uit toernooi halen" else "Speler verwijderen",
                tint = CiosError,
                modifier = Modifier.size(20.dp),
              )
            }
          } else {
            TextButton(onClick = onReactivate) {
              Icon(Icons.Default.Restore, contentDescription = null, modifier = Modifier.size(16.dp))
              Spacer(Modifier.width(4.dp))
              Text("Heractiveren")
            }
          }
        }
      } else {
        Column(verticalArrangement = Arrangement.spacedBy(6.dp)) {
          Row(
            modifier = Modifier.fillMaxWidth(),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.spacedBy(8.dp),
          ) {
            Surface(
              shape = CircleShape,
              color = if (player.isWithdrawn) Color(0xFFE2E8F0) else CiosIceBlue,
              modifier = Modifier.size(26.dp),
            ) {
              Box(contentAlignment = Alignment.Center) {
                Text(
                  text = index.toString(),
                  style = MaterialTheme.typography.labelSmall.copy(fontFamily = JetBrainsMono),
                  color = if (player.isWithdrawn) CiosTextSecondary else CiosCyanDark,
                  fontWeight = FontWeight.Bold,
                )
              }
            }
            if (editingName) {
              OutlinedTextField(
                value = draftName,
                onValueChange = { draftName = it },
                singleLine = true,
                label = { Text("Spelersnaam") },
                keyboardOptions = KeyboardOptions(imeAction = ImeAction.Done),
                keyboardActions = KeyboardActions(onDone = { commitName() }),
                shape = RoundedCornerShape(10.dp),
                modifier = Modifier.weight(1f),
              )
              IconButton(
                onClick = commitName,
              ) {
                Icon(Icons.Default.Check, contentDescription = "Naam opslaan", tint = CiosCyanDark)
              }
            } else {
              Row(
                modifier =
                  Modifier
                    .weight(1f)
                    .clip(RoundedCornerShape(8.dp))
                    .clickable(enabled = !player.isWithdrawn) { editingName = true }
                    .padding(vertical = 2.dp),
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.spacedBy(6.dp),
              ) {
                Text(
                  text = player.name,
                  style = MaterialTheme.typography.titleMedium,
                  color = if (player.isWithdrawn) CiosTextSecondary else CiosTextPrimary,
                  fontWeight = FontWeight.SemiBold,
                  maxLines = 1,
                  overflow = TextOverflow.Ellipsis,
                  modifier = Modifier.weight(1f, fill = false),
                )
                if (player.isWithdrawn) {
                  Surface(shape = RoundedCornerShape(6.dp), color = Color(0xFFE2E8F0)) {
                    Text(
                      text = "Uitgeschreven",
                      style = MaterialTheme.typography.labelSmall,
                      color = CiosTextSecondary,
                      modifier = Modifier.padding(horizontal = 6.dp, vertical = 2.dp),
                    )
                  }
                } else {
                  Icon(
                    imageVector = Icons.Default.Edit,
                    contentDescription = "Naam wijzigen",
                    tint = CiosCyanDark,
                    modifier = Modifier.size(16.dp),
                  )
                }
              }
              if (!player.isWithdrawn) {
                IconButton(
                  onClick = onRemove,
                ) {
                  Icon(
                    imageVector = Icons.Default.Delete,
                    contentDescription = if (hasActiveSchedule) "Uit toernooi halen" else "Speler verwijderen",
                    tint = CiosError,
                    modifier = Modifier.size(20.dp),
                  )
                }
              } else {
                TextButton(onClick = onReactivate) {
                  Text("Heractiveren")
                }
              }
            }
          }

          if (!player.isWithdrawn) {
            Row(
              modifier = Modifier.fillMaxWidth(),
              verticalAlignment = Alignment.CenterVertically,
              horizontalArrangement = Arrangement.SpaceBetween,
            ) {
              Text(
                text = "Niveau (1–5):",
                style = MaterialTheme.typography.bodySmall,
                color = CiosTextSecondary,
                fontWeight = FontWeight.SemiBold,
              )
              LevelSelectorChips(
                selectedLevel = player.level,
                onSelect = onUpdateLevel,
                tagPrefix = "player_lvl_${player.id}",
              )
            }
          }
        }
      }
    }
  }
}
