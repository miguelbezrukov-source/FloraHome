package com.florahome.app.domain

import android.content.Context
import android.graphics.Bitmap
import android.graphics.Color as AndroidColor
import android.net.Uri
import android.util.Base64
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.withContext
import org.json.JSONArray
import org.json.JSONObject
import java.io.ByteArrayOutputStream
import java.io.OutputStreamWriter
import java.net.HttpURLConnection
import java.net.URL

enum class LeafSymptom(val titleRu: String) {
    AUTO("Только по фото"),
    YELLOW_LEAVES("Желтеют листья"),
    DRY_TIPS("Сухие кончики"),
    SPOTS_OR_POWDER("Пятна или налёт"),
    DROOPING("Поникли / вялые"),
    PESTS("Вредители / паутинка")
}

data class PlantDiagnosisResult(
    val photoPath: String,
    val issueTitle: String,
    val confidencePercent: Int,
    val summary: String,
    val steps: List<String>,
    val isHealthy: Boolean,
    val usedOnlineAi: Boolean
)

object PlantHealthDiagnoser {

    suspend fun diagnose(
        context: Context,
        imageUri: Uri,
        plantName: String?,
        symptomHint: LeafSymptom,
        geminiApiKey: String
    ): PlantDiagnosisResult = withContext(Dispatchers.IO) {
        val savedPath = PhotoStorage.savePermanentPhoto(context, imageUri).orEmpty()
        val bitmap = PhotoStorage.decodeScaledBitmap(context, imageUri, maxDim = 640)

        // 1. Try Gemini Vision online if API key is provided
        if (geminiApiKey.isNotBlank() && bitmap != null) {
            val online = runCatching {
                queryGeminiVision(bitmap, plantName, symptomHint, geminiApiKey.trim(), savedPath)
            }.getOrNull()
            if (online != null) return@withContext online
        }

        // 2. Offline visual leaf analysis + symptom refinement
        analyzeOfflineLeaf(bitmap, plantName, symptomHint, savedPath)
    }

    private fun queryGeminiVision(
        bitmap: Bitmap,
        plantName: String?,
        symptomHint: LeafSymptom,
        apiKey: String,
        photoPath: String
    ): PlantDiagnosisResult? {
        val jpegBytes = ByteArrayOutputStream().apply {
            bitmap.compress(Bitmap.CompressFormat.JPEG, 82, this)
        }.toByteArray()
        val b64 = Base64.encodeToString(jpegBytes, Base64.NO_WRAP)

        val prompt = buildString {
            append("Ты ботаник-диагност комнатных растений. Проанализируй фото листа/растения")
            if (!plantName.isNullOrBlank()) append(" ($plantName)")
            if (symptomHint != LeafSymptom.AUTO) append(". Пользователь заметил: ${symptomHint.titleRu}")
            append(". Верни ТОЛЬКО валидный JSON без markdown с полями: ")
            append("{\"issueTitle\":\"краткий диагноз на русском\",\"confidencePercent\":85,\"isHealthy\":false,\"summary\":\"1-2 предложения причины\",\"steps\":[\"шаг 1\",\"шаг 2\",\"шаг 3\"]}")
        }

        val body = JSONObject().apply {
            put("contents", JSONArray().apply {
                put(JSONObject().apply {
                    put("parts", JSONArray().apply {
                        put(JSONObject().apply { put("text", prompt) })
                        put(JSONObject().apply {
                            put("inline_data", JSONObject().apply {
                                put("mime_type", "image/jpeg")
                                put("data", b64)
                            })
                        })
                    })
                })
            })
        }

        val url = URL("https://generativelanguage.googleapis.com/v1beta/models/gemini-2.0-flash:generateContent?key=$apiKey")
        val conn = (url.openConnection() as HttpURLConnection).apply {
            requestMethod = "POST"
            connectTimeout = 10000
            readTimeout = 15000
            doOutput = true
            setRequestProperty("Content-Type", "application/json; charset=UTF-8")
        }

        OutputStreamWriter(conn.outputStream, Charsets.UTF_8).use { it.write(body.toString()) }
        if (conn.responseCode !in 200..299) {
            conn.disconnect()
            return null
        }

        val raw = conn.inputStream.bufferedReader().use { it.readText() }
        conn.disconnect()

        val root = JSONObject(raw)
        val text = root.optJSONArray("candidates")
            ?.optJSONObject(0)
            ?.optJSONObject("content")
            ?.optJSONArray("parts")
            ?.optJSONObject(0)
            ?.optString("text", "")
            ?.trim()
            ?: return null

        val cleanJson = text.removePrefix("```json").removePrefix("```").removeSuffix("```").trim()
        val parsed = JSONObject(cleanJson)
        val stepsArr = parsed.optJSONArray("steps")
        val steps = mutableListOf<String>()
        if (stepsArr != null) {
            for (i in 0 until stepsArr.length()) {
                steps += stepsArr.optString(i)
            }
        }

        return PlantDiagnosisResult(
            photoPath = photoPath,
            issueTitle = parsed.optString("issueTitle", "Диагностика завершена"),
            confidencePercent = parsed.optInt("confidencePercent", 82).coerceIn(30, 99),
            summary = parsed.optString("summary", ""),
            steps = steps.ifEmpty { listOf("Осмотрите корни и грунт", "Скорректируйте полив и освещение") },
            isHealthy = parsed.optBoolean("isHealthy", false),
            usedOnlineAi = true
        )
    }

