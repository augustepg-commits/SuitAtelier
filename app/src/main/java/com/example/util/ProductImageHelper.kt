package com.example.util

import android.content.Context
import android.graphics.Bitmap
import android.graphics.BitmapFactory
import android.graphics.Canvas
import android.graphics.Color as AndroidColor
import android.graphics.ImageDecoder
import android.net.Uri
import android.os.Build
import android.util.Base64
import android.util.LruCache
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.Image
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.fillMaxSize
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
import androidx.compose.ui.draw.clip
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
import java.io.ByteArrayOutputStream
import java.io.File
import java.io.FileOutputStream
import java.util.UUID
import kotlin.math.max

private object ProductImageCache {
    val cache = LruCache<String, ImageBitmap>(64)
}

private object ReceiptImageCache {
    val cache = LruCache<String, ImageBitmap>(12)
}

private fun recortarBordesTransparentes(bitmap: Bitmap): Bitmap {
    if (!bitmap.hasAlpha() || bitmap.width <= 1 || bitmap.height <= 1) return bitmap
    return runCatching {
        val width = bitmap.width
        val height = bitmap.height
        val pixels = IntArray(width * height)
        bitmap.getPixels(pixels, 0, width, 0, 0, width, height)

        var minX = width
        var minY = height
        var maxX = -1
        var maxY = -1

        for (y in 0 until height) {
            val rowOffset = y * width
            for (x in 0 until width) {
                if ((pixels[rowOffset + x] ushr 24) > 10) {
                    if (x < minX) minX = x
                    if (x > maxX) maxX = x
                    if (y < minY) minY = y
                    if (y > maxY) maxY = y
                }
            }
        }

        if (maxX < minX || maxY < minY) return@runCatching bitmap
        if (minX == 0 && minY == 0 && maxX == width - 1 && maxY == height - 1) {
            return@runCatching bitmap
        }

        val cropped = Bitmap.createBitmap(
            bitmap,
            minX,
            minY,
            maxX - minX + 1,
            maxY - minY + 1
        )
        if (cropped != bitmap) {
            bitmap.recycle()
        }
        cropped
    }.getOrElse { bitmap }
}

