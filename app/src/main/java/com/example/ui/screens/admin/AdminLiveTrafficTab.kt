package com.example.ui.screens.admin

import androidx.compose.animation.core.RepeatMode
import androidx.compose.animation.core.animateFloat
import androidx.compose.animation.core.animateFloatAsState
import androidx.compose.animation.core.infiniteRepeatable
import androidx.compose.animation.core.rememberInfiniteTransition
import androidx.compose.animation.core.tween
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.Canvas
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.horizontalScroll
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.rounded.AutoAwesome
import androidx.compose.material.icons.rounded.CleaningServices
import androidx.compose.material.icons.rounded.CloudQueue
import androidx.compose.material.icons.rounded.DeleteOutline
import androidx.compose.material.icons.rounded.EmojiEvents
import androidx.compose.material.icons.rounded.Explore
import androidx.compose.material.icons.rounded.FilterList
import androidx.compose.material.icons.rounded.Forum
import androidx.compose.material.icons.rounded.Groups
import androidx.compose.material.icons.rounded.Insights
import androidx.compose.material.icons.rounded.Public
import androidx.compose.material.icons.rounded.Shield
import androidx.compose.material.icons.rounded.Star
import androidx.compose.material.icons.rounded.Timeline
import androidx.compose.material.icons.rounded.TrendingUp
import androidx.compose.material.icons.rounded.WarningAmber
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.Path
import androidx.compose.ui.graphics.StrokeCap
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.example.data.model.ActivationFunnelStats
import com.example.data.model.AdminTelemetrySnapshot
import com.example.data.model.DailyTrafficBucket
import com.example.data.model.DataStorePolicyConfig
import com.example.data.model.HeaviestItemStat
import com.example.data.model.LivePulseEvent
import com.example.data.model.PowerTravelerStat
import com.example.data.repository.formatAdminBytes
import com.example.ui.components.TraomLiquidGlassPanel
import com.example.ui.theme.TraomBorder
import com.example.ui.theme.TraomGold
import com.example.ui.theme.TraomGoldSoft
import com.example.ui.theme.TraomInfo
import com.example.ui.theme.TraomLiquidPillFill
import com.example.ui.theme.TraomOnGold
import com.example.ui.theme.TraomSurfaceElevated
import com.example.ui.theme.TraomTextPrimary
import com.example.ui.theme.TraomTextSecondary
import com.example.ui.theme.TraomWarning
import java.text.SimpleDateFormat
import java.util.Date
import java.util.Locale

private val AdminEmerald = Color(0xFF22C55E)
private val AdminCrimson = Color(0xFFEF4444)
private val AdminSky = Color(0xFF38BDF8)

@Composable
fun AdminLiveTrafficTab(
  telemetry: AdminTelemetrySnapshot,
  policy: DataStorePolicyConfig,
  isRefreshing: Boolean,
  isSweeping: Boolean,
  autoLiveEnabled: Boolean,
  canModerate: Boolean = true,
  canManageControls: Boolean = true,
  onToggleAutoLive: () -> Unit,
  onRunSweep: () -> Unit,
  onDeleteHeavyItem: (HeaviestItemStat) -> Unit,
  onInspectTraveler: (String) -> Unit,
  onJumpToSafety: () -> Unit,
  onJumpToPolicy: () -> Unit,
  onOpenFeedback: () -> Unit,
) {
  var selectedRangeIdx by rememberSaveable { mutableIntStateOf(1) } // 0=24h, 1=7d, 2=30d
  var selectedChannelIdx by rememberSaveable { mutableIntStateOf(0) }
  val channels = listOf("All Traffic", "Trips", "Stories", "Lounge", "Reviews", "Active")

  val activeBuckets =
    when (selectedRangeIdx) {
      0 -> telemetry.hourlyTraffic24h
      2 -> telemetry.monthlyTraffic30d
      else -> telemetry.dailyTraffic
    }

  LazyColumn(
    modifier = Modifier.fillMaxWidth().testTag("admin_live_traffic_list"),
    contentPadding = PaddingValues(start = 16.dp, end = 16.dp, top = 8.dp, bottom = 32.dp),
    verticalArrangement = Arrangement.spacedBy(14.dp),
  ) {
    // 0. Zero-Miss Smart Operations Alert Strip
    val hasAlerts =
      (canModerate && telemetry.openReportsCount > 0) ||
        (canModerate && telemetry.unrepliedFeedback > 0) ||
        (canManageControls && telemetry.sweepPreview.totalCleanableItems > 0)
    if (hasAlerts) {
      item(key = "ops_alert_strip") {
        SmartOpsAlertStrip(
          telemetry = telemetry,
          canModerate = canModerate,
          canManageControls = canManageControls,
          onJumpToSafety = onJumpToSafety,
          onOpenFeedback = onOpenFeedback,
          onRunSweep = onRunSweep,
        )
      }
    }

    // 1. Live Radar Hero & KPI Matrix + Auto-Live 30s Switch
    item(key = "traffic_hero") {
      LiveTrafficHeroCard(
        telemetry = telemetry,
        isRefreshing = isRefreshing,
        autoLiveEnabled = autoLiveEnabled,
        onToggleAutoLive = onToggleAutoLive,
        onJumpToSafety = { if (canModerate) onJumpToSafety() },
      )
    }

    // 2. Multi-Range (24h / 7d / 30d) Interactive Traffic Velocity Canvas Chart + Growth % Badge
    item(key = "traffic_chart") {
      LiveTrafficTimelineCard(
        buckets = activeBuckets,
        selectedRangeIdx = selectedRangeIdx,
        onSelectRange = { selectedRangeIdx = it },
        growthDelta7dPercent = telemetry.growthDelta7dPercent,
        channels = channels,
        selectedChannelIdx = selectedChannelIdx,
        onSelectChannel = { selectedChannelIdx = it },
      )
    }

    // 3. Firebase Quota & Storage Footprint Radar + Heaviest Storage Inspector + One-Tap Cleanup Sweep
    item(key = "quota_radar") {
      StorageQuotaRadarCard(
        telemetry = telemetry,
        policy = policy,
        isSweeping = isSweeping,
        canModerate = canModerate,
        canManageControls = canManageControls,
        onRunSweep = onRunSweep,
        onDeleteHeavyItem = onDeleteHeavyItem,
        onJumpToPolicy = onJumpToPolicy,
      )
    }

    // 4. Activation Funnel & Top Power Travelers Leaderboard
    item(key = "funnel_and_power_users") {
      ActivationFunnelAndLeaderboardCard(
        funnel = telemetry.activationFunnel,
        powerTravelers = telemetry.powerTravelers,
        onInspectTraveler = onInspectTraveler,
      )
    }

    // 5. Top Trending Destinations
    item(key = "trending_destinations") {
      TrendingDestinationsCard(telemetry = telemetry)
    }

    // 6. Real-Time Live Pulse Stream
    item(key = "live_pulse") {
      LivePulseStreamCard(events = telemetry.livePulse)
    }
  }
}

