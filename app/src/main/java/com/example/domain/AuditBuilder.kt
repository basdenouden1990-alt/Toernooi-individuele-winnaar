package com.example.domain

import com.example.model.AuditReport
import com.example.model.Match
import com.example.model.MatchAuditEntry
import com.example.model.Player
import com.example.model.PlayerAuditEntry
import com.example.model.TournamentSettings
import com.example.model.UnevenHandlingMode
import com.example.model.ValidationCheck
import com.example.model.ValidationSeverity

object AuditBuilder {

  fun build(
    settings: TournamentSettings,
    players: List<Player>,
    matches: List<Match>,
    safetyNetUsed: Boolean,
  ): AuditReport {
    val playerById = players.associateBy { it.id }

    val countingMatchesMap = mutableMapOf<String, Int>().apply { players.forEach { put(it.id, 0) } }
    val extraMatchesMap = mutableMapOf<String, Int>().apply { players.forEach { put(it.id, 0) } }
    val winsMap = mutableMapOf<String, Int>().apply { players.forEach { put(it.id, 0) } }
    val drawsMap = mutableMapOf<String, Int>().apply { players.forEach { put(it.id, 0) } }
    val lossesMap = mutableMapOf<String, Int>().apply { players.forEach { put(it.id, 0) } }
    val pointsMap = mutableMapOf<String, Int>().apply { players.forEach { put(it.id, 0) } }
    val gfMap = mutableMapOf<String, Int>().apply { players.forEach { put(it.id, 0) } }
    val gaMap = mutableMapOf<String, Int>().apply { players.forEach { put(it.id, 0) } }
    val latestTeamMap = mutableMapOf<String, String>()
    val latestIsSubMap = mutableMapOf<String, Boolean>()
    val activeRoundDetailsMap = mutableMapOf<String, MutableList<String>>().apply {
      players.forEach { put(it.id, mutableListOf()) }
    }
    val subRoundDetailsMap = mutableMapOf<String, MutableList<String>>().apply {
      players.forEach { put(it.id, mutableListOf()) }
    }
    val matchResultSummariesMap = mutableMapOf<String, MutableList<String>>().apply {
      players.forEach { put(it.id, mutableListOf()) }
    }

    val teammatePairCounts = mutableMapOf<Pair<String, String>, Int>()
    val opponentPairCounts = mutableMapOf<Pair<String, String>, Int>()

    val duplicateWarnings = mutableListOf<String>()
    val duplicateMatchIds = mutableSetOf<String>()

    val sortedMatches = matches.sortedWith(compareBy<Match> { it.roundNumber }.thenBy { it.fieldNumber })

    // Dubbele deelname in dezelfde ronde controleren
    sortedMatches.groupBy { it.roundNumber }.forEach { (round, roundMatches) ->
      val playerMatchTracker = mutableMapOf<String, MutableList<Match>>()
      roundMatches.forEach { match ->
        (match.teamA.allPlayerIds + match.teamB.allPlayerIds).forEach { pid ->
          playerMatchTracker.getOrPut(pid) { mutableListOf() }.add(match)
        }
      }
      playerMatchTracker.forEach { (pid, occurrences) ->
        if (occurrences.size > 1) {
          val pName = playerById[pid]?.name ?: pid
          duplicateWarnings +=
            "Ronde $round: $pName staat op ${occurrences.size} velden tegelijk (${occurrences.joinToString { "Veld ${it.fieldNumber}" }})."
          occurrences.forEach { duplicateMatchIds += it.id }
        }
      }
    }

    sortedMatches.forEach { match ->
      val extraSet = match.extraPlayerIds.toSet()

      fun processTeam(
        teamName: String,
        activeIds: List<String>,
        subIds: List<String>,
        scored: Int?,
        conceded: Int?,
      ) {
        val subSet = subIds.toSet()
        val allIds = activeIds + subIds
        allIds.forEach { pid ->
          val isSub = pid in subSet
          val isExtra = pid in extraSet
          latestTeamMap[pid] = "$teamName (R${match.roundNumber}·V${match.fieldNumber})"
          latestIsSubMap[pid] = isSub

          val roleTag =
            buildString {
              append("R${match.roundNumber} (V${match.fieldNumber}, $teamName")
              if (isSub) append(", wissel")
              if (isExtra) append(", extra")
              append(")")
            }
          if (isSub) {
            subRoundDetailsMap[pid]?.add(roleTag)
          } else {
            activeRoundDetailsMap[pid]?.add(roleTag)
          }

          if (isExtra) {
            extraMatchesMap[pid] = (extraMatchesMap[pid] ?: 0) + 1
          } else {
            countingMatchesMap[pid] = (countingMatchesMap[pid] ?: 0) + 1
          }

          if (scored != null && conceded != null) {
            val outcomeLabel =
              when {
                scored > conceded -> "Winst ($scored-$conceded)"
                scored == conceded -> "Gelijk ($scored-$conceded)"
                else -> "Verlies ($scored-$conceded)"
              }
            val prefix = if (isExtra) "R${match.roundNumber} [Extra]: " else "R${match.roundNumber}: "
            matchResultSummariesMap[pid]?.add("$prefix$outcomeLabel")

            if (!isExtra) {
              gfMap[pid] = (gfMap[pid] ?: 0) + scored
              gaMap[pid] = (gaMap[pid] ?: 0) + conceded
              when {
                scored > conceded -> {
                  winsMap[pid] = (winsMap[pid] ?: 0) + 1
                  pointsMap[pid] = (pointsMap[pid] ?: 0) + 3
                }
                scored == conceded -> {
                  drawsMap[pid] = (drawsMap[pid] ?: 0) + 1
                  pointsMap[pid] = (pointsMap[pid] ?: 0) + 1
                }
                else -> {
                  lossesMap[pid] = (lossesMap[pid] ?: 0) + 1
                }
              }
            }
          }
        }
      }

      processTeam(
        teamName = match.teamA.teamName,
        activeIds = match.teamA.activePlayerIds,
        subIds = match.teamA.substitutePlayerIds,
        scored = match.scoreA,
        conceded = match.scoreB,
      )
      processTeam(
        teamName = match.teamB.teamName,
        activeIds = match.teamB.activePlayerIds,
        subIds = match.teamB.substitutePlayerIds,
        scored = match.scoreB,
        conceded = match.scoreA,
      )

      // Teamgenoten & tegenstanders tellen
      val teamAAll = match.teamA.allPlayerIds
      val teamBAll = match.teamB.allPlayerIds
      for (team in listOf(teamAAll, teamBAll)) {
        for (i in team.indices) {
          for (j in i + 1 until team.size) {
            val key = TournamentScheduler.orderedPair(team[i], team[j])
            teammatePairCounts[key] = (teammatePairCounts[key] ?: 0) + 1
          }
        }
      }
      for (pA in teamAAll) {
        for (pB in teamBAll) {
          val key = TournamentScheduler.orderedPair(pA, pB)
          opponentPairCounts[key] = (opponentPairCounts[key] ?: 0) + 1
        }
      }
    }

    // Waarschuwingen opbouwen
    val teammateWarnings = mutableListOf<String>()
    val maxTeammatePairsAllowed = if (sortedMatches.size <= 2) 1 else 2
    teammatePairCounts.entries
      .filter { it.value > maxTeammatePairsAllowed }
      .sortedByDescending { it.value }
      .forEach { (pair, count) ->
        val n1 = playerById[pair.first]?.name ?: pair.first
        val n2 = playerById[pair.second]?.name ?: pair.second
        teammateWarnings += "$n1 en $n2 spelen $count keer samen in hetzelfde team."
      }

    val opponentWarnings = mutableListOf<String>()
    val maxOpponentPairsAllowed = if (sortedMatches.size <= 2) 1 else 2
    opponentPairCounts.entries
      .filter { it.value > maxOpponentPairsAllowed }
      .sortedByDescending { it.value }
      .forEach { (pair, count) ->
        val n1 = playerById[pair.first]?.name ?: pair.first
        val n2 = playerById[pair.second]?.name ?: pair.second
        opponentWarnings += "$n1 en $n2 spelen $count keer tegen elkaar."
      }

    val activePlayers = players.filter { !it.isWithdrawn }
    val distributionWarnings = mutableListOf<String>()
    if (activePlayers.isNotEmpty() && sortedMatches.isNotEmpty()) {
      val activeCounts = activePlayers.map { countingMatchesMap[it.id] ?: 0 }
      val minCounting = activeCounts.minOrNull() ?: 0
      val maxCounting = activeCounts.maxOrNull() ?: 0
      if (maxCounting - minCounting > 0) {
        distributionWarnings +=
          "Wedstrijdaantallen onder actieve spelers variëren van $minCounting tot $maxCounting (bijv. door later ingestroomde deelnemers)."
      }
      if (settings.unevenMode == UnevenHandlingMode.SUBSTITUTES) {
        val minSubs = activePlayers.minOf { subRoundDetailsMap[it.id]?.size ?: 0 }
        val maxSubs = activePlayers.maxOf { subRoundDetailsMap[it.id]?.size ?: 0 }
        if (maxSubs - minSubs > 1) {
          distributionWarnings +=
            "Wisselbeurten verschillen meer dan 1 tussen actieve spelers (minimaal $minSubs, maximaal $maxSubs)."
        }
      }
    }

    // Validatiechecks opstellen
    val checks = buildChecks(
      settings = settings,
      players = players,
      matches = sortedMatches,
      safetyNetUsed = safetyNetUsed,
      duplicateWarnings = duplicateWarnings,
      countingMatchesMap = countingMatchesMap,
      extraMatchesMap = extraMatchesMap,
    )

    // Speler-audit entries
    val playerEntries =
      players.map { player ->
        val mates =
          teammatePairCounts.entries
            .filter { it.key.first == player.id || it.key.second == player.id }
            .map {
              val otherId = if (it.key.first == player.id) it.key.second else it.key.first
              (playerById[otherId]?.name ?: otherId) to it.value
            }
            .sortedWith(compareByDescending<Pair<String, Int>> { it.second }.thenBy { it.first })

        val opps =
          opponentPairCounts.entries
            .filter { it.key.first == player.id || it.key.second == player.id }
            .map {
              val otherId = if (it.key.first == player.id) it.key.second else it.key.first
              (playerById[otherId]?.name ?: otherId) to it.value
            }
            .sortedWith(compareByDescending<Pair<String, Int>> { it.second }.thenBy { it.first })

        PlayerAuditEntry(
          player = player,
          currentTeamLabel = latestTeamMap[player.id] ?: "Nog niet ingedeeld",
          isSubstituteInLatestRound = latestIsSubMap[player.id] ?: false,
          countingMatches = countingMatchesMap[player.id] ?: 0,
          extraMatches = extraMatchesMap[player.id] ?: 0,
          wins = winsMap[player.id] ?: 0,
          draws = drawsMap[player.id] ?: 0,
          losses = lossesMap[player.id] ?: 0,
          points = pointsMap[player.id] ?: 0,
          goalsFor = gfMap[player.id] ?: 0,
          goalsAgainst = gaMap[player.id] ?: 0,
          activeRoundDetails = activeRoundDetailsMap[player.id].orEmpty(),
          substituteRoundDetails = subRoundDetailsMap[player.id].orEmpty(),
          teammateCounts = mates,
          opponentCounts = opps,
          matchResultSummaries = matchResultSummariesMap[player.id].orEmpty(),
        )
      }

    // Wedstrijd-audit entries
    val matchEntries =
      sortedMatches.map { match ->
        val mWarnings = mutableListOf<String>()
        val hasDup = match.id in duplicateMatchIds
        if (hasDup) {
          mWarnings += "Dubbele spelerdeelname in ronde ${match.roundNumber}."
        }
        val avgA = match.teamA.allPlayerIds.mapNotNull { playerById[it]?.level }.average()
        val avgB = match.teamB.allPlayerIds.mapNotNull { playerById[it]?.level }.average()
        if (!avgA.isNaN() && !avgB.isNaN() && kotlin.math.abs(avgA - avgB) > 1.0) {
          mWarnings +=
            "Niveauverschil is relatief groot (${"%.1f".format(avgA)} tegen ${"%.1f".format(avgB)})."
        }
        if (match.isExtraRound) {
          mWarnings += "Bevat extra spelers (${match.extraPlayerIds.size}) voor wie deze wedstrijd niet meetelt."
        }
        MatchAuditEntry(
          match = match,
          warnings = mWarnings,
          hasDuplicatePlayerInRound = hasDup,
        )
      }

    return AuditReport(
      checks = checks,
      teammateWarnings = teammateWarnings,
      opponentWarnings = opponentWarnings,
      distributionWarnings = distributionWarnings,
      duplicateWarnings = duplicateWarnings,
      playerEntries = playerEntries,
      matchEntries = matchEntries,
    )
  }

