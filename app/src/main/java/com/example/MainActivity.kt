package com.example

import android.app.Activity
import android.content.ClipData
import android.content.ClipboardManager
import android.content.Context
import android.content.Intent
import android.os.Bundle
import android.provider.OpenableColumns
import androidx.core.content.FileProvider
import java.io.File
import androidx.activity.ComponentActivity
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.compose.setContent
import androidx.activity.enableEdgeToEdge
import androidx.activity.result.PickVisualMediaRequest
import androidx.activity.result.contract.ActivityResultContracts
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.BoxWithConstraints
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.WindowInsets
import androidx.compose.foundation.layout.fillMaxHeight
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.navigationBars
import androidx.compose.foundation.layout.padding
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.CalendarMonth
import androidx.compose.material.icons.filled.EmojiEvents
import androidx.compose.material.icons.filled.Settings
import androidx.compose.material.icons.filled.VerifiedUser
import androidx.compose.material.icons.outlined.CalendarMonth
import androidx.compose.material.icons.outlined.EmojiEvents
import androidx.compose.material.icons.outlined.Settings
import androidx.compose.material.icons.outlined.VerifiedUser
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.NavigationBar
import androidx.compose.material3.NavigationBarItem
import androidx.compose.material3.NavigationBarItemDefaults
import androidx.compose.material3.NavigationRail
import androidx.compose.material3.NavigationRailItem
import androidx.compose.material3.NavigationRailItemDefaults
import androidx.compose.material3.Scaffold
import androidx.compose.material3.SnackbarHost
import androidx.compose.material3.SnackbarHostState
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.unit.dp
import androidx.core.view.WindowCompat
import androidx.core.view.WindowInsetsCompat
import androidx.core.view.WindowInsetsControllerCompat
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import androidx.lifecycle.viewmodel.compose.viewModel
import com.example.ui.components.CiosHeader
import com.example.ui.screens.AuditScreen
import com.example.ui.screens.LiveTvScreen
import com.example.ui.screens.ScheduleScreen
import com.example.ui.screens.SettingsScreen
import com.example.ui.screens.StandingsScreen
import com.example.ui.theme.CiosBackground
import com.example.ui.theme.CiosCyanDark
import com.example.ui.theme.CiosIceBlue
import com.example.ui.theme.CiosSurface
import com.example.ui.theme.CiosTextPrimary
import com.example.ui.theme.ToernooiPlannerTheme
import com.example.viewmodel.AppTab
import com.example.viewmodel.TournamentViewModel

class MainActivity : ComponentActivity() {
  override fun onCreate(savedInstanceState: Bundle?) {
    super.onCreate(savedInstanceState)
    enableEdgeToEdge()
    setContent {
      ToernooiPlannerTheme {
        ToernooiPlannerApp()
      }
    }
  }
}

