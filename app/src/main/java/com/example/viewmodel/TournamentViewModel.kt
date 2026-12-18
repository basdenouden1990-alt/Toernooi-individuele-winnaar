package com.example.viewmodel

import android.app.Application
import android.net.Uri
import android.util.Base64
import androidx.lifecycle.AndroidViewModel
import androidx.lifecycle.viewModelScope
import com.example.data.TournamentStorage
import com.example.domain.AuditBuilder
import com.example.domain.CsvAndExcelParser
import com.example.domain.ExportFormatter
import com.example.domain.StandingsCalculator
import com.example.domain.TournamentScheduler
import com.example.domain.TournamentValidator
import com.example.model.AuditReport
import com.example.model.Match
import com.example.model.Player
import com.example.model.PlayerStanding
import com.example.model.ScheduleResult
import com.example.model.TimerState
import com.example.model.TournamentSettings
import com.example.model.TournamentSnapshot
import com.example.model.UnevenHandlingMode
import java.io.File
import java.text.SimpleDateFormat
import java.util.Date
import java.util.Locale
import java.util.UUID
import org.json.JSONObject
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.Job
import kotlinx.coroutines.delay
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.update
import kotlinx.coroutines.launch
import kotlinx.coroutines.withContext

enum class AppTab(val label: String) {
  INSTELLINGEN("Instellingen"),
  SPEELSCHEMA("Speelschema"),
  KLASSEMENT("Klassement"),
  CONTROLE("Controle"),
}

data class TournamentUiState(
  val settings: TournamentSettings = TournamentSettings(),
  val players: List<Player> = emptyList(),
  val playerSearchQuery: String = "",
  val matches: List<Match> = emptyList(),
  val standings: List<PlayerStanding> = emptyList(),
  val auditReport: AuditReport =
    AuditBuilder.build(TournamentSettings(), emptyList(), emptyList(), false),
  val safetyNetUsed: Boolean = false,
  val timerState: TimerState = TimerState(),
  val customLogoPath: String? = null,
  val validationErrors: List<String> =
    TournamentValidator.validateSettingsAndPlayers(TournamentSettings(), emptyList()),
  val schedulerError: String? = null,
  val schedulerNotices: List<String> = emptyList(),
  val hasSavedSnapshot: Boolean = false,
  val lastSavedLabel: String? = null,
  val selectedTab: AppTab = AppTab.INSTELLINGEN,
  val isLiveModeOpen: Boolean = false,
  val isTvMode: Boolean = false,
  val isFullscreen: Boolean = false,
  val selectedRoundFilter: Int? = null,
  val isGenerating: Boolean = false,
  val statusMessage: String? = null,
)

class TournamentViewModel(application: Application) : AndroidViewModel(application) {

  private val storage = TournamentStorage(application.applicationContext)
  private val _uiState = MutableStateFlow(TournamentUiState())
  val uiState: StateFlow<TournamentUiState> = _uiState.asStateFlow()

  private var timerJob: Job? = null

  init {
    viewModelScope.launch {
      val existingLogo = storage.existingCustomLogoPath()
      val hasSaved = storage.hasSavedManualSnapshot()
      val auto = storage.loadAutoSnapshot()
      if (auto != null) {
        applySnapshotToState(
          snapshot = auto.copy(customLogoPath = existingLogo ?: auto.customLogoPath),
          hasSavedSnapshot = hasSaved,
          noticeMessage = null,
        )
      } else {
        _uiState.update {
          it.copy(
            customLogoPath = existingLogo,
            hasSavedSnapshot = hasSaved,
          )
        }
      }
    }
  }

  fun selectTab(tab: AppTab) {
    _uiState.update { it.copy(selectedTab = tab) }
  }

  fun openLiveMode(tvMode: Boolean = false) {
    _uiState.update {
      it.copy(
        isLiveModeOpen = true,
        isTvMode = tvMode,
        isFullscreen = tvMode,
      )
    }
  }

