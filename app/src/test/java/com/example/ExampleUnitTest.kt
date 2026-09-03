package com.example

import com.example.data.model.AppThemeMode
import org.junit.Assert.assertEquals
import org.junit.Assert.assertNotNull
import org.junit.Test

class ExampleUnitTest {
  @Test
  fun addition_isCorrect() {
    assertEquals(4, 2 + 2)
  }

  @Test
  fun appThemeMode_hasExpectedValues() {
    assertEquals("跟随系统", AppThemeMode.SYSTEM.displayName)
    assertEquals("明亮白昼", AppThemeMode.LIGHT.displayName)
    assertEquals("暗夜深色", AppThemeMode.DARK.displayName)
    assertEquals(3, AppThemeMode.entries.size)
  }

  @Test
  fun snippetUiState_compactViewDefaultIsFalse() {
    val state = com.example.ui.viewmodel.SnippetUiState()
    assertEquals(false, state.isCompactView)
    val toggledState = state.copy(isCompactView = true)
    assertEquals(true, toggledState.isCompactView)
  }
}

