package com.strategy.testerapp

import android.content.Context
import org.json.JSONArray
import org.json.JSONObject

class Storage(context: Context) {
    private val prefs = context.getSharedPreferences("strategy_tester_prefs", Context.MODE_PRIVATE)

    fun saveConfig(c: AppConfig) {
        prefs.edit().putString("config", JSONObject().apply {
            put("clientId", c.clientId)
            put("apiKey", c.apiKey)
            put("pin", c.pin)
            put("totpSecret", c.totpSecret)
        }.toString()).apply()
    }

    fun loadConfig(): AppConfig {
        val raw = prefs.getString("config", null) ?: return AppConfig()
        return runCatching {
            val o = JSONObject(raw)
            AppConfig(
                clientId = o.optString("clientId", ""),
                apiKey = o.optString("apiKey", ""),
                pin = o.optString("pin", ""),
                totpSecret = o.optString("totpSecret", "")
            )
        }.getOrDefault(AppConfig())
    }

    fun saveParams(p: BacktestParams) {
        prefs.edit().putString("params", JSONObject().apply {
            put("symbol", p.symbol)
            put("stockName", p.stockName)
            put("timeframe", p.timeframe)
            put("daysBack", p.daysBack)
            put("capital", p.capital)
            put("riskPercent", p.riskPercent)
            put("chargesPerTrade", p.chargesPerTrade)
            put("maxHoldCandles", p.maxHoldCandles)
            put("sideFilter", p.sideFilter.name)
        }.toString()).apply()
    }

    fun loadParams(): BacktestParams {
        val raw = prefs.getString("params", null) ?: return BacktestParams()
        return runCatching {
            val o = JSONObject(raw)
            BacktestParams(
                symbol = o.optString("symbol", "RELIANCE-EQ"),
                stockName = o.optString("stockName", "RELIANCE"),
                timeframe = o.optString("timeframe", "FIVE_MINUTE"),
                daysBack = o.optInt("daysBack", 30),
                capital = o.optDouble("capital", 100000.0),
                riskPercent = o.optDouble("riskPercent", 1.0),
                chargesPerTrade = o.optDouble("chargesPerTrade", 40.0),
                maxHoldCandles = o.optInt("maxHoldCandles", 24),
                sideFilter = runCatching { TradeSideFilter.valueOf(o.optString("sideFilter", "BOTH")) }
                    .getOrDefault(TradeSideFilter.BOTH)
            )
        }.getOrDefault(BacktestParams())
    }

