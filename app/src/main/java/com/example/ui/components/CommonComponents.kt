package com.example.ui.components

import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.AccountBalance
import androidx.compose.material.icons.filled.CheckCircle
import androidx.compose.material.icons.filled.ContentCopy
import androidx.compose.material.icons.filled.ErrorOutline
import androidx.compose.material.icons.filled.QrCode2
import androidx.compose.material.icons.filled.Schedule
import androidx.compose.material.icons.filled.Verified
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.Checkbox
import androidx.compose.material3.FilterChip
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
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
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.platform.LocalClipboardManager
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.AnnotatedString
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.input.KeyboardCapitalization
import androidx.compose.ui.text.input.KeyboardType
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import com.example.data.AccountStatus
import com.example.data.KycStatus
import com.example.data.OrderStatus
import com.example.data.PayoutType
import com.example.ui.theme.JetBrainsMonoFontFamily
import com.example.ui.theme.LocalSwapDeskColors
import com.google.firebase.Timestamp
import java.text.NumberFormat
import java.text.SimpleDateFormat
import java.util.Date
import java.util.Locale

fun formatInr(amount: Double): String {
    val formatter = NumberFormat.getCurrencyInstance(Locale("en", "IN"))
    formatter.maximumFractionDigits = 2
    formatter.minimumFractionDigits = 2
    return formatter.format(amount)
}

fun formatUsdt(amount: Double): String {
    return if (amount % 1.0 == 0.0) {
        String.format(Locale.US, "%,.0f", amount)
    } else {
        String.format(Locale.US, "%,.2f", amount)
    }
}

fun formatTimestamp(timestamp: Timestamp?): String {
    val date = timestamp?.toDate() ?: Date()
    val fmt = SimpleDateFormat("dd MMM yyyy, hh:mm a", Locale.getDefault())
    return fmt.format(date)
}

@Composable
fun StatusPill(
    label: String,
    containerColor: Color,
    contentColor: Color,
    modifier: Modifier = Modifier,
    icon: ImageVector? = null
) {
    Surface(
        color = containerColor,
        contentColor = contentColor,
        shape = RoundedCornerShape(50),
        border = BorderStroke(1.dp, contentColor.copy(alpha = 0.25f)),
        modifier = modifier
    ) {
        Row(
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.spacedBy(5.dp),
            modifier = Modifier.padding(horizontal = 10.dp, vertical = 5.dp)
        ) {
            if (icon != null) {
                Icon(
                    imageVector = icon,
                    contentDescription = null,
                    modifier = Modifier.size(13.dp)
                )
            }
            Text(
                text = label.uppercase(Locale.US),
                style = MaterialTheme.typography.labelSmall,
                fontWeight = FontWeight.SemiBold,
                maxLines = 1
            )
        }
    }
}

@Composable
fun OrderStatusBadge(status: OrderStatus, modifier: Modifier = Modifier) {
    val ext = LocalSwapDeskColors.current
    val cs = MaterialTheme.colorScheme
    val (bg, fg, icon) = when (status) {
        OrderStatus.PENDING -> Triple(ext.goldContainer, ext.gold, Icons.Default.Schedule)
        OrderStatus.VERIFYING -> Triple(ext.infoContainer, ext.info, Icons.Default.Verified)
        OrderStatus.PAID -> Triple(ext.successContainer, ext.success, Icons.Default.CheckCircle)
        OrderStatus.REJECTED -> Triple(cs.errorContainer, cs.error, Icons.Default.ErrorOutline)
        OrderStatus.CANCELLED -> Triple(cs.surfaceVariant, cs.onSurfaceVariant, Icons.Default.ErrorOutline)
    }
    StatusPill(label = status.label, containerColor = bg, contentColor = fg, icon = icon, modifier = modifier)
}

@Composable
fun KycStatusBadge(status: KycStatus, modifier: Modifier = Modifier) {
    val ext = LocalSwapDeskColors.current
    val cs = MaterialTheme.colorScheme
    val (bg, fg) = when (status) {
        KycStatus.VERIFIED -> ext.successContainer to ext.success
        KycStatus.PENDING -> ext.goldContainer to ext.gold
        KycStatus.REJECTED -> cs.errorContainer to cs.error
    }
    StatusPill(label = status.label, containerColor = bg, contentColor = fg, modifier = modifier)
}