@Composable
private fun SmartOpsAlertStrip(
  telemetry: AdminTelemetrySnapshot,
  canModerate: Boolean,
  canManageControls: Boolean,
  onJumpToSafety: () -> Unit,
  onOpenFeedback: () -> Unit,
  onRunSweep: () -> Unit,
) {
  Row(
    modifier =
      Modifier
        .fillMaxWidth()
        .horizontalScroll(rememberScrollState())
        .testTag("admin_ops_alert_strip"),
    horizontalArrangement = Arrangement.spacedBy(8.dp),
  ) {
    if (canModerate && telemetry.openReportsCount > 0) {
      AlertActionPill(
        icon = Icons.Rounded.WarningAmber,
        text = "${telemetry.openReportsCount} Open Reports • Review",
        accent = AdminCrimson,
        onClick = onJumpToSafety,
      )
    }
    if (canModerate && telemetry.unrepliedFeedback > 0) {
      AlertActionPill(
        icon = Icons.Rounded.Star,
        text = "${telemetry.unrepliedFeedback} Unreplied Reviews",
        accent = TraomGold,
        onClick = onOpenFeedback,
      )
    }
    if (canManageControls && telemetry.sweepPreview.totalCleanableItems > 0) {
      AlertActionPill(
        icon = Icons.Rounded.CleaningServices,
        text = "Sweep ${telemetry.sweepPreview.totalCleanableItems} Stale (${formatAdminBytes(telemetry.sweepPreview.estimatedReclaimBytes)})",
        accent = AdminSky,
        onClick = onRunSweep,
      )
    }
  }
}

@Composable
private fun AlertActionPill(
  icon: ImageVector,
  text: String,
  accent: Color,
  onClick: () -> Unit,
) {
  Surface(
    shape = RoundedCornerShape(999.dp),
    color = accent.copy(alpha = 0.16f),
    border = BorderStroke(1.dp, accent.copy(alpha = 0.55f)),
    modifier =
      Modifier
        .height(36.dp)
        .clip(RoundedCornerShape(999.dp))
        .clickable(onClick = onClick),
  ) {
    Row(
      verticalAlignment = Alignment.CenterVertically,
      horizontalArrangement = Arrangement.spacedBy(6.dp),
      modifier = Modifier.padding(horizontal = 12.dp),
    ) {
      Icon(
        imageVector = icon,
        contentDescription = text,
        tint = accent,
        modifier = Modifier.size(15.dp),
      )
      Text(
        text = text,
        style = MaterialTheme.typography.labelSmall.copy(fontWeight = FontWeight.Bold),
        color = accent,
      )
    }
  }
}

@Composable
private fun LiveTrafficHeroCard(
  telemetry: AdminTelemetrySnapshot,
  isRefreshing: Boolean,
  autoLiveEnabled: Boolean,
  onToggleAutoLive: () -> Unit,
  onJumpToSafety: () -> Unit,
) {
  val pulseTransition = rememberInfiniteTransition(label = "live_radar_pulse")
  val pulseAlpha by
    pulseTransition.animateFloat(
      initialValue = 0.35f,
      targetValue = 1f,
      animationSpec = infiniteRepeatable(tween(950), RepeatMode.Reverse),
      label = "pulse_alpha",
    )

  val syncedLabel =
    remember(telemetry.lastSyncedAtMillis) {
      if (telemetry.lastSyncedAtMillis <= 0L) {
        "Syncing..."
      } else {
        SimpleDateFormat("hh:mm:ss a", Locale.US).format(Date(telemetry.lastSyncedAtMillis))
      }
    }

  TraomLiquidGlassPanel(
    modifier = Modifier.fillMaxWidth().testTag("admin_traffic_hero_card"),
    highlightGoldRim = true,
    contentPadding = PaddingValues(18.dp),
  ) {
    Row(
      modifier = Modifier.fillMaxWidth(),
      verticalAlignment = Alignment.CenterVertically,
      horizontalArrangement = Arrangement.SpaceBetween,
    ) {
      Row(
        verticalAlignment = Alignment.CenterVertically,
        horizontalArrangement = Arrangement.spacedBy(8.dp),
      ) {
        Box(
          modifier =
            Modifier
              .size(10.dp)
              .clip(CircleShape)
              .background(
                if (autoLiveEnabled) AdminEmerald.copy(alpha = pulseAlpha)
                else TraomTextSecondary.copy(alpha = 0.5f)
              ),
        )
        Column {
          Text(
            text = if (isRefreshing) "SYNCING TELEMETRY" else "LIVE TRAFFIC RADAR",
            style =
              MaterialTheme.typography.labelSmall.copy(
                fontWeight = FontWeight.ExtraBold,
                letterSpacing = 1.3.sp,
              ),
            color = if (autoLiveEnabled) AdminEmerald else TraomTextSecondary,
          )
          Text(
            text = "Last sync $syncedLabel",
            style = MaterialTheme.typography.labelSmall.copy(fontSize = 10.sp),
            color = TraomTextSecondary,
          )
        }
      }

      // Auto-Live 30s Pill Toggle
      Surface(
        shape = RoundedCornerShape(999.dp),
        color = if (autoLiveEnabled) AdminEmerald.copy(alpha = 0.16f) else TraomLiquidPillFill,
        border = BorderStroke(1.dp, if (autoLiveEnabled) AdminEmerald.copy(alpha = 0.55f) else TraomBorder),
        modifier =
          Modifier
            .height(32.dp)
            .clip(RoundedCornerShape(999.dp))
            .clickable(onClick = onToggleAutoLive)
            .testTag("admin_auto_live_toggle"),
      ) {
        Box(
          contentAlignment = Alignment.Center,
          modifier = Modifier.padding(horizontal = 10.dp),
        ) {
          Text(
            text = if (autoLiveEnabled) "AUTO 30s • ON" else "AUTO 30s • OFF",
            style = MaterialTheme.typography.labelSmall.copy(fontWeight = FontWeight.ExtraBold, fontSize = 10.sp),
            color = if (autoLiveEnabled) AdminEmerald else TraomTextSecondary,
          )
        }
      }
    }

    Spacer(modifier = Modifier.height(14.dp))

    // Primary 2x2 KPI Grid
    Row(
      modifier = Modifier.fillMaxWidth(),
      horizontalArrangement = Arrangement.spacedBy(10.dp),
    ) {
      AdminKpiTile(
        modifier = Modifier.weight(1f),
        label = "Online Now",
        value = telemetry.onlineNowCount.toString(),
        subtitle = "of ${telemetry.totalTravelers} travelers",
        accent = AdminEmerald,
        icon = Icons.Rounded.Public,
      )
      AdminKpiTile(
        modifier = Modifier.weight(1f),
        label = "Active 24h",
        value = telemetry.active24hCount.toString(),
        subtitle = "7d WAU: ${telemetry.active7dCount}",
        accent = TraomGold,
        icon = Icons.Rounded.Timeline,
      )
    }

    Spacer(modifier = Modifier.height(10.dp))

    Row(
      modifier = Modifier.fillMaxWidth(),
      horizontalArrangement = Arrangement.spacedBy(10.dp),
    ) {
      AdminKpiTile(
        modifier = Modifier.weight(1f),
        label = "DAU / WAU",
        value = "${telemetry.stickinessPercent}%",
        subtitle = "Retention stickiness",
        accent = AdminSky,
        icon = Icons.Rounded.Insights,
      )
      AdminKpiTile(
        modifier = Modifier.weight(1f),
        label = "Open Reports",
        value = telemetry.openReportsCount.toString(),
        subtitle = if (telemetry.openReportsCount > 0) "Tap to moderate" else "All clear",
        accent = if (telemetry.openReportsCount > 0) AdminCrimson else AdminEmerald,
        icon = Icons.Rounded.Shield,
        onClick = onJumpToSafety,
      )
    }

    Spacer(modifier = Modifier.height(14.dp))

    // Secondary Live Content Counters Strip
    Row(
      modifier =
        Modifier
          .fillMaxWidth()
          .clip(RoundedCornerShape(14.dp))
          .background(TraomLiquidPillFill)
          .border(1.dp, TraomBorder, RoundedCornerShape(14.dp))
          .padding(horizontal = 12.dp, vertical = 10.dp),
      horizontalArrangement = Arrangement.SpaceBetween,
      verticalAlignment = Alignment.CenterVertically,
    ) {
      MiniStatColumn(
        value = "${telemetry.activeTripsCount}/${telemetry.totalTrips}",
        label = "Active Trips",
      )
      MiniStatColumn(
        value = "${telemetry.activeStoriesCount}",
        label = "Live Stories",
      )
      MiniStatColumn(
        value = "${telemetry.activePostsCount}",
        label = "Lounge Live",
      )
      MiniStatColumn(
        value =
          if (telemetry.totalFeedback > 0) {
            String.format(Locale.US, "%.1f★", telemetry.averageRating)
          } else {
            "—"
          },
        label = "${telemetry.totalFeedback} Reviews",
      )
    }
  }
}

