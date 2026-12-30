package com.example.ui.screens

import androidx.compose.animation.core.Spring
import androidx.compose.animation.core.animateFloatAsState
import androidx.compose.animation.core.spring
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.Canvas
import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.AutoAwesome
import androidx.compose.material.icons.filled.CheckCircle
import androidx.compose.material.icons.filled.DoNotDisturbOn
import androidx.compose.material.icons.filled.Hotel
import androidx.compose.material.icons.filled.LocalActivity
import androidx.compose.material.icons.filled.LocalTaxi
import androidx.compose.material.icons.filled.Restaurant
import androidx.compose.material.icons.filled.Savings
import androidx.compose.material.icons.filled.Shield
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.OutlinedTextFieldDefaults
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.ui.text.input.KeyboardType
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Size
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.StrokeCap
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.example.ui.components.formatCurrency
import com.example.ui.theme.TraomBlueTintBg
import com.example.ui.theme.TraomBorder
import com.example.ui.theme.TraomError
import com.example.ui.theme.TraomGold
import com.example.ui.theme.TraomGoldSoft
import com.example.ui.theme.TraomGoldTintBg
import com.example.ui.theme.TraomGreenTintBg
import com.example.ui.theme.TraomHeroGoldEnd
import com.example.ui.theme.TraomHeroGoldMid
import com.example.ui.theme.TraomBlueText
import com.example.ui.theme.TraomErrorText
import com.example.ui.theme.TraomGoldHighlight
import com.example.ui.theme.TraomGoldText
import com.example.ui.theme.TraomGoldTextBright
import com.example.ui.theme.TraomGoldTextMuted
import com.example.ui.theme.TraomHeroGoldStart
import com.example.ui.theme.TraomRedTintBg
import com.example.ui.theme.TraomSuccess
import com.example.ui.theme.TraomSurface
import com.example.ui.theme.TraomSurfaceCardAlt
import com.example.ui.theme.TraomSurfaceElevated
import com.example.ui.theme.TraomSurfaceInset
import com.example.ui.theme.TraomTextPrimary
import com.example.ui.theme.TraomTextSecondary
import kotlin.math.roundToInt

enum class BudgetStayOption(
  val title: String,
  val shortTitle: String,
  val pricePerNightInr: Int,
  val priceTagSuffix: String,
  val perPersonBed: Boolean,
) {
  HOSTEL_DORM("Hostel Dorm", "Hostel\nDorm", 500, "/N", true),
  ECONOMY_STAY("Economy Stay", "Economy\nStay", 1_000, "/N", false),
  COMFORT_HOTEL("Comfort Hotel", "Comfort\nHotel", 1_200, "/N", false),
  LUXURY_RESORT("Luxury Resort", "Luxury\nResort", 2_500, "+/N", false),
  NONE("No Stay (Own)", "None", 0, "", false),
}

enum class BudgetDiningOption(
  val title: String,
  val mealPriceInr: Int,
  val priceLabel: String,
  val breakdownLabel: String,
) {
  SAVER("Saver", 200, "₹200+/Meal", "Saver Meals"),
  COMFORT("Comfort", 400, "₹400+/M", "Comfort Meals"),
  PREMIUM("Premium", 900, "₹900+/M", "Premium Meals"),
  NONE("No Food (Own)", 0, "₹0", "Excluded"),
}

private val ArcTravelColor = Color(0xFFD49B1A)
private val ArcStayColor = Color(0xFF39C592)
private val ArcFoodColor = Color(0xFFF08A4B)
private val ArcExtrasColor = Color(0xFF7FA6F6)
private val ArcTrackColor: Color
  get() = TraomBorder

@Composable
private fun DestinationAiRateBadge(
  destinationName: String,
  isAiLive: Boolean,
  isAiLoading: Boolean,
  onClick: (() -> Unit)?,
  testTag: String,
) {
  val cleanDest = destinationName.trim()
  if (cleanDest.length < 2 && !isAiLoading && !isAiLive) return
  Surface(
    onClick = { onClick?.invoke() },
    enabled = onClick != null && !isAiLoading,
    color = if (isAiLive) TraomGreenTintBg else TraomGoldSoft,
    shape = RoundedCornerShape(999.dp),
    border = BorderStroke(0.9.dp, if (isAiLive) TraomSuccess.copy(alpha = 0.8f) else TraomGold.copy(alpha = 0.7f)),
    modifier = Modifier.testTag(testTag),
  ) {
    Row(
      modifier = Modifier.padding(horizontal = 8.dp, vertical = 3.5.dp),
      verticalAlignment = Alignment.CenterVertically,
      horizontalArrangement = Arrangement.spacedBy(4.dp),
    ) {
      if (isAiLoading) {
        CircularProgressIndicator(
          modifier = Modifier.size(10.dp),
          strokeWidth = 1.6.dp,
          color = TraomGold,
        )
      } else {
        Icon(
          imageVector = Icons.Filled.AutoAwesome,
          contentDescription = "AI destination rates",
          tint = if (isAiLive) TraomSuccess else TraomGold,
          modifier = Modifier.size(11.dp),
        )
      }
      Text(
        text =
          when {
            isAiLoading -> "Checking AI..."
            isAiLive && cleanDest.isNotBlank() -> "Live AI • ${cleanDest.take(14)}"
            isAiLive -> "Live AI Rates"
            else -> "AI Rates"
          },
        style = MaterialTheme.typography.labelSmall.copy(fontSize = 10.sp, fontWeight = FontWeight.Bold),
        color = if (isAiLive) TraomSuccess else TraomGold,
        maxLines = 1,
        overflow = TextOverflow.Ellipsis,
      )
    }
  }
}

