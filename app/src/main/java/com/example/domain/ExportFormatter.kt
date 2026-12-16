package com.example.domain

import com.example.model.AuditReport
import com.example.model.Match
import com.example.model.Player
import com.example.model.PlayerStanding
import com.example.model.TournamentSettings

object ExportFormatter {

  fun formatScheduleAndStandingsCsv(
    settings: TournamentSettings,
    players: List<Player>,
    matches: List<Match>,
    standings: List<PlayerStanding>,
  ): String {
    val playerById = players.associateBy { it.id }
    val sb = StringBuilder()
    sb.append('\uFEFF') // UTF-8 BOM voor Nederlandse Excel

    sb.appendLine("TOERNOOI;${csvEscape(settings.tournamentTitle)};Organisatie;${csvEscape(settings.organizationName)}")
    sb.appendLine("Teamgrootte;${settings.teamSize};Velden;${settings.fieldCount};Meetellende rondes;${settings.countingRounds}")
    sb.appendLine()

    sb.appendLine("SPEELSCHEMA")
    sb.appendLine("Ronde;Veld;Wedstrijd;Starttijd;Duur (min);Bezetting;Team A Actief;Team A Wissel;Team B Actief;Team B Wissel;Score A;Score B;Extra ronde")
    matches.sortedWith(compareBy<Match> { it.roundNumber }.thenBy { it.fieldNumber }).forEach { m ->
      val aAct = m.teamA.activePlayerIds.mapNotNull { playerById[it]?.name }.joinToString(", ")
      val aSub = m.teamA.substitutePlayerIds.mapNotNull { playerById[it]?.name?.plus(" (wissel)") }.joinToString(", ")
      val bAct = m.teamB.activePlayerIds.mapNotNull { playerById[it]?.name }.joinToString(", ")
      val bSub = m.teamB.substitutePlayerIds.mapNotNull { playerById[it]?.name?.plus(" (wissel)") }.joinToString(", ")
      sb.appendLine(
        listOf(
          m.roundNumber.toString(),
          m.fieldNumber.toString(),
          m.matchNumber.toString(),
          m.plannedStartTime,
          m.durationMinutes.toString(),
          m.activeOccupancyLabel,
          aAct,
          aSub,
          bAct,
          bSub,
          m.scoreA?.toString() ?: "",
          m.scoreB?.toString() ?: "",
          if (m.isExtraRound) "Ja" else "Nee",
        ).joinToString(";") { csvEscape(it) }
      )
    }

    sb.appendLine()
    sb.appendLine("KLASSEMENT")
    sb.appendLine("Positie;Speler;Niveau;Laatste team;GS;Extra;W;G;V;DV;DT;Saldo;Punten")
    standings.forEach { st ->
      sb.appendLine(
        listOf(
          st.position.toString(),
          st.player.name,
          st.player.level.toString(),
          st.currentTeamLabel,
          st.playedCounting.toString(),
          st.extraPlayed.toString(),
          st.wins.toString(),
          st.draws.toString(),
          st.losses.toString(),
          st.goalsFor.toString(),
          st.goalsAgainst.toString(),
          st.goalDifference.toString(),
          st.points.toString(),
        ).joinToString(";") { csvEscape(it) }
      )
    }

    return sb.toString()
  }

