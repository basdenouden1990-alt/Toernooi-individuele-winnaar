package com.example.ui.components

import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.ColumnScope
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.layout.widthIn
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.text.BasicTextField
import androidx.compose.foundation.text.KeyboardActions
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.Add
import androidx.compose.material.icons.filled.CheckCircle
import androidx.compose.material.icons.filled.Error
import androidx.compose.material.icons.filled.Info
import androidx.compose.material.icons.filled.Remove
import androidx.compose.material.icons.filled.Warning
import androidx.compose.material3.Card
import androidx.compose.material3.CardDefaults
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.focus.onFocusChanged
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.SolidColor
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.platform.LocalFocusManager
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.TextRange
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.input.ImeAction
import androidx.compose.ui.text.input.KeyboardType
import androidx.compose.ui.text.input.TextFieldValue
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.dp
import com.example.model.ValidationSeverity
import com.example.ui.theme.CiosBorder
import com.example.ui.theme.CiosCyan
import com.example.ui.theme.CiosCyanDark
import com.example.ui.theme.CiosError
import com.example.ui.theme.CiosErrorContainer
import com.example.ui.theme.CiosIceBlue
import com.example.ui.theme.CiosSubOrange
import com.example.ui.theme.CiosSubOrangeContainer
import com.example.ui.theme.CiosSuccess
import com.example.ui.theme.CiosSuccessContainer
import com.example.ui.theme.CiosSurface
import com.example.ui.theme.CiosTextPrimary
import com.example.ui.theme.CiosTextSecondary
import com.example.ui.theme.CiosWarning
import com.example.ui.theme.CiosWarningContainer
import com.example.ui.theme.JetBrainsMono

@Composable
fun CiosSectionCard(
  title: String,
  subtitle: String? = null,
  icon: ImageVector? = null,
  modifier: Modifier = Modifier,
  headerAction: (@Composable () -> Unit)? = null,
  content: @Composable ColumnScope.() -> Unit,
) {
  Card(
    modifier = modifier.fillMaxWidth(),
    shape = RoundedCornerShape(18.dp),
    colors = CardDefaults.cardColors(containerColor = CiosSurface),
    border = BorderStroke(1.dp, CiosBorder),
    elevation = CardDefaults.cardElevation(defaultElevation = 1.dp),
  ) {
    Column(
      modifier = Modifier.fillMaxWidth().padding(16.dp),
      verticalArrangement = Arrangement.spacedBy(12.dp),
    ) {
      Row(
        modifier = Modifier.fillMaxWidth(),
        verticalAlignment = Alignment.CenterVertically,
        horizontalArrangement = Arrangement.SpaceBetween,
      ) {
        Row(
          modifier = Modifier.weight(1f),
          verticalAlignment = Alignment.CenterVertically,
        ) {
          if (icon != null) {
            Box(
              modifier =
                Modifier
                  .size(36.dp)
                  .clip(RoundedCornerShape(10.dp))
                  .background(CiosIceBlue),
              contentAlignment = Alignment.Center,
            ) {
              Icon(
                imageVector = icon,
                contentDescription = null,
                tint = CiosCyanDark,
                modifier = Modifier.size(20.dp),
              )
            }
            Spacer(modifier = Modifier.width(10.dp))
          }
          Column {
            Text(
              text = title,
              style = MaterialTheme.typography.titleMedium,
              color = CiosTextPrimary,
              fontWeight = FontWeight.Bold,
            )
            if (!subtitle.isNullOrBlank()) {
              Text(
                text = subtitle,
                style = MaterialTheme.typography.bodySmall,
                color = CiosTextSecondary,
              )
            }
          }
        }
        if (headerAction != null) {
          headerAction()
        }
      }
      content()
    }
  }
}

