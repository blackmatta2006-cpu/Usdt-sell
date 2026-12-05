package com.example.ui.screens

import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.background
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
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.Logout
import androidx.compose.material.icons.filled.AccountBalance
import androidx.compose.material.icons.filled.Add
import androidx.compose.material.icons.filled.AdminPanelSettings
import androidx.compose.material.icons.filled.DeleteOutline
import androidx.compose.material.icons.filled.Edit
import androidx.compose.material.icons.filled.QrCode2
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import com.example.data.OrderStatus
import com.example.data.PayoutMethod
import com.example.data.PayoutType
import com.example.data.SellOrder
import com.example.data.UserProfile
import com.example.ui.components.AccountStatusBadge
import com.example.ui.components.AddPayoutMethodDialog
import com.example.ui.components.KpiMetricCard
import com.example.ui.components.KycStatusBadge
import com.example.ui.components.formatInr
import com.example.ui.components.formatUsdt
import com.example.ui.theme.LocalSwapDeskColors

@Composable
fun ProfileScreen(
    profile: UserProfile,
    isAdmin: Boolean,
    orders: List<SellOrder>,
    payoutMethods: List<PayoutMethod>,
    isBusy: Boolean,
    onUpdateContact: (fullName: String, phone: String, referralCode: String?) -> Unit,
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
    onDeletePayoutMethod: (String) -> Unit,
    onOpenAdminPanel: () -> Unit,
    onSignOut: () -> Unit
) {
    var showEditDialog by remember { mutableStateOf(false) }
    var showAddPayoutDialog by remember { mutableStateOf(false) }

    val paidOrders = remember(orders) { orders.filter { it.resolvedStatus() == OrderStatus.PAID } }
    val totalSoldUsdt = remember(paidOrders) { paidOrders.sumOf { it.amountUsdt } }
    val totalEarnedInr = remember(paidOrders) { paidOrders.sumOf { it.totalInr } }

    val cs = MaterialTheme.colorScheme
    val ext = LocalSwapDeskColors.current

    if (showEditDialog) {
        var nameInput by remember { mutableStateOf(profile.fullName) }
        var phoneInput by remember { mutableStateOf(profile.phone) }
        var refInput by remember { mutableStateOf(profile.referralCode) }
        var err by remember { mutableStateOf<String?>(null) }

        AlertDialog(
            onDismissRequest = { showEditDialog = false },
            title = { Text("Edit Contact Info") },
            text = {
                Column(verticalArrangement = Arrangement.spacedBy(10.dp)) {
                    OutlinedTextField(
                        value = nameInput,
                        onValueChange = { nameInput = it; err = null },
                        label = { Text("Full Name") },
                        singleLine = true,
                        modifier = Modifier.fillMaxWidth()
                    )
                    OutlinedTextField(
                        value = phoneInput,
                        onValueChange = { phoneInput = it.filter { ch -> ch.isDigit() || ch == '+' }; err = null },
                        label = { Text("Mobile Number") },
                        singleLine = true,
                        modifier = Modifier.fillMaxWidth()
                    )
                    OutlinedTextField(
                        value = refInput,
                        onValueChange = { refInput = it.uppercase().take(32) },
                        label = { Text("Referral Code") },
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
                        if (nameInput.trim().length < 2 || phoneInput.trim().length < 6) {
                            err = "Enter valid name and phone number."
                            return@Button
                        }
                        onUpdateContact(nameInput.trim(), phoneInput.trim(), refInput.trim().takeIf { it.isNotEmpty() })
                        showEditDialog = false
                    },
                    modifier = Modifier.testTag("save_profile_edit_button")
                ) {
                    Text("Save")
                }
            },
            dismissButton = {
                TextButton(onClick = { showEditDialog = false }) { Text("Cancel") }
            }
        )
    }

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
            // Identity Card
            item {
                Surface(
                    color = cs.surface,
                    shape = RoundedCornerShape(22.dp),
                    border = BorderStroke(1.dp, cs.outline.copy(alpha = 0.6f)),
                    modifier = Modifier.fillMaxWidth()
                ) {
                    Column(
                        modifier = Modifier.padding(18.dp),
                        verticalArrangement = Arrangement.spacedBy(12.dp)
                    ) {
                        Row(
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.SpaceBetween,
                            modifier = Modifier.fillMaxWidth()
                        ) {
                            Row(verticalAlignment = Alignment.CenterVertically, modifier = Modifier.weight(1f)) {
                                Box(
                                    contentAlignment = Alignment.Center,
                                    modifier = Modifier
                                        .size(52.dp)
                                        .clip(CircleShape)
                                        .background(cs.primaryContainer)
                                ) {
                                    Text(
                                        text = profile.fullName.take(1).uppercase().ifEmpty { "S" },
                                        style = MaterialTheme.typography.headlineSmall,
                                        color = cs.primary,
                                        fontWeight = FontWeight.Bold
                                    )
                                }
                                Spacer(modifier = Modifier.width(12.dp))
                                Column {
                                    Text(
                                        text = profile.fullName,
                                        style = MaterialTheme.typography.titleLarge,
                                        color = cs.onSurface
                                    )
                                    Text(
                                        text = profile.email,
                                        style = MaterialTheme.typography.bodySmall,
                                        color = cs.onSurfaceVariant
                                    )
                                    Text(
                                        text = profile.phone,
                                        style = MaterialTheme.typography.bodySmall,
                                        color = cs.onSurfaceVariant
                                    )
                                }
                            }
                            IconButton(
                                onClick = { showEditDialog = true },
                                modifier = Modifier.testTag("edit_profile_button")
                            ) {
                                Icon(Icons.Default.Edit, contentDescription = "Edit profile", tint = cs.primary)
                            }
                        }

                        Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                            KycStatusBadge(profile.resolvedKyc())
                            AccountStatusBadge(profile.resolvedAccountStatus())
                        }
                    }
                }
            }

            // Admin Quick Switch Card (visible only to verified Admins)
            if (isAdmin) {
                item {
                    Surface(
                        color = ext.goldContainer,
                        shape = RoundedCornerShape(18.dp),
                        border = BorderStroke(1.dp, ext.gold.copy(alpha = 0.5f)),
                        modifier = Modifier.fillMaxWidth()
                    ) {
                        Row(
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.SpaceBetween,
                            modifier = Modifier.padding(14.dp)
                        ) {
                            Row(verticalAlignment = Alignment.CenterVertically, modifier = Modifier.weight(1f)) {
                                Icon(
                                    imageVector = Icons.Default.AdminPanelSettings,
                                    contentDescription = null,
                                    tint = ext.gold,
                                    modifier = Modifier.size(26.dp)
                                )
                                Spacer(modifier = Modifier.width(10.dp))
                                Column {
                                    Text(
                                        text = "Admin Access Active",
                                        style = MaterialTheme.typography.titleSmall,
                                        color = ext.gold
                                    )
                                    Text(
                                        text = "Manage rates, wallets, users & payouts",
                                        style = MaterialTheme.typography.bodySmall,
                                        color = cs.onSurface
                                    )
                                }
                            }
                            Button(
                                onClick = onOpenAdminPanel,
                                colors = ButtonDefaults.buttonColors(
                                    containerColor = ext.gold,
                                    contentColor = cs.onSecondary
                                ),
                                modifier = Modifier.testTag("profile_open_admin_button")
                            ) {
                                Text("Open Desk")
                            }
                        }
                    }
                }
            }

            // Seller Lifetime KPIs
            item {
                Row(
                    horizontalArrangement = Arrangement.spacedBy(12.dp),
                    modifier = Modifier.fillMaxWidth()
                ) {
                    KpiMetricCard(
                        title = "Total Sold",
                        value = "${formatUsdt(totalSoldUsdt)} USDT",
                        subtitle = "${paidOrders.size} settled orders",
                        accentColor = cs.primary,
                        modifier = Modifier.weight(1f)
                    )
                    KpiMetricCard(
                        title = "INR Received",
                        value = formatInr(totalEarnedInr),
                        subtitle = "Direct UPI / Bank",
                        accentColor = ext.gold,
                        modifier = Modifier.weight(1f)
                    )
                }
            }

            // Saved Payout Methods Header
            item {
                Row(
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.SpaceBetween,
                    modifier = Modifier.fillMaxWidth()
                ) {
                    Text(
                        text = "Saved Payout Accounts (${payoutMethods.size})",
                        style = MaterialTheme.typography.titleMedium,
                        color = cs.onBackground
                    )
                    TextButton(
                        onClick = { showAddPayoutDialog = true },
                        modifier = Modifier.testTag("profile_add_payout_button")
                    ) {
                        Icon(Icons.Default.Add, contentDescription = null, modifier = Modifier.size(18.dp))
                        Spacer(modifier = Modifier.width(4.dp))
                        Text("Add")
                    }
                }
            }

            if (payoutMethods.isEmpty()) {
                item {
                    Surface(
                        color = cs.surface,
                        shape = RoundedCornerShape(16.dp),
                        border = BorderStroke(1.dp, cs.outline.copy(alpha = 0.5f)),
                        modifier = Modifier.fillMaxWidth()
                    ) {
                        Column(
                            horizontalAlignment = Alignment.CenterHorizontally,
                            modifier = Modifier.padding(20.dp)
                        ) {
                            Text(
                                text = "No payout accounts saved yet",
                                style = MaterialTheme.typography.titleSmall,
                                color = cs.onSurface
                            )
                            Spacer(modifier = Modifier.height(4.dp))
                            Text(
                                text = "Save your UPI ID or Bank Account once for faster USDT selling.",
                                style = MaterialTheme.typography.bodySmall,
                                color = cs.onSurfaceVariant
                            )
                            Spacer(modifier = Modifier.height(12.dp))
                            OutlinedButton(onClick = { showAddPayoutDialog = true }) {
                                Text("Add UPI / Bank Account")
                            }
                        }
                    }
                }
            } else {
                items(payoutMethods, key = { it.id }) { method ->
                    Surface(
                        color = cs.surface,
                        shape = RoundedCornerShape(16.dp),
                        border = BorderStroke(1.dp, cs.outline.copy(alpha = 0.6f)),
                        modifier = Modifier.fillMaxWidth()
                    ) {
                        Row(
                            verticalAlignment = Alignment.CenterVertically,
                            modifier = Modifier.padding(14.dp)
                        ) {
                            Box(
                                contentAlignment = Alignment.Center,
                                modifier = Modifier
                                    .size(40.dp)
                                    .clip(RoundedCornerShape(12.dp))
                                    .background(cs.primaryContainer)
                            ) {
                                Icon(
                                    imageVector = if (method.resolvedType() == PayoutType.UPI) {
                                        Icons.Default.QrCode2
                                    } else {
                                        Icons.Default.AccountBalance
                                    },
                                    contentDescription = null,
                                    tint = cs.primary
                                )
                            }
                            Spacer(modifier = Modifier.width(12.dp))
                            Column(modifier = Modifier.weight(1f)) {
                                Text(
                                    text = "${method.label}${if (method.primaryMethod) " • Primary" else ""}",
                                    style = MaterialTheme.typography.titleSmall,
                                    color = cs.onSurface
                                )
                                Text(
                                    text = method.holderName,
                                    style = MaterialTheme.typography.bodySmall,
                                    color = cs.onSurfaceVariant
                                )
                                Text(
                                    text = method.formattedSummary(),
                                    style = MaterialTheme.typography.bodySmall,
                                    color = cs.primary
                                )
                            }
                            IconButton(
                                enabled = !isBusy,
                                onClick = { onDeletePayoutMethod(method.id) },
                                modifier = Modifier.testTag("delete_payout_${method.id}")
                            ) {
                                Icon(
                                    imageVector = Icons.Default.DeleteOutline,
                                    contentDescription = "Delete payout method",
                                    tint = cs.error
                                )
                            }
                        }
                    }
                }
            }

            // Sign Out Action
            item {
                Spacer(modifier = Modifier.height(4.dp))
                OutlinedButton(
                    onClick = onSignOut,
                    colors = ButtonDefaults.outlinedButtonColors(contentColor = cs.error),
                    border = BorderStroke(1.dp, cs.error.copy(alpha = 0.5f)),
                    shape = RoundedCornerShape(14.dp),
                    modifier = Modifier
                        .fillMaxWidth()
                        .height(52.dp)
                        .testTag("profile_sign_out_button")
                ) {
                    Icon(Icons.AutoMirrored.Filled.Logout, contentDescription = null)
                    Spacer(modifier = Modifier.width(8.dp))
                    Text("Sign Out", style = MaterialTheme.typography.titleSmall)
                }
            }

            item { Spacer(modifier = Modifier.height(16.dp)) }
        }
    }
}
