@file:OptIn(ExperimentalMaterial3Api::class, ExperimentalLayoutApi::class)

package com.example.jetpackshop.ui.screens

import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.ExperimentalLayoutApi
import androidx.compose.foundation.layout.FlowRow
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.selection.selectable
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.Add
import androidx.compose.material.icons.filled.MoreVert
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.Button
import androidx.compose.material3.Card
import androidx.compose.material3.Checkbox
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.DropdownMenu
import androidx.compose.material3.DropdownMenuItem
import androidx.compose.material3.ElevatedCard
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.FilterChip
import androidx.compose.material3.FloatingActionButton
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.LinearProgressIndicator
import androidx.compose.material3.ListItem
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.RadioButton
import androidx.compose.material3.Slider
import androidx.compose.material3.SnackbarHostState
import androidx.compose.material3.Switch
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableFloatStateOf
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontFamily
import androidx.compose.ui.unit.dp
import com.example.jetpackshop.ui.components.LevelHeader
import com.example.jetpackshop.ui.components.PieChart
import com.example.jetpackshop.ui.components.RatingBar
import kotlinx.coroutines.launch

// ------------------------------------------------------------------ Terminology (part i)

data class Term(val name: String, val short: String, val detail: String, val code: String)

val Terms = listOf(
    Term("Composable", "A function annotated @Composable that emits UI.",
        "Composables describe UI from their inputs. They can call other composables, have no return value, and may run often, so they must be fast and side-effect free.",
        "@Composable\nfun Greeting(name: String) {\n    Text(\"Hello \$name!\")\n}"),
    Term("Recomposition", "Re-running composables when the state they read changes.",
        "Compose re-executes only the composables that read the changed state, then updates the screen. Unchanged parts are skipped.",
        "var count by remember { mutableIntStateOf(0) }\nButton(onClick = { count++ }) { Text(\"\$count\") }"),
    Term("State", "A value Compose observes (mutableStateOf, StateFlow…).",
        "Reading State<T> in a composable subscribes it; writing a new value schedules recomposition.",
        "val state = mutableStateOf(\"\")"),
    Term("remember / rememberSaveable", "Keep a value across recompositions (and rotation).",
        "remember survives recomposition; rememberSaveable also survives configuration changes and process death (it saves into a Bundle).",
        "var text by rememberSaveable { mutableStateOf(\"\") }"),
    Term("State hoisting", "Move state up to the caller; pass value down, events up.",
        "A stateless composable takes (value, onValueChange). The caller owns the state, which makes the composable reusable and testable. RatingBar in this app is hoisted.",
        "RatingBar(rating = r, onRatingChange = { vm.setRating(id, it) })"),
    Term("Modifier", "Decorates a composable: size, padding, click, background, test tags…",
        "Modifiers are chained and ORDER MATTERS: padding before background differs from background before padding.",
        "Modifier.fillMaxWidth().padding(16.dp).clickable { }"),
    Term("Layouts: Column / Row / Box", "Arrange children vertically, horizontally or stacked.",
        "LazyColumn / LazyRow only compose the visible items (like RecyclerView).",
        "Column { Text(\"A\"); Text(\"B\") }"),
    Term("Scaffold", "Material screen skeleton: top bar, bottom bar, FAB, snackbar.",
        "Scaffold passes innerPadding to its content so content is not hidden behind the bars.",
        "Scaffold(topBar = { … }, bottomBar = { … }) { inner -> … }"),
    Term("MaterialTheme", "Colors, typography and shapes for every composable inside it.",
        "Read them with MaterialTheme.colorScheme / .typography; switch light/dark centrally.",
        "MaterialTheme(colorScheme = lightColorScheme()) { App() }"),
    Term("NavHost / NavController", "Navigation Compose: routes, back stack, arguments.",
        "NavController navigates between composable destinations registered in a NavHost. Nested navigation(...) graphs group screens; each bottom tab keeps its own back stack.",
        "navController.navigate(\"item/\$id\")"),
    Term("ViewModel", "Holds screen/app state and survives rotation.",
        "Exposes StateFlow; composables collect it with collectAsStateWithLifecycle(). One ViewModel shared by several screens keeps their data in sync.",
        "val vm: ShopViewModel = viewModel()"),
    Term("Side effects", "Code that must run outside composition: LaunchedEffect, DisposableEffect.",
        "LaunchedEffect(key) launches a coroutine when it enters composition or the key changes, e.g. to show a snackbar once.",
        "LaunchedEffect(result) { snackbar.showSnackbar(\"Saved\") }"),
    Term("AndroidView (interop)", "Embed a classic android.view.View inside Compose.",
        "factory creates the View once; update runs on each recomposition to push new data into it.",
        "AndroidView(factory = { PieChartView(it) }, update = { it.setSlices(data) })"),
    Term("@Preview", "Render a composable in Android Studio without running the app.",
        "Previews call composables with sample data, so stateless (hoisted) composables are easy to preview.",
        "@Preview @Composable fun P() { Greeting(\"Android\") }")
)

