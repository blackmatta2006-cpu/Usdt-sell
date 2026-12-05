package com.example.ui.screens

import androidx.compose.animation.AnimatedVisibility
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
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
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.AccountBalance
import androidx.compose.material.icons.filled.Add
import androidx.compose.material.icons.filled.Campaign
import androidx.compose.material.icons.filled.CheckCircle
import androidx.compose.material.icons.filled.CurrencyRupee
import androidx.compose.material.icons.filled.Info
import androidx.compose.material.icons.filled.QrCode2
import androidx.compose.material.icons.filled.SwapVert
import androidx.compose.material.icons.filled.WarningAmber
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.FilterChip
import androidx.compose.material3.FilterChipDefaults
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.RadioButton
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.input.KeyboardType
import androidx.compose.ui.unit.dp
import com.example.data.AccountStatus
import com.example.data.PayoutMethod
import com.example.data.PayoutType
import com.example.data.PlatformConfig
import com.example.data.UsdtNetwork
import com.example.data.UserProfile
import com.example.ui.components.AddPayoutMethodDialog
import com.example.ui.components.CopyableMonoBox
import com.example.ui.components.StatusPill
import com.example.ui.components.formatInr
import com.example.ui.components.formatUsdt
import com.example.ui.theme.JetBrainsMonoFontFamily
import com.example.ui.theme.LocalSwapDeskColors

