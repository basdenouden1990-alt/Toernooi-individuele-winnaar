package com.example.domain

import android.content.ContentResolver
import android.net.Uri
import android.util.Xml
import com.example.model.Player
import java.io.ByteArrayInputStream
import java.io.InputStream
import java.util.UUID
import java.util.zip.ZipInputStream
import org.xmlpull.v1.XmlPullParser

data class ImportedPlayersResult(
  val players: List<Player>,
  val skippedRows: Int,
  val sourceFormat: String,
)

object CsvAndExcelParser {

  fun parseUri(
    contentResolver: ContentResolver,
    uri: Uri,
    displayName: String?,
  ): Result<ImportedPlayersResult> {
    return runCatching {
      val bytes =
        contentResolver.openInputStream(uri)?.use { it.readBytes() }
          ?: throw IllegalStateException("Kon het geselecteerde bestand niet openen.")

      val lowerName = (displayName ?: uri.lastPathSegment ?: "").lowercase()
      val isZipMagic = bytes.size >= 4 && bytes[0] == 0x50.toByte() && bytes[1] == 0x4B.toByte()

      when {
        lowerName.endsWith(".xlsx") || isZipMagic -> parseXlsxBytes(bytes)
        lowerName.endsWith(".xls") ->
          throw IllegalArgumentException(
            "Oud .xls-formaat wordt niet ondersteund. Sla het Excel-bestand op als .xlsx of .csv."
          )
        else -> parseDelimitedText(bytes.toString(Charsets.UTF_8))
      }
    }
  }

  fun parseDelimitedText(rawText: String): ImportedPlayersResult {
    val lines =
      rawText
        .removePrefix("\uFEFF")
        .lines()
        .map { it.trim() }
        .filter { it.isNotEmpty() }

    if (lines.isEmpty()) {
      return ImportedPlayersResult(emptyList(), 0, "CSV/Tekst")
    }

    val delimiter = detectDelimiter(lines.first())
    val parsed = mutableListOf<Player>()
    var skipped = 0

    lines.forEachIndexed { index, line ->
      val cells = splitCsvLine(line, delimiter).map { it.trim().trim('"') }
      val firstCell = cells.firstOrNull().orEmpty()
      val secondCell = cells.getOrNull(1).orEmpty()

      if (index == 0 && isHeaderRow(firstCell, secondCell)) {
        return@forEachIndexed
      }

      if (firstCell.isBlank()) {
        skipped++
        return@forEachIndexed
      }

      val parsedLevel = secondCell.toIntOrNull()?.takeIf { it in 1..5 } ?: 3
      parsed += Player(id = UUID.randomUUID().toString(), name = firstCell, level = parsedLevel)
    }

    return ImportedPlayersResult(parsed, skipped, "CSV/Tekst")
  }

  private fun parseXlsxBytes(bytes: ByteArray): ImportedPlayersResult {
    var sharedStringsBytes: ByteArray? = null
    var firstSheetBytes: ByteArray? = null

    ZipInputStream(ByteArrayInputStream(bytes)).use { zis ->
      var entry = zis.nextEntry
      while (entry != null) {
        val name = entry.name.lowercase()
        when {
          name == "xl/sharedstrings.xml" -> sharedStringsBytes = zis.readBytes()
          name == "xl/worksheets/sheet1.xml" -> firstSheetBytes = zis.readBytes()
          firstSheetBytes == null && name.startsWith("xl/worksheets/sheet") && name.endsWith(".xml") ->
            firstSheetBytes = zis.readBytes()
        }
        zis.closeEntry()
        entry = zis.nextEntry
      }
    }

    val sheetBytes =
      firstSheetBytes
        ?: throw IllegalArgumentException("Geen geldig werkblad gevonden in het Excel-bestand (.xlsx).")

    val sharedStrings =
      sharedStringsBytes?.let { parseSharedStrings(ByteArrayInputStream(it)) } ?: emptyList()
    val rows = parseSheetRows(ByteArrayInputStream(sheetBytes), sharedStrings)

    val parsed = mutableListOf<Player>()
    var skipped = 0
    rows.forEachIndexed { index, row ->
      val name = row.getOrNull(0)?.trim().orEmpty()
      val levelRaw = row.getOrNull(1)?.trim().orEmpty()
      if (index == 0 && isHeaderRow(name, levelRaw)) {
        return@forEachIndexed
      }
      if (name.isBlank()) {
        skipped++
        return@forEachIndexed
      }
      val level = levelRaw.toDoubleOrNull()?.toInt()?.takeIf { it in 1..5 } ?: 3
      parsed += Player(id = UUID.randomUUID().toString(), name = name, level = level)
    }

    return ImportedPlayersResult(parsed, skipped, "Excel (.xlsx)")
  }

