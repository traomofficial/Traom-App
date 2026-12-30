package com.example.ui.screens

import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.lazy.LazyRow
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.AccountBalanceWallet
import androidx.compose.material.icons.filled.Add
import androidx.compose.material.icons.filled.AutoAwesome
import androidx.compose.material.icons.filled.Backpack
import androidx.compose.material.icons.filled.CalendarMonth
import androidx.compose.material.icons.filled.Check
import androidx.compose.material.icons.filled.Close
import androidx.compose.material.icons.filled.DeleteOutline
import androidx.compose.material.icons.filled.Edit
import androidx.compose.material.icons.filled.Group
import androidx.compose.material.icons.filled.LocationOn
import androidx.compose.material.icons.filled.Route
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.Checkbox
import androidx.compose.material3.CheckboxDefaults
import androidx.compose.material3.FilterChip
import androidx.compose.material3.FilterChipDefaults
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.LinearProgressIndicator
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.material3.minimumInteractiveComponentSize
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.StrokeCap
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.input.KeyboardCapitalization
import androidx.compose.ui.text.input.KeyboardType
import androidx.compose.ui.text.style.TextDecoration
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.window.Dialog
import com.example.data.model.PACKING_CATEGORIES
import com.example.data.model.PackingItem
import com.example.data.model.Trip
import com.example.ui.components.TraomCard
import com.example.ui.components.TraomDialogProperties
import com.example.ui.components.TraomTextField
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
import com.example.util.autoCapitalizeFirstLetter