@Composable
private fun AdminKpiTile(
  label: String,
  value: String,
  subtitle: String,
  accent: Color,
  icon: ImageVector,
  modifier: Modifier = Modifier,
  onClick: (() -> Unit)? = null,
) {
  Column(
    modifier =
      modifier
        .clip(RoundedCornerShape(16.dp))
        .background(TraomSurfaceElevated.copy(alpha = 0.72f))
        .border(1.dp, accent.copy(alpha = 0.28f), RoundedCornerShape(16.dp))
        .let { if (onClick != null) it.clickable(onClick = onClick) else it }
        .padding(12.dp),
    verticalArrangement = Arrangement.spacedBy(4.dp),
  ) {
    Row(
      modifier = Modifier.fillMaxWidth(),
      verticalAlignment = Alignment.CenterVertically,
      horizontalArrangement = Arrangement.SpaceBetween,
    ) {
      Text(
        text = label,
        style = MaterialTheme.typography.labelSmall.copy(fontWeight = FontWeight.SemiBold),
        color = TraomTextSecondary,
        maxLines = 1,
        overflow = TextOverflow.Ellipsis,
      )
      Icon(
        imageVector = icon,
        contentDescription = label,
        tint = accent,
        modifier = Modifier.size(16.dp),
      )
    }
    Text(
      text = value,
      style = MaterialTheme.typography.headlineSmall.copy(fontWeight = FontWeight.ExtraBold),
      color = TraomTextPrimary,
    )
    Text(
      text = subtitle,
      style = MaterialTheme.typography.labelSmall.copy(fontSize = 11.sp),
      color = accent.copy(alpha = 0.9f),
      maxLines = 1,
      overflow = TextOverflow.Ellipsis,
    )
  }
}

@Composable
private fun MiniStatColumn(value: String, label: String) {
  Column(horizontalAlignment = Alignment.CenterHorizontally) {
    Text(
      text = value,
      style = MaterialTheme.typography.titleSmall.copy(fontWeight = FontWeight.Bold),
      color = TraomGold,
    )
    Text(
      text = label,
      style = MaterialTheme.typography.labelSmall.copy(fontSize = 10.sp),
      color = TraomTextSecondary,
    )
  }
}

