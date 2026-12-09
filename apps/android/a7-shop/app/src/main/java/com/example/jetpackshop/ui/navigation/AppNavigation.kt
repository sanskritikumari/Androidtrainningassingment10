@file:OptIn(ExperimentalMaterial3Api::class)

package com.example.jetpackshop.ui.navigation

import android.net.Uri
import androidx.compose.foundation.layout.padding
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.ArrowBack
import androidx.compose.material.icons.filled.Home
import androidx.compose.material.icons.filled.Info
import androidx.compose.material.icons.filled.List
import androidx.compose.material.icons.filled.ShoppingCart
import androidx.compose.material3.Badge
import androidx.compose.material3.BadgedBox
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.NavigationBar
import androidx.compose.material3.NavigationBarItem
import androidx.compose.material3.Scaffold
import androidx.compose.material3.SnackbarHost
import androidx.compose.material3.SnackbarHostState
import androidx.compose.material3.Text
import androidx.compose.material3.TopAppBar
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.collectAsState
import androidx.compose.runtime.getValue
import androidx.compose.runtime.remember
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.platform.testTag
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import androidx.lifecycle.viewmodel.compose.viewModel
import androidx.navigation.NavDestination.Companion.hierarchy
import androidx.navigation.NavGraph.Companion.findStartDestination
import androidx.navigation.NavHostController
import androidx.navigation.NavType
import androidx.navigation.compose.NavHost
import androidx.navigation.compose.composable
import androidx.navigation.compose.currentBackStackEntryAsState
import androidx.navigation.compose.navigation
import androidx.navigation.compose.rememberNavController
import androidx.navigation.navArgument
import com.example.jetpackshop.ShopViewModel
import com.example.jetpackshop.ui.screens.CartScreen
import com.example.jetpackshop.ui.screens.CategoriesScreen
import com.example.jetpackshop.ui.screens.CategoryItemsScreen
import com.example.jetpackshop.ui.screens.ComponentsScreen
import com.example.jetpackshop.ui.screens.CustomViewsScreen
import com.example.jetpackshop.ui.screens.EditItemScreen
import com.example.jetpackshop.ui.screens.HomeScreen
import com.example.jetpackshop.ui.screens.ItemDetailScreen
import com.example.jetpackshop.ui.screens.LearnScreen
import com.example.jetpackshop.ui.screens.OrderConfirmationScreen
import com.example.jetpackshop.ui.screens.TermDetailScreen
import com.example.jetpackshop.ui.screens.TerminologyScreen

/** All routes in one place. Graph routes group the screens of one tab (nested navigation). */
object Routes {
    const val HOME_GRAPH = "home_graph";  const val HOME = "home"
    const val SHOP_GRAPH = "shop_graph";  const val SHOP = "shop"
    const val CATEGORY = "shop/{categoryId}";     fun category(id: String) = "shop/$id"
    const val ITEM = "item/{itemId}";             fun item(id: Int) = "item/$id"
    const val EDIT = "edit/{itemId}?name={name}"; fun edit(id: Int, name: String) = "edit/$id?name=${Uri.encode(name)}"
    const val CART_GRAPH = "cart_graph";  const val CART = "cart"
    const val ORDER = "order/{orderId}";          fun order(id: Int) = "order/$id"
    const val LEARN_GRAPH = "learn_graph"; const val LEARN = "learn"
    const val TERMS = "terms"
    const val TERM = "term/{name}";               fun term(name: String) = "term/${Uri.encode(name)}"
    const val COMPONENTS = "components"
    const val CUSTOM_VIEWS = "custom_views?level={level}"; fun customViews(level: Int) = "custom_views?level=$level"

    /** Key used to RETURN a value from EDIT to ITEM through the back stack's SavedStateHandle. */
    const val RESULT_EDITED_NAME = "edited_name"
}

private data class Tab(val graph: String, val label: String, val icon: ImageVector, val tag: String)