@Composable
fun EditTripDetailsDialog(
  trip: Trip,
  onDismiss: () -> Unit,
  onSave: (
    name: String,
    destination: String,
    startDate: String,
    endDate: String,
    estimatedBudget: Double,
  ) -> Unit,
) {
  var name by remember(trip.id) { mutableStateOf(trip.name) }
  var destination by remember(trip.id) { mutableStateOf(trip.destination) }
  var startDate by remember(trip.id) { mutableStateOf(trip.startDate) }
  var endDate by remember(trip.id) { mutableStateOf(trip.endDate) }
  var budgetText by remember(trip.id) {
    mutableStateOf(
      if (trip.estimatedBudget > 0.0) {
        if (trip.estimatedBudget % 1.0 == 0.0) trip.estimatedBudget.toLong().toString()
        else trip.estimatedBudget.toString()
      } else {
        ""
      }
    )
  }
  var validationError by remember { mutableStateOf<String?>(null) }

  Dialog(
    onDismissRequest = onDismiss,
    properties = TraomDialogProperties,
  ) {
    Surface(
      color = TraomSurface,
      shape = RoundedCornerShape(24.dp),
      border = BorderStroke(1.dp, TraomGold.copy(alpha = 0.45f)),
      modifier = Modifier.traomDialogModifier().testTag("edit_trip_details_dialog"),
    ) {
      Column(
        modifier = Modifier.fillMaxWidth().padding(18.dp).verticalScroll(rememberScrollState()),
        verticalArrangement = Arrangement.spacedBy(12.dp),
      ) {
        Row(
          modifier = Modifier.fillMaxWidth(),
          verticalAlignment = Alignment.CenterVertically,
          horizontalArrangement = Arrangement.SpaceBetween,
        ) {
          Row(
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.spacedBy(10.dp),
          ) {
            Box(
              modifier =
                Modifier.size(38.dp)
                  .clip(CircleShape)
                  .background(TraomGoldSoft)
                  .border(1.dp, TraomGold.copy(alpha = 0.55f), CircleShape),
              contentAlignment = Alignment.Center,
            ) {
              Icon(Icons.Filled.Edit, contentDescription = null, tint = TraomGold, modifier = Modifier.size(18.dp))
            }
            Column {
              Text(
                text = "Edit Trip Details",
                style = MaterialTheme.typography.titleMedium.copy(fontWeight = FontWeight.Bold),
                color = TraomTextPrimary,
              )
              Text(
                text = "Update group name, destination, dates & budget",
                style = MaterialTheme.typography.labelSmall,
                color = TraomTextSecondary,
              )
            }
          }
          IconButton(
            onClick = onDismiss,
            modifier = Modifier.minimumInteractiveComponentSize().testTag("edit_trip_close"),
          ) {
            Icon(Icons.Filled.Close, contentDescription = "Close edit trip", tint = TraomTextSecondary)
          }
        }

        TraomTextField(
          value = name,
          onValueChange = {
            name = autoCapitalizeFirstLetter(it)
            validationError = null
          },
          label = "Group / Trip Name",
          placeholder = "e.g. Goa Coastal Escape",
          leadingIcon = Icons.Filled.Group,
          keyboardOptions = KeyboardOptions(capitalization = KeyboardCapitalization.Words),
          testTag = "edit_trip_name_input",
        )

        TraomTextField(
          value = destination,
          onValueChange = {
            destination = autoCapitalizeFirstLetter(it)
            validationError = null
          },
          label = "Destination",
          placeholder = "e.g. North Goa, India",
          leadingIcon = Icons.Filled.LocationOn,
          keyboardOptions = KeyboardOptions(capitalization = KeyboardCapitalization.Words),
          testTag = "edit_trip_destination_input",
        )

        Row(
          modifier = Modifier.fillMaxWidth(),
          horizontalArrangement = Arrangement.spacedBy(10.dp),
        ) {
          TraomTextField(
            value = startDate,
            onValueChange = {
              startDate = it
              validationError = null
            },
            label = "Start Date",
            placeholder = "Dec 12",
            leadingIcon = Icons.Filled.CalendarMonth,
            modifier = Modifier.weight(1f),
            testTag = "edit_trip_start_date_input",
          )
          TraomTextField(
            value = endDate,
            onValueChange = {
              endDate = it
              validationError = null
            },
            label = "End Date",
            placeholder = "Dec 16",
            leadingIcon = Icons.Filled.CalendarMonth,
            modifier = Modifier.weight(1f),
            testTag = "edit_trip_end_date_input",
          )
        }

        TraomTextField(
          value = budgetText,
          onValueChange = { raw ->
            budgetText = raw.filter { it.isDigit() || it == '.' }
            validationError = null
          },
          label = "Target Budget (${trip.currency}, optional)",
          placeholder = "e.g. 25000",
          leadingIcon = Icons.Filled.AccountBalanceWallet,
          keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Decimal),
          testTag = "edit_trip_budget_input",
        )

        if (validationError != null) {
          Text(
            text = validationError.orEmpty(),
            style = MaterialTheme.typography.bodySmall,
            color = TraomError,
          )
        }

        Row(
          modifier = Modifier.fillMaxWidth(),
          horizontalArrangement = Arrangement.spacedBy(10.dp),
        ) {
          OutlinedButton(
            onClick = onDismiss,
            border = BorderStroke(1.dp, TraomBorder),
            shape = RoundedCornerShape(14.dp),
            modifier = Modifier.weight(1f).height(48.dp),
          ) {
            Text("Cancel", color = TraomTextSecondary)
          }
          Button(
            onClick = {
              val cleanName = name.trim()
              val cleanDest = destination.trim()
              val cleanStart = startDate.trim()
              val cleanEnd = endDate.trim()
              val parsedBudget = budgetText.trim().toDoubleOrNull()?.coerceAtLeast(0.0) ?: 0.0
              if (cleanName.isEmpty() || cleanDest.isEmpty()) {
                validationError = "Trip name and destination are required."
                return@Button
              }
              if (cleanStart.isEmpty() || cleanEnd.isEmpty()) {
                validationError = "Please enter start and end dates."
                return@Button
              }
              val dateValidationError =
                com.example.data.model.validateEditedTripDates(
                  originalStartDate = trip.startDate,
                  originalEndDate = trip.endDate,
                  newStartDate = cleanStart,
                  newEndDate = cleanEnd,
                )
              if (dateValidationError != null) {
                validationError = dateValidationError
                return@Button
              }
              onSave(cleanName, cleanDest, cleanStart, cleanEnd, parsedBudget)
            },
            shape = RoundedCornerShape(14.dp),
            colors = ButtonDefaults.buttonColors(containerColor = TraomGold, contentColor = TraomOnGold),
            modifier = Modifier.weight(1.25f).height(48.dp).testTag("edit_trip_save_button"),
          ) {
            Icon(Icons.Filled.Check, contentDescription = null, modifier = Modifier.size(17.dp))
            Spacer(modifier = Modifier.width(6.dp))
            Text("Save Changes", fontWeight = FontWeight.Bold)
          }
        }
      }
    }
  }
}