@Composable
fun AccountStatusBadge(status: AccountStatus, modifier: Modifier = Modifier) {
    val ext = LocalSwapDeskColors.current
    val cs = MaterialTheme.colorScheme
    val (bg, fg) = when (status) {
        AccountStatus.ACTIVE -> ext.successContainer to ext.success
        AccountStatus.FROZEN -> cs.errorContainer to cs.error
    }
    StatusPill(label = status.label, containerColor = bg, contentColor = fg, modifier = modifier)
}

@Composable
fun CopyableMonoBox(
    label: String,
    value: String,
    onCopied: (String) -> Unit,
    modifier: Modifier = Modifier,
    testTag: String = "copy_box"
) {
    val clipboard = LocalClipboardManager.current
    val cs = MaterialTheme.colorScheme
    Column(
        modifier = modifier
            .fillMaxWidth()
            .clip(RoundedCornerShape(14.dp))
            .background(cs.surfaceVariant.copy(alpha = 0.7f))
            .border(1.dp, cs.outline.copy(alpha = 0.7f), RoundedCornerShape(14.dp))
            .clickable {
                clipboard.setText(AnnotatedString(value))
                onCopied("$label copied")
            }
            .padding(horizontal = 14.dp, vertical = 10.dp)
            .testTag(testTag)
    ) {
        Row(
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.SpaceBetween,
            modifier = Modifier.fillMaxWidth()
        ) {
            Text(
                text = label,
                style = MaterialTheme.typography.labelMedium,
                color = cs.onSurfaceVariant
            )
            IconButton(
                onClick = {
                    clipboard.setText(AnnotatedString(value))
                    onCopied("$label copied")
                },
                modifier = Modifier.size(36.dp)
            ) {
                Icon(
                    imageVector = Icons.Default.ContentCopy,
                    contentDescription = "Copy $label",
                    tint = cs.primary,
                    modifier = Modifier.size(18.dp)
                )
            }
        }
        Text(
            text = value,
            style = MaterialTheme.typography.bodyMedium.copy(fontFamily = JetBrainsMonoFontFamily),
            color = cs.onSurface,
            maxLines = 2,
            overflow = TextOverflow.Ellipsis
        )
    }
}

@Composable
fun KpiMetricCard(
    title: String,
    value: String,
    accentColor: Color,
    modifier: Modifier = Modifier,
    subtitle: String? = null
) {
    val cs = MaterialTheme.colorScheme
    Surface(
        color = cs.surface,
        shape = RoundedCornerShape(18.dp),
        border = BorderStroke(1.dp, cs.outline.copy(alpha = 0.6f)),
        modifier = modifier
    ) {
        Column(modifier = Modifier.padding(14.dp)) {
            Row(verticalAlignment = Alignment.CenterVertically) {
                Box(
                    modifier = Modifier
                        .size(8.dp)
                        .clip(CircleShape)
                        .background(accentColor)
                )
                Spacer(modifier = Modifier.width(6.dp))
                Text(
                    text = title,
                    style = MaterialTheme.typography.labelMedium,
                    color = cs.onSurfaceVariant,
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis
                )
            }
            Spacer(modifier = Modifier.height(8.dp))
            Text(
                text = value,
                style = MaterialTheme.typography.titleLarge,
                color = cs.onSurface,
                fontWeight = FontWeight.Bold,
                maxLines = 1,
                overflow = TextOverflow.Ellipsis
            )
            if (subtitle != null) {
                Spacer(modifier = Modifier.height(2.dp))
                Text(
                    text = subtitle,
                    style = MaterialTheme.typography.bodySmall,
                    color = cs.onSurfaceVariant,
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis
                )
            }
        }
    }
}

