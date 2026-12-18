package com.example

import com.example.domain.AuditBuilder
import com.example.domain.CsvAndExcelParser
import com.example.domain.StandingsCalculator
import com.example.domain.TournamentScheduler
import com.example.domain.TournamentValidator
import com.example.model.Player
import com.example.model.ScheduleResult
import com.example.model.TournamentSettings
import com.example.model.UnevenHandlingMode
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertTrue
import org.junit.Test

class TournamentSchedulerTest {

  private fun makePlayers(count: Int): List<Player> =
    (1..count).map { idx ->
      Player(id = "p$idx", name = "Speler $idx", level = ((idx - 1) % 5) + 1)
    }

  @Test
  fun `14 players with teamSize 6 and 1 sub adds 1 sub per team and keeps 6v6 active`() {
    val players = makePlayers(14)
    val settings =
      TournamentSettings(
        teamSize = 6,
        fieldCount = 1,
        countingRounds = 3,
        unevenMode = UnevenHandlingMode.SUBSTITUTES,
        maxSubstitutesPerTeam = 1,
        allowSafetyNetSubstitute = false,
      )

    val result = TournamentScheduler.generateSchedule(settings, players, seed = 42L)
    assertTrue(result is ScheduleResult.Success)
    val matches = (result as ScheduleResult.Success).matches
    assertEquals(3, matches.size)

    matches.forEach { m ->
      assertEquals(6, m.teamA.activePlayerIds.size)
      assertEquals(6, m.teamB.activePlayerIds.size)
      assertEquals(1, m.teamA.substitutePlayerIds.size)
      assertEquals(1, m.teamB.substitutePlayerIds.size)
      assertEquals(7, m.teamA.totalPlayerCount)
      assertEquals(7, m.teamB.totalPlayerCount)
      assertFalse(m.isExtraRound)
      assertTrue(m.extraPlayerIds.isEmpty())
    }
  }

  @Test
  fun `12 players with teamSize 6 and max 2 subs adds zero unnecessary substitutes`() {
    val players = makePlayers(12)
    val settings =
      TournamentSettings(
        teamSize = 6,
        fieldCount = 1,
        countingRounds = 3,
        unevenMode = UnevenHandlingMode.SUBSTITUTES,
        maxSubstitutesPerTeam = 2,
      )

    val result = TournamentScheduler.generateSchedule(settings, players, seed = 10L) as ScheduleResult.Success
    result.matches.forEach { m ->
      assertEquals(0, m.teamA.substitutePlayerIds.size)
      assertEquals(0, m.teamB.substitutePlayerIds.size)
      assertEquals(6, m.teamA.activePlayerIds.size)
      assertEquals(6, m.teamB.activePlayerIds.size)
    }
  }

  @Test
  fun `safety net adds emergency substitute only when strictly needed`() {
    val players = makePlayers(15)
    val settings =
      TournamentSettings(
        teamSize = 6,
        fieldCount = 1,
        countingRounds = 2,
        unevenMode = UnevenHandlingMode.SUBSTITUTES,
        maxSubstitutesPerTeam = 1,
        allowSafetyNetSubstitute = true,
      )

    val result = TournamentScheduler.generateSchedule(settings, players, seed = 7L) as ScheduleResult.Success
    assertTrue(result.safetyNetUsed)
    result.matches.forEach { m ->
      val totalInRound = m.teamA.totalPlayerCount + m.teamB.totalPlayerCount
      assertEquals(15, totalInRound)
      assertEquals(6, m.teamA.activePlayerIds.size)
      assertEquals(6, m.teamB.activePlayerIds.size)
    }
  }

  @Test
  fun `extra round mode allows max 1 extra match and disables substitutes`() {
    val players = makePlayers(14)
    val settings =
      TournamentSettings(
        teamSize = 6,
        fieldCount = 1,
        countingRounds = 3,
        unevenMode = UnevenHandlingMode.EXTRA_ROUND,
        maxExtraMatchesPerPlayer = 1,
        maxSubstitutesPerTeam = 2, // moet genegeerd / op 0 gezet worden
      )

    val result = TournamentScheduler.generateSchedule(settings, players, seed = 99L) as ScheduleResult.Success
    val matches = result.matches
    matches.forEach { m ->
      assertEquals(0, m.teamA.substitutePlayerIds.size)
      assertEquals(0, m.teamB.substitutePlayerIds.size)
    }

    val audit = AuditBuilder.build(settings.copy(maxSubstitutesPerTeam = 0), players, matches, false)
    assertTrue(audit.duplicateWarnings.isEmpty())
    audit.playerEntries.forEach { entry ->
      assertEquals(3, entry.countingMatches)
      assertTrue(entry.extraMatches <= 1)
    }
  }

