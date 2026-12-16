package com.example.domain

import com.example.model.Match
import com.example.model.MatchTeam
import com.example.model.Player
import com.example.model.ScheduleResult
import com.example.model.TournamentSettings
import com.example.model.UnevenHandlingMode
import java.util.UUID
import kotlin.math.abs
import kotlin.random.Random

object TournamentScheduler {

  fun generateSchedule(
    settings: TournamentSettings,
    players: List<Player>,
    seed: Long = System.currentTimeMillis(),
  ): ScheduleResult {
    val normalizedSettings =
      when (settings.unevenMode) {
        UnevenHandlingMode.EXTRA_ROUND ->
          settings.copy(
            maxSubstitutesPerTeam = 0,
            maxExtraMatchesPerPlayer = settings.maxExtraMatchesPerPlayer.coerceIn(0, 1),
          )
        UnevenHandlingMode.SUBSTITUTES ->
          settings.copy(
            maxExtraMatchesPerPlayer = 0,
            maxSubstitutesPerTeam = settings.maxSubstitutesPerTeam,
          )
      }

    val validationErrors = TournamentValidator.validateSettingsAndPlayers(normalizedSettings, players)
    if (validationErrors.isNotEmpty()) {
      return ScheduleResult.Failure(validationErrors.first())
    }

    val candidateCount = 5
    var bestResult: ScheduleResult.Success? = null
    var bestQuality = Double.POSITIVE_INFINITY

    for (offset in 0 until candidateCount) {
      val candidateSeed = seed + offset * 7919L
      val attempt =
        when (normalizedSettings.unevenMode) {
          UnevenHandlingMode.SUBSTITUTES ->
            generateSubstitutesScheduleSingle(normalizedSettings, players, candidateSeed)
          UnevenHandlingMode.EXTRA_ROUND ->
            generateExtraRoundScheduleSingle(normalizedSettings, players, candidateSeed)
        }
      when (attempt) {
        is ScheduleResult.Failure -> return attempt
        is ScheduleResult.Success -> {
          val score = evaluateWholeScheduleQuality(players, attempt.matches)
          if (score < bestQuality) {
            bestQuality = score
            bestResult = attempt
          }
        }
      }
    }

    return bestResult ?: ScheduleResult.Failure("Kon geen geldig speelschema genereren.")
  }

  private fun evaluateWholeScheduleQuality(players: List<Player>, matches: List<Match>): Double {
    val levelMap = players.associate { it.id to it.level }
    val mateCounts = mutableMapOf<Pair<String, String>, Int>()
    val oppCounts = mutableMapOf<Pair<String, String>, Int>()
    val subCounts = mutableMapOf<String, Int>().apply { players.forEach { put(it.id, 0) } }

    var sumLevelDiff = 0.0
    var maxLevelDiff = 0.0

    for (m in matches) {
      val aAll = m.teamA.allPlayerIds
      val bAll = m.teamB.allPlayerIds
      m.teamA.substitutePlayerIds.forEach { subCounts[it] = (subCounts[it] ?: 0) + 1 }
      m.teamB.substitutePlayerIds.forEach { subCounts[it] = (subCounts[it] ?: 0) + 1 }

      val avgA = aAll.mapNotNull { levelMap[it] }.average()
      val avgB = bAll.mapNotNull { levelMap[it] }.average()
      if (!avgA.isNaN() && !avgB.isNaN()) {
        val diff = abs(avgA - avgB)
        sumLevelDiff += diff
        if (diff > maxLevelDiff) maxLevelDiff = diff
      }

      for (team in listOf(aAll, bAll)) {
        for (i in team.indices) {
          for (j in i + 1 until team.size) {
            val k = orderedPair(team[i], team[j])
            mateCounts[k] = (mateCounts[k] ?: 0) + 1
          }
        }
      }
      for (a in aAll) {
        for (b in bAll) {
          val k = orderedPair(a, b)
          oppCounts[k] = (oppCounts[k] ?: 0) + 1
        }
      }
    }

    val mate3Plus = mateCounts.values.sumOf { if (it >= 3) (it - 2) * (it - 2) else 0 }
    val opp3Plus = oppCounts.values.sumOf { if (it >= 3) (it - 2) * (it - 2) else 0 }
    val mate2 = mateCounts.values.count { it == 2 }
    val opp2 = oppCounts.values.count { it == 2 }
    val subSpread = (subCounts.values.maxOrNull() ?: 0) - (subCounts.values.minOrNull() ?: 0)

    return (mate3Plus + opp3Plus) * 10_000.0 +
      mate2 * 14.0 +
      opp2 * 10.0 +
      maxOf(0, subSpread - 1) * 800.0 +
      sumLevelDiff * 8.0 +
      maxLevelDiff * 50.0
  }

