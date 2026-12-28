package com.example.ui.components

import android.graphics.Bitmap
import androidx.compose.animation.animateColorAsState
import androidx.compose.animation.core.EaseInOutSine
import androidx.compose.animation.core.RepeatMode
import androidx.compose.animation.core.animateFloat
import androidx.compose.animation.core.infiniteRepeatable
import androidx.compose.animation.core.rememberInfiniteTransition
import androidx.compose.animation.core.tween
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.Canvas
import androidx.compose.foundation.Image
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.horizontalScroll
import androidx.compose.foundation.interaction.MutableInteractionSource
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.BoxScope
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.ColumnScope
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.defaultMinSize
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.navigationBarsPadding
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.outlined.Apps
import androidx.compose.material.icons.outlined.Home
import androidx.compose.material.icons.outlined.ReceiptLong
import androidx.compose.material.icons.outlined.Settings
import androidx.compose.material.icons.rounded.Add
import androidx.compose.material.icons.rounded.Apps
import androidx.compose.material.icons.rounded.AutoAwesome
import androidx.compose.material.icons.rounded.Home
import androidx.compose.material.icons.rounded.ReceiptLong
import androidx.compose.material.icons.rounded.Settings
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.minimumInteractiveComponentSize
import androidx.compose.material3.ripple
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.remember
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.draw.drawBehind
import androidx.compose.ui.draw.shadow
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.ImageBitmap
import androidx.compose.ui.graphics.asImageBitmap
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.semantics.Role
import androidx.compose.ui.semantics.contentDescription
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.core.content.res.ResourcesCompat
import androidx.core.graphics.drawable.toBitmap
import com.example.R
import com.example.ui.theme.DeepWineInk
import com.example.ui.theme.DockGlassBg
import com.example.ui.theme.GlassBorder
import com.example.ui.theme.GlassBorderSoft
import com.example.ui.theme.GlassBorderSubtle
import com.example.ui.theme.GlassCircleFill
import com.example.ui.theme.GlassFillBottom
import com.example.ui.theme.GlassFillTop
import com.example.ui.theme.GlassPillInactive
import com.example.ui.theme.GlowCoralRose
import com.example.ui.theme.GlowDustyMauve
import com.example.ui.theme.GlowPeachBlush
import com.example.ui.theme.GlowSoftRuby
import com.example.ui.theme.LocalReduceMotion
import com.example.ui.theme.OpaqueSheetBottom
import com.example.ui.theme.OpaqueSheetMid
import com.example.ui.theme.OpaqueSheetTop
import com.example.ui.theme.ProfileDualBorder
import com.example.ui.theme.ProfileDualText
import com.example.ui.theme.ProfileDualTint
import com.example.ui.theme.ProfileIslandBorder
import com.example.ui.theme.ProfileIslandText
import com.example.ui.theme.ProfileIslandTint
import com.example.ui.theme.PureWhite
import com.example.ui.theme.RoseCanvasBottom
import com.example.ui.theme.RoseCanvasMid
import com.example.ui.theme.RoseCanvasTop
import com.example.ui.theme.StatusFailedBg
import com.example.ui.theme.StatusFailedBorder
import com.example.ui.theme.StatusFailedText
import com.example.ui.theme.StatusPendingBg
import com.example.ui.theme.StatusPendingBorder
import com.example.ui.theme.StatusPendingText
import com.example.ui.theme.StatusReceivedBg
import com.example.ui.theme.StatusReceivedBorder
import com.example.ui.theme.StatusReceivedText
import java.text.NumberFormat
import java.util.Locale

/**
 * Luminous Kurumi RoseGlass full-screen ambient backdrop with 4 GPU-friendly radial glow orbs.
 */
