package com.example

import android.os.Bundle
import androidx.activity.ComponentActivity
import androidx.activity.compose.BackHandler
import androidx.activity.compose.setContent
import androidx.activity.enableEdgeToEdge
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.BoxWithConstraints
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.WindowInsets
import androidx.compose.foundation.layout.fillMaxHeight
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.safeDrawing
import androidx.compose.foundation.layout.size
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.AdminPanelSettings
import androidx.compose.material.icons.filled.CurrencyExchange
import androidx.compose.material.icons.filled.Person
import androidx.compose.material.icons.filled.ReceiptLong
import androidx.compose.material.icons.outlined.AdminPanelSettings
import androidx.compose.material.icons.outlined.CurrencyExchange
import androidx.compose.material.icons.outlined.Person
import androidx.compose.material.icons.outlined.ReceiptLong
import androidx.compose.material3.Badge
import androidx.compose.material3.BadgedBox
import androidx.compose.material3.CenterAlignedTopAppBar
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.NavigationBar
import androidx.compose.material3.NavigationBarItem
import androidx.compose.material3.NavigationRail
import androidx.compose.material3.NavigationRailItem
import androidx.compose.material3.Scaffold
import androidx.compose.material3.SnackbarHost
import androidx.compose.material3.SnackbarHostState
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.TopAppBarDefaults
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.key
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.credentials.CredentialManager
import androidx.lifecycle.ViewModelProvider.AndroidViewModelFactory.Companion.APPLICATION_KEY
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import androidx.lifecycle.viewmodel.compose.viewModel
import androidx.lifecycle.viewmodel.initializer
import androidx.lifecycle.viewmodel.viewModelFactory
import com.example.data.OrderStatus
import com.example.data.PlatformConfig
import com.example.data.SwapDeskRepository
import com.example.data.UiState
import com.example.data.authStateFlow
import com.example.data.signOutUser
import com.example.ui.screens.AdminPanelScreen
import com.example.ui.screens.AuthScreen
import com.example.ui.screens.OrdersScreen
import com.example.ui.screens.ProfileScreen
import com.example.ui.screens.SellUsdtScreen
import com.example.ui.screens.SignUpProfileScreen
import com.example.ui.theme.SwapDeskTheme
import com.example.viewmodel.SwapDeskViewModel
import com.google.firebase.Firebase
import com.google.firebase.auth.auth
import com.google.firebase.firestore.FirebaseFirestore
import kotlinx.coroutines.launch

private enum class AppTab(
    val label: String,
    val selectedIcon: ImageVector,
    val unselectedIcon: ImageVector,
    val testTag: String
) {
    SELL("Sell USDT", Icons.Filled.CurrencyExchange, Icons.Outlined.CurrencyExchange, "nav_sell"),
    ORDERS("Orders", Icons.Filled.ReceiptLong, Icons.Outlined.ReceiptLong, "nav_orders"),
    PROFILE("Profile", Icons.Filled.Person, Icons.Outlined.Person, "nav_profile"),
    ADMIN("Admin", Icons.Filled.AdminPanelSettings, Icons.Outlined.AdminPanelSettings, "nav_admin")
}

class MainActivity : ComponentActivity() {
    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        enableEdgeToEdge()
        setContent {
            SwapDeskTheme(darkTheme = true) {
                Surface(
                    modifier = Modifier.fillMaxSize(),
                    color = MaterialTheme.colorScheme.background
                ) {
                    SwapDeskRoot()
                }
            }
        }
    }
}

@Composable
private fun SwapDeskRoot() {
    val auth = Firebase.auth
    val currentUser by auth.authStateFlow().collectAsStateWithLifecycle(initialValue = auth.currentUser)
    val user = currentUser

    if (user == null) {
        AuthScreen(onAuthSuccess = { /* authStateFlow reacts automatically */ })
    } else {
        key(user.uid) {
            AuthenticatedSwapDesk(
                currentUserId = user.uid,
                currentUserEmail = user.email ?: "",
                currentDisplayName = user.displayName ?: "",
                isEmailVerified = user.isEmailVerified
            )
        }
    }
}

