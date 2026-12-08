package com.example.ui.components

import android.graphics.Bitmap
import androidx.compose.animation.core.Animatable
import androidx.compose.animation.core.FastOutSlowInEasing
import androidx.compose.animation.core.Spring
import androidx.compose.animation.core.spring
import androidx.compose.animation.core.tween
import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.runtime.Composable
import androidx.compose.runtime.Immutable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.key
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberUpdatedState
import androidx.compose.runtime.setValue
import androidx.compose.ui.Modifier
import androidx.compose.ui.MotionDurationScale
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.TransformOrigin
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.ui.platform.testTag
import com.example.model.DiscTransitionStyle
import kotlinx.coroutines.withContext

private object ActiveMotionDurationScale : MotionDurationScale {
  override val scaleFactor: Float = 1f
}

@Immutable
data class DiscStageSnapshot(
  val trackKey: String,
  val title: String,
  val artist: String,
  val albumArt: Bitmap?,
)

/**
 * 60fps spring-driven track transition container supporting:
 * - PAGE_TURN: 3D vertical-axis rotationY book page flip with cameraDistance, shadow & fade
 *   (Next flips left, Previous flips right)
 * - SLIDE: Smooth horizontal slide with fade
 *
 * Updates to artwork for the SAME trackKey (such as an online HD cover upgrade) update the
 * active snapshot in-place without re-triggering the page-turn flip.
 */
@Composable
fun DiscPageTurnContainer(
  snapshot: DiscStageSnapshot,
  direction: Int,
  transitionStyle: DiscTransitionStyle,
  modifier: Modifier = Modifier,
  content: @Composable (slotSnapshot: DiscStageSnapshot, isOutgoing: Boolean) -> Unit,
) {
  var currentSnapshot by remember { mutableStateOf(snapshot) }
  var outgoingSnapshot by remember { mutableStateOf<DiscStageSnapshot?>(null) }
  var activeDirection by remember { mutableIntStateOf(if (direction < 0) -1 else 1) }
  val progressAnim = remember { Animatable(1f) }

  val latestSnapshot by rememberUpdatedState(snapshot)
  val latestDirection by rememberUpdatedState(direction)

  LaunchedEffect(snapshot) {
    if (snapshot.trackKey == currentSnapshot.trackKey && snapshot != currentSnapshot) {
      // Same track (e.g., HD cover crossfade or metadata refinement): update in-place
      currentSnapshot = snapshot
    }
  }

  LaunchedEffect(snapshot.trackKey) {
    val target = latestSnapshot
    if (target.trackKey != currentSnapshot.trackKey) {
      outgoingSnapshot = currentSnapshot
      currentSnapshot = target
      activeDirection = if (latestDirection < 0) -1 else 1
      val systemScale = coroutineContext[MotionDurationScale]?.scaleFactor ?: 1f
      withContext(ActiveMotionDurationScale) {
        progressAnim.snapTo(0f)
        val spec =
          if (systemScale <= 0.01f) {
            tween<Float>(durationMillis = 260, easing = FastOutSlowInEasing)
          } else {
            spring(
              dampingRatio = 0.86f,
              stiffness = Spring.StiffnessMediumLow,
            )
          }
        progressAnim.animateTo(
          targetValue = 1f,
          animationSpec = spec,
        )
      }
      outgoingSnapshot = null
    }
  }

  val p = progressAnim.value
  val isAnimating = outgoingSnapshot != null && p < 0.999f

  Box(modifier = modifier) {
    // Outgoing stage (renders flipping away with subtle shadow)
    val exiting = outgoingSnapshot
    if (isAnimating && exiting != null) {
      key("outgoing_${exiting.trackKey}") {
        Box(
          modifier =
            Modifier
              .fillMaxSize()
              .testTag("disc_transition_outgoing")
              .graphicsLayer {
                when (transitionStyle) {
                  DiscTransitionStyle.PAGE_TURN -> {
                    cameraDistance = 12f
                    if (activeDirection >= 0) {
                      transformOrigin = TransformOrigin(0.06f, 0.5f)
                      rotationY = -p * 86f
                      translationX = -p * size.width * 0.14f
                    } else {
                      transformOrigin = TransformOrigin(0.94f, 0.5f)
                      rotationY = p * 86f
                      translationX = p * size.width * 0.14f
                    }
                    alpha = (1f - p * 1.15f).coerceIn(0f, 1f)
                  }

                  DiscTransitionStyle.SLIDE -> {
                    translationX =
                      if (activeDirection >= 0) -p * size.width * 0.52f
                      else p * size.width * 0.52f
                    alpha = (1f - p).coerceIn(0f, 1f)
                  }
                }
              }
        ) {
          content(exiting, true)
          if (transitionStyle == DiscTransitionStyle.PAGE_TURN) {
            Box(
              modifier =
                Modifier
                  .fillMaxSize()
                  .background(Color.Black.copy(alpha = (p * 0.34f).coerceIn(0f, 0.34f)))
            )
          }
        }
      }
    }

    // Incoming / active stage
    key("active_${currentSnapshot.trackKey}") {
      Box(
        modifier =
          Modifier
            .fillMaxSize()
            .testTag("disc_transition_active")
            .then(
              if (isAnimating) {
                Modifier.graphicsLayer {
                  when (transitionStyle) {
                    DiscTransitionStyle.PAGE_TURN -> {
                      cameraDistance = 12f
                      if (activeDirection >= 0) {
                        transformOrigin = TransformOrigin(0.94f, 0.5f)
                        rotationY = (1f - p) * 54f
                        translationX = (1f - p) * size.width * 0.22f
                      } else {
                        transformOrigin = TransformOrigin(0.06f, 0.5f)
                        rotationY = -(1f - p) * 54f
                        translationX = -(1f - p) * size.width * 0.22f
                      }
                      alpha = (p * 1.38f).coerceIn(0f, 1f)
                    }

                    DiscTransitionStyle.SLIDE -> {
                      translationX =
                        if (activeDirection >= 0) (1f - p) * size.width * 0.52f
                        else -(1f - p) * size.width * 0.52f
                      alpha = p.coerceIn(0f, 1f)
                    }
                  }
                }
              } else {
                Modifier
              }
            )
      ) {
        content(currentSnapshot, false)
        if (isAnimating && transitionStyle == DiscTransitionStyle.PAGE_TURN) {
          val shadowAlpha = ((1f - p) * 0.22f).coerceIn(0f, 0.22f)
          if (shadowAlpha > 0.005f) {
            Box(
              modifier =
                Modifier
                  .fillMaxSize()
                  .background(Color.Black.copy(alpha = shadowAlpha))
            )
          }
        }
      }
    }
  }
}