@Composable
private fun LiveTrafficTimelineCard(
  buckets: List<DailyTrafficBucket>,
  selectedRangeIdx: Int,
  onSelectRange: (Int) -> Unit,
  growthDelta7dPercent: Int?,
  channels: List<String>,
  selectedChannelIdx: Int,
  onSelectChannel: (Int) -> Unit,
) {
  val values =
    remember(buckets, selectedChannelIdx) {
      buckets.map { b ->
        when (selectedChannelIdx) {
          1 -> b.tripsCount
          2 -> b.storiesCount
          3 -> b.postsCount
          4 -> b.reviewsCount
          5 -> b.activeTravelersCount
          else -> b.totalEvents
        }
      }
    }
  val totalWindow = values.sum()
  val peakValue = values.maxOrNull() ?: 0

  TraomLiquidGlassPanel(
    modifier = Modifier.fillMaxWidth().testTag("admin_traffic_chart_card"),
    contentPadding = PaddingValues(18.dp),
  ) {
    Row(
      modifier = Modifier.fillMaxWidth(),
      horizontalArrangement = Arrangement.SpaceBetween,
      verticalAlignment = Alignment.CenterVertically,
    ) {
      Column(modifier = Modifier.weight(1f)) {
        Text(
          text = "Traffic Velocity",
          style = MaterialTheme.typography.titleMedium.copy(fontWeight = FontWeight.Bold),
          color = TraomTextPrimary,
        )
        Text(
          text = "$totalWindow live events in window",
          style = MaterialTheme.typography.bodySmall,
          color = TraomTextSecondary,
        )
      }
      if (growthDelta7dPercent != null) {
        val isPositive = growthDelta7dPercent >= 0
        val deltaColor = if (isPositive) AdminEmerald else AdminCrimson
        val sign = if (isPositive) "+" else ""
        Surface(
          shape = RoundedCornerShape(999.dp),
          color = deltaColor.copy(alpha = 0.16f),
          border = BorderStroke(1.dp, deltaColor.copy(alpha = 0.5f)),
        ) {
          Row(
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.spacedBy(4.dp),
            modifier = Modifier.padding(horizontal = 9.dp, vertical = 4.dp),
          ) {
            Icon(
              imageVector = Icons.Rounded.TrendingUp,
              contentDescription = "Weekly Growth",
              tint = deltaColor,
              modifier = Modifier.size(13.dp),
            )
            Text(
              text = "${sign}${growthDelta7dPercent}% vs prev 7d",
              style = MaterialTheme.typography.labelSmall.copy(fontWeight = FontWeight.Bold, fontSize = 10.sp),
              color = deltaColor,
            )
          }
        }
      }
    }

    Spacer(modifier = Modifier.height(10.dp))

    // Time-Range Segmented Switcher (24h / 7d / 30d)
    Row(
      modifier =
        Modifier
          .fillMaxWidth()
          .clip(RoundedCornerShape(12.dp))
          .background(TraomLiquidPillFill)
          .border(1.dp, TraomBorder, RoundedCornerShape(12.dp))
          .padding(3.dp),
      horizontalArrangement = Arrangement.spacedBy(4.dp),
    ) {
      listOf("24h Hourly", "7 Days", "30 Days").forEachIndexed { idx, label ->
        val selected = idx == selectedRangeIdx
        Surface(
          shape = RoundedCornerShape(9.dp),
          color = if (selected) TraomGold else Color.Transparent,
          modifier =
            Modifier
              .weight(1f)
              .height(32.dp)
              .clip(RoundedCornerShape(9.dp))
              .clickable { onSelectRange(idx) }
              .testTag("traffic_range_chip_$idx"),
        ) {
          Box(contentAlignment = Alignment.Center) {
            Text(
              text = label,
              style = MaterialTheme.typography.labelSmall.copy(fontWeight = FontWeight.Bold),
              color = if (selected) TraomOnGold else TraomTextSecondary,
            )
          }
        }
      }
    }

    Spacer(modifier = Modifier.height(10.dp))

    // Interactive Metric Filter Chips
    Row(
      modifier = Modifier.fillMaxWidth().horizontalScroll(rememberScrollState()),
      horizontalArrangement = Arrangement.spacedBy(8.dp),
    ) {
      channels.forEachIndexed { idx, label ->
        val selected = idx == selectedChannelIdx
        Surface(
          shape = RoundedCornerShape(999.dp),
          color = if (selected) TraomGoldSoft else TraomLiquidPillFill,
          border = BorderStroke(1.dp, if (selected) TraomGold else TraomBorder),
          modifier =
            Modifier
              .height(32.dp)
              .clip(RoundedCornerShape(999.dp))
              .clickable { onSelectChannel(idx) }
              .testTag("traffic_channel_chip_$idx"),
        ) {
          Box(
            contentAlignment = Alignment.Center,
            modifier = Modifier.padding(horizontal = 12.dp),
          ) {
            Text(
              text = label,
              style = MaterialTheme.typography.labelSmall.copy(fontWeight = FontWeight.Bold),
              color = if (selected) TraomGold else TraomTextSecondary,
            )
          }
        }
      }
    }

    Spacer(modifier = Modifier.height(16.dp))

    if (buckets.isEmpty()) {
      Box(
        modifier = Modifier.fillMaxWidth().height(130.dp),
        contentAlignment = Alignment.Center,
      ) {
        Text(
          text = "Loading traffic telemetry...",
          style = MaterialTheme.typography.bodySmall,
          color = TraomTextSecondary,
        )
      }
    } else {
      val maxVal = peakValue.coerceAtLeast(1).toFloat()
      Canvas(
        modifier = Modifier.fillMaxWidth().height(144.dp).padding(horizontal = 6.dp),
      ) {
        val w = size.width
        val h = size.height
        val topPad = 14.dp.toPx()
        val bottomPad = 12.dp.toPx()
        val usableH = (h - topPad - bottomPad).coerceAtLeast(1f)

        for (step in 0..3) {
          val y = topPad + usableH * (step / 3f)
          drawLine(
            color = TraomBorder.copy(alpha = 0.55f),
            start = Offset(0f, y),
            end = Offset(w, y),
            strokeWidth = 1.dp.toPx(),
          )
        }

        val count = values.size.coerceAtLeast(2)
        val stepX = w / (count - 1).coerceAtLeast(1)
        val points =
          values.mapIndexed { i, v ->
            val x = i * stepX
            val normalized = (v / maxVal).coerceIn(0f, 1f)
            val y = topPad + usableH * (1f - normalized)
            Offset(x, y)
          }

        val areaPath =
          Path().apply {
            moveTo(points.first().x, topPad + usableH)
            lineTo(points.first().x, points.first().y)
            for (i in 1 until points.size) {
              val prev = points[i - 1]
              val curr = points[i]
              val midX = (prev.x + curr.x) / 2f
              cubicTo(midX, prev.y, midX, curr.y, curr.x, curr.y)
            }
            lineTo(points.last().x, topPad + usableH)
            close()
          }
        drawPath(
          path = areaPath,
          brush =
            Brush.verticalGradient(
              colors = listOf(TraomGold.copy(alpha = 0.34f), TraomGold.copy(alpha = 0.02f)),
              startY = topPad,
              endY = topPad + usableH,
            ),
        )

        val linePath =
          Path().apply {
            moveTo(points.first().x, points.first().y)
            for (i in 1 until points.size) {
              val prev = points[i - 1]
              val curr = points[i]
              val midX = (prev.x + curr.x) / 2f
              cubicTo(midX, prev.y, midX, curr.y, curr.x, curr.y)
            }
          }
        drawPath(
          path = linePath,
          color = TraomGold,
          style = Stroke(width = 2.6.dp.toPx(), cap = StrokeCap.Round),
        )

        points.forEachIndexed { idx, pt ->
          val isLatest = idx == points.lastIndex
          drawCircle(
            color = TraomGold.copy(alpha = if (isLatest) 0.32f else 0.18f),
            radius = if (isLatest) 9.dp.toPx() else 6.dp.toPx(),
            center = pt,
          )
          drawCircle(
            color = if (isLatest) TraomTextPrimary else TraomGold,
            radius = if (isLatest) 4.dp.toPx() else 3.dp.toPx(),
            center = pt,
          )
        }
      }

      Spacer(modifier = Modifier.height(6.dp))

      Row(
        modifier = Modifier.fillMaxWidth(),
        horizontalArrangement = Arrangement.SpaceBetween,
      ) {
        buckets.forEachIndexed { idx, bucket ->
          Column(horizontalAlignment = Alignment.CenterHorizontally) {
            Text(
              text = values.getOrElse(idx) { 0 }.toString(),
              style = MaterialTheme.typography.labelSmall.copy(fontWeight = FontWeight.Bold, fontSize = 11.sp),
              color = if (idx == buckets.lastIndex) TraomGold else TraomTextPrimary,
            )
            Text(
              text = bucket.dayLabel,
              style = MaterialTheme.typography.labelSmall.copy(fontSize = 10.sp),
              color = TraomTextSecondary,
            )
          }
        }
      }
    }
  }
}