  private fun buildChecks(
    settings: TournamentSettings,
    players: List<Player>,
    matches: List<Match>,
    safetyNetUsed: Boolean,
    duplicateWarnings: List<String>,
    countingMatchesMap: Map<String, Int>,
    extraMatchesMap: Map<String, Int>,
  ): List<ValidationCheck> {
    val checks = mutableListOf<ValidationCheck>()
    val inputErrors = TournamentValidator.validateSettingsAndPlayers(settings, players)

    checks +=
      if (inputErrors.isEmpty()) {
        ValidationCheck(
          id = "settings",
          title = "Instellingen & spelersaantal",
          detail = "${players.size} spelers geldig voor teamgrootte ${settings.teamSize} (${settings.teamSize} tegen ${settings.teamSize}).",
          severity = ValidationSeverity.OK,
        )
      } else {
        ValidationCheck(
          id = "settings",
          title = "Instellingen & spelersaantal",
          detail = inputErrors.first(),
          severity = ValidationSeverity.ERROR,
        )
      }

    if (matches.isEmpty()) {
      checks +=
        ValidationCheck(
          id = "schedule_present",
          title = "Speelschema",
          detail = "Er is nog geen speelschema gegenereerd.",
          severity = ValidationSeverity.WARNING,
        )
      return checks
    }

    checks +=
      if (duplicateWarnings.isEmpty()) {
        ValidationCheck(
          id = "duplicates",
          title = "Geen dubbele deelname",
          detail = "Geen enkele speler staat in dezelfde ronde op meerdere velden.",
          severity = ValidationSeverity.OK,
        )
      } else {
        ValidationCheck(
          id = "duplicates",
          title = "Dubbele deelname gedetecteerd",
          detail = duplicateWarnings.first(),
          severity = ValidationSeverity.ERROR,
        )
      }

    val activeSizesValid =
      matches.all {
        it.teamA.activePlayerIds.size == settings.teamSize &&
          it.teamB.activePlayerIds.size == settings.teamSize
      }
    checks +=
      ValidationCheck(
        id = "active_occupancy",
        title = "Actieve wedstrijdbezetting",
        detail =
          if (activeSizesValid) {
            "Alle ${matches.size} wedstrijden behouden exact ${settings.teamSize} tegen ${settings.teamSize} actieve spelers."
          } else {
            "Een of meer wedstrijden wijken af van ${settings.teamSize} actieve spelers."
          },
        severity = if (activeSizesValid) ValidationSeverity.OK else ValidationSeverity.ERROR,
      )

    if (settings.unevenMode == UnevenHandlingMode.SUBSTITUTES) {
      val noExtra = matches.none { it.isExtraRound || it.extraPlayerIds.isNotEmpty() }
      checks +=
        ValidationCheck(
          id = "no_extra_in_subs",
          title = "Geen extra wedstrijden in wisselmodus",
          detail =
            if (noExtra) {
              "Alle wedstrijden zijn regulier; geen enkele speler heeft een extra wedstrijd."
            } else {
              "Onverwachte extra wedstrijd aangetroffen in wisselmodus."
            },
          severity = if (noExtra) ValidationSeverity.OK else ValidationSeverity.ERROR,
        )

      val activePlayersList = players.filter { !it.isWithdrawn }
      val activeCounts = activePlayersList.map { countingMatchesMap[it.id] ?: 0 }
      val minCounting = activeCounts.minOrNull() ?: 0
      val maxCounting = activeCounts.maxOrNull() ?: 0
      val equalCounts = minCounting == maxCounting
      val withdrawnCount = players.count { it.isWithdrawn }
      checks +=
        ValidationCheck(
          id = "equal_matches_in_subs",
          title = "Gelijk aantal wedstrijden",
          detail =
            when {
              equalCounts && withdrawnCount == 0 ->
                "Alle ${activePlayersList.size} spelers spelen exact $minCounting wedstrijd(en)."
              equalCounts ->
                "Alle ${activePlayersList.size} actieve spelers spelen exact $minCounting wedstrijd(en) ($withdrawnCount uitgeschreven)."
              else ->
                "Actieve spelers spelen $minCounting tot $maxCounting wedstrijd(en) (aangepast door tussentijdse wijziging)."
            },
          severity = if (equalCounts) ValidationSeverity.OK else ValidationSeverity.WARNING,
        )

      val maxSubUsed = matches.maxOfOrNull { maxOf(it.teamA.substitutePlayerIds.size, it.teamB.substitutePlayerIds.size) } ?: 0
      val subLimitOk =
        maxSubUsed <= settings.maxSubstitutesPerTeam ||
          (settings.allowSafetyNetSubstitute && safetyNetUsed && maxSubUsed <= settings.maxSubstitutesPerTeam + 1)
      checks +=
        ValidationCheck(
          id = "sub_limit",
          title = "Wissellimiet per team",
          detail =
            when {
              safetyNetUsed -> "Vangnet gebruikt: maximaal $maxSubUsed wissel(s) per team ingezet."
              subLimitOk -> "Maximaal $maxSubUsed wissel(s) per team gebruikt (limiet: ${settings.maxSubstitutesPerTeam})."
              else -> "Wissellimiet overschreden ($maxSubUsed > ${settings.maxSubstitutesPerTeam})."
            },
          severity =
            when {
              !subLimitOk -> ValidationSeverity.ERROR
              safetyNetUsed -> ValidationSeverity.WARNING
              else -> ValidationSeverity.OK
            },
        )
    } else {
      val noSubs = matches.all { it.teamA.substitutePlayerIds.isEmpty() && it.teamB.substitutePlayerIds.isEmpty() }
      checks +=
        ValidationCheck(
          id = "no_subs_in_extra",
          title = "Geen wisselspelers in extra-rondemodus",
          detail =
            if (noSubs) {
              "Wisselspelers zijn uitgeschakeld (0 wissels per team)."
            } else {
              "Er staan wisselspelers in het schema terwijl extra-rondemodus actief is."
            },
          severity = if (noSubs) ValidationSeverity.OK else ValidationSeverity.ERROR,
        )

      val maxExtraPlayed = extraMatchesMap.values.maxOrNull() ?: 0
      val extraOk = maxExtraPlayed <= 1
      checks +=
        ValidationCheck(
          id = "extra_cap",
          title = "Limiet extra wedstrijden",
          detail =
            if (extraOk) {
              "Maximaal $maxExtraPlayed extra wedstrijd per speler (bovengrens 1 gerespecteerd)."
            } else {
              "Een speler heeft $maxExtraPlayed extra wedstrijden (meer dan maximum 1)."
            },
          severity = if (extraOk) ValidationSeverity.OK else ValidationSeverity.ERROR,
        )
    }

    return checks
  }
}