@Composable
fun LearnScreen(onTerms: () -> Unit, onComponents: () -> Unit, onCustomViews: () -> Unit) {
    Column(Modifier.fillMaxSize()) {
        LevelHeader(1, "Learn")
        ListItem(headlineContent = { Text("Terminology") }, supportingContent = { Text("${Terms.size} Compose terms explained") },
            modifier = Modifier.clickable(onClick = onTerms).testTag("open_terms"))
        HorizontalDivider()
        ListItem(headlineContent = { Text("Components gallery") }, supportingContent = { Text("Material 3 building blocks") },
            modifier = Modifier.clickable(onClick = onComponents).testTag("open_components"))
        HorizontalDivider()
        ListItem(headlineContent = { Text("Custom views") }, supportingContent = { Text("Custom composable + classic View in Compose") },
            modifier = Modifier.clickable(onClick = onCustomViews).testTag("open_custom_views"))
    }
}

@Composable
fun TerminologyScreen(onOpen: (String) -> Unit) {
    Column(Modifier.fillMaxSize()) {
        LevelHeader(2, "Learn › Terminology")
        LazyColumn {
            items(Terms, key = { it.name }) { t ->
                ListItem(
                    headlineContent = { Text(t.name) },
                    supportingContent = { Text(t.short) },
                    modifier = Modifier.clickable { onOpen(t.name) }.testTag("term_${t.name}")
                )
                HorizontalDivider()
            }
        }
    }
}

@Composable
fun TermDetailScreen(name: String) {
    val term = Terms.first { it.name == name }
    Column(Modifier.fillMaxSize().verticalScroll(rememberScrollState())) {
        LevelHeader(3, "Learn › Terminology › ${term.name}")
        Column(Modifier.padding(16.dp), verticalArrangement = Arrangement.spacedBy(12.dp)) {
            Text(term.name, style = MaterialTheme.typography.headlineSmall, modifier = Modifier.testTag("term_title"))
            Text(term.short, style = MaterialTheme.typography.titleMedium)
            Text(term.detail)
            Card(Modifier.fillMaxWidth()) {
                Text(term.code, fontFamily = FontFamily.Monospace, modifier = Modifier.padding(12.dp))
            }
        }
    }
}

// ------------------------------------------------------------------ Components gallery (part iii)