  private fun ceilDiv(a: Int, b: Int): Int = (a + b - 1) / b

  private fun generateSubstitutesScheduleSingle(
    settings: TournamentSettings,
    players: List<Player>,
    seed: Long,
  ): ScheduleResult {
    val random = Random(seed)
    val n = players.size
    val teamSize = settings.teamSize
    val matchMin = teamSize * 2
    val maxFieldsByPlayers = n / matchMin
    val fieldsPerRound = minOf(settings.fieldCount, maxFieldsByPlayers).coerceAtLeast(1)
    val activeSlotsPerFullRound = fieldsPerRound * matchMin
    val teamCountPerFullRound = fieldsPerRound * 2

    val maxSubsBase = settings.maxSubstitutesPerTeam
    val baseFullRoundCap = activeSlotsPerFullRound + teamCountPerFullRound * maxSubsBase
    val safetyMaxSubs = maxSubsBase + if (settings.allowSafetyNetSubstitute) 1 else 0
    val safetyFullRoundCap = activeSlotsPerFullRound + teamCountPerFullRound * safetyMaxSubs

    data class RoundMatchSpec(
      val subsPerTeam: List<Int>,
      val participantCount: Int,
    )

    val roundSpecs: List<RoundMatchSpec>
    val notices = mutableListOf<String>()
    var effMaxSubs = maxSubsBase

    if (n <= safetyFullRoundCap) {
      // Alle n spelers passen in elke ronde: iedereen speelt exact countingRounds wedstrijden
      if (n > baseFullRoundCap) {
        effMaxSubs = safetyMaxSubs
      }
      val subsNeededPerRound = (n - activeSlotsPerFullRound).coerceAtLeast(0)
      val subsPerTeam = distributeSubstitutesAcrossTeams(teamCountPerFullRound, subsNeededPerRound)
      roundSpecs = List(settings.countingRounds) { RoundMatchSpec(subsPerTeam, n) }

      if (subsNeededPerRound == 0 && n == activeSlotsPerFullRound) {
        notices += "Alle $n spelers passen precies zonder wisselspelers ($teamSize tegen $teamSize)."
      }
    } else {
      // Er zijn meer spelers dan in één ronde op de velden passen.
      // Plan exact M wedstrijden verdeeld over R rondes zodat IEDERE speler exact countingRounds speelt.
      val targetMatchesPerPlayer = settings.countingRounds
      val totalSlotsNeeded = n * targetMatchesPerPlayer

      val matchMaxBase = (teamSize + maxSubsBase) * 2
      val mMinBase = ceilDiv(totalSlotsNeeded, matchMaxBase)
      val mMax = totalSlotsNeeded / matchMin

      val matchMaxSafety = (teamSize + safetyMaxSubs) * 2
      val mMinSafety = ceilDiv(totalSlotsNeeded, matchMaxSafety)

      val mMin: Int
      if (mMinBase <= mMax &&
        (!settings.allowSafetyNetSubstitute || ceilDiv(mMinBase, fieldsPerRound) <= ceilDiv(mMinSafety, fieldsPerRound))
      ) {
        effMaxSubs = maxSubsBase
        mMin = mMinBase
      } else if (settings.allowSafetyNetSubstitute && mMinSafety <= mMax) {
        effMaxSubs = safetyMaxSubs
        mMin = mMinSafety
      } else {
        return ScheduleResult.Failure(
          "Met $n spelers, teamgrootte $teamSize en maximaal $safetyMaxSubs wissel(s) per team kan in de wisselmodus niet iedereen exact $targetMatchesPerPlayer wedstrijd(en) spelen. Verhoog het aantal wissels (of schakel het vangnet in), pas het aantal rondes aan of kies Optie 1 (Extra ronde).",
        )
      }

      val minRounds = ceilDiv(mMin, fieldsPerRound)
      // Kies maximale M binnen minRounds zodat er zo min mogelijk onnodige wissels per wedstrijd zijn
      val totalMatches = minOf(mMax, minRounds * fieldsPerRound)

      val baseSize = totalSlotsNeeded / totalMatches
      val sizeRemainder = totalSlotsNeeded % totalMatches
      val matchSizes = List(totalMatches) { idx -> baseSize + if (idx < sizeRemainder) 1 else 0 }

      val baseMatchesInRound = totalMatches / minRounds
      val roundMatchesRemainder = totalMatches % minRounds
      val matchesInEachRound =
        List(minRounds) { r -> baseMatchesInRound + if (r < roundMatchesRemainder) 1 else 0 }

      var cursor = 0
      roundSpecs =
        matchesInEachRound.map { mCount ->
          val subsList = mutableListOf<Int>()
          var sumParticipants = 0
          for (f in 0 until mCount) {
            val size = matchSizes[cursor + f]
            sumParticipants += size
            val subsNeeded = (size - matchMin).coerceAtLeast(0)
            val subsA = subsNeeded / 2 + if (subsNeeded % 2 == 1 && (cursor + f) % 2 == 0) 1 else 0
            val subsB = subsNeeded - subsA
            subsList += subsA
            subsList += subsB
          }
          cursor += mCount
          RoundMatchSpec(subsPerTeam = subsList, participantCount = sumParticipants)
        }

      notices +=
        "Met $fieldsPerRound veld(en) en $n spelers zijn de wedstrijden verdeeld over $minRounds rondes zodat iedere speler exact $targetMatchesPerPlayer wedstrijd(en) speelt."
    }

    val totalRounds = roundSpecs.size
    val matchDuration = settings.effectiveMatchDurationMinutes(totalRounds)
    val transitionPerRound = settings.effectiveTransitionPerRoundMinutes(totalRounds)

    val countingPlayed = mutableMapOf<String, Int>().apply { players.forEach { put(it.id, 0) } }
    val subPlayed = mutableMapOf<String, Int>().apply { players.forEach { put(it.id, 0) } }
    val teammateCounts = mutableMapOf<Pair<String, String>, Int>()
    val opponentCounts = mutableMapOf<Pair<String, String>, Int>()

    val matches = mutableListOf<Match>()
    var matchCounter = 1
    var maxSubsActuallyUsed = 0

    for (roundIndex in 0 until totalRounds) {
      val roundNumber = roundIndex + 1
      val spec = roundSpecs[roundIndex]
      val fieldsThisRound = spec.subsPerTeam.size / 2
      val startTime =
        TournamentValidator.formatRoundStartTime(
          firstRoundStartTime = settings.firstRoundStartTime,
          roundIndexZeroBased = roundIndex,
          matchDurationMinutes = matchDuration,
          transitionPerRoundMinutes = transitionPerRound,
        )

      // Selecteer de spelers met de minste wedstrijden tot nu toe (garandeert gelijke aantallen)
      val selectedPlayers =
        players
          .shuffled(random)
          .sortedWith(
            compareBy<Player> { countingPlayed[it.id] ?: 0 }
              .thenBy { subPlayed[it.id] ?: 0 },
          )
          .take(spec.participantCount)

      val builtTeams =
        buildOptimizedRoundTeams(
          selectedPlayers = selectedPlayers,
          fieldsPerRound = fieldsThisRound,
          teamSize = teamSize,
          subsPerTeam = spec.subsPerTeam,
          subPlayed = subPlayed,
          teammateCounts = teammateCounts,
          opponentCounts = opponentCounts,
          random = random,
        )

      for (fieldIdx in 0 until fieldsThisRound) {
        val teamA = builtTeams[fieldIdx * 2]
        val teamB = builtTeams[fieldIdx * 2 + 1]
        maxSubsActuallyUsed = maxOf(maxSubsActuallyUsed, teamA.subs.size, teamB.subs.size)

        matches +=
          Match(
            id = UUID.randomUUID().toString(),
            matchNumber = matchCounter++,
            roundNumber = roundNumber,
            fieldNumber = fieldIdx + 1,
            plannedStartTime = startTime,
            durationMinutes = matchDuration,
            teamA = teamA.toMatchTeam("Team A"),
            teamB = teamB.toMatchTeam("Team B"),
            activeTeamSize = teamSize,
            isExtraRound = false,
            extraPlayerIds = emptyList(),
          )

        (teamA.all + teamB.all).forEach { p ->
          countingPlayed[p.id] = (countingPlayed[p.id] ?: 0) + 1
        }
        (teamA.subs + teamB.subs).forEach { p ->
          subPlayed[p.id] = (subPlayed[p.id] ?: 0) + 1
        }
        recordPairHistory(teamA.all, teamB.all, teammateCounts, opponentCounts)
      }
    }

    val safetyNetUsed = maxSubsActuallyUsed > maxSubsBase
    if (safetyNetUsed) {
      notices.add(
        0,
        "Extra wissel als vangnet toegepast (maximaal $maxSubsActuallyUsed wissel(s) per team) om alle spelers eerlijk in te delen.",
      )
    }

    return ScheduleResult.Success(
      matches = matches,
      safetyNetUsed = safetyNetUsed,
      notices = notices,
    )
  }