@Composable
fun TripPinnedItineraryCard(
  steps: List<String>,
  isTripActive: Boolean,
  onUpdateSteps: (List<String>) -> Unit,
  modifier: Modifier = Modifier,
) {
  var showAddStepDialog by remember { mutableStateOf(false) }
  var newStepText by remember { mutableStateOf("") }

  TraomCard(modifier = modifier.fillMaxWidth().testTag("trip_pinned_itinerary_card")) {
    Row(
      modifier = Modifier.fillMaxWidth(),
      horizontalArrangement = Arrangement.SpaceBetween,
      verticalAlignment = Alignment.CenterVertically,
    ) {
      Row(
        verticalAlignment = Alignment.CenterVertically,
        horizontalArrangement = Arrangement.spacedBy(10.dp),
        modifier = Modifier.weight(1f),
      ) {
        Box(
          modifier =
            Modifier.size(36.dp)
              .clip(CircleShape)
              .background(TraomGoldSoft)
              .border(1.dp, TraomGold.copy(alpha = 0.55f), CircleShape),
          contentAlignment = Alignment.Center,
        ) {
          Icon(Icons.Filled.Route, contentDescription = null, tint = TraomGold, modifier = Modifier.size(18.dp))
        }
        Column {
          Text(
            text = "Pinned Trip Itinerary",
            style = MaterialTheme.typography.titleMedium.copy(fontWeight = FontWeight.Bold),
            color = TraomTextPrimary,
          )
          Text(
            text =
              if (steps.isEmpty()) "Pin a plan from Explore or add stops here"
              else "${steps.size} planned ${if (steps.size == 1) "stop" else "stops"} for the crew",
            style = MaterialTheme.typography.labelSmall,
            color = TraomTextSecondary,
          )
        }
      }
      if (isTripActive && steps.size < 20) {
        OutlinedButton(
          onClick = { showAddStepDialog = true },
          border = BorderStroke(1.dp, TraomGold),
          contentPadding = PaddingValues(horizontal = 10.dp, vertical = 4.dp),
          modifier = Modifier.height(34.dp).testTag("trip_itinerary_add_step_button"),
        ) {
          Icon(Icons.Filled.Add, contentDescription = null, tint = TraomGold, modifier = Modifier.size(14.dp))
          Spacer(modifier = Modifier.width(4.dp))
          Text("Add Stop", style = MaterialTheme.typography.labelSmall.copy(fontWeight = FontWeight.Bold), color = TraomGold)
        }
      }
    }

    Spacer(modifier = Modifier.height(12.dp))

    if (steps.isEmpty()) {
      Surface(
        color = TraomSurfaceElevated,
        shape = RoundedCornerShape(14.dp),
        border = BorderStroke(1.dp, TraomBorder),
        modifier = Modifier.fillMaxWidth(),
      ) {
        Text(
          text = "No itinerary pinned yet. Open Explore to 1-tap pin a day-by-day destination plan, or add custom stops for everyone to see.",
          style = MaterialTheme.typography.bodySmall,
          color = TraomTextSecondary,
          modifier = Modifier.padding(12.dp),
        )
      }
    } else {
      Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
        steps.forEachIndexed { index, step ->
          Surface(
            color = TraomSurfaceElevated,
            shape = RoundedCornerShape(14.dp),
            border = BorderStroke(1.dp, TraomBorder),
            modifier = Modifier.fillMaxWidth(),
          ) {
            Row(
              modifier = Modifier.fillMaxWidth().padding(horizontal = 12.dp, vertical = 10.dp),
              verticalAlignment = Alignment.CenterVertically,
              horizontalArrangement = Arrangement.spacedBy(10.dp),
            ) {
              Box(
                modifier =
                  Modifier.size(26.dp)
                    .clip(CircleShape)
                    .background(TraomGoldSoft)
                    .border(1.dp, TraomGold.copy(alpha = 0.6f), CircleShape),
                contentAlignment = Alignment.Center,
              ) {
                Text(
                  text = "${index + 1}",
                  style = MaterialTheme.typography.labelSmall.copy(fontWeight = FontWeight.Bold),
                  color = TraomGold,
                )
              }
              Text(
                text = step,
                style = MaterialTheme.typography.bodyMedium,
                color = TraomTextPrimary,
                modifier = Modifier.weight(1f),
              )
              if (isTripActive) {
                IconButton(
                  onClick = {
                    val updated = steps.toMutableList().apply { removeAt(index) }
                    onUpdateSteps(updated)
                  },
                  modifier = Modifier.size(32.dp).testTag("trip_itinerary_remove_$index"),
                ) {
                  Icon(
                    imageVector = Icons.Filled.Close,
                    contentDescription = "Remove itinerary stop",
                    tint = TraomTextSecondary,
                    modifier = Modifier.size(16.dp),
                  )
                }
              }
            }
          }
        }
      }
    }
  }

  if (showAddStepDialog) {
    Dialog(
      onDismissRequest = { showAddStepDialog = false },
      properties = TraomDialogProperties,
    ) {
      Surface(
        color = TraomSurface,
        shape = RoundedCornerShape(22.dp),
        border = BorderStroke(1.dp, TraomGold.copy(alpha = 0.45f)),
        modifier = Modifier.traomDialogModifier().testTag("add_itinerary_step_dialog"),
      ) {
        Column(
          modifier = Modifier.fillMaxWidth().padding(18.dp),
          verticalArrangement = Arrangement.spacedBy(12.dp),
        ) {
          Text(
            text = "Add Itinerary Stop",
            style = MaterialTheme.typography.titleMedium.copy(fontWeight = FontWeight.Bold),
            color = TraomTextPrimary,
          )
          TraomTextField(
            value = newStepText,
            onValueChange = { newStepText = autoCapitalizeFirstLetter(it) },
            label = "Day / Plan Step",
            placeholder = "e.g. Day 1: Check-in, sunset beach café & fort walk",
            leadingIcon = Icons.Filled.Route,
            keyboardOptions = KeyboardOptions(capitalization = KeyboardCapitalization.Sentences),
            testTag = "add_itinerary_step_input",
          )
          Row(
            modifier = Modifier.fillMaxWidth(),
            horizontalArrangement = Arrangement.End,
          ) {
            TextButton(onClick = { showAddStepDialog = false }) {
              Text("Cancel", color = TraomTextSecondary)
            }
            Spacer(modifier = Modifier.width(8.dp))
            Button(
              onClick = {
                val cleaned = newStepText.trim()
                if (cleaned.isNotEmpty()) {
                  onUpdateSteps((steps + cleaned).take(20))
                  newStepText = ""
                  showAddStepDialog = false
                }
              },
              enabled = newStepText.trim().isNotEmpty(),
              colors = ButtonDefaults.buttonColors(containerColor = TraomGold, contentColor = TraomOnGold),
              shape = RoundedCornerShape(12.dp),
              modifier = Modifier.testTag("add_itinerary_step_confirm"),
            ) {
              Text("Pin Stop", fontWeight = FontWeight.Bold)
            }
          }
        }
      }
    }
  }
}

