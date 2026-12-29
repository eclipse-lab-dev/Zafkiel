package com.example.ui.screens

import android.graphics.Bitmap
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.rounded.ArrowForward
import androidx.compose.material.icons.rounded.Add
import androidx.compose.material.icons.rounded.Apps
import androidx.compose.material.icons.rounded.AutoAwesome
import androidx.compose.material.icons.rounded.Layers
import androidx.compose.material.icons.rounded.ReceiptLong
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.remember
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import com.example.R
import com.example.data.local.AppRoles
import com.example.data.local.ProfileKeys
import com.example.data.local.TrackedAppEntity
import com.example.data.local.WithdrawalEntity
import com.example.ui.DateRangeFilter
import com.example.ui.ZafkielUiState
import com.example.ui.components.ActivePillChip
import com.example.ui.components.AppBadgedIcon
import com.example.ui.components.GlassCircleButton
import com.example.ui.components.ProfileBadgePill
import com.example.ui.components.RoseGlassCard
import com.example.ui.components.ScrollablePillRow
import com.example.ui.components.StatusPill
import com.example.ui.components.ZafkielAppIcon
import com.example.ui.components.formatRupees
import com.example.ui.theme.AccentRoseGold
import com.example.ui.theme.GlassBorder
import com.example.ui.theme.GlassBorderSoft
import com.example.ui.theme.GlowCoralRose
import com.example.ui.theme.GlowPeachBlush
import com.example.ui.theme.MutedRoseText
import com.example.ui.theme.PureWhite
import com.example.ui.theme.SubtleRoseText
import java.text.SimpleDateFormat
import java.util.Date
import java.util.Locale