  fun closeLiveMode() {
    _uiState.update {
      it.copy(
        isLiveModeOpen = false,
        isFullscreen = false,
      )
    }
  }

  fun toggleTvMode() {
    _uiState.update {
      val nextTv = !it.isTvMode
      it.copy(isTvMode = nextTv, isFullscreen = nextTv)
    }
  }

  fun toggleFullscreen() {
    _uiState.update { it.copy(isFullscreen = !it.isFullscreen) }
  }

  fun setRoundFilter(round: Int?) {
    _uiState.update { it.copy(selectedRoundFilter = round) }
  }

  fun consumeStatusMessage() {
    _uiState.update { it.copy(statusMessage = null) }
  }

  // --- Instellingen bijwerken ---

  fun updateSettings(transform: (TournamentSettings) -> TournamentSettings) {
    _uiState.update { current ->
      val rawUpdated = transform(current.settings)
      val normalized =
        when (rawUpdated.unevenMode) {
          UnevenHandlingMode.EXTRA_ROUND ->
            rawUpdated.copy(
              maxSubstitutesPerTeam = 0,
              maxExtraMatchesPerPlayer = rawUpdated.maxExtraMatchesPerPlayer.coerceIn(0, 1),
            )
          UnevenHandlingMode.SUBSTITUTES ->
            rawUpdated.copy(
              maxExtraMatchesPerPlayer = 0,
              maxSubstitutesPerTeam = rawUpdated.maxSubstitutesPerTeam.coerceAtLeast(0),
            )
        }

      val totalRounds =
        current.matches.maxOfOrNull { it.roundNumber } ?: normalized.countingRounds.coerceAtLeast(1)
      val newMatchDurationSeconds = normalized.effectiveMatchDurationMinutes(totalRounds) * 60
      val updatedTimer =
        if (!current.timerState.isRunning && current.timerState.remainingSeconds == current.timerState.totalSeconds) {
          current.timerState.copy(
            totalSeconds = newMatchDurationSeconds,
            remainingSeconds = newMatchDurationSeconds,
          )
        } else {
          current.timerState
        }

      recomputeDerivedState(
        current.copy(
          settings = normalized,
          timerState = updatedTimer,
          schedulerError = null,
        )
      )
    }
    autoSaveAsync()
  }

  // --- Spelersbeheer ---

  fun updatePlayerSearchQuery(query: String) {
    _uiState.update { it.copy(playerSearchQuery = query) }
  }

  private fun computeLockedUntilRound(state: TournamentUiState): Int {
    val lastScoredRound = state.matches.filter { it.hasScore }.maxOfOrNull { it.roundNumber } ?: 0
    val runningRound = if (state.timerState.isRunning) state.timerState.activeRoundNumber else 0
    return maxOf(lastScoredRound, runningRound)
  }

