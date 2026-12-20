package com.strategy.testerapp

import okhttp3.MediaType.Companion.toMediaType
import okhttp3.OkHttpClient
import okhttp3.Request
import okhttp3.RequestBody.Companion.toRequestBody
import org.json.JSONArray
import org.json.JSONObject
import java.time.LocalDateTime
import java.time.ZoneId
import java.time.format.DateTimeFormatter
import java.util.concurrent.TimeUnit

class AngelOneClient {
    private val http = OkHttpClient.Builder()
        .connectTimeout(25, TimeUnit.SECONDS)
        .readTimeout(45, TimeUnit.SECONDS)
        .build()

    private val jsonType = "application/json; charset=utf-8".toMediaType()
    private val istZone = ZoneId.of("Asia/Kolkata")
    private val apiDateFmt = DateTimeFormatter.ofPattern("yyyy-MM-dd HH:mm")

    var jwtToken: String? = null
        private set

    fun login(config: AppConfig): Result<String> = runCatching {
        require(config.clientId.isNotBlank()) { "Client ID missing in Settings" }
        require(config.apiKey.isNotBlank()) { "API Key missing in Settings" }
        require(config.pin.isNotBlank()) { "PIN missing in Settings" }
        require(config.totpSecret.isNotBlank()) { "TOTP Secret missing in Settings" }

        val totp = TotpUtil.generateTotp(config.totpSecret)
        val payload = JSONObject().apply {
            put("clientcode", config.clientId.trim())
            put("password", config.pin.trim())
            put("totp", totp)
        }

        val req = Request.Builder()
            .url("https://apiconnect.angelone.in/rest/auth/angelbroking/user/v1/loginByPassword")
            .post(payload.toString().toRequestBody(jsonType))
            .addHeader("Content-Type", "application/json")
            .addHeader("Accept", "application/json")
            .addHeader("X-UserType", "USER")
            .addHeader("X-SourceID", "WEB")
            .addHeader("X-ClientLocalIP", "127.0.0.1")
            .addHeader("X-ClientPublicIP", "127.0.0.1")
            .addHeader("X-MACAddress", "00:00:00:00:00:00")
            .addHeader("X-PrivateKey", config.apiKey.trim())
            .build()

        http.newCall(req).execute().use { resp ->
            val bodyStr = resp.body?.string().orEmpty()
            if (!resp.isSuccessful) throw Exception("Login HTTP ${resp.code}")
            val json = JSONObject(bodyStr)
            if (!json.optBoolean("status", false)) {
                throw Exception(json.optString("message", "Login failed"))
            }
            val token = json.getJSONObject("data").getString("jwtToken")
            jwtToken = token
            token
        }
    }

    fun fetchHistoricalChunked(
        config: AppConfig,
        token: String,
        interval: String,
        daysBack: Int
    ): List<Candle> {
        val auth = jwtToken ?: throw Exception("Not logged in")
        val chunkDays = when (interval) {
            "ONE_MINUTE" -> 10
            "FIVE_MINUTE", "FIFTEEN_MINUTE", "THIRTY_MINUTE" -> 30
            "ONE_HOUR" -> 90
            else -> 365
        }

        val now = LocalDateTime.now(istZone)
        var cursorFrom = now.minusDays(daysBack.toLong()).withHour(9).withMinute(15)
        val merged = LinkedHashMap<String, Candle>()

        while (cursorFrom.isBefore(now)) {
            val rawTo = cursorFrom.plusDays(chunkDays.toLong()).withHour(15).withMinute(30)
            val cursorTo = if (rawTo.isAfter(now)) now else rawTo

            val payload = JSONObject().apply {
                put("exchange", "NSE")
                put("symboltoken", token)
                put("interval", interval)
                put("fromdate", cursorFrom.format(apiDateFmt))
                put("todate", cursorTo.format(apiDateFmt))
            }

            val req = Request.Builder()
                .url("https://apiconnect.angelone.in/rest/secure/angelbroking/historical/v1/getCandleData")
                .post(payload.toString().toRequestBody(jsonType))
                .addHeader("Authorization", "Bearer $auth")
                .addHeader("Content-Type", "application/json")
                .addHeader("Accept", "application/json")
                .addHeader("X-UserType", "USER")
                .addHeader("X-SourceID", "WEB")
                .addHeader("X-ClientLocalIP", "127.0.0.1")
                .addHeader("X-ClientPublicIP", "127.0.0.1")
                .addHeader("X-MACAddress", "00:00:00:00:00:00")
                .addHeader("X-PrivateKey", config.apiKey.trim())
                .build()

            http.newCall(req).execute().use { resp ->
                val bodyStr = resp.body?.string().orEmpty()
                if (!resp.isSuccessful) throw Exception("Candle HTTP ${resp.code}")
                val json = JSONObject(bodyStr)
                if (!json.optBoolean("status", false)) {
                    throw Exception(json.optString("message", "Historical fetch failed"))
                }
                val arr = json.optJSONArray("data")
                if (arr != null) {
                    for (i in 0 until arr.length()) {
                        val row = arr.getJSONArray(i)
                        val ts = row.getString(0)
                        merged[ts] = Candle(
                            timestamp = ts,
                            open = row.getDouble(1),
                            high = row.getDouble(2),
                            low = row.getDouble(3),
                            close = row.getDouble(4),
                            volume = row.getDouble(5)
                        )
                    }
                }
            }

            cursorFrom = cursorTo.plusDays(1).withHour(9).withMinute(15)
            if (cursorFrom.isBefore(now)) Thread.sleep(450)
        }

        return merged.values.sortedBy { it.timestamp }
    }

    fun fetchNseEqScripMap(): Map<String, String> {
        val req = Request.Builder()
            .url("https://margincalculator.angelbroking.com/OpenAPI_File/files/OpenAPIScripMaster.json")
            .get()
            .build()

        http.newCall(req).execute().use { resp ->
            if (!resp.isSuccessful) throw Exception("ScripMaster HTTP ${resp.code}")
            val raw = resp.body?.string().orEmpty()
            val arr = JSONArray(raw)
            val map = HashMap<String, String>(4096)
            for (i in 0 until arr.length()) {
                val o = arr.getJSONObject(i)
                val exch = o.optString("exch_seg", "")
                val sym = o.optString("symbol", "")
                if (exch == "NSE" && sym.endsWith("-EQ")) {
                    map[sym.uppercase()] = o.optString("token", "")
                }
            }
            return map
        }
    }
}