@Composable
fun DashboardScreen(
  uiState: ZafkielUiState,
  getAppIcon: (String, String) -> Bitmap?,
  onSelectMethod: (String) -> Unit,
  onSelectDateRange: (DateRangeFilter) -> Unit,
  onOpenLogSheet: () -> Unit,
  onEditWithdrawal: (WithdrawalEntity) -> Unit,
  onOpenLedger: () -> Unit,
  onOpenPendingLedger: () -> Unit,
  onOpenAppsRole: (String) -> Unit,
  modifier: Modifier = Modifier,
) {
  val appsByKey = remember(uiState.trackedApps) { uiState.trackedApps.associateBy { it.compositeKey } }
  val totalVolume = (uiState.totalReceived + uiState.totalPending).coerceAtLeast(0.0)
  val settledRatio =
    if (totalVolume > 0.0) (uiState.totalReceived / totalVolume).toFloat().coerceIn(0f, 1f) else 0f

  val totalTracked = uiState.filteredAppsByProfile.size.coerceAtLeast(1)
  val overduePending = uiState.pendingOver3Days
  val profileBreakdown = uiState.profileEarningsBreakdown
  val maxProfileEarning = profileBreakdown.maxOfOrNull { it.second }?.takeIf { it > 0.0 } ?: 1.0
  val topApps = uiState.topEarningApps

  LazyColumn(
    modifier = modifier.fillMaxSize(),
    contentPadding = PaddingValues(top = 8.dp, bottom = 112.dp),
    verticalArrangement = Arrangement.spacedBy(14.dp),
  ) {
    // 1. Zafkiel Avatar Hero Card with soft rose-white settlement progress bar
    item {
      RoseGlassCard(
        modifier = Modifier.padding(horizontal = 16.dp).fillMaxWidth().testTag("dashboard_hero_card"),
      ) {
        Column(modifier = Modifier.padding(18.dp)) {
          Row(
            modifier = Modifier.fillMaxWidth(),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.SpaceBetween,
          ) {
            Row(
              verticalAlignment = Alignment.CenterVertically,
              horizontalArrangement = Arrangement.spacedBy(14.dp),
              modifier = Modifier.weight(1f),
            ) {
              Box(
                modifier =
                  Modifier
                    .size(56.dp)
                    .clip(CircleShape)
                    .background(PureWhite.copy(alpha = 0.14f))
                    .border(BorderStroke(1.5.dp, GlassBorder), CircleShape)
                    .padding(3.dp),
                contentAlignment = Alignment.Center,
              ) {
                ZafkielAppIcon(size = 50.dp)
              }
              Column {
                Text(
                  text = "Settlement Hub • ${uiState.dateRangeFilter.label}",
                  style = MaterialTheme.typography.labelMedium,
                  color = MutedRoseText,
                )
                Spacer(modifier = Modifier.height(2.dp))
                Text(
                  text = formatRupees(uiState.totalReceived),
                  style = MaterialTheme.typography.displaySmall,
                  color = PureWhite,
                  maxLines = 1,
                )
              }
            }

            GlassCircleButton(
              icon = Icons.Rounded.Add,
              contentDescription = stringResource(R.string.cd_log_withdrawal),
              onClick = onOpenLogSheet,
              testTag = "hero_log_button",
            )
          }

          Spacer(modifier = Modifier.height(16.dp))

          // Soft rose-white settlement progress bar
          Row(
            modifier = Modifier.fillMaxWidth(),
            horizontalArrangement = Arrangement.SpaceBetween,
            verticalAlignment = Alignment.CenterVertically,
          ) {
            Text(
              text = "Settled ${(settledRatio * 100).toInt()}%",
              style = MaterialTheme.typography.labelSmall,
              fontWeight = FontWeight.SemiBold,
              color = PureWhite.copy(alpha = 0.92f),
            )
            Text(
              text = "Pending ${formatRupees(uiState.totalPending)}",
              style = MaterialTheme.typography.labelSmall,
              color = AccentRoseGold,
            )
          }
          Spacer(modifier = Modifier.height(8.dp))
          Box(
            modifier =
              Modifier
                .fillMaxWidth()
                .height(8.dp)
                .clip(CircleShape)
                .background(PureWhite.copy(alpha = 0.14f)),
          ) {
            Box(
              modifier =
                Modifier
                  .fillMaxWidth(if (settledRatio > 0f) settledRatio.coerceAtLeast(0.05f) else 0f)
                  .height(8.dp)
                  .clip(CircleShape)
                  .background(
                    Brush.horizontalGradient(
                      colors = listOf(GlowCoralRose, PureWhite, GlowPeachBlush),
                    ),
                  ),
            )
          }
        }
      }
    }

    // 1b. Date Range Filter Pills
    item {
      ScrollablePillRow {
        DateRangeFilter.entries.forEach { range ->
          ActivePillChip(
            label = range.label,
            selected = uiState.dateRangeFilter == range,
            onClick = { onSelectDateRange(range) },
            testTag = "date_range_${range.name.lowercase()}",
          )
        }
      }
    }

    // 1c. Pending > 3 days aging alert
    if (overduePending.isNotEmpty()) {
      item {
        val overdueSum = overduePending.sumOf { it.amount }
        RoseGlassCard(
          modifier = Modifier.padding(horizontal = 16.dp).fillMaxWidth().testTag("overdue_pending_alert"),
          cornerRadius = 20.dp,
          onClick = onOpenPendingLedger,
        ) {
          Row(
            modifier = Modifier.fillMaxWidth().padding(horizontal = 14.dp, vertical = 12.dp),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.SpaceBetween,
          ) {
            Column(modifier = Modifier.weight(1f)) {
              Text(
                text = "${overduePending.size} payout${if (overduePending.size > 1) "s" else ""} pending 3+ days",
                style = MaterialTheme.typography.titleSmall,
                color = AccentRoseGold,
                fontWeight = FontWeight.Bold,
              )
              Text(
                text = "${formatRupees(overdueSum)} waiting — tap to follow up in Ledger",
                style = MaterialTheme.typography.bodySmall,
                color = MutedRoseText,
              )
            }
            Icon(
              imageVector = Icons.AutoMirrored.Rounded.ArrowForward,
              contentDescription = null,
              tint = AccentRoseGold,
              modifier = Modifier.size(18.dp),
            )
          }
        }
      }
    }

    // 2. 3-Column Frosted Glass Stat Tiles (Main Apps, Mega Offers, Island / Dual)
    item {
      Row(
        modifier = Modifier.fillMaxWidth().padding(horizontal = 16.dp),
        horizontalArrangement = Arrangement.spacedBy(10.dp),
      ) {
        StatTileCard(
          label = stringResource(R.string.tile_main_apps),
          count = uiState.mainAppsCount,
          ratio = uiState.mainAppsCount.toFloat() / totalTracked,
          icon = Icons.Rounded.Apps,
          accentStart = GlowCoralRose,
          accentEnd = PureWhite,
          onClick = { onOpenAppsRole(AppRoles.MAIN_PAYOUT) },
          modifier = Modifier.weight(1f),
        )
        StatTileCard(
          label = stringResource(R.string.tile_mega_offers),
          count = uiState.megaOffersCount,
          ratio = uiState.megaOffersCount.toFloat() / totalTracked,
          icon = Icons.Rounded.AutoAwesome,
          accentStart = GlowPeachBlush,
          accentEnd = PureWhite,
          onClick = { onOpenAppsRole(AppRoles.COMPANION_OFFERWALL) },
          modifier = Modifier.weight(1f),
        )
        StatTileCard(
          label = stringResource(R.string.tile_island_dual),
          count = uiState.islandDualCount,
          ratio = uiState.islandDualCount.toFloat() / totalTracked,
          icon = Icons.Rounded.Layers,
          accentStart = Color(0xFFA8E7FF),
          accentEnd = PureWhite,
          onClick = { onOpenAppsRole(AppRoles.MAIN_PAYOUT) },
          modifier = Modifier.weight(1f),
        )
      }
    }

    // 2b. Compact Earnings Analytics Card (Profile Comparison + Top Apps)
    if (profileBreakdown.any { it.second > 0.0 } || topApps.isNotEmpty()) {
      item {
        RoseGlassCard(
          modifier = Modifier.padding(horizontal = 16.dp).fillMaxWidth().testTag("dashboard_analytics_card"),
          cornerRadius = 24.dp,
        ) {
          Column(modifier = Modifier.padding(16.dp), verticalArrangement = Arrangement.spacedBy(10.dp)) {
            Text(
              text = "Earnings Breakdown",
              style = MaterialTheme.typography.titleSmall,
              fontWeight = FontWeight.Bold,
              color = PureWhite,
            )
            profileBreakdown.forEach { (key, amount) ->
              val ratio = (amount / maxProfileEarning).toFloat().coerceIn(0f, 1f)
              val barColor =
                when (key) {
                  ProfileKeys.ISLAND -> Color(0xFFA8E7FF)
                  ProfileKeys.DUAL_APP -> GlowPeachBlush
                  else -> GlowCoralRose
                }
              Column(verticalArrangement = Arrangement.spacedBy(4.dp)) {
                Row(
                  modifier = Modifier.fillMaxWidth(),
                  horizontalArrangement = Arrangement.SpaceBetween,
                ) {
                  Text(
                    text = ProfileKeys.defaultLabel(key),
                    style = MaterialTheme.typography.labelSmall,
                    color = MutedRoseText,
                  )
                  Text(
                    text = formatRupees(amount),
                    style = MaterialTheme.typography.labelSmall,
                    fontWeight = FontWeight.SemiBold,
                    color = PureWhite,
                  )
                }
                Box(
                  modifier =
                    Modifier
                      .fillMaxWidth()
                      .height(6.dp)
                      .clip(CircleShape)
                      .background(PureWhite.copy(alpha = 0.12f)),
                ) {
                  Box(
                    modifier =
                      Modifier
                        .fillMaxWidth(if (amount > 0.0) ratio.coerceAtLeast(0.05f) else 0f)
                        .height(6.dp)
                        .clip(CircleShape)
                        .background(barColor),
                  )
                }
              }
            }
            if (topApps.isNotEmpty()) {
              Spacer(modifier = Modifier.height(2.dp))
              Text(
                text = "Top Earning Apps",
                style = MaterialTheme.typography.labelMedium,
                color = SubtleRoseText,
              )
              topApps.forEachIndexed { idx, (name, amount) ->
                Row(
                  modifier = Modifier.fillMaxWidth(),
                  horizontalArrangement = Arrangement.SpaceBetween,
                  verticalAlignment = Alignment.CenterVertically,
                ) {
                  Text(
                    text = "${idx + 1}. $name",
                    style = MaterialTheme.typography.bodySmall,
                    color = PureWhite,
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis,
                    modifier = Modifier.weight(1f).padding(end = 8.dp),
                  )
                  Text(
                    text = formatRupees(amount),
                    style = MaterialTheme.typography.bodySmall,
                    fontWeight = FontWeight.Bold,
                    color = AccentRoseGold,
                  )
                }
              }
            }
          }
        }
      }
    }

    // 3. Horizontal Payout Method Filter Pills
    item {
      ScrollablePillRow {
        uiState.availableMethods.forEach { method ->
          ActivePillChip(
            label = method,
            selected = uiState.methodFilter.equals(method, ignoreCase = true),
            onClick = { onSelectMethod(method) },
            testTag = "method_pill_${method.lowercase().replace(" ", "_")}",
          )
        }
      }
    }

    // 4. Recent Withdrawals Section Header
    item {
      Row(
        modifier = Modifier.fillMaxWidth().padding(horizontal = 16.dp, vertical = 2.dp),
        verticalAlignment = Alignment.CenterVertically,
        horizontalArrangement = Arrangement.SpaceBetween,
      ) {
        Text(
          text = stringResource(R.string.recent_withdrawals),
          style = MaterialTheme.typography.titleLarge,
          color = PureWhite,
        )
        GlassCircleButton(
          icon = Icons.AutoMirrored.Rounded.ArrowForward,
          contentDescription = stringResource(R.string.cd_view_details),
          onClick = onOpenLedger,
          visualSize = 34.dp,
          iconSize = 16.dp,
          testTag = "dashboard_view_all_ledger",
        )
      }
    }

    val recent = uiState.dashboardRecentWithdrawals
    if (recent.isEmpty()) {
      item {
        RoseGlassCard(
          modifier = Modifier.padding(horizontal = 16.dp).fillMaxWidth(),
          onClick = onOpenLogSheet,
        ) {
          Column(
            modifier = Modifier.fillMaxWidth().padding(horizontal = 24.dp, vertical = 28.dp),
            horizontalAlignment = Alignment.CenterHorizontally,
            verticalArrangement = Arrangement.spacedBy(8.dp),
          ) {
            Box(
              modifier =
                Modifier
                  .size(48.dp)
                  .clip(CircleShape)
                  .background(PureWhite.copy(alpha = 0.14f))
                  .border(BorderStroke(1.dp, GlassBorderSoft), CircleShape),
              contentAlignment = Alignment.Center,
            ) {
              Icon(
                imageVector = Icons.Rounded.ReceiptLong,
                contentDescription = null,
                tint = PureWhite,
                modifier = Modifier.size(22.dp),
              )
            }
            Text(
              text = "No withdrawals logged yet",
              style = MaterialTheme.typography.titleMedium,
              color = PureWhite,
            )
            Text(
              text = "Tap the glowing center button to log your first payout across Main Space, Island, or Dual App.",
              style = MaterialTheme.typography.bodyMedium,
              color = MutedRoseText,
            )
          }
        }
      }
    } else {
      items(recent, key = { it.id }) { withdrawal ->
        val app = appsByKey[withdrawal.appCompositeKey]
        WithdrawalRowCard(
          withdrawal = withdrawal,
          app = app,
          iconBitmap = getAppIcon(withdrawal.appPackageName, withdrawal.appProfileKey),
          onClick = { onEditWithdrawal(withdrawal) },
          modifier = Modifier.padding(horizontal = 16.dp),
        )
      }
    }
  }
}

