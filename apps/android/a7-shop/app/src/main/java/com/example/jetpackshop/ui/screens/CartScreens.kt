package com.example.jetpackshop.ui.screens

import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.verticalScroll
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.Button
import androidx.compose.material3.Card
import androidx.compose.material3.FilledTonalIconButton
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.unit.dp
import com.example.jetpackshop.data.ShopState
import com.example.jetpackshop.data.money
import com.example.jetpackshop.ui.components.LevelHeader
import com.example.jetpackshop.ui.components.PieChart

private val SliceColors = listOf(Color(0xFF2E7D32), Color(0xFFF57C00), Color(0xFF1565C0), Color(0xFF8E24AA), Color(0xFF00897B), Color(0xFFD81B60))

/** Level 1 of the Cart tab. Everything here is read from the SHARED ViewModel state. */
@Composable
fun CartScreen(state: ShopState, onPlus: (Int) -> Unit, onMinus: (Int) -> Unit, onCheckout: () -> Unit) {
    var confirm by rememberSaveable { mutableStateOf(false) }
    Column(Modifier.fillMaxSize().verticalScroll(rememberScrollState())) {
        LevelHeader(1, "Cart")
        Column(Modifier.padding(16.dp), verticalArrangement = Arrangement.spacedBy(10.dp)) {
            Text("Hi ${state.userName}, your cart", style = MaterialTheme.typography.titleLarge, modifier = Modifier.testTag("cart_greeting"))
            if (state.cartLines.isEmpty()) {
                Text("Your cart is empty. Add items from the Shop tab.", modifier = Modifier.testTag("cart_empty"))
            }
            state.cartLines.forEachIndexed { i, line ->
                Card(Modifier.fillMaxWidth()) {
                    Row(Modifier.padding(12.dp), verticalAlignment = Alignment.CenterVertically) {
                        Text("●", color = SliceColors[i % SliceColors.size])
                        Column(Modifier.weight(1f).padding(start = 8.dp)) {
                            Text(line.item.name, style = MaterialTheme.typography.titleSmall, modifier = Modifier.testTag("cart_name_${line.item.id}"))
                            Text("${line.item.price.money()} × ${line.quantity} = ${line.total.money()}", style = MaterialTheme.typography.bodySmall)
                        }
                        FilledTonalIconButton(onClick = { onMinus(line.item.id) }, modifier = Modifier.testTag("minus_${line.item.id}")) { Text("−") }
                        Text("${line.quantity}", modifier = Modifier.padding(horizontal = 8.dp).testTag("qty_${line.item.id}"))
                        FilledTonalIconButton(onClick = { onPlus(line.item.id) }, modifier = Modifier.testTag("plus_${line.item.id}")) { Text("+") }
                    }
                }
            }
            HorizontalDivider()
            Text("Total: ${state.cartTotal.money()} (${state.cartCount} items)", style = MaterialTheme.typography.titleMedium,
                modifier = Modifier.testTag("cart_total"))
            if (state.cartLines.isNotEmpty()) {
                Text("Share of the bill (classic custom View via AndroidView):", style = MaterialTheme.typography.bodySmall)
                PieChart(
                    slices = state.cartLines.mapIndexed { i, l -> l.total.toFloat() to SliceColors[i % SliceColors.size] },
                    modifier = Modifier.size(160.dp).align(Alignment.CenterHorizontally)
                )
                Button(onClick = { confirm = true }, modifier = Modifier.fillMaxWidth().testTag("checkout")) { Text("Checkout") }
            }
        }
    }
    if (confirm) {
        AlertDialog(
            onDismissRequest = { confirm = false },
            title = { Text("Place order?") },
            text = { Text("${state.cartCount} items for ${state.cartTotal.money()}") },
            confirmButton = { TextButton(onClick = { confirm = false; onCheckout() }, modifier = Modifier.testTag("confirm_order")) { Text("Place order") } },
            dismissButton = { TextButton(onClick = { confirm = false }) { Text("Cancel") } }
        )
    }
}

/** Level 2 of the Cart tab: receives `orderId` as an argument and shows the order from shared state. */
@Composable
fun OrderConfirmationScreen(orderId: Int, state: ShopState, onContinue: () -> Unit) {
    val order = state.lastOrder?.takeIf { it.id == orderId }
    Column(Modifier.fillMaxSize()) {
        LevelHeader(2, "Cart › Order #$orderId")
        Column(Modifier.padding(16.dp), verticalArrangement = Arrangement.spacedBy(10.dp)) {
            Text("✅ Order #$orderId placed", style = MaterialTheme.typography.headlineSmall, modifier = Modifier.testTag("order_title"))
            order?.lines?.forEach { Text("${it.quantity} × ${it.item.name} = ${it.total.money()}") }
            order?.let { Text("Total: ${it.total.money()}", style = MaterialTheme.typography.titleMedium, modifier = Modifier.testTag("order_total")) }
            Button(onClick = onContinue, modifier = Modifier.testTag("continue_shopping")) { Text("Continue shopping") }
        }
    }
}
