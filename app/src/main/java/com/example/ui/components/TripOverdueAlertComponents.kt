package com.example.ui.components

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
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.CalendarMonth
import androidx.compose.material.icons.filled.CheckCircle
import androidx.compose.material.icons.filled.Close
import androidx.compose.material.icons.filled.DateRange
import androidx.compose.material.icons.filled.NotificationsActive
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.DatePicker
import androidx.compose.material3.DatePickerDefaults
import androidx.compose.material3.DatePickerDialog
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.SelectableDates
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.material3.minimumInteractiveComponentSize
import androidx.compose.material3.rememberDatePickerState
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.window.Dialog
import com.example.data.model.Trip
import com.example.data.model.formatTripCalendarDateLabel
import com.example.data.model.localTodayAsUtcMidnightMillis
import com.example.data.model.overdueBadgeLabel
import com.example.ui.theme.TraomBorder
import com.example.ui.theme.TraomGold
import com.example.ui.theme.TraomGoldSoft
import com.example.ui.theme.TraomOnGold
import com.example.ui.theme.TraomSurface
import com.example.ui.theme.TraomSurfaceElevated
import com.example.ui.theme.TraomTextPrimary
import com.example.ui.theme.TraomTextSecondary
import com.example.ui.theme.TraomWarning
import java.util.Calendar

private const val DAY_MS = 86_400_000L

