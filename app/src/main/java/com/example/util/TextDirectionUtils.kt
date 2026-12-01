package com.example.util

import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.text.style.TextDirection
import androidx.compose.ui.unit.LayoutDirection
import java.util.Locale

object TextDirectionUtils {
  private const val FSI = '\u2068'
  private const val PDI = '\u2069'

  fun isRtlText(text: String): Boolean {
    if (text.isBlank()) return false
    var rtlCount = 0
    var ltrCount = 0
    var firstStrong: Byte? = null

    var i = 0
    while (i < text.length) {
      val cp = text.codePointAt(i)
      i += Character.charCount(cp)
      when (Character.getDirectionality(cp)) {
        Character.DIRECTIONALITY_RIGHT_TO_LEFT,
        Character.DIRECTIONALITY_RIGHT_TO_LEFT_ARABIC,
        Character.DIRECTIONALITY_RIGHT_TO_LEFT_EMBEDDING,
        Character.DIRECTIONALITY_RIGHT_TO_LEFT_OVERRIDE -> {
          rtlCount++
          if (firstStrong == null) firstStrong = Character.DIRECTIONALITY_RIGHT_TO_LEFT
        }
        Character.DIRECTIONALITY_LEFT_TO_RIGHT,
        Character.DIRECTIONALITY_LEFT_TO_RIGHT_EMBEDDING,
        Character.DIRECTIONALITY_LEFT_TO_RIGHT_OVERRIDE -> {
          ltrCount++
          if (firstStrong == null) firstStrong = Character.DIRECTIONALITY_LEFT_TO_RIGHT
        }
      }
    }

    if (rtlCount == 0) return false
    if (ltrCount == 0) return true
    if (rtlCount >= ltrCount) return true
    return firstStrong == Character.DIRECTIONALITY_RIGHT_TO_LEFT && rtlCount * 2 >= ltrCount
  }

  fun isNeutralDirection(text: String): Boolean {
    var i = 0
    while (i < text.length) {
      val cp = text.codePointAt(i)
      i += Character.charCount(cp)
      when (Character.getDirectionality(cp)) {
        Character.DIRECTIONALITY_RIGHT_TO_LEFT,
        Character.DIRECTIONALITY_RIGHT_TO_LEFT_ARABIC,
        Character.DIRECTIONALITY_RIGHT_TO_LEFT_EMBEDDING,
        Character.DIRECTIONALITY_RIGHT_TO_LEFT_OVERRIDE,
        Character.DIRECTIONALITY_LEFT_TO_RIGHT,
        Character.DIRECTIONALITY_LEFT_TO_RIGHT_EMBEDDING,
        Character.DIRECTIONALITY_LEFT_TO_RIGHT_OVERRIDE -> return false
      }
    }
    return true
  }

  fun isArticleRtl(
    title: String,
    excerpt: String = "",
    paragraphs: List<String> = emptyList(),
  ): Boolean {
    if (!isNeutralDirection(title)) return isRtlText(title)
    if (!isNeutralDirection(excerpt)) return isRtlText(excerpt)
    for (p in paragraphs) {
      if (!isNeutralDirection(p)) return isRtlText(p)
    }
    return false
  }

  fun textDirectionFor(text: String, fallbackRtl: Boolean = false): TextDirection =
    when {
      isNeutralDirection(text) -> if (fallbackRtl) TextDirection.Rtl else TextDirection.Ltr
      isRtlText(text) -> TextDirection.Rtl
      else -> TextDirection.Ltr
    }

  fun textAlignFor(text: String, fallbackRtl: Boolean = false): TextAlign =
    when {
      isNeutralDirection(text) -> if (fallbackRtl) TextAlign.Right else TextAlign.Left
      isRtlText(text) -> TextAlign.Right
      else -> TextAlign.Left
    }

  fun layoutDirectionFor(isRtl: Boolean): LayoutDirection =
    if (isRtl) LayoutDirection.Rtl else LayoutDirection.Ltr

  fun hasComplexScript(text: String): Boolean {
    var i = 0
    while (i < text.length) {
      val cp = text.codePointAt(i)
      i += Character.charCount(cp)
      if (cp > 0x024F && Character.isLetter(cp)) {
        return true
      }
    }
    return false
  }

  fun bidiIsolate(text: String): String =
    if (text.isBlank()) text else "$FSI$text$PDI"

  fun firstDisplaySymbol(text: String): String {
    val trimmed = text.trim()
    if (trimmed.isEmpty()) return "?"
    val cp = trimmed.codePointAt(0)
    return String(Character.toChars(cp)).uppercase(Locale.ROOT)
  }
}
