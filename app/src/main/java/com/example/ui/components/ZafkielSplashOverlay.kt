package com.example.ui.components

import androidx.compose.animation.core.Animatable
import androidx.compose.animation.core.FastOutSlowInEasing
import androidx.compose.animation.core.LinearEasing
import androidx.compose.animation.core.Spring
import androidx.compose.animation.core.spring
import androidx.compose.animation.core.tween
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.Canvas
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.interaction.MutableInteractionSource
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.defaultMinSize
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.navigationBarsPadding
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.statusBarsPadding
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.material3.minimumInteractiveComponentSize
import androidx.compose.material3.ripple
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.key
import androidx.compose.runtime.remember
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.alpha
import androidx.compose.ui.draw.clip
import androidx.compose.ui.draw.shadow
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Size
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.PathEffect
import androidx.compose.ui.graphics.StrokeCap
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.graphics.drawscope.rotate
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.ui.platform.LocalDensity
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.example.R
import com.example.ui.theme.GlassBorder
import com.example.ui.theme.GlassFillTop
import com.example.ui.theme.GlowCoralRose
import com.example.ui.theme.GlowPeachBlush
import com.example.ui.theme.LocalReduceMotion
import com.example.ui.theme.MutedRoseText
import com.example.ui.theme.PureWhite
import com.example.ui.theme.SoftRoseWhite
import kotlinx.coroutines.delay
import kotlinx.coroutines.launch

/**
 * Non-blocking cold-start orbital frosted halo splash overlay (~2300ms).
 * Keyed by [replayTrigger] so every replay cleanly resets animations from frame 0.
 */
@Composable
fun ZafkielSplashOverlay(
  replayTrigger: Int,
  onFinished: () -> Unit,
  modifier: Modifier = Modifier,
) {
  key(replayTrigger) {
    SplashContent(onFinished = onFinished, modifier = modifier)
  }
}