  private fun generateExtraRoundScheduleSingle(
    settings: TournamentSettings,
    players: List<Player>,
    seed: Long,
  ): ScheduleResult {
    val random = Random(seed)
    val n = players.size
    val teamSize = settings.teamSize
    val maxFieldsByPlayers = n / (teamSize * 2)
    val fieldsPerRound = minOf(settings.fieldCount, maxFieldsByPlayers).coerceAtLeast(1)
    val slotsPerRound = fieldsPerRound * teamSize * 2

    val countingPlayed = mutableMapOf<String, Int>().apply { players.forEach { put(it.id, 0) } }
    val extraPlayed = mutableMapOf<String, Int>().apply { players.forEach { put(it.id, 0) } }
    val teammateCounts = mutableMapOf<Pair<String, String>, Int>()
    val opponentCounts = mutableMapOf<Pair<String, String>, Int>()

    data class PlannedRound(
      val isExtraRound: Boolean,
      val fieldMatchSpecs: List<Pair<List<Player>, List<Player>>>,
      val extraIds: Set<String>,
    )

    val plannedRounds = mutableListOf<PlannedRound>()

    // Fase 1: Reguliere meetellende rondes
    for (roundIndex in 0 until settings.countingRounds) {
      val selectedPlayers =
        players
          .shuffled(random)
          .sortedBy { countingPlayed[it.id] ?: 0 }
          .take(slotsPerRound)

      val zeroSubs = List(fieldsPerRound * 2) { 0 }
      val builtTeams =
        buildOptimizedRoundTeams(
          selectedPlayers = selectedPlayers,
          fieldsPerRound = fieldsPerRound,
          teamSize = teamSize,
          subsPerTeam = zeroSubs,
          subPlayed = emptyMap(),
          teammateCounts = teammateCounts,
          opponentCounts = opponentCounts,
          random = random,
        )

      val fieldPairs =
        (0 until fieldsPerRound).map { f ->
          builtTeams[f * 2].active to builtTeams[f * 2 + 1].active
        }

      fieldPairs.forEach { (a, b) ->
        (a + b).forEach { p -> countingPlayed[p.id] = (countingPlayed[p.id] ?: 0) + 1 }
        recordPairHistory(a, b, teammateCounts, opponentCounts)
      }

      plannedRounds +=
        PlannedRound(
          isExtraRound = false,
          fieldMatchSpecs = fieldPairs,
          extraIds = emptySet(),
        )
    }

    // Fase 2: Eventuele extra ronde(s) zodat achterblijvende spelers gelijk kunnen komen
    val targetCounting = countingPlayed.values.maxOrNull() ?: settings.countingRounds
    val maxExtra = settings.maxExtraMatchesPerPlayer.coerceIn(0, 1)
    val notices = mutableListOf<String>()

    var safetyIterations = 0
    while (safetyIterations < settings.countingRounds + 3) {
      safetyIterations++
      val laggingPlayers = players.filter { (countingPlayed[it.id] ?: 0) < targetCounting }
      if (laggingPlayers.isEmpty()) break

      val eligibleExtras =
        players.filter {
          (countingPlayed[it.id] ?: 0) >= targetCounting && (extraPlayed[it.id] ?: 0) < maxExtra
        }

      val totalAvailableForExtraRound = laggingPlayers.size + eligibleExtras.size
      if (totalAvailableForExtraRound < teamSize * 2) {
        notices +=
          "Niet alle spelers konden op exact $targetCounting reguliere wedstrijden worden gebracht binnen de limiet van maximaal $maxExtra extra wedstrijd per speler."
        break
      }

      val possibleMatchesInExtra = minOf(fieldsPerRound, totalAvailableForExtraRound / (teamSize * 2))
      val slotsInExtra = possibleMatchesInExtra * teamSize * 2

      val chosenLagging =
        laggingPlayers.shuffled(random).sortedBy { countingPlayed[it.id] ?: 0 }.take(slotsInExtra)
      val neededFillers = (slotsInExtra - chosenLagging.size).coerceAtLeast(0)
      val chosenFillers =
        eligibleExtras.shuffled(random).sortedBy { extraPlayed[it.id] ?: 0 }.take(neededFillers)

      val selectedPlayers = chosenLagging + chosenFillers
      val extraIdsInRound = chosenFillers.map { it.id }.toSet()

      val zeroSubs = List(possibleMatchesInExtra * 2) { 0 }
      val builtTeams =
        buildOptimizedRoundTeams(
          selectedPlayers = selectedPlayers,
          fieldsPerRound = possibleMatchesInExtra,
          teamSize = teamSize,
          subsPerTeam = zeroSubs,
          subPlayed = emptyMap(),
          teammateCounts = teammateCounts,
          opponentCounts = opponentCounts,
          random = random,
        )

      val fieldPairs =
        (0 until possibleMatchesInExtra).map { f ->
          builtTeams[f * 2].active to builtTeams[f * 2 + 1].active
        }

      fieldPairs.forEach { (a, b) ->
        (a + b).forEach { p ->
          if (p.id in extraIdsInRound) {
            extraPlayed[p.id] = (extraPlayed[p.id] ?: 0) + 1
          } else {
            countingPlayed[p.id] = (countingPlayed[p.id] ?: 0) + 1
          }
        }
        recordPairHistory(a, b, teammateCounts, opponentCounts)
      }

      plannedRounds +=
        PlannedRound(
          isExtraRound = extraIdsInRound.isNotEmpty(),
          fieldMatchSpecs = fieldPairs,
          extraIds = extraIdsInRound,
        )
    }

    val totalRoundsGenerated = plannedRounds.size.coerceAtLeast(1)
    val matchDuration = settings.effectiveMatchDurationMinutes(totalRoundsGenerated)
    val transitionPerRound = settings.effectiveTransitionPerRoundMinutes(totalRoundsGenerated)

    val matches = mutableListOf<Match>()
    var matchCounter = 1
    plannedRounds.forEachIndexed { roundIdx, roundSpec ->
      val roundNumber = roundIdx + 1
      val startTime =
        TournamentValidator.formatRoundStartTime(
          firstRoundStartTime = settings.firstRoundStartTime,
          roundIndexZeroBased = roundIdx,
          matchDurationMinutes = matchDuration,
          transitionPerRoundMinutes = transitionPerRound,
        )
      roundSpec.fieldMatchSpecs.forEachIndexed { fieldIdx, (teamAPlayers, teamBPlayers) ->
        val idsInMatch = (teamAPlayers + teamBPlayers).map { it.id }.toSet()
        val matchExtraIds = roundSpec.extraIds.intersect(idsInMatch).toList()
        matches +=
          Match(
            id = UUID.randomUUID().toString(),
            matchNumber = matchCounter++,
            roundNumber = roundNumber,
            fieldNumber = fieldIdx + 1,
            plannedStartTime = startTime,
            durationMinutes = matchDuration,
            teamA = MatchTeam("Team A", teamAPlayers.map { it.id }, emptyList()),
            teamB = MatchTeam("Team B", teamBPlayers.map { it.id }, emptyList()),
            activeTeamSize = teamSize,
            isExtraRound = matchExtraIds.isNotEmpty(),
            extraPlayerIds = matchExtraIds,
          )
      }
    }

    if (plannedRounds.size > settings.countingRounds) {
      notices +=
        "Er is ${plannedRounds.size - settings.countingRounds} extra ronde ingepland zodat spelers met minder reguliere wedstrijden eerlijk kunnen inhalen."
    }

    return ScheduleResult.Success(
      matches = matches,
      safetyNetUsed = false,
      notices = notices,
    )
  }

