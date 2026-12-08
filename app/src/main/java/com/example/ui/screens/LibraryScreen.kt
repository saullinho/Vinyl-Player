package com.example.ui.screens

import android.graphics.Bitmap
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.Image
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.navigationBarsPadding
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.statusBarsPadding
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.layout.widthIn
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.LazyRow
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.ArrowBack
import androidx.compose.material.icons.filled.Close
import androidx.compose.material.icons.filled.Folder
import androidx.compose.material.icons.filled.GraphicEq
import androidx.compose.material.icons.filled.LibraryMusic
import androidx.compose.material.icons.filled.MusicNote
import androidx.compose.material.icons.filled.Pause
import androidx.compose.material.icons.filled.PlayArrow
import androidx.compose.material.icons.filled.Refresh
import androidx.compose.material.icons.filled.Search
import androidx.compose.material.icons.filled.Settings
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.FilterChip
import androidx.compose.material3.FilterChipDefaults
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.OutlinedTextFieldDefaults
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.produceState
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.asImageBitmap
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import com.example.R
import com.example.model.AudioTrackItem
import com.example.ui.VinylPlayerUiState
import com.example.ui.components.EinkPaperTextureOverlay
import com.example.ui.components.einkColorEpaperColorFilter
import com.example.ui.formatDuration
import com.example.ui.theme.LocalTurntablePalette

