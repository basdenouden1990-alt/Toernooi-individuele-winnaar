package com.example.data

import android.content.Context
import android.net.Uri
import com.example.model.TournamentSnapshot
import com.squareup.moshi.Moshi
import com.squareup.moshi.kotlin.reflect.KotlinJsonAdapterFactory
import java.io.File
import java.io.FileOutputStream
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.withContext

class TournamentStorage(private val context: Context) {

  private val moshi: Moshi =
    Moshi.Builder()
      .addLast(KotlinJsonAdapterFactory())
      .build()

  private val snapshotAdapter = moshi.adapter(TournamentSnapshot::class.java).indent("  ")

  private val autoSaveFile: File
    get() = File(context.filesDir, "tournament_autosave.json")

  private val manualSaveFile: File
    get() = File(context.filesDir, "tournament_saved_snapshot.json")

  private val customLogoFile: File
    get() = File(context.filesDir, "custom_cios_logo.png")

  fun serializeSnapshot(snapshot: TournamentSnapshot): String = snapshotAdapter.toJson(snapshot)

  fun deserializeSnapshot(json: String): TournamentSnapshot? =
    runCatching { snapshotAdapter.fromJson(json) }.getOrNull()

  suspend fun saveAutoSnapshot(snapshot: TournamentSnapshot) =
    withContext(Dispatchers.IO) {
      runCatching {
        autoSaveFile.writeText(serializeSnapshot(snapshot), Charsets.UTF_8)
      }
    }

  suspend fun loadAutoSnapshot(): TournamentSnapshot? =
    withContext(Dispatchers.IO) {
      if (!autoSaveFile.exists()) return@withContext null
      runCatching { deserializeSnapshot(autoSaveFile.readText(Charsets.UTF_8)) }.getOrNull()
    }

  suspend fun saveManualSnapshot(snapshot: TournamentSnapshot): Result<Unit> =
    withContext(Dispatchers.IO) {
      runCatching {
        val json = serializeSnapshot(snapshot)
        manualSaveFile.writeText(json, Charsets.UTF_8)
        autoSaveFile.writeText(json, Charsets.UTF_8)
      }
    }

  suspend fun loadManualSnapshot(): Result<TournamentSnapshot> =
    withContext(Dispatchers.IO) {
      runCatching {
        val target =
          when {
            manualSaveFile.exists() -> manualSaveFile
            autoSaveFile.exists() -> autoSaveFile
            else -> throw IllegalStateException("Geen opgeslagen toernooi gevonden om te hervatten.")
          }
        deserializeSnapshot(target.readText(Charsets.UTF_8))
          ?: throw IllegalStateException("Het opgeslagen toernooibestand kon niet worden gelezen.")
      }
    }

  fun hasSavedManualSnapshot(): Boolean = manualSaveFile.exists() || autoSaveFile.exists()

  suspend fun saveCustomLogoFromUri(uri: Uri): Result<String> =
    withContext(Dispatchers.IO) {
      runCatching {
        context.contentResolver.openInputStream(uri)?.use { input ->
          FileOutputStream(customLogoFile).use { output ->
            input.copyTo(output)
          }
        } ?: throw IllegalStateException("Kon het gekozen logo niet laden.")
        customLogoFile.absolutePath
      }
    }

  suspend fun clearCustomLogo() =
    withContext(Dispatchers.IO) {
      if (customLogoFile.exists()) {
        customLogoFile.delete()
      }
    }

  fun existingCustomLogoPath(): String? =
    customLogoFile.takeIf { it.exists() && it.length() > 0L }?.absolutePath

  suspend fun writeTextToUri(uri: Uri, content: String): Result<Unit> =
    withContext(Dispatchers.IO) {
      runCatching {
        context.contentResolver.openOutputStream(uri)?.use { out ->
          out.write(content.toByteArray(Charsets.UTF_8))
        } ?: throw IllegalStateException("Kon niet schrijven naar het gekozen bestand.")
      }
    }

  suspend fun readTextFromUri(uri: Uri): Result<String> =
    withContext(Dispatchers.IO) {
      runCatching {
        context.contentResolver.openInputStream(uri)?.use { input ->
          input.readBytes().toString(Charsets.UTF_8)
        } ?: throw IllegalStateException("Kon het gekozen bestand niet lezen.")
      }
    }
}
