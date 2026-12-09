package com.example.jetpackshop.ui.screens

import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.verticalScroll
import androidx.compose.material3.Button
import androidx.compose.material3.Card
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.ListItem
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.unit.dp
import com.example.jetpackshop.data.ShopState
import com.example.jetpackshop.data.money
import com.example.jetpackshop.ui.components.LevelHeader
import com.example.jetpackshop.ui.components.RatingBar

/** Level 1: categories. */
@Composable
fun CategoriesScreen(state: ShopState, onOpenCategory: (String) -> Unit) {
    Column(Modifier.fillMaxSize()) {
        LevelHeader(1, "Shop")
        LazyColumn(contentPadding = androidx.compose.foundation.layout.PaddingValues(16.dp), verticalArrangement = Arrangement.spacedBy(10.dp)) {
            items(state.categories, key = { it.id }) { c ->
                Card(Modifier.fillMaxWidth().clickable { onOpenCategory(c.id) }.testTag("category_${c.id}")) {
                    Row(Modifier.padding(16.dp), verticalAlignment = Alignment.CenterVertically) {
                        Text(c.emoji, style = MaterialTheme.typography.headlineMedium)
                        Column(Modifier.padding(start = 16.dp)) {
                            Text(c.name, style = MaterialTheme.typography.titleMedium)
                            Text("${state.itemsIn(c.id).size} items", style = MaterialTheme.typography.bodySmall)
                        }
                    }
                }
            }
        }
    }
}

/** Level 2: items of one category. Receives `categoryId` as a navigation argument. */
@Composable
fun CategoryItemsScreen(categoryId: String, state: ShopState, onOpenItem: (Int) -> Unit) {
    val category = state.category(categoryId)
    Column(Modifier.fillMaxSize()) {
        LevelHeader(2, "Shop › ${category.name}")
        LazyColumn {
            items(state.itemsIn(categoryId), key = { it.id }) { item ->
                ListItem(
                    headlineContent = { Text(item.name, modifier = Modifier.testTag("item_name_${item.id}")) },
                    supportingContent = { Text("${item.price.money()} · in cart: ${state.cart[item.id] ?: 0}") },
                    trailingContent = { RatingBar(rating = item.rating, onRatingChange = null, starSize = 14) },
                    modifier = Modifier.clickable { onOpenItem(item.id) }.testTag("item_${item.id}")
                )
                HorizontalDivider()
            }
        }
    }
}

/**
 * Level 3: one item. Receives `itemId` as an argument and reads/writes everything through the shared
 * ViewModel: rating (custom RatingBar) and cart changes show up on every other screen.
 */
@Composable
fun ItemDetailScreen(
    itemId: Int,
    state: ShopState,
    onRate: (Int) -> Unit,
    onAddToCart: () -> Unit,
    onRemoveFromCart: () -> Unit,
    onEdit: (currentName: String) -> Unit
) {
    val item = state.item(itemId)
    val category = state.category(item.categoryId)
    val inCart = state.cart[itemId] ?: 0
    Column(Modifier.fillMaxSize().verticalScroll(rememberScrollState())) {
        LevelHeader(3, "Shop › ${category.name} › ${item.name}")
        Column(Modifier.padding(16.dp), verticalArrangement = Arrangement.spacedBy(12.dp)) {
            Text(item.name, style = MaterialTheme.typography.headlineMedium, modifier = Modifier.testTag("detail_name"))
            Text(item.price.money(), style = MaterialTheme.typography.titleLarge, color = MaterialTheme.colorScheme.primary)
            Text(item.description)
            Text("Rate it (custom composable):", style = MaterialTheme.typography.titleSmall)
            RatingBar(rating = item.rating, onRatingChange = onRate)
            Text("Rating: ${item.rating}/5", modifier = Modifier.testTag("rating_text"))
            Row(horizontalArrangement = Arrangement.spacedBy(8.dp), verticalAlignment = Alignment.CenterVertically) {
                OutlinedButton(onClick = onRemoveFromCart, enabled = inCart > 0, modifier = Modifier.testTag("remove_from_cart")) { Text("−") }
                Text("In cart: $inCart", modifier = Modifier.testTag("detail_in_cart"))
                Button(onClick = onAddToCart, modifier = Modifier.testTag("add_to_cart")) { Text("Add to cart") }
            }
            OutlinedButton(onClick = { onEdit(item.name) }, modifier = Modifier.fillMaxWidth().testTag("edit_name")) {
                Text("Edit name (level 4, returns a result) →")
            }
        }
    }
}

/**
 * Level 4: edit the name. Gets the current name as an argument and RETURNS the new one to the
 * previous screen (via the back stack's SavedStateHandle) instead of touching shared state itself.
 */
@Composable
fun EditItemScreen(itemId: Int, currentName: String, onSave: (String) -> Unit, onCancel: () -> Unit) {
    var name by rememberSaveable { mutableStateOf(currentName) }
    Column(Modifier.fillMaxSize()) {
        LevelHeader(4, "Shop › … › item $itemId › Edit")
        Column(Modifier.padding(16.dp), verticalArrangement = Arrangement.spacedBy(12.dp)) {
            OutlinedTextField(
                value = name, onValueChange = { name = it }, label = { Text("Item name") },
                isError = name.isBlank(), supportingText = { if (name.isBlank()) Text("Name cannot be empty") },
                singleLine = true, modifier = Modifier.fillMaxWidth().testTag("edit_name_field")
            )
            Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                OutlinedButton(onClick = onCancel) { Text("Cancel") }
                Button(onClick = { onSave(name.trim()) }, enabled = name.isNotBlank(), modifier = Modifier.testTag("save_name")) {
                    Text("Save and go back")
                }
            }
        }
    }
}
