package com.example.ui.screens

import android.content.Context
import android.content.Intent
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.result.PickVisualMediaRequest
import androidx.activity.result.contract.ActivityResultContracts
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.Image
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.gestures.detectTransformGestures
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.ExperimentalLayoutApi
import androidx.compose.foundation.layout.FlowRow
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.ReceiptLong
import androidx.compose.material.icons.filled.AddPhotoAlternate
import androidx.compose.material.icons.filled.Check
import androidx.compose.material.icons.filled.Close
import androidx.compose.material.icons.filled.DeleteOutline
import androidx.compose.material.icons.filled.Lock
import androidx.compose.material.icons.filled.Payment
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.FilterChip
import androidx.compose.material3.FilterChipDefaults
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableFloatStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.ui.input.pointer.pointerInput
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.input.KeyboardCapitalization
import androidx.compose.ui.text.input.KeyboardType
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.window.Dialog
import androidx.compose.ui.window.DialogProperties
import com.example.data.model.MemberSettlement
import com.example.data.model.Trip
import com.example.data.model.TripExpense
import com.example.ui.components.TraomDialogProperties
import com.example.ui.components.TraomTextField
import com.example.ui.components.formatCurrency
import com.example.ui.components.rememberBase64ImageBitmap
import com.example.ui.components.traomDialogModifier
import com.example.ui.components.uriToBase64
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
import java.util.Locale
import kotlin.math.abs
import kotlin.math.min
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.launch
import kotlinx.coroutines.withContext

data class CrewMemberOption(
  val uid: String,
  val name: String,
  val upiId: String = "",
)

data class SuggestedTransfer(
  val fromUid: String,
  val fromName: String,
  val toUid: String,
  val toName: String,
  val toUpiId: String,
  val amount: Double,
)

/**
 * Computes the minimum number of transfers required to settle all trip crew debts cleanly.
 */
fun computeSimplifiedTransfers(settlements: List<MemberSettlement>): List<SuggestedTransfer> {
  if (settlements.size < 2) return emptyList()
  data class Node(val uid: String, val name: String, val upiId: String, var remaining: Double)

  val debtors =
    settlements
      .filter { it.netBalance < -0.5 }
      .map { Node(it.uid, it.name, it.upiId, -it.netBalance) }
      .sortedByDescending { it.remaining }
      .toMutableList()

  val creditors =
    settlements
      .filter { it.netBalance > 0.5 }
      .map { Node(it.uid, it.name, it.upiId, it.netBalance) }
      .sortedByDescending { it.remaining }
      .toMutableList()

  val transfers = mutableListOf<SuggestedTransfer>()
  var dIdx = 0
  var cIdx = 0
  while (dIdx < debtors.size && cIdx < creditors.size) {
    val debtor = debtors[dIdx]
    val creditor = creditors[cIdx]
    val pay = min(debtor.remaining, creditor.remaining)
    if (pay >= 0.5) {
      transfers.add(
        SuggestedTransfer(
          fromUid = debtor.uid,
          fromName = debtor.name,
          toUid = creditor.uid,
          toName = creditor.name,
          toUpiId = creditor.upiId,
          amount = pay,
        )
      )
    }
    debtor.remaining -= pay
    creditor.remaining -= pay
    if (debtor.remaining < 0.5) dIdx++
    if (creditor.remaining < 0.5) cIdx++
  }
  return transfers
}

/**
 * Formats a clean English Final Trip Expense Summary.
 */
