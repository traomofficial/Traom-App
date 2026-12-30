package com.example.ui.screens

import android.app.Activity
import android.content.ActivityNotFoundException
import android.content.ClipData
import android.content.ClipboardManager
import android.content.Context
import android.content.Intent
import android.net.Uri
import android.widget.Toast
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.result.ActivityResult
import androidx.activity.result.contract.ActivityResultContracts
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.ExperimentalLayoutApi
import androidx.compose.foundation.layout.FlowRow
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.background
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.foundation.verticalScroll
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.CheckCircle
import androidx.compose.material.icons.filled.ContentCopy
import androidx.compose.material.icons.filled.ErrorOutline
import androidx.compose.material.icons.filled.Info
import androidx.compose.material.icons.filled.Payment
import androidx.compose.material.icons.filled.QrCodeScanner
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.FilterChip
import androidx.compose.material3.FilterChipDefaults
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
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.input.KeyboardCapitalization
import androidx.compose.ui.text.input.KeyboardType
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import com.example.data.model.MemberSettlement
import com.example.ui.components.ParsedUpiQr
import com.example.ui.components.TraomDialogProperties
import com.example.ui.components.TraomTextField
import com.example.ui.components.formatCurrency
import com.example.ui.components.traomDialogModifier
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
import java.net.URLDecoder
import java.net.URLEncoder
import java.util.Locale

sealed interface WalletPaymentOutcome {
  data class Success(
    val amount: Double,
    val currency: String,
    val title: String,
    val channel: String,
    val referenceCode: String,
  ) : WalletPaymentOutcome

  data class Failed(
    val amount: Double,
    val currency: String,
    val title: String,
    val reason: String,
  ) : WalletPaymentOutcome
}

@Composable
fun WalletPaymentOutcomeDialog(
  outcome: WalletPaymentOutcome,
  onDismiss: () -> Unit,
  onRetry: () -> Unit = {},
) {
  val isSuccess = outcome is WalletPaymentOutcome.Success
  AlertDialog(
    onDismissRequest = onDismiss,
    properties = TraomDialogProperties,
    modifier = Modifier.traomDialogModifier().testTag("wallet_payment_outcome_dialog"),
    containerColor = TraomSurface,
    icon = {
      Icon(
        imageVector = if (isSuccess) Icons.Filled.CheckCircle else Icons.Filled.ErrorOutline,
        contentDescription = if (isSuccess) "Payment Saved" else "Payment Failed",
        tint = if (isSuccess) TraomSuccess else TraomError,
        modifier = Modifier.size(44.dp),
      )
    },
    title = {
      Text(
        text = if (isSuccess) "Payment Recorded" else "Payment Failed",
        color = if (isSuccess) TraomSuccess else TraomError,
        fontWeight = FontWeight.Bold,
      )
    },
    text = {
      Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
        when (outcome) {
          is WalletPaymentOutcome.Success -> {
            if (outcome.amount > 0.0) {
              Text(
                text = formatCurrency(outcome.amount, outcome.currency),
                style = MaterialTheme.typography.headlineSmall.copy(fontWeight = FontWeight.Bold),
                color = TraomGold,
              )
            }
            Text(
              text = "${outcome.title} has been saved and split with your trip crew.",
              style = MaterialTheme.typography.bodyMedium,
              color = TraomTextPrimary,
            )
            Surface(
              color = TraomSurfaceElevated,
              shape = RoundedCornerShape(10.dp),
              border = BorderStroke(1.dp, TraomBorder),
              modifier = Modifier.fillMaxWidth(),
            ) {
              Column(
                modifier = Modifier.padding(10.dp),
                verticalArrangement = Arrangement.spacedBy(4.dp),
              ) {
                val channelLabel =
                  when (outcome.channel) {
                    "UPI_GATEWAY" -> "UPI Payment"
                    "CASH_LOG" -> "Cash / Direct Log"
                    else -> "Shared Wallet"
                  }
                Text(
                  text = "Method: $channelLabel",
                  style = MaterialTheme.typography.labelMedium,
                  color = TraomTextSecondary,
                )
                Text(
                  text = "Reference: ${outcome.referenceCode}",
                  style = MaterialTheme.typography.labelMedium,
                  color = TraomGold,
                )
              }
            }
          }
          is WalletPaymentOutcome.Failed -> {
            if (outcome.amount > 0.0) {
              Text(
                text = formatCurrency(outcome.amount, outcome.currency),
                style = MaterialTheme.typography.titleLarge.copy(fontWeight = FontWeight.Bold),
                color = TraomError,
              )
            }
            Text(
              text = outcome.reason,
              style = MaterialTheme.typography.bodyMedium,
              color = TraomTextPrimary,
            )
            Text(
              text = "No entry was saved to your trip ledger. You can retry safely.",
              style = MaterialTheme.typography.bodySmall,
              color = TraomTextSecondary,
            )
          }
        }
      }
    },
    confirmButton = {
      if (outcome is WalletPaymentOutcome.Failed) {
        Button(
          onClick = {
            onDismiss()
            onRetry()
          },
          colors = ButtonDefaults.buttonColors(containerColor = TraomGold, contentColor = TraomOnGold),
          modifier = Modifier.testTag("payment_outcome_retry_button"),
        ) {
          Text("Retry Payment", fontWeight = FontWeight.Bold)
        }
      } else {
        Button(
          onClick = onDismiss,
          colors = ButtonDefaults.buttonColors(containerColor = TraomGold, contentColor = TraomOnGold),
          modifier = Modifier.testTag("payment_outcome_done_button"),
        ) {
          Text("Done", fontWeight = FontWeight.Bold)
        }
      }
    },
    dismissButton = {
      if (outcome is WalletPaymentOutcome.Failed) {
        TextButton(onClick = onDismiss, modifier = Modifier.testTag("payment_outcome_dismiss_button")) {
          Text("Dismiss", color = TraomTextSecondary)
        }
      }
    },
  )
}