@Composable
fun RoseGlassBackground(
  modifier: Modifier = Modifier,
  content: @Composable BoxScope.() -> Unit,
) {
  val reduceMotion = LocalReduceMotion.current
  val infiniteTransition = rememberInfiniteTransition(label = "rose_ambient")
  val drift by
    if (reduceMotion) {
      remember { androidx.compose.runtime.mutableFloatStateOf(0f) }
    } else {
      infiniteTransition.animateFloat(
        initialValue = 0f,
        targetValue = 1f,
        animationSpec =
          infiniteRepeatable(
            animation = tween(durationMillis = 8200, easing = EaseInOutSine),
            repeatMode = RepeatMode.Reverse,
          ),
        label = "ambient_drift",
      )
    }

  Box(
    modifier =
      modifier
        .fillMaxSize()
        .background(
          Brush.verticalGradient(
            colors = listOf(RoseCanvasTop, RoseCanvasMid, RoseCanvasBottom),
          ),
        ),
  ) {
    Canvas(modifier = Modifier.fillMaxSize()) {
      val w = size.width
      val h = size.height
      val offset = if (reduceMotion) 0f else (drift - 0.5f) * 26f

      // Top-left luminous Coral-Rose glow (~42% alpha)
      drawCircle(
        brush =
          Brush.radialGradient(
            colors = listOf(GlowCoralRose.copy(alpha = 0.42f), Color.Transparent),
            center = Offset(w * 0.14f + offset, h * 0.08f - offset * 0.6f),
            radius = w * 0.82f,
          ),
        center = Offset(w * 0.14f + offset, h * 0.08f - offset * 0.6f),
        radius = w * 0.82f,
      )

      // Top-right warm Peach-Blush glow (~38% alpha)
      drawCircle(
        brush =
          Brush.radialGradient(
            colors = listOf(GlowPeachBlush.copy(alpha = 0.38f), Color.Transparent),
            center = Offset(w * 0.90f - offset, h * 0.14f + offset * 0.5f),
            radius = w * 0.72f,
          ),
        center = Offset(w * 0.90f - offset, h * 0.14f + offset * 0.5f),
        radius = w * 0.72f,
      )

      // Bottom-right soft Ruby-Rose glow (~32% alpha)
      drawCircle(
        brush =
          Brush.radialGradient(
            colors = listOf(GlowSoftRuby.copy(alpha = 0.32f), Color.Transparent),
            center = Offset(w * 0.88f + offset * 0.7f, h * 0.84f - offset),
            radius = w * 0.80f,
          ),
        center = Offset(w * 0.88f + offset * 0.7f, h * 0.84f - offset),
        radius = w * 0.80f,
      )

      // Bottom-left dusty Mauve-Rose glow (~36% alpha)
      drawCircle(
        brush =
          Brush.radialGradient(
            colors = listOf(GlowDustyMauve.copy(alpha = 0.36f), Color.Transparent),
            center = Offset(w * 0.12f - offset * 0.6f, h * 0.78f + offset * 0.6f),
            radius = w * 0.78f,
          ),
        center = Offset(w * 0.12f - offset * 0.6f, h * 0.78f + offset * 0.6f),
        radius = w * 0.78f,
      )
    }

    content()
  }
}

/**
 * Plush frosted liquid glass card (26.dp radius, 15%->6% white glass gradient, 24% white hairline).
 */
@Composable
fun RoseGlassCard(
  modifier: Modifier = Modifier,
  cornerRadius: Dp = 26.dp,
  onClick: (() -> Unit)? = null,
  content: @Composable ColumnScope.() -> Unit,
) {
  val shape = RoundedCornerShape(cornerRadius)
  val glassBrush =
    remember {
      Brush.linearGradient(
        colors = listOf(GlassFillTop, GlassFillBottom),
      )
    }

  val clickModifier =
    if (onClick != null) {
      Modifier.clickable(
        interactionSource = remember { MutableInteractionSource() },
        indication = ripple(color = PureWhite.copy(alpha = 0.25f)),
        onClick = onClick,
      )
    } else {
      Modifier
    }

  Column(
    modifier =
      modifier
        .clip(shape)
        .background(glassBrush, shape)
        .border(BorderStroke(1.dp, GlassBorder), shape)
        .then(clickModifier),
    content = content,
  )
}

/**
 * Circular frosted glass icon button preserving a 48.dp minimum accessible touch target
 * while displaying a crisp 40.dp circular glass lens.
 */
