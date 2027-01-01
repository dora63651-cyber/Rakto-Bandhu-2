package com.example.contributions

import android.content.ClipData
import android.content.ClipboardManager
import android.content.Context
import android.widget.Toast
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.outlined.AccountBalanceWallet
import androidx.compose.material.icons.outlined.Add
import androidx.compose.material.icons.outlined.ContentCopy
import androidx.compose.material.icons.outlined.Payments
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.text.font.FontFamily
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.input.KeyboardType
import androidx.compose.ui.unit.dp
import com.example.data.AppSettingEntity
import com.example.data.ContributionEntity
import com.example.data.UserEntity
import com.example.domain.ContributionStatus
import com.example.domain.LocalAppLanguage
import com.example.domain.SecurityConfig
import com.example.domain.tr
import com.example.ui.components.*
import com.example.ui.theme.*
import com.example.utils.formatDateTime

@Composable
fun ContributionsContent(
    currentUser: UserEntity,
    isAdmin: Boolean,
    contributions: List<ContributionEntity>,
    appSettings: List<AppSettingEntity> = emptyList(),
    onSubmit: (ContributionEntity) -> Unit,
    onUpdateStatus: (String, ContributionStatus) -> Unit
) {
    val lang = LocalAppLanguage.current
    val context = LocalContext.current
    val semantic = LocalSemanticColors.current
    var showForm by remember { mutableStateOf(false) }

    val settingsMap = remember(appSettings) { appSettings.associate { it.key to it.value } }
    val bkashNumber = settingsMap[SecurityConfig.KEY_DONATION_BKASH_NUMBER].orEmpty()
    val bkashType = settingsMap[SecurityConfig.KEY_DONATION_BKASH_TYPE].orEmpty().ifBlank { "Personal" }
    val nagadNumber = settingsMap[SecurityConfig.KEY_DONATION_NAGAD_NUMBER].orEmpty()
    val nagadType = settingsMap[SecurityConfig.KEY_DONATION_NAGAD_TYPE].orEmpty().ifBlank { "Personal" }
    val rocketNumber = settingsMap[SecurityConfig.KEY_DONATION_ROCKET_NUMBER].orEmpty()
    val donationNote = settingsMap[SecurityConfig.KEY_DONATION_NOTE].orEmpty()
    val hasPaymentNumbers = bkashNumber.isNotBlank() || nagadNumber.isNotBlank() || rocketNumber.isNotBlank()

    val verifiedTotal = remember(contributions) {
        contributions.filter { it.verificationStatus == ContributionStatus.VERIFIED.name }.sumOf { it.amountBdt }
    }

    LazyColumn(
        contentPadding = PaddingValues(16.dp),
        verticalArrangement = Arrangement.spacedBy(12.dp),
        modifier = Modifier.fillMaxSize()
    ) {
        item {
            RaktBondhuCard {
                Text(
                    tr(lang, "যাচাইকৃত মোট অনুদান", "Total Verified Contributions"),
                    style = MaterialTheme.typography.bodySmall,
                    color = MaterialTheme.colorScheme.onSurfaceVariant
                )
                Spacer(modifier = Modifier.height(4.dp))
                Text(
                    text = "৳ ${"%.2f".format(verifiedTotal)}",
                    style = MaterialTheme.typography.headlineMedium.copy(fontWeight = FontWeight.Bold),
                    color = AvailableGreen
                )
                Spacer(modifier = Modifier.height(4.dp))
                Text(
                    tr(
                        lang,
                        "নিরাপত্তার জন্য কখনো পেমেন্ট PIN, OTP বা পাসওয়ার্ড লিখবেন না। শুধুমাত্র রেফারেন্স নম্বর দিন।",
                        "Never enter payment PINs, OTPs, or passwords. Only submit your transaction reference."
                    ),
                    style = MaterialTheme.typography.labelSmall,
                    color = MaterialTheme.colorScheme.onSurfaceVariant
                )
                Spacer(modifier = Modifier.height(12.dp))
                Button(
                    onClick = { showForm = true },
                    shape = RoundedCornerShape(14.dp),
                    modifier = Modifier.fillMaxWidth().height(48.dp)
                ) {
                    Icon(Icons.Outlined.Add, contentDescription = null)
                    Spacer(modifier = Modifier.width(6.dp))
                    Text(tr(lang, "অনুদানের তথ্য জমা দিন", "Record Contribution"))
                }
            }
        }

        // Admin-configured Payment Numbers (bKash / Nagad / Rocket)
        item {
            RaktBondhuCard {
                Row(
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(8.dp)
                ) {
                    Icon(Icons.Outlined.Payments, contentDescription = null, tint = MaterialTheme.colorScheme.primary)
                    Text(
                        tr(lang, "অনুদান পাঠানোর নম্বর", "Send Donation To"),
                        style = MaterialTheme.typography.titleMedium.copy(fontWeight = FontWeight.Bold)
                    )
                }
                Spacer(modifier = Modifier.height(10.dp))
                if (!hasPaymentNumbers) {
                    Text(
                        tr(
                            lang,
                            "অ্যাডমিন এখনো বিকাশ/নগদ নম্বর যুক্ত করেননি। যুক্ত হলে এখানে দেখা যাবে।",
                            "No bKash or Nagad number has been added by the admin yet."
                        ),
                        style = MaterialTheme.typography.bodySmall,
                        color = MaterialTheme.colorScheme.onSurfaceVariant
                    )
                } else {
                    Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                        if (bkashNumber.isNotBlank()) {
                            PaymentNumberRow(
                                method = tr(lang, "বিকাশ", "bKash"),
                                type = bkashType,
                                number = bkashNumber,
                                accent = MaterialTheme.colorScheme.primary,
                                bg = MaterialTheme.colorScheme.primaryContainer.copy(alpha = 0.55f),
                                onCopy = {
                                    val cb = context.getSystemService(Context.CLIPBOARD_SERVICE) as ClipboardManager
                                    cb.setPrimaryClip(ClipData.newPlainText("bKash Number", bkashNumber))
                                    Toast.makeText(context, tr(lang, "বিকাশ নম্বর কপি হয়েছে!", "bKash number copied!"), Toast.LENGTH_SHORT).show()
                                }
                            )
                        }
                        if (nagadNumber.isNotBlank()) {
                            PaymentNumberRow(
                                method = tr(lang, "নগদ", "Nagad"),
                                type = nagadType,
                                number = nagadNumber,
                                accent = semantic.warning,
                                bg = semantic.warningBg,
                                onCopy = {
                                    val cb = context.getSystemService(Context.CLIPBOARD_SERVICE) as ClipboardManager
                                    cb.setPrimaryClip(ClipData.newPlainText("Nagad Number", nagadNumber))
                                    Toast.makeText(context, tr(lang, "নগদ নম্বর কপি হয়েছে!", "Nagad number copied!"), Toast.LENGTH_SHORT).show()
                                }
                            )
                        }
                        if (rocketNumber.isNotBlank()) {
                            PaymentNumberRow(
                                method = tr(lang, "রকেট", "Rocket"),
                                type = "Personal",
                                number = rocketNumber,
                                accent = semantic.info,
                                bg = semantic.infoBg,
                                onCopy = {
                                    val cb = context.getSystemService(Context.CLIPBOARD_SERVICE) as ClipboardManager
                                    cb.setPrimaryClip(ClipData.newPlainText("Rocket Number", rocketNumber))
                                    Toast.makeText(context, tr(lang, "রকেট নম্বর কপি হয়েছে!", "Rocket number copied!"), Toast.LENGTH_SHORT).show()
                                }
                            )
                        }
                        if (donationNote.isNotBlank()) {
                            Text(
                                text = donationNote,
                                style = MaterialTheme.typography.bodySmall,
                                color = MaterialTheme.colorScheme.onSurfaceVariant
                            )
                        }
                    }
                }
            }
        }

        if (contributions.isEmpty()) {
            item {
                EmptyStateCard(
                    icon = Icons.Outlined.AccountBalanceWallet,
                    title = tr(lang, "কোনো অনুদানের রেকর্ড নেই", "No contributions recorded yet"),
                    subtitle = tr(
                        lang,
                        "আর্থিক স্বচ্ছতার জন্য সব যাচাইকৃত অনুদান এখানে প্রদর্শিত হবে।",
                        "Verified contributions will appear here for transparent reporting."
                    )
                )
            }
        } else {
            items(contributions, key = { it.id }) { c ->
                val st = ContributionStatus.fromNameSafe(c.verificationStatus)
                val semantic = LocalSemanticColors.current
                val (fg, bg) = when (st) {
                    ContributionStatus.VERIFIED -> semantic.success to semantic.successBg
                    ContributionStatus.PENDING -> semantic.warning to semantic.warningBg
                    ContributionStatus.REJECTED -> semantic.danger to semantic.dangerBg
                }
                RaktBondhuCard {
                    Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.SpaceBetween, modifier = Modifier.fillMaxWidth()) {
                        Column(modifier = Modifier.weight(1f)) {
                            Text(
                                text = if (c.hideNamePublicly && !isAdmin) tr(lang, "গোপন দাতা", "Anonymous Contributor") else c.contributorName,
                                style = MaterialTheme.typography.titleMedium
                            )
                            Text(c.purpose, style = MaterialTheme.typography.bodySmall, color = MaterialTheme.colorScheme.onSurfaceVariant)
                        }
                        Text(
                            "৳ ${"%.0f".format(c.amountBdt)}",
                            style = MaterialTheme.typography.titleMedium.copy(fontWeight = FontWeight.Bold),
                            color = MaterialTheme.colorScheme.primary
                        )
                    }
                    Spacer(modifier = Modifier.height(6.dp))
                    Row(horizontalArrangement = Arrangement.SpaceBetween, verticalAlignment = Alignment.CenterVertically, modifier = Modifier.fillMaxWidth()) {
                        Text(
                            tr(lang, "রেফারেন্স: ${c.paymentReference} • ${formatDateTime(c.createdAt)}", "Ref: ${c.paymentReference}"),
                            style = MaterialTheme.typography.labelSmall,
                            color = MaterialTheme.colorScheme.onSurfaceVariant
                        )
                        StatusPill(label = st.label(lang.isBangla), textColor = fg, backgroundColor = bg)
                    }
                    if (isAdmin && st == ContributionStatus.PENDING) {
                        Spacer(modifier = Modifier.height(8.dp))
                        Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                            OutlinedButton(onClick = { onUpdateStatus(c.id, ContributionStatus.VERIFIED) }, modifier = Modifier.weight(1f).heightIn(min = 48.dp)) {
                                Text(tr(lang, "যাচাই করুন", "Verify"))
                            }
                            OutlinedButton(onClick = { onUpdateStatus(c.id, ContributionStatus.REJECTED) }, modifier = Modifier.weight(1f).heightIn(min = 48.dp)) {
                                Text(tr(lang, "প্রত্যাখ্যান", "Reject"))
                            }
                        }
                    }
                }
            }
        }
    }

    if (showForm) {
        var amount by remember { mutableStateOf("") }
        var purpose by remember { mutableStateOf("") }
        var reference by remember { mutableStateOf("") }
        var hideName by remember { mutableStateOf(false) }

        AlertDialog(
            onDismissRequest = { showForm = false },
            title = { Text(tr(lang, "অনুদানের তথ্য", "Record Contribution")) },
            text = {
                Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                    OutlinedTextField(
                        value = amount,
                        onValueChange = { amount = it.filter { ch -> ch.isDigit() || ch == '.' } },
                        label = { Text(tr(lang, "পরিমাণ (টাকা) *", "Amount (BDT) *")) },
                        keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Decimal),
                        singleLine = true
                    )
                    OutlinedTextField(value = purpose, onValueChange = { purpose = it }, label = { Text(tr(lang, "উদ্দেশ্য *", "Purpose *")) }, singleLine = true)
                    OutlinedTextField(value = reference, onValueChange = { reference = it }, label = { Text(tr(lang, "পেমেন্ট রেফারেন্স *", "Payment Reference *")) }, singleLine = true)
                    Row(verticalAlignment = Alignment.CenterVertically) {
                        Checkbox(checked = hideName, onCheckedChange = { hideName = it })
                        Text(tr(lang, "জনসাধারণের কাছে আমার নাম গোপন রাখুন", "Hide my name publicly"), style = MaterialTheme.typography.bodySmall)
                    }
                }
            },
            confirmButton = {
                Button(onClick = {
                    val value = amount.toDoubleOrNull() ?: 0.0
                    if (value > 0 && purpose.isNotBlank() && reference.isNotBlank()) {
                        onSubmit(
                            ContributionEntity(
                                contributorUserId = currentUser.uid,
                                contributorName = currentUser.fullName,
                                hideNamePublicly = hideName,
                                amountBdt = value,
                                purpose = purpose.trim(),
                                paymentReference = reference.trim()
                            )
                        )
                        showForm = false
                    }
                }) { Text(tr(lang, "জমা দিন", "Submit")) }
            },
            dismissButton = {
                TextButton(onClick = { showForm = false }) { Text(tr(lang, "বাতিল", "Cancel")) }
            }
        )
    }
}