fun buildTripSummaryText(
  trip: Trip,
  expenses: List<TripExpense>,
  settlements: List<MemberSettlement>,
  transfers: List<SuggestedTransfer>,
): String {
  val total = expenses.sumOf { it.amount }
  val sb = StringBuilder()
  sb.appendLine("TRAOM Trip Expense Summary — ${trip.name}")
  if (trip.destination.isNotBlank()) {
    val dates =
      if (trip.startDate.isNotBlank() && trip.endDate.isNotBlank()) {
        " (${trip.startDate} to ${trip.endDate})"
      } else {
        ""
      }
    sb.appendLine("Destination: ${trip.destination}$dates")
  }
  sb.appendLine("Total Spend: ${formatCurrency(total, trip.currency)} (${expenses.size} ${if (expenses.size == 1) "bill" else "bills"})")
  sb.appendLine()

  if (transfers.isNotEmpty()) {
    sb.appendLine("Who Pays Whom (Simplified):")
    transfers.forEach { t ->
      val upiSuffix = if (t.toUpiId.isNotBlank()) " [UPI: ${t.toUpiId}]" else ""
      sb.appendLine("• ${t.fromName} -> ${t.toName}: ${formatCurrency(t.amount, trip.currency)}$upiSuffix")
    }
    sb.appendLine()
  } else if (expenses.isNotEmpty()) {
    sb.appendLine("All crew balances are settled!")
    sb.appendLine()
  }

  if (settlements.isNotEmpty()) {
    sb.appendLine("Crew Net Balances:")
    settlements.forEach { m ->
      val status =
        when {
          m.netBalance > 0.5 -> "Gets ${formatCurrency(m.netBalance, trip.currency)}"
          m.netBalance < -0.5 -> "Owes ${formatCurrency(-m.netBalance, trip.currency)}"
          else -> "Settled"
        }
      sb.appendLine("• ${m.name}: $status")
    }
    sb.appendLine()
  }

  if (expenses.isNotEmpty()) {
    sb.appendLine("Bills Breakdown:")
    expenses.take(25).forEach { exp ->
      val splitCount = exp.splitAmongUids.size.coerceAtLeast(1)
      sb.appendLine("• ${exp.title} (${exp.category}): ${formatCurrency(exp.amount, exp.currency)} — Paid by ${exp.paidByName}, split $splitCount ways")
    }
    if (expenses.size > 25) {
      sb.appendLine("...and ${expenses.size - 25} more bills in TRAOM")
    }
  }
  return sb.toString().trim()
}

fun buildTripHisaabSummaryText(
  trip: Trip,
  expenses: List<TripExpense>,
  settlements: List<MemberSettlement>,
  transfers: List<SuggestedTransfer>,
): String = buildTripSummaryText(trip, expenses, settlements, transfers)

fun shareTripSummaryText(context: Context, summaryText: String, tripName: String) {
  val intent =
    Intent(Intent.ACTION_SEND).apply {
      type = "text/plain"
      putExtra(Intent.EXTRA_SUBJECT, "TRAOM Final Trip Summary — $tripName")
      putExtra(Intent.EXTRA_TEXT, summaryText)
    }
  context.startActivity(Intent.createChooser(intent, "Share Final Trip Summary"))
}