@Composable
fun GlassCircleButton(
  icon: ImageVector,
  contentDescription: String,
  onClick: () -> Unit,
  modifier: Modifier = Modifier,
  visualSize: Dp = 40.dp,
  iconSize: Dp = 20.dp,
  tint: Color = PureWhite,
  backgroundColor: Color = GlassCircleFill,
  borderColor: Color = GlassBorder,
  testTag: String? = null,
) {
  val taggedModifier = if (testTag != null) modifier.testTag(testTag) else modifier
  Box(
    modifier =
      taggedModifier
        .minimumInteractiveComponentSize()
        .defaultMinSize(minWidth = 48.dp, minHeight = 48.dp)
        .clip(CircleShape)
        .clickable(
          interactionSource = remember { MutableInteractionSource() },
          indication = ripple(bounded = false, radius = 24.dp, color = PureWhite.copy(alpha = 0.28f)),
          role = Role.Button,
          onClick = onClick,
        )
        .semantics { this.contentDescription = contentDescription },
    contentAlignment = Alignment.Center,
  ) {
    Box(
      modifier =
        Modifier
          .size(visualSize)
          .clip(CircleShape)
          .background(backgroundColor, CircleShape)
          .border(BorderStroke(1.dp, borderColor), CircleShape),
      contentAlignment = Alignment.Center,
    ) {
      Icon(
        imageVector = icon,
        contentDescription = null,
        tint = tint,
        modifier = Modifier.size(iconSize),
      )
    }
  }
}

/**
 * Pure white active pill chip (with deep wine ink & subtle glow) vs translucent frosted inactive pill.
 */
@Composable
fun ActivePillChip(
  label: String,
  selected: Boolean,
  onClick: () -> Unit,
  modifier: Modifier = Modifier,
  leadingIcon: ImageVector? = null,
  testTag: String? = null,
) {
  val shape = CircleShape
  val bgColor by
    animateColorAsState(
      targetValue = if (selected) PureWhite else GlassPillInactive,
      animationSpec = tween(180),
      label = "pill_bg",
    )
  val textColor by
    animateColorAsState(
      targetValue = if (selected) DeepWineInk else PureWhite.copy(alpha = 0.94f),
      animationSpec = tween(180),
      label = "pill_text",
    )
  val borderColor = if (selected) PureWhite else GlassBorderSoft
  val taggedModifier = if (testTag != null) modifier.testTag(testTag) else modifier

  Box(
    modifier =
      taggedModifier
        .minimumInteractiveComponentSize()
        .defaultMinSize(minHeight = 48.dp)
        .clickable(
          interactionSource = remember { MutableInteractionSource() },
          indication = ripple(bounded = false, color = PureWhite.copy(alpha = 0.24f)),
          role = Role.Tab,
          onClick = onClick,
        ),
    contentAlignment = Alignment.Center,
  ) {
    Row(
      modifier =
        Modifier
          .then(
            if (selected) {
              Modifier.shadow(
                elevation = 10.dp,
                shape = shape,
                ambientColor = PureWhite.copy(alpha = 0.45f),
                spotColor = GlowCoralRose.copy(alpha = 0.55f),
              )
            } else {
              Modifier
            },
          )
          .clip(shape)
          .background(bgColor, shape)
          .border(BorderStroke(1.dp, borderColor), shape)
          .padding(horizontal = 15.dp, vertical = 9.dp),
      verticalAlignment = Alignment.CenterVertically,
      horizontalArrangement = Arrangement.spacedBy(6.dp),
    ) {
      if (leadingIcon != null) {
        Icon(
          imageVector = leadingIcon,
          contentDescription = null,
          tint = textColor,
          modifier = Modifier.size(15.dp),
        )
      }
      Text(
        text = label,
        style = MaterialTheme.typography.labelLarge,
        fontWeight = if (selected) FontWeight.Bold else FontWeight.Medium,
        color = textColor,
        maxLines = 1,
        softWrap = false,
      )
    }
  }
}

/**
 * 100% opaque layered rose-wine modal sheet container so modal text stays razor-sharp.
 */
@Composable
fun OpaqueRoseSheet(
  modifier: Modifier = Modifier,
  content: @Composable ColumnScope.() -> Unit,
) {
  val sheetShape = RoundedCornerShape(topStart = 32.dp, topEnd = 32.dp)
  Column(
    modifier =
      modifier
        .fillMaxWidth()
        .clip(sheetShape)
        .background(
          Brush.verticalGradient(
            colors = listOf(OpaqueSheetTop, OpaqueSheetMid, OpaqueSheetBottom),
          ),
          sheetShape,
        )
        .drawBehind {
          drawLine(
            color = GlassBorder,
            start = Offset(0f, 0.5f),
            end = Offset(size.width, 0.5f),
            strokeWidth = 2f,
          )
        }
        .border(BorderStroke(1.dp, GlassBorderSubtle), sheetShape)
        .navigationBarsPadding()
        .padding(horizontal = 20.dp, vertical = 14.dp),
  ) {
    // Handle pill
    Box(
      modifier =
        Modifier
          .align(Alignment.CenterHorizontally)
          .width(42.dp)
          .height(4.dp)
          .clip(CircleShape)
          .background(PureWhite.copy(alpha = 0.28f)),
    )
    Spacer(modifier = Modifier.height(14.dp))
    content()
  }
}

