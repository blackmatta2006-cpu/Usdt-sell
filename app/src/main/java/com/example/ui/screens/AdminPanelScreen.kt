package com.example.ui.screens

import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.horizontalScroll
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.layout.widthIn
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.AdminPanelSettings
import androidx.compose.material.icons.filled.Block
import androidx.compose.material.icons.filled.CheckCircle
import androidx.compose.material.icons.filled.Close
import androidx.compose.material.icons.filled.Group
import androidx.compose.material.icons.filled.HourglassTop
import androidx.compose.material.icons.filled.ReceiptLong
import androidx.compose.material.icons.filled.Save
import androidx.compose.material.icons.filled.Tune
import androidx.compose.material.icons.filled.VerifiedUser
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.FilterChip
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.SecondaryTabRow
import androidx.compose.material3.Surface
import androidx.compose.material3.Switch
import androidx.compose.material3.Tab
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.input.KeyboardType
import androidx.compose.ui.unit.dp
import com.example.data.AccountStatus
import com.example.data.AdminRecord
import com.example.data.BOOTSTRAPPED_ADMIN_EMAIL
import com.example.data.KycStatus
import com.example.data.OrderStatus
import com.example.data.PlatformConfig
import com.example.data.SellOrder
import com.example.data.UserProfile
import com.example.ui.components.AccountStatusBadge
import com.example.ui.components.CopyableMonoBox
import com.example.ui.components.KpiMetricCard
import com.example.ui.components.KycStatusBadge
import com.example.ui.components.OrderStatusBadge
import com.example.ui.components.formatInr
import com.example.ui.components.formatTimestamp
import com.example.ui.components.formatUsdt
import com.example.ui.theme.JetBrainsMonoFontFamily
import com.example.ui.theme.LocalSwapDeskColors

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun AdminPanelScreen(
    currentUserId: String,
    config: PlatformConfig,
    allOrders: List<SellOrder>,
    allUsers: List<UserProfile>,
    allAdmins: List<AdminRecord>,
    isBusy: Boolean,
    onUpdateOrderStatus: (orderId: String, status: OrderStatus, utr: String?, note: String?, onDone: () -> Unit) -> Unit,
    onSavePlatformConfig: (
        rate: Double,
        minUsdt: Double,
        maxUsdt: Double,
        trc20: String,
        bep20: String,
        polygon: String,
        deskActive: Boolean,
        announcement: String
    ) -> Unit,
    onUpdateUserStatus: (userId: String, kyc: KycStatus, accountStatus: AccountStatus) -> Unit,
    onGrantAdmin: (UserProfile) -> Unit,
    onRevokeAdmin: (String) -> Unit,
    onShowMessage: (String) -> Unit
) {
    var selectedTab by remember { mutableIntStateOf(0) }
    val tabs = listOf("Orders", "Rates & Wallets", "Users")

    val pendingCount = remember(allOrders) {
        allOrders.count { it.resolvedStatus() == OrderStatus.PENDING || it.resolvedStatus() == OrderStatus.VERIFYING }
    }
    val paidUsdt = remember(allOrders) {
        allOrders.filter { it.resolvedStatus() == OrderStatus.PAID }.sumOf { it.amountUsdt }
    }
    val paidInr = remember(allOrders) {
        allOrders.filter { it.resolvedStatus() == OrderStatus.PAID }.sumOf { it.totalInr }
    }

    val cs = MaterialTheme.colorScheme
    val ext = LocalSwapDeskColors.current

    Box(modifier = Modifier.fillMaxSize(), contentAlignment = Alignment.TopCenter) {
        Column(
            modifier = Modifier
                .fillMaxSize()
                .widthIn(max = 760.dp)
        ) {
            // Admin KPI Strip
            Row(
                horizontalArrangement = Arrangement.spacedBy(10.dp),
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(horizontal = 16.dp, vertical = 10.dp)
            ) {
                KpiMetricCard(
                    title = "Open Queue",
                    value = "$pendingCount",
                    subtitle = "${allOrders.size} total orders",
                    accentColor = ext.gold,
                    modifier = Modifier.weight(1f)
                )
                KpiMetricCard(
                    title = "Settled Vol",
                    value = "${formatUsdt(paidUsdt)} U",
                    subtitle = formatInr(paidInr),
                    accentColor = ext.success,
                    modifier = Modifier.weight(1f)
                )
                KpiMetricCard(
                    title = "Sellers",
                    value = "${allUsers.size}",
                    subtitle = "${allUsers.count { it.resolvedKyc() == KycStatus.VERIFIED }} KYC",
                    accentColor = ext.info,
                    modifier = Modifier.weight(1f)
                )
            }

            SecondaryTabRow(
                selectedTabIndex = selectedTab,
                containerColor = cs.background
            ) {
                tabs.forEachIndexed { index, title ->
                    Tab(
                        selected = selectedTab == index,
                        onClick = { selectedTab = index },
                        text = { Text(title, style = MaterialTheme.typography.labelLarge) },
                        icon = {
                            Icon(
                                imageVector = when (index) {
                                    0 -> Icons.Default.ReceiptLong
                                    1 -> Icons.Default.Tune
                                    else -> Icons.Default.Group
                                },
                                contentDescription = null,
                                modifier = Modifier.size(18.dp)
                            )
                        },
                        modifier = Modifier.testTag("admin_tab_$index")
                    )
                }
            }

            when (selectedTab) {
                0 -> AdminOrdersTab(
                    allOrders = allOrders,
                    isBusy = isBusy,
                    onUpdateOrderStatus = onUpdateOrderStatus,
                    onShowMessage = onShowMessage
                )
                1 -> AdminConfigTab(
                    config = config,
                    isBusy = isBusy,
                    onSavePlatformConfig = onSavePlatformConfig
                )
                2 -> AdminUsersTab(
                    currentUserId = currentUserId,
                    allUsers = allUsers,
                    allAdmins = allAdmins,
                    isBusy = isBusy,
                    onUpdateUserStatus = onUpdateUserStatus,
                    onGrantAdmin = onGrantAdmin,
                    onRevokeAdmin = onRevokeAdmin
                )
            }
        }
    }
}

