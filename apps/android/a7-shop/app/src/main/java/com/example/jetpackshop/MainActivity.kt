package com.example.jetpackshop

import android.os.Bundle
import androidx.activity.ComponentActivity
import androidx.activity.compose.setContent
import androidx.activity.enableEdgeToEdge
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Surface
import androidx.compose.ui.Modifier
import com.example.jetpackshop.ui.navigation.ShopApp
import com.example.jetpackshop.ui.theme.JetpackShopTheme

/**
 * The single Activity. Like the default template: setContent { Theme { … } }.
 * Instead of Greeting("Android") it hosts the whole app (ShopApp): the Scaffold and NavHost.
 */
class MainActivity : ComponentActivity() {
    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        enableEdgeToEdge()
        setContent {
            JetpackShopTheme {
                Surface(modifier = Modifier.fillMaxSize(), color = MaterialTheme.colorScheme.background) {
                    ShopApp()
                }
            }
        }
    }
}
