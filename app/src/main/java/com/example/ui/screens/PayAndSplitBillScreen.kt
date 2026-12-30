package com.example.ui.screens

import androidx.activity.compose.BackHandler
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.result.contract.ActivityResultContracts
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.imePadding
import androidx.compose.foundation.layout.navigationBarsPadding
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.statusBarsPadding
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.text.BasicTextField
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.ArrowBack
import androidx.compose.material.icons.filled.CheckCircle
import androidx.compose.material.icons.filled.QrCodeScanner
import androidx.compose.material.icons.filled.VerifiedUser
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.focus.onFocusChanged
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.SolidColor
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.SpanStyle
import androidx.compose.ui.text.buildAnnotatedString
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.input.KeyboardCapitalization
import androidx.compose.ui.text.input.KeyboardType
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.text.withStyle
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.compose.ui.window.Dialog
import androidx.compose.ui.window.DialogProperties
import com.example.ui.components.ParsedUpiQr
import com.example.ui.components.TraomLiquidAmbientBackdrop
import com.example.ui.components.TraomTextField
import com.example.ui.components.formatCurrency
import com.example.ui.theme.TraomBackground
import com.example.ui.theme.TraomBorder
import com.example.ui.theme.TraomError
import com.example.ui.theme.TraomGold
import com.example.ui.theme.TraomGoldSoft
import com.example.ui.theme.TraomOnGold
import com.example.ui.theme.TraomSuccess
import com.example.ui.theme.TraomSurface
import com.example.ui.theme.TraomSurfaceElevated
import com.example.ui.theme.TraomTextPrimary
import com.example.ui.theme.TraomTextSecondary
import com.example.ui.theme.TraomWarning
import java.util.Locale

@Composable
internal fun WalletVerifiedTopStrip(
  tripName: String,
  crewCount: Int,
  modifier: Modifier = Modifier,
) {
  Column(
    modifier =
      modifier
        .fillMaxWidth()
        .background(com.example.ui.theme.TraomGoldTintBgDeep)
  ) {
    Row(
      modifier =
        Modifier
          .fillMaxWidth()
          .padding(horizontal = 20.dp, vertical = 10.dp),
      horizontalArrangement = Arrangement.SpaceBetween,
      verticalAlignment = Alignment.CenterVertically,
    ) {
      Row(verticalAlignment = Alignment.CenterVertically) {
        Icon(
          imageVector = Icons.Filled.VerifiedUser,
          contentDescription = "Verified UPI-Only Ledger",
          tint = TraomGold,
          modifier = Modifier.size(15.dp),
        )
        Spacer(modifier = Modifier.width(7.dp))
        Text(
          text = "Verified UPI-Only Ledger",
          style = MaterialTheme.typography.labelMedium.copy(fontWeight = FontWeight.SemiBold),
          color = TraomGold,
          maxLines = 1,
        )
      }
      Spacer(modifier = Modifier.width(12.dp))
      val rightLabel =
        if (tripName.isNotBlank()) {
          "${tripName.trim().uppercase(Locale.US)}  •  ${crewCount.coerceAtLeast(1)} CREW"
        } else {
          "${crewCount.coerceAtLeast(1)} CREW"
        }
      Text(
        text = rightLabel,
        style = MaterialTheme.typography.labelSmall.copy(
          letterSpacing = 1.sp,
          fontWeight = FontWeight.Medium,
        ),
        color = TraomTextSecondary,
        maxLines = 1,
        overflow = TextOverflow.Ellipsis,
      )
    }
    HorizontalDivider(color = TraomGold.copy(alpha = 0.14f), thickness = 1.dp)
  }
}

internal fun currencySymbolFor(currency: String): String =
  when (currency.trim().uppercase(Locale.US)) {
    "INR" -> "₹"
    "USD" -> "$"
    "EUR" -> "€"
    "GBP" -> "£"
    else -> currency.trim().uppercase(Locale.US).ifBlank { "₹" }
  }

internal fun formatAmountInputNumber(value: Double): String {
  if (value <= 0.0) return ""
  val rounded = kotlin.math.round(value)
  return if (kotlin.math.abs(value - rounded) < 0.005) {
    rounded.toLong().toString()
  } else {
    String.format(Locale.US, "%.2f", value)
  }
}

internal fun inferExpenseCategoryFromTitle(title: String): String {
  val lower = title.trim().lowercase(Locale.US)
  if (lower.isBlank()) return "Other"
  val foodKeywords =
    listOf(
      "food", "dinner", "lunch", "breakfast", "brunch", "chai", "tea", "coffee", "cafe",
      "snack", "maggi", "biryani", "pizza", "burger", "dhaba", "restaurant", "meal",
      "drinks", "water", "juice", "momos", "thali", "paratha", "dessert", "ice cream",
      "khana", "nashta", "bar", "shack", "bakery",
    )
  if (foodKeywords.any { lower.contains(it) }) return "Food"

  val stayKeywords =
    listOf(
      "hotel", "hostel", "stay", "resort", "cottage", "villa", "airbnb", "room", "lodge",
      "homestay", "camp", "tent", "check-in", "checkin", "night", "dorm", "bungalow", "guest house",
    )
  if (stayKeywords.any { lower.contains(it) }) return "Stay"

  val travelKeywords =
    listOf(
      "cab", "taxi", "uber", "ola", "auto", "bus", "train", "flight", "fuel", "petrol",
      "diesel", "toll", "parking", "scooty", "scooter", "bike", "car", "rent", "rental",
      "tempo", "ferry", "metro", "rickshaw", "ride", "transfer", "fastag", "driver", "ticket",
    )
  if (travelKeywords.any { lower.contains(it) }) return "Travel"

  val activityKeywords =
    listOf(
      "rafting", "trek", "paragliding", "boating", "entry", "safari", "museum", "fort",
      "park", "kayak", "scuba", "snorkel", "bungee", "zipline", "ski", "snow", "guide",
      "tour", "show", "club", "party", "pass", "ropeway", "cable car", "activity", "ride",
    )
  if (activityKeywords.any { lower.contains(it) }) return "Activity"

  return "Other"
}