@Composable
private fun AdminOrdersTab(
    allOrders: List<SellOrder>,
    isBusy: Boolean,
    onUpdateOrderStatus: (orderId: String, status: OrderStatus, utr: String?, note: String?, onDone: () -> Unit) -> Unit,
    onShowMessage: (String) -> Unit
) {
    var statusFilter by remember { mutableStateOf<OrderStatus?>(OrderStatus.PENDING) }
    var approveTargetOrder by remember { mutableStateOf<SellOrder?>(null) }
    var rejectTargetOrder by remember { mutableStateOf<SellOrder?>(null) }

    val filtered = remember(allOrders, statusFilter) {
        if (statusFilter == null) allOrders else allOrders.filter { it.resolvedStatus() == statusFilter }
    }
    val cs = MaterialTheme.colorScheme
    val ext = LocalSwapDeskColors.current

    // Approve & Mark PAID Dialog (requires UTR)
    if (approveTargetOrder != null) {
        val target = approveTargetOrder!!
        var utrInput by remember(target.id) { mutableStateOf(target.utrNumber) }
        var noteInput by remember(target.id) { mutableStateOf("INR paid via UPI/IMPS") }
        var err by remember { mutableStateOf<String?>(null) }

        AlertDialog(
            onDismissRequest = { approveTargetOrder = null },
            title = { Text("Mark Order PAID") },
            text = {
                Column(verticalArrangement = Arrangement.spacedBy(10.dp)) {
                    Text(
                        text = "Confirm you transferred ${formatInr(target.totalInr)} to ${target.payoutHolderName} (${target.payoutSummary}).",
                        style = MaterialTheme.typography.bodySmall,
                        color = cs.onSurfaceVariant
                    )
                    OutlinedTextField(
                        value = utrInput,
                        onValueChange = { utrInput = it.trim().take(64); err = null },
                        label = { Text("Bank UTR / UPI Reference *") },
                        singleLine = true,
                        modifier = Modifier.fillMaxWidth().testTag("admin_utr_input")
                    )
                    OutlinedTextField(
                        value = noteInput,
                        onValueChange = { noteInput = it.take(240) },
                        label = { Text("Settlement Note (Optional)") },
                        singleLine = true,
                        modifier = Modifier.fillMaxWidth()
                    )
                    if (err != null) {
                        Text(err!!, style = MaterialTheme.typography.bodySmall, color = cs.error)
                    }
                }
            },
            confirmButton = {
                Button(
                    enabled = !isBusy,
                    onClick = {
                        if (utrInput.trim().length < 4) {
                            err = "Enter a valid UTR / UPI reference (min 4 chars)."
                            return@Button
                        }
                        onUpdateOrderStatus(
                            target.id,
                            OrderStatus.PAID,
                            utrInput.trim(),
                            noteInput.trim().takeIf { it.isNotEmpty() }
                        ) {
                            approveTargetOrder = null
                        }
                    },
                    modifier = Modifier.testTag("admin_confirm_paid_button")
                ) {
                    Text("Confirm Paid")
                }
            },
            dismissButton = {
                TextButton(onClick = { approveTargetOrder = null }) { Text("Cancel") }
            }
        )
    }

    // Reject Dialog
    if (rejectTargetOrder != null) {
        val target = rejectTargetOrder!!
        var reasonInput by remember(target.id) { mutableStateOf("") }
        var err by remember { mutableStateOf<String?>(null) }

        AlertDialog(
            onDismissRequest = { rejectTargetOrder = null },
            title = { Text("Reject Sell Order") },
            text = {
                Column(verticalArrangement = Arrangement.spacedBy(10.dp)) {
                    Text(
                        text = "Order #${target.id.take(8).uppercase()} • ${formatUsdt(target.amountUsdt)} USDT",
                        style = MaterialTheme.typography.bodySmall,
                        color = cs.onSurfaceVariant
                    )
                    OutlinedTextField(
                        value = reasonInput,
                        onValueChange = { reasonInput = it.take(240); err = null },
                        label = { Text("Rejection Reason *") },
                        placeholder = { Text("e.g. TXID not found on blockchain") },
                        modifier = Modifier.fillMaxWidth().testTag("admin_reject_reason_input")
                    )
                    if (err != null) {
                        Text(err!!, style = MaterialTheme.typography.bodySmall, color = cs.error)
                    }
                }
            },
            confirmButton = {
                Button(
                    enabled = !isBusy,
                    colors = ButtonDefaults.buttonColors(containerColor = cs.error),
                    onClick = {
                        if (reasonInput.trim().length < 3) {
                            err = "Please provide a short reason for rejection."
                            return@Button
                        }
                        onUpdateOrderStatus(
                            target.id,
                            OrderStatus.REJECTED,
                            null,
                            reasonInput.trim()
                        ) {
                            rejectTargetOrder = null
                        }
                    },
                    modifier = Modifier.testTag("admin_confirm_reject_button")
                ) {
                    Text("Reject Order")
                }
            },
            dismissButton = {
                TextButton(onClick = { rejectTargetOrder = null }) { Text("Cancel") }
            }
        )
    }

    Column(modifier = Modifier.fillMaxSize()) {
        Row(
            horizontalArrangement = Arrangement.spacedBy(8.dp),
            modifier = Modifier
                .fillMaxWidth()
                .horizontalScroll(rememberScrollState())
                .padding(horizontal = 16.dp, vertical = 10.dp)
        ) {
            FilterChip(
                selected = statusFilter == null,
                onClick = { statusFilter = null },
                label = { Text("All (${allOrders.size})") }
            )
            listOf(
                OrderStatus.PENDING,
                OrderStatus.VERIFYING,
                OrderStatus.PAID,
                OrderStatus.REJECTED,
                OrderStatus.CANCELLED
            ).forEach { st ->
                val count = allOrders.count { it.resolvedStatus() == st }
                FilterChip(
                    selected = statusFilter == st,
                    onClick = { statusFilter = st },
                    label = { Text("${st.label} ($count)") }
                )
            }
        }

        if (filtered.isEmpty()) {
            Box(
                modifier = Modifier.fillMaxSize().padding(32.dp),
                contentAlignment = Alignment.Center
            ) {
                Text(
                    text = "No orders in this queue.",
                    style = MaterialTheme.typography.titleMedium,
                    color = cs.onSurfaceVariant
                )
            }
        } else {
            LazyColumn(
                contentPadding = PaddingValues(horizontal = 16.dp, vertical = 6.dp),
                verticalArrangement = Arrangement.spacedBy(12.dp),
                modifier = Modifier.fillMaxSize()
            ) {
                items(filtered, key = { it.id }) { order ->
                    Surface(
                        color = cs.surface,
                        shape = RoundedCornerShape(18.dp),
                        border = BorderStroke(1.dp, cs.outline.copy(alpha = 0.6f)),
                        modifier = Modifier.fillMaxWidth()
                    ) {
                        Column(
                            modifier = Modifier.padding(16.dp),
                            verticalArrangement = Arrangement.spacedBy(10.dp)
                        ) {
                            Row(
                                verticalAlignment = Alignment.CenterVertically,
                                horizontalArrangement = Arrangement.SpaceBetween,
                                modifier = Modifier.fillMaxWidth()
                            ) {
                                Column {
                                    Text(
                                        text = "${order.userName} • ${order.userPhone}",
                                        style = MaterialTheme.typography.titleSmall,
                                        color = cs.onSurface
                                    )
                                    Text(
                                        text = "#${order.id.take(8).uppercase()} • ${formatTimestamp(order.createdAt)}",
                                        style = MaterialTheme.typography.bodySmall,
                                        color = cs.onSurfaceVariant
                                    )
                                }
                                OrderStatusBadge(order.resolvedStatus())
                            }

                            Row(
                                horizontalArrangement = Arrangement.SpaceBetween,
                                verticalAlignment = Alignment.CenterVertically,
                                modifier = Modifier.fillMaxWidth()
                            ) {
                                Text(
                                    text = "${formatUsdt(order.amountUsdt)} USDT (${order.network})",
                                    style = MaterialTheme.typography.titleMedium,
                                    color = cs.onSurface,
                                    fontWeight = FontWeight.Bold
                                )
                                Text(
                                    text = formatInr(order.totalInr),
                                    style = MaterialTheme.typography.titleMedium,
                                    color = ext.gold,
                                    fontWeight = FontWeight.Bold
                                )
                            }

                            CopyableMonoBox(
                                label = "Seller TXID",
                                value = order.txHash,
                                onCopied = onShowMessage,
                                testTag = "admin_copy_txid_${order.id}"
                            )

                            CopyableMonoBox(
                                label = "Pay To (${order.payoutHolderName} • ${order.payoutType})",
                                value = order.payoutSummary,
                                onCopied = onShowMessage,
                                testTag = "admin_copy_payout_${order.id}"
                            )

                            if (order.userNote.isNotBlank()) {
                                Text(
                                    text = "Seller note: ${order.userNote}",
                                    style = MaterialTheme.typography.bodySmall,
                                    color = cs.onSurfaceVariant
                                )
                            }

                            if (order.utrNumber.isNotBlank()) {
                                Text(
                                    text = "Settled UTR: ${order.utrNumber}",
                                    style = MaterialTheme.typography.labelSmall,
                                    color = ext.success
                                )
                            }

                            val st = order.resolvedStatus()
                            if (st == OrderStatus.PENDING || st == OrderStatus.VERIFYING) {
                                Row(
                                    horizontalArrangement = Arrangement.spacedBy(8.dp),
                                    modifier = Modifier.fillMaxWidth()
                                ) {
                                    if (st == OrderStatus.PENDING) {
                                        OutlinedButton(
                                            enabled = !isBusy,
                                            onClick = {
                                                onUpdateOrderStatus(
                                                    order.id,
                                                    OrderStatus.VERIFYING,
                                                    null,
                                                    "Verifying TXID on chain"
                                                ) {}
                                            },
                                            modifier = Modifier.weight(1f).testTag("admin_verify_${order.id}")
                                        ) {
                                            Icon(Icons.Default.HourglassTop, contentDescription = null, modifier = Modifier.size(16.dp))
                                            Spacer(modifier = Modifier.width(4.dp))
                                            Text("Verify", maxLines = 1)
                                        }
                                    }
                                    Button(
                                        enabled = !isBusy,
                                        onClick = { approveTargetOrder = order },
                                        colors = ButtonDefaults.buttonColors(containerColor = cs.primary),
                                        modifier = Modifier.weight(1f).testTag("admin_pay_${order.id}")
                                    ) {
                                        Icon(Icons.Default.CheckCircle, contentDescription = null, modifier = Modifier.size(16.dp))
                                        Spacer(modifier = Modifier.width(4.dp))
                                        Text("Mark Paid", maxLines = 1)
                                    }
                                    OutlinedButton(
                                        enabled = !isBusy,
                                        onClick = { rejectTargetOrder = order },
                                        colors = ButtonDefaults.outlinedButtonColors(contentColor = cs.error),
                                        border = BorderStroke(1.dp, cs.error.copy(alpha = 0.6f)),
                                        modifier = Modifier.testTag("admin_reject_${order.id}")
                                    ) {
                                        Icon(Icons.Default.Close, contentDescription = "Reject order", modifier = Modifier.size(16.dp))
                                    }
                                }
                            }
                        }
                    }
                }
                item { Spacer(modifier = Modifier.height(16.dp)) }
            }
        }
    }
}

