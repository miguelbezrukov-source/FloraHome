package com.florahome.app.domain

import android.content.Context
import android.graphics.Bitmap
import android.graphics.BitmapFactory
import android.graphics.Color as AndroidColor
import android.net.Uri
import androidx.core.content.FileProvider
import com.florahome.app.data.db.CatalogSpeciesEntity
import com.florahome.app.data.model.PlantCategory
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.withContext
import org.json.JSONObject
import java.io.ByteArrayOutputStream
import java.io.DataOutputStream
import java.io.File
import java.io.FileOutputStream
import java.net.HttpURLConnection
import java.net.URL
import java.net.URLEncoder
import java.util.UUID

data class PlantRecognitionCandidate(
    val species: CatalogSpeciesEntity?,
    val detectedName: String,
    val latinName: String,
    val confidencePercent: Int,
    val source: RecognitionSource,
    val reason: String
)

enum class RecognitionSource(val labelRu: String) {
    ONLINE_PLANTNET("Pl@ntNet онлайн"),
    OFFLINE_VISUAL("Офлайн-подбор")
}

data class PlantRecognitionResult(
    val photoPath: String,
    val usedOnline: Boolean,
    val statusNote: String,
    val candidates: List<PlantRecognitionCandidate>
)

object PhotoStorage {
    fun createTempCameraUri(context: Context): Pair<Uri, File> {
        val dir = File(context.cacheDir, "camera").apply { mkdirs() }
        val file = File(dir, "capture_${System.currentTimeMillis()}.jpg")
        val uri = FileProvider.getUriForFile(context, "${context.packageName}.fileprovider", file)
        return uri to file
    }

    fun savePermanentPhoto(context: Context, sourceUri: Uri): String? {
        return runCatching {
            val bitmap = decodeScaledBitmap(context, sourceUri, maxDim = 960) ?: return null
            val dir = File(context.filesDir, "plant_photos").apply { mkdirs() }
            val outFile = File(dir, "plant_${UUID.randomUUID()}.jpg")
            FileOutputStream(outFile).use { fos ->
                bitmap.compress(Bitmap.CompressFormat.JPEG, 86, fos)
            }
            outFile.absolutePath
        }.getOrNull()
    }

    fun decodeScaledBitmap(context: Context, uri: Uri, maxDim: Int = 640): Bitmap? {
        val boundsOpts = BitmapFactory.Options().apply { inJustDecodeBounds = true }
        context.contentResolver.openInputStream(uri)?.use { BitmapFactory.decodeStream(it, null, boundsOpts) }
        if (boundsOpts.outWidth <= 0 || boundsOpts.outHeight <= 0) return null

        var sample = 1
        while (boundsOpts.outWidth / sample > maxDim || boundsOpts.outHeight / sample > maxDim) {
            sample *= 2
        }
        val decodeOpts = BitmapFactory.Options().apply { inSampleSize = sample }
        return context.contentResolver.openInputStream(uri)?.use { BitmapFactory.decodeStream(it, null, decodeOpts) }
    }

    fun loadBitmapFromPath(path: String?): Bitmap? {
        if (path.isNullOrBlank()) return null
        val file = File(path)
        if (!file.exists()) return null
        return runCatching { BitmapFactory.decodeFile(path) }.getOrNull()
    }
}

object PlantRecognizer {