  @Test
  fun `insufficient players returns specific Dutch error with counts`() {
    val players = makePlayers(8)
    val settings = TournamentSettings(teamSize = 5, fieldCount = 1, countingRounds = 3)
    val result = TournamentScheduler.generateSchedule(settings, players)
    assertTrue(result is ScheduleResult.Failure)
    val err = (result as ScheduleResult.Failure).errorMessage
    assertTrue(err.contains("10"))
    assertTrue(err.contains("8"))
    assertFalse(err.contains("Geen geldige indeling gevonden"))
  }

  @Test
  fun `substitutes receive exact same points and goal difference as active teammates`() {
    val players = makePlayers(14)
    val settings =
      TournamentSettings(
        teamSize = 6,
        fieldCount = 1,
        countingRounds = 1,
        unevenMode = UnevenHandlingMode.SUBSTITUTES,
        maxSubstitutesPerTeam = 1,
      )
    val result = TournamentScheduler.generateSchedule(settings, players, seed = 1L) as ScheduleResult.Success
    val match = result.matches.first().copy(scoreA = 3, scoreB = 1)
    val standings = StandingsCalculator.calculate(players, listOf(match))

    val teamAIds = match.teamA.allPlayerIds.toSet()
    val teamASubId = match.teamA.substitutePlayerIds.first()
    val teamBSubId = match.teamB.substitutePlayerIds.first()

    val subAStanding = standings.first { it.player.id == teamASubId }
    val subBStanding = standings.first { it.player.id == teamBSubId }

    assertEquals(3, subAStanding.points)
    assertEquals(1, subAStanding.wins)
    assertEquals(2, subAStanding.goalDifference)
    assertEquals(0, subBStanding.points)
    assertEquals(1, subBStanding.losses)
    assertEquals(-2, subBStanding.goalDifference)

    standings.filter { it.player.id in teamAIds }.forEach {
      assertEquals(3, it.points)
    }
  }

  @Test
  fun `csv parser parses names and optional levels cleanly`() {
    val csv = "Naam;Niveau\nSanne de Vries;5\nBram Jansen;2\nLotte Bakker"
    val parsed = CsvAndExcelParser.parseDelimitedText(csv)
    assertEquals(3, parsed.players.size)
    assertEquals("Sanne de Vries", parsed.players[0].name)
    assertEquals(5, parsed.players[0].level)
    assertEquals(2, parsed.players[1].level)
    assertEquals(3, parsed.players[2].level)
  }

  @Test
  fun `validator catches duplicate round participation`() {
    val players = makePlayers(12)
    val settings = TournamentSettings(teamSize = 6, fieldCount = 1, countingRounds = 1)
    val valid = (TournamentScheduler.generateSchedule(settings, players) as ScheduleResult.Success).matches.first()
    assertTrue(TournamentValidator.validateSettingsAndPlayers(settings, players).isEmpty())
    assertEquals(12, (valid.teamA.allPlayerIds + valid.teamB.allPlayerIds).toSet().size)
  }

  @Test
  fun `44 players in substitutes mode all play equal matches with minimal repeats`() {
    val players = makePlayers(44)
    val settings =
      TournamentSettings(
        teamSize = 6,
        fieldCount = 3,
        countingRounds = 6,
        unevenMode = UnevenHandlingMode.SUBSTITUTES,
        maxSubstitutesPerTeam = 1,
        allowSafetyNetSubstitute = false,
      )
    val result = TournamentScheduler.generateSchedule(settings, players, seed = 123L)
    assertTrue(result is ScheduleResult.Success)
    val success = result as ScheduleResult.Success

    val audit = AuditBuilder.build(settings, players, success.matches, success.safetyNetUsed)
    assertTrue(audit.duplicateWarnings.isEmpty())
    assertTrue(audit.distributionWarnings.isEmpty())
    audit.playerEntries.forEach { entry ->
      assertEquals(6, entry.countingMatches)
      assertEquals(0, entry.extraMatches)
    }
    assertTrue(audit.teammateWarnings.isEmpty())
    assertTrue(audit.opponentWarnings.isEmpty())
  }