@Composable
internal fun AccommodationCategoryCard(
  selectedStay: BudgetStayOption,
  currency: String,
  fxDivisor: Double,
  onSelectStay: (BudgetStayOption) -> Unit,
  modifier: Modifier = Modifier,
  stayPricesInr: Map<BudgetStayOption, Int> = emptyMap(),
  destinationName: String = "",
  isAiPricingLive: Boolean = false,
  isAiLoading: Boolean = false,
  aiPricingTip: String = "",
  onRefreshAiPricing: (() -> Unit)? = null,
) {
  Surface(
    color = TraomSurface,
    shape = RoundedCornerShape(20.dp),
    border = BorderStroke(1.dp, if (isAiPricingLive) TraomGold.copy(alpha = 0.55f) else TraomBorder.copy(alpha = 0.85f)),
    modifier = modifier.fillMaxWidth().testTag("budget_accommodation_card"),
  ) {
    Column(
      modifier = Modifier.padding(14.dp),
      verticalArrangement = Arrangement.spacedBy(10.dp),
    ) {
      Row(
        modifier = Modifier.fillMaxWidth(),
        verticalAlignment = Alignment.CenterVertically,
        horizontalArrangement = Arrangement.SpaceBetween,
      ) {
        Row(
          verticalAlignment = Alignment.CenterVertically,
          horizontalArrangement = Arrangement.spacedBy(7.dp),
          modifier = Modifier.weight(1f).padding(end = 6.dp),
        ) {
          Icon(
            imageVector = Icons.Filled.Hotel,
            contentDescription = null,
            tint = TraomGold,
            modifier = Modifier.size(17.dp),
          )
          Text(
            text = "ACCOMMODATION",
            style =
              MaterialTheme.typography.labelLarge.copy(
                fontWeight = FontWeight.Bold,
                letterSpacing = 0.7.sp,
              ),
            color = TraomGoldText,
            maxLines = 1,
            overflow = TextOverflow.Ellipsis,
          )
        }
        Row(
          verticalAlignment = Alignment.CenterVertically,
          horizontalArrangement = Arrangement.spacedBy(6.dp),
        ) {
          DestinationAiRateBadge(
            destinationName = destinationName,
            isAiLive = isAiPricingLive,
            isAiLoading = isAiLoading,
            onClick = onRefreshAiPricing,
            testTag = "budget_stay_ai_badge",
          )
          if (destinationName.trim().length < 2 && !isAiLoading && !isAiPricingLive) {
            Text(
              text = if (selectedStay.perPersonBed) "Per bed" else "Per room",
              style = MaterialTheme.typography.labelSmall,
              color = TraomTextSecondary,
            )
          }
        }
      }

      val stayGridOptions = rememberStayGridOptions()
      Row(
        modifier = Modifier.fillMaxWidth(),
        horizontalArrangement = Arrangement.spacedBy(7.dp),
      ) {
        stayGridOptions.forEach { option ->
          val active = selectedStay == option
          val resolvedPriceInr = (stayPricesInr[option] ?: option.pricePerNightInr).coerceAtLeast(100)
          val displayRate =
            if (currency == "INR") {
              "₹$resolvedPriceInr${option.priceTagSuffix}"
            } else {
              val converted = (resolvedPriceInr / fxDivisor).roundToInt().coerceAtLeast(1)
              val sym = if (currency == "EUR") "€" else "$"
              "$sym$converted${option.priceTagSuffix}"
            }
          Surface(
            onClick = { onSelectStay(option) },
            color = if (active) TraomGoldTintBg else TraomSurfaceCardAlt,
            shape = RoundedCornerShape(13.dp),
            border =
              BorderStroke(
                width = if (active) 1.3.dp else 1.dp,
                color = if (active) TraomGold else TraomBorder,
              ),
            modifier =
              Modifier.weight(1f).testTag("budget_stay_option_${option.name.lowercase()}"),
          ) {
            Column(
              modifier = Modifier.padding(horizontal = 5.dp, vertical = 10.dp),
              horizontalAlignment = Alignment.CenterHorizontally,
              verticalArrangement = Arrangement.spacedBy(4.dp),
            ) {
              Text(
                text = option.shortTitle,
                style =
                  MaterialTheme.typography.labelSmall.copy(
                    fontWeight = FontWeight.Bold,
                    lineHeight = 14.sp,
                  ),
                color = if (active) TraomGoldTextBright else TraomTextPrimary,
                textAlign = TextAlign.Center,
                maxLines = 2,
                overflow = TextOverflow.Ellipsis,
              )
              Text(
                text = displayRate,
                style =
                  MaterialTheme.typography.labelSmall.copy(
                    fontSize = 10.5.sp,
                    fontWeight = FontWeight.SemiBold,
                  ),
                color = if (active) TraomGold else TraomTextSecondary,
                maxLines = 1,
                overflow = TextOverflow.Ellipsis,
              )
            }
          }
        }
      }

      // Dedicated "No Stay / Own Stay (₹0)" Option
      val noStaySelected = selectedStay == BudgetStayOption.NONE
      Surface(
        onClick = {
          onSelectStay(if (noStaySelected) BudgetStayOption.ECONOMY_STAY else BudgetStayOption.NONE)
        },
        color = if (noStaySelected) TraomGreenTintBg else TraomSurfaceCardAlt,
        shape = RoundedCornerShape(12.dp),
        border =
          BorderStroke(
            width = if (noStaySelected) 1.3.dp else 1.dp,
            color = if (noStaySelected) TraomSuccess.copy(alpha = 0.85f) else TraomBorder.copy(alpha = 0.8f),
          ),
        modifier = Modifier.fillMaxWidth().heightIn(min = 48.dp).testTag("budget_stay_option_none"),
      ) {
        Row(
          modifier = Modifier.padding(horizontal = 12.dp, vertical = 10.dp),
          verticalAlignment = Alignment.CenterVertically,
          horizontalArrangement = Arrangement.SpaceBetween,
        ) {
          Row(
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.spacedBy(8.dp),
            modifier = Modifier.weight(1f),
          ) {
            Icon(
              imageVector = if (noStaySelected) Icons.Filled.CheckCircle else Icons.Filled.DoNotDisturbOn,
              contentDescription = "No hotel stay",
              tint = if (noStaySelected) TraomSuccess else TraomTextSecondary,
              modifier = Modifier.size(17.dp),
            )
            Text(
              text =
                if (noStaySelected) {
                  "No Stay Selected • Own Stay / Day Trip"
                } else {
                  "No Hotel Needed? Skip Stay Cost"
                },
              style = MaterialTheme.typography.labelMedium.copy(fontWeight = FontWeight.SemiBold),
              color = if (noStaySelected) TraomSuccess else TraomTextPrimary.copy(alpha = 0.88f),
              maxLines = 1,
              overflow = TextOverflow.Ellipsis,
            )
          }
          Text(
            text = if (currency == "EUR") "€0" else if (currency == "USD") "$0" else "₹0",
            style = MaterialTheme.typography.labelMedium.copy(fontWeight = FontWeight.ExtraBold),
            color = if (noStaySelected) TraomSuccess else TraomGold,
          )
        }
      }

      if (noStaySelected) {
        Text(
          text = "Hotel cost excluded — ideal for home/friend stays, camping, or same-day trips.",
          style = MaterialTheme.typography.labelSmall,
          color = TraomSuccess.copy(alpha = 0.9f),
          maxLines = 2,
          overflow = TextOverflow.Ellipsis,
        )
      } else if (aiPricingTip.isNotBlank()) {
        Text(
          text = aiPricingTip,
          style = MaterialTheme.typography.labelSmall,
          color = TraomGoldTextMuted,
          maxLines = 2,
          overflow = TextOverflow.Ellipsis,
        )
      } else if (destinationName.trim().length >= 2) {
        Text(
          text =
            "${if (selectedStay.perPersonBed) "Per bed" else "Per room"} • Estimated for ${destinationName.trim()}",
          style = MaterialTheme.typography.labelSmall,
          color = TraomTextSecondary,
          maxLines = 1,
          overflow = TextOverflow.Ellipsis,
        )
      }
    }
  }
}