@Composable
fun OrderProgressStrip(status: OrderStatus, modifier: Modifier = Modifier) {
    val cs = MaterialTheme.colorScheme
    val ext = LocalSwapDeskColors.current
    val stepIndex = when (status) {
        OrderStatus.PENDING -> 0
        OrderStatus.VERIFYING -> 1
        OrderStatus.PAID -> 2
        OrderStatus.REJECTED, OrderStatus.CANCELLED -> -1
    }
    if (stepIndex < 0) return

    val steps = listOf("Submitted", "Verifying TX", "INR Paid")
    Row(
        modifier = modifier.fillMaxWidth(),
        verticalAlignment = Alignment.CenterVertically,
        horizontalArrangement = Arrangement.SpaceBetween
    ) {
        steps.forEachIndexed { idx, label ->
            val reached = idx <= stepIndex
            Row(verticalAlignment = Alignment.CenterVertically) {
                Box(
                    contentAlignment = Alignment.Center,
                    modifier = Modifier
                        .size(20.dp)
                        .clip(CircleShape)
                        .background(if (reached) ext.success else cs.surfaceVariant)
                ) {
                    Text(
                        text = "${idx + 1}",
                        style = MaterialTheme.typography.labelSmall,
                        color = if (reached) cs.onPrimary else cs.onSurfaceVariant
                    )
                }
                Spacer(modifier = Modifier.width(5.dp))
                Text(
                    text = label,
                    style = MaterialTheme.typography.bodySmall,
                    color = if (reached) cs.onSurface else cs.onSurfaceVariant,
                    fontWeight = if (reached) FontWeight.SemiBold else FontWeight.Normal
                )
            }
            if (idx < steps.lastIndex) {
                Box(
                    modifier = Modifier
                        .weight(1f)
                        .padding(horizontal = 6.dp)
                        .height(2.dp)
                        .background(if (idx < stepIndex) ext.success else cs.outline)
                )
            }
        }
    }
}

