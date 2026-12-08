package com.example.ui.components

import android.graphics.Bitmap
import androidx.compose.runtime.Composable
import androidx.compose.runtime.remember
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.FilterQuality
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.res.painterResource
import coil.compose.AsyncImage
import coil.request.ImageRequest
import coil.size.Size
import com.example.R
import com.example.ui.theme.LocalTurntablePalette

/**
 * Renders album artwork at original resolution (Size.ORIGINAL) with high filter quality,
 * disabled hardware bitmaps (safe under 3D rotationY + spinning rotationZ graphicsLayers),
 * and smooth crossfade whenever a higher-definition cover arrives.
 */
@Composable
fun HdAlbumArtImage(
  bitmap: Bitmap?,
  contentDescription: String,
  modifier: Modifier = Modifier,
) {
  val context = LocalContext.current
  val fallbackPainter = painterResource(id = R.drawable.img_default_vinyl_cover)

  val data: Any = bitmap ?: R.drawable.img_default_vinyl_cover
  val request =
    remember(data, context) {
      ImageRequest.Builder(context)
        .data(data)
        .size(Size.ORIGINAL)
        .allowHardware(false)
        .crossfade(420)
        .build()
    }

  val palette = LocalTurntablePalette.current
  val colorFilter = remember(palette.isEink) {
    if (palette.isEink) einkColorEpaperColorFilter() else null
  }

  AsyncImage(
    model = request,
    contentDescription = contentDescription,
    placeholder = fallbackPainter,
    error = fallbackPainter,
    fallback = fallbackPainter,
    contentScale = ContentScale.Crop,
    filterQuality = FilterQuality.High,
    colorFilter = colorFilter,
    modifier = modifier,
  )
}