private fun rememberStayGridOptions(): List<BudgetStayOption> =
  listOf(
    BudgetStayOption.HOSTEL_DORM,
    BudgetStayOption.ECONOMY_STAY,
    BudgetStayOption.COMFORT_HOTEL,
    BudgetStayOption.LUXURY_RESORT,
  )

@Composable
internal fun DiningPreferenceCard(
  selectedDining: BudgetDiningOption,
  currency: String,
  fxDivisor: Double,
  onSelectDining: (BudgetDiningOption) -> Unit,
  modifier: Modifier = Modifier,
  diningMealPricesInr: Map<BudgetDiningOption, Int> = emptyMap(),
  destinationName: String = "",
  isAiPricingLive: Boolean = false,
  isAiLoading: Boolean = false,
  onRefreshAiPricing: (() -> Unit)? = null,
) {
  Surface(
    color = TraomSurface,
    shape = RoundedCornerShape(20.dp),
    border = BorderStroke(1.dp, if (isAiPricingLive) TraomGold.copy(alpha = 0.55f) else TraomBorder.copy(alpha = 0.85f)),
    modifier = modifier.fillMaxWidth().testTag("budget_dining_card"),
  ) {
    Column(
      modifier = Modifier.padding(14.dp),
      verticalArrangement = Arrangement.spacedBy(10.dp),
    ) {
      Row(
        modifier = Modifier.fillMaxWidth(),
        verticalAlignment = Alignment.CenterVertically,
        horizontalArrangement = Arrangement.SpaceBetween,
      ) {
        Row(
          verticalAlignment = Alignment.CenterVertically,
          horizontalArrangement = Arrangement.spacedBy(7.dp),
          modifier = Modifier.weight(1f).padding(end = 6.dp),
        ) {
          Icon(
            imageVector = Icons.Filled.Restaurant,
            contentDescription = null,
            tint = TraomGold,
            modifier = Modifier.size(17.dp),
          )
          Text(
            text = "DINING PREFERENCE",
            style =
              MaterialTheme.typography.labelLarge.copy(
                fontWeight = FontWeight.Bold,
                letterSpacing = 0.7.sp,
              ),
            color = TraomGoldText,
            maxLines = 1,
            overflow = TextOverflow.Ellipsis,
          )
        }
        DestinationAiRateBadge(
          destinationName = destinationName,
          isAiLive = isAiPricingLive,
          isAiLoading = isAiLoading,
          onClick = onRefreshAiPricing,
          testTag = "budget_dining_ai_badge",
        )
      }

      Row(
        modifier = Modifier.fillMaxWidth(),
        horizontalArrangement = Arrangement.spacedBy(8.dp),
      ) {
        listOf(
          BudgetDiningOption.SAVER,
          BudgetDiningOption.COMFORT,
          BudgetDiningOption.PREMIUM,
        ).forEach { option ->
          val active = selectedDining == option
          val resolvedMealInr = (diningMealPricesInr[option] ?: option.mealPriceInr).coerceAtLeast(50)
          val rateLabel =
            if (currency == "INR") {
              "₹$resolvedMealInr/Meal"
            } else {
              val converted = (resolvedMealInr / fxDivisor).roundToInt().coerceAtLeast(1)
              val sym = if (currency == "EUR") "€" else "$"
              "$sym$converted/M"
            }
          Surface(
            onClick = { onSelectDining(option) },
            color = if (active) TraomGoldTintBg else TraomSurfaceCardAlt,
            shape = RoundedCornerShape(13.dp),
            border =
              BorderStroke(
                width = if (active) 1.3.dp else 1.dp,
                color = if (active) TraomGold else TraomBorder,
              ),
            modifier =
              Modifier.weight(1f).testTag("budget_dining_option_${option.name.lowercase()}"),
          ) {
            Column(
              modifier = Modifier.padding(horizontal = 8.dp, vertical = 11.dp),
              horizontalAlignment = Alignment.CenterHorizontally,
              verticalArrangement = Arrangement.spacedBy(3.dp),
            ) {
              Text(
                text = option.title,
                style = MaterialTheme.typography.labelMedium.copy(fontWeight = FontWeight.Bold),
                color = if (active) TraomGoldTextBright else TraomTextPrimary,
                maxLines = 1,
              )
              Text(
                text = rateLabel,
                style =
                  MaterialTheme.typography.labelSmall.copy(
                    fontSize = 11.sp,
                    fontWeight = FontWeight.SemiBold,
                  ),
                color = if (active) TraomGold else TraomTextSecondary,
                maxLines = 1,
              )
            }
          }
        }
      }

      // Optional "No Food / Own Meals (₹0)" toggle
      val noFoodSelected = selectedDining == BudgetDiningOption.NONE
      Surface(
        onClick = {
          onSelectDining(if (noFoodSelected) BudgetDiningOption.SAVER else BudgetDiningOption.NONE)
        },
        color = if (noFoodSelected) TraomGreenTintBg else TraomSurfaceCardAlt,
        shape = RoundedCornerShape(12.dp),
        border =
          BorderStroke(
            width = if (noFoodSelected) 1.2.dp else 1.dp,
            color = if (noFoodSelected) TraomSuccess.copy(alpha = 0.85f) else TraomBorder.copy(alpha = 0.8f),
          ),
        modifier = Modifier.fillMaxWidth().heightIn(min = 48.dp).testTag("budget_dining_option_none"),
      ) {
        Row(
          modifier = Modifier.padding(horizontal = 12.dp, vertical = 10.dp),
          verticalAlignment = Alignment.CenterVertically,
          horizontalArrangement = Arrangement.SpaceBetween,
        ) {
          Row(
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.spacedBy(8.dp),
            modifier = Modifier.weight(1f),
          ) {
            Icon(
              imageVector = if (noFoodSelected) Icons.Filled.CheckCircle else Icons.Filled.DoNotDisturbOn,
              contentDescription = "No food cost",
              tint = if (noFoodSelected) TraomSuccess else TraomTextSecondary,
              modifier = Modifier.size(16.dp),
            )
            Text(
              text =
                if (noFoodSelected) "No Food Selected • Own Meals / Home"
                else "Skip Food Cost (Cooking / Family Meals)",
              style = MaterialTheme.typography.labelMedium.copy(fontWeight = FontWeight.SemiBold),
              color = if (noFoodSelected) TraomSuccess else TraomTextPrimary.copy(alpha = 0.86f),
              maxLines = 1,
              overflow = TextOverflow.Ellipsis,
            )
          }
          Text(
            text = if (currency == "EUR") "€0" else if (currency == "USD") "$0" else "₹0",
            style = MaterialTheme.typography.labelMedium.copy(fontWeight = FontWeight.ExtraBold),
            color = if (noFoodSelected) TraomSuccess else TraomGold,
          )
        }
      }

      Text(
        text =
          when {
            noFoodSelected -> "Dining cost excluded (₹0) from total estimate."
            destinationName.trim().length >= 2 -> "2 meals/day • Local ${destinationName.trim()} dining rates"
            else -> "2 meals/day • Enter destination for live AI local rates"
          },
        style = MaterialTheme.typography.labelSmall,
        color = if (noFoodSelected) TraomSuccess.copy(alpha = 0.9f) else TraomTextSecondary,
        maxLines = 1,
        overflow = TextOverflow.Ellipsis,
      )
    }
  }
}