@Composable
private fun StatTileCard(
  label: String,
  count: Int,
  ratio: Float,
  icon: ImageVector,
  accentStart: Color,
  accentEnd: Color,
  onClick: () -> Unit,
  modifier: Modifier = Modifier,
) {
  RoseGlassCard(
    modifier = modifier,
    cornerRadius = 22.dp,
    onClick = onClick,
  ) {
    Column(
      modifier = Modifier.padding(13.dp),
      verticalArrangement = Arrangement.spacedBy(6.dp),
    ) {
      Icon(
        imageVector = icon,
        contentDescription = null,
        tint = accentStart,
        modifier = Modifier.size(18.dp),
      )
      Text(
        text = count.toString(),
        style = MaterialTheme.typography.headlineSmall,
        fontWeight = FontWeight.Bold,
        color = PureWhite,
        maxLines = 1,
      )
      Text(
        text = label,
        style = MaterialTheme.typography.labelSmall,
        color = MutedRoseText,
        maxLines = 1,
        overflow = TextOverflow.Ellipsis,
      )
      Box(
        modifier =
          Modifier
            .fillMaxWidth()
            .height(4.dp)
            .clip(CircleShape)
            .background(PureWhite.copy(alpha = 0.14f)),
      ) {
        Box(
          modifier =
            Modifier
              .fillMaxWidth(ratio.coerceIn(0f, 1f).let { if (count > 0) it.coerceAtLeast(0.18f) else 0f })
              .height(4.dp)
              .clip(CircleShape)
              .background(Brush.horizontalGradient(listOf(accentStart, accentEnd))),
        )
      }
    }
  }
}