  fun formatAuditReportText(
    settings: TournamentSettings,
    players: List<Player>,
    audit: AuditReport,
  ): String {
    val playerById = players.associateBy { it.id }
    val sb = StringBuilder()
    sb.appendLine("=== CONTROLEOVERZICHT: ${settings.tournamentTitle} ===")
    sb.appendLine("Organisatie: ${settings.organizationName}")
    sb.appendLine("Modus: ${settings.unevenMode} | Teamgrootte: ${settings.teamSize} | Velden: ${settings.fieldCount}")
    sb.appendLine()
    sb.appendLine("--- VALIDATIECHECKS ---")
    audit.checks.forEach { chk ->
      sb.appendLine("[${chk.severity}] ${chk.title}: ${chk.detail}")
    }
    if (audit.duplicateWarnings.isNotEmpty()) {
      sb.appendLine("\n--- DUBBELE DEELNAME WAARSCHUWINGEN ---")
      audit.duplicateWarnings.forEach { sb.appendLine("! $it") }
    }
    if (audit.distributionWarnings.isNotEmpty()) {
      sb.appendLine("\n--- VERDELINGSWAARSCHUWINGEN ---")
      audit.distributionWarnings.forEach { sb.appendLine("! $it") }
    }
    if (audit.teammateWarnings.isNotEmpty()) {
      sb.appendLine("\n--- TEAMGENOOT-WAARSCHUWINGEN ---")
      audit.teammateWarnings.forEach { sb.appendLine("! $it") }
    }
    if (audit.opponentWarnings.isNotEmpty()) {
      sb.appendLine("\n--- TEGENSTANDER-WAARSCHUWINGEN ---")
      audit.opponentWarnings.forEach { sb.appendLine("! $it") }
    }
    sb.appendLine("\n--- SPELERCONTROLE ---")
    audit.playerEntries.forEach { entry ->
      sb.appendLine(
        "${entry.player.name} (Niv ${entry.player.level}) | GS: ${entry.countingMatches} | Extra: ${entry.extraMatches} | Ptn: ${entry.points}"
      )
      sb.appendLine("  Actief: ${entry.activeRoundDetails.joinToString(", ").ifBlank { "-" }}")
      sb.appendLine("  Wissel: ${entry.substituteRoundDetails.joinToString(", ").ifBlank { "-" }}")
      sb.appendLine("  Teamgenoten: ${entry.teammateCounts.joinToString(", ") { "${it.first} (${it.second}x)" }.ifBlank { "-" }}")
      sb.appendLine("  Tegenstanders: ${entry.opponentCounts.joinToString(", ") { "${it.first} (${it.second}x)" }.ifBlank { "-" }}")
    }
    sb.appendLine("\n--- RONDE VOOR RONDE ---")
    audit.matchEntries.forEach { me ->
      val m = me.match
      val aAct = m.teamA.activePlayerIds.mapNotNull { playerById[it]?.name }.joinToString(", ")
      val aSub = m.teamA.substitutePlayerIds.mapNotNull { playerById[it]?.name?.plus(" (wissel)") }.joinToString(", ")
      val bAct = m.teamB.activePlayerIds.mapNotNull { playerById[it]?.name }.joinToString(", ")
      val bSub = m.teamB.substitutePlayerIds.mapNotNull { playerById[it]?.name?.plus(" (wissel)") }.joinToString(", ")
      sb.appendLine("R${m.roundNumber} V${m.fieldNumber} (#${m.matchNumber}, ${m.activeOccupancyLabel}):")
      sb.appendLine("  Team A (${m.teamA.substitutePlayerIds.size} wissel): $aAct${if (aSub.isNotEmpty()) " | Wissel: $aSub" else ""}")
      sb.appendLine("  Team B (${m.teamB.substitutePlayerIds.size} wissel): $bAct${if (bSub.isNotEmpty()) " | Wissel: $bSub" else ""}")
      if (me.warnings.isNotEmpty()) {
        sb.appendLine("  Waarschuwingen: ${me.warnings.joinToString(" | ")}")
      }
    }
    return sb.toString()
  }

  fun formatClipboardSummary(
    settings: TournamentSettings,
    players: List<Player>,
    matches: List<Match>,
    standings: List<PlayerStanding>,
  ): String {
    val playerById = players.associateBy { it.id }
    val sb = StringBuilder()
    sb.appendLine("${settings.tournamentTitle} (${settings.organizationName})")
    sb.appendLine("Bezetting: ${settings.teamSize} tegen ${settings.teamSize} | Velden: ${settings.fieldCount}")
    sb.appendLine()
    matches.groupBy { it.roundNumber }.toSortedMap().forEach { (round, roundMatches) ->
      sb.appendLine("=== Ronde $round ===")
      roundMatches.sortedBy { it.fieldNumber }.forEach { m ->
        val scorePart = if (m.hasScore) "${m.scoreA} - ${m.scoreB}" else "nog geen uitslag"
        val aNames =
          (m.teamA.activePlayerIds.mapNotNull { playerById[it]?.name } +
            m.teamA.substitutePlayerIds.mapNotNull { playerById[it]?.name?.plus(" (wissel)") })
            .joinToString(", ")
        val bNames =
          (m.teamB.activePlayerIds.mapNotNull { playerById[it]?.name } +
            m.teamB.substitutePlayerIds.mapNotNull { playerById[it]?.name?.plus(" (wissel)") })
            .joinToString(", ")
        sb.appendLine("Veld ${m.fieldNumber} (${m.plannedStartTime}, ${m.durationMinutes} min) [$scorePart]")
        sb.appendLine("  Team A: $aNames")
        sb.appendLine("  Team B: $bNames")
      }
      sb.appendLine()
    }
    if (standings.isNotEmpty()) {
      sb.appendLine("=== Klassement ===")
      standings.forEach { st ->
        sb.appendLine(
          "${st.position}. ${st.player.name} - ${st.points} pnt (${st.playedCounting} GS, ${st.wins}W ${st.draws}G ${st.losses}V, saldo ${st.goalDifference})"
        )
      }
    }
    return sb.toString()
  }

  private fun csvEscape(value: String): String {
    val escaped = value.replace("\"", "\"\"")
    return "\"$escaped\""
  }
}