@Composable
internal fun ExtrasAndBufferCard(
  includeLocalTransport: Boolean,
  onToggleLocalTransport: () -> Unit,
  localTransportAmountText: String,
  includeActivities: Boolean,
  onToggleActivities: () -> Unit,
  activitiesAmountText: String,
  bufferPercent: Int,
  onCycleBufferPercent: () -> Unit,
  bufferAmountText: String,
  modifier: Modifier = Modifier,
) {
  Surface(
    color = TraomSurface,
    shape = RoundedCornerShape(20.dp),
    border = BorderStroke(1.dp, TraomBorder.copy(alpha = 0.85f)),
    modifier = modifier.fillMaxWidth().testTag("budget_extras_card"),
  ) {
    Column(
      modifier = Modifier.padding(14.dp),
      verticalArrangement = Arrangement.spacedBy(10.dp),
    ) {
      Row(
        modifier = Modifier.fillMaxWidth(),
        verticalAlignment = Alignment.CenterVertically,
        horizontalArrangement = Arrangement.SpaceBetween,
      ) {
        Row(
          verticalAlignment = Alignment.CenterVertically,
          horizontalArrangement = Arrangement.spacedBy(7.dp),
        ) {
          Icon(
            imageVector = Icons.Filled.LocalActivity,
            contentDescription = null,
            tint = TraomGold,
            modifier = Modifier.size(17.dp),
          )
          Text(
            text = "EXTRAS & SAFETY BUFFER",
            style =
              MaterialTheme.typography.labelLarge.copy(
                fontWeight = FontWeight.Bold,
                letterSpacing = 0.7.sp,
              ),
            color = TraomGoldText,
          )
        }
        Text(
          text = "Optional",
          style = MaterialTheme.typography.labelSmall,
          color = TraomTextSecondary,
        )
      }

      Row(
        modifier = Modifier.fillMaxWidth(),
        horizontalArrangement = Arrangement.spacedBy(8.dp),
      ) {
        ExtraToggleChip(
          icon = Icons.Filled.LocalTaxi,
          title = "Local Travel",
          subtitle = if (includeLocalTransport) localTransportAmountText else "Tap to add",
          active = includeLocalTransport,
          onClick = onToggleLocalTransport,
          modifier = Modifier.weight(1f).testTag("budget_extra_local_toggle"),
        )
        ExtraToggleChip(
          icon = Icons.Filled.LocalActivity,
          title = "Activities",
          subtitle = if (includeActivities) activitiesAmountText else "Tap to add",
          active = includeActivities,
          onClick = onToggleActivities,
          modifier = Modifier.weight(1f).testTag("budget_extra_activities_toggle"),
        )
        ExtraToggleChip(
          icon = Icons.Filled.Shield,
          title = if (bufferPercent > 0) "Buffer $bufferPercent%" else "Buffer OFF",
          subtitle = if (bufferPercent > 0) bufferAmountText else "Tap: 5% / 10%",
          active = bufferPercent > 0,
          onClick = onCycleBufferPercent,
          modifier = Modifier.weight(1f).testTag("budget_extra_buffer_toggle"),
        )
      }
    }
  }
}