@Composable
fun ComponentsScreen(snackbar: SnackbarHostState, onCustomViews: () -> Unit) {
    var text by rememberSaveable { mutableStateOf("") }
    var checked by rememberSaveable { mutableStateOf(false) }
    var switchOn by rememberSaveable { mutableStateOf(false) }
    var size by rememberSaveable { mutableStateOf("Medium") }
    var slider by rememberSaveable { mutableFloatStateOf(40f) }
    var organic by rememberSaveable { mutableStateOf(false) }
    var onSale by rememberSaveable { mutableStateOf(false) }
    var showDialog by rememberSaveable { mutableStateOf(false) }
    var menuOpen by rememberSaveable { mutableStateOf(false) }
    var menuChoice by rememberSaveable { mutableStateOf("none") }
    var fabTaps by rememberSaveable { mutableIntStateOf(0) }
    val scope = rememberCoroutineScope()

    Column(Modifier.fillMaxSize().verticalScroll(rememberScrollState())) {
        LevelHeader(2, "Learn › Components")
        Column(Modifier.padding(16.dp), verticalArrangement = Arrangement.spacedBy(10.dp)) {
            Text("Summary: checkbox=$checked switch=$switchOn size=$size slider=${slider.toInt()} " +
                "chips=${listOfNotNull("Organic".takeIf { organic }, "On sale".takeIf { onSale })} menu=$menuChoice fab=$fabTaps text=\"$text\"",
                style = MaterialTheme.typography.bodySmall, modifier = Modifier.testTag("components_summary"))

            Section("Buttons")
            FlowRow(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                Button(onClick = { scope.launch { snackbar.showSnackbar("Filled button tapped") } }) { Text("Filled") }
                OutlinedButton(onClick = { showDialog = true }, modifier = Modifier.testTag("open_dialog")) { Text("Dialog") }
                TextButton(onClick = { scope.launch { snackbar.showSnackbar("Text button tapped") } }) { Text("Text") }
                FloatingActionButton(onClick = { fabTaps++ }, modifier = Modifier.size(48.dp).testTag("fab")) {
                    Icon(Icons.Default.Add, contentDescription = "Add")
                }
            }

            Section("Text field")
            OutlinedTextField(value = text, onValueChange = { text = it }, label = { Text("Type something") },
                supportingText = { Text("${text.length} characters") }, singleLine = true,
                modifier = Modifier.fillMaxWidth().testTag("gallery_text"))

            Section("Selection controls")
            Row(verticalAlignment = Alignment.CenterVertically) {
                Checkbox(checked = checked, onCheckedChange = { checked = it }, modifier = Modifier.testTag("checkbox"))
                Text("Checkbox")
                Box(Modifier.weight(1f))
                Text("Switch ")
                Switch(checked = switchOn, onCheckedChange = { switchOn = it }, modifier = Modifier.testTag("switch"))
            }
            Row {
                listOf("Small", "Medium", "Large").forEach { option ->
                    Row(Modifier.selectable(selected = size == option, onClick = { size = option }).padding(end = 12.dp)
                        .testTag("radio_$option"), verticalAlignment = Alignment.CenterVertically) {
                        RadioButton(selected = size == option, onClick = null)
                        Text(option)
                    }
                }
            }
            FlowRow(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                FilterChip(selected = organic, onClick = { organic = !organic }, label = { Text("Organic") }, modifier = Modifier.testTag("chip_organic"))
                FilterChip(selected = onSale, onClick = { onSale = !onSale }, label = { Text("On sale") })
            }

            Section("Slider + progress")
            Slider(value = slider, onValueChange = { slider = it }, valueRange = 0f..100f, modifier = Modifier.testTag("slider"))
            LinearProgressIndicator(progress = { slider / 100f }, modifier = Modifier.fillMaxWidth())
            Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(12.dp)) {
                CircularProgressIndicator(progress = { slider / 100f })
                CircularProgressIndicator(modifier = Modifier.size(28.dp))      // indeterminate
                Text("${slider.toInt()} %")
            }

            Section("Cards + menu")
            ElevatedCard(Modifier.fillMaxWidth()) {
                Row(Modifier.padding(12.dp), verticalAlignment = Alignment.CenterVertically) {
                    Column(Modifier.weight(1f)) {
                        Text("Elevated card", style = MaterialTheme.typography.titleSmall)
                        Text("Menu choice: $menuChoice", style = MaterialTheme.typography.bodySmall)
                    }
                    Box {
                        IconButton(onClick = { menuOpen = true }, modifier = Modifier.testTag("menu_button")) {
                            Icon(Icons.Default.MoreVert, contentDescription = "More")
                        }
                        DropdownMenu(expanded = menuOpen, onDismissRequest = { menuOpen = false }) {
                            listOf("Share", "Favourite", "Report").forEach { choice ->
                                DropdownMenuItem(text = { Text(choice) }, onClick = { menuChoice = choice; menuOpen = false },
                                    modifier = Modifier.testTag("menu_$choice"))
                            }
                        }
                    }
                }
            }

            Button(onClick = onCustomViews, modifier = Modifier.fillMaxWidth().testTag("to_custom_views")) {
                Text("Next level: custom views →")
            }
        }
    }

    if (showDialog) {
        AlertDialog(
            onDismissRequest = { showDialog = false },
            title = { Text("AlertDialog") },
            text = { Text("Dialogs are composables too: shown while `showDialog` is true.") },
            confirmButton = { TextButton(onClick = { showDialog = false }, modifier = Modifier.testTag("dialog_ok")) { Text("OK") } }
        )
    }
}