internal fun validatePayAndSplitInputs(
  amountText: String,
  note: String,
  hasScannedQrPayee: Boolean = false,
): String? {
  val parsedAmount = amountText.trim().toDoubleOrNull() ?: 0.0
  if (parsedAmount <= 0.0) {
    return "Enter the bill amount above first."
  }
  if (!hasScannedQrPayee && note.trim().isEmpty()) {
    return "Enter what this payment is for above first."
  }
  return null
}

@Composable
fun PayAndSplitBillDialog(
  currency: String,
  tripName: String = "",
  crewMembers: List<CrewMemberOption> = emptyList(),
  currentUserId: String = "",
  currentUserName: String = "",
  initialQr: ParsedUpiQr? = null,
  sessionKey: Long = 0L,
  isSaving: Boolean = false,
  saveError: String? = null,
  onClearSaveError: () -> Unit = {},
  onOpenQrScanner: () -> Unit = {},
  onDismiss: () -> Unit,
  onPaymentFailed: (amount: Double, title: String, reason: String) -> Unit = { _, _, _ -> },
  onCompletePayment: (
    title: String,
    category: String,
    amount: Double,
    channel: String,
    payeeName: String,
    payeeUpiId: String,
    deductFromPool: Boolean,
    upiTxnId: String,
    verificationSource: String,
    paidByUid: String,
    paidByName: String,
    splitAmongUids: List<String>,
    receiptBase64: String,
  ) -> Unit,
) {
  val context = LocalContext.current
  val scannedQr = initialQr
  val qrKey = "$sessionKey|${initialQr?.upiId.orEmpty()}|${initialQr?.rawQrUri.orEmpty()}"
  val payeeNameText = remember(initialQr) { initialQr?.merchantName.orEmpty() }
  val payeeUpiIdText = remember(initialQr) { initialQr?.upiId.orEmpty() }
  val hasScannedQrPayee = scannedQr != null && payeeUpiIdText.trim().contains("@")
  var title by rememberSaveable(qrKey) { mutableStateOf("") }
  var statusMessage by rememberSaveable(qrKey) { mutableStateOf<String?>(null) }
  var validationError by rememberSaveable(qrKey) { mutableStateOf<String?>(null) }
  var upiCopied by rememberSaveable(qrKey) { mutableStateOf(false) }

  val paidByUid = remember(currentUserId, crewMembers) {
    currentUserId.ifBlank { crewMembers.firstOrNull()?.uid.orEmpty() }
  }
  val paidByName = remember(currentUserId, currentUserName, crewMembers) {
    currentUserName.ifBlank {
      crewMembers.firstOrNull { it.uid == currentUserId }?.name.orEmpty()
    }
  }
  val effectiveSplitUids = remember(crewMembers) { crewMembers.map { it.uid } }
  var receiptBase64 by remember { mutableStateOf("") }

  var awaitingLedgerAmount by rememberSaveable(qrKey) { mutableStateOf(false) }
  var launchedAppLabel by rememberSaveable(qrKey) { mutableStateOf("UPI App") }
  var launchedAppPackage by rememberSaveable(qrKey) { mutableStateOf("") }
  var lastIntentDeclined by rememberSaveable(qrKey) { mutableStateOf(false) }
  // Blank by default for Pay & Split; auto-filled only when a scanned merchant QR specifies a preset amount
  val presetQrAmount = remember(initialQr) {
    initialQr?.amountText?.trim()?.toDoubleOrNull()?.takeIf { it > 0.0 }?.let { formatAmountInputNumber(it) }.orEmpty()
  }
  var paidAmountText by rememberSaveable(qrKey) { mutableStateOf(presetQrAmount) }
  var upiVerifiedFromApp by rememberSaveable(qrKey) { mutableStateOf(false) }
  var manualUtrText by rememberSaveable(qrKey) { mutableStateOf("") }
  var amountFocused by remember { mutableStateOf(false) }
  var noteFocused by remember { mutableStateOf(false) }

  val parsedPaidAmount = paidAmountText.toDoubleOrNull() ?: 0.0
  val splitCount = effectiveSplitUids.size.coerceAtLeast(crewMembers.size).coerceAtLeast(1)
  val perHeadAmount = if (parsedPaidAmount > 0.0) parsedPaidAmount / splitCount else 0.0
  val resolvedPaidByName =
    if (paidByUid == currentUserId) currentUserName.ifBlank { paidByName.ifBlank { "Traveler" } }
    else paidByName.ifBlank { currentUserName.ifBlank { "Traveler" } }
  val paidByHeaderLabel =
    if (paidByUid == currentUserId) "You" else resolvedPaidByName.ifBlank { "You" }
  val currencySymbol = remember(currency) { currencySymbolFor(currency) }
  val launchStrategy =
    remember(payeeUpiIdText, scannedQr, parsedPaidAmount) {
      resolveUpiQrLaunchStrategy(
        payeeUpiId = payeeUpiIdText,
        rawQrUri = scannedQr?.rawQrUri.orEmpty(),
        amount = parsedPaidAmount,
      )
    }
  val isMerchantQrMode = launchStrategy == UpiQrLaunchStrategy.MERCHANT_UPI_INTENT
  val useDirectUpiIntent =
    launchStrategy == UpiQrLaunchStrategy.MERCHANT_UPI_INTENT ||
      launchStrategy == UpiQrLaunchStrategy.PERSONAL_UPI_INTENT_UP_TO_2K
  val extractedMobile = remember(payeeUpiIdText) { extractMobileFromUpiId(payeeUpiIdText) }

  val gatewayLauncher =
    rememberLauncherForActivityResult(ActivityResultContracts.StartActivityForResult()) { result ->
      val receipt = evaluateUpiResult(result)
      when (receipt.outcome) {
        UpiGatewayOutcome.SUCCESS -> {
          upiVerifiedFromApp = receipt.verificationSource == "UPI_APP_VERIFIED"
          lastIntentDeclined = false
          if (receipt.upiTxnId.isNotBlank()) {
            manualUtrText = receipt.upiTxnId
          }
          statusMessage = null
          validationError = null
          onClearSaveError()
          awaitingLedgerAmount = true
        }
        UpiGatewayOutcome.FAILED -> {
          upiVerifiedFromApp = false
          lastIntentDeclined = true
          statusMessage =
            "$launchedAppLabel declined or blocked the direct UPI link (common on personal QRs or ₹2,000 limit). Tap 'Copy UPI ID & Open $launchedAppLabel Directly' below or try Paytm / BHIM."
          onClearSaveError()
          awaitingLedgerAmount = true
        }
        UpiGatewayOutcome.CANCELLED -> {
          upiVerifiedFromApp = false
          lastIntentDeclined = false
          statusMessage =
            "Returned from $launchedAppLabel without auto-receipt. If it showed an error or blocked the link, tap Copy & Open below — or if already paid, confirm the amount and save."
          onClearSaveError()
          awaitingLedgerAmount = true
        }
      }
    }

  Dialog(
    onDismissRequest = {
      if (!isSaving) {
        if (awaitingLedgerAmount) {
          onClearSaveError()
          awaitingLedgerAmount = false
        } else {
          onDismiss()
        }
      }
    },
    properties =
      DialogProperties(
        usePlatformDefaultWidth = false,
        decorFitsSystemWindows = false,
        dismissOnBackPress = !isSaving,
        dismissOnClickOutside = false,
      ),
  ) {
    BackHandler(enabled = true) {
      if (!isSaving) {
        if (awaitingLedgerAmount) {
          onClearSaveError()
          awaitingLedgerAmount = false
        } else {
          onDismiss()
        }
      }
    }

    TraomLiquidAmbientBackdrop(
      modifier = Modifier.fillMaxSize(),
      bokehIntensity = 0.24f,
    ) {
      Column(
        modifier =
          Modifier
            .fillMaxSize()
            .statusBarsPadding()
            .navigationBarsPadding()
            .imePadding()
            .testTag("pay_and_split_screen"),
      ) {
      WalletVerifiedTopStrip(
        tripName = tripName,
        crewCount = crewMembers.size.coerceAtLeast(1),
      )

      // Header row matching reference screenshot
      Row(
        modifier =
          Modifier
            .fillMaxWidth()
            .padding(horizontal = 20.dp, vertical = 16.dp),
        verticalAlignment = Alignment.CenterVertically,
      ) {
        Box(
          modifier =
            Modifier
              .size(48.dp)
              .clip(CircleShape)
              .clickable(enabled = !isSaving) {
                if (awaitingLedgerAmount) {
                  onClearSaveError()
                  awaitingLedgerAmount = false
                } else {
                  onDismiss()
                }
              }
              .testTag("pay_split_back_button"),
          contentAlignment = Alignment.Center,
        ) {
          Surface(
            color = TraomSurfaceElevated,
            shape = CircleShape,
            border = BorderStroke(1.dp, TraomBorder.copy(alpha = 0.7f)),
            modifier = Modifier.size(42.dp),
          ) {
            Box(contentAlignment = Alignment.Center) {
              Icon(
                imageVector = Icons.AutoMirrored.Filled.ArrowBack,
                contentDescription = "Back",
                tint = TraomTextPrimary,
                modifier = Modifier.size(20.dp),
              )
            }
          }
        }
        Spacer(modifier = Modifier.width(10.dp))
        Column(modifier = Modifier.weight(1f)) {
          Text(
            text = if (awaitingLedgerAmount) "Confirm Payment" else "Pay & Split Bill",
            style = MaterialTheme.typography.titleLarge.copy(
              fontWeight = FontWeight.Bold,
              fontSize = 21.sp,
            ),
            color = TraomTextPrimary,
            maxLines = 1,
            overflow = TextOverflow.Ellipsis,
          )
          Spacer(modifier = Modifier.height(2.dp))
          Text(
            text = "Paid by $paidByHeaderLabel • Split among $splitCount crew",
            style = MaterialTheme.typography.bodySmall,
            color = TraomTextSecondary,
            maxLines = 1,
            overflow = TextOverflow.Ellipsis,
          )
        }
        Spacer(modifier = Modifier.width(8.dp))
        Surface(
          color = TraomGoldSoft,
          shape = RoundedCornerShape(50),
          border = BorderStroke(1.dp, TraomGold.copy(alpha = 0.55f)),
        ) {
          Text(
            text = "UPI DIRECT",
            style = MaterialTheme.typography.labelSmall.copy(
              fontWeight = FontWeight.Bold,
              letterSpacing = 0.6.sp,
            ),
            color = TraomGold,
            modifier = Modifier.padding(horizontal = 12.dp, vertical = 6.dp),
          )
        }
      }

      HorizontalDivider(color = TraomBorder.copy(alpha = 0.35f), thickness = 1.dp)

      Column(
        modifier =
          Modifier
            .weight(1f)
            .verticalScroll(rememberScrollState())
            .padding(horizontal = 20.dp, vertical = 20.dp),
        verticalArrangement = Arrangement.spacedBy(20.dp),
      ) {
        if (awaitingLedgerAmount) {
          // Step 2: Confirm & Save after opening / returning from UPI app
          val isVerified = upiVerifiedFromApp
          Surface(
            color = if (isVerified) TraomSuccess.copy(alpha = 0.14f) else TraomGoldSoft,
            shape = RoundedCornerShape(18.dp),
            border = BorderStroke(1.dp, if (isVerified) TraomSuccess.copy(alpha = 0.65f) else TraomGold.copy(alpha = 0.6f)),
            modifier = Modifier.fillMaxWidth().testTag("pay_confirm_banner"),
          ) {
            Row(
              modifier = Modifier.padding(14.dp),
              verticalAlignment = Alignment.Top,
            ) {
              Icon(
                imageVector = Icons.Filled.CheckCircle,
                contentDescription = null,
                tint = if (isVerified) TraomSuccess else TraomGold,
                modifier = Modifier.size(22.dp).padding(top = 1.dp),
              )
              Spacer(modifier = Modifier.width(10.dp))
              Column(verticalArrangement = Arrangement.spacedBy(4.dp)) {
                Text(
                  text =
                    if (isVerified) "UPI App Verified • $launchedAppLabel"
                    else "$launchedAppLabel — Confirm & Save",
                  style = MaterialTheme.typography.titleSmall.copy(fontWeight = FontWeight.Bold),
                  color = if (isVerified) TraomSuccess else TraomGold,
                )
                Text(
                  text =
                    statusMessage
                      ?: "Verify the paid amount below and tap 'Confirm & Save to Ledger' to split across $splitCount crew.",
                  style = MaterialTheme.typography.bodySmall,
                  color = TraomTextPrimary.copy(alpha = 0.88f),
                )
              }
            }
          }

          // Editable final amount
          AmountInputBlock(
            currency = currency,
            currencySymbol = currencySymbol,
            amountText = paidAmountText,
            perHeadAmount = perHeadAmount,
            isFocused = amountFocused,
            onFocusChanged = { amountFocused = it },
            onAmountChange = {
              paidAmountText = it
              validationError = null
              onClearSaveError()
            },
          )

          // Bill title / description
          NoteInputBlock(
            title = title,
            isFocused = noteFocused,
            onFocusChanged = { noteFocused = it },
            onTitleChange = {
              title = it
              validationError = null
              onClearSaveError()
            },
          )

          // Optional UTR / Ref
          TraomTextField(
            value = manualUtrText,
            onValueChange = {
              manualUtrText = it.take(80)
              onClearSaveError()
            },
            label = "UPI UTR / Reference Number (optional)",
            placeholder = "e.g., 432198765432",
            testTag = "gateway_utr_input",
          )

          ReceiptPhotoPickerRow(
            receiptBase64 = receiptBase64,
            onReceiptChanged = { receiptBase64 = it },
          )

          val activeError = saveError ?: validationError
          if (!activeError.isNullOrBlank()) {
            Surface(
              color = TraomError.copy(alpha = 0.14f),
              shape = RoundedCornerShape(12.dp),
              border = BorderStroke(1.dp, TraomError.copy(alpha = 0.6f)),
              modifier = Modifier.fillMaxWidth().testTag("gateway_save_error_banner"),
            ) {
              Text(
                text = activeError,
                style = MaterialTheme.typography.bodySmall.copy(fontWeight = FontWeight.Medium),
                color = TraomError,
                modifier = Modifier.padding(horizontal = 12.dp, vertical = 10.dp),
              )
            }
          }

          Spacer(modifier = Modifier.height(4.dp))

          val canConfirmSave =
            !isSaving && parsedPaidAmount > 0.0 && (title.trim().isNotEmpty() || hasScannedQrPayee)
          if (!upiVerifiedFromApp && payeeUpiIdText.trim().contains("@")) {
            OutlinedButton(
              enabled = !isSaving,
              onClick = {
                val cleanVpa = payeeUpiIdText.trim()
                val mobile = extractedMobile
                if (mobile != null) {
                  copyTextToClipboard(
                    context = context,
                    label = "Mobile Number",
                    value = mobile,
                    toastMessage = "Copied $mobile — paste in $launchedAppLabel (No ₹2,000 limit)",
                  )
                } else {
                  copyUpiIdToClipboard(context, cleanVpa, targetAppLabel = launchedAppLabel)
                }
                upiCopied = true
                val targetApp =
                  UpiGatewayApp.entries.firstOrNull { it.packageName == launchedAppPackage }
                    ?: UpiGatewayApp.PHONEPE
                launchPaymentAppRedirect(
                  context = context,
                  app = targetApp,
                  upiUri = null,
                  preferDirectAppLaunch = true,
                  launchForResult = { gatewayLauncher.launch(it) },
                  onDirectAppOpened = {
                    lastIntentDeclined = false
                    statusMessage =
                      if (mobile != null) {
                        "Mobile $mobile copied & ${targetApp.label} opened! Paste in 'To Mobile Number' to pay ${formatCurrency(parsedPaidAmount, currency)}, then return & tap Confirm & Save."
                      } else {
                        "UPI ID ($cleanVpa) copied & ${targetApp.label} opened directly! Paste to pay ${formatCurrency(parsedPaidAmount, currency)}, then return & tap Confirm & Save."
                      }
                  },
                  onNoPaymentApp = {
                    statusMessage =
                      if (mobile != null) {
                        "Mobile $mobile copied! Paste in any UPI app to pay ${formatCurrency(parsedPaidAmount, currency)}, then tap Confirm & Save."
                      } else {
                        "UPI ID ($cleanVpa) copied! Paste in any UPI app to pay ${formatCurrency(parsedPaidAmount, currency)}, then tap Confirm & Save."
                      }
                  },
                )
              },
              modifier = Modifier.fillMaxWidth().height(50.dp).testTag("gateway_copy_open_direct_button"),
              shape = RoundedCornerShape(14.dp),
              border = BorderStroke(1.2.dp, if (lastIntentDeclined) TraomWarning else TraomGold),
            ) {
              Text(
                text =
                  if (extractedMobile != null) {
                    "Copy Mobile ($extractedMobile) & Open $launchedAppLabel"
                  } else {
                    "Copy UPI ID & Open $launchedAppLabel Directly"
                  },
                color = TraomGold,
                fontWeight = FontWeight.Bold,
              )
            }
          }

          Button(
            enabled = canConfirmSave,
            onClick = {
              val inputError =
                validatePayAndSplitInputs(
                  amountText = paidAmountText,
                  note = title,
                  hasScannedQrPayee = hasScannedQrPayee,
                )
              if (inputError != null) {
                validationError = inputError
                return@Button
              }
              validationError = null
              onClearSaveError()
              val cleanPayee = payeeNameText.trim()
              val effectivePayee =
                when {
                  cleanPayee.isNotBlank() &&
                    !cleanPayee.contains(launchedAppLabel, ignoreCase = true) ->
                    "$cleanPayee • $launchedAppLabel"
                  cleanPayee.isNotBlank() -> cleanPayee
                  else -> launchedAppLabel
                }
              val ledgerTitle =
                title.trim().ifBlank { cleanPayee.ifBlank { "UPI Payment" } }
              val inferredCategory = inferExpenseCategoryFromTitle(ledgerTitle)
              val cleanUtr = manualUtrText.trim().take(80)
              val effectiveSource =
                when {
                  upiVerifiedFromApp -> "UPI_APP_VERIFIED"
                  cleanUtr.isNotBlank() -> "UTR_RECORDED"
                  else -> "SELF_LOGGED"
                }
              onCompletePayment(
                ledgerTitle,
                inferredCategory,
                parsedPaidAmount,
                "UPI_GATEWAY",
                effectivePayee,
                payeeUpiIdText.trim(),
                false,
                cleanUtr,
                effectiveSource,
                paidByUid,
                resolvedPaidByName,
                effectiveSplitUids,
                receiptBase64,
              )
            },
            modifier =
              Modifier
                .fillMaxWidth()
                .height(54.dp)
                .testTag("gateway_save_ledger_button"),
            shape = RoundedCornerShape(16.dp),
            colors =
              ButtonDefaults.buttonColors(
                containerColor = TraomGold,
                contentColor = TraomOnGold,
                disabledContainerColor = TraomSurfaceElevated,
                disabledContentColor = TraomTextSecondary,
              ),
          ) {
            if (isSaving) {
              CircularProgressIndicator(
                color = TraomGold,
                strokeWidth = 2.4.dp,
                modifier = Modifier.size(18.dp),
              )
              Spacer(modifier = Modifier.width(10.dp))
              Text(
                text = "Saving to Ledger...",
                style = MaterialTheme.typography.titleSmall.copy(fontWeight = FontWeight.Bold),
                color = TraomTextPrimary,
              )
            } else {
              Text(
                text =
                  when {
                    parsedPaidAmount <= 0.0 -> "Enter Amount to Save"
                    title.trim().isEmpty() && !hasScannedQrPayee -> "Enter What This Was For"
                    saveError != null -> "Retry Save ${formatCurrency(parsedPaidAmount, currency)}"
                    else -> "Confirm & Save ${formatCurrency(parsedPaidAmount, currency)} to Ledger"
                  },
                style = MaterialTheme.typography.titleSmall.copy(fontWeight = FontWeight.Bold),
              )
            }
          }

          OutlinedButton(
            enabled = !isSaving,
            onClick = {
              onClearSaveError()
              lastIntentDeclined = false
              awaitingLedgerAmount = false
            },
            modifier = Modifier.fillMaxWidth().height(48.dp),
            shape = RoundedCornerShape(14.dp),
            border = BorderStroke(1.dp, TraomBorder),
          ) {
            Text(
              text = "Switch UPI App",
              color = TraomTextSecondary,
              fontWeight = FontWeight.SemiBold,
            )
          }
        } else {
          // Step 1: Sleek Screenshot-2 Entry Layout
          if (scannedQr != null) {
            val qrTint = if (isMerchantQrMode) TraomSuccess else TraomGold
            Surface(
              color = if (isMerchantQrMode) TraomSuccess.copy(alpha = 0.12f) else TraomGoldSoft,
              shape = RoundedCornerShape(16.dp),
              border = BorderStroke(1.dp, qrTint.copy(alpha = 0.55f)),
              modifier = Modifier.fillMaxWidth().testTag("pay_split_scanned_qr_card"),
            ) {
              Column(
                modifier = Modifier.padding(14.dp),
                verticalArrangement = Arrangement.spacedBy(6.dp),
              ) {
                Row(
                  verticalAlignment = Alignment.CenterVertically,
                  horizontalArrangement = Arrangement.SpaceBetween,
                  modifier = Modifier.fillMaxWidth(),
                ) {
                  Row(verticalAlignment = Alignment.CenterVertically) {
                    Icon(
                      imageVector = Icons.Filled.QrCodeScanner,
                      contentDescription = null,
                      tint = qrTint,
                      modifier = Modifier.size(16.dp),
                    )
                    Spacer(modifier = Modifier.width(6.dp))
                    Text(
                      text =
                        when (launchStrategy) {
                          UpiQrLaunchStrategy.MERCHANT_UPI_INTENT -> "Verified Merchant QR • Direct Pay"
                          UpiQrLaunchStrategy.PERSONAL_UPI_INTENT_UP_TO_2K ->
                            "Personal UPI QR • Direct Pay (Up to ₹2,000)"
                          UpiQrLaunchStrategy.PERSONAL_COPY_AND_OPEN ->
                            "Personal UPI QR • Over ₹2,000 Mode"
                          UpiQrLaunchStrategy.APP_ONLY_OPEN -> "UPI QR Scanned"
                        },
                      style = MaterialTheme.typography.labelLarge.copy(fontWeight = FontWeight.Bold),
                      color = qrTint,
                    )
                  }
                  TextButton(onClick = onOpenQrScanner) {
                    Text("Rescan", color = TraomGold, style = MaterialTheme.typography.labelMedium)
                  }
                }
                if (payeeNameText.isNotBlank()) {
                  Text(
                    text = payeeNameText,
                    style = MaterialTheme.typography.titleSmall.copy(fontWeight = FontWeight.SemiBold),
                    color = TraomTextPrimary,
                  )
                }
                if (launchStrategy == UpiQrLaunchStrategy.PERSONAL_UPI_INTENT_UP_TO_2K) {
                  Text(
                    text =
                      "Opens UPI Pay screen directly up to ₹2,000. If PhonePe shows a ₹2,000 gallery notice, tap DISMISS & enter PIN to pay.",
                    style = MaterialTheme.typography.bodySmall,
                    color = TraomTextSecondary,
                  )
                } else if (launchStrategy == UpiQrLaunchStrategy.PERSONAL_COPY_AND_OPEN) {
                  Text(
                    text =
                      if (extractedMobile != null) {
                        "Over ₹2,000 on personal QR: tapping a UPI app copies mobile $extractedMobile & opens it directly with no ₹2,000 limit."
                      } else {
                        "Over ₹2,000 on personal QR: tapping a UPI app copies the UPI ID & opens it directly with no ₹2,000 limit."
                      },
                    style = MaterialTheme.typography.bodySmall,
                    color = TraomTextSecondary,
                  )
                }
                if (payeeUpiIdText.isNotBlank()) {
                  CopyUpiActionRow(
                    upiId = payeeUpiIdText,
                    copied = upiCopied,
                    onCopy = {
                      copyUpiIdToClipboard(context, payeeUpiIdText)
                      upiCopied = true
                    },
                    onCopyMobile = { mobile ->
                      copyTextToClipboard(
                        context = context,
                        label = "Mobile Number",
                        value = mobile,
                        toastMessage = "Copied mobile $mobile — paste in PhonePe / GPay",
                      )
                    },
                  )
                }
              }
            }
          }

          // 1. Amount (INR) * + live / head + giant dark input + quick-add chips
          AmountInputBlock(
            currency = currency,
            currencySymbol = currencySymbol,
            amountText = paidAmountText,
            perHeadAmount = perHeadAmount,
            isFocused = amountFocused,
            onFocusChanged = { amountFocused = it },
            onAmountChange = {
              paidAmountText = it
              validationError = null
            },
          )

          // 2. What was this for? *
          NoteInputBlock(
            title = title,
            isFocused = noteFocused,
            onFocusChanged = { noteFocused = it },
            onTitleChange = {
              title = it
              validationError = null
            },
          )

          if (validationError != null) {
            Surface(
              color = TraomError.copy(alpha = 0.14f),
              shape = RoundedCornerShape(12.dp),
              border = BorderStroke(1.dp, TraomError.copy(alpha = 0.6f)),
              modifier = Modifier.fillMaxWidth().testTag("gateway_validation_error_banner"),
            ) {
              Text(
                text = validationError.orEmpty(),
                style = MaterialTheme.typography.bodySmall.copy(fontWeight = FontWeight.SemiBold),
                color = TraomError,
                modifier = Modifier.padding(horizontal = 12.dp, vertical = 10.dp),
              )
            }
          }

          // 3. Open UPI App to Pay — 2x2 Gold-bordered cards with colored dots
          UpiAppSelectorGrid(
            enabled = !isSaving,
            heading = "Open UPI App to Pay",
            subtitle =
              when (launchStrategy) {
                UpiQrLaunchStrategy.MERCHANT_UPI_INTENT -> "Opens pay screen directly"
                UpiQrLaunchStrategy.PERSONAL_UPI_INTENT_UP_TO_2K ->
                  "Opens pay screen directly (up to ₹2,000)"
                UpiQrLaunchStrategy.PERSONAL_COPY_AND_OPEN ->
                  if (extractedMobile != null) "Copies $extractedMobile • No ₹2k limit"
                  else "Copies UPI ID • No ₹2k limit"
                UpiQrLaunchStrategy.APP_ONLY_OPEN -> "Tap an app to authorize"
              },
            onSelectApp = { app ->
              val inputError =
                validatePayAndSplitInputs(
                  amountText = paidAmountText,
                  note = title,
                  hasScannedQrPayee = hasScannedQrPayee,
                )
              if (inputError != null) {
                validationError = inputError
                return@UpiAppSelectorGrid
              }
              validationError = null
              statusMessage = null
              lastIntentDeclined = false
              onClearSaveError()
              launchedAppLabel = app.label
              launchedAppPackage = app.packageName
              val effectiveUpi = payeeUpiIdText.trim()
              val effectivePayee =
                payeeNameText.trim().ifBlank { title.trim().ifBlank { "TRAOM Trip Payee" } }
              val upiNote =
                title.trim().ifBlank {
                  scannedQr?.note?.ifBlank { effectivePayee } ?: effectivePayee
                }

              val upiUri =
                if (useDirectUpiIntent && effectiveUpi.contains("@")) {
                  buildUpiPaymentUri(
                    payeeUpiId = effectiveUpi,
                    payeeName = effectivePayee,
                    amount = parsedPaidAmount,
                    currencyCode = currency,
                    note = upiNote,
                    rawQrUri = scannedQr?.rawQrUri.orEmpty(),
                  )
                } else {
                  null
                }

              // Direct UPI Intent up to ₹2,000 on Personal QR (and unlimited on Merchant QR):
              // - Up to ₹2,000 / Merchant QR -> opens chosen UPI app straight on the Pay screen.
              // - Over ₹2,000 on Personal QR -> copies mobile/UPI ID & opens app directly (no ₹2k cap).
              if (launchStrategy == UpiQrLaunchStrategy.PERSONAL_COPY_AND_OPEN) {
                if (extractedMobile != null) {
                  copyTextToClipboard(
                    context = context,
                    label = "Mobile Number",
                    value = extractedMobile,
                    toastMessage = "Copied $extractedMobile — paste in ${app.label} (No ₹2,000 limit)",
                  )
                } else if (effectiveUpi.contains("@")) {
                  copyUpiIdToClipboard(context, effectiveUpi, targetAppLabel = app.label)
                }
                upiCopied = true
              }

              launchPaymentAppRedirect(
                context = context,
                app = app,
                upiUri = upiUri,
                preferDirectAppLaunch = !useDirectUpiIntent,
                launchForResult = { gatewayLauncher.launch(it) },
                onDirectAppOpened = {
                  upiVerifiedFromApp = false
                  statusMessage =
                    when {
                      launchStrategy == UpiQrLaunchStrategy.PERSONAL_COPY_AND_OPEN && extractedMobile != null ->
                        "Mobile $extractedMobile copied & ${app.label} opened! Paste in 'To Mobile Number' to pay ${formatCurrency(parsedPaidAmount, currency)} (no ₹2,000 limit), then return & tap 'Confirm & Save'."
                      launchStrategy == UpiQrLaunchStrategy.PERSONAL_COPY_AND_OPEN && effectiveUpi.contains("@") ->
                        "UPI ID ($effectiveUpi) copied & ${app.label} opened! Paste in 'To UPI ID' to pay ${formatCurrency(parsedPaidAmount, currency)} (no ₹2,000 limit), then return & tap 'Confirm & Save'."
                      else ->
                        "${app.label} opened! Complete your ${formatCurrency(parsedPaidAmount, currency)} payment in ${app.label}, then return and tap 'Confirm & Save'."
                    }
                  awaitingLedgerAmount = true
                },
                onNoPaymentApp = {
                  upiVerifiedFromApp = false
                  statusMessage =
                    "${app.label} is not installed on this device. Pay in any UPI app and tap 'Confirm & Save' below."
                  awaitingLedgerAmount = true
                },
              )
            },
          )

          if (hasScannedQrPayee) {
            OutlinedButton(
              enabled = !isSaving,
              onClick = {
                val inputError =
                  validatePayAndSplitInputs(
                    amountText = paidAmountText,
                    note = title,
                    hasScannedQrPayee = true,
                  )
                if (inputError != null) {
                  validationError = inputError
                  return@OutlinedButton
                }
                validationError = null
                statusMessage = null
                lastIntentDeclined = false
                onClearSaveError()
                launchedAppLabel = "UPI App"
                launchedAppPackage = ""
                val effectiveUpi = payeeUpiIdText.trim()
                val effectivePayee =
                  payeeNameText.trim().ifBlank { title.trim().ifBlank { "TRAOM Trip Payee" } }
                val upiNote =
                  title.trim().ifBlank {
                    scannedQr?.note?.ifBlank { effectivePayee } ?: effectivePayee
                  }
                val upiUri =
                  buildUpiPaymentUri(
                    payeeUpiId = effectiveUpi,
                    payeeName = effectivePayee,
                    amount = parsedPaidAmount,
                    currencyCode = currency,
                    note = upiNote,
                    rawQrUri = scannedQr?.rawQrUri.orEmpty(),
                  )
                launchGenericUpiChooser(
                  context = context,
                  upiUri = upiUri,
                  launchForResult = { gatewayLauncher.launch(it) },
                  onNoPaymentApp = {
                    upiVerifiedFromApp = false
                    statusMessage =
                      "No UPI app found on this device. Pay via any UPI app and tap 'Confirm & Save' below."
                    awaitingLedgerAmount = true
                  },
                )
              },
              modifier =
                Modifier
                  .fillMaxWidth()
                  .height(48.dp)
                  .testTag("gateway_any_upi_app_button"),
              shape = RoundedCornerShape(14.dp),
              border = BorderStroke(1.dp, TraomGold.copy(alpha = 0.65f)),
            ) {
              Text(
                text =
                  if (useDirectUpiIntent) "Pay with Any Installed UPI App"
                  else "Try Direct UPI Link Anyway",
                style = MaterialTheme.typography.labelLarge.copy(fontWeight = FontWeight.Bold),
                color = TraomGold,
              )
            }
          }

          // Direct Confirm shortcut when user has already paid in a UPI app or wants to log & split right away
          TextButton(
            enabled = !isSaving,
            onClick = {
              val inputError =
                validatePayAndSplitInputs(
                  amountText = paidAmountText,
                  note = title,
                  hasScannedQrPayee = hasScannedQrPayee,
                )
              if (inputError != null) {
                validationError = inputError
                return@TextButton
              }
              validationError = null
              onClearSaveError()
              launchedAppLabel = "UPI"
              upiVerifiedFromApp = false
              lastIntentDeclined = false
              statusMessage =
                "Already paid ${formatCurrency(parsedPaidAmount, currency)} via UPI? Add optional UTR below and tap 'Confirm & Save'."
              awaitingLedgerAmount = true
            },
            modifier =
              Modifier
                .fillMaxWidth()
                .height(48.dp)
                .testTag("gateway_already_paid_button"),
          ) {
            Text(
              text = "Already paid via UPI? Confirm & Save to Ledger",
              style = MaterialTheme.typography.labelLarge.copy(fontWeight = FontWeight.SemiBold),
              color = TraomGold.copy(alpha = 0.9f),
            )
          }

          val msg = statusMessage
          if (msg != null) {
            Text(
              text = msg,
              style = MaterialTheme.typography.bodySmall,
              color = TraomWarning,
            )
          }
        }
      }
      }
    }
  }
}

