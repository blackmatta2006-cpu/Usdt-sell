package com.example.ui.screens

import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.Image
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
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.Cancel
import androidx.compose.material.icons.filled.ReceiptLong
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.FilterChip
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.ModalBottomSheet
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.material3.rememberModalBottomSheetState
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.dp
import com.example.R
import com.example.data.OrderStatus
import com.example.data.SellOrder
import com.example.ui.components.CopyableMonoBox
import com.example.ui.components.OrderProgressStrip
import com.example.ui.components.OrderStatusBadge
import com.example.ui.components.formatInr
import com.example.ui.components.formatTimestamp
import com.example.ui.components.formatUsdt
import com.example.ui.theme.JetBrainsMonoFontFamily
import com.example.ui.theme.LocalSwapDeskColors

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun OrdersScreen(
    orders: List<SellOrder>,
    isBusy: Boolean,
    onCancelOrder: (String) -> Unit,
    onGoToSell: () -> Unit,
    onShowMessage: (String) -> Unit
) {
    var selectedFilter by remember { mutableStateOf<OrderStatus?>(null) }
    var selectedOrder by remember { mutableStateOf<SellOrder?>(null) }
    var pendingCancelOrderId by remember { mutableStateOf<String?>(null) }

    val filteredOrders = remember(orders, selectedFilter) {
        if (selectedFilter == null) orders else orders.filter { it.resolvedStatus() == selectedFilter }
    }

    val cs = MaterialTheme.colorScheme
    val ext = LocalSwapDeskColors.current

    if (pendingCancelOrderId != null) {
        AlertDialog(
            onDismissRequest = { pendingCancelOrderId = null },
            title = { Text("Cancel Sell Order?") },
            text = {
                Text(
                    "Only cancel if you have not yet transferred USDT or if you need to submit a corrected order.",
                    style = MaterialTheme.typography.bodyMedium
                )
            },
            confirmButton = {
                Button(
                    colors = ButtonDefaults.buttonColors(containerColor = cs.error),
                    onClick = {
                        val id = pendingCancelOrderId!!
                        pendingCancelOrderId = null
                        selectedOrder = null
                        onCancelOrder(id)
                    },
                    modifier = Modifier.testTag("confirm_cancel_order_button")
                ) {
                    Text("Cancel Order")
                }
            },
            dismissButton = {
                TextButton(onClick = { pendingCancelOrderId = null }) {
                    Text("Keep Order")
                }
            }
        )
    }

    if (selectedOrder != null) {
        val order = orders.firstOrNull { it.id == selectedOrder!!.id } ?: selectedOrder!!
        ModalBottomSheet(
            onDismissRequest = { selectedOrder = null },
            sheetState = rememberModalBottomSheetState(skipPartiallyExpanded = true),
            containerColor = cs.surface
        ) {
            Column(
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(horizontal = 20.dp)
                    .padding(bottom = 28.dp),
                verticalArrangement = Arrangement.spacedBy(14.dp)
            ) {
                Row(
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.SpaceBetween,
                    modifier = Modifier.fillMaxWidth()
                ) {
                    Column {
                        Text(
                            text = "Order #${order.id.take(8).uppercase()}",
                            style = MaterialTheme.typography.titleLarge,
                            fontFamily = JetBrainsMonoFontFamily
                        )
                        Text(
                            text = formatTimestamp(order.createdAt),
                            style = MaterialTheme.typography.bodySmall,
                            color = cs.onSurfaceVariant
                        )
                    }
                    OrderStatusBadge(order.resolvedStatus())
                }

                OrderProgressStrip(order.resolvedStatus())

                Surface(
                    color = cs.surfaceVariant.copy(alpha = 0.6f),
                    shape = RoundedCornerShape(16.dp),
                    modifier = Modifier.fillMaxWidth()
                ) {
                    Column(
                        modifier = Modifier.padding(14.dp),
                        verticalArrangement = Arrangement.spacedBy(8.dp)
                    ) {
                        DetailRow("Sold Amount", "${formatUsdt(order.amountUsdt)} USDT (${order.network})")
                        DetailRow("Locked Rate", "${formatInr(order.rateInr)} / USDT")
                        DetailRow("INR Payout", formatInr(order.totalInr), highlight = true)
                        HorizontalDivider(color = cs.outline.copy(alpha = 0.4f))
                        DetailRow("Beneficiary", order.payoutHolderName)
                        DetailRow("Destination", order.payoutSummary)
                    }
                }

                CopyableMonoBox(
                    label = "Transaction Hash (TXID)",
                    value = order.txHash,
                    onCopied = onShowMessage,
                    testTag = "detail_copy_txid"
                )

                if (order.utrNumber.isNotBlank()) {
                    CopyableMonoBox(
                        label = "Settlement UTR / UPI Ref",
                        value = order.utrNumber,
                        onCopied = onShowMessage,
                        testTag = "detail_copy_utr"
                    )
                }

                if (order.adminNote.isNotBlank()) {
                    Surface(
                        color = if (order.resolvedStatus() == OrderStatus.REJECTED) {
                            cs.errorContainer
                        } else {
                            ext.infoContainer
                        },
                        shape = RoundedCornerShape(12.dp),
                        modifier = Modifier.fillMaxWidth()
                    ) {
                        Column(modifier = Modifier.padding(12.dp)) {
                            Text(
                                text = "Desk Note",
                                style = MaterialTheme.typography.labelMedium,
                                color = cs.onSurface
                            )
                            Spacer(modifier = Modifier.height(2.dp))
                            Text(
                                text = order.adminNote,
                                style = MaterialTheme.typography.bodySmall,
                                color = cs.onSurface
                            )
                        }
                    }
                }

                if (order.resolvedStatus() == OrderStatus.PENDING) {
                    OutlinedButton(
                        enabled = !isBusy,
                        onClick = { pendingCancelOrderId = order.id },
                        colors = ButtonDefaults.outlinedButtonColors(contentColor = cs.error),
                        border = BorderStroke(1.dp, cs.error.copy(alpha = 0.6f)),
                        modifier = Modifier
                            .fillMaxWidth()
                            .height(50.dp)
                            .testTag("cancel_pending_order_button")
                    ) {
                        Icon(Icons.Default.Cancel, contentDescription = null, modifier = Modifier.size(18.dp))
                        Spacer(modifier = Modifier.width(8.dp))
                        Text("Cancel Order")
                    }
                }
            }
        }
    }

    Box(modifier = Modifier.fillMaxSize(), contentAlignment = Alignment.TopCenter) {
        Column(
            modifier = Modifier
                .fillMaxSize()
                .widthIn(max = 640.dp)
        ) {
            // Status Filter Bar
            Row(
                horizontalArrangement = Arrangement.spacedBy(8.dp),
                modifier = Modifier
                    .fillMaxWidth()
                    .horizontalScroll(rememberScrollState())
                    .padding(horizontal = 16.dp, vertical = 10.dp)
            ) {
                FilterChip(
                    selected = selectedFilter == null,
                    onClick = { selectedFilter = null },
                    label = { Text("All (${orders.size})") },
                    modifier = Modifier.testTag("orders_filter_all")
                )
                OrderStatus.entries.forEach { st ->
                    val count = orders.count { it.resolvedStatus() == st }
                    FilterChip(
                        selected = selectedFilter == st,
                        onClick = { selectedFilter = st },
                        label = { Text("${st.label} ($count)") },
                        modifier = Modifier.testTag("orders_filter_${st.code.lowercase()}")
                    )
                }
            }

            if (filteredOrders.isEmpty()) {
                Column(
                    modifier = Modifier
                        .fillMaxSize()
                        .padding(horizontal = 28.dp),
                    horizontalAlignment = Alignment.CenterHorizontally,
                    verticalArrangement = Arrangement.Center
                ) {
                    Image(
                        painter = painterResource(id = R.drawable.img_empty_orders_1796496945245),
                        contentDescription = "No sell orders yet",
                        contentScale = ContentScale.Crop,
                        modifier = Modifier
                            .size(width = 210.dp, height = 156.dp)
                            .clip(RoundedCornerShape(22.dp))
                    )
                    Spacer(modifier = Modifier.height(18.dp))
                    Text(
                        text = if (selectedFilter == null) "No Sell Orders Yet" else "No ${selectedFilter!!.label} Orders",
                        style = MaterialTheme.typography.headlineSmall,
                        color = cs.onBackground
                    )
                    Spacer(modifier = Modifier.height(6.dp))
                    Text(
                        text = "Create your first USDT sell order to lock live INR rates and track instant settlement UTRs here.",
                        style = MaterialTheme.typography.bodyMedium,
                        color = cs.onSurfaceVariant,
                        textAlign = TextAlign.Center
                    )
                    if (selectedFilter == null) {
                        Spacer(modifier = Modifier.height(18.dp))
                        Button(
                            onClick = onGoToSell,
                            shape = RoundedCornerShape(14.dp),
                            modifier = Modifier.height(48.dp).testTag("empty_start_selling_button")
                        ) {
                            Text("Sell USDT Now")
                        }
                    }
                }
            } else {
                LazyColumn(
                    contentPadding = PaddingValues(horizontal = 16.dp, vertical = 8.dp),
                    verticalArrangement = Arrangement.spacedBy(12.dp),
                    modifier = Modifier.fillMaxSize()
                ) {
                    items(filteredOrders, key = { it.id }) { order ->
                        OrderCard(
                            order = order,
                            onClick = { selectedOrder = order }
                        )
                    }
                    item { Spacer(modifier = Modifier.height(16.dp)) }
                }
            }
        }
    }
}