    fun saveIndicators(s: IndicatorSettings) {
        val o = JSONObject().apply {
            put("ruleMode", s.ruleMode.name)
            put("minMatchCount", s.minMatchCount)
            put("emaEnabled", s.emaEnabled); put("emaFast", s.emaFast); put("emaSlow", s.emaSlow)
            put("smaEnabled", s.smaEnabled); put("smaFast", s.smaFast); put("smaSlow", s.smaSlow)
            put("supertrendEnabled", s.supertrendEnabled); put("supertrendPeriod", s.supertrendPeriod); put("supertrendMultiplier", s.supertrendMultiplier)
            put("psarEnabled", s.psarEnabled); put("psarStep", s.psarStep); put("psarMaxStep", s.psarMaxStep)
            put("ichimokuEnabled", s.ichimokuEnabled); put("ichiTenkan", s.ichiTenkan); put("ichiKijun", s.ichiKijun); put("ichiSenkouB", s.ichiSenkouB)
            put("donchianEnabled", s.donchianEnabled); put("donchianPeriod", s.donchianPeriod)
            put("rsiEnabled", s.rsiEnabled); put("rsiPeriod", s.rsiPeriod)
            put("rsiBuyMin", s.rsiBuyMin); put("rsiBuyMax", s.rsiBuyMax)
            put("rsiSellMin", s.rsiSellMin); put("rsiSellMax", s.rsiSellMax)
            put("macdEnabled", s.macdEnabled); put("macdFast", s.macdFast); put("macdSlow", s.macdSlow); put("macdSignal", s.macdSignal)
            put("stochEnabled", s.stochEnabled); put("stochK", s.stochK); put("stochD", s.stochD)
            put("stochBuyMin", s.stochBuyMin); put("stochBuyMax", s.stochBuyMax)
            put("stochSellMin", s.stochSellMin); put("stochSellMax", s.stochSellMax)
            put("cciEnabled", s.cciEnabled); put("cciPeriod", s.cciPeriod); put("cciBuyLevel", s.cciBuyLevel); put("cciSellLevel", s.cciSellLevel)
            put("willrEnabled", s.willrEnabled); put("willrPeriod", s.willrPeriod); put("willrBuyLevel", s.willrBuyLevel); put("willrSellLevel", s.willrSellLevel)
            put("rocEnabled", s.rocEnabled); put("rocPeriod", s.rocPeriod); put("rocThreshold", s.rocThreshold)
            put("mfiEnabled", s.mfiEnabled); put("mfiPeriod", s.mfiPeriod)
            put("mfiBuyMin", s.mfiBuyMin); put("mfiBuyMax", s.mfiBuyMax)
            put("mfiSellMin", s.mfiSellMin); put("mfiSellMax", s.mfiSellMax)
            put("adxEnabled", s.adxEnabled); put("adxPeriod", s.adxPeriod); put("adxMin", s.adxMin)
            put("diEnabled", s.diEnabled)
            put("aroonEnabled", s.aroonEnabled); put("aroonPeriod", s.aroonPeriod)
            put("bbEnabled", s.bbEnabled); put("bbPeriod", s.bbPeriod); put("bbStdDev", s.bbStdDev)
            put("keltnerEnabled", s.keltnerEnabled); put("keltnerPeriod", s.keltnerPeriod); put("keltnerMult", s.keltnerMult)
            put("vwapEnabled", s.vwapEnabled)
            put("obvEnabled", s.obvEnabled); put("obvEmaPeriod", s.obvEmaPeriod)
            put("volumeEnabled", s.volumeEnabled); put("volumePeriod", s.volumePeriod); put("volumeMultiplier", s.volumeMultiplier)
            put("pivotEnabled", s.pivotEnabled); put("pivotType", s.pivotType.name)
            put("breakoutEnabled", s.breakoutEnabled); put("breakoutLookback", s.breakoutLookback)
            put("atrPeriod", s.atrPeriod); put("atrSlMultiplier", s.atrSlMultiplier)
            put("target1RR", s.target1RR); put("target2RR", s.target2RR)
            put("exitTarget", s.exitTarget.name)
        }
        prefs.edit().putString("indicators", o.toString()).apply()
    }