@Composable
fun StatusBanner(
  message: String,
  severity: ValidationSeverity,
  modifier: Modifier = Modifier,
  title: String? = null,
) {
  val (bgColor, fgColor, icon) =
    when (severity) {
      ValidationSeverity.OK -> Triple(CiosSuccessContainer, CiosSuccess, Icons.Default.CheckCircle)
      ValidationSeverity.WARNING -> Triple(CiosWarningContainer, CiosWarning, Icons.Default.Warning)
      ValidationSeverity.ERROR -> Triple(CiosErrorContainer, CiosError, Icons.Default.Error)
    }
  Surface(
    modifier = modifier.fillMaxWidth(),
    shape = RoundedCornerShape(12.dp),
    color = bgColor,
    border = BorderStroke(1.dp, fgColor.copy(alpha = 0.35f)),
  ) {
    Row(
      modifier = Modifier.padding(12.dp),
      verticalAlignment = Alignment.Top,
      horizontalArrangement = Arrangement.spacedBy(10.dp),
    ) {
      Icon(
        imageVector = icon,
        contentDescription = null,
        tint = fgColor,
        modifier = Modifier.size(20.dp).padding(top = 1.dp),
      )
      Column(verticalArrangement = Arrangement.spacedBy(2.dp)) {
        if (!title.isNullOrBlank()) {
          Text(
            text = title,
            style = MaterialTheme.typography.labelLarge,
            color = fgColor,
            fontWeight = FontWeight.Bold,
          )
        }
        Text(
          text = message,
          style = MaterialTheme.typography.bodyMedium,
          color = CiosTextPrimary,
        )
      }
    }
  }
}

@Composable
fun InfoHighlightBox(
  text: String,
  modifier: Modifier = Modifier,
) {
  Surface(
    modifier = modifier.fillMaxWidth(),
    shape = RoundedCornerShape(12.dp),
    color = CiosIceBlue,
    border = BorderStroke(1.dp, CiosCyan.copy(alpha = 0.3f)),
  ) {
    Row(
      modifier = Modifier.padding(12.dp),
      verticalAlignment = Alignment.Top,
      horizontalArrangement = Arrangement.spacedBy(10.dp),
    ) {
      Icon(
        imageVector = Icons.Default.Info,
        contentDescription = null,
        tint = CiosCyanDark,
        modifier = Modifier.size(18.dp).padding(top = 2.dp),
      )
      Text(
        text = text,
        style = MaterialTheme.typography.bodySmall,
        color = CiosTextPrimary,
      )
    }
  }
}

@Composable
fun RoleBadge(
  isSubstitute: Boolean,
  isExtraMatch: Boolean = false,
) {
  Row(horizontalArrangement = Arrangement.spacedBy(4.dp)) {
    Surface(
      shape = RoundedCornerShape(8.dp),
      color = if (isSubstitute) CiosSubOrangeContainer else CiosSuccessContainer,
      border =
        BorderStroke(
          1.dp,
          (if (isSubstitute) CiosSubOrange else CiosSuccess).copy(alpha = 0.35f),
        ),
    ) {
      Text(
        text = if (isSubstitute) "wissel" else "actief",
        style = MaterialTheme.typography.labelSmall,
        color = if (isSubstitute) CiosSubOrange else CiosSuccess,
        fontWeight = FontWeight.Bold,
        modifier = Modifier.padding(horizontal = 7.dp, vertical = 2.dp),
      )
    }
    if (isExtraMatch) {
      Surface(
        shape = RoundedCornerShape(8.dp),
        color = CiosIceBlue,
        border = BorderStroke(1.dp, CiosCyan.copy(alpha = 0.4f)),
      ) {
        Text(
          text = "extra",
          style = MaterialTheme.typography.labelSmall,
          color = CiosCyanDark,
          fontWeight = FontWeight.Bold,
          modifier = Modifier.padding(horizontal = 7.dp, vertical = 2.dp),
        )
      }
    }
  }
}

@Composable
fun LevelBadge(level: Int) {
  Surface(
    shape = CircleShape,
    color = CiosIceBlue,
    border = BorderStroke(1.dp, CiosCyan.copy(alpha = 0.4f)),
  ) {
    Text(
      text = "N$level",
      style = MaterialTheme.typography.labelSmall.copy(fontFamily = JetBrainsMono),
      color = CiosCyanDark,
      fontWeight = FontWeight.Bold,
      modifier = Modifier.padding(horizontal = 7.dp, vertical = 2.dp),
    )
  }
}

