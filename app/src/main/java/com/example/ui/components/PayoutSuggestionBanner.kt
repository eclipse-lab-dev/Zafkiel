package com.example.ui.components

import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.defaultMinSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.rounded.Close
import androidx.compose.material.icons.rounded.NotificationsActive
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.material3.minimumInteractiveComponentSize
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import com.example.notifications.PayoutSuggestion
import com.example.ui.theme.DeepWineInk
import com.example.ui.theme.GlowCoralRose
import com.example.ui.theme.GlowPeachBlush
import com.example.ui.theme.MutedRoseText
import com.example.ui.theme.PureWhite
import com.example.ui.theme.SubtleRoseText

@Composable
fun PayoutSuggestionBanner(
  suggestion: PayoutSuggestion,
  onLog: (PayoutSuggestion) -> Unit,
  onDismiss: (String) -> Unit,
  modifier: Modifier = Modifier,
) {
  RoseGlassCard(
    modifier = modifier.fillMaxWidth().testTag("payout_suggestion_banner"),
    cornerRadius = 22.dp,
  ) {
    Row(
      modifier = Modifier.fillMaxWidth().padding(horizontal = 14.dp, vertical = 12.dp),
      verticalAlignment = Alignment.CenterVertically,
      horizontalArrangement = Arrangement.spacedBy(10.dp),
    ) {
      Box(
        modifier =
          Modifier
            .size(38.dp)
            .clip(CircleShape)
            .background(GlowCoralRose.copy(alpha = 0.25f), CircleShape)
            .border(BorderStroke(1.dp, GlowPeachBlush.copy(alpha = 0.6f)), CircleShape),
        contentAlignment = Alignment.Center,
      ) {
        Icon(
          imageVector = Icons.Rounded.NotificationsActive,
          contentDescription = null,
          tint = PureWhite,
          modifier = Modifier.size(18.dp),
        )
      }

      Column(modifier = Modifier.weight(1f), verticalArrangement = Arrangement.spacedBy(2.dp)) {
        Text(
          text = "Detected Payout Suggestion",
          style = MaterialTheme.typography.labelMedium,
          fontWeight = FontWeight.Bold,
          color = PureWhite,
          maxLines = 1,
        )
        val detail =
          buildString {
            append(suggestion.title)
            suggestion.detectedAmount?.let { append(" • ${formatRupees(it)}") }
            suggestion.detectedMethod?.let { append(" • $it") }
          }
        Text(
          text = detail,
          style = MaterialTheme.typography.bodySmall,
          color = MutedRoseText,
          maxLines = 1,
          overflow = TextOverflow.Ellipsis,
        )
        if (suggestion.snippet.isNotBlank()) {
          Text(
            text = suggestion.snippet,
            style = MaterialTheme.typography.labelSmall,
            color = SubtleRoseText,
            maxLines = 1,
            overflow = TextOverflow.Ellipsis,
          )
        }
      }

      Box(
        modifier =
          Modifier
            .minimumInteractiveComponentSize()
            .defaultMinSize(minHeight = 48.dp)
            .clip(CircleShape)
            .clickable { onLog(suggestion) },
        contentAlignment = Alignment.Center,
      ) {
        Box(
          modifier =
            Modifier
              .clip(CircleShape)
              .background(PureWhite, CircleShape)
              .padding(horizontal = 12.dp, vertical = 7.dp),
          contentAlignment = Alignment.Center,
        ) {
          Text(
            text = "Log",
            style = MaterialTheme.typography.labelMedium,
            fontWeight = FontWeight.Bold,
            color = DeepWineInk,
          )
        }
      }

      GlassCircleButton(
        icon = Icons.Rounded.Close,
        contentDescription = "Dismiss suggestion",
        onClick = { onDismiss(suggestion.id) },
        visualSize = 30.dp,
        iconSize = 15.dp,
      )
    }
  }
}