@Composable
private fun Section(title: String) {
    Text(title, style = MaterialTheme.typography.titleSmall, color = MaterialTheme.colorScheme.primary)
}

// ------------------------------------------------------------------ Custom views (part iii)

@Composable
fun CustomViewsScreen(level: Int) {
    var demoRating by rememberSaveable { mutableIntStateOf(3) }
    var a by rememberSaveable { mutableFloatStateOf(50f) }
    var b by rememberSaveable { mutableFloatStateOf(30f) }
    var c by rememberSaveable { mutableFloatStateOf(20f) }

    Column(Modifier.fillMaxSize().verticalScroll(rememberScrollState())) {
        LevelHeader(level, if (level == 3) "Learn › Components › Custom views" else "Learn › Custom views")
        Column(Modifier.padding(16.dp), verticalArrangement = Arrangement.spacedBy(12.dp)) {
            Text("1. Custom composable: RatingBar", style = MaterialTheme.typography.titleMedium)
            Text("Stars drawn with Canvas. Stateless: value in, taps out (hoisted).", style = MaterialTheme.typography.bodySmall)
            RatingBar(rating = demoRating, onRatingChange = { demoRating = it })
            Text("Selected: $demoRating / 5", modifier = Modifier.testTag("demo_rating"))

            HorizontalDivider()
            Text("2. Classic custom View inside Compose: PieChartView", style = MaterialTheme.typography.titleMedium)
            Text("An android.view.View with its own onDraw, hosted by AndroidView. Move the sliders: Compose state → update { } → view.invalidate().",
                style = MaterialTheme.typography.bodySmall)
            PieChart(
                slices = listOf(a to Color(0xFF2E7D32), b to Color(0xFFF57C00), c to Color(0xFF1565C0)),
                modifier = Modifier.size(180.dp).align(Alignment.CenterHorizontally)
            )
            LabeledSlider("Green", a) { a = it }
            LabeledSlider("Orange", b) { b = it }
            LabeledSlider("Blue", c) { c = it }
            Text("Shares: green ${pct(a, a + b + c)} % · orange ${pct(b, a + b + c)} % · blue ${pct(c, a + b + c)} %",
                modifier = Modifier.testTag("pie_shares"))
        }
    }
}

private fun pct(x: Float, total: Float) = if (total <= 0f) 0 else (x * 100 / total).toInt()

@Composable
private fun LabeledSlider(label: String, value: Float, onChange: (Float) -> Unit) {
    Row(verticalAlignment = Alignment.CenterVertically) {
        Text(label, modifier = Modifier.size(width = 64.dp, height = 20.dp))
        Slider(value = value, onValueChange = onChange, valueRange = 0f..100f, modifier = Modifier.weight(1f).testTag("slider_$label"))
    }
}
