package com.zbrowser

import android.os.Bundle
import androidx.activity.ComponentActivity
import androidx.activity.compose.setContent
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.material3.Surface
import androidx.compose.ui.Modifier
import androidx.core.view.doOnPreDraw
import com.zbrowser.engine.TabManager
import com.zbrowser.ui.browser.BrowserScreen
import com.zbrowser.ui.theme.ZBg
import com.zbrowser.ui.theme.ZBrowserTheme
import dagger.hilt.android.AndroidEntryPoint
import javax.inject.Inject

@AndroidEntryPoint
class MainActivity : ComponentActivity() {

    @Inject lateinit var tabManager: TabManager

    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        setContent {
            ZBrowserTheme {
                Surface(modifier = Modifier.fillMaxSize(), color = ZBg) {
                    BrowserScreen()
                }
            }
        }
        window.decorView.doOnPreDraw { it.post { tabManager.start() } }
    }
}