@Composable
fun OverdueTripAlertBanner(
  trip: Trip,
  isAdmin: Boolean,
  onMarkCompleted: () -> Unit,
  onExtendDates: () -> Unit,
  modifier: Modifier = Modifier,
  onOpenTrip: (() -> Unit)? = null,
) {
  val overdueBadge = remember(trip.id, trip.endDate) { trip.overdueBadgeLabel() }
  Surface(
    color = TraomSurface,
    shape = RoundedCornerShape(18.dp),
    border = BorderStroke(1.2.dp, TraomWarning.copy(alpha = 0.78f)),
    modifier =
      modifier
        .fillMaxWidth()
        .clip(RoundedCornerShape(18.dp))
        .then(if (onOpenTrip != null) Modifier.clickable(onClick = onOpenTrip) else Modifier)
        .testTag("overdue_trip_alert_banner_${trip.id}"),
  ) {
    Column(
      modifier =
        Modifier.fillMaxWidth()
          .background(
            Brush.horizontalGradient(
              colors =
                listOf(
                  TraomWarning.copy(alpha = 0.16f),
                  TraomGold.copy(alpha = 0.06f),
                  Color.Transparent,
                ),
            ),
          )
          .padding(14.dp),
      verticalArrangement = Arrangement.spacedBy(10.dp),
    ) {
      Row(
        modifier = Modifier.fillMaxWidth(),
        verticalAlignment = Alignment.CenterVertically,
        horizontalArrangement = Arrangement.spacedBy(10.dp),
      ) {
        Box(
          modifier =
            Modifier.size(38.dp)
              .clip(CircleShape)
              .background(TraomWarning.copy(alpha = 0.18f))
              .border(1.dp, TraomWarning.copy(alpha = 0.65f), CircleShape),
          contentAlignment = Alignment.Center,
        ) {
          Icon(
            imageVector = Icons.Filled.NotificationsActive,
            contentDescription = "Trip end date alert",
            tint = TraomWarning,
            modifier = Modifier.size(20.dp),
          )
        }
        Column(modifier = Modifier.weight(1f)) {
          Row(
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.spacedBy(6.dp),
          ) {
            Text(
              text = "Trip Schedule Ended",
              style = MaterialTheme.typography.titleSmall.copy(fontWeight = FontWeight.Bold),
              color = TraomWarning,
              maxLines = 1,
              overflow = TextOverflow.Ellipsis,
            )
            Surface(
              color = TraomWarning.copy(alpha = 0.18f),
              shape = RoundedCornerShape(999.dp),
              border = BorderStroke(0.8.dp, TraomWarning.copy(alpha = 0.6f)),
            ) {
              Text(
                text = overdueBadge,
                style = MaterialTheme.typography.labelSmall.copy(fontWeight = FontWeight.Bold),
                color = TraomWarning,
                maxLines = 1,
                softWrap = false,
                modifier = Modifier.padding(horizontal = 7.dp, vertical = 2.dp),
              )
            }
          }
          Spacer(modifier = Modifier.height(2.dp))
          Text(
            text = "${trip.name} • Ended on ${trip.endDate}",
            style = MaterialTheme.typography.bodyMedium.copy(fontWeight = FontWeight.SemiBold),
            color = TraomTextPrimary,
            maxLines = 1,
            overflow = TextOverflow.Ellipsis,
          )
        }
      }

      Text(
        text =
          if (isAdmin) {
            "Your trip end date has passed. Mark it as completed to archive memories, or extend dates if you're still on the road."
          } else {
            "This trip's scheduled dates have ended. Ask a group admin to mark it completed or extend the dates."
          },
        style = MaterialTheme.typography.bodySmall,
        color = TraomTextSecondary,
      )

      if (isAdmin) {
        Row(
          modifier = Modifier.fillMaxWidth(),
          horizontalArrangement = Arrangement.spacedBy(10.dp),
        ) {
          OutlinedButton(
            onClick = onExtendDates,
            modifier =
              Modifier.weight(1f)
                .heightIn(min = 48.dp)
                .testTag("overdue_extend_dates_${trip.id}"),
            shape = RoundedCornerShape(12.dp),
            border = BorderStroke(1.dp, TraomWarning.copy(alpha = 0.8f)),
            colors = ButtonDefaults.outlinedButtonColors(contentColor = TraomWarning),
            contentPadding = PaddingValues(horizontal = 10.dp, vertical = 10.dp),
          ) {
            Icon(
              imageVector = Icons.Filled.CalendarMonth,
              contentDescription = null,
              modifier = Modifier.size(16.dp),
            )
            Spacer(modifier = Modifier.width(6.dp))
            Text(
              text = "Extend Dates",
              fontWeight = FontWeight.Bold,
              maxLines = 1,
              overflow = TextOverflow.Ellipsis,
            )
          }
          Button(
            onClick = onMarkCompleted,
            modifier =
              Modifier.weight(1f)
                .heightIn(min = 48.dp)
                .testTag("overdue_mark_completed_${trip.id}"),
            shape = RoundedCornerShape(12.dp),
            colors =
              ButtonDefaults.buttonColors(
                containerColor = TraomGold,
                contentColor = TraomOnGold,
              ),
            contentPadding = PaddingValues(horizontal = 10.dp, vertical = 10.dp),
          ) {
            Icon(
              imageVector = Icons.Filled.CheckCircle,
              contentDescription = null,
              modifier = Modifier.size(16.dp),
            )
            Spacer(modifier = Modifier.width(6.dp))
            Text(
              text = "Complete",
              fontWeight = FontWeight.Bold,
              maxLines = 1,
              overflow = TextOverflow.Ellipsis,
            )
          }
        }
      } else if (onOpenTrip != null) {
        OutlinedButton(
          onClick = onOpenTrip,
          modifier = Modifier.fillMaxWidth().heightIn(min = 48.dp).testTag("overdue_open_trip_${trip.id}"),
          shape = RoundedCornerShape(12.dp),
          border = BorderStroke(1.dp, TraomWarning.copy(alpha = 0.7f)),
          colors = ButtonDefaults.outlinedButtonColors(contentColor = TraomWarning),
        ) {
          Text("Open Trip Details", fontWeight = FontWeight.SemiBold)
        }
      }
    }
  }
}

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun ExtendTripDatesDialog(
  trip: Trip,
  onDismiss: () -> Unit,
  onConfirmExtend: (newEndDate: String) -> Unit,
) {
  val todayUtcMillis = remember { localTodayAsUtcMidnightMillis() }
  val currentLocalYear = remember { Calendar.getInstance().get(Calendar.YEAR) }
  var selectedEndMillis by remember(trip.id) { mutableStateOf(todayUtcMillis + 2L * DAY_MS) }
  var showCalendarPicker by remember { mutableStateOf(false) }

  val quickOptions =
    remember(todayUtcMillis) {
      listOf(
        "Today" to todayUtcMillis,
        "+2 Days" to (todayUtcMillis + 2L * DAY_MS),
        "+5 Days" to (todayUtcMillis + 5L * DAY_MS),
        "+1 Week" to (todayUtcMillis + 7L * DAY_MS),
      )
    }
  val formattedNewEndDate = remember(selectedEndMillis) { formatTripCalendarDateLabel(selectedEndMillis) }

  Dialog(
    onDismissRequest = onDismiss,
    properties = TraomDialogProperties,
  ) {
    Surface(
      color = TraomSurface,
      shape = RoundedCornerShape(24.dp),
      border = BorderStroke(1.dp, TraomWarning.copy(alpha = 0.65f)),
      modifier = Modifier.traomDialogModifier().testTag("extend_trip_dates_dialog"),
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
            modifier = Modifier.weight(1f),
          ) {
            Box(
              modifier =
                Modifier.size(38.dp)
                  .clip(CircleShape)
                  .background(TraomWarning.copy(alpha = 0.16f))
                  .border(1.dp, TraomWarning.copy(alpha = 0.6f), CircleShape),
              contentAlignment = Alignment.Center,
            ) {
              Icon(
                imageVector = Icons.Filled.DateRange,
                contentDescription = null,
                tint = TraomWarning,
                modifier = Modifier.size(19.dp),
              )
            }
            Column {
              Text(
                text = "Extend Trip Dates",
                style = MaterialTheme.typography.titleMedium.copy(fontWeight = FontWeight.Bold),
                color = TraomTextPrimary,
              )
              Text(
                text = "${trip.name} • Current end: ${trip.endDate}",
                style = MaterialTheme.typography.labelSmall,
                color = TraomTextSecondary,
                maxLines = 1,
                overflow = TextOverflow.Ellipsis,
              )
            }
          }
          IconButton(
            onClick = onDismiss,
            modifier = Modifier.minimumInteractiveComponentSize().testTag("extend_trip_close"),
          ) {
            Icon(Icons.Filled.Close, contentDescription = "Close extend dialog", tint = TraomTextSecondary)
          }
        }

        Text(
          text = "Quick extend until",
          style = MaterialTheme.typography.labelMedium,
          color = TraomTextSecondary,
        )

        Row(
          modifier = Modifier.fillMaxWidth(),
          horizontalArrangement = Arrangement.spacedBy(8.dp),
        ) {
          quickOptions.forEach { (label, targetMillis) ->
            val selected = selectedEndMillis == targetMillis
            Surface(
              onClick = { selectedEndMillis = targetMillis },
              color = if (selected) TraomGoldSoft else TraomSurfaceElevated,
              shape = RoundedCornerShape(12.dp),
              border = BorderStroke(1.dp, if (selected) TraomGold else TraomBorder),
              modifier = Modifier.weight(1f).heightIn(min = 44.dp),
            ) {
              Box(contentAlignment = Alignment.Center, modifier = Modifier.padding(horizontal = 4.dp, vertical = 8.dp)) {
                Text(
                  text = label,
                  style = MaterialTheme.typography.labelSmall.copy(fontWeight = FontWeight.Bold),
                  color = if (selected) TraomGold else TraomTextPrimary,
                  maxLines = 1,
                  softWrap = false,
                )
              }
            }
          }
        }

        Surface(
          onClick = { showCalendarPicker = true },
          color = TraomSurfaceElevated,
          shape = RoundedCornerShape(14.dp),
          border = BorderStroke(1.dp, TraomGold.copy(alpha = 0.65f)),
          modifier = Modifier.fillMaxWidth().testTag("extend_trip_open_calendar"),
        ) {
          Row(
            modifier = Modifier.fillMaxWidth().padding(horizontal = 14.dp, vertical = 13.dp),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.SpaceBetween,
          ) {
            Row(verticalAlignment = Alignment.CenterVertically, modifier = Modifier.weight(1f)) {
              Icon(
                imageVector = Icons.Filled.CalendarMonth,
                contentDescription = "Choose new end date",
                tint = TraomGold,
                modifier = Modifier.size(20.dp),
              )
              Spacer(modifier = Modifier.width(10.dp))
              Column {
                Text(
                  text = "New End Date: $formattedNewEndDate",
                  style = MaterialTheme.typography.titleSmall.copy(fontWeight = FontWeight.Bold),
                  color = TraomTextPrimary,
                )
                Text(
                  text = "Tap to pick any custom future date",
                  style = MaterialTheme.typography.labelSmall,
                  color = TraomTextSecondary,
                )
              }
            }
            Text(
              text = "Pick",
              style = MaterialTheme.typography.labelMedium.copy(fontWeight = FontWeight.Bold),
              color = TraomGold,
            )
          }
        }

        Row(
          modifier = Modifier.fillMaxWidth(),
          horizontalArrangement = Arrangement.spacedBy(10.dp),
        ) {
          OutlinedButton(
            onClick = onDismiss,
            border = BorderStroke(1.dp, TraomBorder),
            shape = RoundedCornerShape(14.dp),
            modifier = Modifier.weight(1f).heightIn(min = 48.dp),
          ) {
            Text("Cancel", color = TraomTextSecondary)
          }
          Button(
            onClick = { onConfirmExtend(formattedNewEndDate) },
            shape = RoundedCornerShape(14.dp),
            colors = ButtonDefaults.buttonColors(containerColor = TraomGold, contentColor = TraomOnGold),
            modifier = Modifier.weight(1.3f).heightIn(min = 48.dp).testTag("extend_trip_confirm_button"),
          ) {
            Text("Extend to $formattedNewEndDate", fontWeight = FontWeight.Bold, maxLines = 1, overflow = TextOverflow.Ellipsis)
          }
        }
      }
    }
  }

  if (showCalendarPicker) {
    val pickerState =
      rememberDatePickerState(
        initialSelectedDateMillis = selectedEndMillis.coerceAtLeast(todayUtcMillis),
        yearRange = currentLocalYear..(currentLocalYear + 5),
        selectableDates =
          object : SelectableDates {
            override fun isSelectableDate(utcTimeMillis: Long): Boolean = utcTimeMillis >= todayUtcMillis
            override fun isSelectableYear(year: Int): Boolean = year >= currentLocalYear
          },
      )
    val picked = pickerState.selectedDateMillis
    DatePickerDialog(
      onDismissRequest = { showCalendarPicker = false },
      colors = DatePickerDefaults.colors(containerColor = TraomSurface),
      confirmButton = {
        TextButton(
          enabled = picked != null && picked >= todayUtcMillis,
          onClick = {
            if (picked != null && picked >= todayUtcMillis) {
              selectedEndMillis = picked
              showCalendarPicker = false
            }
          },
          colors = ButtonDefaults.textButtonColors(contentColor = TraomGold),
        ) {
          Text("Select Date", fontWeight = FontWeight.Bold)
        }
      },
      dismissButton = {
        TextButton(onClick = { showCalendarPicker = false }) {
          Text("Cancel", color = TraomTextSecondary)
        }
      },
    ) {
      DatePicker(
        state = pickerState,
        colors =
          DatePickerDefaults.colors(
            containerColor = TraomSurface,
            titleContentColor = TraomTextPrimary,
            headlineContentColor = TraomGold,
            weekdayContentColor = TraomTextSecondary,
            subheadContentColor = TraomGold,
            yearContentColor = TraomTextPrimary,
            currentYearContentColor = TraomGold,
            selectedYearContentColor = TraomOnGold,
            selectedYearContainerColor = TraomGold,
            dayContentColor = TraomTextPrimary,
            disabledDayContentColor = TraomTextSecondary.copy(alpha = 0.4f),
            selectedDayContentColor = TraomOnGold,
            selectedDayContainerColor = TraomGold,
            todayContentColor = TraomGold,
            todayDateBorderColor = TraomGold,
          ),
      )
    }
  }
}