  private fun distributeSubstitutesAcrossTeams(teamCount: Int, totalSubs: Int): List<Int> {
    if (totalSubs <= 0 || teamCount <= 0) return List(teamCount) { 0 }
    val base = totalSubs / teamCount
    val remainder = totalSubs % teamCount
    return List(teamCount) { idx -> base + if (idx < remainder) 1 else 0 }
  }

  private data class MutableTeamSlot(
    val active: MutableList<Player>,
    val subs: MutableList<Player>,
  ) {
    val all: List<Player>
      get() = active + subs

    fun toMatchTeam(name: String): MatchTeam =
      MatchTeam(
        teamName = name,
        activePlayerIds = active.map { it.id },
        substitutePlayerIds = subs.map { it.id },
      )
  }

  private fun buildOptimizedRoundTeams(
    selectedPlayers: List<Player>,
    fieldsPerRound: Int,
    teamSize: Int,
    subsPerTeam: List<Int>,
    subPlayed: Map<String, Int>,
    teammateCounts: Map<Pair<String, String>, Int>,
    opponentCounts: Map<Pair<String, String>, Int>,
    random: Random,
  ): List<MutableTeamSlot> {
    val sCount = selectedPlayers.size
    val totalTeams = fieldsPerRound * 2
    val totalSubs = subsPerTeam.sum()

    val indexOfId = HashMap<String, Int>(sCount * 2)
    val levels = IntArray(sCount)
    selectedPlayers.forEachIndexed { idx, player ->
      indexOfId[player.id] = idx
      levels[idx] = player.level
    }

    val mateHist = IntArray(sCount * sCount)
    val oppHist = IntArray(sCount * sCount)
    for (i in 0 until sCount) {
      val idA = selectedPlayers[i].id
      for (j in i + 1 until sCount) {
        val pair = orderedPair(idA, selectedPlayers[j].id)
        val mc = teammateCounts[pair] ?: 0
        val oc = opponentCounts[pair] ?: 0
        mateHist[i * sCount + j] = mc
        mateHist[j * sCount + i] = mc
        oppHist[i * sCount + j] = oc
        oppHist[j * sCount + i] = oc
      }
    }

    fun matePenalty(prev: Int): Double =
      when (prev) {
        0 -> 0.0
        1 -> 18.0
        2 -> 240.0
        else -> prev * prev * 200.0
      }

    fun oppPenalty(prev: Int): Double =
      when (prev) {
        0 -> 0.0
        1 -> 14.0
        2 -> 220.0
        else -> prev * prev * 180.0
      }

    var bestTeamsActive: Array<IntArray>? = null
    var bestTeamsSubs: Array<IntArray>? = null
    var bestTotalScore = Double.POSITIVE_INFINITY

    val restarts = 4
    for (restart in 0 until restarts) {
      // Kies wisselrollen eerst voor spelers met minste wisselbeurten tot nu toe
      val orderedIndices =
        (0 until sCount)
          .shuffled(random)
          .sortedBy { subPlayed[selectedPlayers[it].id] ?: 0 }

      val subPool = orderedIndices.take(totalSubs).toMutableList()
      val activePool = orderedIndices.drop(totalSubs).toMutableList()

      if (restart == 0) {
        activePool.sortByDescending { levels[it] }
        subPool.sortByDescending { levels[it] }
      } else if (restart == 1) {
        activePool.sortBy { levels[it] }
        subPool.sortBy { levels[it] }
      } else {
        activePool.shuffle(random)
        subPool.shuffle(random)
      }

      val tActive = Array(totalTeams) { IntArray(teamSize) }
      val tActiveFill = IntArray(totalTeams)
      val tSubs = Array(totalTeams) { t -> IntArray(subsPerTeam[t]) }
      val tSubsFill = IntArray(totalTeams)

      var actIdx = 0
      var forward = restart % 2 == 0
      while (actIdx < activePool.size) {
        val order = if (forward) (0 until totalTeams) else (totalTeams - 1 downTo 0)
        var placedAny = false
        for (t in order) {
          if (tActiveFill[t] < teamSize && actIdx < activePool.size) {
            tActive[t][tActiveFill[t]++] = activePool[actIdx++]
            placedAny = true
          }
        }
        if (!placedAny) break
        forward = !forward
      }

      var subIdx = 0
      for (t in 0 until totalTeams) {
        while (tSubsFill[t] < subsPerTeam[t] && subIdx < subPool.size) {
          tSubs[t][tSubsFill[t]++] = subPool[subIdx++]
        }
      }

      val combinedA = IntArray(teamSize + (subsPerTeam.maxOrNull() ?: 0))
      val combinedB = IntArray(teamSize + (subsPerTeam.maxOrNull() ?: 0))

      fun fieldPenalty(f: Int): Double {
        val tA = f * 2
        val tB = f * 2 + 1
        var lenA = 0
        var sumA = 0
        for (k in 0 until teamSize) {
          val p = tActive[tA][k]
          combinedA[lenA++] = p
          sumA += levels[p]
        }
        for (k in 0 until tSubs[tA].size) {
          val p = tSubs[tA][k]
          combinedA[lenA++] = p
          sumA += levels[p]
        }

        var lenB = 0
        var sumB = 0
        for (k in 0 until teamSize) {
          val p = tActive[tB][k]
          combinedB[lenB++] = p
          sumB += levels[p]
        }
        for (k in 0 until tSubs[tB].size) {
          val p = tSubs[tB][k]
          combinedB[lenB++] = p
          sumB += levels[p]
        }

        val avgA = if (lenA > 0) sumA.toDouble() / lenA else 0.0
        val avgB = if (lenB > 0) sumB.toDouble() / lenB else 0.0
        val diffAvg = abs(avgA - avgB)
        var pen = diffAvg * 18.0 + abs(sumA - sumB) * 3.5
        if (diffAvg > 0.5) {
          pen += (diffAvg - 0.5) * 45.0
        }

        for (i in 0 until lenA) {
          val row = combinedA[i] * sCount
          for (j in i + 1 until lenA) {
            val prev = mateHist[row + combinedA[j]]
            if (prev > 0) pen += matePenalty(prev)
          }
        }
        for (i in 0 until lenB) {
          val row = combinedB[i] * sCount
          for (j in i + 1 until lenB) {
            val prev = mateHist[row + combinedB[j]]
            if (prev > 0) pen += matePenalty(prev)
          }
        }
        for (i in 0 until lenA) {
          val row = combinedA[i] * sCount
          for (j in 0 until lenB) {
            val prev = oppHist[row + combinedB[j]]
            if (prev > 0) pen += oppPenalty(prev)
          }
        }
        return pen
      }

      fun runTwoOptPass(): Boolean {
        var improved = false
        for (t1 in 0 until totalTeams) {
          val f1 = t1 / 2
          for (t2 in t1 + 1 until totalTeams) {
            val f2 = t2 / 2
            val sameField = f1 == f2

            for (i1 in 0 until teamSize) {
              for (i2 in 0 until teamSize) {
                val before = if (sameField) fieldPenalty(f1) else fieldPenalty(f1) + fieldPenalty(f2)
                val tmp = tActive[t1][i1]
                tActive[t1][i1] = tActive[t2][i2]
                tActive[t2][i2] = tmp
                val after = if (sameField) fieldPenalty(f1) else fieldPenalty(f1) + fieldPenalty(f2)
                if (after < before - 1e-6) {
                  improved = true
                } else {
                  tActive[t2][i2] = tActive[t1][i1]
                  tActive[t1][i1] = tmp
                }
              }
            }

            if (tSubs[t1].isNotEmpty() && tSubs[t2].isNotEmpty()) {
              for (s1 in tSubs[t1].indices) {
                for (s2 in tSubs[t2].indices) {
                  val before = if (sameField) fieldPenalty(f1) else fieldPenalty(f1) + fieldPenalty(f2)
                  val tmp = tSubs[t1][s1]
                  tSubs[t1][s1] = tSubs[t2][s2]
                  tSubs[t2][s2] = tmp
                  val after = if (sameField) fieldPenalty(f1) else fieldPenalty(f1) + fieldPenalty(f2)
                  if (after < before - 1e-6) {
                    improved = true
                  } else {
                    tSubs[t2][s2] = tSubs[t1][s1]
                    tSubs[t1][s1] = tmp
                  }
                }
              }
            }
          }
        }
        return improved
      }

      if (totalTeams >= 2) {
        var sweep = 0
        while (sweep < 4 && runTwoOptPass()) {
          sweep++
        }

        // Extra willekeurige verkenning om lokale minima te doorbreken
        repeat(240) {
          val t1 = random.nextInt(totalTeams)
          val t2 = random.nextInt(totalTeams)
          if (t1 == t2) return@repeat
          val f1 = t1 / 2
          val f2 = t2 / 2
          val sameField = f1 == f2
          val before = if (sameField) fieldPenalty(f1) else fieldPenalty(f1) + fieldPenalty(f2)
          val swapSubs = tSubs[t1].isNotEmpty() && tSubs[t2].isNotEmpty() && random.nextDouble() < 0.2
          if (swapSubs) {
            val s1 = random.nextInt(tSubs[t1].size)
            val s2 = random.nextInt(tSubs[t2].size)
            val tmp = tSubs[t1][s1]
            tSubs[t1][s1] = tSubs[t2][s2]
            tSubs[t2][s2] = tmp
            val after = if (sameField) fieldPenalty(f1) else fieldPenalty(f1) + fieldPenalty(f2)
            if (after > before + 1e-6) {
              tSubs[t2][s2] = tSubs[t1][s1]
              tSubs[t1][s1] = tmp
            }
          } else {
            val i1 = random.nextInt(teamSize)
            val i2 = random.nextInt(teamSize)
            val tmp = tActive[t1][i1]
            tActive[t1][i1] = tActive[t2][i2]
            tActive[t2][i2] = tmp
            val after = if (sameField) fieldPenalty(f1) else fieldPenalty(f1) + fieldPenalty(f2)
            if (after > before + 1e-6) {
              tActive[t2][i2] = tActive[t1][i1]
              tActive[t1][i1] = tmp
            }
          }
        }
        runTwoOptPass()
      }

      var totalScore = 0.0
      for (f in 0 until fieldsPerRound) {
        totalScore += fieldPenalty(f)
      }
      if (totalScore < bestTotalScore) {
        bestTotalScore = totalScore
        bestTeamsActive = Array(totalTeams) { t -> tActive[t].copyOf() }
        bestTeamsSubs = Array(totalTeams) { t -> tSubs[t].copyOf() }
      }
    }

    val finalActive = bestTeamsActive!!
    val finalSubs = bestTeamsSubs!!
    return List(totalTeams) { t ->
      MutableTeamSlot(
        active = finalActive[t].mapTo(mutableListOf()) { selectedPlayers[it] },
        subs = finalSubs[t].mapTo(mutableListOf()) { selectedPlayers[it] },
      )
    }
  }

  private fun recordPairHistory(
    teamA: List<Player>,
    teamB: List<Player>,
    teammateCounts: MutableMap<Pair<String, String>, Int>,
    opponentCounts: MutableMap<Pair<String, String>, Int>,
  ) {
    for (team in listOf(teamA, teamB)) {
      for (i in team.indices) {
        for (j in i + 1 until team.size) {
          val key = orderedPair(team[i].id, team[j].id)
          teammateCounts[key] = (teammateCounts[key] ?: 0) + 1
        }
      }
    }
    for (pA in teamA) {
      for (pB in teamB) {
        val key = orderedPair(pA.id, pB.id)
        opponentCounts[key] = (opponentCounts[key] ?: 0) + 1
      }
    }
  }

  fun orderedPair(a: String, b: String): Pair<String, String> = if (a <= b) a to b else b to a
}
