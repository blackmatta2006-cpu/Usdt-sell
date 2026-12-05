package com.example.ui.screens

import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.navigationBarsPadding
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.statusBarsPadding
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.layout.widthIn
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.Logout
import androidx.compose.material.icons.filled.CardGiftcard
import androidx.compose.material.icons.filled.Person
import androidx.compose.material.icons.filled.Phone
import androidx.compose.material.icons.filled.QrCode2
import androidx.compose.material.icons.filled.VerifiedUser
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.input.KeyboardCapitalization
import androidx.compose.ui.text.input.KeyboardType
import androidx.compose.ui.unit.dp
import com.example.R

@Composable
fun SignUpProfileScreen(
    defaultName: String,
    email: String,
    isBusy: Boolean,
    onCompleteSignUp: (fullName: String, phone: String, referralCode: String?, initialUpiId: String?) -> Unit,
    onSignOut: () -> Unit
) {
    var fullName by remember(defaultName) { mutableStateOf(defaultName) }
    var phone by remember { mutableStateOf("") }
    var initialUpi by remember { mutableStateOf("") }
    var referralCode by remember { mutableStateOf("") }
    var errorText by remember { mutableStateOf<String?>(null) }

    val cs = MaterialTheme.colorScheme

    Box(
        modifier = Modifier
            .fillMaxSize()
            .background(cs.background)
            .statusBarsPadding()
            .navigationBarsPadding(),
        contentAlignment = Alignment.TopCenter
    ) {
        Column(
            modifier = Modifier
                .fillMaxSize()
                .widthIn(max = 560.dp)
                .verticalScroll(rememberScrollState())
                .padding(horizontal = 20.dp, vertical = 16.dp),
            verticalArrangement = Arrangement.spacedBy(16.dp)
        ) {
            Row(
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.SpaceBetween,
                modifier = Modifier.fillMaxWidth()
            ) {
                Row(verticalAlignment = Alignment.CenterVertically) {
                    Icon(
                        imageVector = Icons.Default.VerifiedUser,
                        contentDescription = null,
                        tint = cs.primary,
                        modifier = Modifier.size(24.dp)
                    )
                    Spacer(modifier = Modifier.width(8.dp))
                    Text(
                        text = "Seller Onboarding",
                        style = MaterialTheme.typography.titleMedium,
                        color = cs.primary
                    )
                }
                IconButton(
                    onClick = onSignOut,
                    modifier = Modifier.testTag("signup_sign_out_button")
                ) {
                    Icon(
                        imageVector = Icons.AutoMirrored.Filled.Logout,
                        contentDescription = stringResource(R.string.sign_out),
                        tint = cs.onSurfaceVariant
                    )
                }
            }

            Column {
                Text(
                    text = stringResource(R.string.complete_signup_title),
                    style = MaterialTheme.typography.headlineMedium,
                    color = cs.onBackground
                )
                Spacer(modifier = Modifier.height(6.dp))
                Text(
                    text = stringResource(R.string.complete_signup_subtitle),
                    style = MaterialTheme.typography.bodyMedium,
                    color = cs.onSurfaceVariant
                )
            }

            Surface(
                color = cs.surface,
                shape = RoundedCornerShape(20.dp),
                border = BorderStroke(1.dp, cs.outline.copy(alpha = 0.6f)),
                modifier = Modifier.fillMaxWidth()
            ) {
                Column(
                    modifier = Modifier.padding(18.dp),
                    verticalArrangement = Arrangement.spacedBy(14.dp)
                ) {
                    Surface(
                        color = cs.surfaceVariant.copy(alpha = 0.6f),
                        shape = RoundedCornerShape(12.dp),
                        modifier = Modifier.fillMaxWidth()
                    ) {
                        Column(modifier = Modifier.padding(12.dp)) {
                            Text(
                                text = "Google Account Verified",
                                style = MaterialTheme.typography.labelMedium,
                                color = cs.primary
                            )
                            Text(
                                text = email.ifBlank { "Authenticated via Google" },
                                style = MaterialTheme.typography.bodyMedium,
                                color = cs.onSurface
                            )
                        }
                    }

                    OutlinedTextField(
                        value = fullName,
                        onValueChange = {
                            fullName = it
                            errorText = null
                        },
                        label = { Text("Full Legal Name *") },
                        leadingIcon = { Icon(Icons.Default.Person, contentDescription = null) },
                        singleLine = true,
                        keyboardOptions = KeyboardOptions(capitalization = KeyboardCapitalization.Words),
                        modifier = Modifier.fillMaxWidth().testTag("signup_name_input")
                    )

                    OutlinedTextField(
                        value = phone,
                        onValueChange = {
                            phone = it.filter { ch -> ch.isDigit() || ch == '+' }.take(15)
                            errorText = null
                        },
                        label = { Text("Mobile Number (WhatsApp / SMS) *") },
                        placeholder = { Text("+91 9876543210") },
                        leadingIcon = { Icon(Icons.Default.Phone, contentDescription = null) },
                        singleLine = true,
                        keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Phone),
                        modifier = Modifier.fillMaxWidth().testTag("signup_phone_input")
                    )

                    OutlinedTextField(
                        value = initialUpi,
                        onValueChange = {
                            initialUpi = it
                            errorText = null
                        },
                        label = { Text("Default UPI ID (Optional)") },
                        placeholder = { Text("yourname@okhdfcbank") },
                        leadingIcon = { Icon(Icons.Default.QrCode2, contentDescription = null) },
                        singleLine = true,
                        supportingText = { Text("You can add multiple UPI & Bank accounts later.") },
                        modifier = Modifier.fillMaxWidth().testTag("signup_upi_input")
                    )

                    OutlinedTextField(
                        value = referralCode,
                        onValueChange = { referralCode = it.uppercase().take(32) },
                        label = { Text("Referral Code (Optional)") },
                        leadingIcon = { Icon(Icons.Default.CardGiftcard, contentDescription = null) },
                        singleLine = true,
                        keyboardOptions = KeyboardOptions(capitalization = KeyboardCapitalization.Characters),
                        modifier = Modifier.fillMaxWidth().testTag("signup_referral_input")
                    )

                    if (errorText != null) {
                        Text(
                            text = errorText!!,
                            style = MaterialTheme.typography.bodySmall,
                            color = cs.error
                        )
                    }

                    Button(
                        enabled = !isBusy,
                        onClick = {
                            val cleanName = fullName.trim()
                            val cleanPhone = phone.trim()
                            val cleanUpi = initialUpi.trim()
                            if (cleanName.length < 2) {
                                errorText = "Please enter your full name (at least 2 characters)."
                                return@Button
                            }
                            if (cleanPhone.length < 6) {
                                errorText = "Please enter a valid mobile number."
                                return@Button
                            }
                            if (cleanUpi.isNotEmpty() && !cleanUpi.contains("@")) {
                                errorText = "UPI ID must contain '@' (e.g. name@upi) or leave blank."
                                return@Button
                            }
                            onCompleteSignUp(
                                cleanName,
                                cleanPhone,
                                referralCode.trim().takeIf { it.isNotEmpty() },
                                cleanUpi.takeIf { it.isNotEmpty() }
                            )
                        },
                        shape = RoundedCornerShape(14.dp),
                        colors = ButtonDefaults.buttonColors(
                            containerColor = cs.primary,
                            contentColor = cs.onPrimary
                        ),
                        modifier = Modifier
                            .fillMaxWidth()
                            .height(54.dp)
                            .testTag("complete_signup_button")
                    ) {
                        if (isBusy) {
                            CircularProgressIndicator(
                                modifier = Modifier.size(22.dp),
                                color = cs.onPrimary,
                                strokeWidth = 2.dp
                            )
                        } else {
                            Text(
                                text = "Create Seller Account",
                                style = MaterialTheme.typography.titleMedium,
                                fontWeight = FontWeight.Bold
                            )
                        }
                    }
                }
            }
        }
    }
}
