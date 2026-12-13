package com.example.util

import android.content.Context
import android.graphics.Bitmap
import android.graphics.BitmapFactory
import android.graphics.ImageDecoder
import android.net.Uri
import android.os.Build
import android.util.LruCache
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.Image
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.rounded.Checkroom
import androidx.compose.material.icons.rounded.Inventory2
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Surface
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.produceState
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.ImageBitmap
import androidx.compose.ui.graphics.asImageBitmap
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.dp
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.withContext
import java.io.File
import java.io.FileOutputStream
import java.util.UUID
import kotlin.math.max

private object ProductImageCache {
    val cache = LruCache<String, ImageBitmap>(64)
}

private fun decodificarUriConFormato(context: Context, uri: Uri, maxDim: Int): Bitmap? {
    if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.P) {
        return runCatching {
            val source = ImageDecoder.createSource(context.contentResolver, uri)
            ImageDecoder.decodeBitmap(source) { decoder, info, _ ->
                decoder.allocator = ImageDecoder.ALLOCATOR_SOFTWARE
                val rawMax = max(info.size.width, info.size.height)
                if (rawMax > maxDim) {
                    val scale = maxDim.toFloat() / rawMax.toFloat()
                    decoder.setTargetSize(
                        (info.size.width * scale).toInt().coerceAtLeast(1),
                        (info.size.height * scale).toInt().coerceAtLeast(1)
                    )
                }
            }
        }.getOrNull()
    }

    val boundsOpts = BitmapFactory.Options().apply { inJustDecodeBounds = true }
    context.contentResolver.openInputStream(uri)?.use { stream ->
        BitmapFactory.decodeStream(stream, null, boundsOpts)
    }

    var sampleSize = 1
    val rawMax = max(boundsOpts.outWidth, boundsOpts.outHeight)
    if (rawMax > maxDim) {
        while (rawMax / (sampleSize * 2) >= maxDim) {
            sampleSize *= 2
        }
    }

    val decodeOpts = BitmapFactory.Options().apply {
        inSampleSize = sampleSize
        inPreferredConfig = Bitmap.Config.ARGB_8888
    }
    val decoded = context.contentResolver.openInputStream(uri)?.use { stream ->
        BitmapFactory.decodeStream(stream, null, decodeOpts)
    } ?: return null

    return if (max(decoded.width, decoded.height) > maxDim) {
        val scale = maxDim.toFloat() / max(decoded.width, decoded.height).toFloat()
        val targetW = (decoded.width * scale).toInt().coerceAtLeast(1)
        val targetH = (decoded.height * scale).toInt().coerceAtLeast(1)
        Bitmap.createScaledBitmap(decoded, targetW, targetH, true).also {
            if (it != decoded) decoded.recycle()
        }
    } else {
        decoded
    }
}

suspend fun copiarImagenProducto(context: Context, uri: Uri): String? = withContext(Dispatchers.IO) {
    runCatching {
        val finalBitmap = decodificarUriConFormato(context, uri, maxDim = 512)
            ?: return@runCatching null

        val dir = File(context.filesDir, "product_images").apply { mkdirs() }
        val dest = File(dir, "img_${UUID.randomUUID()}.png")
        FileOutputStream(dest).use { out ->
            finalBitmap.compress(Bitmap.CompressFormat.PNG, 100, out)
            out.flush()
        }
        ProductImageCache.cache.put(dest.absolutePath, finalBitmap.asImageBitmap())
        dest.absolutePath
    }.getOrNull()
}

fun eliminarArchivoImagenSiExiste(path: String) {
    if (path.isBlank()) return
    runCatching {
        ProductImageCache.cache.remove(path)
        val file = File(path)
        if (file.exists()) {
            file.delete()
        }
    }
}

@Composable
fun ProductoMiniatura(
    imagenPath: String,
    contentDescription: String?,
    size: Dp = 44.dp,
    uriPreview: Uri? = null,
    fallbackIcon: ImageVector = Icons.Rounded.Checkroom,
    modifier: Modifier = Modifier
) {
    val context = LocalContext.current
    val cacheKey = uriPreview?.toString() ?: imagenPath

    val bitmap by produceState<ImageBitmap?>(
        initialValue = if (cacheKey.isNotBlank()) ProductImageCache.cache.get(cacheKey) else null,
        key1 = cacheKey
    ) {
        if (cacheKey.isBlank()) {
            value = null
            return@produceState
        }
        ProductImageCache.cache.get(cacheKey)?.let {
            value = it
            return@produceState
        }
        value = withContext(Dispatchers.IO) {
            runCatching {
                val bmp = if (uriPreview != null) {
                    decodificarUriConFormato(context, uriPreview, maxDim = 512)
                } else {
                    val file = File(imagenPath)
                    if (!file.exists()) null else BitmapFactory.decodeFile(
                        imagenPath,
                        BitmapFactory.Options().apply { inPreferredConfig = Bitmap.Config.ARGB_8888 }
                    )
                }
                bmp?.asImageBitmap()?.also { loaded ->
                    ProductImageCache.cache.put(cacheKey, loaded)
                }
            }.getOrNull()
        }
    }

    Surface(
        color = Color.White,
        shape = MaterialTheme.shapes.small,
        border = BorderStroke(1.dp, MaterialTheme.colorScheme.outlineVariant),
        modifier = modifier.size(size)
    ) {
        Box(
            modifier = Modifier.fillMaxSize(),
            contentAlignment = Alignment.Center
        ) {
            val loaded = bitmap
            if (loaded != null) {
                Image(
                    bitmap = loaded,
                    contentDescription = contentDescription,
                    contentScale = ContentScale.Fit,
                    modifier = Modifier
                        .fillMaxSize()
                        .padding(3.dp)
                )
            } else {
                Icon(
                    imageVector = fallbackIcon,
                    contentDescription = null,
                    tint = MaterialTheme.colorScheme.outline,
                    modifier = Modifier.size(size * 0.52f)
                )
            }
        }
    }
}

@Composable
fun MaterialMiniatura(
    imagenPath: String,
    contentDescription: String?,
    size: Dp = 48.dp,
    uriPreview: Uri? = null,
    modifier: Modifier = Modifier
) {
    ProductoMiniatura(
        imagenPath = imagenPath,
        contentDescription = contentDescription,
        size = size,
        uriPreview = uriPreview,
        fallbackIcon = Icons.Rounded.Inventory2,
        modifier = modifier
    )
}