enum class UpiGatewayApp(val label: String, val packageName: String, val accentColor: Color) {
  GPAY("Google Pay", "com.google.android.apps.nbu.paisa.user", Color(0xFF4285F4)),
  PHONEPE("PhonePe", "com.phonepe.app", Color(0xFFA855F7)),
  PAYTM("Paytm", "net.one97.paytm", Color(0xFF00BAF2)),
  BHIM("BHIM UPI", "in.org.npci.upiapp", Color(0xFFF97316)),
}

private fun parseRawUpiQueryMap(rawUri: String): LinkedHashMap<String, String> {
  val params = LinkedHashMap<String, String>()
  val qIdx = rawUri.indexOf('?')
  if (qIdx < 0 || qIdx >= rawUri.lastIndex) return params
  rawUri.substring(qIdx + 1).split("&").forEach { pair ->
    val eqIdx = pair.indexOf('=')
    if (eqIdx > 0) {
      val key = pair.substring(0, eqIdx).trim().lowercase(Locale.US)
      val rawVal = pair.substring(eqIdx + 1).trim()
      // Preserve literal '+' inside cryptographic Base64 `sign` tokens so NPCI signature stays valid
      val safeToDecode = if (key == "sign") rawVal.replace("+", "%2B") else rawVal
      val decoded = runCatching { URLDecoder.decode(safeToDecode, "UTF-8") }.getOrElse { rawVal }
      if (key.isNotBlank() && decoded.isNotBlank()) {
        params[key] = decoded
      }
    }
  }
  return params
}

/**
 * Returns true if the scanned raw QR URI carries genuine merchant metadata
 * (a non-zero Merchant Category Code `mc`, NPCI `orgid`, or cryptographic `sign`).
 */
internal fun isVerifiedMerchantQrUri(rawQrUri: String): Boolean {
  val trimmed = rawQrUri.trim()
  if (!trimmed.startsWith("upi://pay", ignoreCase = true) && !trimmed.contains("://pay?", ignoreCase = true)) {
    return false
  }
  val params = parseRawUpiQueryMap(trimmed)
  val mc = params["mc"].orEmpty().trim()
  val hasMerchantCategory = mc.isNotBlank() && mc != "0000"
  val hasMerchantId = !params["mid"].isNullOrBlank() || !params["msid"].isNullOrBlank()
  val hasSignature = !params["sign"].isNullOrBlank() || !params["orgid"].isNullOrBlank()
  return hasMerchantCategory || hasMerchantId || hasSignature
}

/**
 * Returns true ONLY when the raw QR carries an NPCI cryptographic `sign` parameter for a matching VPA.
 * PhonePe/GPay flag unsigned third-party `upi://pay` intents (especially personal VPAs) with the
 * "You can pay up to ₹2,000 with QR codes via gallery" popup even for ₹1 transfers.
 */
internal fun isSignedMerchantQrUri(rawQrUri: String, payeeUpiId: String = ""): Boolean {
  val trimmed = rawQrUri.trim()
  if (!trimmed.startsWith("upi://pay", ignoreCase = true) && !trimmed.contains("://pay?", ignoreCase = true)) {
    return false
  }
  val params = parseRawUpiQueryMap(trimmed)
  if (params["sign"].isNullOrBlank()) return false
  val qrVpa = params["pa"].orEmpty().trim()
  return payeeUpiId.isBlank() || qrVpa.equals(payeeUpiId.trim(), ignoreCase = true)
}

/**
 * Determines whether TRAOM should copy the UPI ID and open the payment app directly (avoiding
 * PhonePe/GPay's third-party `upi://pay` gallery-QR popup/block) instead of firing a raw `upi://pay` intent.
 */
internal fun shouldUseDirectUpiAppLaunch(payeeUpiId: String, rawQrUri: String = ""): Boolean {
  val cleanVpa = payeeUpiId.trim()
  if (!cleanVpa.contains("@")) return true
  return !isSignedMerchantQrUri(rawQrUri, cleanVpa)
}

internal const val NPCI_PERSONAL_QR_INTENT_LIMIT = 2000.0

internal enum class UpiQrLaunchStrategy {
  /** Verified business/merchant QR -> send `upi://pay` intent directly for any amount (no ₹2,000 cap). */
  MERCHANT_UPI_INTENT,
  /** Personal/P2P QR up to ₹2,000 -> send `upi://pay` intent directly to open the UPI app's Pay screen. */
  PERSONAL_UPI_INTENT_UP_TO_2K,
  /** Personal/P2P QR over ₹2,000 -> copy mobile/UPI ID & open app directly to avoid NPCI ₹2,000 cap. */
  PERSONAL_COPY_AND_OPEN,
  /** No QR / no UPI ID -> open selected UPI app directly and confirm on return. */
  APP_ONLY_OPEN,
}

private val PHONEPE_MERCHANT_VPA_REGEX = Regex("^q\\d+@(ybl|ibl|axl)$", RegexOption.IGNORE_CASE)

internal fun isKnownIndianMerchantVpa(payeeUpiId: String): Boolean {
  val clean = payeeUpiId.trim().lowercase(Locale.US)
  if (!clean.contains("@")) return false
  val handle = clean.substringBefore("@")
  val domain = clean.substringAfter("@")
  return handle.startsWith("paytmqr") ||
    handle.startsWith("bharatpe") ||
    handle.startsWith("gpay-") ||
    domain.startsWith("okbiz") ||
    domain.startsWith("mairtel") ||
    PHONEPE_MERCHANT_VPA_REGEX.matches(clean)
}