@Composable
private fun AdminConfigTab(
    config: PlatformConfig,
    isBusy: Boolean,
    onSavePlatformConfig: (
        rate: Double,
        minUsdt: Double,
        maxUsdt: Double,
        trc20: String,
        bep20: String,
        polygon: String,
        deskActive: Boolean,
        announcement: String
    ) -> Unit
) {
    var rateText by remember { mutableStateOf(config.usdtSellRateInr.toString()) }
    var minText by remember { mutableStateOf(config.minUsdt.toString()) }
    var maxText by remember { mutableStateOf(config.maxUsdt.toString()) }
    var trc20Text by remember { mutableStateOf(config.trc20Address) }
    var bep20Text by remember { mutableStateOf(config.bep20Address) }
    var polygonText by remember { mutableStateOf(config.polygonAddress) }
    var deskActive by remember { mutableStateOf(config.deskActive) }
    var announcementText by remember { mutableStateOf(config.announcement) }
    var validationError by remember { mutableStateOf<String?>(null) }

    LaunchedEffect(config.updatedAt) {
        rateText = config.usdtSellRateInr.toString()
        minText = config.minUsdt.toString()
        maxText = config.maxUsdt.toString()
        trc20Text = config.trc20Address
        bep20Text = config.bep20Address
        polygonText = config.polygonAddress
        deskActive = config.deskActive
        announcementText = config.announcement
    }

    val cs = MaterialTheme.colorScheme

    LazyColumn(
        contentPadding = PaddingValues(horizontal = 16.dp, vertical = 14.dp),
        verticalArrangement = Arrangement.spacedBy(14.dp),
        modifier = Modifier.fillMaxSize()
    ) {
        item {
            Surface(
                color = cs.surface,
                shape = RoundedCornerShape(18.dp),
                border = BorderStroke(1.dp, cs.outline.copy(alpha = 0.6f)),
                modifier = Modifier.fillMaxWidth()
            ) {
                Column(
                    modifier = Modifier.padding(16.dp),
                    verticalArrangement = Arrangement.spacedBy(12.dp)
                ) {
                    Row(
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.SpaceBetween,
                        modifier = Modifier.fillMaxWidth()
                    ) {
                        Column {
                            Text("OTC Desk Open", style = MaterialTheme.typography.titleMedium)
                            Text(
                                text = if (deskActive) "Accepting live USDT sell orders" else "Paused for maintenance",
                                style = MaterialTheme.typography.bodySmall,
                                color = cs.onSurfaceVariant
                            )
                        }
                        Switch(
                            checked = deskActive,
                            onCheckedChange = { deskActive = it },
                            modifier = Modifier.testTag("admin_desk_active_switch")
                        )
                    }

                    OutlinedTextField(
                        value = rateText,
                        onValueChange = { rateText = it.filter { c -> c.isDigit() || c == '.' }; validationError = null },
                        label = { Text("Live USDT Sell Rate (INR)") },
                        prefix = { Text("₹ ") },
                        singleLine = true,
                        keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Decimal),
                        modifier = Modifier.fillMaxWidth().testTag("admin_rate_input")
                    )

                    Row(horizontalArrangement = Arrangement.spacedBy(10.dp)) {
                        OutlinedTextField(
                            value = minText,
                            onValueChange = { minText = it.filter { c -> c.isDigit() || c == '.' }; validationError = null },
                            label = { Text("Min USDT") },
                            singleLine = true,
                            keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Decimal),
                            modifier = Modifier.weight(1f).testTag("admin_min_usdt_input")
                        )
                        OutlinedTextField(
                            value = maxText,
                            onValueChange = { maxText = it.filter { c -> c.isDigit() || c == '.' }; validationError = null },
                            label = { Text("Max USDT") },
                            singleLine = true,
                            keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Decimal),
                            modifier = Modifier.weight(1f).testTag("admin_max_usdt_input")
                        )
                    }

                    OutlinedTextField(
                        value = trc20Text,
                        onValueChange = { trc20Text = it.trim(); validationError = null },
                        label = { Text("TRC-20 Deposit Wallet Address") },
                        singleLine = true,
                        textStyle = MaterialTheme.typography.bodySmall.copy(fontFamily = JetBrainsMonoFontFamily),
                        modifier = Modifier.fillMaxWidth().testTag("admin_trc20_input")
                    )

                    OutlinedTextField(
                        value = bep20Text,
                        onValueChange = { bep20Text = it.trim(); validationError = null },
                        label = { Text("BEP-20 Deposit Wallet Address") },
                        singleLine = true,
                        textStyle = MaterialTheme.typography.bodySmall.copy(fontFamily = JetBrainsMonoFontFamily),
                        modifier = Modifier.fillMaxWidth().testTag("admin_bep20_input")
                    )

                    OutlinedTextField(
                        value = polygonText,
                        onValueChange = { polygonText = it.trim(); validationError = null },
                        label = { Text("Polygon Deposit Wallet Address") },
                        singleLine = true,
                        textStyle = MaterialTheme.typography.bodySmall.copy(fontFamily = JetBrainsMonoFontFamily),
                        modifier = Modifier.fillMaxWidth().testTag("admin_polygon_input")
                    )

                    OutlinedTextField(
                        value = announcementText,
                        onValueChange = { announcementText = it.take(300) },
                        label = { Text("Live Announcement Banner") },
                        maxLines = 3,
                        modifier = Modifier.fillMaxWidth().testTag("admin_announcement_input")
                    )

                    if (validationError != null) {
                        Text(validationError!!, style = MaterialTheme.typography.bodySmall, color = cs.error)
                    }

                    Button(
                        enabled = !isBusy,
                        onClick = {
                            val rate = rateText.toDoubleOrNull()
                            val minU = minText.toDoubleOrNull()
                            val maxU = maxText.toDoubleOrNull()
                            if (rate == null || rate <= 0.0 || rate > 10000.0) {
                                validationError = "Enter a valid INR rate (1 – 10,000)."
                                return@Button
                            }
                            if (minU == null || maxU == null || minU < 1.0 || maxU < minU) {
                                validationError = "Min USDT must be >= 1 and <= Max USDT."
                                return@Button
                            }
                            if (trc20Text.length < 10 || bep20Text.length < 10 || polygonText.length < 10) {
                                validationError = "All 3 deposit wallet addresses must be at least 10 characters."
                                return@Button
                            }
                            onSavePlatformConfig(
                                rate,
                                minU,
                                maxU,
                                trc20Text,
                                bep20Text,
                                polygonText,
                                deskActive,
                                announcementText
                            )
                        },
                        shape = RoundedCornerShape(14.dp),
                        modifier = Modifier
                            .fillMaxWidth()
                            .height(52.dp)
                            .testTag("admin_save_config_button")
                    ) {
                        if (isBusy) {
                            CircularProgressIndicator(
                                modifier = Modifier.size(20.dp),
                                color = cs.onPrimary,
                                strokeWidth = 2.dp
                            )
                        } else {
                            Icon(Icons.Default.Save, contentDescription = null, modifier = Modifier.size(18.dp))
                            Spacer(modifier = Modifier.width(8.dp))
                            Text("Publish Live Rate & Wallets", fontWeight = FontWeight.Bold)
                        }
                    }
                }
            }
        }
        item { Spacer(modifier = Modifier.height(16.dp)) }
    }
}