private fun decodificarUriConFormato(context: Context, uri: Uri, maxDim: Int): Bitmap? {
    if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.P) {
        return runCatching {
            val source = ImageDecoder.createSource(context.contentResolver, uri)
            val decoded = ImageDecoder.decodeBitmap(source) { decoder, info, _ ->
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
            recortarBordesTransparentes(decoded)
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

    val scaled = if (max(decoded.width, decoded.height) > maxDim) {
        val scale = maxDim.toFloat() / max(decoded.width, decoded.height).toFloat()
        val targetW = (decoded.width * scale).toInt().coerceAtLeast(1)
        val targetH = (decoded.height * scale).toInt().coerceAtLeast(1)
        Bitmap.createScaledBitmap(decoded, targetW, targetH, true).also {
            if (it != decoded) decoded.recycle()
        }
    } else {
        decoded
    }
    return recortarBordesTransparentes(scaled)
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

private const val MAX_WEB_THUMBNAIL_BASE64_CHARS = 75_000

suspend fun codificarMiniaturaWebBase64(imagenPath: String): String = withContext(Dispatchers.IO) {
    if (imagenPath.isBlank()) return@withContext ""
    runCatching {
        val file = File(imagenPath)
        if (!file.exists() || !file.isFile) return@runCatching ""

        val boundsOpts = BitmapFactory.Options().apply { inJustDecodeBounds = true }
        BitmapFactory.decodeFile(imagenPath, boundsOpts)
        val rawMax = max(boundsOpts.outWidth, boundsOpts.outHeight)
        if (rawMax <= 0) return@runCatching ""

        var sampleSize = 1
        while (rawMax / (sampleSize * 2) >= 240) {
            sampleSize *= 2
        }

        val decoded = BitmapFactory.decodeFile(
            imagenPath,
            BitmapFactory.Options().apply {
                inSampleSize = sampleSize
                inPreferredConfig = Bitmap.Config.ARGB_8888
            }
        ) ?: return@runCatching ""

        fun encodeAt(source: Bitmap, maxDim: Int, quality: Int): String {
            val longest = max(source.width, source.height).coerceAtLeast(1)
            val scaled = if (longest > maxDim) {
                val scale = maxDim.toFloat() / longest.toFloat()
                Bitmap.createScaledBitmap(
                    source,
                    (source.width * scale).toInt().coerceAtLeast(1),
                    (source.height * scale).toInt().coerceAtLeast(1),
                    true
                )
            } else {
                source
            }
            val whiteCanvasBmp = Bitmap.createBitmap(
                scaled.width,
                scaled.height,
                Bitmap.Config.ARGB_8888
            )
            try {
                Canvas(whiteCanvasBmp).apply {
                    drawColor(AndroidColor.WHITE)
                    drawBitmap(scaled, 0f, 0f, null)
                }
                val baos = ByteArrayOutputStream()
                whiteCanvasBmp.compress(Bitmap.CompressFormat.JPEG, quality, baos)
                return Base64.encodeToString(baos.toByteArray(), Base64.NO_WRAP)
            } finally {
                if (scaled !== source && !scaled.isRecycled) {
                    scaled.recycle()
                }
                if (!whiteCanvasBmp.isRecycled) {
                    whiteCanvasBmp.recycle()
                }
            }
        }

        try {
            var b64 = encodeAt(decoded, maxDim = 240, quality = 78)
            if (b64.length > 65_000) {
                b64 = encodeAt(decoded, maxDim = 160, quality = 68)
            }
            if (b64.isEmpty() || b64.length > MAX_WEB_THUMBNAIL_BASE64_CHARS) {
                ""
            } else {
                "data:image/jpeg;base64,$b64"
            }
        } finally {
            if (!decoded.isRecycled) {
                decoded.recycle()
            }
        }
    }.getOrDefault("")
}

private const val MAX_BACKUP_IMAGE_BASE64_CHARS = 240_000
private val BACKUP_DATA_URL_REGEX = Regex("^data:image/(jpeg|png|webp);base64,([A-Za-z0-9+/=]+)$")

fun esDataUrlImagenValida(dataUrl: String): Boolean {
    if (dataUrl.isBlank() || dataUrl.length > MAX_BACKUP_IMAGE_BASE64_CHARS + 64) return false
    return BACKUP_DATA_URL_REGEX.matches(dataUrl.trim())
}

private fun tienePixelesTransparentes(bitmap: Bitmap): Boolean {
    if (!bitmap.hasAlpha() || bitmap.width <= 0 || bitmap.height <= 0) return false
    return runCatching {
        val stepX = (bitmap.width / 16).coerceAtLeast(1)
        val stepY = (bitmap.height / 16).coerceAtLeast(1)
        var y = 0
        while (y < bitmap.height) {
            var x = 0
            while (x < bitmap.width) {
                if ((bitmap.getPixel(x, y) ushr 24) < 250) {
                    return@runCatching true
                }
                x += stepX
            }
            y += stepY
        }
        false
    }.getOrDefault(false)
}

suspend fun codificarImagenRespaldoDataUrl(imagenPath: String): String = withContext(Dispatchers.IO) {
    if (imagenPath.isBlank()) return@withContext ""
    runCatching {
        val file = File(imagenPath)
        if (!file.exists() || !file.isFile) return@runCatching ""

        val boundsOpts = BitmapFactory.Options().apply { inJustDecodeBounds = true }
        BitmapFactory.decodeFile(imagenPath, boundsOpts)
        val rawMax = max(boundsOpts.outWidth, boundsOpts.outHeight)
        if (rawMax <= 0) return@runCatching ""

        var sampleSize = 1
        while (rawMax / (sampleSize * 2) >= 512) {
            sampleSize *= 2
        }

        val decoded = BitmapFactory.decodeFile(
            imagenPath,
            BitmapFactory.Options().apply {
                inSampleSize = sampleSize
                inPreferredConfig = Bitmap.Config.ARGB_8888
            }
        ) ?: return@runCatching ""

        val hasTransparency = tienePixelesTransparentes(decoded)

        fun encodeWithOptions(source: Bitmap, maxDim: Int, quality: Int, preferWebp: Boolean): String {
            val longest = max(source.width, source.height).coerceAtLeast(1)
            val scaled = if (longest > maxDim) {
                val scale = maxDim.toFloat() / longest.toFloat()
                Bitmap.createScaledBitmap(
                    source,
                    (source.width * scale).toInt().coerceAtLeast(1),
                    (source.height * scale).toInt().coerceAtLeast(1),
                    true
                )
            } else {
                source
            }
            try {
                val baos = ByteArrayOutputStream()
                val mime: String
                if (preferWebp) {
                    @Suppress("DEPRECATION")
                    val webpFormat = if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.R) {
                        Bitmap.CompressFormat.WEBP_LOSSY
                    } else {
                        Bitmap.CompressFormat.WEBP
                    }
                    scaled.compress(webpFormat, quality, baos)
                    mime = "webp"
                } else {
                    val whiteCanvasBmp = Bitmap.createBitmap(
                        scaled.width,
                        scaled.height,
                        Bitmap.Config.ARGB_8888
                    )
                    try {
                        Canvas(whiteCanvasBmp).apply {
                            drawColor(AndroidColor.WHITE)
                            drawBitmap(scaled, 0f, 0f, null)
                        }
                        whiteCanvasBmp.compress(Bitmap.CompressFormat.JPEG, quality, baos)
                    } finally {
                        if (!whiteCanvasBmp.isRecycled) {
                            whiteCanvasBmp.recycle()
                        }
                    }
                    mime = "jpeg"
                }
                val b64 = Base64.encodeToString(baos.toByteArray(), Base64.NO_WRAP)
                return if (b64.isNotEmpty() && b64.length <= MAX_BACKUP_IMAGE_BASE64_CHARS) {
                    "data:image/$mime;base64,$b64"
                } else {
                    ""
                }
            } finally {
                if (scaled !== source && !scaled.isRecycled) {
                    scaled.recycle()
                }
            }
        }

        try {
            val attempts = listOf(
                Triple(512, 82, hasTransparency),
                Triple(420, 74, hasTransparency),
                Triple(320, 66, hasTransparency),
                Triple(280, 62, false),
                Triple(200, 56, false)
            )
            for ((dim, quality, preferWebp) in attempts) {
                val encoded = encodeWithOptions(decoded, dim, quality, preferWebp)
                if (encoded.isNotEmpty()) {
                    return@runCatching encoded
                }
            }
            ""
        } finally {
            if (!decoded.isRecycled) {
                decoded.recycle()
            }
        }
    }.getOrDefault("")
}

suspend fun guardarImagenRespaldoLocal(context: Context, dataUrl: String): String? = withContext(Dispatchers.IO) {
    val trimmed = dataUrl.trim()
    val match = BACKUP_DATA_URL_REGEX.matchEntire(trimmed) ?: return@withContext null
    runCatching {
        val rawBase64 = match.groupValues[2]
        val bytes = Base64.decode(rawBase64, Base64.DEFAULT)
        if (bytes.isEmpty()) return@runCatching null
        val bitmap = BitmapFactory.decodeByteArray(bytes, 0, bytes.size) ?: return@runCatching null
        try {
            val dir = File(context.filesDir, "product_images").apply { mkdirs() }
            val dest = File(dir, "img_${UUID.randomUUID()}.png")
            FileOutputStream(dest).use { out ->
                bitmap.compress(Bitmap.CompressFormat.PNG, 100, out)
                out.flush()
            }
            ProductImageCache.cache.put(dest.absolutePath, bitmap.asImageBitmap())
            dest.absolutePath
        } catch (e: Exception) {
            if (!bitmap.isRecycled) {
                bitmap.recycle()
            }
            throw e
        }
    }.getOrNull()
}

private const val MAX_PAYMENT_PROOF_DATA_URL_CHARS = 350_000

suspend fun guardarComprobantePagoLocal(context: Context, dataUrl: String): String = withContext(Dispatchers.IO) {
    val trimmed = dataUrl.trim()
    if (trimmed.isEmpty() || trimmed.length > MAX_PAYMENT_PROOF_DATA_URL_CHARS) return@withContext ""
    val match = BACKUP_DATA_URL_REGEX.matchEntire(trimmed) ?: return@withContext ""
    runCatching {
        val rawBase64 = match.groupValues[2]
        val bytes = Base64.decode(rawBase64, Base64.DEFAULT)
        if (bytes.isEmpty()) return@runCatching ""
        val bitmap = BitmapFactory.decodeByteArray(bytes, 0, bytes.size) ?: return@runCatching ""
        try {
            val dir = File(context.filesDir, "payment_proofs").apply { mkdirs() }
            val dest = File(dir, "comp_${UUID.randomUUID()}.jpg")
            FileOutputStream(dest).use { out ->
                bitmap.compress(Bitmap.CompressFormat.JPEG, 88, out)
                out.flush()
            }
            dest.absolutePath
        } finally {
            if (!bitmap.isRecycled) {
                bitmap.recycle()
            }
        }
    }.getOrDefault("")
}

private fun calcularInSampleSize(rawWidth: Int, rawHeight: Int, maxDim: Int): Int {
    var sampleSize = 1
    var halfW = rawWidth / 2
    var halfH = rawHeight / 2
    while (halfW / sampleSize >= maxDim && halfH / sampleSize >= maxDim) {
        sampleSize *= 2
    }
    return sampleSize.coerceAtLeast(1)
}

suspend fun cargarComprobanteBitmap(
    path: String,
    maxDimensionPx: Int = 1280
): ImageBitmap? = withContext(Dispatchers.IO) {
    val cleanPath = path.trim()
    if (cleanPath.isEmpty()) return@withContext null
    ReceiptImageCache.cache.get(cleanPath)?.let { return@withContext it }
    runCatching {
        val file = File(cleanPath)
        if (!file.exists() || !file.isFile) return@runCatching null
        val bounds = BitmapFactory.Options().apply { inJustDecodeBounds = true }
        BitmapFactory.decodeFile(file.absolutePath, bounds)
        val sampleSize = calcularInSampleSize(bounds.outWidth, bounds.outHeight, maxDimensionPx)
        val decoded = BitmapFactory.decodeFile(
            file.absolutePath,
            BitmapFactory.Options().apply {
                inSampleSize = sampleSize
                inPreferredConfig = Bitmap.Config.ARGB_8888
            }
        ) ?: return@runCatching null
        decoded.asImageBitmap().also { img ->
            ReceiptImageCache.cache.put(cleanPath, img)
        }
    }.getOrNull()
}

suspend fun limpiarComprobantesAntiguos(
    context: Context,
    rutasActivas: Set<String>,
    maxEdadDias: Int = 90
): Int = withContext(Dispatchers.IO) {
    val dir = File(context.filesDir, "payment_proofs")
    if (!dir.exists() || !dir.isDirectory) return@withContext 0
    val limiteMillis = System.currentTimeMillis() - (maxEdadDias.coerceAtLeast(14) * 24L * 60L * 60L * 1000L)
    val activasNormalizadas = rutasActivas.mapNotNull {
        it.trim().takeIf(String::isNotEmpty)?.let { p -> runCatching { File(p).canonicalPath }.getOrNull() }
    }.toSet()
    var eliminados = 0
    dir.listFiles()?.forEach { archivo ->
        if (!archivo.isFile) return@forEach
        val canonico = runCatching { archivo.canonicalPath }.getOrNull() ?: return@forEach
        if (canonico !in activasNormalizadas && archivo.lastModified() < limiteMillis) {
            if (archivo.delete()) {
                ReceiptImageCache.cache.remove(archivo.absolutePath)
                eliminados++
            }
        }
    }
    eliminados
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
                    if (!file.exists()) {
                        null
                    } else {
                        val bounds = BitmapFactory.Options().apply { inJustDecodeBounds = true }
                        BitmapFactory.decodeFile(imagenPath, bounds)
                        val sampleSize = calcularInSampleSize(bounds.outWidth, bounds.outHeight, 256)
                        BitmapFactory.decodeFile(
                            imagenPath,
                            BitmapFactory.Options().apply {
                                inSampleSize = sampleSize
                                inPreferredConfig = Bitmap.Config.ARGB_8888
                            }
                        )?.let { recortarBordesTransparentes(it) }
                    }
                }
                bmp?.asImageBitmap()?.also { loaded ->
                    ProductImageCache.cache.put(cacheKey, loaded)
                }
            }.getOrNull()
        }
    }

    val shape = MaterialTheme.shapes.small
    Surface(
        color = Color.White,
        shape = shape,
        border = BorderStroke(1.dp, MaterialTheme.colorScheme.outlineVariant),
        modifier = modifier.size(size)
    ) {
        Box(
            modifier = Modifier
                .fillMaxSize()
                .clip(shape),
            contentAlignment = Alignment.Center
        ) {
            val loaded = bitmap
            if (loaded != null) {
                Image(
                    bitmap = loaded,
                    contentDescription = contentDescription,
                    contentScale = ContentScale.Crop,
                    modifier = Modifier.fillMaxSize()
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
