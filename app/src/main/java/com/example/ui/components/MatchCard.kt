package com.example.ui.components

import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.Add
import androidx.compose.material.icons.filled.Check
import androidx.compose.material.icons.filled.DeleteOutline
import androidx.compose.material.icons.filled.Remove
import androidx.compose.material.icons.filled.Schedule
import androidx.compose.material.icons.filled.SportsSoccer
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.Card
import androidx.compose.material3.CardDefaults
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.input.KeyboardType
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.dp
import com.example.model.Match
import com.example.model.MatchTeam
import com.example.model.Player
import com.example.ui.theme.CiosBorder
import com.example.ui.theme.CiosCyan
import com.example.ui.theme.CiosCyanDark
import com.example.ui.theme.CiosHeaderBlack
import com.example.ui.theme.CiosIceBlue
import com.example.ui.theme.CiosSubOrange
import com.example.ui.theme.CiosSubOrangeContainer
import com.example.ui.theme.CiosSuccess
import com.example.ui.theme.CiosSuccessContainer
import com.example.ui.theme.CiosSurface
import com.example.ui.theme.CiosSurfaceVariant
import com.example.ui.theme.CiosTextPrimary
import com.example.ui.theme.CiosTextSecondary
import com.example.ui.theme.JetBrainsMono

