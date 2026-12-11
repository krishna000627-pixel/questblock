package com.krishna.questblock.ui

import android.content.Intent
import android.graphics.Color
import android.os.Bundle
import androidx.activity.ComponentActivity
import androidx.activity.SystemBarStyle
import androidx.activity.compose.setContent
import androidx.activity.enableEdgeToEdge
import androidx.compose.ui.graphics.Color as ComposeColor
import com.krishna.questblock.data.Prefs
import com.krishna.questblock.service.KeepAlive
import dagger.hilt.android.AndroidEntryPoint
import javax.inject.Inject

@AndroidEntryPoint
class QuestHomeActivity : ComponentActivity() {

    @Inject lateinit var prefs: Prefs

    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        if (prefs.onboardingDone) KeepAlive.start(this)
        ColorPrimary = ComposeColor(prefs.accentArgb)
        ShopTheme = getSharedPreferences("questblock", MODE_PRIVATE).getString("shop_theme", "default") ?: "default"
        loadThemeMode(this)
        enableEdgeToEdge(
            statusBarStyle = SystemBarStyle.dark(Color.TRANSPARENT),
            navigationBarStyle = SystemBarStyle.dark(Color.TRANSPARENT),
        )
        setContent {
            QuestTheme {
                QuestHomeScreen(
                    onOpenQuestBlockRoute = { route ->
                        val intent = Intent(this@QuestHomeActivity, MainActivity::class.java).apply {
                            putExtra(EXTRA_OPEN_ROUTE, route)
                            addFlags(Intent.FLAG_ACTIVITY_NEW_TASK or Intent.FLAG_ACTIVITY_SINGLE_TOP)
                        }
                        startActivity(intent)
                    },
                )
            }
        }
    }
}