@Composable
fun IntStepperField(
  label: String,
  value: Int,
  minValue: Int,
  maxValue: Int,
  onValueChange: (Int) -> Unit,
  helperText: String? = null,
  enabled: Boolean = true,
  commitOnEachKeystroke: Boolean = true,
  testTagPrefix: String,
) {
  val focusManager = LocalFocusManager.current
  var isFocused by remember { mutableStateOf(false) }
  var fieldValue by remember { mutableStateOf(TextFieldValue(value.toString())) }

  LaunchedEffect(value, isFocused) {
    if (!isFocused) {
      val target = value.toString()
      if (fieldValue.text != target) {
        fieldValue = TextFieldValue(target, TextRange(target.length))
      }
    }
  }

  val displayedValue = fieldValue.text.toIntOrNull()?.coerceIn(minValue, maxValue) ?: value

  fun commitCurrentText() {
    val resolved = fieldValue.text.toIntOrNull()?.coerceIn(minValue, maxValue) ?: value
    val resolvedStr = resolved.toString()
    fieldValue = TextFieldValue(resolvedStr, TextRange(resolvedStr.length))
    if (resolved != value) {
      onValueChange(resolved)
    }
  }

  fun stepBy(delta: Int) {
    val base = fieldValue.text.toIntOrNull()?.coerceIn(minValue, maxValue) ?: value
    val next = (base + delta).coerceIn(minValue, maxValue)
    val nextStr = next.toString()
    isFocused = false
    fieldValue = TextFieldValue(nextStr, TextRange(nextStr.length))
    focusManager.clearFocus()
    onValueChange(next)
  }

  Column(verticalArrangement = Arrangement.spacedBy(4.dp)) {
    Row(
      modifier = Modifier.fillMaxWidth(),
      verticalAlignment = Alignment.CenterVertically,
      horizontalArrangement = Arrangement.SpaceBetween,
    ) {
      Column(modifier = Modifier.weight(1f).padding(end = 8.dp)) {
        Text(
          text = label,
          style = MaterialTheme.typography.bodyLarge,
          color = if (enabled) CiosTextPrimary else CiosTextSecondary,
          fontWeight = FontWeight.SemiBold,
        )
        if (!helperText.isNullOrBlank()) {
          Text(
            text = helperText,
            style = MaterialTheme.typography.bodySmall,
            color = CiosTextSecondary,
          )
        }
      }
      Row(
        verticalAlignment = Alignment.CenterVertically,
        horizontalArrangement = Arrangement.spacedBy(6.dp),
      ) {
        Surface(
          shape = RoundedCornerShape(10.dp),
          color = if (enabled && displayedValue > minValue) CiosIceBlue else Color(0xFFE2E8F0),
        ) {
          IconButton(
            onClick = { if (displayedValue > minValue) stepBy(-1) },
            enabled = enabled && displayedValue > minValue,
            modifier = Modifier.size(48.dp).testTag("${testTagPrefix}_minus"),
          ) {
            Icon(
              imageVector = Icons.Default.Remove,
              contentDescription = "$label verlagen",
              tint = if (enabled && displayedValue > minValue) CiosCyanDark else CiosTextSecondary,
            )
          }
        }

        EditableStepperNumberBox(
          fieldValue = fieldValue,
          isFocused = isFocused,
          enabled = enabled,
          onFieldValueChange = { next ->
            val digits = next.text.filter(Char::isDigit).take(4)
            val cursor = next.selection.start.coerceIn(0, digits.length)
            fieldValue = next.copy(text = digits, selection = TextRange(cursor))
            if (commitOnEachKeystroke) {
              val parsed = digits.toIntOrNull()
              if (parsed != null && parsed in minValue..maxValue && parsed != value) {
                onValueChange(parsed)
              }
            }
          },
          onFocusGain = {
            isFocused = true
            fieldValue = fieldValue.copy(selection = TextRange(0, fieldValue.text.length))
          },
          onFocusLost = {
            if (isFocused) {
              isFocused = false
              commitCurrentText()
            }
          },
          onDone = {
            isFocused = false
            commitCurrentText()
            focusManager.clearFocus()
          },
          testTag = "${testTagPrefix}_input",
          modifier = Modifier.widthIn(min = 56.dp, max = 76.dp),
        )

        Surface(
          shape = RoundedCornerShape(10.dp),
          color = if (enabled && displayedValue < maxValue) CiosIceBlue else Color(0xFFE2E8F0),
        ) {
          IconButton(
            onClick = { if (displayedValue < maxValue) stepBy(1) },
            enabled = enabled && displayedValue < maxValue,
            modifier = Modifier.size(48.dp).testTag("${testTagPrefix}_plus"),
          ) {
            Icon(
              imageVector = Icons.Default.Add,
              contentDescription = "$label verhogen",
              tint = if (enabled && displayedValue < maxValue) CiosCyanDark else CiosTextSecondary,
            )
          }
        }
      }
    }
  }
}

