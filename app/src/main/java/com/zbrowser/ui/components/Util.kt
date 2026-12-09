package com.zbrowser.ui.components

import android.net.Uri

fun hostOf(url: String): String = Uri.parse(url).host?.removePrefix("www.") ?: url