@Composable
private fun OrderCard(
    order: SellOrder,
    onClick: () -> Unit
) {
    val cs = MaterialTheme.colorScheme
    val ext = LocalSwapDeskColors.current
    Surface(
        color = cs.surface,
        shape = RoundedCornerShape(18.dp),
        border = BorderStroke(1.dp, cs.outline.copy(alpha = 0.6f)),
        modifier = Modifier
            .fillMaxWidth()
            .clickable(onClick = onClick)
            .testTag("order_card_${order.id}")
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
                Row(verticalAlignment = Alignment.CenterVertically) {
                    Icon(
                        imageVector = Icons.Default.ReceiptLong,
                        contentDescription = null,
                        tint = cs.primary,
                        modifier = Modifier.size(18.dp)
                    )
                    Spacer(modifier = Modifier.width(6.dp))
                    Text(
                        text = "#${order.id.take(8).uppercase()} • ${order.network}",
                        style = MaterialTheme.typography.labelSmall,
                        color = cs.onSurfaceVariant
                    )
                }
                OrderStatusBadge(order.resolvedStatus())
            }

            Row(
                verticalAlignment = Alignment.Bottom,
                horizontalArrangement = Arrangement.SpaceBetween,
                modifier = Modifier.fillMaxWidth()
            ) {
                Column {
                    Text(
                        text = "${formatUsdt(order.amountUsdt)} USDT",
                        style = MaterialTheme.typography.titleLarge,
                        color = cs.onSurface,
                        fontWeight = FontWeight.Bold
                    )
                    Text(
                        text = "@ ${formatInr(order.rateInr)} / USDT",
                        style = MaterialTheme.typography.bodySmall,
                        color = cs.onSurfaceVariant
                    )
                }
                Column(horizontalAlignment = Alignment.End) {
                    Text(
                        text = formatInr(order.totalInr),
                        style = MaterialTheme.typography.titleLarge,
                        color = ext.gold,
                        fontWeight = FontWeight.Bold
                    )
                    Text(
                        text = order.payoutType,
                        style = MaterialTheme.typography.labelSmall,
                        color = cs.onSurfaceVariant
                    )
                }
            }

            if (order.utrNumber.isNotBlank()) {
                Surface(
                    color = ext.successContainer,
                    shape = RoundedCornerShape(10.dp),
                    modifier = Modifier.fillMaxWidth()
                ) {
                    Text(
                        text = "UTR: ${order.utrNumber}",
                        style = MaterialTheme.typography.labelSmall,
                        color = ext.success,
                        modifier = Modifier.padding(horizontal = 10.dp, vertical = 6.dp)
                    )
                }
            }

            Row(
                horizontalArrangement = Arrangement.SpaceBetween,
                modifier = Modifier.fillMaxWidth()
            ) {
                Text(
                    text = formatTimestamp(order.createdAt),
                    style = MaterialTheme.typography.bodySmall,
                    color = cs.onSurfaceVariant
                )
                Text(
                    text = "Tap for details",
                    style = MaterialTheme.typography.labelMedium,
                    color = cs.primary
                )
            }
        }
    }
}

@Composable
private fun DetailRow(label: String, value: String, highlight: Boolean = false) {
    val cs = MaterialTheme.colorScheme
    val ext = LocalSwapDeskColors.current
    Row(
        horizontalArrangement = Arrangement.SpaceBetween,
        verticalAlignment = Alignment.CenterVertically,
        modifier = Modifier.fillMaxWidth()
    ) {
        Text(
            text = label,
            style = MaterialTheme.typography.bodySmall,
            color = cs.onSurfaceVariant
        )
        Spacer(modifier = Modifier.width(12.dp))
        Text(
            text = value,
            style = if (highlight) MaterialTheme.typography.titleMedium else MaterialTheme.typography.bodyMedium,
            color = if (highlight) ext.gold else cs.onSurface,
            fontWeight = if (highlight) FontWeight.Bold else FontWeight.Medium,
            textAlign = TextAlign.End
        )
    }
}