@Composable
private fun ExtraToggleChip(
  icon: androidx.compose.ui.graphics.vector.ImageVector,
  title: String,
  subtitle: String,
  active: Boolean,
  onClick: () -> Unit,
  modifier: Modifier = Modifier,
) {
  Surface(
    onClick = onClick,
    color = if (active) TraomBlueTintBg else TraomSurfaceCardAlt,
    shape = RoundedCornerShape(13.dp),
    border =
      BorderStroke(
        width = if (active) 1.25.dp else 1.dp,
        color = if (active) ArcExtrasColor else TraomBorder,
      ),
    modifier = modifier.heightIn(min = 56.dp),
  ) {
    Column(
      modifier = Modifier.padding(horizontal = 6.dp, vertical = 9.dp),
      horizontalAlignment = Alignment.CenterHorizontally,
      verticalArrangement = Arrangement.spacedBy(3.dp),
    ) {
      Icon(
        imageVector = icon,
        contentDescription = title,
        tint = if (active) ArcExtrasColor else TraomTextSecondary,
        modifier = Modifier.size(16.dp),
      )
      Text(
        text = title,
        style = MaterialTheme.typography.labelSmall.copy(fontWeight = FontWeight.Bold),
        color = if (active) TraomBlueText else TraomTextPrimary,
        maxLines = 1,
        overflow = TextOverflow.Ellipsis,
      )
      Text(
        text = subtitle,
        style = MaterialTheme.typography.labelSmall.copy(fontSize = 10.sp, fontWeight = FontWeight.SemiBold),
        color = if (active) ArcExtrasColor else TraomTextSecondary,
        maxLines = 1,
        overflow = TextOverflow.Ellipsis,
      )
    }
  }
}