@Composable
private fun AmountInputBlock(
  currency: String,
  currencySymbol: String,
  amountText: String,
  perHeadAmount: Double,
  isFocused: Boolean,
  onFocusChanged: (Boolean) -> Unit,
  onAmountChange: (String) -> Unit,
) {
  Column(verticalArrangement = Arrangement.spacedBy(12.dp)) {
    Row(
      modifier = Modifier.fillMaxWidth(),
      horizontalArrangement = Arrangement.SpaceBetween,
      verticalAlignment = Alignment.CenterVertically,
    ) {
      Text(
        text =
          buildAnnotatedString {
            withStyle(SpanStyle(color = TraomTextPrimary, fontWeight = FontWeight.SemiBold)) {
              append("Amount (${currency.uppercase(Locale.US)}) ")
            }
            withStyle(SpanStyle(color = TraomGold, fontWeight = FontWeight.Bold)) {
              append("*")
            }
          },
        style = MaterialTheme.typography.titleSmall,
      )
      Text(
        text = "${formatCurrency(perHeadAmount, currency)} / head",
        style = MaterialTheme.typography.labelLarge.copy(
          fontWeight = FontWeight.SemiBold,
          letterSpacing = 0.3.sp,
        ),
        color = TraomGold,
        modifier = Modifier.testTag("pay_split_per_head_preview"),
      )
    }

    // Giant dark rounded amount box matching Screenshot 2
    Surface(
      color = TraomSurface,
      shape = RoundedCornerShape(18.dp),
      border =
        BorderStroke(
          width = if (isFocused) 1.5.dp else 1.dp,
          color = if (isFocused) TraomGold.copy(alpha = 0.75f) else TraomBorder.copy(alpha = 0.7f),
        ),
      modifier = Modifier.fillMaxWidth().height(74.dp),
    ) {
      Row(
        modifier = Modifier.fillMaxSize().padding(horizontal = 20.dp),
        verticalAlignment = Alignment.CenterVertically,
      ) {
        Text(
          text = currencySymbol,
          style = MaterialTheme.typography.headlineMedium.copy(
            fontWeight = FontWeight.Bold,
            fontSize = 28.sp,
          ),
          color = TraomGold,
        )
        Spacer(modifier = Modifier.width(12.dp))
        Box(modifier = Modifier.weight(1f), contentAlignment = Alignment.CenterStart) {
          BasicTextField(
            value = amountText,
            onValueChange = { raw ->
              val filtered = raw.filter { it.isDigit() || it == '.' }
              val dotCount = filtered.count { it == '.' }
              if (dotCount <= 1 && filtered.length <= 9) {
                onAmountChange(filtered)
              }
            },
            singleLine = true,
            textStyle =
              MaterialTheme.typography.headlineLarge.copy(
                color = TraomTextPrimary,
                fontWeight = FontWeight.Bold,
                fontSize = 34.sp,
              ),
            cursorBrush = SolidColor(TraomGold),
            keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Decimal),
            modifier =
              Modifier
                .fillMaxWidth()
                .onFocusChanged { onFocusChanged(it.isFocused) }
                .testTag("gateway_amount_input"),
          )
        }
        Spacer(modifier = Modifier.width(10.dp))
        Text(
          text = currency.uppercase(Locale.US),
          style = MaterialTheme.typography.labelLarge.copy(
            letterSpacing = 1.sp,
            fontWeight = FontWeight.Medium,
          ),
          color = TraomTextSecondary,
        )
      }
    }

    // Quick-add chips: + ₹250, + ₹500, + ₹1,000
    Row(horizontalArrangement = Arrangement.spacedBy(10.dp)) {
      listOf(250 to "+ ${currencySymbol}250", 500 to "+ ${currencySymbol}500", 1000 to "+ ${currencySymbol}1,000")
        .forEach { (delta, label) ->
          Surface(
            onClick = {
              val current = amountText.toDoubleOrNull() ?: 0.0
              onAmountChange(formatAmountInputNumber(current + delta))
            },
            color = TraomSurface,
            shape = RoundedCornerShape(12.dp),
            border = BorderStroke(1.dp, TraomBorder.copy(alpha = 0.7f)),
            modifier = Modifier.height(40.dp).testTag("pay_quick_add_$delta"),
          ) {
            Box(
              contentAlignment = Alignment.Center,
              modifier = Modifier.padding(horizontal = 14.dp),
            ) {
              Text(
                text = label,
                style = MaterialTheme.typography.labelLarge.copy(fontWeight = FontWeight.SemiBold),
                color = TraomTextPrimary,
              )
            }
          }
        }
    }
  }
}

