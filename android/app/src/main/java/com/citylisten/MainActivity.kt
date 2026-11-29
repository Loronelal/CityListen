package com.citylisten

import android.os.Bundle
import androidx.activity.ComponentActivity
import androidx.activity.compose.setContent
import androidx.activity.enableEdgeToEdge
import com.citylisten.presentation.navigation.CityListenRoot
import dagger.hilt.android.AndroidEntryPoint

/**
 * Единственная Activity, включающая режим edge-to-edge и монтирующая корневой Compose UI.
 */
@AndroidEntryPoint
class MainActivity : ComponentActivity() {
    /**
     * Создаёт Activity, включает режим edge-to-edge и задаёт дерево контента Compose.
     */
    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        enableEdgeToEdge()
        setContent {
            CityListenRoot()
        }
    }
}