@Composable
fun LibraryScreen(
  uiState: VinylPlayerUiState,
  permissionDeniedBefore: Boolean,
  onBack: () -> Unit,
  onRequestPermission: () -> Unit,
  onOpenSettings: () -> Unit,
  onRefresh: () -> Unit,
  onSearchQueryChange: (String) -> Unit,
  onSelectFolder: (String?) -> Unit,
  onTrackClick: (AudioTrackItem) -> Unit,
  onTogglePlayPause: () -> Unit,
  loadTrackArtwork: suspend (AudioTrackItem) -> Bitmap?,
) {
  val palette = LocalTurntablePalette.current

  Box(
    modifier =
      Modifier
        .fillMaxSize()
        .background(
          Brush.verticalGradient(
            colors = listOf(palette.studioBackground, palette.studioBackgroundBottom)
          )
        ),
    contentAlignment = Alignment.TopCenter,
  ) {
    if (palette.isEink) {
      EinkPaperTextureOverlay(
        isDark = !palette.isLightTheme,
        modifier = Modifier.fillMaxSize(),
      )
    }
    Column(
      modifier =
        Modifier
          .widthIn(max = 760.dp)
          .fillMaxSize()
          .statusBarsPadding()
          .navigationBarsPadding()
    ) {
      // Top Bar
      Row(
        modifier = Modifier.fillMaxWidth().padding(horizontal = 12.dp, vertical = 10.dp),
        verticalAlignment = Alignment.CenterVertically,
      ) {
        IconButton(
          onClick = onBack,
          modifier = Modifier.size(48.dp).testTag("library_back_button"),
        ) {
          Icon(
            imageVector = Icons.AutoMirrored.Filled.ArrowBack,
            contentDescription = stringResource(R.string.cd_navigate_back),
            tint = palette.primaryText,
          )
        }

        Column(modifier = Modifier.weight(1f).padding(horizontal = 6.dp)) {
          Text(
            text = stringResource(R.string.library_title),
            style = MaterialTheme.typography.headlineMedium,
            color = palette.primaryText,
          )
          if (uiState.hasAudioPermission) {
            val countText =
              if (uiState.filteredTracks.size == 1) {
                stringResource(R.string.library_single_track)
              } else {
                stringResource(R.string.library_tracks_count, uiState.filteredTracks.size)
              }
            Text(
              text = countText,
              style = MaterialTheme.typography.labelMedium,
              color = palette.secondaryText,
            )
          }
        }

        if (uiState.hasAudioPermission) {
          IconButton(
            onClick = onRefresh,
            modifier = Modifier.size(48.dp).testTag("library_refresh_button"),
          ) {
            Icon(
              imageVector = Icons.Default.Refresh,
              contentDescription = stringResource(R.string.library_refresh),
              tint = palette.primaryText,
            )
          }
        }
      }

      if (!uiState.hasAudioPermission) {
        PermissionGateCard(
          permissionDeniedBefore = permissionDeniedBefore,
          onRequestPermission = onRequestPermission,
          onOpenSettings = onOpenSettings,
          modifier = Modifier.weight(1f).fillMaxWidth(),
        )
      } else {
        // Search Input
        OutlinedTextField(
          value = uiState.searchQuery,
          onValueChange = onSearchQueryChange,
          singleLine = true,
          placeholder = {
            Text(
              text = stringResource(R.string.library_search_hint),
              color = palette.secondaryText,
            )
          },
          leadingIcon = {
            Icon(
              imageVector = Icons.Default.Search,
              contentDescription = null,
              tint = palette.secondaryText,
            )
          },
          trailingIcon = {
            if (uiState.searchQuery.isNotEmpty()) {
              IconButton(
                onClick = { onSearchQueryChange("") },
                modifier = Modifier.testTag("library_clear_search_button"),
              ) {
                Icon(
                  imageVector = Icons.Default.Close,
                  contentDescription = stringResource(R.string.cd_clear_search),
                  tint = palette.secondaryText,
                )
              }
            }
          },
          shape = RoundedCornerShape(16.dp),
          colors =
            OutlinedTextFieldDefaults.colors(
              focusedContainerColor = palette.cardSurface,
              unfocusedContainerColor = palette.cardSurface,
              focusedBorderColor = palette.accent,
              unfocusedBorderColor = palette.cardBorder,
              focusedTextColor = palette.primaryText,
              unfocusedTextColor = palette.primaryText,
              cursorColor = palette.accent,
            ),
          modifier =
            Modifier
              .fillMaxWidth()
              .padding(horizontal = 16.dp)
              .testTag("library_search_input"),
        )

        // Folder Filter Chips
        if (uiState.folders.isNotEmpty()) {
          LazyRow(
            contentPadding = PaddingValues(horizontal = 16.dp, vertical = 10.dp),
            horizontalArrangement = Arrangement.spacedBy(8.dp),
          ) {
            item(key = "all_folders") {
              val selected = uiState.selectedFolderPath == null
              FilterChip(
                selected = selected,
                onClick = { onSelectFolder(null) },
                label = {
                  Text(
                    text = stringResource(R.string.library_all_folders),
                    style = MaterialTheme.typography.labelLarge,
                  )
                },
                colors =
                  FilterChipDefaults.filterChipColors(
                    containerColor = palette.cardSurface,
                    labelColor = palette.secondaryText,
                    selectedContainerColor = palette.accent,
                    selectedLabelColor = palette.onAccent,
                  ),
                border =
                  FilterChipDefaults.filterChipBorder(
                    enabled = true,
                    selected = selected,
                    borderColor = palette.cardBorder,
                    selectedBorderColor = palette.accent,
                  ),
                modifier = Modifier.height(40.dp).testTag("folder_chip_all"),
              )
            }

            items(uiState.folders, key = { it.path }) { folder ->
              val selected = uiState.selectedFolderPath == folder.path
              FilterChip(
                selected = selected,
                onClick = { onSelectFolder(if (selected) null else folder.path) },
                leadingIcon = {
                  Icon(
                    imageVector = Icons.Default.Folder,
                    contentDescription = null,
                    modifier = Modifier.size(16.dp),
                  )
                },
                label = {
                  Text(
                    text = "${folder.name} (${folder.trackCount})",
                    style = MaterialTheme.typography.labelLarge,
                  )
                },
                colors =
                  FilterChipDefaults.filterChipColors(
                    containerColor = palette.cardSurface,
                    labelColor = palette.secondaryText,
                    iconColor = palette.secondaryText,
                    selectedContainerColor = palette.accent,
                    selectedLabelColor = palette.onAccent,
                    selectedLeadingIconColor = palette.onAccent,
                  ),
                border =
                  FilterChipDefaults.filterChipBorder(
                    enabled = true,
                    selected = selected,
                    borderColor = palette.cardBorder,
                    selectedBorderColor = palette.accent,
                  ),
                modifier = Modifier.height(40.dp).testTag("folder_chip_${folder.name}"),
              )
            }
          }
        } else {
          Spacer(modifier = Modifier.height(10.dp))
        }

        // Track List / Loading / Empty State
        Box(modifier = Modifier.weight(1f).fillMaxWidth()) {
          when {
            uiState.isLoadingLibrary -> {
              Box(modifier = Modifier.fillMaxSize(), contentAlignment = Alignment.Center) {
                CircularProgressIndicator(color = palette.accent)
              }
            }

            uiState.filteredTracks.isEmpty() -> {
              EmptyLibraryState(
                hasTracksOnDevice = uiState.allTracks.isNotEmpty(),
                onRefresh = onRefresh,
              )
            }

            else -> {
              LazyColumn(
                modifier = Modifier.fillMaxSize(),
                contentPadding = PaddingValues(horizontal = 16.dp, vertical = 4.dp),
                verticalArrangement = Arrangement.spacedBy(10.dp),
              ) {
                items(uiState.filteredTracks, key = { it.id }) { track ->
                  val isCurrent = uiState.currentTrack?.id == track.id
                  TrackRowCard(
                    track = track,
                    isCurrent = isCurrent,
                    isPlaying = isCurrent && uiState.isPlaying,
                    loadTrackArtwork = loadTrackArtwork,
                    onClick = { onTrackClick(track) },
                  )
                }
                item { Spacer(modifier = Modifier.height(12.dp)) }
              }
            }
          }
        }

        // Mini Now-Playing bar to jump right back to the Turntable
        uiState.currentTrack?.let { activeTrack ->
          MiniTurntableBar(
            track = activeTrack,
            isPlaying = uiState.isPlaying,
            onOpenTurntable = onBack,
            onTogglePlayPause = onTogglePlayPause,
          )
        }
      }
    }
  }
}