@Composable
private fun StorageQuotaRadarCard(
  telemetry: AdminTelemetrySnapshot,
  policy: DataStorePolicyConfig,
  isSweeping: Boolean,
  canModerate: Boolean,
  canManageControls: Boolean,
  onRunSweep: () -> Unit,
  onDeleteHeavyItem: (HeaviestItemStat) -> Unit,
  onJumpToPolicy: () -> Unit,
) {
  val thresholdBytes = (policy.storageWarningThresholdMb.coerceAtLeast(50).toLong()) * 1024L * 1024L
  val ratio = (telemetry.totalEstimatedBytes.toFloat() / thresholdBytes.toFloat()).coerceIn(0f, 1f)
  val animatedRatio by animateFloatAsState(targetValue = ratio, label = "quota_ratio")
  val healthStatus =
    when {
      ratio >= 0.85f -> Triple("HIGH LOAD", AdminCrimson, "Near alert threshold — run cleanup")
      ratio >= 0.55f -> Triple("WATCH", TraomWarning, "Moderate storage consumption")
      else -> Triple("HEALTHY", AdminEmerald, "Well inside your Data Store Policy cap")
    }

  TraomLiquidGlassPanel(
    modifier = Modifier.fillMaxWidth().testTag("admin_storage_quota_card"),
    contentPadding = PaddingValues(18.dp),
  ) {
    Row(
      modifier = Modifier.fillMaxWidth(),
      verticalAlignment = Alignment.CenterVertically,
      horizontalArrangement = Arrangement.SpaceBetween,
    ) {
      Row(
        verticalAlignment = Alignment.CenterVertically,
        horizontalArrangement = Arrangement.spacedBy(8.dp),
      ) {
        Icon(
          imageVector = Icons.Rounded.CloudQueue,
          contentDescription = "Storage Quota Radar",
          tint = TraomGold,
          modifier = Modifier.size(20.dp),
        )
        Column {
          Text(
            text = "Storage & Quota Radar",
            style = MaterialTheme.typography.titleMedium.copy(fontWeight = FontWeight.Bold),
            color = TraomTextPrimary,
          )
          Text(
            text = healthStatus.third,
            style = MaterialTheme.typography.bodySmall,
            color = TraomTextSecondary,
          )
        }
      }
      Surface(
        shape = RoundedCornerShape(999.dp),
        color = healthStatus.second.copy(alpha = 0.18f),
        border = BorderStroke(1.dp, healthStatus.second.copy(alpha = 0.55f)),
      ) {
        Text(
          text = healthStatus.first,
          style = MaterialTheme.typography.labelSmall.copy(fontWeight = FontWeight.ExtraBold, fontSize = 10.sp),
          color = healthStatus.second,
          modifier = Modifier.padding(horizontal = 9.dp, vertical = 4.dp),
        )
      }
    }

    Spacer(modifier = Modifier.height(14.dp))

    Row(
      modifier = Modifier.fillMaxWidth(),
      horizontalArrangement = Arrangement.SpaceBetween,
      verticalAlignment = Alignment.Bottom,
    ) {
      Text(
        text = formatAdminBytes(telemetry.totalEstimatedBytes),
        style = MaterialTheme.typography.headlineSmall.copy(fontWeight = FontWeight.ExtraBold),
        color = TraomGold,
      )
      Text(
        text =
          if (canManageControls) {
            "Alert Cap: ${policy.storageWarningThresholdMb} MB • Edit Policy"
          } else {
            "Alert Cap: ${policy.storageWarningThresholdMb} MB"
          },
        style = MaterialTheme.typography.labelSmall.copy(fontWeight = FontWeight.SemiBold),
        color = TraomInfo,
        modifier =
          Modifier
            .let { if (canManageControls) it.clickable(onClick = onJumpToPolicy) else it }
            .padding(vertical = 4.dp),
      )
    }

    Spacer(modifier = Modifier.height(6.dp))

    Box(
      modifier =
        Modifier
          .fillMaxWidth()
          .height(9.dp)
          .clip(RoundedCornerShape(999.dp))
          .background(TraomSurfaceElevated),
    ) {
      Box(
        modifier =
          Modifier
            .fillMaxWidth(animatedRatio.coerceAtLeast(0.03f))
            .height(9.dp)
            .clip(RoundedCornerShape(999.dp))
            .background(
              Brush.horizontalGradient(
                listOf(healthStatus.second.copy(alpha = 0.7f), healthStatus.second)
              )
            ),
      )
    }

    Spacer(modifier = Modifier.height(14.dp))

    // Per-Collection Footprint Breakdown
    val maxCollectionBytes =
      (telemetry.footprints.maxOfOrNull { it.estimatedBytes } ?: 1L).coerceAtLeast(1L)
    Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
      telemetry.footprints.forEach { fp ->
        val frac = (fp.estimatedBytes.toFloat() / maxCollectionBytes.toFloat()).coerceIn(0.04f, 1f)
        Column(verticalArrangement = Arrangement.spacedBy(3.dp)) {
          Row(
            modifier = Modifier.fillMaxWidth(),
            horizontalArrangement = Arrangement.SpaceBetween,
          ) {
            Text(
              text = "${fp.label} (${fp.docCount} docs)",
              style = MaterialTheme.typography.labelMedium,
              color = TraomTextPrimary,
            )
            Text(
              text = formatAdminBytes(fp.estimatedBytes),
              style = MaterialTheme.typography.labelMedium.copy(fontWeight = FontWeight.Bold),
              color = TraomGold,
            )
          }
          Box(
            modifier =
              Modifier
                .fillMaxWidth()
                .height(5.dp)
                .clip(RoundedCornerShape(999.dp))
                .background(TraomSurfaceElevated),
          ) {
            Box(
              modifier =
                Modifier
                  .fillMaxWidth(frac)
                  .height(5.dp)
                  .clip(RoundedCornerShape(999.dp))
                  .background(TraomGold.copy(alpha = 0.78f)),
            )
          }
        }
      }
    }

    // Heaviest Storage Inspector (Top 5 Largest Items)
    if (telemetry.heaviestItems.isNotEmpty()) {
      Spacer(modifier = Modifier.height(14.dp))
      Text(
        text = "HEAVIEST STORAGE ITEMS (TOP ${telemetry.heaviestItems.size})",
        style = MaterialTheme.typography.labelSmall.copy(fontWeight = FontWeight.ExtraBold, letterSpacing = 1.sp),
        color = TraomGold,
      )
      Spacer(modifier = Modifier.height(8.dp))
      Column(verticalArrangement = Arrangement.spacedBy(7.dp)) {
        telemetry.heaviestItems.forEach { item ->
          Row(
            modifier =
              Modifier
                .fillMaxWidth()
                .clip(RoundedCornerShape(12.dp))
                .background(TraomSurfaceElevated.copy(alpha = 0.65f))
                .border(1.dp, TraomBorder.copy(alpha = 0.75f), RoundedCornerShape(12.dp))
                .padding(horizontal = 11.dp, vertical = 8.dp),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.spacedBy(8.dp),
          ) {
            Column(modifier = Modifier.weight(1f)) {
              Text(
                text = item.label,
                style = MaterialTheme.typography.bodySmall.copy(fontWeight = FontWeight.Bold),
                color = TraomTextPrimary,
                maxLines = 1,
                overflow = TextOverflow.Ellipsis,
              )
              Text(
                text = "${item.subtitle} • ${formatAdminBytes(item.estimatedBytes)}",
                style = MaterialTheme.typography.labelSmall,
                color = TraomTextSecondary,
                maxLines = 1,
                overflow = TextOverflow.Ellipsis,
              )
            }
            if (item.canDelete && canModerate) {
              IconButton(
                onClick = { onDeleteHeavyItem(item) },
                modifier =
                  Modifier
                    .size(36.dp)
                    .clip(CircleShape)
                    .background(AdminCrimson.copy(alpha = 0.14f))
                    .testTag("admin_delete_heavy_${item.id}"),
              ) {
                Icon(
                  imageVector = Icons.Rounded.DeleteOutline,
                  contentDescription = "Delete Heavy Item",
                  tint = AdminCrimson,
                  modifier = Modifier.size(17.dp),
                )
              }
            } else {
              Text(
                text = formatAdminBytes(item.estimatedBytes),
                style = MaterialTheme.typography.labelSmall.copy(fontWeight = FontWeight.Bold),
                color = TraomGold,
              )
            }
          }
        }
      }
    }

    Spacer(modifier = Modifier.height(14.dp))

    // One-Tap Smart Database Sweep Box
    val sweep = telemetry.sweepPreview
    Column(
      modifier =
        Modifier
          .fillMaxWidth()
          .clip(RoundedCornerShape(16.dp))
          .background(TraomSurfaceElevated.copy(alpha = 0.85f))
          .border(1.dp, TraomGold.copy(alpha = 0.30f), RoundedCornerShape(16.dp))
          .padding(14.dp),
      verticalArrangement = Arrangement.spacedBy(8.dp),
    ) {
      Row(
        verticalAlignment = Alignment.CenterVertically,
        horizontalArrangement = Arrangement.spacedBy(8.dp),
      ) {
        Icon(
          imageVector = Icons.Rounded.CleaningServices,
          contentDescription = "Smart Cleanup Sweep",
          tint = TraomGold,
          modifier = Modifier.size(18.dp),
        )
        Text(
          text = "Smart Expired Data Sweep",
          style = MaterialTheme.typography.titleSmall.copy(fontWeight = FontWeight.Bold),
          color = TraomTextPrimary,
        )
      }
      Text(
        text =
          if (sweep.totalCleanableItems > 0) {
            "${sweep.expiredStoriesCount} expired stories • ${sweep.expiredPostsCount} expired lounge posts • " +
              "${sweep.resolvedReportsCount} resolved reports (~${formatAdminBytes(sweep.estimatedReclaimBytes)} reclaimable)"
          } else {
            "Database is clean! Zero expired stories, stale lounge posts, or resolved reports pending cleanup."
          },
        style = MaterialTheme.typography.bodySmall,
        color = TraomTextSecondary,
      )
      if (canManageControls) {
        Button(
          onClick = onRunSweep,
          enabled = !isSweeping && sweep.totalCleanableItems > 0,
          modifier = Modifier.fillMaxWidth().height(48.dp).testTag("admin_run_sweep_button"),
          shape = RoundedCornerShape(14.dp),
          colors =
            ButtonDefaults.buttonColors(
              containerColor = TraomGold,
              contentColor = TraomOnGold,
              disabledContainerColor = TraomBorder.copy(alpha = 0.6f),
              disabledContentColor = TraomTextSecondary,
            ),
        ) {
          if (isSweeping) {
            CircularProgressIndicator(
              modifier = Modifier.size(18.dp),
              color = TraomOnGold,
              strokeWidth = 2.dp,
            )
            Spacer(modifier = Modifier.width(8.dp))
            Text("Sweeping Database...", fontWeight = FontWeight.Bold)
          } else {
            Icon(
              imageVector = Icons.Rounded.CleaningServices,
              contentDescription = null,
              modifier = Modifier.size(18.dp),
            )
            Spacer(modifier = Modifier.width(8.dp))
            Text(
              text =
                if (sweep.totalCleanableItems > 0) {
                  "Sweep ${sweep.totalCleanableItems} Stale Items Now"
                } else {
                  "Database Spotless"
                },
              fontWeight = FontWeight.Bold,
            )
          }
        }
      }
    }
  }
}