  fun addPlayer(name: String, level: Int) {
    val trimmed = name.trim()
    if (trimmed.isEmpty()) {
      _uiState.update { it.copy(statusMessage = "Vul een geldige spelersnaam in.") }
      return
    }
    val validLevel = level.coerceIn(1, 5)
    val newPlayer = Player(id = UUID.randomUUID().toString(), name = trimmed, level = validLevel)
    _uiState.update { current ->
      val updatedPlayers = current.players + newPlayer
      if (current.matches.isEmpty()) {
        recomputeDerivedState(
          current.copy(
            players = updatedPlayers,
            schedulerError = null,
            statusMessage = "Speler '$trimmed' (niveau $validLevel) toegevoegd.",
          )
        )
      } else {
        val lockedUntil = computeLockedUntilRound(current)
        when (
          val res =
            TournamentScheduler.rescheduleRemainingRounds(
              settings = current.settings,
              players = updatedPlayers,
              existingMatches = current.matches,
              lockedUntilRound = lockedUntil,
            )
        ) {
          is ScheduleResult.Failure ->
            current.copy(statusMessage = res.errorMessage)
          is ScheduleResult.Success -> {
            val totalRounds = res.matches.maxOfOrNull { it.roundNumber } ?: current.settings.countingRounds
            val newSec = current.settings.effectiveMatchDurationMinutes(totalRounds) * 60
            val nextTimer =
              if (lockedUntil == 0 && !current.timerState.isRunning) {
                current.timerState.copy(totalSeconds = newSec, remainingSeconds = newSec)
              } else {
                current.timerState
              }
            val addedCount =
              res.matches.count { m ->
                newPlayer.id in m.teamA.allPlayerIds || newPlayer.id in m.teamB.allPlayerIds
              }
            recomputeDerivedState(
              current.copy(
                players = updatedPlayers,
                matches = res.matches,
                safetyNetUsed = res.safetyNetUsed,
                schedulerNotices = res.notices,
                timerState = nextTimer,
                schedulerError = null,
                statusMessage =
                  if (addedCount > 0) {
                    "Speler '$trimmed' toegevoegd ($addedCount wedstrijd(en) ingepland in de resterende rondes)."
                  } else {
                    "Speler '$trimmed' toegevoegd. ${res.notices.firstOrNull() ?: ""}"
                  },
              )
            )
          }
        }
      }
    }
    autoSaveAsync()
  }

  fun removePlayer(playerId: String) {
    _uiState.update { current ->
      val target = current.players.find { it.id == playerId } ?: return@update current
      if (current.matches.isEmpty()) {
        val nextPlayers = current.players.filterNot { it.id == playerId }
        return@update recomputeDerivedState(
          current.copy(
            players = nextPlayers,
            schedulerError = null,
            statusMessage = "Speler '${target.name}' verwijderd.",
          )
        )
      }

      val lockedUntil = computeLockedUntilRound(current)
      val lockedMatches = current.matches.filter { it.roundNumber <= lockedUntil }
      val playedLockedMatch =
        lockedMatches.any { m ->
          playerId in m.teamA.allPlayerIds || playerId in m.teamB.allPlayerIds
        }

      val nextPlayers =
        if (playedLockedMatch) {
          current.players.map { if (it.id == playerId) it.copy(isWithdrawn = true) else it }
        } else {
          current.players.filterNot { it.id == playerId }
        }

      when (
        val res =
          TournamentScheduler.rescheduleRemainingRounds(
            settings = current.settings,
            players = nextPlayers,
            existingMatches = current.matches,
            lockedUntilRound = lockedUntil,
          )
      ) {
        is ScheduleResult.Failure ->
          current.copy(statusMessage = res.errorMessage)
        is ScheduleResult.Success -> {
          val totalRounds = res.matches.maxOfOrNull { it.roundNumber } ?: current.settings.countingRounds
          val newSec = current.settings.effectiveMatchDurationMinutes(totalRounds) * 60
          val nextTimer =
            if (lockedUntil == 0 && !current.timerState.isRunning) {
              current.timerState.copy(totalSeconds = newSec, remainingSeconds = newSec)
            } else {
              current.timerState
            }
          recomputeDerivedState(
            current.copy(
              players = nextPlayers,
              matches = res.matches,
              safetyNetUsed = res.safetyNetUsed,
              schedulerNotices = res.notices,
              timerState = nextTimer,
              schedulerError = null,
              statusMessage =
                if (playedLockedMatch) {
                  "Speler '${target.name}' uit het schema gehaald (gespeelde stand blijft behouden)."
                } else {
                  "Speler '${target.name}' verwijderd en resterende rondes aangepast."
                },
            )
          )
        }
      }
    }
    autoSaveAsync()
  }