internal fun resolveUpiQrLaunchStrategy(
  payeeUpiId: String,
  rawQrUri: String = "",
  amount: Double = 0.0,
): UpiQrLaunchStrategy {
  val cleanVpa = payeeUpiId.trim()
  if (!cleanVpa.contains("@")) return UpiQrLaunchStrategy.APP_ONLY_OPEN
  if (isVerifiedMerchantQrUri(rawQrUri) || isKnownIndianMerchantVpa(cleanVpa)) {
    return UpiQrLaunchStrategy.MERCHANT_UPI_INTENT
  }
  return if (amount > NPCI_PERSONAL_QR_INTENT_LIMIT) {
    UpiQrLaunchStrategy.PERSONAL_COPY_AND_OPEN
  } else {
    UpiQrLaunchStrategy.PERSONAL_UPI_INTENT_UP_TO_2K
  }
}

/**
 * Extracts a 10-digit Indian mobile number from phone-based VPAs such as `8433412947@ptyes` or `918433412947@ybl`.
 */
internal fun extractMobileFromUpiId(upiId: String): String? {
  val handle = upiId.trim().substringBefore("@", missingDelimiterValue = "").trim()
  val digitsOnly = handle.filter { it.isDigit() }
  if (digitsOnly.length != handle.length) return null
  return when {
    digitsOnly.length == 10 && digitsOnly[0] in '6'..'9' -> digitsOnly
    digitsOnly.length == 12 && digitsOnly.startsWith("91") && digitsOnly[2] in '6'..'9' ->
      digitsOnly.substring(2)
    else -> null
  }
}

/**
 * Builds clean NPCI-compliant UPI query parameters:
 * - Preserves verified merchant QR parameters (`mc`, `mid`, `orgid`, `sign`, etc.) when paying a
 *   scanned merchant QR so UPI apps do not downgrade it to an unverified gallery QR.
 * - Omits bogus merchant-only `tr` parameters for personal/P2P VPAs so PhonePe/GPay do not reject
 *   or flag the intent as an unverified merchant request.
 */
internal fun buildUpiPaymentQueryParams(
  payeeUpiId: String,
  payeeName: String,
  amount: Double,
  currencyCode: String = "INR",
  note: String = "",
  rawQrUri: String = "",
): LinkedHashMap<String, String> {
  val cleanVpa = payeeUpiId.trim()
  val cleanName = payeeName.trim().ifBlank { "TRAOM Trip Payee" }.take(50)
  val cleanNote = note.trim().replace(Regex("\\s+"), " ").take(50)
  val safeCurrency = if (currencyCode.equals("INR", ignoreCase = true)) "INR" else "INR"

  if (isVerifiedMerchantQrUri(rawQrUri)) {
    val qrParams = parseRawUpiQueryMap(rawQrUri)
    val qrVpa = qrParams["pa"].orEmpty().trim()
    if (qrVpa.equals(cleanVpa, ignoreCase = true)) {
      val result = LinkedHashMap<String, String>(qrParams)
      val isSigned = !result["sign"].isNullOrBlank()
      result.putIfAbsent("cu", safeCurrency)
      if (amount > 0.0 && (!isSigned || result["am"].isNullOrBlank())) {
        result["am"] = String.format(Locale.US, "%.2f", amount)
      }
      if (!isSigned && cleanNote.isNotBlank()) {
        result["tn"] = cleanNote
      }
      return result
    }
  }

  val params = LinkedHashMap<String, String>()
  params["pa"] = cleanVpa
  params["pn"] = cleanName
  if (amount > 0.0) {
    params["am"] = String.format(Locale.US, "%.2f", amount)
  }
  params["cu"] = safeCurrency
  if (cleanNote.isNotBlank()) {
    params["tn"] = cleanNote
  }
  return params
}

private fun hasNonBlankRawQueryParam(queryString: String, targetKey: String): Boolean {
  if (queryString.isBlank()) return false
  val lowerTarget = targetKey.lowercase(Locale.US)
  return queryString.split('&').any { pair ->
    val eqIdx = pair.indexOf('=')
    if (eqIdx <= 0) return@any false
    val key = pair.substring(0, eqIdx).trim().lowercase(Locale.US)
    val value = pair.substring(eqIdx + 1).trim()
    key == lowerTarget && value.isNotBlank()
  }
}

private fun encodeUpiQueryValue(key: String, value: String): String {
  if (key == "pa" || key == "cu" || key == "mc" || key == "am" || key == "mode") {
    // Keep '@' unencoded in pa= per NPCI UPI deep-link spec (some UPI handlers reject pa=foo%40bar)
    return URLEncoder.encode(value, "UTF-8").replace("%40", "@").replace("+", "%20")
  }
  return URLEncoder.encode(value, "UTF-8").replace("+", "%20")
}

/**
 * Pure-JVM builder for NPCI `upi://pay` URI strings:
 * - For cryptographically signed merchant QRs (`sign` present for the matching VPA), preserves the
 *   EXACT raw scanned query string verbatim (key order, encoding, `+`/`/`/`=` inside `sign`, `pn`,
 *   `tn`, etc.) so PhonePe/GPay/Paytm do not reject the NPCI signature. Only appends `am` if absent
 *   and `amount > 0`, or `cu` if absent.
 * - For unsigned QRs / manual VPAs, encodes values cleanly while keeping `@` unencoded in `pa=`.
 */