@Composable
private fun ActivationFunnelAndLeaderboardCard(
  funnel: ActivationFunnelStats,
  powerTravelers: List<PowerTravelerStat>,
  onInspectTraveler: (String) -> Unit,
) {
  val total = funnel.totalTravelers.coerceAtLeast(1)

  TraomLiquidGlassPanel(
    modifier = Modifier.fillMaxWidth().testTag("admin_funnel_leaderboard_card"),
    contentPadding = PaddingValues(18.dp),
  ) {
    // Part A: Activation Funnel
    Row(
      verticalAlignment = Alignment.CenterVertically,
      horizontalArrangement = Arrangement.spacedBy(8.dp),
    ) {
      Icon(
        imageVector = Icons.Rounded.FilterList,
        contentDescription = "Activation Funnel",
        tint = TraomGold,
        modifier = Modifier.size(20.dp),
      )
      Column {
        Text(
          text = "Traveler Activation Funnel",
          style = MaterialTheme.typography.titleMedium.copy(fontWeight = FontWeight.Bold),
          color = TraomTextPrimary,
        )
        Text(
          text = "Conversion from signup to trips, stories & reviews",
          style = MaterialTheme.typography.bodySmall,
          color = TraomTextSecondary,
        )
      }
    }

    Spacer(modifier = Modifier.height(12.dp))

    val steps =
      listOf(
        Triple("Total Registered Travelers", funnel.totalTravelers, 1f),
        Triple("Joined or Created a Trip", funnel.travelersWithTrips, funnel.travelersWithTrips.toFloat() / total),
        Triple("Shared a Travel Story", funnel.travelersWithStories, funnel.travelersWithStories.toFloat() / total),
        Triple("Submitted a Public Review", funnel.travelersWithReviews, funnel.travelersWithReviews.toFloat() / total),
      )

    Column(verticalArrangement = Arrangement.spacedBy(9.dp)) {
      steps.forEach { (label, count, frac) ->
        val pct = (frac * 100f).toInt().coerceIn(0, 100)
        Column(verticalArrangement = Arrangement.spacedBy(3.dp)) {
          Row(
            modifier = Modifier.fillMaxWidth(),
            horizontalArrangement = Arrangement.SpaceBetween,
          ) {
            Text(
              text = label,
              style = MaterialTheme.typography.labelMedium,
              color = TraomTextPrimary,
            )
            Text(
              text = "$count ($pct%)",
              style = MaterialTheme.typography.labelMedium.copy(fontWeight = FontWeight.Bold),
              color = TraomGold,
            )
          }
          Box(
            modifier =
              Modifier
                .fillMaxWidth()
                .height(6.dp)
                .clip(RoundedCornerShape(999.dp))
                .background(TraomSurfaceElevated),
          ) {
            Box(
              modifier =
                Modifier
                  .fillMaxWidth(frac.coerceIn(0.03f, 1f))
                  .height(6.dp)
                  .clip(RoundedCornerShape(999.dp))
                  .background(
                    Brush.horizontalGradient(listOf(TraomGold.copy(alpha = 0.55f), TraomGold))
                  ),
            )
          }
        }
      }
    }

    // Part B: Power Travelers Leaderboard
    if (powerTravelers.isNotEmpty()) {
      Spacer(modifier = Modifier.height(16.dp))
      Row(
        verticalAlignment = Alignment.CenterVertically,
        horizontalArrangement = Arrangement.spacedBy(8.dp),
      ) {
        Icon(
          imageVector = Icons.Rounded.EmojiEvents,
          contentDescription = "Power Travelers",
          tint = TraomGold,
          modifier = Modifier.size(19.dp),
        )
        Text(
          text = "Top Power Travelers (Tap to Inspect)",
          style = MaterialTheme.typography.titleSmall.copy(fontWeight = FontWeight.Bold),
          color = TraomTextPrimary,
        )
      }
      Spacer(modifier = Modifier.height(10.dp))
      Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
        powerTravelers.forEachIndexed { idx, user ->
          Row(
            modifier =
              Modifier
                .fillMaxWidth()
                .clip(RoundedCornerShape(14.dp))
                .background(TraomSurfaceElevated.copy(alpha = 0.65f))
                .border(
                  1.dp,
                  if (idx == 0) TraomGold.copy(alpha = 0.5f) else TraomBorder.copy(alpha = 0.7f),
                  RoundedCornerShape(14.dp),
                )
                .clickable { onInspectTraveler(user.uid) }
                .padding(10.dp),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.spacedBy(10.dp),
          ) {
            Box(
              modifier =
                Modifier
                  .size(32.dp)
                  .clip(CircleShape)
                  .background(if (idx == 0) TraomGold else TraomGoldSoft),
              contentAlignment = Alignment.Center,
            ) {
              Text(
                text = "#${idx + 1}",
                style = MaterialTheme.typography.labelSmall.copy(fontWeight = FontWeight.ExtraBold),
                color = if (idx == 0) TraomOnGold else TraomGold,
              )
            }
            Column(modifier = Modifier.weight(1f)) {
              Text(
                text = user.name,
                style = MaterialTheme.typography.bodySmall.copy(fontWeight = FontWeight.Bold),
                color = TraomTextPrimary,
                maxLines = 1,
                overflow = TextOverflow.Ellipsis,
              )
              Text(
                text = "${user.tripsCount} trips • ${user.storiesCount} stories • ${user.postsCount} lounge",
                style = MaterialTheme.typography.labelSmall,
                color = TraomTextSecondary,
              )
            }
            Surface(
              shape = RoundedCornerShape(999.dp),
              color = TraomGoldSoft,
            ) {
              Text(
                text = "${user.activityScore} pts",
                style = MaterialTheme.typography.labelSmall.copy(fontWeight = FontWeight.Bold, fontSize = 10.sp),
                color = TraomGold,
                modifier = Modifier.padding(horizontal = 8.dp, vertical = 4.dp),
              )
            }
          }
        }
      }
    }
  }
}