  fun reactivatePlayer(playerId: String) {
    _uiState.update { current ->
      val target = current.players.find { it.id == playerId } ?: return@update current
      if (!target.isWithdrawn) return@update current
      val nextPlayers = current.players.map { if (it.id == playerId) it.copy(isWithdrawn = false) else it }
      if (current.matches.isEmpty()) {
        return@update recomputeDerivedState(
          current.copy(
            players = nextPlayers,
            statusMessage = "Speler '${target.name}' opnieuw actief gezet.",
          )
        )
      }
      val lockedUntil = computeLockedUntilRound(current)
      when (
        val res =
          TournamentScheduler.rescheduleRemainingRounds(
            settings = current.settings,
            players = nextPlayers,
            existingMatches = current.matches,
            lockedUntilRound = lockedUntil,
          )
      ) {
        is ScheduleResult.Failure ->
          current.copy(statusMessage = res.errorMessage)
        is ScheduleResult.Success ->
          recomputeDerivedState(
            current.copy(
              players = nextPlayers,
              matches = res.matches,
              safetyNetUsed = res.safetyNetUsed,
              schedulerNotices = res.notices,
              schedulerError = null,
              statusMessage = "Speler '${target.name}' weer ingedeeld in de resterende rondes.",
            )
          )
      }
    }
    autoSaveAsync()
  }

  fun updatePlayerName(playerId: String, newName: String) {
    val trimmed = newName.trim()
    if (trimmed.isEmpty()) return
    // Behoud bestaande scores en wedstrijden wanneer alleen de naam wijzigt en het aantal spelers gelijk blijft!
    _uiState.update { current ->
      val updatedPlayers =
        current.players.map { if (it.id == playerId) it.copy(name = trimmed) else it }
      recomputeDerivedState(
        current.copy(
          players = updatedPlayers,
          statusMessage = "Spelersnaam bijgewerkt naar '$trimmed' (bestaande scores behouden).",
        )
      )
    }
    autoSaveAsync()
  }

  fun updatePlayerLevel(playerId: String, newLevel: Int) {
    val clamped = newLevel.coerceIn(1, 5)
    _uiState.update { current ->
      val updatedPlayers =
        current.players.map { if (it.id == playerId) it.copy(level = clamped) else it }
      recomputeDerivedState(current.copy(players = updatedPlayers))
    }
    autoSaveAsync()
  }

  fun setTargetPlayerCount(targetCount: Int) {
    val clamped = targetCount.coerceIn(0, 200)
    _uiState.update { current ->
      val currentList = current.players
      val nextPlayers =
        when {
          clamped > currentList.size -> {
            val additions =
              (currentList.size + 1..clamped).map { num ->
                Player(
                  id = UUID.randomUUID().toString(),
                  name = "Speler $num",
                  level = ((num - 1) % 5) + 1,
                )
              }
            currentList + additions
          }
          clamped < currentList.size -> currentList.take(clamped)
          else -> currentList
        }
      val keepMatches = nextPlayers.size == currentList.size
      recomputeDerivedState(
        current.copy(
          players = nextPlayers,
          matches = if (keepMatches) current.matches else emptyList(),
          schedulerError = null,
          statusMessage = "Aantal spelers ingesteld op ${nextPlayers.size}.",
        )
      )
    }
    autoSaveAsync()
  }

  fun importPlayersFromUri(uri: Uri, displayName: String?, replaceExisting: Boolean) {
    viewModelScope.launch {
      val result =
        withContext(Dispatchers.IO) {
          CsvAndExcelParser.parseUri(
            contentResolver = getApplication<Application>().contentResolver,
            uri = uri,
            displayName = displayName,
          )
        }
      result.onSuccess { imported ->
        applyImportedPlayers(imported.players, imported.skippedRows, imported.sourceFormat, replaceExisting)
      }.onFailure { err ->
        _uiState.update {
          it.copy(statusMessage = err.message ?: "Importeren van bestand mislukt.")
        }
      }
    }
  }

  fun importPlayersFromText(rawText: String, replaceExisting: Boolean) {
    val imported = CsvAndExcelParser.parseDelimitedText(rawText)
    applyImportedPlayers(imported.players, imported.skippedRows, imported.sourceFormat, replaceExisting)
  }

