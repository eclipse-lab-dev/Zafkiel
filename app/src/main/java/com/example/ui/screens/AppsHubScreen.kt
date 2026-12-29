package com.example.ui.screens

import android.graphics.Bitmap
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.ExperimentalLayoutApi
import androidx.compose.foundation.layout.FlowRow
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.defaultMinSize
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.rounded.Add
import androidx.compose.material.icons.rounded.Apps
import androidx.compose.material.icons.rounded.ContentCopy
import androidx.compose.material.icons.rounded.Edit
import androidx.compose.material.icons.rounded.MonetizationOn
import androidx.compose.material.icons.rounded.OpenInNew
import androidx.compose.material.icons.rounded.Payments
import androidx.compose.material.icons.rounded.Restore
import androidx.compose.material.icons.rounded.VisibilityOff
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.material3.minimumInteractiveComponentSize
import androidx.compose.runtime.Composable
import androidx.compose.runtime.remember
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import com.example.R
import com.example.data.local.AppRoles
import com.example.data.local.MegaOfferCoinEntity
import com.example.data.local.PayoutTiers
import com.example.data.local.ProfileKeys
import com.example.data.local.TrackedAppEntity
import com.example.ui.ZafkielUiState
import com.example.ui.components.ActivePillChip
import com.example.ui.components.AppBadgedIcon
import com.example.ui.components.GlassCircleButton
import com.example.ui.components.ProfileBadgePill
import com.example.ui.components.RoseGlassCard
import com.example.ui.components.formatRupees
import com.example.ui.theme.DeepWineInk
import com.example.ui.theme.GlassBorderSoft
import com.example.ui.theme.GlassPillInactive
import com.example.ui.theme.MutedRoseText
import com.example.ui.theme.PureWhite
import com.example.ui.theme.StatusReceivedBg
import com.example.ui.theme.StatusReceivedBorder
import com.example.ui.theme.StatusReceivedText
import com.example.ui.theme.SubtleRoseText