internal fun buildUpiPaymentUriString(
  payeeUpiId: String,
  payeeName: String,
  amount: Double,
  currencyCode: String = "INR",
  note: String = "",
  rawQrUri: String = "",
): String {
  val safeCurrency = if (currencyCode.equals("INR", ignoreCase = true)) "INR" else "INR"
  if (isSignedMerchantQrUri(rawQrUri, payeeUpiId)) {
    val trimmed = rawQrUri.trim()
    val schemeEnd = trimmed.indexOf("://")
    val normalizedBase =
      if (schemeEnd > 0 && !trimmed.substring(0, schemeEnd).equals("upi", ignoreCase = true)) {
        "upi" + trimmed.substring(schemeEnd)
      } else {
        trimmed
      }
    val fragmentIdx = normalizedBase.indexOf('#')
    val baseNoFragment = if (fragmentIdx >= 0) normalizedBase.substring(0, fragmentIdx) else normalizedBase
    val qIdx = baseNoFragment.indexOf('?')
    val existingQuery = if (qIdx >= 0 && qIdx < baseNoFragment.lastIndex) baseNoFragment.substring(qIdx + 1) else ""
    val additions = ArrayList<String>(2)
    if (amount > 0.0 && !hasNonBlankRawQueryParam(existingQuery, "am")) {
      additions += "am=${String.format(Locale.US, "%.2f", amount)}"
    }
    if (!hasNonBlankRawQueryParam(existingQuery, "cu")) {
      additions += "cu=$safeCurrency"
    }
    if (additions.isEmpty()) return baseNoFragment
    val separator =
      when {
        qIdx < 0 -> "?"
        baseNoFragment.endsWith("?") || baseNoFragment.endsWith("&") -> ""
        else -> "&"
      }
    return baseNoFragment + separator + additions.joinToString("&")
  }

  val queryParams =
    buildUpiPaymentQueryParams(
      payeeUpiId = payeeUpiId,
      payeeName = payeeName,
      amount = amount,
      currencyCode = safeCurrency,
      note = note,
      rawQrUri = rawQrUri,
    )
  val encodedQuery =
    queryParams.entries.joinToString("&") { (k, v) -> "$k=${encodeUpiQueryValue(k, v)}" }
  return "upi://pay?$encodedQuery"
}

fun buildUpiPaymentUri(
  payeeUpiId: String,
  payeeName: String,
  amount: Double,
  currencyCode: String,
  note: String,
  referenceCode: String = "",
  rawQrUri: String = "",
): Uri =
  Uri.parse(
    buildUpiPaymentUriString(
      payeeUpiId = payeeUpiId,
      payeeName = payeeName,
      amount = amount,
      currencyCode = currencyCode,
      note = note,
      rawQrUri = rawQrUri,
    )
  )

internal fun copyTextToClipboard(
  context: Context,
  label: String,
  value: String,
  toastMessage: String,
) {
  val clean = value.trim()
  if (clean.isBlank()) return
  val clipboard = context.getSystemService(Context.CLIPBOARD_SERVICE) as? ClipboardManager
  clipboard?.setPrimaryClip(ClipData.newPlainText(label, clean))
  Toast.makeText(context, toastMessage, Toast.LENGTH_LONG).show()
}

internal fun copyUpiIdToClipboard(context: Context, upiId: String, targetAppLabel: String? = null) {
  val clean = upiId.trim()
  if (clean.isBlank()) return
  val msg =
    if (!targetAppLabel.isNullOrBlank()) {
      "Copied $clean — paste in $targetAppLabel to pay"
    } else {
      "Copied UPI ID: $clean"
    }
  copyTextToClipboard(context, "UPI ID", clean, msg)
}

internal enum class UpiGatewayOutcome {
  SUCCESS,
  FAILED,
  CANCELLED,
}

internal data class UpiPaymentReceipt(
  val outcome: UpiGatewayOutcome,
  val upiTxnId: String = "",
  val approvalRefNo: String = "",
  val responseCode: String = "",
  val verificationSource: String = "SELF_LOGGED",
)

internal fun parseUpiActivityResult(
  resultCode: Int,
  statusExtra: String?,
  responseExtra: String?,
): UpiPaymentReceipt {
  val params = LinkedHashMap<String, String>()
  val rawResponse = responseExtra.orEmpty().trim()
  if (rawResponse.isNotBlank()) {
    rawResponse.split("&").forEach { pair ->
      val idx = pair.indexOf('=')
      if (idx > 0) {
        val k = pair.substring(0, idx).trim().lowercase(Locale.US)
        val v =
          runCatching { URLDecoder.decode(pair.substring(idx + 1).trim(), "UTF-8") }
            .getOrElse { pair.substring(idx + 1).trim() }
        if (k.isNotBlank() && v.isNotBlank()) {
          params[k] = v
        }
      }
    }
  }

  val statusCombined =
    listOfNotNull(
      params["status"],
      statusExtra?.takeIf { it.isNotBlank() },
      rawResponse.takeIf { !it.contains("=") && it.isNotBlank() },
    ).joinToString(" ").lowercase(Locale.US)

  val responseCode = params["responsecode"].orEmpty().trim()
  val approvalRefNo = params["approvalrefno"].orEmpty().trim().take(80)
  val rawTxnId =
    params["txnid"].orEmpty().trim()
      .ifBlank { approvalRefNo }
      .ifBlank { params["txnref"].orEmpty().trim() }
      .take(80)

  val outcome =
    when {
      statusCombined.contains("fail") ||
        statusCombined.contains("declin") ||
        statusCombined.contains("error") ||
        statusCombined.contains("abort") -> UpiGatewayOutcome.FAILED
      statusCombined.contains("cancel") -> UpiGatewayOutcome.CANCELLED
      statusCombined.contains("success") ||
        statusCombined.contains("submitted") ||
        responseCode == "00" -> UpiGatewayOutcome.SUCCESS
      resultCode == Activity.RESULT_OK -> UpiGatewayOutcome.SUCCESS
      else -> UpiGatewayOutcome.CANCELLED
    }

  val hasVerifiedBankProof =
    outcome == UpiGatewayOutcome.SUCCESS &&
      (responseCode == "00" ||
        (statusCombined.contains("success") && (rawTxnId.isNotBlank() || approvalRefNo.isNotBlank())))

  val verificationSource =
    when {
      hasVerifiedBankProof -> "UPI_APP_VERIFIED"
      outcome == UpiGatewayOutcome.SUCCESS && rawTxnId.isNotBlank() -> "UTR_RECORDED"
      else -> "SELF_LOGGED"
    }

  return UpiPaymentReceipt(
    outcome = outcome,
    upiTxnId = rawTxnId,
    approvalRefNo = approvalRefNo,
    responseCode = responseCode,
    verificationSource = verificationSource,
  )
}