@Composable
fun StatusPill(
  status: String,
  modifier: Modifier = Modifier,
) {
  val (bg, border, text, label) =
    when (status.uppercase(Locale.ROOT)) {
      "RECEIVED" -> Quad(StatusReceivedBg, StatusReceivedBorder, StatusReceivedText, "Received")
      "FAILED" -> Quad(StatusFailedBg, StatusFailedBorder, StatusFailedText, "Failed")
      else -> Quad(StatusPendingBg, StatusPendingBorder, StatusPendingText, "Pending")
    }
  Box(
    modifier =
      modifier
        .clip(CircleShape)
        .background(bg, CircleShape)
        .border(BorderStroke(1.dp, border), CircleShape)
        .padding(horizontal = 9.dp, vertical = 3.dp),
    contentAlignment = Alignment.Center,
  ) {
    Text(
      text = label,
      style = MaterialTheme.typography.labelSmall,
      fontWeight = FontWeight.Bold,
      color = text,
      maxLines = 1,
      softWrap = false,
    )
  }
}

@Composable
fun ProfileBadgePill(
  profileKey: String,
  profileLabel: String,
  modifier: Modifier = Modifier,
) {
  val (bg, border, text) =
    when (profileKey) {
      "ISLAND" -> Triple(ProfileIslandTint, ProfileIslandBorder, ProfileIslandText)
      "DUAL_APP" -> Triple(ProfileDualTint, ProfileDualBorder, ProfileDualText)
      else -> Triple(GlassPillInactive, GlassBorderSoft, PureWhite.copy(alpha = 0.9f))
    }
  Box(
    modifier =
      modifier
        .clip(CircleShape)
        .background(bg, CircleShape)
        .border(BorderStroke(0.8.dp, border), CircleShape)
        .padding(horizontal = 8.dp, vertical = 2.dp),
    contentAlignment = Alignment.Center,
  ) {
    Text(
      text = profileLabel,
      style = MaterialTheme.typography.labelSmall,
      fontWeight = FontWeight.SemiBold,
      color = text,
      maxLines = 1,
      softWrap = false,
    )
  }
}

/**
 * Safely renders R.mipmap.ic_launcher as an ImageBitmap whether the underlying resource
 * is an adaptive XML icon or a user-supplied custom PNG icon.
 */
@Composable
fun ZafkielAppIcon(
  size: Dp,
  modifier: Modifier = Modifier,
  contentDescription: String? = stringResource(R.string.cd_app_logo),
) {
  val context = LocalContext.current
  val iconBitmap: ImageBitmap? =
    remember(context) {
      runCatching {
        val drawable =
          ResourcesCompat.getDrawable(context.resources, R.mipmap.ic_launcher, context.theme)
            ?: context.packageManager.getApplicationIcon(context.applicationInfo)
        drawable.toBitmap(width = 192, height = 192, config = Bitmap.Config.ARGB_8888).asImageBitmap()
      }.getOrNull()
    }

  if (iconBitmap != null) {
    Image(
      bitmap = iconBitmap,
      contentDescription = contentDescription,
      contentScale = ContentScale.Crop,
      modifier = modifier.size(size).clip(CircleShape),
    )
  } else {
    Box(
      modifier =
        modifier
          .size(size)
          .clip(CircleShape)
          .background(Brush.linearGradient(listOf(GlowCoralRose, RoseCanvasTop))),
      contentAlignment = Alignment.Center,
    ) {
      Text(
        text = "Z",
        style = MaterialTheme.typography.headlineMedium,
        fontWeight = FontWeight.ExtraBold,
        color = PureWhite,
      )
    }
  }
}

/**
 * Renders a cached badged app icon from MultiProfileAppScanner with a crisp monogram fallback.
 */