@Composable
private fun SplashContent(
  onFinished: () -> Unit,
  modifier: Modifier = Modifier,
) {
  val reduceMotion = LocalReduceMotion.current
  val density = LocalDensity.current.density

  val progress = remember { Animatable(0f) }
  val outerOrbitAngle = remember { Animatable(0f) }
  val innerOrbitAngle = remember { Animatable(0f) }
  val iconScale = remember { Animatable(if (reduceMotion) 1f else 0.55f) }
  val iconTiltY = remember { Animatable(if (reduceMotion) 0f else -22f) }
  val welcomeAlpha = remember { Animatable(if (reduceMotion) 1f else 0f) }
  val taglineAlpha = remember { Animatable(if (reduceMotion) 1f else 0f) }
  val taglineTracking = remember { Animatable(if (reduceMotion) 0.8f else 4.2f) }
  val shimmerShift = remember { Animatable(-1f) }
  val overlayAlpha = remember { Animatable(1f) }

  val titleChars = remember { "Zafkiel".toList() }
  val charProgress = remember { titleChars.map { Animatable(if (reduceMotion) 1f else 0f) } }

  LaunchedEffect(Unit) {
    if (reduceMotion) {
      progress.animateTo(1f, animationSpec = tween(durationMillis = 850, easing = LinearEasing))
      overlayAlpha.animateTo(0f, animationSpec = tween(durationMillis = 180))
      onFinished()
      return@LaunchedEffect
    }

    // Orbit rings spin smoothly throughout the 2300ms splash
    launch {
      outerOrbitAngle.animateTo(
        targetValue = 300f,
        animationSpec = tween(durationMillis = 2300, easing = LinearEasing),
      )
    }
    launch {
      innerOrbitAngle.animateTo(
        targetValue = -220f,
        animationSpec = tween(durationMillis = 2300, easing = LinearEasing),
      )
    }
    launch {
      progress.animateTo(
        targetValue = 1f,
        animationSpec = tween(durationMillis = 2150, easing = FastOutSlowInEasing),
      )
    }

    // Icon spring pop + 3D rotationY settle
    launch {
      iconScale.animateTo(
        targetValue = 1f,
        animationSpec =
          spring(dampingRatio = Spring.DampingRatioMediumBouncy, stiffness = Spring.StiffnessLow),
      )
    }
    launch {
      iconTiltY.animateTo(
        targetValue = 0f,
        animationSpec = tween(durationMillis = 880, easing = FastOutSlowInEasing),
      )
    }

    // "Welcome to" fade-in
    launch {
      delay(160)
      welcomeAlpha.animateTo(1f, animationSpec = tween(durationMillis = 480))
    }

    // Staggered letter-by-letter 3D spring reveal on "Zafkiel" (~50ms stagger)
    launch {
      delay(280)
      charProgress.forEachIndexed { index, anim ->
        launch {
          delay(index * 52L)
          anim.animateTo(
            targetValue = 1f,
            animationSpec =
              spring(
                dampingRatio = 0.62f,
                stiffness = Spring.StiffnessMediumLow,
              ),
          )
        }
      }
    }

    // Warm white/rose shimmer sweep across title
    launch {
      delay(700)
      shimmerShift.animateTo(
        targetValue = 2.2f,
        animationSpec = tween(durationMillis = 980, easing = FastOutSlowInEasing),
      )
    }

    // "Earning & Payout Hub" fade-expand
    launch {
      delay(760)
      launch { taglineAlpha.animateTo(1f, animationSpec = tween(durationMillis = 520)) }
      launch {
        taglineTracking.animateTo(
          targetValue = 0.9f,
          animationSpec = tween(durationMillis = 620, easing = FastOutSlowInEasing),
        )
      }
    }

    delay(2120)
    overlayAlpha.animateTo(0f, animationSpec = tween(durationMillis = 260, easing = FastOutSlowInEasing))
    onFinished()
  }

  RoseGlassBackground(
    modifier =
      modifier
        .fillMaxSize()
        .graphicsLayer { alpha = overlayAlpha.value }
        .clickable(
          interactionSource = remember { MutableInteractionSource() },
          indication = null,
          onClick = {},
        )
        .testTag("zafkiel_splash_overlay"),
  ) {
    Column(
      modifier =
        Modifier
          .fillMaxSize()
          .statusBarsPadding()
          .navigationBarsPadding()
          .padding(horizontal = 24.dp, vertical = 20.dp),
      horizontalAlignment = Alignment.CenterHorizontally,
      verticalArrangement = Arrangement.SpaceBetween,
    ) {
      Spacer(modifier = Modifier.height(16.dp))

      // Center Orbital Frosted Halo Frame + Titles
      Column(
        horizontalAlignment = Alignment.CenterHorizontally,
        verticalArrangement = Arrangement.Center,
      ) {
        Box(
          modifier = Modifier.size(196.dp),
          contentAlignment = Alignment.Center,
        ) {
          // Orbital halo rings
          Canvas(modifier = Modifier.fillMaxSize()) {
            val center = Offset(size.width / 2f, size.height / 2f)
            val outerRadius = size.minDimension * 0.48f
            val innerRadius = size.minDimension * 0.39f

            // Translucent circular glass outer track
            drawCircle(
              color = PureWhite.copy(alpha = 0.14f),
              radius = outerRadius,
              center = center,
              style = Stroke(width = 1.6.dp.toPx()),
            )

            // Rotating luminous white/rose light arc
            rotate(degrees = outerOrbitAngle.value, pivot = center) {
              drawArc(
                brush =
                  Brush.sweepGradient(
                    colors =
                      listOf(
                        Color.Transparent,
                        GlowCoralRose.copy(alpha = 0.55f),
                        PureWhite,
                        GlowPeachBlush.copy(alpha = 0.7f),
                        Color.Transparent,
                      ),
                    center = center,
                  ),
                startAngle = 0f,
                sweepAngle = 210f,
                useCenter = false,
                topLeft = Offset(center.x - outerRadius, center.y - outerRadius),
                size = Size(outerRadius * 2f, outerRadius * 2f),
                style = Stroke(width = 3.2.dp.toPx(), cap = StrokeCap.Round),
              )
            }

            // Counter-rotating subtle dashed inner ring
            rotate(degrees = innerOrbitAngle.value, pivot = center) {
              drawCircle(
                color = PureWhite.copy(alpha = 0.32f),
                radius = innerRadius,
                center = center,
                style =
                  Stroke(
                    width = 1.2.dp.toPx(),
                    pathEffect = PathEffect.dashPathEffect(floatArrayOf(12f, 14f), 0f),
                  ),
              )
            }

            // Soft inner aura behind icon
            drawCircle(
              brush =
                Brush.radialGradient(
                  colors = listOf(GlowCoralRose.copy(alpha = 0.34f), Color.Transparent),
                  center = center,
                  radius = innerRadius * 0.96f,
                ),
              radius = innerRadius * 0.96f,
              center = center,
            )
          }

          // Circular glowing frosted container rendering R.mipmap.ic_launcher
          Box(
            modifier =
              Modifier
                .size(116.dp)
                .graphicsLayer {
                  scaleX = iconScale.value
                  scaleY = iconScale.value
                  rotationY = iconTiltY.value
                  cameraDistance = 14f * density
                }
                .shadow(
                  elevation = 22.dp,
                  shape = CircleShape,
                  ambientColor = GlowCoralRose.copy(alpha = 0.65f),
                  spotColor = PureWhite.copy(alpha = 0.5f),
                )
                .clip(CircleShape)
                .background(GlassFillTop, CircleShape)
                .border(BorderStroke(1.5.dp, GlassBorder), CircleShape)
                .padding(8.dp),
            contentAlignment = Alignment.Center,
          ) {
            ZafkielAppIcon(size = 100.dp)
          }
        }

        Spacer(modifier = Modifier.height(26.dp))

        Text(
          text = stringResource(R.string.splash_welcome),
          style = MaterialTheme.typography.titleMedium,
          color = SoftRoseWhite.copy(alpha = 0.85f),
          letterSpacing = 1.2.sp,
          modifier = Modifier.alpha(welcomeAlpha.value),
        )

        Spacer(modifier = Modifier.height(6.dp))

        // Staggered letter-by-letter 3D spring reveal on "Zafkiel" with shimmer sweep
        val shimmerBrush =
          Brush.linearGradient(
            colors = listOf(PureWhite, GlowCoralRose.copy(alpha = 0.92f), PureWhite, GlowPeachBlush),
            start = Offset(shimmerShift.value * 240f, 0f),
            end = Offset((shimmerShift.value + 0.9f) * 240f, 120f),
          )
        Row(
          verticalAlignment = Alignment.CenterVertically,
          horizontalArrangement = Arrangement.Center,
        ) {
          titleChars.forEachIndexed { idx, ch ->
            val p = charProgress[idx].value
            val clampedAlpha = p.coerceIn(0f, 1f)
            val charStyle =
              if (reduceMotion) {
                MaterialTheme.typography.displayLarge.copy(
                  fontSize = 48.sp,
                  fontWeight = FontWeight.ExtraBold,
                  color = PureWhite,
                )
              } else {
                MaterialTheme.typography.displayLarge.copy(
                  fontSize = 48.sp,
                  fontWeight = FontWeight.ExtraBold,
                  brush = shimmerBrush,
                )
              }
            Text(
              text = ch.toString(),
              style = charStyle,
              modifier =
                Modifier.graphicsLayer {
                  alpha = clampedAlpha
                  translationY = (1f - p) * 28f * density
                  val scale = 0.72f + 0.28f * p
                  scaleX = scale
                  scaleY = scale
                  rotationX = (1f - p) * 48f
                  cameraDistance = 12f * density
                },
            )
          }
        }

        Spacer(modifier = Modifier.height(8.dp))

        Text(
          text = stringResource(R.string.splash_tagline),
          style = MaterialTheme.typography.bodyLarge,
          color = MutedRoseText,
          letterSpacing = taglineTracking.value.sp,
          modifier = Modifier.alpha(taglineAlpha.value),
        )
      }

      // Bottom Footer: thin glowing progress bar + "MAIN SPACE • ISLAND" + "Skip"
      Column(
        modifier = Modifier.fillMaxWidth().padding(bottom = 8.dp),
        verticalArrangement = Arrangement.spacedBy(10.dp),
      ) {
        Box(
          modifier =
            Modifier
              .fillMaxWidth()
              .height(3.dp)
              .clip(CircleShape)
              .background(PureWhite.copy(alpha = 0.16f)),
        ) {
          Box(
            modifier =
              Modifier
                .fillMaxWidth(progress.value.coerceIn(0f, 1f))
                .height(3.dp)
                .clip(CircleShape)
                .background(
                  Brush.horizontalGradient(
                    colors = listOf(GlowCoralRose, PureWhite, GlowPeachBlush),
                  ),
                ),
          )
        }

        Row(
          modifier = Modifier.fillMaxWidth(),
          verticalAlignment = Alignment.CenterVertically,
          horizontalArrangement = Arrangement.SpaceBetween,
        ) {
          Text(
            text = stringResource(R.string.space_subtitle),
            style = MaterialTheme.typography.labelSmall,
            color = MutedRoseText.copy(alpha = 0.9f),
            letterSpacing = 1.4.sp,
          )
          Box(
            modifier =
              Modifier
                .minimumInteractiveComponentSize()
                .defaultMinSize(minWidth = 56.dp, minHeight = 48.dp)
                .testTag("splash_skip_button")
                .clip(CircleShape)
                .clickable(
                  interactionSource = remember { MutableInteractionSource() },
                  indication = ripple(bounded = false, color = PureWhite.copy(alpha = 0.3f)),
                  onClick = onFinished,
                ),
            contentAlignment = Alignment.CenterEnd,
          ) {
            Text(
              text = stringResource(R.string.splash_skip),
              style = MaterialTheme.typography.labelLarge,
              color = PureWhite,
              fontWeight = FontWeight.SemiBold,
            )
          }
        }
      }
    }
  }
}