@Composable
private fun PaymentNumberRow(
    method: String,
    type: String,
    number: String,
    accent: androidx.compose.ui.graphics.Color,
    bg: androidx.compose.ui.graphics.Color,
    onCopy: () -> Unit
) {
    Surface(
        shape = RoundedCornerShape(12.dp),
        color = bg,
        modifier = Modifier.fillMaxWidth()
    ) {
        Row(
            verticalAlignment = Alignment.CenterVertically,
            modifier = Modifier.padding(start = 12.dp, end = 4.dp, top = 8.dp, bottom = 8.dp)
        ) {
            Column(modifier = Modifier.weight(1f)) {
                Text(
                    "$method ($type)",
                    style = MaterialTheme.typography.labelMedium.copy(fontWeight = FontWeight.Bold),
                    color = accent
                )
                Text(
                    number,
                    style = MaterialTheme.typography.titleSmall.copy(
                        fontFamily = FontFamily.Monospace,
                        fontWeight = FontWeight.Bold
                    ),
                    color = MaterialTheme.colorScheme.onSurface
                )
            }
            IconButton(onClick = onCopy) {
                Icon(
                    Icons.Outlined.ContentCopy,
                    contentDescription = "Copy $method number",
                    tint = accent
                )
            }
        }
    }
}
