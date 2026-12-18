package com.example.ui.screens

import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.background
import androidx.compose.foundation.horizontalScroll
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
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.ContentCopy
import androidx.compose.material.icons.filled.Download
import androidx.compose.material.icons.filled.EmojiEvents
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.dp
import com.example.model.PlayerStanding
import com.example.ui.components.CiosSectionCard
import com.example.ui.components.InfoHighlightBox
import com.example.ui.components.RoleBadge
import com.example.ui.theme.CiosBorder
import com.example.ui.theme.CiosCyan
import com.example.ui.theme.CiosCyanDark
import com.example.ui.theme.CiosHeaderBlack
import com.example.ui.theme.CiosIceBlue
import com.example.ui.theme.CiosSurface
import com.example.ui.theme.CiosTextPrimary
import com.example.ui.theme.CiosTextSecondary
import com.example.ui.theme.JetBrainsMono
import com.example.viewmodel.TournamentUiState

@OptIn(ExperimentalLayoutApi::class)
@Composable
fun StandingsScreen(
  uiState: TournamentUiState,
  onExportCsv: () -> Unit,
  onCopyText: () -> Unit,
) {
  BoxWithConstraints(modifier = Modifier.fillMaxSize(), contentAlignment = Alignment.TopCenter) {
    val isLaptopWide = maxWidth >= 960.dp
    LazyColumn(
      modifier = Modifier.widthIn(max = 1360.dp).fillMaxSize(),
      contentPadding = PaddingValues(16.dp),
      verticalArrangement = Arrangement.spacedBy(14.dp),
    ) {
      item {
        CiosSectionCard(
          title = "Klassement",
          subtitle = "Automatisch berekend op basis van opgeslagen wedstrijduitslagen",
          icon = Icons.Default.EmojiEvents,
        ) {
          InfoHighlightBox(
            text =
              "Puntentelling: Winst = 3 pnt, Gelijk = 1 pnt, Verlies = 0 pnt. Wisselspelers krijgen exact dezelfde uitslag, punten en doelsaldo als de actieve spelers van hun team. Sortering: Punten → Doelsaldo → Gewonnen → Doelen voor.",
          )

          if (uiState.standings.isNotEmpty()) {
            FlowRow(
              horizontalArrangement = Arrangement.spacedBy(8.dp),
              verticalArrangement = Arrangement.spacedBy(8.dp),
            ) {
              OutlinedButton(
                onClick = onExportCsv,
                shape = RoundedCornerShape(10.dp),
                modifier = Modifier.testTag("standings_export_csv_button"),
              ) {
                Icon(Icons.Default.Download, contentDescription = null, modifier = Modifier.size(18.dp))
                Spacer(Modifier.width(6.dp))
                Text("CSV-export")
              }
              OutlinedButton(
                onClick = onCopyText,
                shape = RoundedCornerShape(10.dp),
                modifier = Modifier.testTag("standings_copy_text_button"),
              ) {
                Icon(Icons.Default.ContentCopy, contentDescription = null, modifier = Modifier.size(18.dp))
                Spacer(Modifier.width(6.dp))
                Text("Tekst kopiëren")
              }
            }
          }
        }
      }

      if (uiState.standings.isEmpty()) {
        item {
          CiosSectionCard(title = "Geen spelers in klassement") {
            Text(
              text = "Voeg spelers toe bij Instellingen en sla wedstrijduitslagen op om het klassement te bekijken.",
              style = MaterialTheme.typography.bodyMedium,
              color = CiosTextSecondary,
            )
          }
        }
      } else if (isLaptopWide) {
        item {
          Row(
            modifier = Modifier.fillMaxWidth(),
            horizontalArrangement = Arrangement.spacedBy(16.dp),
            verticalAlignment = Alignment.Top,
          ) {
            Box(modifier = Modifier.weight(1.25f)) {
              StandingsTableCard(standings = uiState.standings)
            }
            Column(
              modifier = Modifier.weight(1f),
              verticalArrangement = Arrangement.spacedBy(10.dp),
            ) {
              uiState.standings.forEach { st ->
                StandingPlayerCard(standing = st)
              }
            }
          }
        }
      } else {
        // Podium / Overzichtelijke tabelkaart (horizontaal scrollbaar op kleine telefoons zodat kolommen altijd netjes uitlijnen)
        item {
          StandingsTableCard(standings = uiState.standings)
        }

        // Kaartweergave per speler voor snelle scanbaarheid
        items(uiState.standings, key = { it.player.id }) { st ->
          StandingPlayerCard(standing = st)
        }
      }

      item { Spacer(modifier = Modifier.height(16.dp)) }
    }
  }
}