    fun loadIndicators(): IndicatorSettings {
        val raw = prefs.getString("indicators", null) ?: return IndicatorSettings()
        return runCatching {
            val o = JSONObject(raw)
            IndicatorSettings(
                ruleMode = runCatching { SignalRuleMode.valueOf(o.optString("ruleMode", "ALL")) }.getOrDefault(SignalRuleMode.ALL),
                minMatchCount = o.optInt("minMatchCount", 4),
                emaEnabled = o.optBoolean("emaEnabled", true),
                emaFast = o.optInt("emaFast", 9), emaSlow = o.optInt("emaSlow", 21),
                smaEnabled = o.optBoolean("smaEnabled", false),
                smaFast = o.optInt("smaFast", 20), smaSlow = o.optInt("smaSlow", 50),
                supertrendEnabled = o.optBoolean("supertrendEnabled", false),
                supertrendPeriod = o.optInt("supertrendPeriod", 10), supertrendMultiplier = o.optDouble("supertrendMultiplier", 3.0),
                psarEnabled = o.optBoolean("psarEnabled", false),
                psarStep = o.optDouble("psarStep", 0.02), psarMaxStep = o.optDouble("psarMaxStep", 0.2),
                ichimokuEnabled = o.optBoolean("ichimokuEnabled", false),
                ichiTenkan = o.optInt("ichiTenkan", 9), ichiKijun = o.optInt("ichiKijun", 26), ichiSenkouB = o.optInt("ichiSenkouB", 52),
                donchianEnabled = o.optBoolean("donchianEnabled", false),
                donchianPeriod = o.optInt("donchianPeriod", 20),
                rsiEnabled = o.optBoolean("rsiEnabled", false),
                rsiPeriod = o.optInt("rsiPeriod", 14),
                rsiBuyMin = o.optDouble("rsiBuyMin", 55.0), rsiBuyMax = o.optDouble("rsiBuyMax", 72.0),
                rsiSellMin = o.optDouble("rsiSellMin", 28.0), rsiSellMax = o.optDouble("rsiSellMax", 45.0),
                macdEnabled = o.optBoolean("macdEnabled", false),
                macdFast = o.optInt("macdFast", 12), macdSlow = o.optInt("macdSlow", 26), macdSignal = o.optInt("macdSignal", 9),
                stochEnabled = o.optBoolean("stochEnabled", false),
                stochK = o.optInt("stochK", 14), stochD = o.optInt("stochD", 3),
                stochBuyMin = o.optDouble("stochBuyMin", 50.0), stochBuyMax = o.optDouble("stochBuyMax", 85.0),
                stochSellMin = o.optDouble("stochSellMin", 15.0), stochSellMax = o.optDouble("stochSellMax", 50.0),
                cciEnabled = o.optBoolean("cciEnabled", false),
                cciPeriod = o.optInt("cciPeriod", 20), cciBuyLevel = o.optDouble("cciBuyLevel", 100.0), cciSellLevel = o.optDouble("cciSellLevel", -100.0),
                willrEnabled = o.optBoolean("willrEnabled", false),
                willrPeriod = o.optInt("willrPeriod", 14), willrBuyLevel = o.optDouble("willrBuyLevel", -20.0), willrSellLevel = o.optDouble("willrSellLevel", -80.0),
                rocEnabled = o.optBoolean("rocEnabled", false),
                rocPeriod = o.optInt("rocPeriod", 12), rocThreshold = o.optDouble("rocThreshold", 0.2),
                mfiEnabled = o.optBoolean("mfiEnabled", false),
                mfiPeriod = o.optInt("mfiPeriod", 14),
                mfiBuyMin = o.optDouble("mfiBuyMin", 50.0), mfiBuyMax = o.optDouble("mfiBuyMax", 80.0),
                mfiSellMin = o.optDouble("mfiSellMin", 20.0), mfiSellMax = o.optDouble("mfiSellMax", 50.0),
                adxEnabled = o.optBoolean("adxEnabled", true),
                adxPeriod = o.optInt("adxPeriod", 14), adxMin = o.optDouble("adxMin", 22.0),
                diEnabled = o.optBoolean("diEnabled", true),
                aroonEnabled = o.optBoolean("aroonEnabled", false),
                aroonPeriod = o.optInt("aroonPeriod", 14),
                bbEnabled = o.optBoolean("bbEnabled", false),
                bbPeriod = o.optInt("bbPeriod", 20), bbStdDev = o.optDouble("bbStdDev", 2.0),
                keltnerEnabled = o.optBoolean("keltnerEnabled", false),
                keltnerPeriod = o.optInt("keltnerPeriod", 20), keltnerMult = o.optDouble("keltnerMult", 1.5),
                vwapEnabled = o.optBoolean("vwapEnabled", true),
                obvEnabled = o.optBoolean("obvEnabled", false),
                obvEmaPeriod = o.optInt("obvEmaPeriod", 14),
                volumeEnabled = o.optBoolean("volumeEnabled", true),
                volumePeriod = o.optInt("volumePeriod", 20), volumeMultiplier = o.optDouble("volumeMultiplier", 1.2),
                pivotEnabled = o.optBoolean("pivotEnabled", false),
                pivotType = runCatching { PivotType.valueOf(o.optString("pivotType", "STANDARD")) }.getOrDefault(PivotType.STANDARD),
                breakoutEnabled = o.optBoolean("breakoutEnabled", false),
                breakoutLookback = o.optInt("breakoutLookback", 20),
                atrPeriod = o.optInt("atrPeriod", 14),
                atrSlMultiplier = o.optDouble("atrSlMultiplier", 1.5),
                target1RR = o.optDouble("target1RR", 1.5),
                target2RR = o.optDouble("target2RR", 2.5),
                exitTarget = runCatching { ExitTargetMode.valueOf(o.optString("exitTarget", "T1")) }.getOrDefault(ExitTargetMode.T1)
            )
        }.getOrDefault(IndicatorSettings())
    }

