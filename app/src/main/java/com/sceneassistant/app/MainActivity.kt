package com.sceneassistant.app

import android.os.Bundle
import androidx.activity.ComponentActivity
import androidx.activity.compose.setContent
import com.sceneassistant.app.data.SceneRepository
import com.sceneassistant.app.engine.SystemController
import com.sceneassistant.app.ui.AppRoot
import com.sceneassistant.app.ui.AppState
import com.sceneassistant.app.ui.AppTheme

class MainActivity : ComponentActivity() {
    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        val appContext = applicationContext
        val repo = SceneRepository(appContext)
        val controller = SystemController(appContext)
        val state = AppState(repo, controller)
        setContent {
            AppTheme {
                AppRoot(state)
            }
        }
    }
}