    private fun analyzeOfflineLeaf(
        bitmap: Bitmap?,
        plantName: String?,
        symptomHint: LeafSymptom,
        photoPath: String
    ): PlantDiagnosisResult {
        var yellowPx = 0
        var brownDryPx = 0
        var darkRotPx = 0
        var palePowderPx = 0
        var healthyGreenPx = 0
        var total = 0

        if (bitmap != null) {
            val scaled = Bitmap.createScaledBitmap(bitmap, 72, 72, true)
            val hsv = FloatArray(3)
            for (y in 8 until 64) {
                for (x in 8 until 64) {
                    val px = scaled.getPixel(x, y)
                    AndroidColor.colorToHSV(px, hsv)
                    val h = hsv[0]
                    val s = hsv[1]
                    val v = hsv[2]
                    total++
                    when {
                        h in 38f..68f && s > 0.24f && v > 0.30f -> yellowPx++
                        h in 12f..38f && s > 0.22f && v in 0.16f..0.58f -> brownDryPx++
                        h in 72f..155f && s > 0.20f && v > 0.18f -> healthyGreenPx++
                        s < 0.14f && v > 0.80f -> palePowderPx++
                        v < 0.14f -> darkRotPx++
                    }
                }
            }
            if (scaled != bitmap) scaled.recycle()
        }

        val denom = total.coerceAtLeast(1).toFloat()
        val yellowRatio = yellowPx / denom
        val brownRatio = brownDryPx / denom
        val powderRatio = palePowderPx / denom
        val rotRatio = darkRotPx / denom
        val healthyRatio = healthyGreenPx / denom

        // Combine explicit symptom hint with visual leaf metrics
        return when {
            symptomHint == LeafSymptom.PESTS -> PlantDiagnosisResult(
                photoPath = photoPath,
                issueTitle = "Вероятны вредители (паутинный клещ / щитовка)",
                confidencePercent = 86,
                summary = "Сухой воздух и мелкие точки/паутинка на обратной стороне листа часто указывают на клеща.",
                steps = listOf(
                    "Изолируйте растение от соседних горшков",
                    "Устройте тёплый душ и протрите листья с обеих сторон мыльным раствором",
                    "Проведите обработку биопрепаратом (Фитоверм) с повтором через 5–7 дней"
                ),
                isHealthy = false,
                usedOnlineAi = false
            )
            symptomHint == LeafSymptom.DROOPING -> PlantDiagnosisResult(
                photoPath = photoPath,
                issueTitle = "Потеря тургора (недолив или залив корней)",
                confidencePercent = 84,
                summary = "Поникшие листья возникают при пересушке кома или, наоборот, при кислородном голодании корней в болоте.",
                steps = listOf(
                    "Проверьте грунт на глубине 3–4 см пальцем или шпажкой",
                    "Если грунт сухой — обильно пролейте тёплой водой и слейте остаток из поддона",
                    "Если грунт мокрый — просушите ком и не поливайте 4–5 дней"
                ),
                isHealthy = false,
                usedOnlineAi = false
            )
            symptomHint == LeafSymptom.YELLOW_LEAVES || yellowRatio > 0.10f -> PlantDiagnosisResult(
                photoPath = photoPath,
                issueTitle = "Возможный перелив / хлороз",
                confidencePercent = (74 + (yellowRatio * 80).toInt()).coerceIn(72, 91),
                summary = "На снимке заметны жёлтые участки листвы — чаще всего это избыточный полив, застой воды или нехватка железа/азота.",
                steps = listOf(
                    "Проверить влажность грунта в глубине горшка",
                    "Убрать лишнюю воду из поддона и отложить полив на 3–4 дня",
                    "При регулярном пожелтении внести хелат железа или комплексную подкормку"
                ),
                isHealthy = false,
                usedOnlineAi = false
            )
            symptomHint == LeafSymptom.DRY_TIPS || brownRatio > 0.11f -> PlantDiagnosisResult(
                photoPath = photoPath,
                issueTitle = "Сухой воздух или краевой ожог",
                confidencePercent = (72 + (brownRatio * 75).toInt()).coerceIn(70, 89),
                summary = "Коричневые подсохшие края обычно появляются от сухого воздуха радиаторов, жёсткой воды или прямого солнца.",
                steps = listOf(
                    "Отодвинуть горшок от батареи или прямого полуденного солнца",
                    "Повысить влажность (увлажнитель или поддон с влажным керамзитом)",
                    "Поливать отстоянной или фильтрованной водой комнатной температуры"
                ),
                isHealthy = false,
                usedOnlineAi = false
            )
            symptomHint == LeafSymptom.SPOTS_OR_POWDER || (powderRatio > 0.18f && healthyRatio > 0.15f) || rotRatio > 0.22f -> PlantDiagnosisResult(
                photoPath = photoPath,
                issueTitle = "Пятнистость / возможный грибок или налёт",
                confidencePercent = 78,
                summary = "Контрастные тёмные или белёсые участки на листе часто связаны с грибковой инфекцией при прохладной сырости.",
                steps = listOf(
                    "Прекратите опрыскивание по листу и обеспечьте приток свежего воздуха",
                    "Аккуратно удалите сильно поражённые листья чистыми ножницами",
                    "Обработайте биофунгицидом (Фитоспорин) по инструкции"
                ),
                isHealthy = false,
                usedOnlineAi = false
            )
            else -> PlantDiagnosisResult(
                photoPath = photoPath,
                issueTitle = "Явных повреждений не обнаружено",
                confidencePercent = 82,
                summary = "Листва${plantName?.let { " «$it»" } ?: ""} выглядит ровной и зелёной. Если проблема локальная — выберите симптом ниже или добавьте Gemini API-ключ для ИИ-разбора.",
                steps = listOf(
                    "Продолжайте обычный график полива по сезону",
                    "Раз в 2 недели протирайте листья от пыли влажной салфеткой",
                    "Осматривайте нижнюю сторону листа при каждом поливе"
                ),
                isHealthy = true,
                usedOnlineAi = false
            )
        }
    }
}
