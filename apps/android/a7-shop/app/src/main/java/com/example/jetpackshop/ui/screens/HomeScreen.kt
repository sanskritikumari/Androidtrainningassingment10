package com.example.jetpackshop.ui.screens

import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.verticalScroll
import androidx.compose.material3.Button
import androidx.compose.material3.Card
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.tooling.preview.Preview
import androidx.compose.ui.unit.dp
import com.example.jetpackshop.ui.components.LevelHeader
import com.example.jetpackshop.ui.theme.JetpackShopTheme

// ------------------------------------------------------------------ PART i: the DEFAULT template

/**
 * Exactly what Android Studio's "Empty Activity" (Compose) template generates:
 * a @Composable function that emits UI from its parameters…
 */
@Composable
fun Greeting(name: String, modifier: Modifier = Modifier) {
    Text(text = "Hello $name!", modifier = modifier)
}

/** …and a @Preview that renders it inside Android Studio without running the app. */
@Preview(showBackground = true)
@Composable
fun GreetingPreview() {
    JetpackShopTheme {
        Greeting("Android")
    }
}

// ------------------------------------------------------------------ Home tab (level 1)

@Composable
fun HomeScreen(userName: String, cartCount: Int, onNameChange: (String) -> Unit) {
    // rememberSaveable: local UI state that survives recomposition AND rotation
    var clicks by rememberSaveable { mutableIntStateOf(0) }

    Column(Modifier.fillMaxSize().verticalScroll(rememberScrollState())) {
        LevelHeader(1, "Home")
        Column(Modifier.padding(16.dp), verticalArrangement = Arrangement.spacedBy(12.dp)) {
            Card(Modifier.fillMaxWidth()) {
                Column(Modifier.padding(16.dp), verticalArrangement = Arrangement.spacedBy(8.dp)) {
                    Text("1. The default template", style = MaterialTheme.typography.titleMedium)
                    Greeting(name = userName, modifier = Modifier.testTag("greeting"))
                    Text("Greeting(name) is a composable: it re-runs (recomposes) whenever `name` changes. " +
                        "Edit the name below and every screen that shows it updates.",
                        style = MaterialTheme.typography.bodySmall)
                    OutlinedTextField(
                        value = userName,
                        onValueChange = onNameChange,                 // event goes UP (state hoisting)
                        label = { Text("Your name (shared state)") },
                        singleLine = true,
                        modifier = Modifier.fillMaxWidth().testTag("name_field")
                    )
                }
            }
            Card(Modifier.fillMaxWidth()) {
                Column(Modifier.padding(16.dp), verticalArrangement = Arrangement.spacedBy(8.dp)) {
                    Text("2. State and recomposition", style = MaterialTheme.typography.titleMedium)
                    Button(onClick = { clicks++ }, modifier = Modifier.testTag("counter_button")) {
                        Text("Clicked $clicks times")
                    }
                    Text("`clicks` is remembered state: changing it recomposes only this button's text.",
                        style = MaterialTheme.typography.bodySmall)
                }
            }
            Card(Modifier.fillMaxWidth()) {
                Column(Modifier.padding(16.dp)) {
                    Text("3. Shared data", style = MaterialTheme.typography.titleMedium)
                    Text("Items in your cart: $cartCount", modifier = Modifier.testTag("home_cart_count"))
                    Text("Read from the same ViewModel as the Cart tab and its badge.", style = MaterialTheme.typography.bodySmall)
                }
            }
        }
    }
}

@Preview(showBackground = true)
@Composable
fun HomeScreenPreview() {
    JetpackShopTheme { HomeScreen(userName = "Preview", cartCount = 2, onNameChange = {}) }
}