  private fun parseSharedStrings(input: InputStream): List<String> {
    val strings = mutableListOf<String>()
    val parser = Xml.newPullParser()
    parser.setInput(input, "UTF-8")
    var event = parser.eventType
    var insideSi = false
    val currentText = StringBuilder()
    while (event != XmlPullParser.END_DOCUMENT) {
      when (event) {
        XmlPullParser.START_TAG -> {
          if (parser.name == "si") {
            insideSi = true
            currentText.clear()
          } else if (insideSi && parser.name == "t") {
            currentText.append(parser.nextText())
          }
        }
        XmlPullParser.END_TAG -> {
          if (parser.name == "si") {
            strings += currentText.toString()
            insideSi = false
          }
        }
      }
      event = parser.next()
    }
    return strings
  }

  private fun parseSheetRows(input: InputStream, sharedStrings: List<String>): List<List<String>> {
    val rows = mutableListOf<List<String>>()
    val parser = Xml.newPullParser()
    parser.setInput(input, "UTF-8")
    var event = parser.eventType
    var currentRow = mutableListOf<String>()
    var currentType: String? = null
    var cellRef: String? = null
    var inCell = false

    while (event != XmlPullParser.END_DOCUMENT) {
      when (event) {
        XmlPullParser.START_TAG -> {
          when (parser.name) {
            "row" -> currentRow = mutableListOf()
            "c" -> {
              inCell = true
              currentType = parser.getAttributeValue(null, "t")
              cellRef = parser.getAttributeValue(null, "r")
            }
            "v" -> {
              if (inCell) {
                val rawVal = parser.nextText()
                val value =
                  if (currentType == "s") {
                    rawVal.toIntOrNull()?.let { sharedStrings.getOrNull(it) } ?: ""
                  } else {
                    rawVal
                  }
                placeCellValue(currentRow, cellRef, value)
              }
            }
            "t" -> {
              if (inCell && currentType == "inlineStr") {
                placeCellValue(currentRow, cellRef, parser.nextText())
              }
            }
          }
        }
        XmlPullParser.END_TAG -> {
          when (parser.name) {
            "c" -> {
              inCell = false
              currentType = null
              cellRef = null
            }
            "row" -> if (currentRow.any { it.isNotBlank() }) rows += currentRow
          }
        }
      }
      event = parser.next()
    }
    return rows
  }

  private fun placeCellValue(row: MutableList<String>, cellRef: String?, value: String) {
    val colIndex = columnIndexFromRef(cellRef)
    while (row.size <= colIndex) row.add("")
    row[colIndex] = value
  }

  private fun columnIndexFromRef(ref: String?): Int {
    if (ref.isNullOrBlank()) return 0
    val letters = ref.takeWhile { it.isLetter() }.uppercase()
    if (letters.isEmpty()) return 0
    var col = 0
    for (ch in letters) {
      col = col * 26 + (ch - 'A' + 1)
    }
    return (col - 1).coerceAtLeast(0)
  }

  private fun detectDelimiter(header: String): Char {
    val counts = listOf(';', ',', '\t').associateWith { sep -> header.count { it == sep } }
    return counts.maxByOrNull { it.value }?.takeIf { it.value > 0 }?.key ?: ';'
  }

  private fun splitCsvLine(line: String, delimiter: Char): List<String> {
    val result = mutableListOf<String>()
    val current = StringBuilder()
    var inQuotes = false
    for (ch in line) {
      when {
        ch == '"' -> inQuotes = !inQuotes
        ch == delimiter && !inQuotes -> {
          result += current.toString()
          current.clear()
        }
        else -> current.append(ch)
      }
    }
    result += current.toString()
    return result
  }

  private fun isHeaderRow(first: String, second: String): Boolean {
    val f = first.lowercase()
    val s = second.lowercase()
    return f in setOf("naam", "speler", "spelersnaam", "name", "player") ||
      s in setOf("niveau", "level", "sterkte")
  }
}