@OptIn(ExperimentalLayoutApi::class)
@Composable
fun CrewPaidByAndSplitSelector(
  crewMembers: List<CrewMemberOption>,
  paidByUid: String,
  paidByName: String = "",
  isLockedToYou: Boolean = false,
  selectedSplitUids: Set<String>,
  onSplitUidsChanged: (Set<String>) -> Unit,
  amount: Double,
  currency: String,
  modifier: Modifier = Modifier,
) {
  val allUids = remember(crewMembers) { crewMembers.map { it.uid }.toSet() }
  val isAllSelected = selectedSplitUids.size == allUids.size && selectedSplitUids.containsAll(allUids)
  val resolvedPayerName =
    paidByName.ifBlank { crewMembers.firstOrNull { it.uid == paidByUid }?.name.orEmpty() }
  val payerBadgeLabel =
    when {
      isLockedToYou && resolvedPayerName.isNotBlank() && !resolvedPayerName.equals("You", ignoreCase = true) ->
        "$resolvedPayerName (You)"
      isLockedToYou -> "You"
      resolvedPayerName.isNotBlank() -> resolvedPayerName
      else -> "Member"
    }

  Column(
    modifier = modifier.fillMaxWidth(),
    verticalArrangement = Arrangement.spacedBy(8.dp),
  ) {
    Row(
      modifier = Modifier.fillMaxWidth(),
      verticalAlignment = Alignment.CenterVertically,
      horizontalArrangement = Arrangement.SpaceBetween,
    ) {
      Text(
        text = "Paid By",
        style = MaterialTheme.typography.labelMedium,
        color = TraomTextSecondary,
      )
      Surface(
        color = TraomGoldSoft,
        shape = RoundedCornerShape(10.dp),
        border = BorderStroke(1.dp, TraomGold.copy(alpha = 0.5f)),
        modifier = Modifier.testTag("paid_by_locked_badge"),
      ) {
        Row(
          modifier = Modifier.padding(horizontal = 10.dp, vertical = 6.dp),
          verticalAlignment = Alignment.CenterVertically,
          horizontalArrangement = Arrangement.spacedBy(6.dp),
        ) {
          Icon(
            imageVector = Icons.Filled.Lock,
            contentDescription = "Paid by is locked",
            tint = TraomGold,
            modifier = Modifier.size(14.dp),
          )
          Text(
            text = payerBadgeLabel,
            style = MaterialTheme.typography.labelMedium.copy(fontWeight = FontWeight.Bold),
            color = TraomGold,
            maxLines = 1,
            overflow = TextOverflow.Ellipsis,
          )
        }
      }
    }

    if (crewMembers.size <= 1) return@Column

    Row(
      modifier = Modifier.fillMaxWidth(),
      horizontalArrangement = Arrangement.SpaceBetween,
      verticalAlignment = Alignment.CenterVertically,
    ) {
      Text(
        text = "Split Between (${selectedSplitUids.size}/${crewMembers.size})",
        style = MaterialTheme.typography.labelMedium,
        color = TraomTextSecondary,
      )
      TextButton(
        onClick = {
          if (isAllSelected) {
            // Keep at least the payer selected when deselecting All
            onSplitUidsChanged(setOf(paidByUid.ifBlank { crewMembers.first().uid }))
          } else {
            onSplitUidsChanged(allUids)
          }
        },
        modifier = Modifier.testTag("split_toggle_all_button"),
      ) {
        Text(
          text = if (isAllSelected) "Only Payer" else "Select All",
          style = MaterialTheme.typography.labelMedium.copy(fontWeight = FontWeight.Bold),
          color = TraomGold,
        )
      }
    }

    FlowRow(
      horizontalArrangement = Arrangement.spacedBy(6.dp),
      verticalArrangement = Arrangement.spacedBy(6.dp),
    ) {
      crewMembers.forEach { member ->
        val checked = member.uid in selectedSplitUids
        FilterChip(
          selected = checked,
          onClick = {
            val next =
              if (checked) {
                // Always keep at least 1 participant in split
                if (selectedSplitUids.size > 1) selectedSplitUids - member.uid else selectedSplitUids
              } else {
                selectedSplitUids + member.uid
              }
            onSplitUidsChanged(next)
          },
          leadingIcon =
            if (checked) {
              {
                Icon(
                  imageVector = Icons.Filled.Check,
                  contentDescription = null,
                  modifier = Modifier.size(15.dp),
                )
              }
            } else {
              null
            },
          label = { Text(member.name) },
          modifier = Modifier.testTag("split_member_chip_${member.uid}"),
          colors =
            FilterChipDefaults.filterChipColors(
              selectedContainerColor = TraomGoldSoft,
              selectedLabelColor = TraomGold,
              selectedLeadingIconColor = TraomGold,
              containerColor = TraomSurfaceElevated,
              labelColor = TraomTextSecondary,
            ),
        )
      }
    }

    if (amount > 0.0 && selectedSplitUids.isNotEmpty()) {
      val perPerson = amount / selectedSplitUids.size.toDouble()
      Surface(
        color = TraomSurfaceElevated,
        shape = RoundedCornerShape(8.dp),
        border = BorderStroke(1.dp, TraomBorder),
        modifier = Modifier.fillMaxWidth(),
      ) {
        Text(
          text =
            "${formatCurrency(perPerson, currency)} / person • Split among ${selectedSplitUids.size} ${if (selectedSplitUids.size == 1) "member" else "members"}",
          style = MaterialTheme.typography.labelMedium,
          color = TraomGold,
          modifier = Modifier.padding(horizontal = 10.dp, vertical = 6.dp),
        )
      }
    }
  }
}

