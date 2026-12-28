package com.example.ui.sheets

import android.graphics.Bitmap
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.defaultMinSize
import androidx.compose.foundation.layout.fillMaxHeight
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.rounded.Close
import androidx.compose.material.icons.rounded.Restore
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.ModalBottomSheet
import androidx.compose.material3.Text
import androidx.compose.material3.minimumInteractiveComponentSize
import androidx.compose.material3.rememberModalBottomSheetState
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import com.example.R
import com.example.data.local.TrackedAppEntity
import com.example.ui.components.AppBadgedIcon
import com.example.ui.components.GlassCircleButton
import com.example.ui.components.OpaqueRoseSheet
import com.example.ui.components.ProfileBadgePill
import com.example.ui.theme.DeepWineInk
import com.example.ui.theme.GlassBorderSoft
import com.example.ui.theme.GlassPillInactive
import com.example.ui.theme.MutedRoseText
import com.example.ui.theme.PureWhite
import com.example.ui.theme.SubtleRoseText

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun HiddenAppsSheet(
  hiddenApps: List<TrackedAppEntity>,
  getAppIcon: (String, String) -> Bitmap?,
  onRestore: (TrackedAppEntity) -> Unit,
  onDismiss: () -> Unit,
) {
  val sheetState = rememberModalBottomSheetState(skipPartiallyExpanded = true)

  ModalBottomSheet(
    onDismissRequest = onDismiss,
    sheetState = sheetState,
    containerColor = Color.Transparent,
    dragHandle = null,
  ) {
    OpaqueRoseSheet(modifier = Modifier.fillMaxHeight(0.75f)) {
      Column(verticalArrangement = Arrangement.spacedBy(12.dp)) {
        Row(
          modifier = Modifier.fillMaxWidth(),
          horizontalArrangement = Arrangement.SpaceBetween,
          verticalAlignment = Alignment.CenterVertically,
        ) {
          Column {
            Text("Hidden Apps", style = MaterialTheme.typography.headlineSmall, color = PureWhite)
            Text("${hiddenApps.size} excluded app(s)", style = MaterialTheme.typography.bodySmall, color = SubtleRoseText)
          }
          GlassCircleButton(
            icon = Icons.Rounded.Close,
            contentDescription = stringResource(R.string.cd_close_sheet),
            onClick = onDismiss,
            visualSize = 36.dp,
            iconSize = 18.dp,
          )
        }

        if (hiddenApps.isEmpty()) {
          Box(
            modifier = Modifier.fillMaxWidth().padding(vertical = 40.dp),
            contentAlignment = Alignment.Center,
          ) {
            Text("No hidden apps right now.", style = MaterialTheme.typography.bodyMedium, color = MutedRoseText)
          }
        } else {
          LazyColumn(
            modifier = Modifier.fillMaxWidth().weight(1f),
            verticalArrangement = Arrangement.spacedBy(8.dp),
          ) {
            items(hiddenApps, key = { it.compositeKey }) { app ->
              Row(
                modifier =
                  Modifier
                    .fillMaxWidth()
                    .clip(RoundedCornerShape(18.dp))
                    .background(GlassPillInactive, RoundedCornerShape(18.dp))
                    .border(BorderStroke(0.8.dp, GlassBorderSoft), RoundedCornerShape(18.dp))
                    .padding(horizontal = 12.dp, vertical = 10.dp),
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.spacedBy(10.dp),
              ) {
                AppBadgedIcon(
                  bitmap = getAppIcon(app.packageName, app.profileKey),
                  appName = app.appName,
                  profileKey = app.profileKey,
                  size = 40.dp,
                )
                Column(modifier = Modifier.weight(1f)) {
                  Row(
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(6.dp),
                  ) {
                    Text(
                      text = app.appName,
                      style = MaterialTheme.typography.titleSmall,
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
                Box(
                  modifier =
                    Modifier
                      .minimumInteractiveComponentSize()
                      .defaultMinSize(minHeight = 48.dp)
                      .clip(CircleShape)
                      .clickable { onRestore(app) },
                  contentAlignment = Alignment.Center,
                ) {
                  Row(
                    modifier =
                      Modifier
                        .clip(CircleShape)
                        .background(PureWhite, CircleShape)
                        .padding(horizontal = 12.dp, vertical = 8.dp),
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(4.dp),
                  ) {
                    Icon(Icons.Rounded.Restore, contentDescription = null, tint = DeepWineInk, modifier = Modifier.size(15.dp))
                    Text("Restore", style = MaterialTheme.typography.labelMedium, fontWeight = FontWeight.Bold, color = DeepWineInk)
                  }
                }
              }
            }
          }
        }
      }
    }
  }
}