@Composable
fun MatchCard(
  match: Match,
  playerById: Map<String, Player>,
  readOnly: Boolean = false,
  darkTvStyle: Boolean = false,
  onSaveScore: ((matchId: String, scoreA: Int?, scoreB: Int?) -> Unit)? = null,
  onClearScore: ((matchId: String) -> Unit)? = null,
  modifier: Modifier = Modifier,
) {
  var scoreAText by remember(match.id, match.scoreA) {
    mutableStateOf(match.scoreA?.toString() ?: "")
  }
  var scoreBText by remember(match.id, match.scoreB) {
    mutableStateOf(match.scoreB?.toString() ?: "")
  }

  val cardBg = if (darkTvStyle) Color(0xFF161B22) else CiosSurface
  val borderColor = if (darkTvStyle) CiosCyan.copy(alpha = 0.45f) else CiosBorder
  val primaryText = if (darkTvStyle) Color.White else CiosTextPrimary
  val secondaryText = if (darkTvStyle) Color(0xFF94A3B8) else CiosTextSecondary

  Card(
    modifier = modifier.fillMaxWidth().testTag("match_card_${match.matchNumber}"),
    shape = RoundedCornerShape(18.dp),
    colors = CardDefaults.cardColors(containerColor = cardBg),
    border = BorderStroke(1.dp, borderColor),
    elevation = CardDefaults.cardElevation(defaultElevation = if (darkTvStyle) 0.dp else 1.dp),
  ) {
    Column(
      modifier = Modifier.fillMaxWidth().padding(16.dp),
      verticalArrangement = Arrangement.spacedBy(12.dp),
    ) {
      // Top-metadata: Ronde, Veld, Wedstrijdnr, Starttijd, Speelduur
      Row(
        modifier = Modifier.fillMaxWidth(),
        horizontalArrangement = Arrangement.SpaceBetween,
        verticalAlignment = Alignment.CenterVertically,
      ) {
        Row(
          horizontalArrangement = Arrangement.spacedBy(6.dp),
          verticalAlignment = Alignment.CenterVertically,
        ) {
          MetaPill(
            text = "Ronde ${match.roundNumber}",
            bg = CiosHeaderBlack,
            fg = Color.White,
          )
          MetaPill(
            text = "Veld ${match.fieldNumber}",
            bg = CiosCyan,
            fg = Color.White,
          )
          MetaPill(
            text = "Wedstrijd #${match.matchNumber}",
            bg = if (darkTvStyle) Color(0xFF1E293B) else CiosIceBlue,
            fg = if (darkTvStyle) Color.White else CiosCyanDark,
          )
        }

        Row(
          verticalAlignment = Alignment.CenterVertically,
          horizontalArrangement = Arrangement.spacedBy(4.dp),
        ) {
          Icon(
            imageVector = Icons.Default.Schedule,
            contentDescription = null,
            tint = CiosCyan,
            modifier = Modifier.size(15.dp),
          )
          Text(
            text = "${match.plannedStartTime} • ${match.durationMinutes} min",
            style = MaterialTheme.typography.labelMedium.copy(fontFamily = JetBrainsMono),
            color = secondaryText,
          )
        }
      }

      // Bezetting & Wissels samenvatting + Extra ronde indicatie
      Row(
        modifier = Modifier.fillMaxWidth(),
        horizontalArrangement = Arrangement.spacedBy(8.dp),
        verticalAlignment = Alignment.CenterVertically,
      ) {
        Surface(
          shape = RoundedCornerShape(8.dp),
          color = if (darkTvStyle) Color(0xFF1E293B) else CiosIceBlue,
        ) {
          Row(
            modifier = Modifier.padding(horizontal = 10.dp, vertical = 5.dp),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.spacedBy(6.dp),
          ) {
            Icon(
              imageVector = Icons.Default.SportsSoccer,
              contentDescription = null,
              tint = CiosCyan,
              modifier = Modifier.size(15.dp),
            )
            Text(
              text = "Wedstrijdbezetting: ${match.activeOccupancyLabel}",
              style = MaterialTheme.typography.labelMedium,
              color = if (darkTvStyle) Color.White else CiosCyanDark,
              fontWeight = FontWeight.Bold,
            )
          }
        }

        if (match.isExtraRound) {
          Surface(
            shape = RoundedCornerShape(8.dp),
            color = CiosSubOrangeContainer,
            border = BorderStroke(1.dp, CiosSubOrange.copy(alpha = 0.4f)),
          ) {
            Text(
              text = "Extra ronde (${match.extraPlayerIds.size} extra)",
              style = MaterialTheme.typography.labelSmall,
              color = CiosSubOrange,
              fontWeight = FontWeight.Bold,
              modifier = Modifier.padding(horizontal = 8.dp, vertical = 5.dp),
            )
          }
        }
      }

      Row(
        modifier = Modifier.fillMaxWidth(),
        horizontalArrangement = Arrangement.spacedBy(8.dp),
      ) {
        Text(
          text = "Wisselspelers Team A: ${match.teamA.substitutePlayerIds.size}",
          style = MaterialTheme.typography.bodySmall,
          color = secondaryText,
          fontWeight = FontWeight.SemiBold,
        )
        Text(
          text = "•",
          style = MaterialTheme.typography.bodySmall,
          color = secondaryText,
        )
        Text(
          text = "Wisselspelers Team B: ${match.teamB.substitutePlayerIds.size}",
          style = MaterialTheme.typography.bodySmall,
          color = secondaryText,
          fontWeight = FontWeight.SemiBold,
        )
      }

      // Teams naast elkaar (of op smal scherm 2 kolommen compact)
      Row(
        modifier = Modifier.fillMaxWidth(),
        horizontalArrangement = Arrangement.spacedBy(10.dp),
      ) {
        TeamRosterColumn(
          team = match.teamA,
          playerById = playerById,
          extraIds = match.extraPlayerIds.toSet(),
          darkTvStyle = darkTvStyle,
          modifier = Modifier.weight(1f),
        )
        TeamRosterColumn(
          team = match.teamB,
          playerById = playerById,
          extraIds = match.extraPlayerIds.toSet(),
          darkTvStyle = darkTvStyle,
          modifier = Modifier.weight(1f),
        )
      }

      HorizontalDivider(color = borderColor)

      // Scoreblok
      if (readOnly) {
        Row(
          modifier =
            Modifier
              .fillMaxWidth()
              .background(
                if (darkTvStyle) Color(0xFF0D1117) else CiosIceBlue,
                RoundedCornerShape(12.dp),
              )
              .padding(vertical = 12.dp, horizontal = 16.dp),
          horizontalArrangement = Arrangement.SpaceEvenly,
          verticalAlignment = Alignment.CenterVertically,
        ) {
          Column(horizontalAlignment = Alignment.CenterHorizontally) {
            Text(
              text = "Team A",
              style = MaterialTheme.typography.labelMedium,
              color = secondaryText,
            )
            Text(
              text = match.scoreA?.toString() ?: "—",
              style = MaterialTheme.typography.headlineMedium.copy(fontFamily = JetBrainsMono),
              color = primaryText,
              fontWeight = FontWeight.ExtraBold,
            )
          }
          Text(
            text = ":",
            style = MaterialTheme.typography.headlineMedium.copy(fontFamily = JetBrainsMono),
            color = CiosCyan,
            fontWeight = FontWeight.Bold,
          )
          Column(horizontalAlignment = Alignment.CenterHorizontally) {
            Text(
              text = "Team B",
              style = MaterialTheme.typography.labelMedium,
              color = secondaryText,
            )
            Text(
              text = match.scoreB?.toString() ?: "—",
              style = MaterialTheme.typography.headlineMedium.copy(fontFamily = JetBrainsMono),
              color = primaryText,
              fontWeight = FontWeight.ExtraBold,
            )
          }
        }
      } else {
        Column(verticalArrangement = Arrangement.spacedBy(10.dp)) {
          Row(
            modifier = Modifier.fillMaxWidth(),
            horizontalArrangement = Arrangement.spacedBy(10.dp),
            verticalAlignment = Alignment.CenterVertically,
          ) {
            ScoreInputBlock(
              label = "Score Team A",
              valueText = scoreAText,
              onValueChange = { scoreAText = it.filter(Char::isDigit).take(3) },
              testTag = "score_a_${match.matchNumber}",
              modifier = Modifier.weight(1f),
            )
            Text(
              text = "-",
              style = MaterialTheme.typography.titleLarge.copy(fontFamily = JetBrainsMono),
              color = CiosTextSecondary,
              modifier = Modifier.padding(top = 16.dp),
            )
            ScoreInputBlock(
              label = "Score Team B",
              valueText = scoreBText,
              onValueChange = { scoreBText = it.filter(Char::isDigit).take(3) },
              testTag = "score_b_${match.matchNumber}",
              modifier = Modifier.weight(1f),
            )
          }

          Row(
            modifier = Modifier.fillMaxWidth(),
            horizontalArrangement = Arrangement.SpaceBetween,
            verticalAlignment = Alignment.CenterVertically,
          ) {
            if (match.hasScore) {
              Surface(
                shape = RoundedCornerShape(8.dp),
                color = CiosSuccessContainer,
              ) {
                Row(
                  modifier = Modifier.padding(horizontal = 10.dp, vertical = 6.dp),
                  verticalAlignment = Alignment.CenterVertically,
                  horizontalArrangement = Arrangement.spacedBy(4.dp),
                ) {
                  Icon(
                    imageVector = Icons.Default.Check,
                    contentDescription = null,
                    tint = CiosSuccess,
                    modifier = Modifier.size(16.dp),
                  )
                  Text(
                    text = "Opgeslagen (${match.scoreA}-${match.scoreB})",
                    style = MaterialTheme.typography.labelMedium,
                    color = CiosSuccess,
                    fontWeight = FontWeight.Bold,
                  )
                }
              }
            } else {
              Text(
                text = "Nog geen uitslag opgeslagen",
                style = MaterialTheme.typography.bodySmall,
                color = CiosTextSecondary,
              )
            }

            Row(horizontalArrangement = Arrangement.spacedBy(6.dp)) {
              if (match.hasScore && onClearScore != null) {
                TextButton(
                  onClick = {
                    scoreAText = ""
                    scoreBText = ""
                    onClearScore(match.id)
                  },
                  modifier = Modifier.testTag("clear_score_${match.matchNumber}"),
                ) {
                  Icon(
                    imageVector = Icons.Default.DeleteOutline,
                    contentDescription = "Uitslag wissen",
                    modifier = Modifier.size(18.dp),
                  )
                  Spacer(modifier = Modifier.width(4.dp))
                  Text("Wissen")
                }
              }

              Button(
                onClick = {
                  val a = scoreAText.toIntOrNull()
                  val b = scoreBText.toIntOrNull()
                  onSaveScore?.invoke(match.id, a, b)
                },
                colors = ButtonDefaults.buttonColors(containerColor = CiosCyan),
                shape = RoundedCornerShape(10.dp),
                modifier = Modifier.testTag("save_score_${match.matchNumber}"),
              ) {
                Icon(
                  imageVector = Icons.Default.Check,
                  contentDescription = null,
                  modifier = Modifier.size(18.dp),
                )
                Spacer(modifier = Modifier.width(6.dp))
                Text("Uitslag opslaan")
              }
            }
          }
        }
      }
    }
  }
}