@Composable
fun ToernooiPlannerApp(
  viewModel: TournamentViewModel = viewModel(),
) {
  val uiState by viewModel.uiState.collectAsStateWithLifecycle()
  val context = LocalContext.current
  val snackbarHostState = remember { SnackbarHostState() }

  // Volledig scherm beheren voor TV-modus
  LaunchedEffect(uiState.isFullscreen) {
    val window = (context as? Activity)?.window ?: return@LaunchedEffect
    val controller = WindowCompat.getInsetsController(window, window.decorView)
    controller.systemBarsBehavior =
      WindowInsetsControllerCompat.BEHAVIOR_SHOW_TRANSIENT_BARS_BY_SWIPE
    if (uiState.isFullscreen) {
      controller.hide(WindowInsetsCompat.Type.systemBars())
    } else {
      controller.show(WindowInsetsCompat.Type.systemBars())
    }
  }

  // Statusmeldingen via Snackbar
  LaunchedEffect(uiState.statusMessage) {
    val msg = uiState.statusMessage ?: return@LaunchedEffect
    snackbarHostState.showSnackbar(msg)
    viewModel.consumeStatusMessage()
  }

  // Launchers (zero storage permissions via Photo Picker & SAF)
  val logoPickerLauncher =
    rememberLauncherForActivityResult(ActivityResultContracts.PickVisualMedia()) { uri ->
      if (uri != null) {
        viewModel.saveCustomLogoFromUri(uri)
      }
    }

  var pendingReplaceOnImport by remember { mutableStateOf(true) }
  val playerImportLauncher =
    rememberLauncherForActivityResult(ActivityResultContracts.OpenDocument()) { uri ->
      if (uri != null) {
        val displayName = queryFileDisplayName(context, uri)
        viewModel.importPlayersFromUri(uri, displayName, pendingReplaceOnImport)
      }
    }

  val snapshotImportLauncher =
    rememberLauncherForActivityResult(ActivityResultContracts.OpenDocument()) { uri ->
      if (uri != null) {
        viewModel.importSnapshotFromUri(uri)
      }
    }

  var pendingExportContent by remember { mutableStateOf("") }
  var pendingExportSuccessMessage by remember { mutableStateOf("") }

  val snapshotExportLauncher =
    rememberLauncherForActivityResult(ActivityResultContracts.CreateDocument("application/json")) { uri ->
      if (uri != null) {
        viewModel.writeExportToUri(uri, pendingExportContent, pendingExportSuccessMessage)
      }
    }

  val csvExportLauncher =
    rememberLauncherForActivityResult(ActivityResultContracts.CreateDocument("text/csv")) { uri ->
      if (uri != null) {
        viewModel.writeExportToUri(uri, pendingExportContent, pendingExportSuccessMessage)
      }
    }

  val auditExportLauncher =
    rememberLauncherForActivityResult(ActivityResultContracts.CreateDocument("text/plain")) { uri ->
      if (uri != null) {
        viewModel.writeExportToUri(uri, pendingExportContent, pendingExportSuccessMessage)
      }
    }

  val laptopHtmlExportLauncher =
    rememberLauncherForActivityResult(ActivityResultContracts.CreateDocument("text/html")) { uri ->
      if (uri != null) {
        viewModel.writeExportToUri(uri, pendingExportContent, pendingExportSuccessMessage)
      }
    }

  val triggerExportSnapshot = {
    viewModel.buildSnapshotJsonForExport().onSuccess { json ->
      pendingExportContent = json
      pendingExportSuccessMessage = "Momentopname geëxporteerd naar JSON-bestand."
      snapshotExportLauncher.launch("toernooi_momentopname.json")
    }.onFailure { err ->
      viewModel.showMessage(err.message ?: "Momentopname exporteren mislukt.")
    }
    Unit
  }

  val triggerExportCsv = {
    viewModel.buildCsvForExport().onSuccess { csv ->
      pendingExportContent = csv
      pendingExportSuccessMessage = "Speelschema en klassement geëxporteerd als CSV."
      csvExportLauncher.launch("toernooi_overzicht.csv")
    }.onFailure { err ->
      viewModel.showMessage(err.message ?: "CSV exporteren mislukt.")
    }
    Unit
  }

  val triggerExportAudit = {
    viewModel.buildAuditForExport().onSuccess { report ->
      pendingExportContent = report
      pendingExportSuccessMessage = "Controlerapport geëxporteerd."
      auditExportLauncher.launch("toernooi_controle.txt")
    }.onFailure { err ->
      viewModel.showMessage(err.message ?: "Controle exporteren mislukt.")
    }
    Unit
  }

  val triggerExportLaptopHtml = {
    runCatching {
      val template =
        context.assets.open("toernooi_planner_laptop.html").bufferedReader(Charsets.UTF_8).use {
          it.readText()
        }
      viewModel.buildWebHtmlWithCurrentTournament(template)
    }.onSuccess { html ->
      pendingExportContent = html
      pendingExportSuccessMessage = "Webversie (.html) opgeslagen inclusief huidig toernooi."
      laptopHtmlExportLauncher.launch("toernooi-planner-web.html")
    }.onFailure { err ->
      viewModel.showMessage(err.message ?: "Webversie exporteren mislukt.")
    }
    Unit
  }

  val triggerShareWebHtml = {
    runCatching {
      val template =
        context.assets.open("toernooi_planner_laptop.html").bufferedReader(Charsets.UTF_8).use {
          it.readText()
        }
      val html = viewModel.buildWebHtmlWithCurrentTournament(template)
      val exportDir = File(context.cacheDir, "exports").apply { mkdirs() }
      val outFile = File(exportDir, "toernooi-planner-web.html")
      outFile.writeText(html, Charsets.UTF_8)
      val contentUri =
        FileProvider.getUriForFile(context, "${context.packageName}.fileprovider", outFile)
      val shareIntent =
        Intent(Intent.ACTION_SEND).apply {
          type = "text/html"
          putExtra(Intent.EXTRA_STREAM, contentUri)
          putExtra(Intent.EXTRA_SUBJECT, "${uiState.settings.tournamentTitle} — Webversie")
          addFlags(Intent.FLAG_GRANT_READ_URI_PERMISSION)
        }
      context.startActivity(Intent.createChooser(shareIntent, "Webversie delen"))
    }.onFailure { err ->
      viewModel.showMessage(err.message ?: "Webversie delen mislukt.")
    }
    Unit
  }

  val triggerCopyText = {
    val text = viewModel.buildClipboardSummary()
    val clipboard = context.getSystemService(Context.CLIPBOARD_SERVICE) as? ClipboardManager
    clipboard?.setPrimaryClip(ClipData.newPlainText("Toernooi Planner", text))
    viewModel.showMessage("Overzicht en standen gekopieerd naar het klembord.")
  }

  val triggerLogoPick = {
    logoPickerLauncher.launch(
      PickVisualMediaRequest(ActivityResultContracts.PickVisualMedia.ImageOnly)
    )
  }

  if (uiState.isLiveModeOpen) {
    LiveTvScreen(
      uiState = uiState,
      onBack = { viewModel.closeLiveMode() },
      onToggleTvMode = { viewModel.toggleTvMode() },
      onToggleFullscreen = { viewModel.toggleFullscreen() },
      onStartTimer = { viewModel.startTimer() },
      onPauseTimer = { viewModel.pauseTimer() },
      onResetTimer = { viewModel.resetTimer() },
      onSelectRound = { viewModel.setLiveRound(it) },
      onSelectField = { viewModel.setLiveFieldFilter(it) },
      onSaveScore = { id, a, b -> viewModel.saveMatchScore(id, a, b) },
      onClearScore = { id -> viewModel.clearMatchScore(id) },
    )
    return
  }

  BoxWithConstraints(modifier = Modifier.fillMaxSize()) {
    val useNavigationRail = maxWidth >= 700.dp
    val isCompactWidth = maxWidth < 460.dp

    Scaffold(
      containerColor = CiosBackground,
      snackbarHost = { SnackbarHost(hostState = snackbarHostState) },
      topBar = {
        CiosHeader(
          tournamentTitle = uiState.settings.tournamentTitle,
          organizationName = uiState.settings.organizationName,
          customLogoPath = uiState.customLogoPath,
          isCompactWidth = isCompactWidth,
          lastSavedLabel = uiState.lastSavedLabel,
          onLogoClick = triggerLogoPick,
          onQuickSave = { viewModel.saveTournamentNow() },
          onOpenLiveMode = { viewModel.openLiveMode(tvMode = false) },
        )
      },
      bottomBar = {
        if (!useNavigationRail) {
          NavigationBar(
            containerColor = CiosSurface,
            windowInsets = WindowInsets.navigationBars,
          ) {
            AppTab.entries.forEach { tab ->
              val selected = uiState.selectedTab == tab
              NavigationBarItem(
                selected = selected,
                onClick = { viewModel.selectTab(tab) },
                icon = {
                  Icon(
                    imageVector = tabIcon(tab, selected),
                    contentDescription = tab.label,
                  )
                },
                label = {
                  Text(
                    text = tab.label,
                    style = MaterialTheme.typography.labelSmall,
                    maxLines = 1,
                  )
                },
                colors =
                  NavigationBarItemDefaults.colors(
                    selectedIconColor = CiosCyanDark,
                    selectedTextColor = CiosCyanDark,
                    indicatorColor = CiosIceBlue,
                    unselectedIconColor = CiosTextPrimary.copy(alpha = 0.65f),
                    unselectedTextColor = CiosTextPrimary.copy(alpha = 0.65f),
                  ),
                modifier = Modifier.testTag("nav_tab_${tab.name.lowercase()}"),
              )
            }
          }
        }
      },
    ) { innerPadding ->
      Row(
        modifier = Modifier.fillMaxSize().padding(innerPadding),
      ) {
        if (useNavigationRail) {
          NavigationRail(
            containerColor = CiosSurface,
            modifier = Modifier.fillMaxHeight(),
          ) {
            AppTab.entries.forEach { tab ->
              val selected = uiState.selectedTab == tab
              NavigationRailItem(
                selected = selected,
                onClick = { viewModel.selectTab(tab) },
                icon = {
                  Icon(
                    imageVector = tabIcon(tab, selected),
                    contentDescription = tab.label,
                  )
                },
                label = { Text(tab.label) },
                colors =
                  NavigationRailItemDefaults.colors(
                    selectedIconColor = CiosCyanDark,
                    selectedTextColor = CiosCyanDark,
                    indicatorColor = CiosIceBlue,
                  ),
                modifier = Modifier.testTag("rail_tab_${tab.name.lowercase()}"),
              )
            }
          }
        }

        Box(modifier = Modifier.weight(1f).fillMaxHeight()) {
          when (uiState.selectedTab) {
            AppTab.INSTELLINGEN ->
              SettingsScreen(
                uiState = uiState,
                onUpdateSettings = { viewModel.updateSettings(it) },
                onSetTargetPlayerCount = { viewModel.setTargetPlayerCount(it) },
                onAddPlayer = { name, level -> viewModel.addPlayer(name, level) },
                onRemovePlayer = { viewModel.removePlayer(it) },
                onReactivatePlayer = { viewModel.reactivatePlayer(it) },
                onUpdatePlayerName = { id, name -> viewModel.updatePlayerName(id, name) },
                onUpdatePlayerLevel = { id, lvl -> viewModel.updatePlayerLevel(id, lvl) },
                onSearchQueryChange = { viewModel.updatePlayerSearchQuery(it) },
                onImportFileClick = { replace ->
                  pendingReplaceOnImport = replace
                  playerImportLauncher.launch(
                    arrayOf(
                      "text/csv",
                      "text/comma-separated-values",
                      "text/plain",
                      "application/vnd.openxmlformats-officedocument.spreadsheetml.sheet",
                      "*/*",
                    )
                  )
                },
                onImportPastedText = { txt, replace ->
                  viewModel.importPlayersFromText(txt, replace)
                },
                onPickLogoClick = triggerLogoPick,
                onResetLogoClick = { viewModel.resetCustomLogo() },
                onGenerateSchedule = { viewModel.generateSchedule(navigateToSchedule = true) },
                onSaveTournament = { viewModel.saveTournamentNow() },
                onResumeTournament = { viewModel.resumeTournamentNow() },
                onExportSnapshot = triggerExportSnapshot,
                onImportSnapshot = {
                  snapshotImportLauncher.launch(arrayOf("application/json", "*/*"))
                },
                onExportCsv = triggerExportCsv,
                onExportAudit = triggerExportAudit,
                onExportLaptopHtml = triggerExportLaptopHtml,
                onShareWebHtml = triggerShareWebHtml,
                onCopyText = triggerCopyText,
              )

            AppTab.SPEELSCHEMA ->
              ScheduleScreen(
                uiState = uiState,
                onSelectRoundFilter = { viewModel.setRoundFilter(it) },
                onRegenerateSchedule = { viewModel.generateSchedule(navigateToSchedule = false) },
                onSaveScore = { id, a, b -> viewModel.saveMatchScore(id, a, b) },
                onClearScore = { id -> viewModel.clearMatchScore(id) },
                onAddPlayerMidTournament = { name, level -> viewModel.addPlayer(name, level) },
                onRemovePlayerMidTournament = { id -> viewModel.removePlayer(id) },
                onReactivatePlayerMidTournament = { id -> viewModel.reactivatePlayer(id) },
                onExportCsv = triggerExportCsv,
                onCopyText = triggerCopyText,
                onGoToSettings = { viewModel.selectTab(AppTab.INSTELLINGEN) },
              )

            AppTab.KLASSEMENT ->
              StandingsScreen(
                uiState = uiState,
                onExportCsv = triggerExportCsv,
                onCopyText = triggerCopyText,
              )

            AppTab.CONTROLE ->
              AuditScreen(
                uiState = uiState,
                onExportAudit = triggerExportAudit,
                onCopyText = triggerCopyText,
              )
          }
        }
      }
    }
  }
}

private fun tabIcon(tab: AppTab, selected: Boolean) =
  when (tab) {
    AppTab.INSTELLINGEN -> if (selected) Icons.Filled.Settings else Icons.Outlined.Settings
    AppTab.SPEELSCHEMA -> if (selected) Icons.Filled.CalendarMonth else Icons.Outlined.CalendarMonth
    AppTab.KLASSEMENT -> if (selected) Icons.Filled.EmojiEvents else Icons.Outlined.EmojiEvents
    AppTab.CONTROLE -> if (selected) Icons.Filled.VerifiedUser else Icons.Outlined.VerifiedUser
  }

private fun queryFileDisplayName(context: Context, uri: android.net.Uri): String? {
  return runCatching {
    context.contentResolver.query(uri, arrayOf(OpenableColumns.DISPLAY_NAME), null, null, null)
      ?.use { cursor ->
        if (cursor.moveToFirst()) {
          val idx = cursor.getColumnIndex(OpenableColumns.DISPLAY_NAME)
          if (idx >= 0) cursor.getString(idx) else null
        } else {
          null
        }
      }
  }.getOrNull()
}
