package com.example.model

import com.squareup.moshi.JsonClass

@JsonClass(generateAdapter = true)
data class Player(
  val id: String,
  val name: String,
  val level: Int = 3, // 1 (laagst) t/m 5 (hoogst)
  val isWithdrawn: Boolean = false,
)

enum class UnevenHandlingMode {
  EXTRA_ROUND, // Optie 1: Extra ronde voor geselecteerde spelers (max 1 extra, 0 wissels)
  SUBSTITUTES, // Optie 2: Wissels binnen teams (0 extra wedstrijden, wissels boven op teamgrootte)
}

@JsonClass(generateAdapter = true)
data class TournamentSettings(
  val tournamentTitle: String = "CIOS Sporttoernooi",
  val organizationName: String = "CIOS Zuidwest-Nederland",
  val teamSize: Int = 6,
  val fieldCount: Int = 1,
  val countingRounds: Int = 4,
  val totalTournamentMinutes: Int = 60,
  val totalTransitionMinutes: Int = 3,
  val firstRoundStartTime: String = "09:30",
  val unevenMode: UnevenHandlingMode = UnevenHandlingMode.SUBSTITUTES,
  val maxExtraMatchesPerPlayer: Int = 0, // Harde bovengrens = 1 in EXTRA_ROUND, 0 in SUBSTITUTES
  val maxSubstitutesPerTeam: Int = 1, // Alleen >= 0 in SUBSTITUTES, 0 in EXTRA_ROUND
  val allowSafetyNetSubstitute: Boolean = true,
) {
  fun effectiveMatchDurationMinutes(totalRoundsGenerated: Int = countingRounds): Int {
    val rounds = totalRoundsGenerated.coerceAtLeast(1)
    val transitions = (rounds - 1).coerceAtLeast(0)
    val usedTransitionMinutes = transitions * totalTransitionMinutes.coerceAtLeast(0)
    val playMinutes = (totalTournamentMinutes - usedTransitionMinutes).coerceAtLeast(rounds)
    return (playMinutes / rounds).coerceAtLeast(1)
  }

  fun effectiveTransitionPerRoundMinutes(totalRoundsGenerated: Int = countingRounds): Int {
    val rounds = totalRoundsGenerated.coerceAtLeast(1)
    if (rounds <= 1) return 0
    return totalTransitionMinutes.coerceAtLeast(0)
  }
}

@JsonClass(generateAdapter = true)
data class MatchTeam(
  val teamName: String,
  val activePlayerIds: List<String>,
  val substitutePlayerIds: List<String> = emptyList(),
) {
  val allPlayerIds: List<String>
    get() = activePlayerIds + substitutePlayerIds

  val totalPlayerCount: Int
    get() = activePlayerIds.size + substitutePlayerIds.size
}

@JsonClass(generateAdapter = true)
data class Match(
  val id: String,
  val matchNumber: Int,
  val roundNumber: Int,
  val fieldNumber: Int,
  val plannedStartTime: String,
  val durationMinutes: Int,
  val teamA: MatchTeam,
  val teamB: MatchTeam,
  val activeTeamSize: Int,
  val scoreA: Int? = null,
  val scoreB: Int? = null,
  val isExtraRound: Boolean = false,
  val extraPlayerIds: List<String> = emptyList(), // In EXTRA_ROUND: spelers voor wie deze pot NIET meetelt
) {
  val hasScore: Boolean
    get() = scoreA != null && scoreB != null

  val activeOccupancyLabel: String
    get() = "$activeTeamSize tegen $activeTeamSize"
}

@JsonClass(generateAdapter = true)
data class TimerState(
  val totalSeconds: Int = 720,
  val remainingSeconds: Int = 720,
  val isRunning: Boolean = false,
  val activeRoundNumber: Int = 1,
  val activeFieldFilter: Int? = null,
)

@JsonClass(generateAdapter = true)
data class TournamentSnapshot(
  val version: Int = 1,
  val savedAtIso: String,
  val settings: TournamentSettings,
  val players: List<Player>,
  val matches: List<Match>,
  val timerState: TimerState,
  val safetyNetUsed: Boolean = false,
  val customLogoPath: String? = null,
)

data class PlayerStanding(
  val position: Int,
  val player: Player,
  val currentTeamLabel: String,
  val latestRoleIsSub: Boolean,
  val playedCounting: Int,
  val extraPlayed: Int,
  val wins: Int,
  val draws: Int,
  val losses: Int,
  val points: Int,
  val goalsFor: Int,
  val goalsAgainst: Int,
) {
  val goalDifference: Int
    get() = goalsFor - goalsAgainst
}

enum class ValidationSeverity {
  OK,
  WARNING,
  ERROR,
}

data class ValidationCheck(
  val id: String,
  val title: String,
  val detail: String,
  val severity: ValidationSeverity,
)

data class PlayerAuditEntry(
  val player: Player,
  val currentTeamLabel: String,
  val isSubstituteInLatestRound: Boolean,
  val countingMatches: Int,
  val extraMatches: Int,
  val wins: Int,
  val draws: Int,
  val losses: Int,
  val points: Int,
  val goalsFor: Int,
  val goalsAgainst: Int,
  val activeRoundDetails: List<String>,
  val substituteRoundDetails: List<String>,
  val teammateCounts: List<Pair<String, Int>>, // Partnernaam -> aantal keer samengespeeld
  val opponentCounts: List<Pair<String, Int>>, // Tegenstandernaam -> aantal keer tegen gespeeld
  val matchResultSummaries: List<String>,
)

data class MatchAuditEntry(
  val match: Match,
  val warnings: List<String>,
  val hasDuplicatePlayerInRound: Boolean,
)

data class AuditReport(
  val checks: List<ValidationCheck>,
  val teammateWarnings: List<String>,
  val opponentWarnings: List<String>,
  val distributionWarnings: List<String>,
  val duplicateWarnings: List<String>,
  val playerEntries: List<PlayerAuditEntry>,
  val matchEntries: List<MatchAuditEntry>,
)

sealed class ScheduleResult {
  data class Success(
    val matches: List<Match>,
    val safetyNetUsed: Boolean,
    val notices: List<String> = emptyList(),
  ) : ScheduleResult()

  data class Failure(
    val errorMessage: String,
  ) : ScheduleResult()
}