@OptIn(ExperimentalMaterial3Api::class)
@Composable
private fun AuthenticatedSwapDesk(
    currentUserId: String,
    currentUserEmail: String,
    currentDisplayName: String,
    isEmailVerified: Boolean
) {
    val context = LocalContext.current
    val scope = rememberCoroutineScope()
    val credentialManager = remember(context) { CredentialManager.create(context) }
    val snackbarHostState = remember { SnackbarHostState() }

    val viewModel: SwapDeskViewModel = viewModel(
        key = currentUserId,
        factory = viewModelFactory {
            initializer {
                val app = checkNotNull(this[APPLICATION_KEY]) {
                    "APPLICATION_KEY missing from CreationExtras"
                }
                val databaseId = app.getString(R.string.firestore_database_id)
                val db = FirebaseFirestore.getInstance(databaseId)
                SwapDeskViewModel(
                    repository = SwapDeskRepository(db),
                    currentUserId = currentUserId,
                    currentUserEmail = currentUserEmail,
                    isEmailVerified = isEmailVerified
                )
            }
        }
    )

    val isAdmin by viewModel.isAdmin.collectAsStateWithLifecycle()
    val profileState by viewModel.userProfile.collectAsStateWithLifecycle()
    val configState by viewModel.platformConfig.collectAsStateWithLifecycle()
    val payoutsState by viewModel.payoutMethods.collectAsStateWithLifecycle()
    val myOrdersState by viewModel.myOrders.collectAsStateWithLifecycle()
    val allOrdersState by viewModel.allOrders.collectAsStateWithLifecycle()
    val allUsersState by viewModel.allUsers.collectAsStateWithLifecycle()
    val allAdminsState by viewModel.allAdmins.collectAsStateWithLifecycle()
    val isBusy by viewModel.isBusy.collectAsStateWithLifecycle()
    val feedbackMessage by viewModel.feedbackMessage.collectAsStateWithLifecycle()
    val lastCreatedOrderId by viewModel.lastCreatedOrderId.collectAsStateWithLifecycle()

    LaunchedEffect(feedbackMessage) {
        val msg = feedbackMessage ?: return@LaunchedEffect
        snackbarHostState.showSnackbar(msg)
        viewModel.clearFeedback()
    }

    val performSignOut: () -> Unit = {
        signOutUser(credentialManager = credentialManager, scope = scope)
    }

    val showToastMessage: (String) -> Unit = { msg ->
        scope.launch { snackbarHostState.showSnackbar(msg) }
    }

    when (val pState = profileState) {
        is UiState.Loading -> {
            Box(modifier = Modifier.fillMaxSize(), contentAlignment = Alignment.Center) {
                Column(horizontalAlignment = Alignment.CenterHorizontally) {
                    CircularProgressIndicator(modifier = Modifier.size(40.dp))
                    Spacer(modifier = Modifier.height(14.dp))
                    Text("Loading your SwapDesk vault...", style = MaterialTheme.typography.bodyMedium)
                }
            }
        }

        is UiState.Error -> {
            Box(
                modifier = Modifier
                    .fillMaxSize()
                    .padding(24.dp),
                contentAlignment = Alignment.Center
            ) {
                Column(
                    horizontalAlignment = Alignment.CenterHorizontally,
                    verticalArrangement = Arrangement.spacedBy(12.dp)
                ) {
                    Text(
                        text = "Unable to connect to SwapDesk",
                        style = MaterialTheme.typography.titleLarge,
                        color = MaterialTheme.colorScheme.error
                    )
                    Text(
                        text = pState.message,
                        style = MaterialTheme.typography.bodyMedium,
                        color = MaterialTheme.colorScheme.onSurfaceVariant
                    )
                }
            }
        }

        is UiState.Success -> {
            val profile = pState.data
            if (profile == null) {
                // First-time Google user: Complete Seller Sign-Up Profile
                Scaffold(
                    snackbarHost = { SnackbarHost(snackbarHostState) },
                    contentWindowInsets = WindowInsets.safeDrawing
                ) { paddingValues ->
                    Box(modifier = Modifier.padding(paddingValues)) {
                        SignUpProfileScreen(
                            defaultName = currentDisplayName,
                            email = currentUserEmail,
                            isBusy = isBusy,
                            onCompleteSignUp = { fullName, phone, referral, initialUpi ->
                                viewModel.completeSignUp(fullName, phone, referral, initialUpi)
                            },
                            onSignOut = performSignOut
                        )
                    }
                }
            } else {
                var activeTab by rememberSaveable { mutableStateOf(AppTab.SELL) }
                val availableTabs = remember(isAdmin) {
                    if (isAdmin) AppTab.entries else listOf(AppTab.SELL, AppTab.ORDERS, AppTab.PROFILE)
                }
                LaunchedEffect(isAdmin) {
                    if (!isAdmin && activeTab == AppTab.ADMIN) {
                        activeTab = AppTab.SELL
                    }
                }

                // Handle Android Back press from secondary tabs back to Sell Desk
                BackHandler(enabled = activeTab != AppTab.SELL) {
                    activeTab = AppTab.SELL
                }

                val config = (configState as? UiState.Success)?.data ?: PlatformConfig()
                val payoutMethods = (payoutsState as? UiState.Success)?.data ?: emptyList()
                val myOrders = (myOrdersState as? UiState.Success)?.data ?: emptyList()
                val allOrders = (allOrdersState as? UiState.Success)?.data ?: emptyList()
                val allUsers = (allUsersState as? UiState.Success)?.data ?: emptyList()
                val allAdmins = (allAdminsState as? UiState.Success)?.data ?: emptyList()

                val adminPendingCount = remember(allOrders) {
                    allOrders.count { it.resolvedStatus() == OrderStatus.PENDING }
                }

                BoxWithConstraints(modifier = Modifier.fillMaxSize()) {
                    val useNavRail = maxWidth >= 600.dp
                    Scaffold(
                        snackbarHost = { SnackbarHost(snackbarHostState) },
                        contentWindowInsets = WindowInsets.safeDrawing,
                        topBar = {
                            CenterAlignedTopAppBar(
                                title = {
                                    Text(
                                        text = when (activeTab) {
                                            AppTab.SELL -> "SwapDesk OTC"
                                            AppTab.ORDERS -> "My Sell Orders"
                                            AppTab.PROFILE -> "Seller Profile"
                                            AppTab.ADMIN -> "Admin Command Desk"
                                        },
                                        style = MaterialTheme.typography.titleLarge,
                                        fontWeight = FontWeight.Bold
                                    )
                                },
                                colors = TopAppBarDefaults.centerAlignedTopAppBarColors(
                                    containerColor = MaterialTheme.colorScheme.background,
                                    titleContentColor = MaterialTheme.colorScheme.onBackground
                                )
                            )
                        },
                        bottomBar = {
                            if (!useNavRail) {
                                NavigationBar(
                                    containerColor = MaterialTheme.colorScheme.surface
                                ) {
                                    availableTabs.forEach { tab ->
                                        val selected = activeTab == tab
                                        NavigationBarItem(
                                            selected = selected,
                                            onClick = { activeTab = tab },
                                            icon = {
                                                TabIconWithBadge(
                                                    tab = tab,
                                                    selected = selected,
                                                    adminPendingCount = adminPendingCount
                                                )
                                            },
                                            label = { Text(tab.label, maxLines = 1) },
                                            modifier = Modifier.testTag(tab.testTag)
                                        )
                                    }
                                }
                            }
                        }
                    ) { innerPadding ->
                        Row(
                            modifier = Modifier
                                .fillMaxSize()
                                .padding(innerPadding)
                        ) {
                            if (useNavRail) {
                                NavigationRail(
                                    containerColor = MaterialTheme.colorScheme.surface,
                                    modifier = Modifier.fillMaxHeight()
                                ) {
                                    availableTabs.forEach { tab ->
                                        val selected = activeTab == tab
                                        NavigationRailItem(
                                            selected = selected,
                                            onClick = { activeTab = tab },
                                            icon = {
                                                TabIconWithBadge(
                                                    tab = tab,
                                                    selected = selected,
                                                    adminPendingCount = adminPendingCount
                                                )
                                            },
                                            label = { Text(tab.label) },
                                            modifier = Modifier.testTag(tab.testTag)
                                        )
                                    }
                                }
                            }

                            Box(modifier = Modifier.weight(1f).fillMaxHeight()) {
                                when (activeTab) {
                                    AppTab.SELL -> SellUsdtScreen(
                                        profile = profile,
                                        config = config,
                                        payoutMethods = payoutMethods,
                                        isBusy = isBusy,
                                        lastCreatedOrderId = lastCreatedOrderId,
                                        onClearLastCreatedOrder = viewModel::clearLastCreatedOrderId,
                                        onAddPayoutMethod = { type, label, holder, upi, bank, acc, ifsc, primary, onAdded ->
                                            viewModel.addPayoutMethod(
                                                type, label, holder, upi, bank, acc, ifsc, primary, onAdded
                                            )
                                        },
                                        onSubmitSellOrder = { amount, net, tx, payout, note, onSuccess ->
                                            viewModel.submitSellOrder(
                                                profile, config, amount, net, tx, payout, note, onSuccess
                                            )
                                        },
                                        onNavigateToOrders = { activeTab = AppTab.ORDERS },
                                        onShowMessage = showToastMessage
                                    )

                                    AppTab.ORDERS -> OrdersScreen(
                                        orders = myOrders,
                                        isBusy = isBusy,
                                        onCancelOrder = viewModel::cancelOwnOrder,
                                        onGoToSell = { activeTab = AppTab.SELL },
                                        onShowMessage = showToastMessage
                                    )

                                    AppTab.PROFILE -> ProfileScreen(
                                        profile = profile,
                                        isAdmin = isAdmin,
                                        orders = myOrders,
                                        payoutMethods = payoutMethods,
                                        isBusy = isBusy,
                                        onUpdateContact = viewModel::updateProfileContact,
                                        onAddPayoutMethod = { type, label, holder, upi, bank, acc, ifsc, primary, onAdded ->
                                            viewModel.addPayoutMethod(
                                                type, label, holder, upi, bank, acc, ifsc, primary, onAdded
                                            )
                                        },
                                        onDeletePayoutMethod = viewModel::deletePayoutMethod,
                                        onOpenAdminPanel = { if (isAdmin) activeTab = AppTab.ADMIN },
                                        onSignOut = performSignOut
                                    )

                                    AppTab.ADMIN -> AdminPanelScreen(
                                        currentUserId = currentUserId,
                                        config = config,
                                        allOrders = allOrders,
                                        allUsers = allUsers,
                                        allAdmins = allAdmins,
                                        isBusy = isBusy,
                                        onUpdateOrderStatus = viewModel::adminUpdateOrderStatus,
                                        onSavePlatformConfig = viewModel::adminSavePlatformConfig,
                                        onUpdateUserStatus = viewModel::adminUpdateUserStatus,
                                        onGrantAdmin = viewModel::adminGrantAdminAccess,
                                        onRevokeAdmin = viewModel::adminRevokeAdminAccess,
                                        onShowMessage = showToastMessage
                                    )
                                }
                            }
                        }
                    }
                }
            }
        }
    }
}

@Composable
private fun TabIconWithBadge(
    tab: AppTab,
    selected: Boolean,
    adminPendingCount: Int
) {
    val icon = if (selected) tab.selectedIcon else tab.unselectedIcon
    if (tab == AppTab.ADMIN && adminPendingCount > 0) {
        BadgedBox(badge = { Badge { Text("$adminPendingCount") } }) {
            Icon(imageVector = icon, contentDescription = tab.label)
        }
    } else {
        Icon(imageVector = icon, contentDescription = tab.label)
    }
}