@Composable
fun SellUsdtScreen(
    profile: UserProfile,
    config: PlatformConfig,
    payoutMethods: List<PayoutMethod>,
    isBusy: Boolean,
    lastCreatedOrderId: String?,
    onClearLastCreatedOrder: () -> Unit,
    onAddPayoutMethod: (
        type: PayoutType,
        label: String,
        holderName: String,
        upiId: String?,
        bankName: String?,
        accountNumber: String?,
        ifscCode: String?,
        primaryMethod: Boolean,
        onAdded: () -> Unit
    ) -> Unit,
    onSubmitSellOrder: (
        amountUsdt: Double,
        network: UsdtNetwork,
        txHash: String,
        payoutMethod: PayoutMethod,
        userNote: String?,
        onSuccess: () -> Unit
    ) -> Unit,
    onNavigateToOrders: () -> Unit,
    onShowMessage: (String) -> Unit
) {
    var amountInput by remember { mutableStateOf("100") }
    var selectedNetwork by remember { mutableStateOf(UsdtNetwork.TRC20) }
    var selectedPayoutId by remember { mutableStateOf<String?>(null) }
    var txHash by remember { mutableStateOf("") }
    var userNote by remember { mutableStateOf("") }
    var showAddPayoutDialog by remember { mutableStateOf(false) }
    var localError by remember { mutableStateOf<String?>(null) }

    // Auto-select primary or first payout method
    LaunchedEffect(payoutMethods) {
        if (payoutMethods.isNotEmpty() && payoutMethods.none { it.id == selectedPayoutId }) {
            selectedPayoutId = (payoutMethods.firstOrNull { it.primaryMethod } ?: payoutMethods.first()).id
        }
    }

    val amountUsdt = amountInput.toDoubleOrNull() ?: 0.0
    val estimatedInr = amountUsdt * config.usdtSellRateInr
    val selectedPayout = payoutMethods.firstOrNull { it.id == selectedPayoutId }
    val isFrozen = profile.resolvedAccountStatus() == AccountStatus.FROZEN
    val cs = MaterialTheme.colorScheme
    val ext = LocalSwapDeskColors.current

    if (showAddPayoutDialog) {
        AddPayoutMethodDialog(
            defaultHolderName = profile.fullName,
            isBusy = isBusy,
            onDismiss = { showAddPayoutDialog = false },
            onSave = { type, label, holder, upi, bank, acc, ifsc, primary ->
                onAddPayoutMethod(type, label, holder, upi, bank, acc, ifsc, primary) {
                    showAddPayoutDialog = false
                }
            }
        )
    }

    Box(modifier = Modifier.fillMaxSize(), contentAlignment = Alignment.TopCenter) {
        LazyColumn(
            modifier = Modifier
                .fillMaxSize()
                .widthIn(max = 640.dp),
            contentPadding = PaddingValues(horizontal = 16.dp, vertical = 14.dp),
            verticalArrangement = Arrangement.spacedBy(16.dp)
        ) {
            // 1. Live Exchange Rate Hero Card
            item {
                Surface(
                    shape = RoundedCornerShape(24.dp),
                    border = BorderStroke(1.dp, cs.primary.copy(alpha = 0.35f)),
                    modifier = Modifier.fillMaxWidth()
                ) {
                    Column(
                        modifier = Modifier
                            .fillMaxWidth()
                            .background(
                                Brush.linearGradient(
                                    colors = listOf(
                                        cs.primaryContainer,
                                        cs.surface,
                                        ext.goldContainer.copy(alpha = 0.45f)
                                    )
                                )
                            )
                            .padding(20.dp)
                    ) {
                        Row(
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.SpaceBetween,
                            modifier = Modifier.fillMaxWidth()
                        ) {
                            Column {
                                Text(
                                    text = "LIVE USDT SELL RATE",
                                    style = MaterialTheme.typography.labelMedium,
                                    color = cs.onSurfaceVariant
                                )
                                Spacer(modifier = Modifier.height(4.dp))
                                Row(verticalAlignment = Alignment.Bottom) {
                                    Text(
                                        text = formatInr(config.usdtSellRateInr),
                                        style = MaterialTheme.typography.displaySmall,
                                        color = cs.onSurface,
                                        fontWeight = FontWeight.Bold
                                    )
                                    Spacer(modifier = Modifier.width(6.dp))
                                    Text(
                                        text = "/ 1 USDT",
                                        style = MaterialTheme.typography.titleSmall,
                                        color = ext.success,
                                        modifier = Modifier.padding(bottom = 5.dp)
                                    )
                                }
                            }
                            StatusPill(
                                label = if (config.deskActive) "Desk Live" else "Paused",
                                containerColor = if (config.deskActive) ext.successContainer else cs.errorContainer,
                                contentColor = if (config.deskActive) ext.success else cs.error
                            )
                        }

                        Spacer(modifier = Modifier.height(12.dp))

                        Row(
                            horizontalArrangement = Arrangement.spacedBy(16.dp),
                            modifier = Modifier.fillMaxWidth()
                        ) {
                            Text(
                                text = "Min: ${formatUsdt(config.minUsdt)} USDT",
                                style = MaterialTheme.typography.labelSmall,
                                color = cs.onSurfaceVariant
                            )
                            Text(
                                text = "Max: ${formatUsdt(config.maxUsdt)} USDT",
                                style = MaterialTheme.typography.labelSmall,
                                color = cs.onSurfaceVariant
                            )
                            Text(
                                text = "0% Desk Fee",
                                style = MaterialTheme.typography.labelSmall,
                                color = ext.gold
                            )
                        }
                    }
                }
            }

            // Announcement Banner
            if (config.announcement.isNotBlank()) {
                item {
                    Surface(
                        color = ext.infoContainer,
                        shape = RoundedCornerShape(14.dp),
                        border = BorderStroke(1.dp, ext.info.copy(alpha = 0.3f)),
                        modifier = Modifier.fillMaxWidth()
                    ) {
                        Row(
                            verticalAlignment = Alignment.CenterVertically,
                            modifier = Modifier.padding(horizontal = 14.dp, vertical = 10.dp)
                        ) {
                            Icon(
                                imageVector = Icons.Default.Campaign,
                                contentDescription = "Desk announcement",
                                tint = ext.info,
                                modifier = Modifier.size(18.dp)
                            )
                            Spacer(modifier = Modifier.width(10.dp))
                            Text(
                                text = config.announcement,
                                style = MaterialTheme.typography.bodySmall,
                                color = cs.onSurface
                            )
                        }
                    }
                }
            }

            // Frozen or Desk Paused warning
            if (isFrozen || !config.deskActive) {
                item {
                    Surface(
                        color = cs.errorContainer,
                        shape = RoundedCornerShape(16.dp),
                        modifier = Modifier.fillMaxWidth()
                    ) {
                        Row(
                            verticalAlignment = Alignment.CenterVertically,
                            modifier = Modifier.padding(14.dp)
                        ) {
                            Icon(
                                imageVector = Icons.Default.WarningAmber,
                                contentDescription = null,
                                tint = cs.error
                            )
                            Spacer(modifier = Modifier.width(10.dp))
                            Text(
                                text = if (isFrozen) {
                                    "Your account is currently frozen by Admin. New sell orders are disabled."
                                } else {
                                    "The OTC Desk is temporarily paused for settlement maintenance. Please check back shortly."
                                },
                                style = MaterialTheme.typography.bodySmall,
                                color = cs.onErrorContainer
                            )
                        }
                    }
                }
            }

            // Recent Order Submitted Banner
            if (lastCreatedOrderId != null) {
                item {
                    Surface(
                        color = ext.successContainer,
                        shape = RoundedCornerShape(18.dp),
                        border = BorderStroke(1.dp, ext.success.copy(alpha = 0.5f)),
                        modifier = Modifier.fillMaxWidth()
                    ) {
                        Column(modifier = Modifier.padding(16.dp)) {
                            Row(verticalAlignment = Alignment.CenterVertically) {
                                Icon(
                                    imageVector = Icons.Default.CheckCircle,
                                    contentDescription = null,
                                    tint = ext.success
                                )
                                Spacer(modifier = Modifier.width(8.dp))
                                Text(
                                    text = "Sell Order Submitted!",
                                    style = MaterialTheme.typography.titleMedium,
                                    color = ext.success,
                                    fontWeight = FontWeight.Bold
                                )
                            }
                            Spacer(modifier = Modifier.height(6.dp))
                            Text(
                                text = "Order #${lastCreatedOrderId.take(8).uppercase()} is queued for Admin TXID verification & instant INR payout.",
                                style = MaterialTheme.typography.bodySmall,
                                color = cs.onSurface
                            )
                            Spacer(modifier = Modifier.height(8.dp))
                            Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                                Button(
                                    onClick = {
                                        onClearLastCreatedOrder()
                                        onNavigateToOrders()
                                    },
                                    modifier = Modifier.testTag("track_new_order_button")
                                ) {
                                    Text("Track Order")
                                }
                                TextButton(onClick = onClearLastCreatedOrder) {
                                    Text("Dismiss")
                                }
                            }
                        }
                    }
                }
            }

            // 2. Step 1: Enter Amount & Live INR Calculator
            item {
                Surface(
                    color = cs.surface,
                    shape = RoundedCornerShape(20.dp),
                    border = BorderStroke(1.dp, cs.outline.copy(alpha = 0.6f)),
                    modifier = Modifier.fillMaxWidth()
                ) {
                    Column(
                        modifier = Modifier.padding(16.dp),
                        verticalArrangement = Arrangement.spacedBy(12.dp)
                    ) {
                        Text(
                            text = "1. Calculate Payout",
                            style = MaterialTheme.typography.titleMedium,
                            color = cs.onSurface
                        )

                        OutlinedTextField(
                            value = amountInput,
                            onValueChange = { raw ->
                                val filtered = raw.filter { it.isDigit() || it == '.' }
                                if (filtered.count { it == '.' } <= 1) {
                                    amountInput = filtered.take(10)
                                    localError = null
                                }
                            },
                            label = { Text("You Sell (USDT)") },
                            suffix = {
                                Text(
                                    text = "USDT",
                                    style = MaterialTheme.typography.labelMedium,
                                    color = cs.primary
                                )
                            },
                            singleLine = true,
                            keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Decimal),
                            textStyle = MaterialTheme.typography.headlineSmall.copy(
                                fontFamily = JetBrainsMonoFontFamily
                            ),
                            modifier = Modifier.fillMaxWidth().testTag("sell_amount_input")
                        )

                        // Quick preset chips
                        Row(
                            horizontalArrangement = Arrangement.spacedBy(8.dp),
                            modifier = Modifier.horizontalScroll(rememberScrollState())
                        ) {
                            listOf("50", "100", "250", "500", "1000").forEach { preset ->
                                FilterChip(
                                    selected = amountInput == preset,
                                    onClick = {
                                        amountInput = preset
                                        localError = null
                                    },
                                    label = { Text("$preset USDT") },
                                    modifier = Modifier.testTag("preset_${preset}_chip")
                                )
                            }
                        }

                        // You Receive INR Output Box
                        Surface(
                            color = cs.surfaceVariant.copy(alpha = 0.7f),
                            shape = RoundedCornerShape(16.dp),
                            border = BorderStroke(1.dp, cs.outline.copy(alpha = 0.5f)),
                            modifier = Modifier.fillMaxWidth()
                        ) {
                            Row(
                                verticalAlignment = Alignment.CenterVertically,
                                horizontalArrangement = Arrangement.SpaceBetween,
                                modifier = Modifier.padding(14.dp)
                            ) {
                                Row(verticalAlignment = Alignment.CenterVertically) {
                                    Box(
                                        contentAlignment = Alignment.Center,
                                        modifier = Modifier
                                            .size(36.dp)
                                            .clip(CircleShape)
                                            .background(ext.goldContainer)
                                    ) {
                                        Icon(
                                            imageVector = Icons.Default.CurrencyRupee,
                                            contentDescription = null,
                                            tint = ext.gold,
                                            modifier = Modifier.size(20.dp)
                                        )
                                    }
                                    Spacer(modifier = Modifier.width(12.dp))
                                    Column {
                                        Text(
                                            text = "You Receive (INR)",
                                            style = MaterialTheme.typography.bodySmall,
                                            color = cs.onSurfaceVariant
                                        )
                                        Text(
                                            text = formatInr(estimatedInr),
                                            style = MaterialTheme.typography.headlineSmall,
                                            color = ext.gold,
                                            fontWeight = FontWeight.Bold
                                        )
                                    }
                                }
                                Icon(
                                    imageVector = Icons.Default.SwapVert,
                                    contentDescription = null,
                                    tint = cs.onSurfaceVariant
                                )
                            }
                        }
                    }
                }
            }

            // 3. Step 2: Select Network & Copy Deposit Wallet
            item {
                Surface(
                    color = cs.surface,
                    shape = RoundedCornerShape(20.dp),
                    border = BorderStroke(1.dp, cs.outline.copy(alpha = 0.6f)),
                    modifier = Modifier.fillMaxWidth()
                ) {
                    Column(
                        modifier = Modifier.padding(16.dp),
                        verticalArrangement = Arrangement.spacedBy(12.dp)
                    ) {
                        Text(
                            text = "2. Send USDT to Desk Wallet",
                            style = MaterialTheme.typography.titleMedium,
                            color = cs.onSurface
                        )

                        Row(
                            horizontalArrangement = Arrangement.spacedBy(8.dp),
                            modifier = Modifier.horizontalScroll(rememberScrollState())
                        ) {
                            UsdtNetwork.entries.forEach { net ->
                                FilterChip(
                                    selected = selectedNetwork == net,
                                    onClick = { selectedNetwork = net },
                                    label = { Text(net.code) },
                                    colors = FilterChipDefaults.filterChipColors(
                                        selectedContainerColor = cs.primaryContainer,
                                        selectedLabelColor = cs.primary
                                    ),
                                    modifier = Modifier.testTag("network_${net.code.lowercase()}_chip")
                                )
                            }
                        }

                        Text(
                            text = "${selectedNetwork.displayName} • ${selectedNetwork.feeNote}",
                            style = MaterialTheme.typography.bodySmall,
                            color = cs.onSurfaceVariant
                        )

                        CopyableMonoBox(
                            label = "${selectedNetwork.code} Deposit Address",
                            value = config.addressFor(selectedNetwork),
                            onCopied = onShowMessage,
                            testTag = "copy_deposit_address_box"
                        )

                        Row(verticalAlignment = Alignment.Top) {
                            Icon(
                                imageVector = Icons.Default.Info,
                                contentDescription = null,
                                tint = ext.gold,
                                modifier = Modifier.size(16.dp).padding(top = 2.dp)
                            )
                            Spacer(modifier = Modifier.width(6.dp))
                            Text(
                                text = "Send ONLY USDT on ${selectedNetwork.displayName}. After sending, paste your Transaction Hash (TXID) below.",
                                style = MaterialTheme.typography.bodySmall,
                                color = cs.onSurfaceVariant
                            )
                        }
                    }
                }
            }

            // 4. Step 3: Choose Payout Account & Submit TXID
            item {
                Surface(
                    color = cs.surface,
                    shape = RoundedCornerShape(20.dp),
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
                            Text(
                                text = "3. Payout Account & TXID",
                                style = MaterialTheme.typography.titleMedium,
                                color = cs.onSurface
                            )
                            TextButton(
                                onClick = { showAddPayoutDialog = true },
                                modifier = Modifier.testTag("add_payout_inline_button")
                            ) {
                                Icon(Icons.Default.Add, contentDescription = null, modifier = Modifier.size(18.dp))
                                Spacer(modifier = Modifier.width(4.dp))
                                Text("Add New")
                            }
                        }

                        if (payoutMethods.isEmpty()) {
                            OutlinedButton(
                                onClick = { showAddPayoutDialog = true },
                                shape = RoundedCornerShape(14.dp),
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .height(50.dp)
                                    .testTag("empty_add_payout_button")
                            ) {
                                Icon(Icons.Default.Add, contentDescription = null)
                                Spacer(modifier = Modifier.width(8.dp))
                                Text("Add UPI ID or Bank Account to Receive INR")
                            }
                        } else {
                            Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                                payoutMethods.forEach { method ->
                                    val isSelected = method.id == selectedPayoutId
                                    Surface(
                                        color = if (isSelected) cs.primaryContainer.copy(alpha = 0.55f)
                                        else cs.surfaceVariant.copy(alpha = 0.45f),
                                        shape = RoundedCornerShape(14.dp),
                                        border = BorderStroke(
                                            width = if (isSelected) 1.5.dp else 1.dp,
                                            color = if (isSelected) cs.primary else cs.outline.copy(alpha = 0.5f)
                                        ),
                                        modifier = Modifier
                                            .fillMaxWidth()
                                            .clickable { selectedPayoutId = method.id }
                                    ) {
                                        Row(
                                            verticalAlignment = Alignment.CenterVertically,
                                            modifier = Modifier.padding(horizontal = 10.dp, vertical = 10.dp)
                                        ) {
                                            RadioButton(
                                                selected = isSelected,
                                                onClick = { selectedPayoutId = method.id }
                                            )
                                            Icon(
                                                imageVector = if (method.resolvedType() == PayoutType.UPI) {
                                                    Icons.Default.QrCode2
                                                } else {
                                                    Icons.Default.AccountBalance
                                                },
                                                contentDescription = null,
                                                tint = cs.primary,
                                                modifier = Modifier.size(20.dp)
                                            )
                                            Spacer(modifier = Modifier.width(10.dp))
                                            Column(modifier = Modifier.weight(1f)) {
                                                Text(
                                                    text = "${method.label} (${method.methodType})",
                                                    style = MaterialTheme.typography.titleSmall,
                                                    color = cs.onSurface
                                                )
                                                Text(
                                                    text = "${method.holderName} • ${method.formattedSummary()}",
                                                    style = MaterialTheme.typography.bodySmall,
                                                    color = cs.onSurfaceVariant
                                                )
                                            }
                                        }
                                    }
                                }
                            }
                        }

                        OutlinedTextField(
                            value = txHash,
                            onValueChange = {
                                txHash = it.trim()
                                localError = null
                            },
                            label = { Text("Transaction Hash (TXID) *") },
                            placeholder = { Text("Paste blockchain TXID after sending USDT") },
                            singleLine = true,
                            textStyle = MaterialTheme.typography.bodyMedium.copy(
                                fontFamily = JetBrainsMonoFontFamily
                            ),
                            modifier = Modifier.fillMaxWidth().testTag("tx_hash_input")
                        )

                        OutlinedTextField(
                            value = userNote,
                            onValueChange = { userNote = it.take(240) },
                            label = { Text("Note for Desk (Optional)") },
                            placeholder = { Text("e.g. Sent from Binance / Trust Wallet") },
                            singleLine = true,
                            modifier = Modifier.fillMaxWidth().testTag("user_note_input")
                        )

                        AnimatedVisibility(visible = localError != null) {
                            Text(
                                text = localError ?: "",
                                style = MaterialTheme.typography.bodySmall,
                                color = cs.error
                            )
                        }

                        Button(
                            enabled = !isBusy && config.deskActive && !isFrozen,
                            onClick = {
                                if (amountUsdt < config.minUsdt || amountUsdt > config.maxUsdt) {
                                    localError = "Enter an amount between ${formatUsdt(config.minUsdt)} and ${formatUsdt(config.maxUsdt)} USDT."
                                    return@Button
                                }
                                if (selectedPayout == null) {
                                    localError = "Please add and select a UPI or Bank payout account."
                                    return@Button
                                }
                                if (txHash.trim().length < 6) {
                                    localError = "Enter a valid Transaction Hash (minimum 6 characters)."
                                    return@Button
                                }
                                onSubmitSellOrder(
                                    amountUsdt,
                                    selectedNetwork,
                                    txHash.trim(),
                                    selectedPayout,
                                    userNote.trim().takeIf { it.isNotEmpty() }
                                ) {
                                    txHash = ""
                                    userNote = ""
                                }
                            },
                            shape = RoundedCornerShape(16.dp),
                            colors = ButtonDefaults.buttonColors(
                                containerColor = cs.primary,
                                contentColor = cs.onPrimary
                            ),
                            modifier = Modifier
                                .fillMaxWidth()
                                .height(56.dp)
                                .testTag("submit_sell_order_button")
                        ) {
                            if (isBusy) {
                                CircularProgressIndicator(
                                    modifier = Modifier.size(22.dp),
                                    color = cs.onPrimary,
                                    strokeWidth = 2.dp
                                )
                            } else {
                                Text(
                                    text = "Confirm Sell • Receive ${formatInr(estimatedInr)}",
                                    style = MaterialTheme.typography.titleSmall,
                                    fontWeight = FontWeight.Bold
                                )
                            }
                        }
                    }
                }
            }

            item { Spacer(modifier = Modifier.height(16.dp)) }
        }
    }
}