    fun saveStocks(stocks: List<StockItem>) {
        val arr = JSONArray()
        stocks.forEach {
            arr.put(JSONObject().apply {
                put("symbol", it.symbol)
                put("name", it.name)
                put("token", it.token)
                put("isCustom", it.isCustom)
            })
        }
        prefs.edit().putString("stocks", arr.toString()).apply()
    }

    fun loadStocks(): List<StockItem> {
        val raw = prefs.getString("stocks", null) ?: return defaultWatchlist()
        return runCatching {
            val arr = JSONArray(raw)
            val list = ArrayList<StockItem>()
            for (i in 0 until arr.length()) {
                val o = arr.getJSONObject(i)
                list.add(
                    StockItem(
                        symbol = o.getString("symbol"),
                        name = o.optString("name", o.getString("symbol").removeSuffix("-EQ")),
                        token = o.optString("token", ""),
                        isCustom = o.optBoolean("isCustom", false)
                    )
                )
            }
            if (list.isEmpty()) defaultWatchlist() else list
        }.getOrDefault(defaultWatchlist())
    }

    companion object {
        val DEFAULT_NAMES = listOf(
            "ADANIENT", "ADANIPORTS", "APOLLOHOSP", "ASIANPAINT", "AUBANK",
            "AXISBANK", "BAJAJ-AUTO", "BAJAJFINSV", "BAJFINANCE", "BANDHANBNK",
            "BANKBARODA", "BEL", "BHARTIARTL", "BPCL", "BRITANNIA",
            "CANBK", "CHOLAFIN", "CIPLA", "COALINDIA", "DRREDDY",
            "EICHERMOT", "ETERNAL", "FEDERALBNK", "GRASIM", "HCLTECH",
            "HDFCBANK", "HDFCLIFE", "HEROMOTOCO", "HINDALCO", "HINDUNILVR",
            "ICICIBANK", "ICICIGI", "ICICIPRULI", "IDFCFIRSTB", "INDUSINDBK",
            "INFY", "ITC", "JIOFIN", "JSWSTEEL", "KOTAKBANK",
            "LICHSGFIN", "LT", "M&M", "MARUTI", "MUTHOOTFIN",
            "NESTLEIND", "NTPC", "ONGC", "PFC", "PNB",
            "POWERGRID", "RECLTD", "RELIANCE", "SBICARD", "SBILIFE",
            "SBIN", "SHRIRAMFIN", "SUNPHARMA", "TATACONSUM", "TATAMOTORS",
            "TATASTEEL", "TCS", "TECHM", "TITAN", "TRENT",
            "ULTRACEMCO", "WIPRO"
        )

        fun defaultWatchlist(): List<StockItem> = DEFAULT_NAMES.map { name ->
            StockItem(symbol = "$name-EQ", name = name, token = "", isCustom = false)
        }
    }
}