internal fun evaluateUpiResult(result: ActivityResult): UpiPaymentReceipt =
  parseUpiActivityResult(
    resultCode = result.resultCode,
    statusExtra = result.data?.getStringExtra("Status"),
    responseExtra = result.data?.getStringExtra("response"),
  )

internal fun launchPaymentAppRedirect(
  context: Context,
  app: UpiGatewayApp,
  upiUri: Uri?,
  preferDirectAppLaunch: Boolean = true,
  launchForResult: (Intent) -> Unit,
  onDirectAppOpened: () -> Unit,
  onNoPaymentApp: () -> Unit,
) {
  if (!preferDirectAppLaunch && upiUri != null) {
    val targeted = Intent(Intent.ACTION_VIEW, upiUri).apply { setPackage(app.packageName) }
    try {
      launchForResult(targeted)
      return
    } catch (_: Exception) {
      // Chosen UPI app not installed or declined targeted intent; try system UPI chooser next
    }
    try {
      val generic = Intent(Intent.ACTION_VIEW, upiUri)
      val hasAnyUpiHandler =
        runCatching { context.packageManager.queryIntentActivities(generic, 0).isNotEmpty() }
          .getOrDefault(true)
      if (hasAnyUpiHandler) {
        launchForResult(Intent.createChooser(generic, "Pay via UPI"))
        return
      }
    } catch (_: Exception) {
      // Fall through to direct app launch
    }
  }

  val directLaunch =
    runCatching { context.packageManager.getLaunchIntentForPackage(app.packageName) }.getOrNull()
  if (directLaunch != null) {
    try {
      directLaunch.addFlags(Intent.FLAG_ACTIVITY_NEW_TASK)
      context.startActivity(directLaunch)
      onDirectAppOpened()
      return
    } catch (_: Exception) {
      // Fall through to generic UPI intent fallback
    }
  }

  onNoPaymentApp()
}

internal fun launchGenericUpiChooser(
  context: Context,
  upiUri: Uri,
  launchForResult: (Intent) -> Unit,
  onNoPaymentApp: () -> Unit,
) {
  try {
    val generic = Intent(Intent.ACTION_VIEW, upiUri)
    val hasAnyUpiHandler =
      runCatching { context.packageManager.queryIntentActivities(generic, 0).isNotEmpty() }
        .getOrDefault(true)
    if (hasAnyUpiHandler) {
      launchForResult(Intent.createChooser(generic, "Pay via UPI"))
      return
    }
  } catch (_: Exception) {
    // Fall through to onNoPaymentApp
  }
  onNoPaymentApp()
}

@Composable
internal fun UpiAppSelectorGrid(
  enabled: Boolean,
  heading: String = "Open UPI App to Pay",
  subtitle: String? = "Tap an app to authorize",
  onSelectApp: (UpiGatewayApp) -> Unit,
) {
  Column(verticalArrangement = Arrangement.spacedBy(12.dp)) {
    Row(
      modifier = Modifier.fillMaxWidth(),
      horizontalArrangement = Arrangement.SpaceBetween,
      verticalAlignment = Alignment.CenterVertically,
    ) {
      Text(
        text = heading,
        style = MaterialTheme.typography.titleSmall.copy(fontWeight = FontWeight.SemiBold),
        color = TraomTextPrimary,
        maxLines = 1,
        overflow = TextOverflow.Ellipsis,
        modifier = Modifier.weight(1f, fill = false),
      )
      if (!subtitle.isNullOrBlank()) {
        Spacer(modifier = Modifier.width(8.dp))
        Text(
          text = subtitle,
          style = MaterialTheme.typography.bodySmall,
          color = TraomTextSecondary,
          maxLines = 1,
        )
      }
    }
    UpiGatewayApp.entries.chunked(2).forEach { rowApps ->
      Row(
        modifier = Modifier.fillMaxWidth(),
        horizontalArrangement = Arrangement.spacedBy(12.dp),
      ) {
        rowApps.forEach { app ->
          Surface(
            onClick = { onSelectApp(app) },
            enabled = enabled,
            modifier =
              Modifier
                .weight(1f)
                .height(60.dp)
                .testTag("gateway_app_${app.name.lowercase()}"),
            shape = RoundedCornerShape(16.dp),
            color = if (enabled) com.example.ui.theme.TraomGoldTintBgDeep else TraomSurfaceElevated,
            border =
              BorderStroke(
                width = 1.2.dp,
                color = if (enabled) TraomGold.copy(alpha = 0.65f) else TraomBorder,
              ),
          ) {
            Row(
              modifier = Modifier.fillMaxWidth().padding(horizontal = 12.dp),
              horizontalArrangement = Arrangement.Center,
              verticalAlignment = Alignment.CenterVertically,
            ) {
              Box(
                modifier =
                  Modifier
                    .size(10.dp)
                    .clip(CircleShape)
                    .background(if (enabled) app.accentColor else TraomTextSecondary.copy(alpha = 0.4f))
              )
              Spacer(modifier = Modifier.width(10.dp))
              Text(
                text = app.label,
                style = MaterialTheme.typography.titleSmall.copy(fontWeight = FontWeight.Bold),
                color = if (enabled) TraomGold else TraomTextSecondary,
                maxLines = 1,
                overflow = TextOverflow.Ellipsis,
              )
            }
          }
        }
      }
    }
  }
}