@Composable
private fun TrackRowCard(
  track: AudioTrackItem,
  isCurrent: Boolean,
  isPlaying: Boolean,
  loadTrackArtwork: suspend (AudioTrackItem) -> Bitmap?,
  onClick: () -> Unit,
) {
  val palette = LocalTurntablePalette.current
  val artBitmap by
    produceState<Bitmap?>(initialValue = null, key1 = track.id) {
      value = loadTrackArtwork(track)
    }

  val cardCorner = if (palette.isEink) 2.dp else 18.dp
  val artCorner = if (palette.isEink) 2.dp else 12.dp
  val artFilter = if (palette.isEink) einkColorEpaperColorFilter() else null

  Surface(
    onClick = onClick,
    shape = RoundedCornerShape(cardCorner),
    color = if (isCurrent) palette.cardSurfaceElevated else palette.cardSurface,
    border =
      BorderStroke(
        width = if (isCurrent || palette.isEink) 1.5.dp else 1.dp,
        color = if (isCurrent) palette.accent else palette.cardBorder,
      ),
    modifier = Modifier.fillMaxWidth().testTag("track_card_${track.id}"),
  ) {
    Row(
      modifier = Modifier.padding(12.dp),
      verticalAlignment = Alignment.CenterVertically,
      horizontalArrangement = Arrangement.spacedBy(12.dp),
    ) {
      Box(
        modifier =
          Modifier
            .size(54.dp)
            .clip(RoundedCornerShape(artCorner))
            .background(palette.studioBackground),
        contentAlignment = Alignment.Center,
      ) {
        if (artBitmap != null) {
          Image(
            bitmap = artBitmap!!.asImageBitmap(),
            contentDescription = stringResource(R.string.cd_album_cover),
            contentScale = ContentScale.Crop,
            colorFilter = artFilter,
            modifier = Modifier.fillMaxSize(),
          )
        } else {
          Image(
            painter = painterResource(id = R.drawable.img_default_vinyl_cover),
            contentDescription = stringResource(R.string.cd_album_cover),
            contentScale = ContentScale.Crop,
            colorFilter = artFilter,
            modifier = Modifier.fillMaxSize(),
          )
        }
      }

      Column(modifier = Modifier.weight(1f), verticalArrangement = Arrangement.spacedBy(2.dp)) {
        Text(
          text = track.title,
          style = MaterialTheme.typography.titleMedium,
          fontWeight = FontWeight.SemiBold,
          color = if (isCurrent) palette.accent else palette.primaryText,
          maxLines = 1,
          overflow = TextOverflow.Ellipsis,
        )
        Text(
          text = "${track.artist}  •  ${track.album}",
          style = MaterialTheme.typography.bodyMedium,
          color = palette.secondaryText,
          maxLines = 1,
          overflow = TextOverflow.Ellipsis,
        )
        Text(
          text = track.folderName,
          style = MaterialTheme.typography.labelSmall,
          color = palette.secondaryText.copy(alpha = 0.75f),
          maxLines = 1,
          overflow = TextOverflow.Ellipsis,
        )
      }

      Column(
        horizontalAlignment = Alignment.End,
        verticalArrangement = Arrangement.spacedBy(4.dp),
      ) {
        if (isCurrent) {
          Icon(
            imageVector = if (isPlaying) Icons.Default.GraphicEq else Icons.Default.MusicNote,
            contentDescription = null,
            tint = palette.accent,
            modifier = Modifier.size(20.dp),
          )
        }
        Text(
          text = formatDuration(track.durationMs),
          style = MaterialTheme.typography.labelMedium,
          color = if (isCurrent) palette.accent else palette.secondaryText,
        )
      }
    }
  }
}