@Composable
fun ReceiptPhotoPickerRow(
  receiptBase64: String,
  onReceiptChanged: (String) -> Unit,
  modifier: Modifier = Modifier,
) {
  val context = LocalContext.current
  val scope = rememberCoroutineScope()
  var isEncoding by remember { mutableStateOf(false) }
  val bitmap = rememberBase64ImageBitmap(receiptBase64, targetMaxDimPx = 320)

  val photoPickerLauncher =
    rememberLauncherForActivityResult(ActivityResultContracts.PickVisualMedia()) { uri ->
      if (uri != null) {
        isEncoding = true
        scope.launch {
          val encoded =
            withContext(Dispatchers.IO) {
              uriToBase64(
                context = context,
                uri = uri,
                maxDimension = 960,
                quality = 74,
                maxBase64Chars = 160_000,
              )
            }
          if (!encoded.isNullOrBlank()) {
            onReceiptChanged(encoded)
          }
          isEncoding = false
        }
      }
    }

  Column(modifier = modifier.fillMaxWidth(), verticalArrangement = Arrangement.spacedBy(8.dp)) {
    Text(
      text = "Bill / Receipt Photo (optional)",
      style = MaterialTheme.typography.labelMedium,
      color = TraomTextSecondary,
    )
    if (receiptBase64.isBlank()) {
      OutlinedButton(
        onClick = {
          photoPickerLauncher.launch(
            PickVisualMediaRequest(ActivityResultContracts.PickVisualMedia.ImageOnly)
          )
        },
        enabled = !isEncoding,
        modifier = Modifier.fillMaxWidth().height(46.dp).testTag("wallet_attach_receipt_button"),
        shape = RoundedCornerShape(12.dp),
        border = BorderStroke(1.dp, TraomBorder),
      ) {
        if (isEncoding) {
          CircularProgressIndicator(
            modifier = Modifier.size(18.dp),
            strokeWidth = 2.dp,
            color = TraomGold,
          )
          Spacer(modifier = Modifier.width(8.dp))
          Text("Attaching Bill...", color = TraomTextPrimary)
        } else {
          Icon(
            imageVector = Icons.Filled.AddPhotoAlternate,
            contentDescription = "Attach bill photo",
            tint = TraomGold,
            modifier = Modifier.size(18.dp),
          )
          Spacer(modifier = Modifier.width(8.dp))
          Text("Attach Bill / Receipt Photo", color = TraomTextPrimary)
        }
      }
    } else {
      Surface(
        color = TraomSurfaceElevated,
        shape = RoundedCornerShape(12.dp),
        border = BorderStroke(1.dp, TraomGold.copy(alpha = 0.55f)),
        modifier = Modifier.fillMaxWidth(),
      ) {
        Row(
          modifier = Modifier.padding(8.dp),
          verticalAlignment = Alignment.CenterVertically,
          horizontalArrangement = Arrangement.SpaceBetween,
        ) {
          Row(verticalAlignment = Alignment.CenterVertically, modifier = Modifier.weight(1f)) {
            if (bitmap != null) {
              Image(
                bitmap = bitmap,
                contentDescription = "Attached bill preview",
                contentScale = ContentScale.Crop,
                modifier = Modifier.size(52.dp).clip(RoundedCornerShape(8.dp)),
              )
            } else {
              Box(
                modifier =
                  Modifier.size(52.dp)
                    .clip(RoundedCornerShape(8.dp))
                    .background(TraomGoldSoft),
                contentAlignment = Alignment.Center,
              ) {
                Icon(
                  imageVector = Icons.AutoMirrored.Filled.ReceiptLong,
                  contentDescription = "Receipt attached",
                  tint = TraomGold,
                )
              }
            }
            Spacer(modifier = Modifier.width(10.dp))
            Column {
              Text(
                text = "Bill Attached",
                style = MaterialTheme.typography.labelLarge.copy(fontWeight = FontWeight.Bold),
                color = TraomSuccess,
              )
              Text(
                text = "Visible to trip crew",
                style = MaterialTheme.typography.bodySmall,
                color = TraomTextSecondary,
              )
            }
          }
          Row(verticalAlignment = Alignment.CenterVertically) {
            TextButton(
              onClick = {
                photoPickerLauncher.launch(
                  PickVisualMediaRequest(ActivityResultContracts.PickVisualMedia.ImageOnly)
                )
              },
            ) {
              Text("Change", color = TraomGold)
            }
            IconButton(
              onClick = { onReceiptChanged("") },
              modifier = Modifier.size(40.dp).testTag("wallet_remove_receipt_button"),
            ) {
              Icon(
                imageVector = Icons.Filled.DeleteOutline,
                contentDescription = "Remove bill photo",
                tint = TraomError,
                modifier = Modifier.size(20.dp),
              )
            }
          }
        }
      }
    }
  }
}

