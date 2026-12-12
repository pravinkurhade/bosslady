package com.example.bosslady.ui

import android.app.Activity
import androidx.compose.foundation.Image
import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.WindowInsets
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.statusBars
import androidx.compose.foundation.layout.windowInsetsTopHeight
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.ArrowBack
import androidx.compose.material.icons.automirrored.outlined.ReceiptLong
import androidx.compose.material.icons.filled.Home
import androidx.compose.material.icons.filled.Settings
import androidx.compose.material.icons.outlined.Diamond
import androidx.compose.material.icons.outlined.Insights
import androidx.compose.material.icons.outlined.PointOfSale
import androidx.compose.material.icons.outlined.Storefront
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.NavigationBar
import androidx.compose.material3.NavigationBarItem
import androidx.compose.material3.NavigationRail
import androidx.compose.material3.NavigationRailItem
import androidx.compose.material3.Scaffold
import androidx.compose.material3.Text
import androidx.compose.material3.TopAppBar
import androidx.compose.material3.TopAppBarDefaults
import androidx.compose.runtime.Composable
import androidx.compose.runtime.CompositionLocalProvider
import androidx.compose.runtime.SideEffect
import androidx.compose.runtime.collectAsState
import androidx.compose.runtime.getValue
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.luminance
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.LocalView
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.unit.dp
import androidx.core.view.WindowCompat
import com.example.bosslady.R
import androidx.lifecycle.viewmodel.compose.viewModel
import androidx.navigation.NavGraph.Companion.findStartDestination
import androidx.navigation.NavHostController
import androidx.navigation.compose.NavHost
import androidx.navigation.compose.composable
import androidx.navigation.compose.currentBackStackEntryAsState
import androidx.navigation.compose.rememberNavController
import com.example.bosslady.BossLadyApplication
import com.example.bosslady.ui.analytics.AnalyticsScreen
import com.example.bosslady.ui.bills.BillDetailRoute
import com.example.bosslady.ui.bills.BillsScreen
import com.example.bosslady.ui.bills.NewBillScreen
import com.example.bosslady.ui.home.HomeAction
import com.example.bosslady.ui.home.HomeScreen
import com.example.bosslady.ui.products.ProductEditor
import com.example.bosslady.ui.products.ProductsScreen
import com.example.bosslady.ui.settings.SettingsScreen
import com.example.bosslady.ui.shop.ShopDetailsScreen
import com.example.bosslady.ui.theme.ThemeMode
import kotlinx.coroutines.launch

private object Routes {
    const val HOME = "home"
    const val PRODUCTS = "products"
    const val PRODUCT_NEW = "products/new"
    const val PRODUCT_EDIT = "products/edit/{id}"
    const val SHOP = "shop"
    const val BILLS = "bills"
    const val BILL = "bills/{id}"
    const val BILL_EDIT = "bills/{id}/edit"
    const val NEW_BILL = "new-bill"
    const val ANALYTICS = "analytics"
    const val SETTINGS = "settings"

    fun editProduct(id: Long) = "products/edit/$id"
    fun bill(id: Long) = "bills/$id"
    fun editBill(id: Long) = "bills/$id/edit"
}

private enum class Section(val route: String, val label: String, val icon: ImageVector) {
    HOME(Routes.HOME, "Home", Icons.Filled.Home),
    PRODUCTS(Routes.PRODUCTS, "Products", Icons.Outlined.Diamond),
    BILLS(Routes.BILLS, "Bills", Icons.AutoMirrored.Outlined.ReceiptLong),
    ANALYTICS(Routes.ANALYTICS, "Analytics", Icons.Outlined.Insights),
}

@Composable
fun BossLadyApp() {
    val navController = rememberNavController()
    val mode = rememberLayoutMode()
    val backStack by navController.currentBackStackEntryAsState()
    val route = backStack?.destination?.route ?: Routes.HOME
    val section = sectionFor(route)
    val title = titleFor(route)
    val rootSection = isRootSection(route)
    CompositionLocalProvider(LocalLayoutMode provides mode) {
        val useRail = mode != LayoutMode.PHONE_PORTRAIT && rootSection
        if (useRail) {
            Row(Modifier.fillMaxSize()) {
                NavigationRail {
                    Section.entries.forEach { item ->
                        NavigationRailItem(
                            selected = section == item,
                            onClick = { navController.openSection(item.route) },
                            icon = { Icon(item.icon, contentDescription = item.label) },
                            label = { Text(item.label) },
                        )
                    }
                }
                AppScaffold(
                    title = title,
                    showBack = false,
                    showSettings = route != Routes.SETTINGS,
                    bottomBar = false,
                    section = section,
                    onSection = { navController.openSection(it) },
                    navController = navController,
                )
            }
        } else {
            AppScaffold(
                title = title,
                showBack = !rootSection,
                showSettings = route != Routes.SETTINGS,
                bottomBar = rootSection,
                section = section,
                onSection = { navController.openSection(it) },
                navController = navController,
            )
        }
    }
}