@Composable
fun TripPackingChecklistCard(
  items: List<PackingItem>,
  currentUserId: String,
  isAdmin: Boolean,
  isTripActive: Boolean,
  memberOptions: List<Pair<String, String>>,
  onAddItem: (title: String, category: String, assignedToUid: String, assignedToName: String) -> Unit,
  onAddStarterItems: () -> Unit,
  onToggleItem: (PackingItem) -> Unit,
  onDeleteItem: (String) -> Unit,
  modifier: Modifier = Modifier,
) {
  var showAddDialog by remember { mutableStateOf(false) }
  var selectedCategoryFilter by remember { mutableStateOf("All") }

  val packedCount = remember(items) { items.count { it.packed } }
  val progress = if (items.isEmpty()) 0f else packedCount.toFloat() / items.size.toFloat()
  val visibleItems =
    remember(items, selectedCategoryFilter) {
      val filtered =
        if (selectedCategoryFilter == "All") items
        else items.filter { it.category.equals(selectedCategoryFilter, ignoreCase = true) }
      filtered.sortedWith(compareBy<PackingItem> { it.packed }.thenBy { it.category }.thenBy { it.title })
    }

  TraomCard(modifier = modifier.fillMaxWidth().testTag("trip_packing_checklist_card")) {
    Row(
      modifier = Modifier.fillMaxWidth(),
      horizontalArrangement = Arrangement.SpaceBetween,
      verticalAlignment = Alignment.CenterVertically,
    ) {
      Row(
        verticalAlignment = Alignment.CenterVertically,
        horizontalArrangement = Arrangement.spacedBy(10.dp),
        modifier = Modifier.weight(1f),
      ) {
        Box(
          modifier =
            Modifier.size(36.dp)
              .clip(CircleShape)
              .background(TraomGoldSoft)
              .border(1.dp, TraomGold.copy(alpha = 0.55f), CircleShape),
          contentAlignment = Alignment.Center,
        ) {
          Icon(Icons.Filled.Backpack, contentDescription = null, tint = TraomGold, modifier = Modifier.size(18.dp))
        }
        Column {
          Text(
            text = "Shared Packing Checklist",
            style = MaterialTheme.typography.titleMedium.copy(fontWeight = FontWeight.Bold),
            color = TraomTextPrimary,
          )
          Text(
            text =
              if (items.isEmpty()) "Coordinate essentials so nothing is left behind"
              else "$packedCount of ${items.size} packed • ${(progress * 100).toInt()}% ready",
            style = MaterialTheme.typography.labelSmall,
            color = if (items.isNotEmpty() && packedCount == items.size) TraomSuccess else TraomTextSecondary,
          )
        }
      }
      if (isTripActive) {
        OutlinedButton(
          onClick = { showAddDialog = true },
          border = BorderStroke(1.dp, TraomGold),
          contentPadding = PaddingValues(horizontal = 10.dp, vertical = 4.dp),
          modifier = Modifier.height(34.dp).testTag("packing_add_button"),
        ) {
          Icon(Icons.Filled.Add, contentDescription = null, tint = TraomGold, modifier = Modifier.size(14.dp))
          Spacer(modifier = Modifier.width(4.dp))
          Text("Add", style = MaterialTheme.typography.labelSmall.copy(fontWeight = FontWeight.Bold), color = TraomGold)
        }
      }
    }

    if (items.isNotEmpty()) {
      Spacer(modifier = Modifier.height(10.dp))
      LinearProgressIndicator(
        progress = { progress },
        modifier = Modifier.fillMaxWidth().height(7.dp).clip(RoundedCornerShape(999.dp)),
        color = if (packedCount == items.size) TraomSuccess else TraomGold,
        trackColor = TraomSurfaceElevated,
        strokeCap = StrokeCap.Round,
      )

      Spacer(modifier = Modifier.height(10.dp))
      LazyRow(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
        val categories = listOf("All") + PACKING_CATEGORIES
        items(categories) { cat ->
          val isSelected = selectedCategoryFilter == cat
          FilterChip(
            selected = isSelected,
            onClick = { selectedCategoryFilter = cat },
            label = { Text(cat, style = MaterialTheme.typography.labelSmall) },
            colors =
              FilterChipDefaults.filterChipColors(
                selectedContainerColor = TraomGoldSoft,
                selectedLabelColor = TraomGold,
                containerColor = TraomSurfaceElevated,
                labelColor = TraomTextSecondary,
              ),
            border =
              FilterChipDefaults.filterChipBorder(
                enabled = true,
                selected = isSelected,
                borderColor = TraomBorder,
                selectedBorderColor = TraomGold,
              ),
          )
        }
      }
    }

    Spacer(modifier = Modifier.height(10.dp))

    if (items.isEmpty()) {
      Surface(
        color = TraomSurfaceElevated,
        shape = RoundedCornerShape(14.dp),
        border = BorderStroke(1.dp, TraomBorder),
        modifier = Modifier.fillMaxWidth(),
      ) {
        Column(
          modifier = Modifier.fillMaxWidth().padding(14.dp),
          verticalArrangement = Arrangement.spacedBy(10.dp),
        ) {
          Text(
            text = "Your shared packing list is empty. Add your own items so everyone in the crew can track what to pack.",
            style = MaterialTheme.typography.bodySmall,
            color = TraomTextSecondary,
          )
          if (isTripActive) {
            Button(
              onClick = { showAddDialog = true },
              colors = ButtonDefaults.buttonColors(containerColor = TraomGold, contentColor = TraomOnGold),
              shape = RoundedCornerShape(12.dp),
              modifier = Modifier.fillMaxWidth().heightIn(min = 48.dp).testTag("packing_empty_add_button"),
            ) {
              Icon(Icons.Filled.Add, contentDescription = null, modifier = Modifier.size(18.dp))
              Spacer(modifier = Modifier.width(6.dp))
              Text(
                text = "Add Packing Item",
                fontWeight = FontWeight.Bold,
                maxLines = 1,
                overflow = TextOverflow.Ellipsis,
              )
            }
          }
        }
      }
    } else if (visibleItems.isEmpty()) {
      Text(
        text = "No packing items in $selectedCategoryFilter.",
        style = MaterialTheme.typography.bodySmall,
        color = TraomTextSecondary,
        modifier = Modifier.padding(vertical = 8.dp),
      )
    } else {
      Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
        visibleItems.forEach { item ->
          Surface(
            color = if (item.packed) TraomSurfaceElevated.copy(alpha = 0.65f) else TraomSurfaceElevated,
            shape = RoundedCornerShape(14.dp),
            border = BorderStroke(1.dp, if (item.packed) TraomSuccess.copy(alpha = 0.35f) else TraomBorder),
            modifier =
              Modifier.fillMaxWidth()
                .clip(RoundedCornerShape(14.dp))
                .clickable(enabled = isTripActive) { onToggleItem(item) }
                .testTag("packing_item_row_${item.id}"),
          ) {
            Row(
              modifier = Modifier.fillMaxWidth().padding(horizontal = 6.dp, vertical = 6.dp),
              verticalAlignment = Alignment.CenterVertically,
            ) {
              Checkbox(
                checked = item.packed,
                onCheckedChange = if (isTripActive) { { onToggleItem(item) } } else null,
                colors =
                  CheckboxDefaults.colors(
                    checkedColor = TraomSuccess,
                    uncheckedColor = TraomGold,
                    checkmarkColor = TraomOnGold,
                  ),
                modifier = Modifier.minimumInteractiveComponentSize().testTag("packing_checkbox_${item.id}"),
              )
              Column(modifier = Modifier.weight(1f)) {
                Text(
                  text = item.title,
                  style =
                    MaterialTheme.typography.bodyMedium.copy(
                      fontWeight = FontWeight.Medium,
                      textDecoration = if (item.packed) TextDecoration.LineThrough else TextDecoration.None,
                    ),
                  color = if (item.packed) TraomTextSecondary else TraomTextPrimary,
                  maxLines = 2,
                  overflow = TextOverflow.Ellipsis,
                )
                Row(
                  verticalAlignment = Alignment.CenterVertically,
                  horizontalArrangement = Arrangement.spacedBy(6.dp),
                ) {
                  Text(
                    text = item.category,
                    style = MaterialTheme.typography.labelSmall,
                    color = TraomGold,
                  )
                  Text(text = "•", style = MaterialTheme.typography.labelSmall, color = TraomTextSecondary)
                  Text(
                    text = item.assignedToName.ifBlank { "Everyone" },
                    style = MaterialTheme.typography.labelSmall,
                    color = TraomTextSecondary,
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis,
                  )
                }
              }
              if (isTripActive && (isAdmin || item.createdBy == currentUserId)) {
                IconButton(
                  onClick = { onDeleteItem(item.id) },
                  modifier = Modifier.minimumInteractiveComponentSize().testTag("packing_delete_${item.id}"),
                ) {
                  Icon(
                    imageVector = Icons.Filled.DeleteOutline,
                    contentDescription = "Delete packing item",
                    tint = TraomError.copy(alpha = 0.85f),
                    modifier = Modifier.size(18.dp),
                  )
                }
              }
            }
          }
        }
      }
    }
  }

  if (showAddDialog) {
    AddPackingItemDialog(
      memberOptions = memberOptions,
      onDismiss = { showAddDialog = false },
      onConfirm = { title, category, assignedUid, assignedName ->
        onAddItem(title, category, assignedUid, assignedName)
        showAddDialog = false
      },
    )
  }
}