@Composable
fun OverdueTripAlarmDialog(
  trip: Trip,
  isAdmin: Boolean,
  onDismiss: () -> Unit,
  onMarkCompleted: () -> Unit,
  onExtendDates: () -> Unit,
  onOpenTrip: () -> Unit,
) {
  val badgeLabel = remember(trip.id, trip.endDate) { trip.overdueBadgeLabel() }
  Dialog(
    onDismissRequest = onDismiss,
    properties = TraomDialogProperties,
  ) {
    Surface(
      color = TraomSurface,
      shape = RoundedCornerShape(24.dp),
      border = BorderStroke(1.2.dp, TraomWarning.copy(alpha = 0.78f)),
      modifier = Modifier.traomDialogModifier().testTag("overdue_trip_alarm_dialog"),
    ) {
      Column(
        modifier = Modifier.fillMaxWidth().padding(20.dp),
        verticalArrangement = Arrangement.spacedBy(12.dp),
      ) {
        Row(
          verticalAlignment = Alignment.CenterVertically,
          horizontalArrangement = Arrangement.spacedBy(12.dp),
        ) {
          Box(
            modifier =
              Modifier.size(44.dp)
                .clip(CircleShape)
                .background(TraomWarning.copy(alpha = 0.18f))
                .border(1.dp, TraomWarning.copy(alpha = 0.7f), CircleShape),
            contentAlignment = Alignment.Center,
          ) {
            Icon(
              imageVector = Icons.Filled.NotificationsActive,
              contentDescription = "Trip ended alert",
              tint = TraomWarning,
              modifier = Modifier.size(22.dp),
            )
          }
          Column(modifier = Modifier.weight(1f)) {
            Text(
              text = "Active Trip Date Ended",
              style = MaterialTheme.typography.titleMedium.copy(fontWeight = FontWeight.Bold),
              color = TraomWarning,
            )
            Text(
              text = "$badgeLabel • ${trip.endDate}",
              style = MaterialTheme.typography.labelMedium,
              color = TraomTextSecondary,
            )
          }
        }

        Surface(
          color = TraomSurfaceElevated,
          shape = RoundedCornerShape(14.dp),
          border = BorderStroke(1.dp, TraomBorder),
          modifier = Modifier.fillMaxWidth(),
        ) {
          Column(modifier = Modifier.padding(12.dp), verticalArrangement = Arrangement.spacedBy(3.dp)) {
            Text(
              text = trip.name,
              style = MaterialTheme.typography.titleMedium.copy(fontWeight = FontWeight.Bold),
              color = TraomTextPrimary,
              maxLines = 1,
              overflow = TextOverflow.Ellipsis,
            )
            Text(
              text = "${trip.destination} • ${trip.startDate} – ${trip.endDate}",
              style = MaterialTheme.typography.bodySmall,
              color = TraomTextSecondary,
            )
          }
        }

        Text(
          text =
            if (isAdmin) {
              "Your scheduled trip dates are over. Would you like to mark this trip as Completed or extend the end date?"
            } else {
              "This active trip's scheduled end date has passed. Open the trip or remind a group admin to complete or extend it."
            },
          style = MaterialTheme.typography.bodySmall,
          color = TraomTextSecondary,
        )

        if (isAdmin) {
          Button(
            onClick = onMarkCompleted,
            modifier = Modifier.fillMaxWidth().heightIn(min = 48.dp).testTag("alarm_dialog_mark_completed"),
            shape = RoundedCornerShape(14.dp),
            colors = ButtonDefaults.buttonColors(containerColor = TraomGold, contentColor = TraomOnGold),
          ) {
            Icon(Icons.Filled.CheckCircle, contentDescription = null, modifier = Modifier.size(18.dp))
            Spacer(modifier = Modifier.width(8.dp))
            Text("Mark Trip Completed", fontWeight = FontWeight.Bold)
          }
          OutlinedButton(
            onClick = onExtendDates,
            modifier = Modifier.fillMaxWidth().heightIn(min = 48.dp).testTag("alarm_dialog_extend_dates"),
            shape = RoundedCornerShape(14.dp),
            border = BorderStroke(1.dp, TraomWarning.copy(alpha = 0.8f)),
            colors = ButtonDefaults.outlinedButtonColors(contentColor = TraomWarning),
          ) {
            Icon(Icons.Filled.CalendarMonth, contentDescription = null, modifier = Modifier.size(18.dp))
            Spacer(modifier = Modifier.width(8.dp))
            Text("Extend Trip Dates", fontWeight = FontWeight.Bold)
          }
        } else {
          Button(
            onClick = onOpenTrip,
            modifier = Modifier.fillMaxWidth().heightIn(min = 48.dp).testTag("alarm_dialog_open_trip"),
            shape = RoundedCornerShape(14.dp),
            colors = ButtonDefaults.buttonColors(containerColor = TraomGold, contentColor = TraomOnGold),
          ) {
            Text("Open Trip Details", fontWeight = FontWeight.Bold)
          }
        }

        TextButton(
          onClick = onDismiss,
          modifier = Modifier.align(Alignment.End).testTag("alarm_dialog_remind_later"),
        ) {
          Text("Remind Me Later", color = TraomTextSecondary)
        }
      }
    }
  }
}