@OptIn(androidx.compose.material3.ExperimentalMaterial3Api::class)
@Composable
private fun AppScaffold(
    title: String,
    showBack: Boolean,
    showSettings: Boolean,
    bottomBar: Boolean,
    section: Section?,
    onSection: (String) -> Unit,
    navController: NavHostController,
) {
    val barColor = MaterialTheme.colorScheme.background
    val barContent = MaterialTheme.colorScheme.onBackground
    val view = LocalView.current
    if (!view.isInEditMode) {
        SideEffect {
            val window = (view.context as Activity).window
            WindowCompat.getInsetsController(window, view).isAppearanceLightStatusBars =
                barColor.luminance() > 0.5f
        }
    }
    Scaffold(
        topBar = {
            Column(Modifier.background(barColor)) {
            Spacer(Modifier.fillMaxWidth().windowInsetsTopHeight(WindowInsets.statusBars))
            TopAppBar(
                windowInsets = WindowInsets(0, 0, 0, 0),
                colors = TopAppBarDefaults.topAppBarColors(
                    containerColor = barColor,
                    scrolledContainerColor = barColor,
                    navigationIconContentColor = barContent,
                    titleContentColor = barContent,
                    actionIconContentColor = barContent,
                ),
                navigationIcon = {
                    if (showBack) {
                        IconButton(onClick = { navController.popBackStack() }) {
                            Icon(Icons.AutoMirrored.Filled.ArrowBack, contentDescription = "Back")
                        }
                    }
                },
                title = {
                    if (showBack) {
                        Text(title)
                    } else {
                        Row(
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.spacedBy(12.dp),
                        ) {
                            Image(
                                painter = painterResource(R.drawable.brand_logo),
                                contentDescription = "Boss Lady",
                                modifier = Modifier
                                    .size(40.dp)
                                    .clip(RoundedCornerShape(10.dp)),
                            )
                            Text(title)
                        }
                    }
                },
                actions = {
                    if (showSettings) {
                        IconButton(onClick = {
                            navController.navigate(Routes.SETTINGS) { launchSingleTop = true }
                        }) {
                            Icon(Icons.Filled.Settings, contentDescription = "Settings")
                        }
                    }
                },
            )
            }
        },
        bottomBar = {
            if (bottomBar) {
                NavigationBar {
                    Section.entries.forEach { item ->
                        NavigationBarItem(
                            selected = section == item,
                            onClick = { onSection(item.route) },
                            icon = { Icon(item.icon, contentDescription = item.label) },
                            label = { Text(item.label) },
                        )
                    }
                }
            }
        },
    ) { padding ->
        NavHost(
            navController = navController,
            startDestination = Routes.HOME,
            modifier = Modifier.padding(padding),
        ) {
            composable(Routes.HOME) { HomeRoute(navController) }
            composable(Routes.PRODUCTS) {
                ProductsRoute(onOpenProduct = { id ->
                    if (id == null) navController.navigate(Routes.PRODUCT_NEW)
                    else navController.navigate(Routes.editProduct(id))
                })
            }
            composable(Routes.PRODUCT_NEW) {
                ProductEditor(productId = null, onSaved = { navController.popBackStack() })
            }
            composable(Routes.PRODUCT_EDIT) { entry ->
                val id = entry.arguments?.getString("id")?.toLongOrNull()
                ProductEditor(productId = id, onSaved = { navController.popBackStack() })
            }
            composable(Routes.SHOP) { ShopRoute() }
            composable(Routes.BILLS) {
                BillsRoute(
                    onOpen = { navController.navigate(Routes.bill(it)) },
                    onEdit = { navController.navigate(Routes.editBill(it)) },
                )
            }
            composable(Routes.BILL_EDIT) { entry ->
                val id = entry.arguments?.getString("id")?.toLongOrNull() ?: return@composable
                NewBillRoute(invoiceId = id, onSaved = { navController.popBackStack() })
            }
            composable(Routes.BILL) { entry ->
                val id = entry.arguments?.getString("id")?.toLongOrNull() ?: return@composable
                BillDetailRoute(
                    invoiceId = id,
                    onDeleted = { navController.popBackStack() },
                    onEdit = { navController.navigate(Routes.editBill(id)) },
                )
            }
            composable(Routes.NEW_BILL) {
                NewBillRoute(invoiceId = null, onSaved = { id ->
                    navController.navigate(Routes.bill(id)) {
                        popUpTo(Routes.NEW_BILL) { inclusive = true }
                    }
                })
            }
            composable(Routes.ANALYTICS) { AnalyticsRoute() }
            composable(Routes.SETTINGS) { SettingsRoute() }
        }
    }
}