@Composable
internal fun EstimatedTripArcBreakdownCard(
  totalCost: Double,
  perPersonCost: Double,
  travelCost: Double,
  travelSubtitle: String,
  stayCost: Double,
  staySubtitle: String,
  foodCost: Double,
  foodSubtitle: String,
  extrasCost: Double = 0.0,
  extrasSubtitle: String = "",
  targetPerPersonText: String = "",
  onTargetPerPersonChange: (String) -> Unit = {},
  currency: String,
  hasRoute: Boolean,
  modifier: Modifier = Modifier,
) {
  val safeTotal = totalCost.coerceAtLeast(0.0)
  val rawTravelRatio = if (safeTotal > 0.0) (travelCost / safeTotal).toFloat().coerceIn(0f, 1f) else 0f
  val rawStayRatio = if (safeTotal > 0.0) (stayCost / safeTotal).toFloat().coerceIn(0f, 1f) else 0f
  val rawFoodRatio = if (safeTotal > 0.0) (foodCost / safeTotal).toFloat().coerceIn(0f, 1f) else 0f
  val rawExtrasRatio =
    if (safeTotal > 0.0 && extrasCost > 0.0) (1f - rawTravelRatio - rawStayRatio - rawFoodRatio).coerceIn(0f, 1f) else 0f

  val animTravel by animateFloatAsState(
    targetValue = rawTravelRatio,
    animationSpec = spring(stiffness = Spring.StiffnessLow),
    label = "arc_travel_ratio",
  )
  val animStay by animateFloatAsState(
    targetValue = rawStayRatio,
    animationSpec = spring(stiffness = Spring.StiffnessLow),
    label = "arc_stay_ratio",
  )
  val animFood by animateFloatAsState(
    targetValue = rawFoodRatio,
    animationSpec = spring(stiffness = Spring.StiffnessLow),
    label = "arc_food_ratio",
  )
  val animExtras by animateFloatAsState(
    targetValue = rawExtrasRatio,
    animationSpec = spring(stiffness = Spring.StiffnessLow),
    label = "arc_extras_ratio",
  )

  val cardGradient =
    Brush.verticalGradient(
      colors = listOf(TraomHeroGoldStart, TraomHeroGoldMid, TraomHeroGoldEnd)
    )

  Surface(
    color = Color.Transparent,
    shape = RoundedCornerShape(22.dp),
    border = BorderStroke(1.2.dp, TraomGold.copy(alpha = 0.78f)),
    modifier = modifier.fillMaxWidth().testTag("estimate_hero_card"),
  ) {
    Column(
      modifier =
        Modifier.fillMaxWidth()
          .background(cardGradient)
          .padding(horizontal = 16.dp, vertical = 18.dp),
      verticalArrangement = Arrangement.spacedBy(16.dp),
    ) {
      // Title
      Text(
        text = "Estimated Trip Amount",
        style =
          MaterialTheme.typography.titleMedium.copy(
            fontWeight = FontWeight.Bold,
            letterSpacing = 0.4.sp,
          ),
        color = TraomGoldText,
        modifier = Modifier.align(Alignment.CenterHorizontally),
      )

      // Top Split: Left Semi-Circular Arch Chart + Right Total & Per Person Boxes
      Row(
        modifier = Modifier.fillMaxWidth(),
        horizontalArrangement = Arrangement.spacedBy(14.dp),
        verticalAlignment = Alignment.CenterVertically,
      ) {
        // Left: Semi-Circular Segmented Arch Gauge
        Column(
          modifier = Modifier.weight(1.05f),
          horizontalAlignment = Alignment.CenterHorizontally,
          verticalArrangement = Arrangement.spacedBy(8.dp),
        ) {
          Box(
            modifier = Modifier.fillMaxWidth().height(112.dp),
            contentAlignment = Alignment.BottomCenter,
          ) {
            Canvas(modifier = Modifier.fillMaxSize().padding(horizontal = 6.dp, vertical = 4.dp)) {
              val strokePx = 15.dp.toPx()
              val diameter = minOf(size.width - strokePx, (size.height - strokePx * 0.5f) * 2f)
                .coerceAtLeast(40f)
              val topLeft =
                Offset(
                  x = (size.width - diameter) / 2f,
                  y = size.height - (diameter / 2f) - (strokePx * 0.25f),
                )
              val arcSize = Size(diameter, diameter)
              val strokeStyle = Stroke(width = strokePx, cap = StrokeCap.Butt)

              // Base track arch (180 degrees from left to right)
              drawArc(
                color = ArcTrackColor,
                startAngle = 180f,
                sweepAngle = 180f,
                useCenter = false,
                topLeft = topLeft,
                size = arcSize,
                style = strokeStyle,
              )

              if (safeTotal > 0.0) {
                val gapDeg = 2.5f
                val segments =
                  listOf(
                    ArcTravelColor to (animTravel * 180f),
                    ArcStayColor to (animStay * 180f),
                    ArcFoodColor to (animFood * 180f),
                    ArcExtrasColor to (animExtras * 180f),
                  ).filter { it.second > 0.6f }

                var cursor = 180f
                segments.forEachIndexed { idx, (segColor, rawSweep) ->
                  val isLast = idx == segments.lastIndex
                  val sweep =
                    if (segments.size > 1 && !isLast) {
                      (rawSweep - gapDeg).coerceAtLeast(1f)
                    } else {
                      rawSweep.coerceAtMost(360f - cursor)
                    }
                  drawArc(
                    color = segColor,
                    startAngle = cursor,
                    sweepAngle = sweep,
                    useCenter = false,
                    topLeft = topLeft,
                    size = arcSize,
                    style = strokeStyle,
                  )
                  cursor += rawSweep
                }
              }
            }

            Column(
              horizontalAlignment = Alignment.CenterHorizontally,
              modifier = Modifier.padding(bottom = 12.dp),
            ) {
              Text(
                text = "Total",
                style = MaterialTheme.typography.labelMedium.copy(fontWeight = FontWeight.Bold),
                color = TraomGoldText,
              )
              Text(
                text = if (safeTotal > 0.0) "Split" else "Ready",
                style = MaterialTheme.typography.labelSmall.copy(fontSize = 10.sp),
                color = TraomTextSecondary,
              )
            }
          }

          // Compact Color Legend Row
          Row(
            horizontalArrangement = Arrangement.spacedBy(8.dp),
            verticalAlignment = Alignment.CenterVertically,
          ) {
            ArcLegendItem(color = ArcTravelColor, label = "Travel")
            ArcLegendItem(color = ArcStayColor, label = "Stay")
            ArcLegendItem(color = ArcFoodColor, label = "Food")
            if (extrasCost > 0.0) {
              ArcLegendItem(color = ArcExtrasColor, label = "More")
            }
          }
        }

        // Right: Total Amount + Per Person Stat Cards
        Column(
          modifier = Modifier.weight(1f),
          verticalArrangement = Arrangement.spacedBy(10.dp),
        ) {
          AmountStatBox(
            label = "Total Amount",
            amountText = formatCurrency(safeTotal, currency),
            highlight = true,
            testTag = "estimate_hero_total",
          )
          AmountStatBox(
            label = "Per Person",
            amountText = formatCurrency(perPersonCost.coerceAtLeast(0.0), currency),
            highlight = false,
            testTag = "estimate_hero_per_person",
          )
        }
      }

      HorizontalDivider(color = TraomGold.copy(alpha = 0.25f))

      if (!hasRoute && safeTotal <= 0.0) {
        Text(
          text = "Select a Quick Route or enter Origin & Destination above to calculate your trip estimate.",
          style = MaterialTheme.typography.bodySmall,
          color = TraomTextSecondary,
          textAlign = TextAlign.Center,
          modifier = Modifier.fillMaxWidth().padding(vertical = 4.dp),
        )
      } else {
        Column(verticalArrangement = Arrangement.spacedBy(12.dp)) {
          EstimateBreakdownLine(
            dotColor = ArcTravelColor,
            title = "Traveling",
            subtitle = travelSubtitle,
            amountText = formatCurrency(travelCost, currency),
          )
          EstimateBreakdownLine(
            dotColor = ArcStayColor,
            title = "Stay",
            subtitle = staySubtitle,
            amountText = if (stayCost <= 0.0) "Excluded" else formatCurrency(stayCost, currency),
          )
          EstimateBreakdownLine(
            dotColor = ArcFoodColor,
            title = "Food",
            subtitle = foodSubtitle,
            amountText = if (foodCost <= 0.0) "Excluded" else formatCurrency(foodCost, currency),
          )
          if (extrasCost > 0.0) {
            EstimateBreakdownLine(
              dotColor = ArcExtrasColor,
              title = "Extras & Buffer",
              subtitle = extrasSubtitle,
              amountText = formatCurrency(extrasCost, currency),
            )
          }
        }

        // Target Budget Fit Checker
        val sym = if (currency == "EUR") "€" else if (currency == "USD") "$" else "₹"
        val targetValue = targetPerPersonText.toDoubleOrNull()
        Column(verticalArrangement = Arrangement.spacedBy(6.dp)) {
          HorizontalDivider(color = TraomGold.copy(alpha = 0.18f))
          Row(
            modifier = Modifier.fillMaxWidth(),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.spacedBy(10.dp),
          ) {
            Icon(
              imageVector = Icons.Filled.Savings,
              contentDescription = "Target budget per person",
              tint = TraomGold,
              modifier = Modifier.size(18.dp),
            )
            OutlinedTextField(
              value = targetPerPersonText,
              onValueChange = { raw -> onTargetPerPersonChange(raw.filter { it.isDigit() }.take(7)) },
              placeholder = {
                Text(
                  "Target budget / person ($sym)",
                  style = MaterialTheme.typography.labelSmall,
                  color = TraomTextSecondary,
                )
              },
              singleLine = true,
              keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Number),
              colors =
                OutlinedTextFieldDefaults.colors(
                  focusedBorderColor = TraomGold,
                  unfocusedBorderColor = TraomBorder.copy(alpha = 0.7f),
                  focusedTextColor = TraomTextPrimary,
                  unfocusedTextColor = TraomTextPrimary,
                  cursorColor = TraomGold,
                  focusedContainerColor = TraomSurfaceInset,
                  unfocusedContainerColor = TraomSurfaceInset,
                ),
              shape = RoundedCornerShape(12.dp),
              modifier = Modifier.weight(1f).testTag("budget_target_input"),
            )
          }
          if (targetValue != null && targetValue > 0.0) {
            val diff = targetValue - perPersonCost
            val fits = diff >= 0.0
            Surface(
              color = if (fits) TraomGreenTintBg else TraomRedTintBg,
              shape = RoundedCornerShape(10.dp),
              border =
                BorderStroke(
                  0.9.dp,
                  if (fits) TraomSuccess.copy(alpha = 0.7f) else TraomError.copy(alpha = 0.7f),
                ),
              modifier = Modifier.fillMaxWidth().testTag("budget_target_status"),
            ) {
              Text(
                text =
                  if (fits) {
                    "Within budget! You still save ${formatCurrency(diff, currency)} per person."
                  } else {
                    "Over budget by ${formatCurrency(-diff, currency)}/person — try Bus/SL, Hostel or No Stay."
                  },
                style = MaterialTheme.typography.labelSmall.copy(fontWeight = FontWeight.SemiBold),
                color = if (fits) TraomSuccess else TraomErrorText,
                modifier = Modifier.padding(horizontal = 10.dp, vertical = 8.dp),
              )
            }
          }
        }
      }
    }
  }
}