@Composable
fun ReceiptPhotoPreviewDialog(
  title: String,
  receiptBase64: String,
  onDismiss: () -> Unit,
) {
  val bitmap = rememberBase64ImageBitmap(receiptBase64, targetMaxDimPx = 1280)
  var scale by remember { mutableFloatStateOf(1f) }
  var offset by remember { mutableStateOf(Offset.Zero) }

  Dialog(
    onDismissRequest = onDismiss,
    properties = DialogProperties(usePlatformDefaultWidth = false),
  ) {
    Surface(
      color = Color.Black.copy(alpha = 0.94f),
      modifier = Modifier.fillMaxSize().testTag("receipt_preview_dialog"),
    ) {
      Box(modifier = Modifier.fillMaxSize()) {
        if (bitmap != null) {
          Image(
            bitmap = bitmap,
            contentDescription = "Bill photo for $title",
            contentScale = ContentScale.Fit,
            modifier =
              Modifier.fillMaxSize()
                .padding(horizontal = 12.dp, vertical = 72.dp)
                .pointerInput(Unit) {
                  detectTransformGestures { _, pan, zoom, _ ->
                    val nextScale = (scale * zoom).coerceIn(1f, 4f)
                    scale = nextScale
                    offset =
                      if (nextScale > 1.02f) {
                        Offset(
                          x = (offset.x + pan.x).coerceIn(-600f, 600f),
                          y = (offset.y + pan.y).coerceIn(-600f, 600f),
                        )
                      } else {
                        Offset.Zero
                      }
                  }
                }
                .graphicsLayer(
                  scaleX = scale,
                  scaleY = scale,
                  translationX = offset.x,
                  translationY = offset.y,
                ),
          )
        } else {
          Box(modifier = Modifier.fillMaxSize(), contentAlignment = Alignment.Center) {
            CircularProgressIndicator(color = TraomGold)
          }
        }

        Row(
          modifier =
            Modifier.fillMaxWidth()
              .align(Alignment.TopCenter)
              .background(Color.Black.copy(alpha = 0.65f))
              .padding(horizontal = 16.dp, vertical = 14.dp),
          horizontalArrangement = Arrangement.SpaceBetween,
          verticalAlignment = Alignment.CenterVertically,
        ) {
          Column(modifier = Modifier.weight(1f)) {
            Text(
              text = title,
              style = MaterialTheme.typography.titleMedium.copy(fontWeight = FontWeight.Bold),
              color = Color.White,
            )
            Text(
              text = "Pinch to zoom bill",
              style = MaterialTheme.typography.bodySmall,
              color = Color.White.copy(alpha = 0.7f),
            )
          }
          IconButton(
            onClick = onDismiss,
            modifier = Modifier.size(48.dp).testTag("receipt_preview_close"),
          ) {
            Icon(
              imageVector = Icons.Filled.Close,
              contentDescription = "Close bill preview",
              tint = Color.White,
            )
          }
        }
      }
    }
  }
}