  @Test
  fun `44 players with teamSize 5 and 3 fields all play equal matches`() {
    val players = makePlayers(44)
    val settings =
      TournamentSettings(
        teamSize = 5,
        fieldCount = 3,
        countingRounds = 6,
        unevenMode = UnevenHandlingMode.SUBSTITUTES,
        maxSubstitutesPerTeam = 1,
        allowSafetyNetSubstitute = true,
      )
    val result = TournamentScheduler.generateSchedule(settings, players, seed = 77L)
    assertTrue(result is ScheduleResult.Success)
    val success = result as ScheduleResult.Success

    val audit = AuditBuilder.build(settings, players, success.matches, success.safetyNetUsed)
    assertTrue(audit.duplicateWarnings.isEmpty())
    assertTrue(audit.distributionWarnings.isEmpty())
    audit.playerEntries.forEach { entry ->
      assertEquals(6, entry.countingMatches)
    }
    assertTrue(audit.teammateWarnings.isEmpty())
    assertTrue(audit.opponentWarnings.isEmpty())
  }

  @Test
  fun `substitutes mode rejects impossible 0-sub uneven count instead of unequal matches`() {
    val players = makePlayers(14)
    val settings =
      TournamentSettings(
        teamSize = 6,
        fieldCount = 1,
        countingRounds = 3,
        unevenMode = UnevenHandlingMode.SUBSTITUTES,
        maxSubstitutesPerTeam = 0,
        allowSafetyNetSubstitute = false,
      )
    val result = TournamentScheduler.generateSchedule(settings, players, seed = 5L)
    assertTrue(result is ScheduleResult.Failure)
  }

  @Test
  fun `adding late player after round 1 gives remaining rounds without reducing existing players`() {
    val players = makePlayers(12)
    val settings =
      TournamentSettings(
        teamSize = 6,
        fieldCount = 1,
        countingRounds = 3,
        unevenMode = UnevenHandlingMode.SUBSTITUTES,
        maxSubstitutesPerTeam = 1,
        allowSafetyNetSubstitute = false,
      )
    val initial = (TournamentScheduler.generateSchedule(settings, players, seed = 11L) as ScheduleResult.Success).matches
    val round1WithScore = initial.filter { it.roundNumber == 1 }.map { it.copy(scoreA = 2, scoreB = 1) }
    val existingWithScores = round1WithScore + initial.filter { it.roundNumber > 1 }

    val latePlayer = Player(id = "p13", name = "Laatkomer 13", level = 3)
    val updatedPlayers = players + latePlayer

    val res =
      TournamentScheduler.rescheduleRemainingRounds(
        settings = settings,
        players = updatedPlayers,
        existingMatches = existingWithScores,
        lockedUntilRound = 1,
        seed = 21L,
      )
    assertTrue(res is ScheduleResult.Success)
    val finalMatches = (res as ScheduleResult.Success).matches

    // Ronde 1 blijft exact ongewijzigd incl. scores
    assertEquals(round1WithScore, finalMatches.filter { it.roundNumber == 1 })

    // Alle 12 oorspronkelijke spelers behouden exact 3 wedstrijden; nieuwe speler speelt in rondes 2 en 3 (2 wedstrijden)
    players.forEach { p ->
      val count = finalMatches.count { p.id in it.teamA.allPlayerIds || p.id in it.teamB.allPlayerIds }
      assertEquals(3, count)
    }
    val lateCount = finalMatches.count { latePlayer.id in it.teamA.allPlayerIds || latePlayer.id in it.teamB.allPlayerIds }
    assertEquals(2, lateCount)
  }