@Composable
fun AppBadgedIcon(
  bitmap: Bitmap?,
  appName: String,
  profileKey: String,
  size: Dp = 44.dp,
  modifier: Modifier = Modifier,
) {
  val imageBitmap = remember(bitmap) { bitmap?.asImageBitmap() }
  val shape = RoundedCornerShape(14.dp)

  Box(
    modifier =
      modifier
        .size(size)
        .clip(shape)
        .background(GlassCircleFill, shape)
        .border(BorderStroke(1.dp, GlassBorderSoft), shape),
    contentAlignment = Alignment.Center,
  ) {
    if (imageBitmap != null) {
      Image(
        bitmap = imageBitmap,
        contentDescription = appName,
        contentScale = ContentScale.Crop,
        modifier = Modifier.fillMaxSize().clip(shape),
      )
    } else {
      val initials =
        appName
          .trim()
          .split(" ")
          .filter { it.isNotBlank() }
          .take(2)
          .joinToString("") { it.first().uppercase() }
          .ifEmpty { "Z" }
      Text(
        text = initials,
        style = MaterialTheme.typography.titleSmall,
        fontWeight = FontWeight.Bold,
        color = PureWhite,
        maxLines = 1,
      )
    }

    if (profileKey == "DUAL_APP" && imageBitmap == null) {
      Box(
        modifier =
          Modifier
            .align(Alignment.BottomEnd)
            .padding(2.dp)
            .size(12.dp)
            .clip(CircleShape)
            .background(GlowPeachBlush)
            .border(BorderStroke(1.dp, DeepWineInk), CircleShape),
      )
    }
  }
}

enum class ZafkielTab(
  val labelRes: Int,
  val activeIcon: ImageVector,
  val inactiveIcon: ImageVector,
  val testTag: String,
) {
  HOME(R.string.tab_home, Icons.Rounded.Home, Icons.Outlined.Home, "nav_home"),
  APPS(R.string.tab_apps, Icons.Rounded.Apps, Icons.Outlined.Apps, "nav_apps"),
  LEDGER(R.string.tab_ledger, Icons.Rounded.ReceiptLong, Icons.Outlined.ReceiptLong, "nav_ledger"),
  VAULT(R.string.tab_vault, Icons.Rounded.Settings, Icons.Outlined.Settings, "nav_vault"),
}

/**
 * Detached floating pill bottom dock with 4 circular tab buttons and centered pure white glowing CTA.
 */
@Composable
fun ZafkielFloatingDock(
  selectedTab: ZafkielTab,
  onSelectTab: (ZafkielTab) -> Unit,
  onPrimaryAction: () -> Unit,
  modifier: Modifier = Modifier,
) {
  Box(
    modifier =
      modifier
        .fillMaxWidth()
        .navigationBarsPadding()
        .padding(horizontal = 14.dp, vertical = 14.dp),
    contentAlignment = Alignment.Center,
  ) {
    Row(
      modifier =
        Modifier
          .fillMaxWidth()
          .height(68.dp)
          .shadow(
            elevation = 18.dp,
            shape = CircleShape,
            ambientColor = DeepWineInk.copy(alpha = 0.6f),
            spotColor = GlowSoftRuby.copy(alpha = 0.25f),
          )
          .clip(CircleShape)
          .background(DockGlassBg, CircleShape)
          .border(BorderStroke(1.dp, GlassBorderSoft), CircleShape)
          .padding(horizontal = 10.dp),
      verticalAlignment = Alignment.CenterVertically,
      horizontalArrangement = Arrangement.SpaceBetween,
    ) {
      DockTabItem(
        tab = ZafkielTab.HOME,
        selected = selectedTab == ZafkielTab.HOME,
        onClick = { onSelectTab(ZafkielTab.HOME) },
        modifier = Modifier.weight(1f),
      )
      DockTabItem(
        tab = ZafkielTab.APPS,
        selected = selectedTab == ZafkielTab.APPS,
        onClick = { onSelectTab(ZafkielTab.APPS) },
        modifier = Modifier.weight(1f),
      )

      // Centered pure white glowing circular primary CTA button
      Box(
        modifier =
          Modifier
            .padding(horizontal = 4.dp)
            .size(52.dp)
            .testTag("dock_add_cta")
            .shadow(
              elevation = 16.dp,
              shape = CircleShape,
              ambientColor = PureWhite.copy(alpha = 0.7f),
              spotColor = GlowCoralRose.copy(alpha = 0.8f),
            )
            .clip(CircleShape)
            .background(PureWhite, CircleShape)
            .clickable(
              interactionSource = remember { MutableInteractionSource() },
              indication = ripple(color = DeepWineInk.copy(alpha = 0.2f)),
              role = Role.Button,
              onClick = onPrimaryAction,
            )
            .semantics { contentDescription = "Log withdrawal" },
        contentAlignment = Alignment.Center,
      ) {
        Icon(
          imageVector = Icons.Rounded.AutoAwesome,
          contentDescription = null,
          tint = DeepWineInk,
          modifier = Modifier.size(22.dp),
        )
        Icon(
          imageVector = Icons.Rounded.Add,
          contentDescription = null,
          tint = DeepWineInk,
          modifier = Modifier.align(Alignment.TopEnd).padding(9.dp).size(12.dp),
        )
      }

      DockTabItem(
        tab = ZafkielTab.LEDGER,
        selected = selectedTab == ZafkielTab.LEDGER,
        onClick = { onSelectTab(ZafkielTab.LEDGER) },
        modifier = Modifier.weight(1f),
      )
      DockTabItem(
        tab = ZafkielTab.VAULT,
        selected = selectedTab == ZafkielTab.VAULT,
        onClick = { onSelectTab(ZafkielTab.VAULT) },
        modifier = Modifier.weight(1f),
      )
    }
  }
}