@Composable
private fun TrendingDestinationsCard(telemetry: AdminTelemetrySnapshot) {
  TraomLiquidGlassPanel(
    modifier = Modifier.fillMaxWidth().testTag("admin_trending_destinations_card"),
    contentPadding = PaddingValues(18.dp),
  ) {
    Row(
      verticalAlignment = Alignment.CenterVertically,
      horizontalArrangement = Arrangement.spacedBy(8.dp),
    ) {
      Icon(
        imageVector = Icons.Rounded.Explore,
        contentDescription = "Trending Destinations",
        tint = TraomGold,
        modifier = Modifier.size(20.dp),
      )
      Column {
        Text(
          text = "Top Trending Destinations",
          style = MaterialTheme.typography.titleMedium.copy(fontWeight = FontWeight.Bold),
          color = TraomTextPrimary,
        )
        Text(
          text = "Most planned places across all TRAOM group trips",
          style = MaterialTheme.typography.bodySmall,
          color = TraomTextSecondary,
        )
      }
    }

    Spacer(modifier = Modifier.height(12.dp))

    if (telemetry.trendingDestinations.isEmpty()) {
      Text(
        text = "Destinations will automatically rank here as travelers create group trips.",
        style = MaterialTheme.typography.bodySmall,
        color = TraomTextSecondary,
      )
    } else {
      val maxTrips = telemetry.trendingDestinations.maxOf { it.tripsCount }.coerceAtLeast(1)
      Column(verticalArrangement = Arrangement.spacedBy(10.dp)) {
        telemetry.trendingDestinations.forEachIndexed { idx, stat ->
          val frac = (stat.tripsCount.toFloat() / maxTrips.toFloat()).coerceIn(0.08f, 1f)
          Column(verticalArrangement = Arrangement.spacedBy(4.dp)) {
            Row(
              modifier = Modifier.fillMaxWidth(),
              horizontalArrangement = Arrangement.SpaceBetween,
              verticalAlignment = Alignment.CenterVertically,
            ) {
              Text(
                text = "#${idx + 1}  ${stat.destination}",
                style = MaterialTheme.typography.bodyMedium.copy(fontWeight = FontWeight.SemiBold),
                color = TraomTextPrimary,
                maxLines = 1,
                overflow = TextOverflow.Ellipsis,
                modifier = Modifier.weight(1f),
              )
              Text(
                text = "${stat.tripsCount} trips • ${stat.totalMembers} crew",
                style = MaterialTheme.typography.labelSmall.copy(fontWeight = FontWeight.Bold),
                color = TraomGold,
              )
            }
            Box(
              modifier =
                Modifier
                  .fillMaxWidth()
                  .height(6.dp)
                  .clip(RoundedCornerShape(999.dp))
                  .background(TraomSurfaceElevated),
            ) {
              Box(
                modifier =
                  Modifier
                    .fillMaxWidth(frac)
                    .height(6.dp)
                    .clip(RoundedCornerShape(999.dp))
                    .background(
                      Brush.horizontalGradient(listOf(TraomGold.copy(alpha = 0.55f), TraomGold))
                    ),
              )
            }
          }
        }
      }
    }
  }
}