@Composable
internal fun CopyUpiActionRow(
  upiId: String,
  copied: Boolean,
  onCopy: () -> Unit,
  onCopyMobile: ((String) -> Unit)? = null,
) {
  if (upiId.trim().isBlank()) return
  val mobileNumber = remember(upiId) { extractMobileFromUpiId(upiId) }
  var mobileCopied by remember(upiId) { mutableStateOf(false) }

  Column(verticalArrangement = Arrangement.spacedBy(6.dp)) {
    Surface(
      onClick = onCopy,
      color = if (copied) TraomSuccess.copy(alpha = 0.14f) else TraomSurfaceElevated,
      shape = RoundedCornerShape(10.dp),
      border = BorderStroke(1.dp, if (copied) TraomSuccess else TraomBorder),
      modifier = Modifier.fillMaxWidth().testTag("wallet_copy_upi_button"),
    ) {
      Row(
        modifier = Modifier.padding(horizontal = 12.dp, vertical = 10.dp),
        verticalAlignment = Alignment.CenterVertically,
        horizontalArrangement = Arrangement.SpaceBetween,
      ) {
        Row(verticalAlignment = Alignment.CenterVertically, modifier = Modifier.weight(1f)) {
          Icon(
            imageVector = if (copied) Icons.Filled.CheckCircle else Icons.Filled.ContentCopy,
            contentDescription = "Copy UPI ID",
            tint = if (copied) TraomSuccess else TraomGold,
            modifier = Modifier.size(16.dp),
          )
          Spacer(modifier = Modifier.width(8.dp))
          Text(
            text = if (copied) "UPI ID copied! Paste in PhonePe / GPay" else "Copy UPI ID: ${upiId.trim()}",
            style = MaterialTheme.typography.labelMedium,
            color = if (copied) TraomSuccess else TraomTextPrimary,
            maxLines = 1,
            overflow = TextOverflow.Ellipsis,
          )
        }
        Spacer(modifier = Modifier.width(8.dp))
        Text(
          text = if (copied) "Copied" else "Copy",
          style = MaterialTheme.typography.labelMedium.copy(fontWeight = FontWeight.Bold),
          color = if (copied) TraomSuccess else TraomGold,
        )
      }
    }

    if (mobileNumber != null && onCopyMobile != null) {
      Surface(
        onClick = {
          onCopyMobile(mobileNumber)
          mobileCopied = true
        },
        color = if (mobileCopied) TraomSuccess.copy(alpha = 0.14f) else TraomSurfaceElevated,
        shape = RoundedCornerShape(10.dp),
        border = BorderStroke(1.dp, if (mobileCopied) TraomSuccess else TraomBorder),
        modifier = Modifier.fillMaxWidth().testTag("wallet_copy_mobile_button"),
      ) {
        Row(
          modifier = Modifier.padding(horizontal = 12.dp, vertical = 10.dp),
          verticalAlignment = Alignment.CenterVertically,
          horizontalArrangement = Arrangement.SpaceBetween,
        ) {
          Row(verticalAlignment = Alignment.CenterVertically, modifier = Modifier.weight(1f)) {
            Icon(
              imageVector = if (mobileCopied) Icons.Filled.CheckCircle else Icons.Filled.ContentCopy,
              contentDescription = "Copy Mobile Number",
              tint = if (mobileCopied) TraomSuccess else TraomGold,
              modifier = Modifier.size(16.dp),
            )
            Spacer(modifier = Modifier.width(8.dp))
            Text(
              text =
                if (mobileCopied) "Mobile copied! Pay via Mobile Number"
                else "Copy Mobile Number: $mobileNumber",
              style = MaterialTheme.typography.labelMedium,
              color = if (mobileCopied) TraomSuccess else TraomTextPrimary,
              maxLines = 1,
              overflow = TextOverflow.Ellipsis,
            )
          }
          Spacer(modifier = Modifier.width(8.dp))
          Text(
            text = if (mobileCopied) "Copied" else "Copy",
            style = MaterialTheme.typography.labelMedium.copy(fontWeight = FontWeight.Bold),
            color = if (mobileCopied) TraomSuccess else TraomGold,
          )
        }
      }
    }
  }
}

@Composable
internal fun DirectUpiModeNoticeCard(
  hasUpiId: Boolean,
  amount: Double = 0.0,
) {
  Surface(
    color = TraomSurfaceElevated,
    shape = RoundedCornerShape(10.dp),
    border = BorderStroke(1.dp, TraomGold.copy(alpha = 0.45f)),
    modifier = Modifier.fillMaxWidth().testTag("wallet_npci_limit_notice"),
  ) {
    Row(
      modifier = Modifier.padding(horizontal = 10.dp, vertical = 8.dp),
      verticalAlignment = Alignment.Top,
    ) {
      Icon(
        imageVector = Icons.Filled.Info,
        contentDescription = "Direct UPI pay mode info",
        tint = TraomGold,
        modifier = Modifier.size(16.dp).padding(top = 1.dp),
      )
      Spacer(modifier = Modifier.width(8.dp))
      Text(
        text =
          when {
            !hasUpiId ->
              "Tap any UPI app below to pay directly, then return here to record your settlement."
            amount > NPCI_PERSONAL_QR_INTENT_LIMIT ->
              "Over ₹2,000: tapping PhonePe / GPay / Paytm / BHIM copies the UPI ID or mobile number & opens the app directly (no ₹2,000 limit)."
            else ->
              "Up to ₹2,000: tapping PhonePe / GPay / Paytm / BHIM opens the Pay screen directly. If PhonePe shows a ₹2,000 notice, tap DISMISS to pay."
          },
        style = MaterialTheme.typography.bodySmall,
        color = TraomTextSecondary,
      )
    }
  }
}