  private fun applyImportedPlayers(
    importedPlayers: List<Player>,
    skippedRows: Int,
    sourceFormat: String,
    replaceExisting: Boolean,
  ) {
    if (importedPlayers.isEmpty()) {
      _uiState.update {
        it.copy(statusMessage = "Geen geldige spelersnamen gevonden in het $sourceFormat-bestand.")
      }
      return
    }
    _uiState.update { current ->
      val merged = if (replaceExisting) importedPlayers else current.players + importedPlayers
      val extraInfo = if (skippedRows > 0) " ($skippedRows lege rij(en) overgeslagen)" else ""
      recomputeDerivedState(
        current.copy(
          players = merged,
          matches = emptyList(),
          schedulerError = null,
          statusMessage =
            "${importedPlayers.size} spelers geïmporteerd uit $sourceFormat$extraInfo. Pas desgewenst het niveau (1-5) per speler aan.",
        )
      )
    }
    autoSaveAsync()
  }

  // --- Schema genereren & opnieuw genereren ---

  fun generateSchedule(navigateToSchedule: Boolean = true) {
    val current = _uiState.value
    val errors = TournamentValidator.validateSettingsAndPlayers(current.settings, current.players)
    if (errors.isNotEmpty()) {
      _uiState.update {
        it.copy(
          validationErrors = errors,
          schedulerError = errors.first(),
          statusMessage = errors.first(),
        )
      }
      return
    }

    _uiState.update { it.copy(isGenerating = true, schedulerError = null) }
    viewModelScope.launch {
      val result =
        withContext(Dispatchers.Default) {
          TournamentScheduler.generateSchedule(
            settings = current.settings,
            players = current.players,
          )
        }
      when (result) {
        is ScheduleResult.Failure -> {
          _uiState.update {
            it.copy(
              isGenerating = false,
              schedulerError = result.errorMessage,
              statusMessage = result.errorMessage,
            )
          }
        }
        is ScheduleResult.Success -> {
          val totalRounds = result.matches.maxOfOrNull { it.roundNumber } ?: 1
          val matchSec = current.settings.effectiveMatchDurationMinutes(totalRounds) * 60
          pauseTimerInternal()
          _uiState.update { state ->
            recomputeDerivedState(
              state.copy(
                matches = result.matches,
                safetyNetUsed = result.safetyNetUsed,
                schedulerError = null,
                schedulerNotices = result.notices,
                isGenerating = false,
                selectedRoundFilter = null,
                selectedTab = if (navigateToSchedule) AppTab.SPEELSCHEMA else state.selectedTab,
                timerState =
                  TimerState(
                    totalSeconds = matchSec,
                    remainingSeconds = matchSec,
                    isRunning = false,
                    activeRoundNumber = 1,
                    activeFieldFilter = null,
                  ),
                statusMessage =
                  "Speelschema gegenereerd: ${result.matches.size} wedstrijden over $totalRounds ronde(s).",
              )
            )
          }
          autoSaveAsync()
        }
      }
    }
  }

  // --- Uitslagen opslaan ---

  fun saveMatchScore(matchId: String, scoreA: Int?, scoreB: Int?) {
    if (scoreA == null || scoreB == null || scoreA < 0 || scoreB < 0) {
      _uiState.update {
        it.copy(statusMessage = "Vul voor beide teams een geldige score (0 of hoger) in.")
      }
      return
    }
    _uiState.update { current ->
      val updatedMatches =
        current.matches.map { match ->
          if (match.id == matchId) match.copy(scoreA = scoreA, scoreB = scoreB) else match
        }
      recomputeDerivedState(
        current.copy(
          matches = updatedMatches,
          statusMessage = "Uitslag ($scoreA - $scoreB) opgeslagen. Klassement en controle bijgewerkt.",
        )
      )
    }
    autoSaveAsync()
  }