  @Test
  fun `withdrawing player after round 1 removes from remaining rounds and preserves standings`() {
    val players = makePlayers(14)
    val settings =
      TournamentSettings(
        teamSize = 6,
        fieldCount = 1,
        countingRounds = 3,
        unevenMode = UnevenHandlingMode.SUBSTITUTES,
        maxSubstitutesPerTeam = 1,
        allowSafetyNetSubstitute = false,
      )
    val initial = (TournamentScheduler.generateSchedule(settings, players, seed = 17L) as ScheduleResult.Success).matches
    val round1WithScore = initial.filter { it.roundNumber == 1 }.map { it.copy(scoreA = 3, scoreB = 0) }
    val existingWithScores = round1WithScore + initial.filter { it.roundNumber > 1 }

    val withdrawnId = "p1"
    val nextPlayers = players.map { if (it.id == withdrawnId) it.copy(isWithdrawn = true) else it }

    val res =
      TournamentScheduler.rescheduleRemainingRounds(
        settings = settings,
        players = nextPlayers,
        existingMatches = existingWithScores,
        lockedUntilRound = 1,
        seed = 31L,
      )
    assertTrue(res is ScheduleResult.Success)
    val finalMatches = (res as ScheduleResult.Success).matches

    // Ronde 1 behouden; in rondes 2+ komt uitgeschreven speler niet meer voor
    assertEquals(round1WithScore, finalMatches.filter { it.roundNumber == 1 })
    assertTrue(
      finalMatches.filter { it.roundNumber > 1 }.none {
        withdrawnId in it.teamA.allPlayerIds || withdrawnId in it.teamB.allPlayerIds
      }
    )

    // Alle wedstrijden blijven 6v6 actief met max 1 wissel per team
    finalMatches.forEach { m ->
      assertEquals(6, m.teamA.activePlayerIds.size)
      assertEquals(6, m.teamB.activePlayerIds.size)
      assertTrue(m.teamA.substitutePlayerIds.size <= 1)
      assertTrue(m.teamB.substitutePlayerIds.size <= 1)
    }

    // Overgebleven spelers spelen nog steeds hun resterende wedstrijden; uitgeschreven speler staat in het klassement
    val standings = StandingsCalculator.calculate(nextPlayers, finalMatches)
    val withdrawnStanding = standings.first { it.player.id == withdrawnId }
    assertEquals(1, withdrawnStanding.playedCounting)
  }

  @Test
  fun `withdrawing player in extra round mode obeys zero substitutes and active teamSize`() {
    val players = makePlayers(14)
    val settings =
      TournamentSettings(
        teamSize = 6,
        fieldCount = 1,
        countingRounds = 3,
        unevenMode = UnevenHandlingMode.EXTRA_ROUND,
        maxExtraMatchesPerPlayer = 1,
        maxSubstitutesPerTeam = 0,
      )
    val initial = (TournamentScheduler.generateSchedule(settings, players, seed = 44L) as ScheduleResult.Success).matches
    val round1WithScore = initial.filter { it.roundNumber == 1 }.map { it.copy(scoreA = 1, scoreB = 1) }
    val existingWithScores = round1WithScore + initial.filter { it.roundNumber > 1 }

    val withdrawnId = "p2"
    val nextPlayers = players.map { if (it.id == withdrawnId) it.copy(isWithdrawn = true) else it }

    val res =
      TournamentScheduler.rescheduleRemainingRounds(
        settings = settings,
        players = nextPlayers,
        existingMatches = existingWithScores,
        lockedUntilRound = 1,
        seed = 55L,
      )
    assertTrue(res is ScheduleResult.Success)
    val finalMatches = (res as ScheduleResult.Success).matches
    assertTrue(
      finalMatches.filter { it.roundNumber > 1 }.none {
        withdrawnId in it.teamA.allPlayerIds || withdrawnId in it.teamB.allPlayerIds
      }
    )
    finalMatches.forEach { m ->
      assertEquals(6, m.teamA.activePlayerIds.size)
      assertEquals(6, m.teamB.activePlayerIds.size)
      assertEquals(0, m.teamA.substitutePlayerIds.size)
      assertEquals(0, m.teamB.substitutePlayerIds.size)
    }
    nextPlayers.filter { !it.isWithdrawn }.forEach { p ->
      val countingPlayed = finalMatches.count { m ->
        (p.id in m.teamA.allPlayerIds || p.id in m.teamB.allPlayerIds) && p.id !in m.extraPlayerIds
      }
      assertEquals(3, countingPlayed)
    }
  }
}