@Composable
fun StandingsTableCard(
  standings: List<PlayerStanding>,
  darkTvStyle: Boolean = false,
) {
  val cardBg = if (darkTvStyle) Color(0xFF161B22) else CiosSurface
  val border = if (darkTvStyle) CiosCyan.copy(alpha = 0.4f) else CiosBorder
  val primaryText = if (darkTvStyle) Color.White else CiosTextPrimary
  val secondaryText = if (darkTvStyle) Color(0xFF94A3B8) else CiosTextSecondary
  val headerBg = if (darkTvStyle) Color(0xFF0D1117) else CiosHeaderBlack

  Surface(
    shape = RoundedCornerShape(18.dp),
    color = cardBg,
    border = BorderStroke(1.dp, border),
    modifier = Modifier.fillMaxWidth().testTag("standings_table"),
  ) {
    Column(modifier = Modifier.horizontalScroll(rememberScrollState())) {
      // Tabelheader
      Row(
        modifier = Modifier.background(headerBg).padding(horizontal = 14.dp, vertical = 10.dp),
        verticalAlignment = Alignment.CenterVertically,
      ) {
        HeaderCell("#", 38.dp)
        HeaderCell("Speler", 150.dp, TextAlign.Start)
        HeaderCell("Laatste team", 130.dp, TextAlign.Start)
        HeaderCell("GS", 40.dp)
        HeaderCell("W", 36.dp)
        HeaderCell("G", 36.dp)
        HeaderCell("V", 36.dp)
        HeaderCell("Saldo", 78.dp)
        HeaderCell("Ptn", 52.dp)
      }

      standings.forEachIndexed { idx, st ->
        val rowBg =
          when {
            st.position == 1 && !darkTvStyle -> CiosIceBlue.copy(alpha = 0.7f)
            idx % 2 == 1 && !darkTvStyle -> Color(0xFFF8FAFC)
            idx % 2 == 1 && darkTvStyle -> Color(0xFF1E293B).copy(alpha = 0.4f)
            else -> Color.Transparent
          }
        Row(
          modifier = Modifier.background(rowBg).padding(horizontal = 14.dp, vertical = 10.dp),
          verticalAlignment = Alignment.CenterVertically,
        ) {
          DataCell(
            text = st.position.toString(),
            width = 38.dp,
            color = if (st.position <= 3) CiosCyan else primaryText,
            bold = true,
          )
          DataCell(
            text = if (st.player.isWithdrawn) "${st.player.name} (uit)" else st.player.name,
            width = 150.dp,
            color = if (st.player.isWithdrawn) secondaryText else primaryText,
            align = TextAlign.Start,
            bold = true,
          )
          DataCell(
            text = st.currentTeamLabel,
            width = 130.dp,
            color = secondaryText,
            align = TextAlign.Start,
          )
          DataCell(st.playedCounting.toString(), 40.dp, primaryText)
          DataCell(st.wins.toString(), 36.dp, primaryText)
          DataCell(st.draws.toString(), 36.dp, primaryText)
          DataCell(st.losses.toString(), 36.dp, primaryText)
          val saldoSign = if (st.goalDifference > 0) "+${st.goalDifference}" else st.goalDifference.toString()
          DataCell(
            text = "$saldoSign (${st.goalsFor}-${st.goalsAgainst})",
            width = 78.dp,
            color = secondaryText,
          )
          DataCell(
            text = st.points.toString(),
            width = 52.dp,
            color = if (darkTvStyle) CiosCyan else CiosCyanDark,
            bold = true,
          )
        }
        if (idx < standings.lastIndex) {
          HorizontalDivider(color = border.copy(alpha = 0.6f))
        }
      }
    }
  }
}