  fun clearMatchScore(matchId: String) {
    _uiState.update { current ->
      val updatedMatches =
        current.matches.map { match ->
          if (match.id == matchId) match.copy(scoreA = null, scoreB = null) else match
        }
      recomputeDerivedState(
        current.copy(
          matches = updatedMatches,
          statusMessage = "Uitslag gewist. Klassement bijgewerkt.",
        )
      )
    }
    autoSaveAsync()
  }

  // --- Timer ---

  fun startTimer() {
    val current = _uiState.value.timerState
    if (current.isRunning) return
    val startingRemaining =
      if (current.remainingSeconds <= 0) current.totalSeconds else current.remainingSeconds
    _uiState.update {
      it.copy(
        timerState = it.timerState.copy(remainingSeconds = startingRemaining, isRunning = true)
      )
    }
    timerJob?.cancel()
    timerJob =
      viewModelScope.launch {
        while (true) {
          delay(1000L)
          val latest = _uiState.value.timerState
          if (!latest.isRunning) break
          if (latest.remainingSeconds <= 1) {
            _uiState.update {
              it.copy(
                timerState = it.timerState.copy(remainingSeconds = 0, isRunning = false),
                statusMessage = "Ronde ${latest.activeRoundNumber}: speeltijd is afgelopen!",
              )
            }
            autoSaveAsync()
            break
          } else {
            _uiState.update {
              it.copy(
                timerState = it.timerState.copy(remainingSeconds = latest.remainingSeconds - 1)
              )
            }
          }
        }
      }
    autoSaveAsync()
  }

  fun pauseTimer() {
    pauseTimerInternal()
    autoSaveAsync()
  }

  private fun pauseTimerInternal() {
    timerJob?.cancel()
    timerJob = null
    _uiState.update { it.copy(timerState = it.timerState.copy(isRunning = false)) }
  }

  fun resetTimer() {
    pauseTimerInternal()
    _uiState.update { current ->
      val totalRounds =
        current.matches.maxOfOrNull { it.roundNumber } ?: current.settings.countingRounds.coerceAtLeast(1)
      val roundDurationSec = current.settings.effectiveMatchDurationMinutes(totalRounds) * 60
      current.copy(
        timerState =
          current.timerState.copy(
            totalSeconds = roundDurationSec,
            remainingSeconds = roundDurationSec,
            isRunning = false,
          )
      )
    }
    autoSaveAsync()
  }

  fun setLiveRound(roundNumber: Int) {
    _uiState.update { current ->
      val maxRound = current.matches.maxOfOrNull { it.roundNumber } ?: 1
      val clamped = roundNumber.coerceIn(1, maxRound)
      current.copy(timerState = current.timerState.copy(activeRoundNumber = clamped))
    }
    autoSaveAsync()
  }

  fun setLiveFieldFilter(fieldNumber: Int?) {
    _uiState.update { current ->
      current.copy(timerState = current.timerState.copy(activeFieldFilter = fieldNumber))
    }
    autoSaveAsync()
  }

  // --- Opslaan, hervatten, logo & exporteren ---

  fun saveTournamentNow() {
    val state = _uiState.value
    val errors = TournamentValidator.validateSettingsAndPlayers(state.settings, state.players)
    if (errors.isNotEmpty() && state.players.isNotEmpty()) {
      _uiState.update {
        it.copy(statusMessage = "Let op bij opslaan: ${errors.first()}")
      }
    }
    val snapshot = buildSnapshot(state)
    viewModelScope.launch {
      storage.saveManualSnapshot(snapshot).onSuccess {
        val timeLabel = SimpleDateFormat("HH:mm:ss", Locale.forLanguageTag("nl-NL")).format(Date())
        _uiState.update {
          it.copy(
            hasSavedSnapshot = true,
            lastSavedLabel = "Opgeslagen om $timeLabel",
            statusMessage = "Toernooi-instellingen, teams, wissels en scores lokaal opgeslagen.",
          )
        }
      }.onFailure { err ->
        _uiState.update {
          it.copy(statusMessage = err.message ?: "Opslaan mislukt.")
        }
      }
    }
  }