@Composable
private fun PermissionGateCard(
  permissionDeniedBefore: Boolean,
  onRequestPermission: () -> Unit,
  onOpenSettings: () -> Unit,
  modifier: Modifier = Modifier,
) {
  val palette = LocalTurntablePalette.current

  Box(
    modifier = modifier.padding(24.dp),
    contentAlignment = Alignment.Center,
  ) {
    Surface(
      shape = RoundedCornerShape(24.dp),
      color = palette.cardSurface,
      border = BorderStroke(1.dp, palette.cardBorder),
      modifier = Modifier.fillMaxWidth(),
    ) {
      Column(
        modifier = Modifier.padding(24.dp),
        horizontalAlignment = Alignment.CenterHorizontally,
        verticalArrangement = Arrangement.spacedBy(14.dp),
      ) {
        Box(
          modifier =
            Modifier
              .size(68.dp)
              .clip(CircleShape)
              .background(palette.accent.copy(alpha = 0.16f)),
          contentAlignment = Alignment.Center,
        ) {
          Icon(
            imageVector = Icons.Default.LibraryMusic,
            contentDescription = null,
            tint = palette.accent,
            modifier = Modifier.size(34.dp),
          )
        }

        Text(
          text = stringResource(R.string.library_permission_title),
          style = MaterialTheme.typography.headlineMedium,
          color = palette.primaryText,
          textAlign = TextAlign.Center,
        )
        Text(
          text = stringResource(R.string.library_permission_body),
          style = MaterialTheme.typography.bodyLarge,
          color = palette.secondaryText,
          textAlign = TextAlign.Center,
        )

        Button(
          onClick = onRequestPermission,
          colors =
            ButtonDefaults.buttonColors(
              containerColor = palette.accent,
              contentColor = palette.onAccent,
            ),
          shape = RoundedCornerShape(16.dp),
          modifier = Modifier.fillMaxWidth().height(52.dp).testTag("grant_permission_button"),
        ) {
          Text(
            text = stringResource(R.string.action_grant_permission),
            style = MaterialTheme.typography.labelLarge,
          )
        }

        if (permissionDeniedBefore) {
          Text(
            text = stringResource(R.string.library_permission_denied_note),
            style = MaterialTheme.typography.bodyMedium,
            color = palette.secondaryText,
            textAlign = TextAlign.Center,
          )
          OutlinedButton(
            onClick = onOpenSettings,
            border = BorderStroke(1.dp, palette.cardBorder),
            shape = RoundedCornerShape(16.dp),
            modifier = Modifier.fillMaxWidth().height(48.dp).testTag("open_settings_button"),
          ) {
            Icon(
              imageVector = Icons.Default.Settings,
              contentDescription = null,
              tint = palette.primaryText,
              modifier = Modifier.size(18.dp),
            )
            Spacer(modifier = Modifier.width(8.dp))
            Text(
              text = stringResource(R.string.action_open_settings),
              color = palette.primaryText,
            )
          }
        }
      }
    }
  }
}