private fun NavHostController.openSection(route: String) {
    navigate(route) {
        popUpTo(graph.findStartDestination().id) { inclusive = false }
        launchSingleTop = true
    }
}

private fun isRootSection(route: String): Boolean {
    return route == Routes.HOME ||
        route == Routes.PRODUCTS ||
        route == Routes.BILLS ||
        route == Routes.ANALYTICS
}

private fun sectionFor(route: String): Section? = when {
    route == Routes.HOME -> Section.HOME
    route.startsWith("products") -> Section.PRODUCTS
    route == Routes.BILLS || route.startsWith("bills/") -> Section.BILLS
    route == Routes.NEW_BILL -> Section.BILLS
    route == Routes.ANALYTICS -> Section.ANALYTICS
    else -> null
}

private fun titleFor(route: String): String = when {
    route == Routes.HOME -> "Boss Lady"
    route.startsWith("products/new") -> "New product"
    route.startsWith("products/edit") -> "Edit product"
    route.startsWith("products") -> "Products"
    route == Routes.SHOP -> "Shop details"
    route == Routes.NEW_BILL -> "New bill"
    route.startsWith("bills/") && route.endsWith("/edit") -> "Edit bill"
    route.startsWith("bills/") -> "Bill"
    route == Routes.BILLS -> "Bills"
    route == Routes.ANALYTICS -> "Analytics"
    route == Routes.SETTINGS -> "Settings"
    else -> "Boss Lady"
}

@Composable
private fun repository() = (LocalContext.current.applicationContext as BossLadyApplication).repository

@Composable
private fun HomeRoute(navController: NavHostController) {
    val repository = repository()
    val viewModel: HomeViewModel = viewModel(factory = viewModelFactory { HomeViewModel(repository) })
    val actions = listOf(
        HomeAction("New bill", Icons.Outlined.PointOfSale) { navController.navigate(Routes.NEW_BILL) },
        HomeAction("Products", Icons.Outlined.Diamond) { navController.openSection(Routes.PRODUCTS) },
        HomeAction("Bills", Icons.AutoMirrored.Outlined.ReceiptLong) { navController.openSection(Routes.BILLS) },
        HomeAction("Analytics", Icons.Outlined.Insights) { navController.openSection(Routes.ANALYTICS) },
        HomeAction("Shop details", Icons.Outlined.Storefront) { navController.navigate(Routes.SHOP) },
    )
    HomeScreen(viewModel, actions)
}

@Composable
private fun ProductsRoute(onOpenProduct: (Long?) -> Unit) {
    val repository = repository()
    val viewModel: ProductListViewModel = viewModel(factory = viewModelFactory { ProductListViewModel(repository) })
    ProductsScreen(viewModel, onOpenProduct)
}

@Composable
private fun ShopRoute() {
    val repository = repository()
    val viewModel: ShopDetailsViewModel = viewModel(factory = viewModelFactory { ShopDetailsViewModel(repository) })
    ShopDetailsScreen(viewModel)
}

@Composable
private fun BillsRoute(onOpen: (Long) -> Unit, onEdit: (Long) -> Unit) {
    val repository = repository()
    val viewModel: BillListViewModel = viewModel(factory = viewModelFactory { BillListViewModel(repository) })
    BillsScreen(viewModel, onOpen, onEdit)
}

@Composable
private fun NewBillRoute(invoiceId: Long?, onSaved: (Long) -> Unit) {
    val repository = repository()
    val viewModel: NewBillViewModel = viewModel(
        key = if (invoiceId == null) "new-bill" else "edit-bill-$invoiceId",
        factory = viewModelFactory { NewBillViewModel(repository, invoiceId) },
    )
    NewBillScreen(viewModel, onSaved)
}

@Composable
private fun SettingsRoute() {
    val app = LocalContext.current.applicationContext as BossLadyApplication
    val themeMode by app.settings.themeMode.collectAsState(ThemeMode.SYSTEM)
    val scope = rememberCoroutineScope()
    SettingsScreen(
        themeMode = themeMode,
        onThemeMode = { mode -> scope.launch { app.settings.setThemeMode(mode) } },
    )
}

@Composable
private fun AnalyticsRoute() {
    val repository = repository()
    val viewModel: AnalyticsViewModel = viewModel(factory = viewModelFactory { AnalyticsViewModel(repository) })
    AnalyticsScreen(viewModel)
}