  fun resumeTournamentNow() {
    viewModelScope.launch {
      storage.loadManualSnapshot().onSuccess { snapshot ->
        val errors = TournamentValidator.validateSnapshot(snapshot)
        if (errors.isNotEmpty() && snapshot.matches.isNotEmpty()) {
          _uiState.update {
            it.copy(statusMessage = "Hervatten geblokkeerd door validatiefout: ${errors.first()}")
          }
          return@onSuccess
        }
        applySnapshotToState(
          snapshot = snapshot,
          hasSavedSnapshot = true,
          noticeMessage =
            "Toernooi hervat (${snapshot.players.size} spelers, ${snapshot.matches.size} wedstrijden, inclusief wisselspelers en scores).",
        )
      }.onFailure { err ->
        _uiState.update {
          it.copy(statusMessage = err.message ?: "Hervatten mislukt.")
        }
      }
    }
  }

  fun importSnapshotFromUri(uri: Uri) {
    viewModelScope.launch {
      storage.readTextFromUri(uri).onSuccess { json ->
        val snapshot = storage.deserializeSnapshot(json)
        if (snapshot == null) {
          _uiState.update { it.copy(statusMessage = "Ongeldig momentopname-bestand (JSON).") }
          return@onSuccess
        }
        val errors = TournamentValidator.validateSnapshot(snapshot)
        if (errors.isNotEmpty() && snapshot.matches.isNotEmpty()) {
          _uiState.update {
            it.copy(statusMessage = "Momentopname bevat fouten: ${errors.first()}")
          }
          return@onSuccess
        }
        applySnapshotToState(
          snapshot = snapshot,
          hasSavedSnapshot = true,
          noticeMessage = "Momentopname hervat (${snapshot.players.size} spelers, ${snapshot.matches.size} wedstrijden).",
        )
        autoSaveAsync()
      }.onFailure { err ->
        _uiState.update { it.copy(statusMessage = err.message ?: "Lezen mislukt.") }
      }
    }
  }

  fun saveCustomLogoFromUri(uri: Uri) {
    viewModelScope.launch {
      storage.saveCustomLogoFromUri(uri).onSuccess { path ->
        _uiState.update {
          it.copy(
            customLogoPath = path,
            statusMessage = "Eigen logo ingesteld in de header.",
          )
        }
        autoSaveAsync()
      }.onFailure { err ->
        _uiState.update { it.copy(statusMessage = err.message ?: "Logo opslaan mislukt.") }
      }
    }
  }

  fun resetCustomLogo() {
    viewModelScope.launch {
      storage.clearCustomLogo()
      _uiState.update {
        it.copy(
          customLogoPath = null,
          statusMessage = "Standaard CIOS-logo hersteld.",
        )
      }
      autoSaveAsync()
    }
  }

  fun buildSnapshotJsonForExport(): Result<String> {
    val state = _uiState.value
    val snapshot = buildSnapshot(state)
    val errors = TournamentValidator.validateSnapshot(snapshot)
    if (errors.isNotEmpty() && state.matches.isNotEmpty()) {
      return Result.failure(IllegalStateException(errors.first()))
    }
    return Result.success(storage.serializeSnapshot(snapshot))
  }

  fun buildCsvForExport(): Result<String> {
    val state = _uiState.value
    if (state.players.isEmpty()) {
      return Result.failure(IllegalStateException("Voeg eerst spelers toe voordat je exporteert."))
    }
    return Result.success(
      ExportFormatter.formatScheduleAndStandingsCsv(
        settings = state.settings,
        players = state.players,
        matches = state.matches,
        standings = state.standings,
      )
    )
  }

  fun buildAuditForExport(): Result<String> {
    val state = _uiState.value
    if (state.players.isEmpty()) {
      return Result.failure(IllegalStateException("Voeg eerst spelers toe voordat je het controleoverzicht exporteert."))
    }
    return Result.success(
      ExportFormatter.formatAuditReportText(
        settings = state.settings,
        players = state.players,
        audit = state.auditReport,
      )
    )
  }