@Composable
private fun NoteInputBlock(
  title: String,
  isFocused: Boolean,
  onFocusChanged: (Boolean) -> Unit,
  onTitleChange: (String) -> Unit,
) {
  Column(verticalArrangement = Arrangement.spacedBy(10.dp)) {
    Text(
      text =
        buildAnnotatedString {
          withStyle(SpanStyle(color = TraomTextPrimary, fontWeight = FontWeight.SemiBold)) {
            append("What was this for? ")
          }
          withStyle(SpanStyle(color = TraomGold, fontWeight = FontWeight.Bold)) {
            append("*")
          }
        },
      style = MaterialTheme.typography.titleSmall,
    )

    Surface(
      color = TraomSurface,
      shape = RoundedCornerShape(16.dp),
      border =
        BorderStroke(
          width = if (isFocused) 1.5.dp else 1.dp,
          color = if (isFocused) TraomGold.copy(alpha = 0.75f) else TraomBorder.copy(alpha = 0.7f),
        ),
      modifier = Modifier.fillMaxWidth().height(58.dp),
    ) {
      Box(
        modifier = Modifier.fillMaxSize().padding(horizontal = 18.dp),
        contentAlignment = Alignment.CenterStart,
      ) {
        BasicTextField(
          value = title,
          onValueChange = { onTitleChange(it.take(100)) },
          singleLine = true,
          textStyle = MaterialTheme.typography.bodyLarge.copy(color = TraomTextPrimary),
          cursorBrush = SolidColor(TraomGold),
          keyboardOptions = KeyboardOptions(capitalization = KeyboardCapitalization.Sentences),
          modifier =
            Modifier
              .fillMaxWidth()
              .onFocusChanged { onFocusChanged(it.isFocused) }
              .testTag("gateway_title_input"),
        )
      }
    }
  }
}
