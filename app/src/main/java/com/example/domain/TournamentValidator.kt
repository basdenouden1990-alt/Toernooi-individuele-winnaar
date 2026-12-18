package com.example.domain

import com.example.model.Match
import com.example.model.Player
import com.example.model.TournamentSettings
import com.example.model.TournamentSnapshot
import com.example.model.UnevenHandlingMode

object TournamentValidator {

  fun validateSettingsAndPlayers(
    settings: TournamentSettings,
    players: List<Player>,
  ): List<String> {
    val activePlayers = players.filter { !it.isWithdrawn }
    val errors = mutableListOf<String>()

    if (settings.teamSize < 1) {
      errors += "Teamgrootte moet een positief geheel getal zijn (minimaal 1)."
    }
    if (settings.fieldCount < 1) {
      errors += "Aantal velden moet een positief geheel getal zijn (minimaal 1)."
    }
    if (settings.countingRounds < 1) {
      errors += "Aantal meetellende rondes moet minimaal 1 zijn."
    }
    if (settings.totalTournamentMinutes < 1) {
      errors += "Totale toernooitijd moet groter dan 0 minuten zijn."
    }
    if (settings.totalTransitionMinutes < 0) {
      errors += "Wisseltijd mag niet negatief zijn."
    }
    val transitionsCount = (settings.countingRounds - 1).coerceAtLeast(0)
    val totalTransitionUsed = transitionsCount * settings.totalTransitionMinutes.coerceAtLeast(0)
    if (settings.totalTournamentMinutes - totalTransitionUsed < settings.countingRounds.coerceAtLeast(1)) {
      errors +=
        "Totale wisseltijd ($transitionsCount × ${settings.totalTransitionMinutes} min = $totalTransitionUsed min) laat te weinig speeltijd over binnen ${settings.totalTournamentMinutes} minuten."
    }
    if (settings.firstRoundStartTime.isNotBlank() && !isValidTimeHhMm(settings.firstRoundStartTime)) {
      errors += "Starttijd van de eerste ronde moet een geldig tijdstip zijn (bijv. 09:30)."
    }

    when (settings.unevenMode) {
      UnevenHandlingMode.EXTRA_ROUND -> {
        if (settings.maxExtraMatchesPerPlayer !in 0..1) {
          errors += "Maximaal extra wedstrijden per speler mag maximaal 1 zijn (0 of 1)."
        }
        if (settings.maxSubstitutesPerTeam != 0) {
          errors += "In de modus 'Extra ronde' mogen geen wisselspelers worden gebruikt (wissels moeten op 0 staan)."
        }
      }
      UnevenHandlingMode.SUBSTITUTES -> {
        if (settings.maxSubstitutesPerTeam < 0) {
          errors += "Maximaal aantal wissels per team moet een niet-negatief geheel getal zijn (0 of hoger)."
        }
        if (settings.maxExtraMatchesPerPlayer != 0) {
          errors += "In de wisselmodus mogen spelers geen extra wedstrijd krijgen."
        }
      }
    }

    if (activePlayers.any { it.name.isBlank() }) {
      errors += "Alle spelers moeten een geldige naam hebben."
    }
    if (activePlayers.any { it.level !in 1..5 }) {
      errors += "Het niveau van elke speler moet tussen 1 en 5 liggen."
    }
    val requiredForOneMatch = settings.teamSize.coerceAtLeast(1) * 2
    if (activePlayers.size < requiredForOneMatch) {
      errors +=
        "Er zijn $requiredForOneMatch actieve spelers nodig voor één wedstrijd met teamgrootte ${settings.teamSize}, maar er zijn slechts ${activePlayers.size} actieve spelers beschikbaar."
    } else if (settings.unevenMode == UnevenHandlingMode.SUBSTITUTES &&
      settings.teamSize >= 1 &&
      settings.fieldCount >= 1 &&
      settings.countingRounds >= 1 &&
      settings.maxSubstitutesPerTeam >= 0
    ) {
      val n = activePlayers.size
      val matchMin = settings.teamSize * 2
      val fieldsPerRound = minOf(settings.fieldCount, n / matchMin).coerceAtLeast(1)
      val effMaxSubs =
        settings.maxSubstitutesPerTeam + if (settings.allowSafetyNetSubstitute) 1 else 0
      val matchMax = (settings.teamSize + effMaxSubs) * 2
      if (n > fieldsPerRound * matchMax) {
        val totalSlotsNeeded = n * settings.countingRounds
        val minMatchesNeeded = (totalSlotsNeeded + matchMax - 1) / matchMax
        val maxMatchesPossible = totalSlotsNeeded / matchMin
        if (minMatchesNeeded > maxMatchesPossible) {
          errors +=
            "Met $n spelers, teamgrootte ${settings.teamSize} en maximaal $effMaxSubs wissel(s) per team kan in de wisselmodus niet iedereen exact ${settings.countingRounds} wedstrijd(en) spelen. Verhoog het aantal wissels (of schakel het vangnet in), pas het aantal rondes aan of kies Optie 1 (Extra ronde)."
        }
      }
    }

    return errors
  }