@Composable
private fun HeaderCell(
  text: String,
  width: androidx.compose.ui.unit.Dp,
  align: TextAlign = TextAlign.Center,
) {
  Text(
    text = text,
    style = MaterialTheme.typography.labelMedium,
    color = Color.White,
    fontWeight = FontWeight.Bold,
    textAlign = align,
    modifier = Modifier.width(width),
  )
}

@Composable
private fun DataCell(
  text: String,
  width: androidx.compose.ui.unit.Dp,
  color: Color,
  align: TextAlign = TextAlign.Center,
  bold: Boolean = false,
) {
  Text(
    text = text,
    style = MaterialTheme.typography.bodySmall.copy(fontFamily = if (align == TextAlign.Center) JetBrainsMono else MaterialTheme.typography.bodySmall.fontFamily),
    color = color,
    fontWeight = if (bold) FontWeight.Bold else FontWeight.Normal,
    textAlign = align,
    modifier = Modifier.width(width),
  )
}

@Composable
private fun StandingPlayerCard(standing: PlayerStanding) {
  Surface(
    shape = RoundedCornerShape(14.dp),
    color = if (standing.position == 1) CiosIceBlue else CiosSurface,
    border = BorderStroke(1.dp, if (standing.position == 1) CiosCyan else CiosBorder),
    modifier = Modifier.fillMaxWidth().testTag("standing_card_${standing.player.id}"),
  ) {
    Row(
      modifier = Modifier.padding(12.dp),
      verticalAlignment = Alignment.CenterVertically,
      horizontalArrangement = Arrangement.SpaceBetween,
    ) {
      Row(
        modifier = Modifier.weight(1f),
        verticalAlignment = Alignment.CenterVertically,
        horizontalArrangement = Arrangement.spacedBy(10.dp),
      ) {
        Surface(
          shape = CircleShape,
          color = if (standing.position <= 3) CiosCyan else CiosHeaderBlack,
          modifier = Modifier.size(34.dp),
        ) {
          Box(contentAlignment = Alignment.Center) {
            Text(
              text = "${standing.position}",
              style = MaterialTheme.typography.labelLarge.copy(fontFamily = JetBrainsMono),
              color = Color.White,
              fontWeight = FontWeight.Bold,
            )
          }
        }
        Column(verticalArrangement = Arrangement.spacedBy(3.dp)) {
          Row(
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.spacedBy(6.dp),
          ) {
            Text(
              text = standing.player.name,
              style = MaterialTheme.typography.titleMedium,
              color = if (standing.player.isWithdrawn) CiosTextSecondary else CiosTextPrimary,
              fontWeight = FontWeight.Bold,
            )
            if (standing.player.isWithdrawn) {
              Surface(
                shape = RoundedCornerShape(6.dp),
                color = Color(0xFFF1F5F9),
                border = BorderStroke(1.dp, CiosBorder),
              ) {
                Text(
                  text = "Uitgeschreven",
                  style = MaterialTheme.typography.labelSmall,
                  color = CiosTextSecondary,
                  fontWeight = FontWeight.SemiBold,
                  modifier = Modifier.padding(horizontal = 6.dp, vertical = 2.dp),
                )
              }
            }
            if (standing.currentTeamLabel != "—") {
              RoleBadge(
                isSubstitute = standing.latestRoleIsSub,
                isExtraMatch = standing.extraPlayed > 0,
              )
            }
          }
          Text(
            text =
              "Team: ${standing.currentTeamLabel} • ${standing.playedCounting} GS (${standing.wins}W ${standing.draws}G ${standing.losses}V) • Saldo ${if (standing.goalDifference > 0) "+" else ""}${standing.goalDifference}",
            style = MaterialTheme.typography.bodySmall,
            color = CiosTextSecondary,
          )
        }
      }

      Column(horizontalAlignment = Alignment.End) {
        Text(
          text = "${standing.points}",
          style = MaterialTheme.typography.headlineMedium.copy(fontFamily = JetBrainsMono),
          color = CiosCyanDark,
          fontWeight = FontWeight.ExtraBold,
        )
        Text(
          text = "punten",
          style = MaterialTheme.typography.labelSmall,
          color = CiosTextSecondary,
        )
      }
    }
  }
}