private val Tabs = listOf(
    Tab(Routes.HOME_GRAPH, "Home", Icons.Default.Home, "tab_home"),
    Tab(Routes.SHOP_GRAPH, "Shop", Icons.Default.List, "tab_shop"),
    Tab(Routes.CART_GRAPH, "Cart", Icons.Default.ShoppingCart, "tab_cart"),
    Tab(Routes.LEARN_GRAPH, "Learn", Icons.Default.Info, "tab_learn")
)

private val TabRoots = setOf(Routes.HOME, Routes.SHOP, Routes.CART, Routes.LEARN)

/** Switch tabs the recommended way: keep ONE back stack per tab and restore it when coming back. */
private fun NavHostController.switchTab(graph: String) = navigate(graph) {
    popUpTo(this@switchTab.graph.findStartDestination().id) { saveState = true }
    launchSingleTop = true
    restoreState = true
}

@Composable
fun ShopApp(
    navController: NavHostController = rememberNavController(),
    vm: ShopViewModel = viewModel()                  // ONE ViewModel shared by every screen
) {
    val state by vm.state.collectAsStateWithLifecycle()
    val backStack by navController.currentBackStackEntryAsState()
    val destination = backStack?.destination
    val snackbar = remember { SnackbarHostState() }
    val atTabRoot = destination?.route in TabRoots

    Scaffold(
        topBar = {
            TopAppBar(
                title = { Text(titleFor(destination?.route), modifier = Modifier.testTag("top_title")) },
                navigationIcon = {
                    if (!atTabRoot && destination != null) {
                        IconButton(onClick = { navController.navigateUp() }, modifier = Modifier.testTag("back")) {
                            Icon(Icons.AutoMirrored.Filled.ArrowBack, contentDescription = "Back")
                        }
                    }
                }
            )
        },
        bottomBar = {
            NavigationBar {
                Tabs.forEach { tab ->
                    NavigationBarItem(
                        selected = destination?.hierarchy?.any { it.route == tab.graph } == true,
                        onClick = { navController.switchTab(tab.graph) },
                        label = { Text(tab.label) },
                        modifier = Modifier.testTag(tab.tag),
                        icon = {
                            if (tab.graph == Routes.CART_GRAPH && state.cartCount > 0) {
                                // Badge reads the SHARED state: updates the moment any screen changes the cart
                                BadgedBox(badge = { Badge { Text("${state.cartCount}", modifier = Modifier.testTag("cart_badge")) } }) {
                                    Icon(tab.icon, contentDescription = tab.label)
                                }
                            } else Icon(tab.icon, contentDescription = tab.label)
                        }
                    )
                }
            }
        },
        snackbarHost = { SnackbarHost(snackbar) }
    ) { inner ->
        NavHost(navController, startDestination = Routes.HOME_GRAPH, modifier = Modifier.padding(inner)) {

            // ---------------- Home tab
            navigation(startDestination = Routes.HOME, route = Routes.HOME_GRAPH) {
                composable(Routes.HOME) {
                    HomeScreen(userName = state.userName, cartCount = state.cartCount, onNameChange = vm::setUserName)
                }
            }

            // ---------------- Shop tab: 4 levels deep
            navigation(startDestination = Routes.SHOP, route = Routes.SHOP_GRAPH) {
                composable(Routes.SHOP) {
                    CategoriesScreen(state) { navController.navigate(Routes.category(it)) }
                }
                composable(Routes.CATEGORY, arguments = listOf(navArgument("categoryId") { type = NavType.StringType })) { entry ->
                    val categoryId = entry.arguments!!.getString("categoryId")!!          // ← argument in
                    CategoryItemsScreen(categoryId, state) { navController.navigate(Routes.item(it)) }
                }
                composable(Routes.ITEM, arguments = listOf(navArgument("itemId") { type = NavType.IntType })) { entry ->
                    val itemId = entry.arguments!!.getInt("itemId")
                    // ← RESULT coming back from the Edit screen
                    val edited by entry.savedStateHandle.getStateFlow<String?>(Routes.RESULT_EDITED_NAME, null).collectAsState()
                    LaunchedEffect(edited) {
                        edited?.let { newName ->
                            vm.renameItem(itemId, newName)                                    // update shared state
                            entry.savedStateHandle[Routes.RESULT_EDITED_NAME] = null         // consume once
                            snackbar.showSnackbar("Name updated to \"$newName\"")
                        }
                    }
                    ItemDetailScreen(
                        itemId = itemId, state = state,
                        onRate = { vm.setRating(itemId, it) },
                        onAddToCart = { vm.addToCart(itemId) },
                        onRemoveFromCart = { vm.removeFromCart(itemId) },
                        onEdit = { name -> navController.navigate(Routes.edit(itemId, name)) }
                    )
                }
                composable(
                    Routes.EDIT,
                    arguments = listOf(
                        navArgument("itemId") { type = NavType.IntType },
                        navArgument("name") { type = NavType.StringType; defaultValue = "" }
                    )
                ) { entry ->
                    EditItemScreen(
                        itemId = entry.arguments!!.getInt("itemId"),
                        currentName = entry.arguments!!.getString("name").orEmpty(),
                        onSave = { newName ->
                            // → RESULT out: write into the PREVIOUS entry's SavedStateHandle, then go back
                            navController.previousBackStackEntry?.savedStateHandle?.set(Routes.RESULT_EDITED_NAME, newName)
                            navController.popBackStack()
                        },
                        onCancel = { navController.popBackStack() }
                    )
                }
            }

            // ---------------- Cart tab
            navigation(startDestination = Routes.CART, route = Routes.CART_GRAPH) {
                composable(Routes.CART) {
                    CartScreen(
                        state = state, onPlus = vm::addToCart, onMinus = vm::removeFromCart,
                        onCheckout = {
                            val orderId = vm.placeOrder()
                            navController.navigate(Routes.order(orderId)) { popUpTo(Routes.CART) }   // back → cart, not dialog
                        }
                    )
                }
                composable(Routes.ORDER, arguments = listOf(navArgument("orderId") { type = NavType.IntType })) { entry ->
                    OrderConfirmationScreen(entry.arguments!!.getInt("orderId"), state) {
                        navController.popBackStack(Routes.CART, inclusive = false)
                        navController.switchTab(Routes.SHOP_GRAPH)
                    }
                }
            }

            // ---------------- Learn tab: terminology, components, custom views
            navigation(startDestination = Routes.LEARN, route = Routes.LEARN_GRAPH) {
                composable(Routes.LEARN) {
                    LearnScreen(
                        onTerms = { navController.navigate(Routes.TERMS) },
                        onComponents = { navController.navigate(Routes.COMPONENTS) },
                        onCustomViews = { navController.navigate(Routes.customViews(2)) }
                    )
                }
                composable(Routes.TERMS) { TerminologyScreen { navController.navigate(Routes.term(it)) } }
                composable(Routes.TERM, arguments = listOf(navArgument("name") { type = NavType.StringType })) { entry ->
                    TermDetailScreen(entry.arguments!!.getString("name")!!)
                }
                composable(Routes.COMPONENTS) {
                    ComponentsScreen(snackbar) { navController.navigate(Routes.customViews(3)) }
                }
                composable(Routes.CUSTOM_VIEWS, arguments = listOf(navArgument("level") { type = NavType.IntType; defaultValue = 2 })) { entry ->
                    CustomViewsScreen(level = entry.arguments!!.getInt("level"))
                }
            }
        }
    }
}

private fun titleFor(route: String?): String = when (route) {
    Routes.HOME -> "Jetpack Shop"
    Routes.SHOP -> "Shop"
    Routes.CATEGORY -> "Category"
    Routes.ITEM -> "Item"
    Routes.EDIT -> "Edit item"
    Routes.CART -> "Cart"
    Routes.ORDER -> "Order placed"
    Routes.LEARN -> "Learn Compose"
    Routes.TERMS -> "Terminology"
    Routes.TERM -> "Term"
    Routes.COMPONENTS -> "Components"
    Routes.CUSTOM_VIEWS -> "Custom views"
    else -> "Jetpack Shop"
}