@Composable
fun AddPayoutMethodDialog(
    defaultHolderName: String,
    isBusy: Boolean,
    onDismiss: () -> Unit,
    onSave: (
        type: PayoutType,
        label: String,
        holderName: String,
        upiId: String?,
        bankName: String?,
        accountNumber: String?,
        ifscCode: String?,
        primaryMethod: Boolean
    ) -> Unit
) {
    var selectedType by remember { mutableStateOf(PayoutType.UPI) }
    var label by remember { mutableStateOf("Primary UPI") }
    var holderName by remember { mutableStateOf(defaultHolderName) }
    var upiId by remember { mutableStateOf("") }
    var bankName by remember { mutableStateOf("") }
    var accountNumber by remember { mutableStateOf("") }
    var ifscCode by remember { mutableStateOf("") }
    var isPrimary by remember { mutableStateOf(true) }
    var validationError by remember { mutableStateOf<String?>(null) }

    AlertDialog(
        onDismissRequest = onDismiss,
        title = {
            Text(
                text = "Add Payout Account",
                style = MaterialTheme.typography.headlineSmall
            )
        },
        text = {
            Column(verticalArrangement = Arrangement.spacedBy(10.dp)) {
                Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                    FilterChip(
                        selected = selectedType == PayoutType.UPI,
                        onClick = {
                            selectedType = PayoutType.UPI
                            if (label == "Primary Bank") label = "Primary UPI"
                            validationError = null
                        },
                        label = { Text("UPI ID") },
                        leadingIcon = {
                            Icon(Icons.Default.QrCode2, contentDescription = null, modifier = Modifier.size(16.dp))
                        },
                        modifier = Modifier.testTag("payout_type_upi_chip")
                    )
                    FilterChip(
                        selected = selectedType == PayoutType.BANK,
                        onClick = {
                            selectedType = PayoutType.BANK
                            if (label == "Primary UPI") label = "Primary Bank"
                            validationError = null
                        },
                        label = { Text("Bank IMPS") },
                        leadingIcon = {
                            Icon(Icons.Default.AccountBalance, contentDescription = null, modifier = Modifier.size(16.dp))
                        },
                        modifier = Modifier.testTag("payout_type_bank_chip")
                    )
                }

                OutlinedTextField(
                    value = label,
                    onValueChange = { label = it },
                    label = { Text("Account Nickname") },
                    singleLine = true,
                    modifier = Modifier.fillMaxWidth().testTag("payout_label_input")
                )

                OutlinedTextField(
                    value = holderName,
                    onValueChange = { holderName = it },
                    label = { Text("Beneficiary Full Name") },
                    singleLine = true,
                    modifier = Modifier.fillMaxWidth().testTag("payout_holder_input")
                )

                if (selectedType == PayoutType.UPI) {
                    OutlinedTextField(
                        value = upiId,
                        onValueChange = { upiId = it },
                        label = { Text("UPI ID (e.g. name@okaxis)") },
                        singleLine = true,
                        modifier = Modifier.fillMaxWidth().testTag("payout_upi_input")
                    )
                } else {
                    OutlinedTextField(
                        value = bankName,
                        onValueChange = { bankName = it },
                        label = { Text("Bank Name (e.g. HDFC Bank)") },
                        singleLine = true,
                        modifier = Modifier.fillMaxWidth().testTag("payout_bank_name_input")
                    )
                    OutlinedTextField(
                        value = accountNumber,
                        onValueChange = { accountNumber = it.filter { ch -> ch.isDigit() } },
                        label = { Text("Account Number") },
                        singleLine = true,
                        keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Number),
                        modifier = Modifier.fillMaxWidth().testTag("payout_account_input")
                    )
                    OutlinedTextField(
                        value = ifscCode,
                        onValueChange = { ifscCode = it.uppercase() },
                        label = { Text("IFSC Code (e.g. HDFC0001234)") },
                        singleLine = true,
                        keyboardOptions = KeyboardOptions(capitalization = KeyboardCapitalization.Characters),
                        modifier = Modifier.fillMaxWidth().testTag("payout_ifsc_input")
                    )
                }

                Row(
                    verticalAlignment = Alignment.CenterVertically,
                    modifier = Modifier.clickable { isPrimary = !isPrimary }
                ) {
                    Checkbox(checked = isPrimary, onCheckedChange = { isPrimary = it })
                    Text("Set as primary payout method", style = MaterialTheme.typography.bodyMedium)
                }

                if (validationError != null) {
                    Text(
                        text = validationError!!,
                        style = MaterialTheme.typography.bodySmall,
                        color = MaterialTheme.colorScheme.error
                    )
                }
            }
        },
        confirmButton = {
            Button(
                enabled = !isBusy,
                onClick = {
                    val cleanLabel = label.trim()
                    val cleanHolder = holderName.trim()
                    if (cleanLabel.isEmpty() || cleanHolder.length < 2) {
                        validationError = "Please enter nickname and full holder name."
                        return@Button
                    }
                    if (selectedType == PayoutType.UPI) {
                        if (!upiId.trim().contains("@") || upiId.trim().length < 4) {
                            validationError = "Enter a valid UPI ID containing '@'."
                            return@Button
                        }
                    } else {
                        if (bankName.trim().length < 2 || accountNumber.trim().length < 6 || ifscCode.trim().length < 4) {
                            validationError = "Fill valid Bank Name, Account Number, and IFSC."
                            return@Button
                        }
                    }
                    onSave(
                        selectedType,
                        cleanLabel,
                        cleanHolder,
                        upiId.trim().takeIf { selectedType == PayoutType.UPI },
                        bankName.trim().takeIf { selectedType == PayoutType.BANK },
                        accountNumber.trim().takeIf { selectedType == PayoutType.BANK },
                        ifscCode.trim().uppercase().takeIf { selectedType == PayoutType.BANK },
                        isPrimary
                    )
                },
                colors = ButtonDefaults.buttonColors(containerColor = MaterialTheme.colorScheme.primary),
                modifier = Modifier.testTag("save_payout_method_button")
            ) {
                Text("Save Account")
            }
        },
        dismissButton = {
            TextButton(onClick = onDismiss) {
                Text("Cancel")
            }
        }
    )
}