@Composable
fun AppsHubScreen(
  uiState: ZafkielUiState,
  getAppIcon: (String, String) -> Bitmap?,
  onSelectRoleTab: (String) -> Unit,
  onToggleShowExcluded: (Boolean) -> Unit,
  onOpenAddAllApps: () -> Unit,
  onLaunchApp: (TrackedAppEntity) -> Unit,
  onLogPayout: (TrackedAppEntity) -> Unit,
  onLogCoins: (TrackedAppEntity) -> Unit,
  onEditApp: (TrackedAppEntity) -> Unit,
  onAddDualCopy: (TrackedAppEntity) -> Unit,
  onSetExcluded: (TrackedAppEntity, Boolean) -> Unit,
  modifier: Modifier = Modifier,
) {
  val grouped =
    remember(uiState.appsHubList) {
      uiState.appsHubList.groupBy { it.companyName.ifBlank { "Other Earning" } }.toSortedMap()
    }
  val offerCoinsByCompanion =
    remember(uiState.megaOfferCoins) {
      uiState.megaOfferCoins.groupBy { it.companionCompositeKey }
    }

  LazyColumn(
    modifier = modifier.fillMaxSize(),
    contentPadding = PaddingValues(top = 8.dp, bottom = 112.dp),
    verticalArrangement = Arrangement.spacedBy(12.dp),
  ) {
    // Sub-tabs: Main Payout vs Mega Offers
    item {
      Row(
        modifier = Modifier.fillMaxWidth().padding(horizontal = 16.dp),
        horizontalArrangement = Arrangement.spacedBy(8.dp),
        verticalAlignment = Alignment.CenterVertically,
      ) {
        ActivePillChip(
          label = stringResource(R.string.apps_main_payout),
          selected = uiState.appsRoleTab == AppRoles.MAIN_PAYOUT,
          onClick = { onSelectRoleTab(AppRoles.MAIN_PAYOUT) },
          testTag = "apps_tab_main_payout",
        )
        ActivePillChip(
          label = stringResource(R.string.apps_mega_offers),
          selected = uiState.appsRoleTab == AppRoles.COMPANION_OFFERWALL,
          onClick = { onSelectRoleTab(AppRoles.COMPANION_OFFERWALL) },
          testTag = "apps_tab_mega_offers",
        )
      }
    }

    // Action row: Add from All Apps + Excluded toggle
    item {
      Row(
        modifier = Modifier.fillMaxWidth().padding(horizontal = 16.dp),
        horizontalArrangement = Arrangement.spacedBy(10.dp),
        verticalAlignment = Alignment.CenterVertically,
      ) {
        Box(
          modifier =
            Modifier
              .weight(1f)
              .minimumInteractiveComponentSize()
              .defaultMinSize(minHeight = 48.dp)
              .testTag("open_all_apps_button")
              .clip(CircleShape)
              .background(PureWhite, CircleShape)
              .clickable(onClick = onOpenAddAllApps)
              .padding(horizontal = 16.dp, vertical = 12.dp),
          contentAlignment = Alignment.Center,
        ) {
          Row(
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.spacedBy(6.dp),
          ) {
            Icon(
              imageVector = Icons.Rounded.Add,
              contentDescription = null,
              tint = DeepWineInk,
              modifier = Modifier.size(18.dp),
            )
            Text(
              text = stringResource(R.string.add_from_all_apps),
              style = MaterialTheme.typography.labelLarge,
              fontWeight = FontWeight.Bold,
              color = DeepWineInk,
              maxLines = 1,
            )
          }
        }

        ActivePillChip(
          label = if (uiState.showExcludedApps) "Excluded" else "Active",
          selected = uiState.showExcludedApps,
          onClick = { onToggleShowExcluded(!uiState.showExcludedApps) },
          leadingIcon = Icons.Rounded.VisibilityOff,
          testTag = "toggle_excluded_apps",
        )
      }
    }

    // Offer Coin Summary Card under Mega Offers tab
    if (uiState.appsRoleTab == AppRoles.COMPANION_OFFERWALL && uiState.megaOfferCoins.isNotEmpty()) {
      item(key = "offer_coin_summary") {
        val visibleLogs =
          remember(uiState.megaOfferCoins, uiState.profileFilter) {
            uiState.megaOfferCoins.filter {
              uiState.profileFilter == com.example.ui.ZafkielUiState.PROFILE_ALL ||
                it.companionAppProfileKey == uiState.profileFilter
            }
          }
        if (visibleLogs.isNotEmpty()) {
          val totalShown = visibleLogs.sumOf { it.shownCoins }
          val totalActual = visibleLogs.sumOf { it.actualCoins }
          val totalRupees = visibleLogs.sumOf { it.rupeeValue }
          val diff = totalActual - totalShown
          val diffLabel = if (diff >= 0) "+${PayoutTiers.formatCoins(diff)}" else PayoutTiers.formatCoins(diff)
          RoseGlassCard(
            modifier = Modifier.fillMaxWidth().padding(horizontal = 16.dp).testTag("offer_coin_summary_card"),
            cornerRadius = 22.dp,
          ) {
            Column(modifier = Modifier.padding(14.dp), verticalArrangement = Arrangement.spacedBy(8.dp)) {
              Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically,
              ) {
                Text(
                  text = "OfferPro Coin Summary",
                  style = MaterialTheme.typography.titleSmall,
                  fontWeight = FontWeight.Bold,
                  color = PureWhite,
                )
                Text(
                  text = "${visibleLogs.size} logs",
                  style = MaterialTheme.typography.labelSmall,
                  color = SubtleRoseText,
                )
              }
              Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween,
              ) {
                Column {
                  Text("Actual Coins", style = MaterialTheme.typography.labelSmall, color = MutedRoseText)
                  Text(
                    PayoutTiers.formatCoins(totalActual),
                    style = MaterialTheme.typography.titleMedium,
                    fontWeight = FontWeight.Bold,
                    color = PureWhite,
                  )
                }
                Column(horizontalAlignment = Alignment.CenterHorizontally) {
                  Text("Est. Value", style = MaterialTheme.typography.labelSmall, color = MutedRoseText)
                  Text(
                    formatRupees(totalRupees),
                    style = MaterialTheme.typography.titleMedium,
                    fontWeight = FontWeight.Bold,
                    color = StatusReceivedText,
                  )
                }
                Column(horizontalAlignment = Alignment.End) {
                  Text("vs Shown", style = MaterialTheme.typography.labelSmall, color = MutedRoseText)
                  Text(
                    diffLabel,
                    style = MaterialTheme.typography.titleMedium,
                    fontWeight = FontWeight.Bold,
                    color = if (diff >= 0) StatusReceivedText else PureWhite,
                  )
                }
              }
            }
          }
        }
      }
    }

    if (grouped.isEmpty()) {
      item {
        RoseGlassCard(
          modifier = Modifier.padding(horizontal = 16.dp).fillMaxWidth(),
          onClick = onOpenAddAllApps,
        ) {
          Column(
            modifier = Modifier.fillMaxWidth().padding(horizontal = 24.dp, vertical = 30.dp),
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
                imageVector = Icons.Rounded.Apps,
                contentDescription = null,
                tint = PureWhite,
                modifier = Modifier.size(22.dp),
              )
            }
            Text(
              text = if (uiState.showExcludedApps) "No excluded apps" else "No matching apps yet",
              style = MaterialTheme.typography.titleMedium,
              color = PureWhite,
            )
            Text(
              text =
                if (uiState.showExcludedApps) "Apps you hide from tracking appear here."
                else "Tap 'Add from All Apps' to pick any app from Main Space, Island, or Dual App.",
              style = MaterialTheme.typography.bodyMedium,
              color = MutedRoseText,
            )
          }
        }
      }
    } else {
      grouped.forEach { (company, apps) ->
        item(key = "header_$company") {
          Row(
            modifier = Modifier.fillMaxWidth().padding(horizontal = 20.dp, vertical = 4.dp),
            horizontalArrangement = Arrangement.SpaceBetween,
            verticalAlignment = Alignment.CenterVertically,
          ) {
            Text(
              text = company,
              style = MaterialTheme.typography.titleSmall,
              fontWeight = FontWeight.Bold,
              color = PureWhite.copy(alpha = 0.94f),
            )
            Text(
              text = "${apps.size}",
              style = MaterialTheme.typography.labelMedium,
              color = MutedRoseText,
            )
          }
        }

        items(apps, key = { it.compositeKey }) { app ->
          TrackedAppCard(
            app = app,
            iconBitmap = getAppIcon(app.packageName, app.profileKey),
            coinLogs = offerCoinsByCompanion[app.compositeKey].orEmpty(),
            onLaunch = { onLaunchApp(app) },
            onLogPayout = { onLogPayout(app) },
            onLogCoins = { onLogCoins(app) },
            onEdit = { onEditApp(app) },
            onAddDualCopy = { onAddDualCopy(app) },
            onToggleExcluded = { onSetExcluded(app, !app.isExcluded) },
            modifier = Modifier.padding(horizontal = 16.dp),
          )
        }
      }
    }
  }
}