@Composable
private fun ArcLegendItem(
  color: Color,
  label: String,
) {
  Row(
    verticalAlignment = Alignment.CenterVertically,
    horizontalArrangement = Arrangement.spacedBy(4.dp),
  ) {
    Box(
      modifier = Modifier.size(7.dp).clip(CircleShape).background(color)
    )
    Text(
      text = label,
      style = MaterialTheme.typography.labelSmall.copy(fontSize = 10.sp),
      color = TraomTextSecondary,
      maxLines = 1,
    )
  }
}

@Composable
private fun AmountStatBox(
  label: String,
  amountText: String,
  highlight: Boolean,
  testTag: String,
) {
  Surface(
    color = if (highlight) TraomGoldTintBg else TraomSurfaceElevated,
    shape = RoundedCornerShape(14.dp),
    border =
      BorderStroke(
        width = if (highlight) 1.2.dp else 1.dp,
        color = if (highlight) TraomGold.copy(alpha = 0.85f) else TraomBorder,
      ),
    modifier = Modifier.fillMaxWidth(),
  ) {
    Column(
      modifier = Modifier.fillMaxWidth().padding(horizontal = 12.dp, vertical = 10.dp),
      horizontalAlignment = Alignment.CenterHorizontally,
      verticalArrangement = Arrangement.spacedBy(2.dp),
    ) {
      Text(
        text = label,
        style = MaterialTheme.typography.labelSmall.copy(fontWeight = FontWeight.Medium),
        color = TraomTextSecondary,
        maxLines = 1,
      )
      Text(
        text = amountText,
        style =
          MaterialTheme.typography.titleLarge.copy(
            fontWeight = FontWeight.ExtraBold,
            fontSize = if (highlight) 21.sp else 18.sp,
          ),
        color = if (highlight) TraomGoldHighlight else TraomGoldText,
        maxLines = 1,
        overflow = TextOverflow.Ellipsis,
        modifier = Modifier.testTag(testTag),
      )
    }
  }
}