@Composable
fun PayViaSharedWalletDialog(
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
  PayAndSplitBillDialog(
    currency = currency,
    tripName = tripName,
    crewMembers = crewMembers,
    currentUserId = currentUserId,
    currentUserName = currentUserName,
    initialQr = initialQr,
    sessionKey = sessionKey,
    isSaving = isSaving,
    saveError = saveError,
    onClearSaveError = onClearSaveError,
    onOpenQrScanner = onOpenQrScanner,
    onDismiss = onDismiss,
    onPaymentFailed = onPaymentFailed,
    onCompletePayment = onCompletePayment,
  )
}

@Composable
fun SettleDuesDialog(
  currency: String,
  targetMember: MemberSettlement,
  suggestedAmount: Double,
  isSaving: Boolean = false,
  saveError: String? = null,
  onClearSaveError: () -> Unit = {},
  onDismiss: () -> Unit,
  onPaymentFailed: (amount: Double, title: String, reason: String) -> Unit = { _, _, _ -> },
  onConfirmSettlement: (
    amount: Double,
    channel: String,
    payeeUpiId: String,
    upiTxnId: String,
    verificationSource: String,
  ) -> Unit,
) {
  val context = LocalContext.current
  val settleKey = "${targetMember.uid}_${suggestedAmount.toLong()}"
  var amountText by rememberSaveable(settleKey) {
    mutableStateOf(
      if (suggestedAmount > 0.5) String.format(Locale.US, "%.0f", suggestedAmount) else ""
    )
  }
  var payeeUpiId by rememberSaveable(targetMember.uid, targetMember.upiId) {
    mutableStateOf(targetMember.upiId.trim())
  }
  val isAutoFilledUpi =
    targetMember.upiId.trim().isNotBlank() &&
      payeeUpiId.trim().equals(targetMember.upiId.trim(), ignoreCase = true)
  var manualUtr by rememberSaveable(settleKey) { mutableStateOf("") }
  var statusMessage by rememberSaveable(settleKey) { mutableStateOf<String?>(null) }
  var upiCopied by rememberSaveable(settleKey) { mutableStateOf(false) }

  val parsedAmount = amountText.toDoubleOrNull() ?: 0.0
  val isValid = parsedAmount > 0.0
  val hasUpiId = payeeUpiId.trim().contains("@")

  val upiLauncher =
    rememberLauncherForActivityResult(ActivityResultContracts.StartActivityForResult()) { result ->
      val receipt = evaluateUpiResult(result)
      when (receipt.outcome) {
        UpiGatewayOutcome.SUCCESS ->
          onConfirmSettlement(
            parsedAmount,
            "UPI_GATEWAY",
            payeeUpiId.trim(),
            receipt.upiTxnId.ifBlank { manualUtr.trim() },
            receipt.verificationSource,
          )
        UpiGatewayOutcome.FAILED ->
          onPaymentFailed(
            parsedAmount,
            "Settlement to ${targetMember.name}",
            "Settlement payment failed or was declined in the UPI app.",
          )
        UpiGatewayOutcome.CANCELLED -> {
          statusMessage =
            "Returned without auto-receipt. If your payment to ${targetMember.name} went through, tap 'Mark Paid' below to record it."
        }
      }
    }

  AlertDialog(
    onDismissRequest = { if (!isSaving) onDismiss() },
    properties = TraomDialogProperties,
    modifier = Modifier.traomDialogModifier(),
    containerColor = TraomSurface,
    title = { Text("Settle Dues", color = TraomTextPrimary) },
    text = {
      Column(
        modifier = Modifier.verticalScroll(rememberScrollState()),
        verticalArrangement = Arrangement.spacedBy(10.dp),
      ) {
        Text(
          text = "Paying ${targetMember.name}",
          style = MaterialTheme.typography.labelLarge,
          color = TraomGold,
        )
        TraomTextField(
          value = amountText,
          onValueChange = {
            amountText = it.filter { c -> c.isDigit() || c == '.' }
            statusMessage = null
          },
          label = "Settlement Amount ($currency)",
          placeholder = "1000",
          keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Decimal),
          testTag = "settle_amount_input",
        )
        TraomTextField(
          value = payeeUpiId,
          onValueChange = {
            payeeUpiId = it.trim()
            upiCopied = false
            statusMessage = null
          },
          label = "${targetMember.name}'s UPI ID (optional)",
          placeholder = "friend@okhdfcbank",
          testTag = "settle_upi_input",
        )
        if (isAutoFilledUpi) {
          Row(
            verticalAlignment = Alignment.CenterVertically,
            modifier = Modifier.testTag("settle_upi_autofilled_badge"),
          ) {
            Icon(
              imageVector = Icons.Filled.CheckCircle,
              contentDescription = "Auto-filled UPI ID",
              tint = TraomSuccess,
              modifier = Modifier.size(14.dp),
            )
            Spacer(modifier = Modifier.width(6.dp))
            Text(
              text = "Auto-filled from ${targetMember.name}'s profile",
              style = MaterialTheme.typography.labelSmall,
              color = TraomSuccess,
            )
          }
        }
        if (hasUpiId) {
          CopyUpiActionRow(
            upiId = payeeUpiId,
            copied = upiCopied,
            onCopy = {
              copyUpiIdToClipboard(context, payeeUpiId)
              upiCopied = true
            },
            onCopyMobile = { mobile ->
              copyTextToClipboard(
                context = context,
                label = "Mobile Number",
                value = mobile,
                toastMessage = "Copied ${targetMember.name}'s mobile $mobile — paste in PhonePe / GPay",
              )
            },
          )
        }
        DirectUpiModeNoticeCard(hasUpiId = hasUpiId, amount = parsedAmount)
        TraomTextField(
          value = manualUtr,
          onValueChange = { manualUtr = it.take(80) },
          label = "UPI UTR / Cash Note (optional)",
          placeholder = "e.g., 432198765432",
          testTag = "settle_utr_input",
        )

        val settleStrategy =
          remember(payeeUpiId, parsedAmount) {
            resolveUpiQrLaunchStrategy(payeeUpiId = payeeUpiId, amount = parsedAmount)
          }
        val settleUsesDirectIntent =
          settleStrategy == UpiQrLaunchStrategy.MERCHANT_UPI_INTENT ||
            settleStrategy == UpiQrLaunchStrategy.PERSONAL_UPI_INTENT_UP_TO_2K
        val settleMobile = remember(payeeUpiId) { extractMobileFromUpiId(payeeUpiId) }

        UpiAppSelectorGrid(
          enabled = isValid,
          heading =
            when {
              settleUsesDirectIntent -> "Pay Directly via UPI App"
              hasUpiId -> "Auto-Copy & Open UPI App (No Limit)"
              else -> "Open UPI App to Pay"
            },
          subtitle =
            when (settleStrategy) {
              UpiQrLaunchStrategy.MERCHANT_UPI_INTENT -> "Opens pay screen directly"
              UpiQrLaunchStrategy.PERSONAL_UPI_INTENT_UP_TO_2K -> "Opens pay screen directly (up to ₹2,000)"
              UpiQrLaunchStrategy.PERSONAL_COPY_AND_OPEN ->
                if (settleMobile != null) "Copies $settleMobile • No ₹2k limit"
                else "Copies UPI ID • No ₹2k limit"
              UpiQrLaunchStrategy.APP_ONLY_OPEN -> "Tap an app to authorize"
            },
          onSelectApp = { app ->
            statusMessage = null
            val cleanVpa = payeeUpiId.trim()
            val upiUri =
              if (settleUsesDirectIntent && cleanVpa.contains("@")) {
                buildUpiPaymentUri(
                  payeeUpiId = cleanVpa,
                  payeeName = targetMember.name.ifBlank { "Crew Member" },
                  amount = parsedAmount,
                  currencyCode = currency,
                  note = "TRAOM Trip Settlement",
                )
              } else {
                null
              }
            if (settleStrategy == UpiQrLaunchStrategy.PERSONAL_COPY_AND_OPEN) {
              if (settleMobile != null) {
                copyTextToClipboard(
                  context = context,
                  label = "Mobile Number",
                  value = settleMobile,
                  toastMessage = "Copied $settleMobile — paste in ${app.label} (No ₹2,000 limit)",
                )
              } else if (cleanVpa.contains("@")) {
                copyUpiIdToClipboard(context, cleanVpa, targetAppLabel = app.label)
              }
              upiCopied = true
            }
            launchPaymentAppRedirect(
              context = context,
              app = app,
              upiUri = upiUri,
              preferDirectAppLaunch = !settleUsesDirectIntent,
              launchForResult = { upiLauncher.launch(it) },
              onDirectAppOpened = {
                statusMessage =
                  when {
                    settleStrategy == UpiQrLaunchStrategy.PERSONAL_COPY_AND_OPEN && settleMobile != null ->
                      "Mobile $settleMobile copied & ${app.label} opened! Paste in 'To Mobile Number' to transfer ${formatCurrency(parsedAmount, currency)} to ${targetMember.name}, then tap 'Mark Paid' below."
                    hasUpiId ->
                      "${app.label} opened & $cleanVpa copied! Paste it in ${app.label} to transfer ${formatCurrency(parsedAmount, currency)} to ${targetMember.name}, then tap 'Mark Paid' below."
                    else ->
                      "${app.label} opened! After completing your transfer to ${targetMember.name}, tap 'Mark Paid' below."
                  }
              },
              onNoPaymentApp = {
                statusMessage =
                  "${app.label} is not installed on this device. Copy the UPI ID above, pay in any UPI app, and tap 'Mark Paid' below."
              },
            )
          },
        )

        val msg = statusMessage
        if (msg != null) {
          Text(
            text = msg,
            style = MaterialTheme.typography.bodySmall,
            color = TraomWarning,
          )
        }
        if (!saveError.isNullOrBlank()) {
          Text(
            text = saveError,
            style = MaterialTheme.typography.bodySmall.copy(fontWeight = FontWeight.Medium),
            color = TraomError,
          )
        }
      }
    },
    confirmButton = {
      TextButton(
        enabled = isValid && !isSaving,
        onClick = {
          onClearSaveError()
          val cleanUtr = manualUtr.trim().take(80)
          onConfirmSettlement(
            parsedAmount,
            if (cleanUtr.isNotBlank() || hasUpiId) "UPI_GATEWAY" else "CASH_LOG",
            payeeUpiId.trim(),
            cleanUtr,
            if (cleanUtr.isNotBlank()) "UTR_RECORDED" else "SELF_LOGGED",
          )
        },
        modifier = Modifier.testTag("settle_mark_paid_button"),
      ) {
        if (isSaving) {
          CircularProgressIndicator(
            color = TraomGold,
            strokeWidth = 2.dp,
            modifier = Modifier.size(16.dp),
          )
          Spacer(modifier = Modifier.width(6.dp))
          Text("Saving...", color = TraomGold, fontWeight = FontWeight.Bold)
        } else {
          Text(
            text = if (saveError != null) "Retry Save" else "Mark Paid",
            color = if (isValid) TraomGold else TraomTextSecondary,
            fontWeight = FontWeight.Bold,
          )
        }
      }
    },
    dismissButton = {
      TextButton(enabled = !isSaving, onClick = onDismiss) {
        Text("Close", color = TraomTextSecondary)
      }
    },
  )
}