@OptIn(ExperimentalLayoutApi::class)
@Composable
private fun TrackedAppCard(
  app: TrackedAppEntity,
  iconBitmap: Bitmap?,
  coinLogs: List<MegaOfferCoinEntity>,
  onLaunch: () -> Unit,
  onLogPayout: () -> Unit,
  onLogCoins: () -> Unit,
  onEdit: () -> Unit,
  onAddDualCopy: () -> Unit,
  onToggleExcluded: () -> Unit,
  modifier: Modifier = Modifier,
) {
  RoseGlassCard(
    modifier = modifier.fillMaxWidth().testTag("app_card_${app.packageName}"),
    cornerRadius = 24.dp,
  ) {
    Column(modifier = Modifier.padding(14.dp), verticalArrangement = Arrangement.spacedBy(10.dp)) {
      Row(
        modifier = Modifier.fillMaxWidth(),
        verticalAlignment = Alignment.CenterVertically,
        horizontalArrangement = Arrangement.spacedBy(12.dp),
      ) {
        AppBadgedIcon(
          bitmap = iconBitmap,
          appName = app.appName,
          profileKey = app.profileKey,
          size = 46.dp,
        )

        Column(modifier = Modifier.weight(1f), verticalArrangement = Arrangement.spacedBy(3.dp)) {
          Row(
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.spacedBy(6.dp),
          ) {
            Text(
              text = app.appName,
              style = MaterialTheme.typography.titleMedium,
              color = PureWhite,
              maxLines = 1,
              overflow = TextOverflow.Ellipsis,
              modifier = Modifier.weight(1f, fill = false),
            )
            ProfileBadgePill(profileKey = app.profileKey, profileLabel = app.profileLabel)
          }
          Text(
            text = app.packageName,
            style = MaterialTheme.typography.bodySmall,
            color = SubtleRoseText,
            maxLines = 1,
            overflow = TextOverflow.Ellipsis,
          )
        }

        GlassCircleButton(
          icon = Icons.Rounded.Edit,
          contentDescription = stringResource(R.string.cd_edit_app),
          onClick = onEdit,
          visualSize = 36.dp,
          iconSize = 16.dp,
          testTag = "edit_app_${app.packageName}",
        )
      }

      val isMegaOffer = app.appRole == AppRoles.COMPANION_OFFERWALL
      if (isMegaOffer) {
        val totalActual = coinLogs.sumOf { it.actualCoins }
        val totalDiff = coinLogs.sumOf { it.actualCoins - it.shownCoins }
        val totalRupees = coinLogs.sumOf { it.rupeeValue }
        val diffText = if (totalDiff >= 0) "+$totalDiff" else "$totalDiff"

        Row(
          modifier =
            Modifier
              .fillMaxWidth()
              .clip(RoundedCornerShape(14.dp))
              .background(StatusReceivedBg, RoundedCornerShape(14.dp))
              .border(BorderStroke(0.8.dp, StatusReceivedBorder), RoundedCornerShape(14.dp))
              .padding(horizontal = 10.dp, vertical = 7.dp),
          horizontalArrangement = Arrangement.SpaceBetween,
          verticalAlignment = Alignment.CenterVertically,
        ) {
          Text(
            text = "${PayoutTiers.formatCoins(totalActual)} coins",
            style = MaterialTheme.typography.labelMedium,
            fontWeight = FontWeight.Bold,
            color = PureWhite,
            maxLines = 1,
          )
          Text(
            text = "Bonus $diffText",
            style = MaterialTheme.typography.labelSmall,
            fontWeight = FontWeight.SemiBold,
            color = StatusReceivedText,
            maxLines = 1,
          )
          Text(
            text = formatRupees(totalRupees),
            style = MaterialTheme.typography.labelMedium,
            fontWeight = FontWeight.Bold,
            color = PureWhite,
            maxLines = 1,
          )
        }
      } else if (app.supportedMethods.isNotEmpty()) {
        FlowRow(
          horizontalArrangement = Arrangement.spacedBy(6.dp),
          verticalArrangement = Arrangement.spacedBy(6.dp),
        ) {
          app.supportedMethods.forEach { method ->
            Box(
              modifier =
                Modifier
                  .clip(CircleShape)
                  .background(GlassPillInactive, CircleShape)
                  .border(BorderStroke(0.8.dp, GlassBorderSoft), CircleShape)
                  .padding(horizontal = 9.dp, vertical = 3.dp),
            ) {
              Text(
                text = method,
                style = MaterialTheme.typography.labelSmall,
                color = PureWhite.copy(alpha = 0.88f),
                maxLines = 1,
              )
            }
          }
        }
      }

      // Action bar
      Row(
        modifier = Modifier.fillMaxWidth(),
        horizontalArrangement = Arrangement.spacedBy(8.dp),
        verticalAlignment = Alignment.CenterVertically,
      ) {
        CompactActionPill(
          label = "Open",
          icon = Icons.Rounded.OpenInNew,
          primary = false,
          onClick = onLaunch,
          modifier = Modifier.weight(1f),
        )
        if (isMegaOffer) {
          CompactActionPill(
            label = "Log Coins",
            icon = Icons.Rounded.MonetizationOn,
            primary = true,
            onClick = onLogCoins,
            modifier = Modifier.weight(1.25f),
          )
        } else {
          CompactActionPill(
            label = "Log Payout",
            icon = Icons.Rounded.Payments,
            primary = true,
            onClick = onLogPayout,
            modifier = Modifier.weight(1.25f),
          )
        }
        if (app.profileKey == ProfileKeys.MAIN && !app.isExcluded) {
          GlassCircleButton(
            icon = Icons.Rounded.ContentCopy,
            contentDescription = stringResource(R.string.add_dual_copy),
            onClick = onAddDualCopy,
            visualSize = 36.dp,
            iconSize = 16.dp,
          )
        }
        GlassCircleButton(
          icon = if (app.isExcluded) Icons.Rounded.Restore else Icons.Rounded.VisibilityOff,
          contentDescription = if (app.isExcluded) "Restore app" else "Exclude app",
          onClick = onToggleExcluded,
          visualSize = 36.dp,
          iconSize = 16.dp,
        )
      }
    }
  }
}