@Composable
private fun EstimateBreakdownLine(
  dotColor: Color,
  title: String,
  subtitle: String,
  amountText: String,
) {
  Row(
    modifier = Modifier.fillMaxWidth(),
    horizontalArrangement = Arrangement.SpaceBetween,
    verticalAlignment = Alignment.CenterVertically,
  ) {
    Row(
      modifier = Modifier.weight(1f).padding(end = 10.dp),
      verticalAlignment = Alignment.Top,
      horizontalArrangement = Arrangement.spacedBy(9.dp),
    ) {
      Box(
        modifier =
          Modifier.padding(top = 6.dp)
            .size(8.dp)
            .clip(CircleShape)
            .background(dotColor)
      )
      Column(verticalArrangement = Arrangement.spacedBy(2.dp)) {
        Text(
          text = title,
          style = MaterialTheme.typography.bodyMedium.copy(fontWeight = FontWeight.Bold),
          color = TraomTextPrimary,
        )
        Text(
          text = subtitle,
          style = MaterialTheme.typography.labelSmall,
          color = TraomTextSecondary,
          maxLines = 2,
          overflow = TextOverflow.Ellipsis,
        )
      }
    }
    Text(
      text = amountText,
      style = MaterialTheme.typography.titleMedium.copy(fontWeight = FontWeight.Bold),
      color = TraomGoldText,
      maxLines = 1,
    )
  }
}
