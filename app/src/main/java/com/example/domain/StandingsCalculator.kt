package com.example.domain

import com.example.model.Match
import com.example.model.Player
import com.example.model.PlayerStanding

object StandingsCalculator {

  private data class MutableStats(
    var playedCounting: Int = 0,
    var extraPlayed: Int = 0,
    var wins: Int = 0,
    var draws: Int = 0,
    var losses: Int = 0,
    var points: Int = 0,
    var goalsFor: Int = 0,
    var goalsAgainst: Int = 0,
    var latestTeamLabel: String = "—",
    var latestRoleIsSub: Boolean = false,
  )

  fun calculate(players: List<Player>, matches: List<Match>): List<PlayerStanding> {
    val statsByPlayer = players.associate { it.id to MutableStats() }

    val sortedMatches = matches.sortedWith(compareBy<Match> { it.roundNumber }.thenBy { it.fieldNumber })
    sortedMatches.forEach { match ->
      val extraSet = match.extraPlayerIds.toSet()

      fun updateTeamParticipation(
        teamLabel: String,
        activeIds: List<String>,
        subIds: List<String>,
        goalsScored: Int?,
        goalsConceded: Int?,
      ) {
        val allIds = activeIds + subIds
        val subSet = subIds.toSet()
        allIds.forEach { pid ->
          val st = statsByPlayer[pid] ?: return@forEach
          val isSub = pid in subSet
          st.latestTeamLabel = "$teamLabel (R${match.roundNumber}·V${match.fieldNumber})"
          st.latestRoleIsSub = isSub

          if (goalsScored != null && goalsConceded != null) {
            if (pid in extraSet) {
              st.extraPlayed += 1
            } else {
              st.playedCounting += 1
              st.goalsFor += goalsScored
              st.goalsAgainst += goalsConceded
              when {
                goalsScored > goalsConceded -> {
                  st.wins += 1
                  st.points += 3
                }
                goalsScored == goalsConceded -> {
                  st.draws += 1
                  st.points += 1
                }
                else -> {
                  st.losses += 1
                }
              }
            }
          }
        }
      }

      updateTeamParticipation(
        teamLabel = match.teamA.teamName,
        activeIds = match.teamA.activePlayerIds,
        subIds = match.teamA.substitutePlayerIds,
        goalsScored = match.scoreA,
        goalsConceded = match.scoreB,
      )
      updateTeamParticipation(
        teamLabel = match.teamB.teamName,
        activeIds = match.teamB.activePlayerIds,
        subIds = match.teamB.substitutePlayerIds,
        goalsScored = match.scoreB,
        goalsConceded = match.scoreA,
      )
    }

    val sortedStandings =
      players
        .mapNotNull { player ->
          val st = statsByPlayer[player.id] ?: MutableStats()
          if (player.isWithdrawn && st.playedCounting == 0 && st.extraPlayed == 0) {
            return@mapNotNull null
          }
          PlayerStanding(
            position = 0,
            player = player,
            currentTeamLabel = st.latestTeamLabel,
            latestRoleIsSub = st.latestRoleIsSub,
            playedCounting = st.playedCounting,
            extraPlayed = st.extraPlayed,
            wins = st.wins,
            draws = st.draws,
            losses = st.losses,
            points = st.points,
            goalsFor = st.goalsFor,
            goalsAgainst = st.goalsAgainst,
          )
        }
        .sortedWith(
          compareByDescending<PlayerStanding> { it.points }
            .thenByDescending { it.goalDifference }
            .thenByDescending { it.wins }
            .thenByDescending { it.goalsFor }
            .thenBy { it.player.name.lowercase() }
        )

    return sortedStandings.mapIndexed { idx, standing ->
      standing.copy(position = idx + 1)
    }
  }
}