@Composable
private fun CompactActionPill(
  label: String,
  icon: androidx.compose.ui.graphics.vector.ImageVector,
  primary: Boolean,
  onClick: () -> Unit,
  modifier: Modifier = Modifier,
) {
  val bg = if (primary) PureWhite else GlassPillInactive
  val fg = if (primary) DeepWineInk else PureWhite
  val border = if (primary) PureWhite else GlassBorderSoft

  Box(
    modifier =
      modifier
        .minimumInteractiveComponentSize()
        .defaultMinSize(minHeight = 48.dp)
        .clip(RoundedCornerShape(24.dp))
        .clickable(onClick = onClick),
    contentAlignment = Alignment.Center,
  ) {
    Row(
      modifier =
        Modifier
          .fillMaxWidth()
          .height(38.dp)
          .clip(CircleShape)
          .background(bg, CircleShape)
          .border(BorderStroke(1.dp, border), CircleShape)
          .padding(horizontal = 10.dp),
      verticalAlignment = Alignment.CenterVertically,
      horizontalArrangement = Arrangement.Center,
    ) {
      Icon(imageVector = icon, contentDescription = null, tint = fg, modifier = Modifier.size(15.dp))
      Spacer(modifier = Modifier.width(5.dp))
      Text(
        text = label,
        style = MaterialTheme.typography.labelLarge.copy(fontWeight = if (primary) FontWeight.Bold else FontWeight.SemiBold),
        color = fg,
        maxLines = 1,
        softWrap = false,
      )
    }
  }
}