@OptIn(ExperimentalLayoutApi::class)
@Composable
fun EditExpenseDialog(
  expense: TripExpense,
  currency: String,
  crewMembers: List<CrewMemberOption>,
  currentUserId: String = "",
  onDismiss: () -> Unit,
  onSave: (
    title: String,
    category: String,
    amount: Double,
    paidByUid: String,
    paidByName: String,
    splitAmongUids: List<String>,
    receiptBase64: String,
  ) -> Unit,
) {
  var title by remember(expense.id) { mutableStateOf(expense.title) }
  var amountText by remember(expense.id) {
    mutableStateOf(
      if (abs(expense.amount - expense.amount.toLong().toDouble()) < 0.005) {
        expense.amount.toLong().toString()
      } else {
        String.format(Locale.US, "%.2f", expense.amount)
      }
    )
  }
  var category by remember(expense.id) { mutableStateOf(expense.category.ifBlank { "Food" }) }
  val paidByUid = expense.paidByUid
  val paidByName = expense.paidByName
  var selectedSplitUids by remember(expense.id) {
    mutableStateOf(
      expense.splitAmongUids.ifEmpty { crewMembers.map { it.uid } }.toSet()
    )
  }
  var receiptBase64 by remember(expense.id) { mutableStateOf(expense.receiptBase64) }

  val categories = listOf("Food", "Stay", "Travel", "Activity", "Other")
  val parsedAmount = amountText.toDoubleOrNull() ?: 0.0
  val isValid = title.trim().isNotEmpty() && parsedAmount > 0.0 && selectedSplitUids.isNotEmpty()

  AlertDialog(
    onDismissRequest = onDismiss,
    properties = TraomDialogProperties,
    modifier = Modifier.traomDialogModifier().testTag("edit_expense_dialog"),
    containerColor = TraomSurface,
    title = { Text("Edit Expense", color = TraomTextPrimary) },
    text = {
      Column(
        modifier = Modifier.verticalScroll(rememberScrollState()),
        verticalArrangement = Arrangement.spacedBy(12.dp),
      ) {
        TraomTextField(
          value = title,
          onValueChange = { title = it },
          label = "Expense Title",
          placeholder = "e.g., Dinner at Cafe",
          keyboardOptions = KeyboardOptions(capitalization = KeyboardCapitalization.Sentences),
          testTag = "edit_expense_title_input",
        )
        TraomTextField(
          value = amountText,
          onValueChange = { amountText = it.filter { c -> c.isDigit() || c == '.' } },
          label = "Amount ($currency)",
          placeholder = "1500",
          leadingIcon = Icons.Filled.Payment,
          keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Decimal),
          testTag = "edit_expense_amount_input",
        )
        Text("Category", style = MaterialTheme.typography.labelMedium, color = TraomTextSecondary)
        FlowRow(
          horizontalArrangement = Arrangement.spacedBy(6.dp),
          verticalArrangement = Arrangement.spacedBy(6.dp),
        ) {
          categories.forEach { item ->
            FilterChip(
              selected = category == item,
              onClick = { category = item },
              label = { Text(item) },
              modifier = Modifier.testTag("edit_expense_category_$item"),
              colors =
                FilterChipDefaults.filterChipColors(
                  selectedContainerColor = TraomGold,
                  selectedLabelColor = TraomOnGold,
                  containerColor = TraomSurfaceElevated,
                  labelColor = TraomTextSecondary,
                ),
            )
          }
        }

        CrewPaidByAndSplitSelector(
          crewMembers = crewMembers,
          paidByUid = paidByUid,
          paidByName = paidByName,
          isLockedToYou = currentUserId.isNotBlank() && paidByUid == currentUserId,
          selectedSplitUids = selectedSplitUids,
          onSplitUidsChanged = { selectedSplitUids = it },
          amount = parsedAmount,
          currency = currency,
        )

        ReceiptPhotoPickerRow(
          receiptBase64 = receiptBase64,
          onReceiptChanged = { receiptBase64 = it },
        )
      }
    },
    confirmButton = {
      TextButton(
        enabled = isValid,
        onClick = {
          onSave(
            title.trim(),
            category,
            parsedAmount,
            paidByUid,
            paidByName,
            selectedSplitUids.toList(),
            receiptBase64,
          )
        },
        modifier = Modifier.testTag("edit_expense_save_button"),
      ) {
        Text(
          text = "Save Changes",
          color = if (isValid) TraomGold else TraomTextSecondary,
          fontWeight = FontWeight.Bold,
        )
      }
    },
    dismissButton = {
      TextButton(onClick = onDismiss) {
        Text("Cancel", color = TraomTextSecondary)
      }
    },
  )
}