@Composable
private fun DockTabItem(
  tab: ZafkielTab,
  selected: Boolean,
  onClick: () -> Unit,
  modifier: Modifier = Modifier,
) {
  val label = stringResource(tab.labelRes)
  val bgColor by
    animateColorAsState(
      targetValue = if (selected) PureWhite.copy(alpha = 0.2f) else Color.Transparent,
      animationSpec = tween(180),
      label = "dock_tab_bg",
    )
  val tint by
    animateColorAsState(
      targetValue = if (selected) PureWhite else PureWhite.copy(alpha = 0.68f),
      animationSpec = tween(180),
      label = "dock_tab_tint",
    )

  Box(
    modifier =
      modifier
        .height(52.dp)
        .testTag(tab.testTag)
        .clip(CircleShape)
        .clickable(
          interactionSource = remember { MutableInteractionSource() },
          indication = ripple(bounded = false, radius = 26.dp, color = PureWhite.copy(alpha = 0.2f)),
          role = Role.Tab,
          onClick = onClick,
        )
        .semantics { contentDescription = label },
    contentAlignment = Alignment.Center,
  ) {
    Column(
      modifier =
        Modifier
          .clip(CircleShape)
          .background(bgColor, CircleShape)
          .padding(horizontal = 12.dp, vertical = 5.dp),
      horizontalAlignment = Alignment.CenterHorizontally,
      verticalArrangement = Arrangement.Center,
    ) {
      Icon(
        imageVector = if (selected) tab.activeIcon else tab.inactiveIcon,
        contentDescription = null,
        tint = tint,
        modifier = Modifier.size(20.dp),
      )
      Spacer(modifier = Modifier.height(1.dp))
      Text(
        text = label,
        style = MaterialTheme.typography.labelSmall.copy(fontSize = 10.sp),
        fontWeight = if (selected) FontWeight.Bold else FontWeight.Medium,
        color = tint,
        maxLines = 1,
        softWrap = false,
        overflow = TextOverflow.Ellipsis,
      )
    }
  }
}

@Composable
fun ScrollablePillRow(
  modifier: Modifier = Modifier,
  content: @Composable androidx.compose.foundation.layout.RowScope.() -> Unit,
) {
  Row(
    modifier =
      modifier
        .fillMaxWidth()
        .horizontalScroll(rememberScrollState())
        .padding(horizontal = 16.dp),
    horizontalArrangement = Arrangement.spacedBy(8.dp),
    verticalAlignment = Alignment.CenterVertically,
    content = content,
  )
}

fun formatRupees(amount: Double): String {
  val format = NumberFormat.getNumberInstance(Locale("en", "IN"))
  format.maximumFractionDigits = if (amount % 1.0 == 0.0) 0 else 2
  format.minimumFractionDigits = 0
  return "₹${format.format(amount)}"
}

private data class Quad<A, B, C, D>(val first: A, val second: B, val third: C, val fourth: D)