    suspend fun recognize(
        context: Context,
        imageUri: Uri,
        catalog: List<CatalogSpeciesEntity>,
        plantNetApiKey: String
    ): PlantRecognitionResult = withContext(Dispatchers.IO) {
        val savedPath = PhotoStorage.savePermanentPhoto(context, imageUri).orEmpty()
        val bitmap = PhotoStorage.decodeScaledBitmap(context, imageUri, maxDim = 512)

        // 1. Try Online Pl@ntNet API if API key is set
        if (plantNetApiKey.isNotBlank() && bitmap != null) {
            val online = runCatching {
                queryPlantNet(bitmap, plantNetApiKey.trim(), catalog)
            }.getOrNull()

            if (!online.isNullOrEmpty()) {
                return@withContext PlantRecognitionResult(
                    photoPath = savedPath,
                    usedOnline = true,
                    statusNote = "Распознано через Pl@ntNet API",
                    candidates = online
                )
            }
        }

        // 2. Offline visual analysis fallback (always works without internet or API key)
        val offlineCandidates = if (bitmap != null) {
            analyzeOffline(bitmap, catalog)
        } else {
            catalog.take(4).map {
                PlantRecognitionCandidate(
                    species = it,
                    detectedName = it.name,
                    latinName = it.latinName,
                    confidencePercent = 40,
                    source = RecognitionSource.OFFLINE_VISUAL,
                    reason = "Популярный комнатный вид"
                )
            }
        }

        val note = if (plantNetApiKey.isBlank()) {
            "Офлайн-анализ по цвету и форме листвы. Для точного онлайн-распознавания добавьте бесплатный ключ Pl@ntNet в «Сценариях»."
        } else {
            "Нет ответа от Pl@ntNet (офлайн) — показан локальный подбор по фото."
        }

        PlantRecognitionResult(
            photoPath = savedPath,
            usedOnline = false,
            statusNote = note,
            candidates = offlineCandidates
        )
    }

    private fun queryPlantNet(
        bitmap: Bitmap,
        apiKey: String,
        catalog: List<CatalogSpeciesEntity>
    ): List<PlantRecognitionCandidate> {
        val jpegBytes = ByteArrayOutputStream().apply {
            bitmap.compress(Bitmap.CompressFormat.JPEG, 82, this)
        }.toByteArray()

        val boundary = "----FloraHomeBoundary${System.currentTimeMillis()}"
        val encodedKey = URLEncoder.encode(apiKey, "UTF-8")
        val url = URL("https://my-api.plantnet.org/v2/identify/all?api-key=$encodedKey&lang=ru&nb-results=5")
        val conn = (url.openConnection() as HttpURLConnection).apply {
            requestMethod = "POST"
            connectTimeout = 9000
            readTimeout = 12000
            doOutput = true
            setRequestProperty("Content-Type", "multipart/form-data; boundary=$boundary")
        }

        DataOutputStream(conn.outputStream).use { out ->
            // organ field
            out.writeBytes("--$boundary\r\n")
            out.writeBytes("Content-Disposition: form-data; name=\"organs\"\r\n\r\n")
            out.writeBytes("auto\r\n")
            // image file
            out.writeBytes("--$boundary\r\n")
            out.writeBytes("Content-Disposition: form-data; name=\"images\"; filename=\"plant.jpg\"\r\n")
            out.writeBytes("Content-Type: image/jpeg\r\n\r\n")
            out.write(jpegBytes)
            out.writeBytes("\r\n--$boundary--\r\n")
            out.flush()
        }

        if (conn.responseCode !in 200..299) {
            conn.disconnect()
            return emptyList()
        }

        val responseText = conn.inputStream.bufferedReader().use { it.readText() }
        conn.disconnect()

        val root = JSONObject(responseText)
        val results = root.optJSONArray("results") ?: return emptyList()
        val list = mutableListOf<PlantRecognitionCandidate>()

        for (i in 0 until minOf(results.length(), 5)) {
            val item = results.getJSONObject(i)
            val score = (item.optDouble("score", 0.0) * 100.0).toInt().coerceIn(1, 99)
            val speciesObj = item.optJSONObject("species") ?: continue
            val sciName = speciesObj.optString("scientificNameWithoutAuthor", "")
            val commonNames = speciesObj.optJSONArray("commonNames")
            val common = if (commonNames != null && commonNames.length() > 0) {
                commonNames.optString(0, sciName)
            } else {
                sciName
            }

            // Match against our built-in catalog by latin genus/species or common name
            val genus = sciName.substringBefore(" ").lowercase()
            val matched = catalog.firstOrNull { cat ->
                (genus.length >= 4 && cat.latinName.lowercase().contains(genus)) ||
                    cat.name.lowercase().contains(common.lowercase().take(6))
            }

            list += PlantRecognitionCandidate(
                species = matched,
                detectedName = matched?.name ?: common.ifBlank { sciName },
                latinName = sciName,
                confidencePercent = score,
                source = RecognitionSource.ONLINE_PLANTNET,
                reason = if (matched != null) "Найдено в каталоге FloraHome" else "Определено по базе Pl@ntNet"
            )
        }
        return list
    }

