package com.example.ui.components

import android.graphics.BitmapFactory
import androidx.compose.foundation.Image
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.WindowInsets
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.statusBars
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.layout.windowInsetsPadding
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.LiveTv
import androidx.compose.material.icons.filled.Save
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.FilledTonalButton
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.produceState
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.ImageBitmap
import androidx.compose.ui.graphics.asImageBitmap
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import com.example.R
import com.example.ui.theme.CiosCyan
import com.example.ui.theme.CiosHeaderBlack
import com.example.ui.theme.CiosHeaderSurface
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.withContext

@Composable
fun CiosHeader(
  tournamentTitle: String,
  organizationName: String,
  customLogoPath: String?,
  isCompactWidth: Boolean,
  lastSavedLabel: String?,
  onLogoClick: () -> Unit,
  onQuickSave: () -> Unit,
  onOpenLiveMode: () -> Unit,
) {
  Surface(
    color = CiosHeaderBlack,
    contentColor = Color.White,
    modifier = Modifier.fillMaxWidth(),
  ) {
    Column(
      modifier =
        Modifier
          .fillMaxWidth()
          .windowInsetsPadding(WindowInsets.statusBars)
          .padding(horizontal = 16.dp, vertical = 12.dp),
    ) {
      Row(
        modifier = Modifier.fillMaxWidth(),
        verticalAlignment = Alignment.CenterVertically,
        horizontalArrangement = Arrangement.SpaceBetween,
      ) {
        // Linkerkant: configureerbaar CIOS Zuidwest-Nederland logo + titel
        Row(
          modifier = Modifier.weight(1f),
          verticalAlignment = Alignment.CenterVertically,
        ) {
          CiosLogoBadge(
            customLogoPath = customLogoPath,
            organizationName = organizationName,
            isCompactWidth = isCompactWidth,
            onClick = onLogoClick,
            modifier = Modifier.testTag("header_logo_slot"),
          )

          Spacer(modifier = Modifier.width(12.dp))

          Column(modifier = Modifier.weight(1f)) {
            Text(
              text = organizationName.ifBlank { "CIOS Zuidwest-Nederland" }.uppercase(),
              style = MaterialTheme.typography.labelSmall,
              color = CiosCyan,
              fontWeight = FontWeight.Bold,
              maxLines = 1,
              overflow = TextOverflow.Ellipsis,
            )
            Text(
              text = "Toernooi Planner & Score Manager",
              style =
                if (isCompactWidth) MaterialTheme.typography.titleMedium
                else MaterialTheme.typography.titleLarge,
              color = Color.White,
              fontWeight = FontWeight.Bold,
              maxLines = 1,
              overflow = TextOverflow.Ellipsis,
            )
            if (tournamentTitle.isNotBlank() || lastSavedLabel != null) {
              val subLine =
                buildString {
                  if (tournamentTitle.isNotBlank()) append(tournamentTitle)
                  if (lastSavedLabel != null) {
                    if (isNotEmpty()) append(" • ")
                    append(lastSavedLabel)
                  }
                }
              Text(
                text = subLine,
                style = MaterialTheme.typography.bodySmall,
                color = Color.White.copy(alpha = 0.7f),
                maxLines = 1,
                overflow = TextOverflow.Ellipsis,
              )
            }
          }
        }

        Spacer(modifier = Modifier.width(8.dp))

        // Rechterkant: Opslaan + Live / TV-modus
        Row(
          verticalAlignment = Alignment.CenterVertically,
          horizontalArrangement = Arrangement.spacedBy(8.dp),
        ) {
          IconButton(
            onClick = onQuickSave,
            modifier =
              Modifier
                .size(48.dp)
                .clip(RoundedCornerShape(12.dp))
                .background(CiosHeaderSurface)
                .testTag("header_save_button"),
          ) {
            Icon(
              imageVector = Icons.Default.Save,
              contentDescription = "Toernooi opslaan",
              tint = Color.White,
            )
          }

          FilledTonalButton(
            onClick = onOpenLiveMode,
            colors =
              ButtonDefaults.filledTonalButtonColors(
                containerColor = CiosCyan,
                contentColor = Color.White,
              ),
            shape = RoundedCornerShape(12.dp),
            modifier = Modifier.testTag("header_live_tv_button"),
          ) {
            Icon(
              imageVector = Icons.Default.LiveTv,
              contentDescription = null,
              modifier = Modifier.size(18.dp),
            )
            Spacer(modifier = Modifier.width(6.dp))
            Text(
              text = if (isCompactWidth) "Live / TV" else "Live-weergave & TV",
              style = MaterialTheme.typography.labelLarge,
            )
          }
        }
      }
    }
  }
}

@Composable
fun CiosLogoBadge(
  customLogoPath: String?,
  organizationName: String,
  isCompactWidth: Boolean = false,
  onClick: (() -> Unit)? = null,
  modifier: Modifier = Modifier,
) {
  val customBitmap by
    produceState<ImageBitmap?>(initialValue = null, customLogoPath) {
      value =
        if (customLogoPath.isNullOrBlank()) {
          null
        } else {
          withContext(Dispatchers.IO) {
            runCatching { BitmapFactory.decodeFile(customLogoPath)?.asImageBitmap() }.getOrNull()
          }
        }
    }

  val badgeWidth = if (isCompactWidth) 80.dp else 98.dp
  val baseModifier =
    modifier
      .width(badgeWidth)
      .height(46.dp)
      .clip(RoundedCornerShape(10.dp))
      .background(Color.White)
      .border(1.5.dp, CiosCyan.copy(alpha = 0.75f), RoundedCornerShape(10.dp))
      .let { if (onClick != null) it.clickable(onClick = onClick) else it }

  Box(
    modifier = baseModifier.padding(horizontal = 6.dp, vertical = 4.dp),
    contentAlignment = Alignment.Center,
  ) {
    if (customBitmap != null) {
      Image(
        bitmap = customBitmap!!,
        contentDescription = "Logo $organizationName",
        modifier = Modifier.fillMaxSize(),
        contentScale = ContentScale.Fit,
      )
    } else {
      Image(
        painter = painterResource(id = R.drawable.img_cios_zuidwest_logo),
        contentDescription = "Logo $organizationName",
        modifier = Modifier.fillMaxSize(),
        contentScale = ContentScale.Fit,
      )
    }
  }
}