@Composable
private fun EmptyLibraryState(
  hasTracksOnDevice: Boolean,
  onRefresh: () -> Unit,
) {
  val palette = LocalTurntablePalette.current

  Column(
    modifier = Modifier.fillMaxSize().padding(32.dp),
    horizontalAlignment = Alignment.CenterHorizontally,
    verticalArrangement = Arrangement.Center,
  ) {
    Icon(
      imageVector = Icons.Default.MusicNote,
      contentDescription = null,
      tint = palette.secondaryText.copy(alpha = 0.6f),
      modifier = Modifier.size(56.dp),
    )
    Spacer(modifier = Modifier.height(12.dp))
    Text(
      text = stringResource(R.string.library_empty_title),
      style = MaterialTheme.typography.titleLarge,
      color = palette.primaryText,
      textAlign = TextAlign.Center,
    )
    Spacer(modifier = Modifier.height(6.dp))
    Text(
      text =
        stringResource(
          if (hasTracksOnDevice) R.string.library_empty_filtered else R.string.library_empty_device
        ),
      style = MaterialTheme.typography.bodyMedium,
      color = palette.secondaryText,
      textAlign = TextAlign.Center,
    )
    if (!hasTracksOnDevice) {
      Spacer(modifier = Modifier.height(16.dp))
      OutlinedButton(
        onClick = onRefresh,
        border = BorderStroke(1.dp, palette.cardBorder),
        modifier = Modifier.height(48.dp),
      ) {
        Icon(
          imageVector = Icons.Default.Refresh,
          contentDescription = null,
          tint = palette.primaryText,
        )
        Spacer(modifier = Modifier.width(8.dp))
        Text(
          text = stringResource(R.string.library_refresh),
          color = palette.primaryText,
        )
      }
    }
  }
}

@Composable
private fun MiniTurntableBar(
  track: AudioTrackItem,
  isPlaying: Boolean,
  onOpenTurntable: () -> Unit,
  onTogglePlayPause: () -> Unit,
) {
  val palette = LocalTurntablePalette.current

  Surface(
    color = palette.cardSurfaceElevated,
    border = BorderStroke(1.dp, palette.cardBorder),
    shape = RoundedCornerShape(topStart = 20.dp, topEnd = 20.dp),
    modifier =
      Modifier
        .fillMaxWidth()
        .clickable(onClick = onOpenTurntable)
        .testTag("mini_turntable_bar"),
  ) {
    Row(
      modifier = Modifier.padding(horizontal = 16.dp, vertical = 12.dp),
      verticalAlignment = Alignment.CenterVertically,
      horizontalArrangement = Arrangement.spacedBy(12.dp),
    ) {
      Icon(
        imageVector = Icons.Default.GraphicEq,
        contentDescription = null,
        tint = palette.accent,
        modifier = Modifier.size(22.dp),
      )
      Column(modifier = Modifier.weight(1f)) {
        Text(
          text = track.title,
          style = MaterialTheme.typography.titleMedium,
          color = palette.primaryText,
          maxLines = 1,
          overflow = TextOverflow.Ellipsis,
        )
        Text(
          text = stringResource(R.string.nav_back_to_turntable),
          style = MaterialTheme.typography.labelMedium,
          color = palette.accent,
        )
      }
      Box(
        modifier =
          Modifier
            .size(48.dp)
            .clip(CircleShape)
            .background(palette.accent)
            .clickable(onClick = onTogglePlayPause)
            .testTag("mini_play_pause_button"),
        contentAlignment = Alignment.Center,
      ) {
        Icon(
          imageVector = if (isPlaying) Icons.Default.Pause else Icons.Default.PlayArrow,
          contentDescription = stringResource(if (isPlaying) R.string.cd_pause else R.string.cd_play),
          tint = palette.onAccent,
        )
      }
    }
  }
}