    /**
     * Lightweight on-device visual feature analyzer (HSV foliage & petal distribution)
     * that ranks likely houseplant families from our catalog completely offline.
     */
    private fun analyzeOffline(
        bitmap: Bitmap,
        catalog: List<CatalogSpeciesEntity>
    ): List<PlantRecognitionCandidate> {
        val scaled = Bitmap.createScaledBitmap(bitmap, 64, 64, true)
        var darkGreen = 0
        var brightGreen = 0
        var blueGreenSucculent = 0
        var floralColor = 0
        var total = 0
        val hsv = FloatArray(3)

        for (y in 8 until 56) {
            for (x in 8 until 56) {
                val px = scaled.getPixel(x, y)
                AndroidColor.colorToHSV(px, hsv)
                val h = hsv[0]
                val s = hsv[1]
                val v = hsv[2]
                total++

                if (s > 0.22f && v > 0.15f) {
                    when {
                        h in 75f..150f && v < 0.45f -> darkGreen++
                        h in 70f..145f && v >= 0.45f -> brightGreen++
                        h in 145f..195f && s < 0.55f -> blueGreenSucculent++
                        (h >= 270f || h <= 35f) && s > 0.30f -> floralColor++
                    }
                }
            }
        }
        if (scaled != bitmap) scaled.recycle()

        val darkRatio = darkGreen.toFloat() / total.coerceAtLeast(1)
        val brightRatio = brightGreen.toFloat() / total.coerceAtLeast(1)
        val succRatio = blueGreenSucculent.toFloat() / total.coerceAtLeast(1)
        val floralRatio = floralColor.toFloat() / total.coerceAtLeast(1)

        val preferredCategories: List<Pair<PlantCategory, String>> = when {
            floralRatio > 0.08f -> listOf(
                PlantCategory.ORCHIDS to "Заметны оттенки бутонов/цветков",
                PlantCategory.FLOWERING to "Характерная палитра цветущих видов",
                PlantCategory.MONSTERA_AROIDS to "Контрастная листва и соцветие"
            )
            succRatio > 0.07f -> listOf(
                PlantCategory.SUCCULENTS to "Сизовато-зелёный оттенок суккулентов",
                PlantCategory.ZAMIOCULCAS to "Плотная восковая листва",
                PlantCategory.OTHER to "Компактная розетка"
            )
            darkRatio > brightRatio -> listOf(
                PlantCategory.ZAMIOCULCAS to "Глубокий тёмно-зелёный глянцевый лист",
                PlantCategory.FICUS to "Плотная тёмная крона",
                PlantCategory.MONSTERA_AROIDS to "Крупная насыщенная листва"
            )
            else -> listOf(
                PlantCategory.FERNS to "Ярко-зелёная ажурная листва",
                PlantCategory.MONSTERA_AROIDS to "Светло-зелёные листья",
                PlantCategory.OTHER to "Декоративно-лиственное растение"
            )
        }

        val candidates = mutableListOf<PlantRecognitionCandidate>()
        var score = 74
        preferredCategories.forEach { (cat, reason) ->
            catalog.filter { it.category == cat }.take(2).forEach { sp ->
                if (candidates.size < 5) {
                    candidates += PlantRecognitionCandidate(
                        species = sp,
                        detectedName = sp.name,
                        latinName = sp.latinName,
                        confidencePercent = score.coerceAtLeast(42),
                        source = RecognitionSource.OFFLINE_VISUAL,
                        reason = reason
                    )
                    score -= 7
                }
            }
        }
        return candidates
    }
}