@Composable
private fun TeamRosterColumn(
  team: MatchTeam,
  playerById: Map<String, Player>,
  extraIds: Set<String>,
  darkTvStyle: Boolean,
  modifier: Modifier = Modifier,
) {
  val boxBg = if (darkTvStyle) Color(0xFF0D1117) else CiosSurfaceVariant
  val boxBorder = if (darkTvStyle) Color(0xFF334155) else CiosBorder
  val headingColor = if (darkTvStyle) CiosCyan else CiosCyanDark
  val textColor = if (darkTvStyle) Color.White else CiosTextPrimary
  val mutedColor = if (darkTvStyle) Color(0xFF94A3B8) else CiosTextSecondary

  val avgLevel =
    team.allPlayerIds
      .mapNotNull { playerById[it]?.level }
      .takeIf { it.isNotEmpty() }
      ?.average()

  Surface(
    modifier = modifier,
    shape = RoundedCornerShape(14.dp),
    color = boxBg,
    border = BorderStroke(1.dp, boxBorder),
  ) {
    Column(
      modifier = Modifier.padding(10.dp),
      verticalArrangement = Arrangement.spacedBy(6.dp),
    ) {
      Row(
        modifier = Modifier.fillMaxWidth(),
        horizontalArrangement = Arrangement.SpaceBetween,
        verticalAlignment = Alignment.CenterVertically,
      ) {
        Text(
          text = team.teamName,
          style = MaterialTheme.typography.titleMedium,
          color = headingColor,
          fontWeight = FontWeight.Bold,
        )
        if (avgLevel != null) {
          Text(
            text = "Gem. N${"%.1f".format(avgLevel)}",
            style = MaterialTheme.typography.labelSmall.copy(fontFamily = JetBrainsMono),
            color = mutedColor,
          )
        }
      }

      val subCount = team.substitutePlayerIds.size
      Text(
        text =
          if (subCount > 0) {
            "Spelers (${team.totalPlayerCount}, incl. $subCount wissel):"
          } else {
            "Spelers (${team.totalPlayerCount}):"
          },
        style = MaterialTheme.typography.labelMedium,
        color = mutedColor,
        fontWeight = FontWeight.SemiBold,
      )

      team.allPlayerIds.forEach { pid ->
        val player = playerById[pid]
        val isExtra = pid in extraIds
        Row(
          modifier = Modifier.fillMaxWidth(),
          verticalAlignment = Alignment.CenterVertically,
          horizontalArrangement = Arrangement.SpaceBetween,
        ) {
          Text(
            text = "• ${player?.name ?: "Onbekend"}${if (isExtra) " (extra)" else ""}",
            style = MaterialTheme.typography.bodyMedium,
            color = textColor,
            modifier = Modifier.weight(1f),
          )
          if (player != null) {
            Spacer(modifier = Modifier.width(4.dp))
            LevelBadge(player.level)
          }
        }
      }
    }
  }
}

