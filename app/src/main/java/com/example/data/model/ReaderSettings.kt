package com.example.data.model

enum class ThemePreference(val storageValue: String) {
  SYSTEM("system"),
  LIGHT("light"),
  DARK("dark");

  companion object {
    fun fromStorage(value: String?): ThemePreference =
      entries.firstOrNull { it.storageValue == value } ?: SYSTEM
  }
}

data class ReaderPreferences(
  val theme: ThemePreference = ThemePreference.SYSTEM,
  val readerMode: Boolean = false,
  val textSizeStep: Int = 1,
  val sourceFilter: String = "all",
  val feedEnabledOverrides: Map<String, Boolean> = emptyMap(),
  val recentSearches: List<String> = emptyList(),
)