@Composable
fun CompactStepperTile(
  label: String,
  value: Int,
  minValue: Int,
  maxValue: Int,
  onValueChange: (Int) -> Unit,
  modifier: Modifier = Modifier,
  helperText: String? = null,
  enabled: Boolean = true,
  commitOnEachKeystroke: Boolean = true,
  testTagPrefix: String,
) {
  val focusManager = LocalFocusManager.current
  var isFocused by remember { mutableStateOf(false) }
  var fieldValue by remember { mutableStateOf(TextFieldValue(value.toString())) }

  LaunchedEffect(value, isFocused) {
    if (!isFocused) {
      val target = value.toString()
      if (fieldValue.text != target) {
        fieldValue = TextFieldValue(target, TextRange(target.length))
      }
    }
  }

  val displayedValue = fieldValue.text.toIntOrNull()?.coerceIn(minValue, maxValue) ?: value

  fun commitCurrentText() {
    val resolved = fieldValue.text.toIntOrNull()?.coerceIn(minValue, maxValue) ?: value
    val resolvedStr = resolved.toString()
    fieldValue = TextFieldValue(resolvedStr, TextRange(resolvedStr.length))
    if (resolved != value) {
      onValueChange(resolved)
    }
  }

  fun stepBy(delta: Int) {
    val base = fieldValue.text.toIntOrNull()?.coerceIn(minValue, maxValue) ?: value
    val next = (base + delta).coerceIn(minValue, maxValue)
    val nextStr = next.toString()
    isFocused = false
    fieldValue = TextFieldValue(nextStr, TextRange(nextStr.length))
    focusManager.clearFocus()
    onValueChange(next)
  }

  Surface(
    modifier = modifier,
    shape = RoundedCornerShape(14.dp),
    color = Color(0xFFF8FAFC),
    border = BorderStroke(1.dp, CiosBorder),
  ) {
    Column(
      modifier = Modifier.padding(8.dp),
      verticalArrangement = Arrangement.spacedBy(8.dp),
    ) {
      Column(verticalArrangement = Arrangement.spacedBy(2.dp)) {
        Text(
          text = label,
          style = MaterialTheme.typography.labelLarge,
          color = if (enabled) CiosTextPrimary else CiosTextSecondary,
          fontWeight = FontWeight.Bold,
          maxLines = 1,
        )
        if (!helperText.isNullOrBlank()) {
          Text(
            text = helperText,
            style = MaterialTheme.typography.bodySmall,
            color = CiosTextSecondary,
            maxLines = 1,
          )
        }
      }
      Row(
        modifier = Modifier.fillMaxWidth(),
        verticalAlignment = Alignment.CenterVertically,
        horizontalArrangement = Arrangement.spacedBy(4.dp),
      ) {
        Surface(
          shape = RoundedCornerShape(10.dp),
          color = if (enabled && displayedValue > minValue) CiosIceBlue else Color(0xFFE2E8F0),
        ) {
          IconButton(
            onClick = { if (displayedValue > minValue) stepBy(-1) },
            enabled = enabled && displayedValue > minValue,
            modifier = Modifier.size(48.dp).testTag("${testTagPrefix}_minus"),
          ) {
            Icon(
              imageVector = Icons.Default.Remove,
              contentDescription = "$label verlagen",
              tint = if (enabled && displayedValue > minValue) CiosCyanDark else CiosTextSecondary,
            )
          }
        }

        EditableStepperNumberBox(
          fieldValue = fieldValue,
          isFocused = isFocused,
          enabled = enabled,
          onFieldValueChange = { next ->
            val digits = next.text.filter(Char::isDigit).take(4)
            val cursor = next.selection.start.coerceIn(0, digits.length)
            fieldValue = next.copy(text = digits, selection = TextRange(cursor))
            if (commitOnEachKeystroke) {
              val parsed = digits.toIntOrNull()
              if (parsed != null && parsed in minValue..maxValue && parsed != value) {
                onValueChange(parsed)
              }
            }
          },
          onFocusGain = {
            isFocused = true
            fieldValue = fieldValue.copy(selection = TextRange(0, fieldValue.text.length))
          },
          onFocusLost = {
            if (isFocused) {
              isFocused = false
              commitCurrentText()
            }
          },
          onDone = {
            isFocused = false
            commitCurrentText()
            focusManager.clearFocus()
          },
          testTag = "${testTagPrefix}_input",
          modifier = Modifier.weight(1f),
        )

        Surface(
          shape = RoundedCornerShape(10.dp),
          color = if (enabled && displayedValue < maxValue) CiosIceBlue else Color(0xFFE2E8F0),
        ) {
          IconButton(
            onClick = { if (displayedValue < maxValue) stepBy(1) },
            enabled = enabled && displayedValue < maxValue,
            modifier = Modifier.size(48.dp).testTag("${testTagPrefix}_plus"),
          ) {
            Icon(
              imageVector = Icons.Default.Add,
              contentDescription = "$label verhogen",
              tint = if (enabled && displayedValue < maxValue) CiosCyanDark else CiosTextSecondary,
            )
          }
        }
      }
    }
  }
}

