package com.example

import com.example.ui.components.LedMatrixFont
import com.example.ui.components.formatLedClock
import java.util.Calendar
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertNull
import org.junit.Assert.assertTrue
import org.junit.Test

class LedMatrixClockTest {

  @Test
  fun glyphs_coverAllDigitsLettersAndPunctuation() {
    val required = ('0'..'9') + ('A'..'Z') + listOf(':', '/', '-', '.', ' ')
    required.forEach { ch ->
      val glyph = LedMatrixFont.glyphFor(ch)
      assertEquals(LedMatrixFont.ROWS, glyph.size)
      if (ch != ' ') {
        assertTrue("Expected lit pixels for '$ch'", glyph.any { it != 0 })
      }
    }
  }

  @Test
  fun normalizeChar_stripsPortugueseAccents() {
    assertEquals('A', LedMatrixFont.normalizeChar('á'))
    assertEquals('C', LedMatrixFont.normalizeChar('ç'))
    assertEquals('E', LedMatrixFont.normalizeChar('ê'))
    assertEquals('O', LedMatrixFont.normalizeChar('õ'))
    assertEquals('U', LedMatrixFont.normalizeChar('ú'))
  }

  @Test
  fun formatLedClock_24hAnd12hAndColonBlinkWorkCorrectly() {
    val cal =
      Calendar.getInstance().apply {
        set(2026, Calendar.DECEMBER, 5, 14, 7, 31) // Saturday Dec 5, 2026 14:07:31
      }

    val f24 =
      formatLedClock(
        timeMillis = cal.timeInMillis,
        use24Hour = true,
        showSeconds = true,
        blinkColon = true,
      )
    assertEquals("14:07:31", f24.timeText)
    assertFalse(f24.colonVisible) // odd second
    assertNull(f24.amPmText)
    assertEquals("SAB 05 DEZ", f24.dateText)

    val f12 =
      formatLedClock(
        timeMillis = cal.timeInMillis,
        use24Hour = false,
        showSeconds = false,
        blinkColon = false,
      )
    assertEquals("02:07", f12.timeText)
    assertTrue(f12.colonVisible)
    assertEquals("PM", f12.amPmText)
  }
}