@Composable
private fun AdminUsersTab(
    currentUserId: String,
    allUsers: List<UserProfile>,
    allAdmins: List<AdminRecord>,
    isBusy: Boolean,
    onUpdateUserStatus: (userId: String, kyc: KycStatus, accountStatus: AccountStatus) -> Unit,
    onGrantAdmin: (UserProfile) -> Unit,
    onRevokeAdmin: (String) -> Unit
) {
    val adminUidSet = remember(allAdmins) { allAdmins.map { it.id }.toSet() }
    val cs = MaterialTheme.colorScheme
    val ext = LocalSwapDeskColors.current

    if (allUsers.isEmpty()) {
        Box(modifier = Modifier.fillMaxSize().padding(32.dp), contentAlignment = Alignment.Center) {
            Text("No registered sellers yet.", color = cs.onSurfaceVariant)
        }
        return
    }

    LazyColumn(
        contentPadding = PaddingValues(horizontal = 16.dp, vertical = 12.dp),
        verticalArrangement = Arrangement.spacedBy(12.dp),
        modifier = Modifier.fillMaxSize()
    ) {
        items(allUsers, key = { it.userId }) { user ->
            val isOwnerEmail = user.email.equals(BOOTSTRAPPED_ADMIN_EMAIL, ignoreCase = true)
            val isPromotedAdmin = adminUidSet.contains(user.userId)
            val isFrozen = user.resolvedAccountStatus() == AccountStatus.FROZEN

            Surface(
                color = cs.surface,
                shape = RoundedCornerShape(18.dp),
                border = BorderStroke(1.dp, cs.outline.copy(alpha = 0.6f)),
                modifier = Modifier.fillMaxWidth()
            ) {
                Column(
                    modifier = Modifier.padding(14.dp),
                    verticalArrangement = Arrangement.spacedBy(10.dp)
                ) {
                    Row(
                        horizontalArrangement = Arrangement.SpaceBetween,
                        verticalAlignment = Alignment.Top,
                        modifier = Modifier.fillMaxWidth()
                    ) {
                        Column(modifier = Modifier.weight(1f)) {
                            Text(
                                text = user.fullName,
                                style = MaterialTheme.typography.titleMedium,
                                color = cs.onSurface
                            )
                            Text(
                                text = "${user.email} • ${user.phone}",
                                style = MaterialTheme.typography.bodySmall,
                                color = cs.onSurfaceVariant
                            )
                        }
                        if (isOwnerEmail || isPromotedAdmin) {
                            Icon(
                                imageVector = Icons.Default.AdminPanelSettings,
                                contentDescription = "Admin",
                                tint = ext.gold,
                                modifier = Modifier.size(22.dp)
                            )
                        }
                    }

                    Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                        KycStatusBadge(user.resolvedKyc())
                        AccountStatusBadge(user.resolvedAccountStatus())
                    }

                    Row(
                        horizontalArrangement = Arrangement.spacedBy(8.dp),
                        modifier = Modifier.fillMaxWidth()
                    ) {
                        if (user.resolvedKyc() != KycStatus.VERIFIED) {
                            Button(
                                enabled = !isBusy,
                                onClick = {
                                    onUpdateUserStatus(user.userId, KycStatus.VERIFIED, user.resolvedAccountStatus())
                                },
                                modifier = Modifier.weight(1f).testTag("admin_verify_kyc_${user.userId}")
                            ) {
                                Icon(Icons.Default.VerifiedUser, contentDescription = null, modifier = Modifier.size(15.dp))
                                Spacer(modifier = Modifier.width(4.dp))
                                Text("Approve KYC", maxLines = 1)
                            }
                        } else {
                            OutlinedButton(
                                enabled = !isBusy,
                                onClick = {
                                    onUpdateUserStatus(user.userId, KycStatus.PENDING, user.resolvedAccountStatus())
                                },
                                modifier = Modifier.weight(1f)
                            ) {
                                Text("Reset KYC", maxLines = 1)
                            }
                        }

                        OutlinedButton(
                            enabled = !isBusy && user.userId != currentUserId,
                            onClick = {
                                val nextStatus = if (isFrozen) AccountStatus.ACTIVE else AccountStatus.FROZEN
                                onUpdateUserStatus(user.userId, user.resolvedKyc(), nextStatus)
                            },
                            colors = ButtonDefaults.outlinedButtonColors(
                                contentColor = if (isFrozen) cs.primary else cs.error
                            ),
                            modifier = Modifier.weight(1f).testTag("admin_freeze_${user.userId}")
                        ) {
                            Icon(Icons.Default.Block, contentDescription = null, modifier = Modifier.size(15.dp))
                            Spacer(modifier = Modifier.width(4.dp))
                            Text(if (isFrozen) "Unfreeze" else "Freeze", maxLines = 1)
                        }
                    }

                    if (!isOwnerEmail && user.userId != currentUserId) {
                        TextButton(
                            enabled = !isBusy,
                            onClick = {
                                if (isPromotedAdmin) onRevokeAdmin(user.userId) else onGrantAdmin(user)
                            },
                            modifier = Modifier.testTag("admin_toggle_role_${user.userId}")
                        ) {
                            Text(
                                text = if (isPromotedAdmin) "Revoke Admin Access" else "Promote to Admin",
                                color = if (isPromotedAdmin) cs.error else ext.gold
                            )
                        }
                    }
                }
            }
        }
        item { Spacer(modifier = Modifier.height(16.dp)) }
    }
}
