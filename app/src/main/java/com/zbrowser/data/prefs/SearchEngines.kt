package com.zbrowser.data.prefs

data class SearchEngine(val name: String, val template: String)

val SEARCH_ENGINES = listOf(
    SearchEngine("DuckDuckGo", DEFAULT_SEARCH_ENGINE),
    SearchEngine("Google", "https://www.google.com/search?q=%s"),
    SearchEngine("Bing", "https://www.bing.com/search?q=%s"),
    SearchEngine("Brave Search", "https://search.brave.com/search?q=%s"),
)