@Composable
private fun ScoreInputBlock(
  label: String,
  valueText: String,
  onValueChange: (String) -> Unit,
  testTag: String,
  modifier: Modifier = Modifier,
) {
  Column(modifier = modifier, verticalArrangement = Arrangement.spacedBy(4.dp)) {
    Text(
      text = label,
      style = MaterialTheme.typography.labelMedium,
      color = CiosTextSecondary,
      fontWeight = FontWeight.SemiBold,
    )
    Row(
      verticalAlignment = Alignment.CenterVertically,
      horizontalArrangement = Arrangement.spacedBy(4.dp),
    ) {
      Surface(
        shape = RoundedCornerShape(10.dp),
        color = CiosIceBlue,
      ) {
        IconButton(
          onClick = {
            val curr = valueText.toIntOrNull() ?: 0
            onValueChange((curr - 1).coerceAtLeast(0).toString())
          },
          modifier = Modifier.size(48.dp),
        ) {
          Icon(
            imageVector = Icons.Default.Remove,
            contentDescription = "$label verlagen",
            tint = CiosCyanDark,
          )
        }
      }
      OutlinedTextField(
        value = valueText,
        onValueChange = onValueChange,
        singleLine = true,
        placeholder = { Text("0", textAlign = TextAlign.Center) },
        keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Number),
        textStyle =
          MaterialTheme.typography.titleMedium.copy(
            fontFamily = JetBrainsMono,
            fontWeight = FontWeight.Bold,
            textAlign = TextAlign.Center,
          ),
        shape = RoundedCornerShape(10.dp),
        modifier = Modifier.weight(1f).testTag(testTag),
      )
      Surface(
        shape = RoundedCornerShape(10.dp),
        color = CiosIceBlue,
      ) {
        IconButton(
          onClick = {
            val curr = valueText.toIntOrNull() ?: 0
            onValueChange((curr + 1).toString())
          },
          modifier = Modifier.size(48.dp),
        ) {
          Icon(
            imageVector = Icons.Default.Add,
            contentDescription = "$label verhogen",
            tint = CiosCyanDark,
          )
        }
      }
    }
  }
}

@Composable
private fun MetaPill(
  text: String,
  bg: Color,
  fg: Color,
) {
  Surface(
    shape = RoundedCornerShape(8.dp),
    color = bg,
  ) {
    Box(
      modifier = Modifier.padding(horizontal = 8.dp, vertical = 4.dp),
      contentAlignment = Alignment.Center,
    ) {
      Text(
        text = text,
        style = MaterialTheme.typography.labelMedium,
        color = fg,
        fontWeight = FontWeight.Bold,
      )
    }
  }
}