  fun validateSnapshot(snapshot: TournamentSnapshot): List<String> {
    val errors = mutableListOf<String>()
    val settings = snapshot.settings
    val players = snapshot.players
    val playerIds = players.map { it.id }.toSet()

    if (playerIds.size != players.size) {
      errors += "Momentopname bevat dubbele speler-ID's."
    }
    errors += validateSettingsAndPlayers(settings, players)

    snapshot.matches.groupBy { it.roundNumber }.forEach { (round, roundMatches) ->
      val seenInRound = mutableSetOf<String>()
      roundMatches.forEach { match ->
        if (match.teamA.activePlayerIds.size != settings.teamSize ||
          match.teamB.activePlayerIds.size != settings.teamSize
        ) {
          errors +=
            "Ronde $round, veld ${match.fieldNumber}: actieve teambezetting wijkt af van teamgrootte ${settings.teamSize}."
        }
        if (settings.unevenMode == UnevenHandlingMode.EXTRA_ROUND &&
          (match.teamA.substitutePlayerIds.isNotEmpty() || match.teamB.substitutePlayerIds.isNotEmpty())
        ) {
          errors += "Ronde $round, veld ${match.fieldNumber}: wisselspelers gevonden terwijl modus 'Extra ronde' actief is."
        }
        if (settings.unevenMode == UnevenHandlingMode.SUBSTITUTES &&
          (match.isExtraRound || match.extraPlayerIds.isNotEmpty())
        ) {
          errors += "Ronde $round, veld ${match.fieldNumber}: extra wedstrijd gevonden terwijl wisselmodus actief is."
        }
        val maxAllowedSubs =
          settings.maxSubstitutesPerTeam + if (settings.allowSafetyNetSubstitute && snapshot.safetyNetUsed) 1 else 0
        if (settings.unevenMode == UnevenHandlingMode.SUBSTITUTES &&
          (match.teamA.substitutePlayerIds.size > maxAllowedSubs ||
            match.teamB.substitutePlayerIds.size > maxAllowedSubs)
        ) {
          errors += "Ronde $round, veld ${match.fieldNumber}: aantal wisselspelers overschrijdt toegestane limiet."
        }
        val allInMatch = match.teamA.allPlayerIds + match.teamB.allPlayerIds
        allInMatch.forEach { pid ->
          if (pid !in playerIds) {
            errors += "Wedstrijd ${match.matchNumber} verwijst naar een onbekende speler."
          }
          if (!seenInRound.add(pid)) {
            errors += "Ronde $round bevat een dubbele deelname voor speler-ID $pid."
          }
        }
      }
    }

    return errors
  }

  fun isValidTimeHhMm(raw: String): Boolean {
    val trimmed = raw.trim()
    val regex = Regex("^([01]?\\d|2[0-3]):([0-5]\\d)$")
    return regex.matches(trimmed)
  }

  fun formatRoundStartTime(
    firstRoundStartTime: String,
    roundIndexZeroBased: Int,
    matchDurationMinutes: Int,
    transitionPerRoundMinutes: Int,
  ): String {
    val offsetMinutes = roundIndexZeroBased * (matchDurationMinutes + transitionPerRoundMinutes)
    val trimmed = firstRoundStartTime.trim()
    if (trimmed.isBlank() || !isValidTimeHhMm(trimmed)) {
      return "+$offsetMinutes min"
    }
    val parts = trimmed.split(":")
    val startTotal = parts[0].toInt() * 60 + parts[1].toInt()
    val total = (startTotal + offsetMinutes) % (24 * 60)
    val hh = total / 60
    val mm = total % 60
    return "%02d:%02d".format(hh, mm)
  }
}