  fun buildClipboardSummary(): String {
    val state = _uiState.value
    return ExportFormatter.formatClipboardSummary(
      settings = state.settings,
      players = state.players,
      matches = state.matches,
      standings = state.standings,
    )
  }

  fun buildWebHtmlWithCurrentTournament(templateHtml: String): String {
    val state = _uiState.value
    if (state.players.isEmpty() && state.matches.isEmpty() && state.customLogoPath == null) {
      return templateHtml
    }
    val snapshot = buildSnapshot(state)
    val jsonObj = JSONObject(storage.serializeSnapshot(snapshot))
    val logoPath = state.customLogoPath
    if (!logoPath.isNullOrBlank()) {
      runCatching {
        val bytes = File(logoPath).readBytes()
        if (bytes.isNotEmpty()) {
          val b64 = Base64.encodeToString(bytes, Base64.NO_WRAP)
          jsonObj.put("customLogoDataUrl", "data:image/png;base64,$b64")
        }
      }
    }
    val safeJson = jsonObj.toString().replace("</", "<\\/")
    return templateHtml.replace(
      "/*__INITIAL_SNAPSHOT_MARKER__*/",
      "window.__INITIAL_SNAPSHOT__ = $safeJson;",
    )
  }

  fun writeExportToUri(uri: Uri, content: String, successNotice: String) {
    viewModelScope.launch {
      storage.writeTextToUri(uri, content).onSuccess {
        _uiState.update { it.copy(statusMessage = successNotice) }
      }.onFailure { err ->
        _uiState.update { it.copy(statusMessage = err.message ?: "Exporteren mislukt.") }
      }
    }
  }

  fun showMessage(message: String) {
    _uiState.update { it.copy(statusMessage = message) }
  }

  // --- Interne helpers ---

  private fun buildSnapshot(state: TournamentUiState): TournamentSnapshot {
    val iso = SimpleDateFormat("yyyy-MM-dd'T'HH:mm:ss", Locale.US).format(Date())
    return TournamentSnapshot(
      version = 1,
      savedAtIso = iso,
      settings = state.settings,
      players = state.players,
      matches = state.matches,
      timerState = state.timerState.copy(isRunning = false),
      safetyNetUsed = state.safetyNetUsed,
      customLogoPath = state.customLogoPath,
    )
  }

  private fun applySnapshotToState(
    snapshot: TournamentSnapshot,
    hasSavedSnapshot: Boolean,
    noticeMessage: String?,
  ) {
    pauseTimerInternal()
    val logo = storage.existingCustomLogoPath() ?: snapshot.customLogoPath
    _uiState.update { current ->
      recomputeDerivedState(
        current.copy(
          settings = snapshot.settings,
          players = snapshot.players,
          matches = snapshot.matches,
          timerState = snapshot.timerState.copy(isRunning = false),
          safetyNetUsed = snapshot.safetyNetUsed,
          customLogoPath = logo,
          hasSavedSnapshot = hasSavedSnapshot,
          schedulerError = null,
          statusMessage = noticeMessage ?: current.statusMessage,
        )
      )
    }
  }

  private fun recomputeDerivedState(state: TournamentUiState): TournamentUiState {
    val standings = StandingsCalculator.calculate(state.players, state.matches)
    val audit =
      AuditBuilder.build(
        settings = state.settings,
        players = state.players,
        matches = state.matches,
        safetyNetUsed = state.safetyNetUsed,
      )
    val validationErrors =
      TournamentValidator.validateSettingsAndPlayers(state.settings, state.players)
    return state.copy(
      standings = standings,
      auditReport = audit,
      validationErrors = validationErrors,
    )
  }

  private fun autoSaveAsync() {
    val snapshot = buildSnapshot(_uiState.value)
    viewModelScope.launch {
      storage.saveAutoSnapshot(snapshot)
    }
  }

  override fun onCleared() {
    timerJob?.cancel()
    super.onCleared()
  }
}
