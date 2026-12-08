package com.example.ui.components

import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.navigationBarsPadding
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.CheckCircle
import androidx.compose.material3.BottomSheetDefaults
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.ModalBottomSheet
import androidx.compose.material3.Text
import androidx.compose.material3.rememberModalBottomSheetState
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import com.example.R
import com.example.model.TurntableTheme
import com.example.ui.theme.LocalTurntablePalette
import com.example.ui.theme.paletteFor

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun ThemePickerSheet(
  selectedTheme: TurntableTheme,
  onSelectTheme: (TurntableTheme) -> Unit,
  onDismiss: () -> Unit,
) {
  val activePalette = LocalTurntablePalette.current
  val isEink = activePalette.isEink
  val sheetState = rememberModalBottomSheetState(skipPartiallyExpanded = true)

  ModalBottomSheet(
    onDismissRequest = onDismiss,
    sheetState = sheetState,
    shape =
      if (isEink) RoundedCornerShape(topStart = 2.dp, topEnd = 2.dp)
      else BottomSheetDefaults.ExpandedShape,
    tonalElevation = 0.dp,
    containerColor = activePalette.cardSurface,
    contentColor = activePalette.primaryText,
  ) {
    Column(
      modifier =
        Modifier
          .fillMaxWidth()
          .navigationBarsPadding()
          .verticalScroll(rememberScrollState())
          .padding(horizontal = 20.dp)
          .padding(bottom = 24.dp),
      verticalArrangement = Arrangement.spacedBy(12.dp),
    ) {
      Text(
        text = stringResource(R.string.themes_sheet_title),
        style = MaterialTheme.typography.headlineMedium,
        color = activePalette.primaryText,
      )
      Text(
        text = stringResource(R.string.themes_sheet_subtitle),
        style = MaterialTheme.typography.bodyMedium,
        color = activePalette.secondaryText,
      )

      Spacer(modifier = Modifier.height(4.dp))

      val rowCorner = if (isEink) 2.dp else 18.dp
      TurntableTheme.entries.forEach { theme ->
        val themePalette = paletteFor(theme)
        val isSelected = theme == selectedTheme
        val borderColor = if (isSelected) activePalette.accent else activePalette.cardBorder
        val rowShape = RoundedCornerShape(rowCorner)
        val swatchCorner = if (isEink || themePalette.isEink) 2.dp else 14.dp
        val swatchShape = RoundedCornerShape(swatchCorner)

        Row(
          modifier =
            Modifier
              .fillMaxWidth()
              .clip(rowShape)
              .background(
                if (isSelected) activePalette.cardSurfaceElevated else activePalette.studioBackgroundBottom
              )
              .border(
                width = if (isSelected) 2.dp else if (isEink) 1.5.dp else 1.dp,
                color = borderColor,
                shape = rowShape,
              )
              .clickable {
                onSelectTheme(theme)
                onDismiss()
              }
              .padding(horizontal = 16.dp, vertical = 14.dp)
              .testTag("theme_option_${theme.id}"),
          verticalAlignment = Alignment.CenterVertically,
          horizontalArrangement = Arrangement.spacedBy(14.dp),
        ) {
          // Flat studio paper/color + vinyl disc swatch
          Box(
            modifier =
              Modifier
                .size(48.dp)
                .clip(swatchShape)
                .background(themePalette.studioBackground)
                .border(1.5.dp, themePalette.cardBorder, swatchShape),
            contentAlignment = Alignment.Center,
          ) {
            Box(
              modifier =
                Modifier
                  .size(26.dp)
                  .clip(CircleShape)
                  .background(
                    when {
                      themePalette.isEink && !themePalette.isLightTheme -> Color(0xFF0E0E0D)
                      themePalette.isEink -> Color(0xFF1A1A1A)
                      else -> Color(0xFF101012)
                    }
                  )
                  .then(
                    if (themePalette.isEink && !themePalette.isLightTheme) {
                      Modifier.border(1.2.dp, themePalette.cardBorder, CircleShape)
                    } else {
                      Modifier
                    }
                  ),
              contentAlignment = Alignment.Center,
            ) {
              Box(
                modifier =
                  Modifier
                    .size(10.dp)
                    .clip(CircleShape)
                    .background(if (themePalette.isEink) themePalette.paperLabelBg else themePalette.accent)
                    .then(
                      if (themePalette.isEink) Modifier.border(1.dp, Color(0xFF1A1A1A), CircleShape)
                      else Modifier
                    )
              )
            }
          }

          Column(modifier = Modifier.weight(1f), verticalArrangement = Arrangement.spacedBy(2.dp)) {
            Text(
              text = stringResource(theme.titleRes),
              style = MaterialTheme.typography.titleMedium,
              fontWeight = if (isEink) FontWeight.Bold else FontWeight.SemiBold,
              color = activePalette.primaryText,
            )
            Text(
              text = stringResource(theme.descriptionRes),
              style = MaterialTheme.typography.bodyMedium,
              color = activePalette.secondaryText,
            )
          }

          if (isSelected) {
            Icon(
              imageVector = Icons.Default.CheckCircle,
              contentDescription = null,
              tint = activePalette.accent,
              modifier = Modifier.size(24.dp),
            )
          }
        }
      }
    }
  }
}