@Composable
fun WithdrawalRowCard(
  withdrawal: WithdrawalEntity,
  app: TrackedAppEntity?,
  iconBitmap: Bitmap?,
  onClick: () -> Unit,
  modifier: Modifier = Modifier,
) {
  val appName = app?.appName ?: withdrawal.appPackageName.substringAfterLast(".")
  val profileLabel = app?.profileLabel ?: ProfileKeys.defaultLabel(withdrawal.appProfileKey)
  val formattedDate =
    remember(withdrawal.timestamp) {
      SimpleDateFormat("dd MMM • hh:mm a", Locale.getDefault()).format(Date(withdrawal.timestamp))
    }

  RoseGlassCard(
    modifier = modifier.fillMaxWidth(),
    cornerRadius = 24.dp,
    onClick = onClick,
  ) {
    Row(
      modifier = Modifier.fillMaxWidth().padding(horizontal = 14.dp, vertical = 12.dp),
      verticalAlignment = Alignment.CenterVertically,
      horizontalArrangement = Arrangement.spacedBy(12.dp),
    ) {
      AppBadgedIcon(
        bitmap = iconBitmap,
        appName = appName,
        profileKey = withdrawal.appProfileKey,
        size = 44.dp,
      )

      Column(modifier = Modifier.weight(1f), verticalArrangement = Arrangement.spacedBy(3.dp)) {
        Row(
          verticalAlignment = Alignment.CenterVertically,
          horizontalArrangement = Arrangement.spacedBy(6.dp),
        ) {
          Text(
            text = appName,
            style = MaterialTheme.typography.titleMedium,
            color = PureWhite,
            maxLines = 1,
            overflow = TextOverflow.Ellipsis,
            modifier = Modifier.weight(1f, fill = false),
          )
          ProfileBadgePill(
            profileKey = withdrawal.appProfileKey,
            profileLabel = profileLabel,
          )
        }
        Text(
          text = "${withdrawal.method} • $formattedDate",
          style = MaterialTheme.typography.bodySmall,
          color = SubtleRoseText,
          maxLines = 1,
          overflow = TextOverflow.Ellipsis,
        )
      }

      Column(
        horizontalAlignment = Alignment.End,
        verticalArrangement = Arrangement.spacedBy(4.dp),
      ) {
        Text(
          text = formatRupees(withdrawal.amount),
          style = MaterialTheme.typography.titleMedium,
          fontWeight = FontWeight.Bold,
          color = PureWhite,
          maxLines = 1,
        )
        StatusPill(status = withdrawal.status)
      }

      Spacer(modifier = Modifier.width(2.dp))
      GlassCircleButton(
        icon = Icons.AutoMirrored.Rounded.ArrowForward,
        contentDescription = stringResource(R.string.cd_view_details),
        onClick = onClick,
        visualSize = 32.dp,
        iconSize = 15.dp,
      )
    }
  }
}