@Composable
private fun AddPackingItemDialog(
  memberOptions: List<Pair<String, String>>,
  onDismiss: () -> Unit,
  onConfirm: (title: String, category: String, assignedUid: String, assignedName: String) -> Unit,
) {
  var title by remember { mutableStateOf("") }
  var selectedCategory by remember { mutableStateOf(PACKING_CATEGORIES.first()) }
  var assignedUid by remember { mutableStateOf("") }
  var assignedName by remember { mutableStateOf("Everyone") }

  Dialog(
    onDismissRequest = onDismiss,
    properties = TraomDialogProperties,
  ) {
    Surface(
      color = TraomSurface,
      shape = RoundedCornerShape(24.dp),
      border = BorderStroke(1.dp, TraomGold.copy(alpha = 0.45f)),
      modifier = Modifier.traomDialogModifier().testTag("add_packing_item_dialog"),
    ) {
      Column(
        modifier = Modifier.fillMaxWidth().padding(18.dp),
        verticalArrangement = Arrangement.spacedBy(12.dp),
      ) {
        Text(
          text = "Add Packing Item",
          style = MaterialTheme.typography.titleMedium.copy(fontWeight = FontWeight.Bold),
          color = TraomTextPrimary,
        )

        TraomTextField(
          value = title,
          onValueChange = { title = autoCapitalizeFirstLetter(it) },
          label = "Item Name",
          placeholder = "e.g. Portable Speaker, Power Bank, First-Aid",
          leadingIcon = Icons.Filled.Backpack,
          keyboardOptions = KeyboardOptions(capitalization = KeyboardCapitalization.Words),
          testTag = "packing_title_input",
        )

        Text("Category", style = MaterialTheme.typography.labelMedium, color = TraomTextSecondary)
        LazyRow(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
          items(PACKING_CATEGORIES) { cat ->
            val selected = selectedCategory == cat
            FilterChip(
              selected = selected,
              onClick = { selectedCategory = cat },
              label = { Text(cat) },
              colors =
                FilterChipDefaults.filterChipColors(
                  selectedContainerColor = TraomGoldSoft,
                  selectedLabelColor = TraomGold,
                  containerColor = TraomSurfaceElevated,
                  labelColor = TraomTextSecondary,
                ),
              border =
                FilterChipDefaults.filterChipBorder(
                  enabled = true,
                  selected = selected,
                  borderColor = TraomBorder,
                  selectedBorderColor = TraomGold,
                ),
            )
          }
        }

        Text("Who is bringing it?", style = MaterialTheme.typography.labelMedium, color = TraomTextSecondary)
        LazyRow(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
          val allChoices = listOf("" to "Everyone") + memberOptions
          items(allChoices) { (uid, label) ->
            val selected = assignedUid == uid
            FilterChip(
              selected = selected,
              onClick = {
                assignedUid = uid
                assignedName = label
              },
              label = { Text(label) },
              colors =
                FilterChipDefaults.filterChipColors(
                  selectedContainerColor = TraomGoldSoft,
                  selectedLabelColor = TraomGold,
                  containerColor = TraomSurfaceElevated,
                  labelColor = TraomTextSecondary,
                ),
              border =
                FilterChipDefaults.filterChipBorder(
                  enabled = true,
                  selected = selected,
                  borderColor = TraomBorder,
                  selectedBorderColor = TraomGold,
                ),
            )
          }
        }

        HorizontalDivider(color = TraomBorder)

        Row(
          modifier = Modifier.fillMaxWidth(),
          horizontalArrangement = Arrangement.spacedBy(10.dp),
        ) {
          OutlinedButton(
            onClick = onDismiss,
            border = BorderStroke(1.dp, TraomBorder),
            shape = RoundedCornerShape(14.dp),
            modifier = Modifier.weight(1f).height(46.dp),
          ) {
            Text("Cancel", color = TraomTextSecondary)
          }
          Button(
            onClick = {
              val cleanTitle = title.trim()
              if (cleanTitle.isNotEmpty()) {
                onConfirm(cleanTitle, selectedCategory, assignedUid, assignedName)
              }
            },
            enabled = title.trim().isNotEmpty(),
            colors = ButtonDefaults.buttonColors(containerColor = TraomGold, contentColor = TraomOnGold),
            shape = RoundedCornerShape(14.dp),
            modifier = Modifier.weight(1.2f).height(46.dp).testTag("packing_confirm_add_button"),
          ) {
            Icon(Icons.Filled.Add, contentDescription = null, modifier = Modifier.size(16.dp))
            Spacer(modifier = Modifier.width(6.dp))
            Text("Add Item", fontWeight = FontWeight.Bold)
          }
        }
      }
    }
  }
}