@Composable
private fun EditableStepperNumberBox(
  fieldValue: TextFieldValue,
  isFocused: Boolean,
  enabled: Boolean,
  onFieldValueChange: (TextFieldValue) -> Unit,
  onFocusGain: () -> Unit,
  onFocusLost: () -> Unit,
  onDone: () -> Unit,
  testTag: String,
  modifier: Modifier = Modifier,
) {
  Surface(
    modifier = modifier.heightIn(min = 48.dp),
    shape = RoundedCornerShape(10.dp),
    color = if (enabled) CiosSurface else Color(0xFFF1F5F9),
    border =
      BorderStroke(
        width = if (isFocused) 2.dp else 1.dp,
        color = if (isFocused) CiosCyan else CiosBorder,
      ),
  ) {
    Box(
      modifier = Modifier.padding(horizontal = 4.dp, vertical = 10.dp),
      contentAlignment = Alignment.Center,
    ) {
      BasicTextField(
        value = fieldValue,
        onValueChange = { if (enabled) onFieldValueChange(it) },
        enabled = enabled,
        singleLine = true,
        textStyle =
          MaterialTheme.typography.titleMedium.copy(
            fontFamily = JetBrainsMono,
            color = if (enabled) CiosTextPrimary else CiosTextSecondary,
            fontWeight = FontWeight.ExtraBold,
            textAlign = TextAlign.Center,
          ),
        cursorBrush = SolidColor(CiosCyanDark),
        keyboardOptions =
          KeyboardOptions(
            keyboardType = KeyboardType.Number,
            imeAction = ImeAction.Done,
          ),
        keyboardActions = KeyboardActions(onDone = { onDone() }),
        modifier =
          Modifier
            .fillMaxWidth()
            .onFocusChanged { focusState ->
              if (focusState.isFocused) {
                onFocusGain()
              } else {
                onFocusLost()
              }
            }
            .testTag(testTag),
      )
    }
  }
}