@Composable
private fun LivePulseStreamCard(events: List<LivePulseEvent>) {
  TraomLiquidGlassPanel(
    modifier = Modifier.fillMaxWidth().testTag("admin_live_pulse_card"),
    contentPadding = PaddingValues(18.dp),
  ) {
    Row(
      verticalAlignment = Alignment.CenterVertically,
      horizontalArrangement = Arrangement.spacedBy(8.dp),
    ) {
      Icon(
        imageVector = Icons.Rounded.AutoAwesome,
        contentDescription = "Live Pulse Feed",
        tint = TraomGold,
        modifier = Modifier.size(20.dp),
      )
      Column {
        Text(
          text = "Real-Time Activity Pulse",
          style = MaterialTheme.typography.titleMedium.copy(fontWeight = FontWeight.Bold),
          color = TraomTextPrimary,
        )
        Text(
          text = "Latest live trips, stories, lounge posts, reviews & alerts",
          style = MaterialTheme.typography.bodySmall,
          color = TraomTextSecondary,
        )
      }
    }

    Spacer(modifier = Modifier.height(12.dp))

    if (events.isEmpty()) {
      Text(
        text = "No recent activity events yet.",
        style = MaterialTheme.typography.bodySmall,
        color = TraomTextSecondary,
      )
    } else {
      Column(verticalArrangement = Arrangement.spacedBy(10.dp)) {
        events.take(12).forEach { event ->
          val (icon, tint) =
            when (event.category) {
              "TRIP" -> Icons.Rounded.Explore to TraomGold
              "STORY" -> Icons.Rounded.AutoAwesome to AdminSky
              "LOUNGE" -> Icons.Rounded.Forum to TraomInfo
              "REVIEW" -> Icons.Rounded.Star to AdminEmerald
              "SAFETY" -> Icons.Rounded.WarningAmber to AdminCrimson
              else -> Icons.Rounded.Groups to TraomTextSecondary
            }
          Row(
            modifier =
              Modifier
                .fillMaxWidth()
                .clip(RoundedCornerShape(14.dp))
                .background(TraomSurfaceElevated.copy(alpha = 0.65f))
                .border(1.dp, TraomBorder.copy(alpha = 0.7f), RoundedCornerShape(14.dp))
                .padding(11.dp),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.spacedBy(10.dp),
          ) {
            Box(
              modifier =
                Modifier
                  .size(34.dp)
                  .clip(CircleShape)
                  .background(tint.copy(alpha = 0.16f)),
              contentAlignment = Alignment.Center,
            ) {
              Icon(
                imageVector = icon,
                contentDescription = event.category,
                tint = tint,
                modifier = Modifier.size(17.dp),
              )
            }
            Column(modifier = Modifier.weight(1f)) {
              Text(
                text = event.title,
                style = MaterialTheme.typography.bodySmall.copy(fontWeight = FontWeight.Bold),
                color = TraomTextPrimary,
                maxLines = 1,
                overflow = TextOverflow.Ellipsis,
              )
              if (event.subtitle.isNotBlank()) {
                Text(
                  text = event.subtitle,
                  style = MaterialTheme.typography.labelSmall,
                  color = TraomTextSecondary,
                  maxLines = 1,
                  overflow = TextOverflow.Ellipsis,
                )
              }
            }
            Text(
              text = formatRelativeAdminTime(event.timestampMillis),
              style = MaterialTheme.typography.labelSmall.copy(fontSize = 10.sp),
              color = TraomTextSecondary,
            )
          }
        }
      }
    }
  }
}

internal fun formatRelativeAdminTime(timestampMillis: Long): String {
  if (timestampMillis <= 0L) return ""
  val diff = (System.currentTimeMillis() - timestampMillis).coerceAtLeast(0L)
  val mins = diff / 60_000L
  val hours = diff / 3_600_000L
  val days = diff / 86_400_000L
  return when {
    mins < 1 -> "Just now"
    mins < 60 -> "${mins}m ago"
    hours < 24 -> "${hours}h ago"
    days < 7 -> "${days}d ago"
    else -> SimpleDateFormat("dd MMM", Locale.US).format(Date(timestampMillis))
  }
}
