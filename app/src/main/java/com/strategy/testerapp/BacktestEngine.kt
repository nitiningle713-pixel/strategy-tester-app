package com.strategy.testerapp

import kotlin.math.floor
import kotlin.math.max
import kotlin.math.min

object BacktestEngine {

    fun run(
        candles: List<Candle>,
        settings: IndicatorSettings,
        params: BacktestParams,
        timeframeLabel: String
    ): BacktestResult {
        val n = candles.size
        require(n >= 60) { "Not enough historical candles ($n). Try larger date range." }

        val closes = candles.map { it.close }
        val vols = candles.map { it.volume }

        // Pre-compute all indicator series once (super fast!)
        val emaFast = if (settings.emaEnabled) Indicators.ema(closes, settings.emaFast.coerceAtLeast(2)) else emptyList()
        val emaSlow = if (settings.emaEnabled) Indicators.ema(closes, settings.emaSlow.coerceAtLeast(3)) else emptyList()

        val smaFast = if (settings.smaEnabled) Indicators.sma(closes, settings.smaFast.coerceAtLeast(2)) else emptyList()
        val smaSlow = if (settings.smaEnabled) Indicators.sma(closes, settings.smaSlow.coerceAtLeast(3)) else emptyList()

        val stDir = if (settings.supertrendEnabled) Indicators.supertrend(candles, settings.supertrendPeriod.coerceAtLeast(3), settings.supertrendMultiplier) else emptyList()
        val psarDir = if (settings.psarEnabled) Indicators.psarDir(candles, settings.psarStep, settings.psarMaxStep) else emptyList()

        val tenkan = if (settings.ichimokuEnabled) Indicators.midpointHighLow(candles, settings.ichiTenkan.coerceAtLeast(3)) else emptyList()
        val kijun = if (settings.ichimokuEnabled) Indicators.midpointHighLow(candles, settings.ichiKijun.coerceAtLeast(5)) else emptyList()
        val senkouB = if (settings.ichimokuEnabled) Indicators.midpointHighLow(candles, settings.ichiSenkouB.coerceAtLeast(10)) else emptyList()

        val rsiVals = if (settings.rsiEnabled) Indicators.rsi(closes, settings.rsiPeriod.coerceAtLeast(5)) else emptyList()
        val macdRes = if (settings.macdEnabled) Indicators.macd(closes, settings.macdFast.coerceAtLeast(2), settings.macdSlow.coerceAtLeast(3), settings.macdSignal.coerceAtLeast(2)) else null
        val stochRes = if (settings.stochEnabled) Indicators.stochastic(candles, settings.stochK.coerceAtLeast(5), settings.stochD.coerceAtLeast(2)) else null
        val cciVals = if (settings.cciEnabled) Indicators.cci(candles, settings.cciPeriod.coerceAtLeast(5)) else emptyList()
        val willrVals = if (settings.willrEnabled) Indicators.williamsR(candles, settings.willrPeriod.coerceAtLeast(5)) else emptyList()
        val rocVals = if (settings.rocEnabled) Indicators.roc(closes, settings.rocPeriod.coerceAtLeast(2)) else emptyList()
        val mfiVals = if (settings.mfiEnabled) Indicators.mfi(candles, settings.mfiPeriod.coerceAtLeast(5)) else emptyList()

        val adxRes = if (settings.adxEnabled || settings.diEnabled) Indicators.adx(candles, settings.adxPeriod.coerceAtLeast(5)) else null
        val aroonRes = if (settings.aroonEnabled) Indicators.aroon(candles, settings.aroonPeriod.coerceAtLeast(5)) else null

        val bbMid = if (settings.bbEnabled) Indicators.sma(closes, settings.bbPeriod.coerceAtLeast(5)) else emptyList()
        val bbStd = if (settings.bbEnabled) Indicators.stdDev(closes, settings.bbPeriod.coerceAtLeast(5)) else emptyList()

        val kelMid = if (settings.keltnerEnabled) Indicators.ema(closes, settings.keltnerPeriod.coerceAtLeast(5)) else emptyList()
        val kelAtr = if (settings.keltnerEnabled) Indicators.atr(candles, settings.keltnerPeriod.coerceAtLeast(5)) else emptyList()

        val vwapVals = if (settings.vwapEnabled) Indicators.vwap(candles) else emptyList()
        val obvVals = if (settings.obvEnabled) Indicators.obv(candles) else emptyList()
        val obvEma = if (settings.obvEnabled) Indicators.ema(obvVals, settings.obvEmaPeriod.coerceAtLeast(3)) else emptyList()
        val volSma = if (settings.volumeEnabled) Indicators.sma(vols, settings.volumePeriod.coerceAtLeast(5)) else emptyList()

        val atrVals = Indicators.atr(candles, settings.atrPeriod.coerceAtLeast(5))

        // Daily pivot map (previous day's H/L/C)
        val dailyStats = LinkedHashMap<String, Triple<Double, Double, Double>>()
        for (c in candles) {
            val d = c.timestamp.take(10)
            val prev = dailyStats[d]
            if (prev == null) {
                dailyStats[d] = Triple(c.high, c.low, c.close)
            } else {
                dailyStats[d] = Triple(max(prev.first, c.high), min(prev.second, c.low), c.close)
            }
        }
        val orderedDates = dailyStats.keys.toList()
        val prevDayPivot = HashMap<String, Double>()
        for (di in 1 until orderedDates.size) {
            val prevStats = dailyStats[orderedDates[di - 1]]!!
            val pp = (prevStats.first + prevStats.second + prevStats.third) / 3.0
            prevDayPivot[orderedDates[di]] = if (settings.pivotType == PivotType.STANDARD) {
                pp
            } else {
                prevStats.third // Camarilla mid reference = previous close
            }
        }

        val startIdx = 55.coerceAtMost(n - 2)
        val trades = ArrayList<TradeRecord>()
        var equity = params.capital
        var peakEquity = equity
        var maxDrawdown = 0.0
        var i = startIdx
        var nextId = 1

        while (i < n - 1) {
            val c = candles[i]
            val a = atrVals[i]
            if (a <= 0.0) { i++; continue }

            val buyM = ArrayList<String>()
            val sellM = ArrayList<String>()
            var enabledCount = 0

            if (settings.emaEnabled) {
                enabledCount++
                if (emaFast[i] > emaSlow[i]) buyM.add("EMA")
                if (emaFast[i] < emaSlow[i]) sellM.add("EMA")
            }
            if (settings.smaEnabled) {
                enabledCount++
                if (smaFast[i] > smaSlow[i]) buyM.add("SMA")
                if (smaFast[i] < smaSlow[i]) sellM.add("SMA")
            }
            if (settings.supertrendEnabled) {
                enabledCount++
                if (stDir[i] == 1) buyM.add("ST")
                if (stDir[i] == -1) sellM.add("ST")
            }
            if (settings.psarEnabled) {
                enabledCount++
                if (psarDir[i] == 1) buyM.add("PSAR")
                if (psarDir[i] == -1) sellM.add("PSAR")
            }
            if (settings.ichimokuEnabled) {
                enabledCount++
                val spanA = (tenkan[i] + kijun[i]) / 2.0
                val cloudTop = max(spanA, senkouB[i])
                val cloudBot = min(spanA, senkouB[i])
                if (c.close > cloudTop && tenkan[i] > kijun[i]) buyM.add("Ichi")
                if (c.close < cloudBot && tenkan[i] < kijun[i]) sellM.add("Ichi")
            }
            if (settings.donchianEnabled) {
                enabledCount++
                val lb = settings.donchianPeriod.coerceAtLeast(5)
                val from = max(0, i - lb)
                var hh = Double.NEGATIVE_INFINITY; var ll = Double.POSITIVE_INFINITY
                for (j in from until i) {
                    if (candles[j].high > hh) hh = candles[j].high
                    if (candles[j].low < ll) ll = candles[j].low
                }
                if (c.close > hh) buyM.add("Donch")
                if (c.close < ll) sellM.add("Donch")
            }
            if (settings.rsiEnabled) {
                enabledCount++
                val r = rsiVals[i]
                if (r in settings.rsiBuyMin..settings.rsiBuyMax) buyM.add("RSI")
                if (r in settings.rsiSellMin..settings.rsiSellMax) sellM.add("RSI")
            }
            if (settings.macdEnabled && macdRes != null) {
                enabledCount++
                if (macdRes.macd[i] > macdRes.signal[i]) buyM.add("MACD")
                if (macdRes.macd[i] < macdRes.signal[i]) sellM.add("MACD")
            }
            if (settings.stochEnabled && stochRes != null) {
                enabledCount++
                val k = stochRes.k[i]; val d = stochRes.d[i]
                if (k > d && k in settings.stochBuyMin..settings.stochBuyMax) buyM.add("Stoch")
                if (k < d && k in settings.stochSellMin..settings.stochSellMax) sellM.add("Stoch")
            }
            if (settings.cciEnabled) {
                enabledCount++
                if (cciVals[i] >= settings.cciBuyLevel) buyM.add("CCI")
                if (cciVals[i] <= settings.cciSellLevel) sellM.add("CCI")
            }
            if (settings.willrEnabled) {
                enabledCount++
                if (willrVals[i] >= settings.willrBuyLevel) buyM.add("W%R")
                if (willrVals[i] <= settings.willrSellLevel) sellM.add("W%R")
            }
            if (settings.rocEnabled) {
                enabledCount++
                if (rocVals[i] >= settings.rocThreshold) buyM.add("ROC")
                if (rocVals[i] <= -settings.rocThreshold) sellM.add("ROC")
            }
            if (settings.mfiEnabled) {
                enabledCount++
                val m = mfiVals[i]
                if (m in settings.mfiBuyMin..settings.mfiBuyMax) buyM.add("MFI")
                if (m in settings.mfiSellMin..settings.mfiSellMax) sellM.add("MFI")
            }
            if (settings.adxEnabled && adxRes != null) {
                enabledCount++
                if (adxRes.adx[i] >= settings.adxMin) { buyM.add("ADX"); sellM.add("ADX") }
            }
            if (settings.diEnabled && adxRes != null) {
                enabledCount++
                if (adxRes.plusDi[i] > adxRes.minusDi[i]) buyM.add("+DI")
                if (adxRes.minusDi[i] > adxRes.plusDi[i]) sellM.add("-DI")
            }
            if (settings.aroonEnabled && aroonRes != null) {
                enabledCount++
                if (aroonRes.up[i] > aroonRes.down[i]) buyM.add("Aroon")
                if (aroonRes.down[i] > aroonRes.up[i]) sellM.add("Aroon")
            }
            if (settings.bbEnabled) {
                enabledCount++
                val upper = bbMid[i] + settings.bbStdDev * bbStd[i]
                val lower = bbMid[i] - settings.bbStdDev * bbStd[i]
                if (c.close > bbMid[i] && c.close < upper) buyM.add("BB")
                if (c.close < bbMid[i] && c.close > lower) sellM.add("BB")
            }
            if (settings.keltnerEnabled) {
                enabledCount++
                val ku = kelMid[i] + settings.keltnerMult * kelAtr[i]
                val kl = kelMid[i] - settings.keltnerMult * kelAtr[i]
                if (c.close > ku) buyM.add("Kelt")
                if (c.close < kl) sellM.add("Kelt")
            }
            if (settings.vwapEnabled) {
                enabledCount++
                if (c.close > vwapVals[i]) buyM.add("VWAP")
                if (c.close < vwapVals[i]) sellM.add("VWAP")
            }
            if (settings.obvEnabled) {
                enabledCount++
                if (obvVals[i] > obvEma[i]) buyM.add("OBV")
                if (obvVals[i] < obvEma[i]) sellM.add("OBV")
            }
            if (settings.volumeEnabled) {
                enabledCount++
                if (i > 0 && volSma[i - 1] > 0 && c.volume >= volSma[i - 1] * settings.volumeMultiplier) {
                    buyM.add("Vol"); sellM.add("Vol")
                }
            }
            if (settings.pivotEnabled) {
                enabledCount++
                val pp = prevDayPivot[c.timestamp.take(10)]
                if (pp != null) {
                    if (c.close > pp) buyM.add("Piv")
                    if (c.close < pp) sellM.add("Piv")
                }
            }
            if (settings.breakoutEnabled) {
                enabledCount++
                val lb = settings.breakoutLookback.coerceAtLeast(5)
                val from = max(0, i - lb)
                var hh = Double.NEGATIVE_INFINITY; var ll = Double.POSITIVE_INFINITY
                for (j in from until i) {
                    if (candles[j].high > hh) hh = candles[j].high
                    if (candles[j].low < ll) ll = candles[j].low
                }
                if (c.close > hh) buyM.add("BO")
                if (c.close < ll) sellM.add("BO")
            }

            if (enabledCount == 0) break

            val req = if (settings.ruleMode == SignalRuleMode.ALL) {
                enabledCount
            } else {
                min(enabledCount, settings.minMatchCount.coerceAtLeast(1))
            }

            val bullCandle = c.close > c.open
            val bearCandle = c.close < c.open

            val side = when {
                buyM.size >= req && bullCandle && params.sideFilter != TradeSideFilter.SELL_ONLY -> "BUY"
                sellM.size >= req && bearCandle && params.sideFilter != TradeSideFilter.BUY_ONLY -> "SELL"
                else -> null
            }

            if (side == null) { i++; continue }

            val entry = c.close
            val riskPerShare = (a * settings.atrSlMultiplier).coerceAtLeast(0.05)
            val rr = if (settings.exitTarget == ExitTargetMode.T1) settings.target1RR else settings.target2RR
            val sl = if (side == "BUY") entry - riskPerShare else entry + riskPerShare
            val target = if (side == "BUY") entry + riskPerShare * rr else entry - riskPerShare * rr

            val riskRupees = params.capital * (params.riskPercent / 100.0)
            val maxQtyByCap = floor(params.capital / entry).toInt().coerceAtLeast(1)
            val qty = min(maxQtyByCap, floor(riskRupees / riskPerShare).toInt().coerceAtLeast(1))

            val maxExitIdx = min(n - 1, i + params.maxHoldCandles.coerceAtLeast(3))
            var exitIdx = maxExitIdx
            var exitPrice = candles[maxExitIdx].close
            var exitReason = "TIME EXIT"

            for (j in (i + 1)..maxExitIdx) {
                val bar = candles[j]
                if (side == "BUY") {
                    if (bar.low <= sl) { exitIdx = j; exitPrice = sl; exitReason = "SL HIT"; break }
                    if (bar.high >= target) {
                        exitIdx = j; exitPrice = target
                        exitReason = if (settings.exitTarget == ExitTargetMode.T1) "T1 HIT" else "T2 HIT"
                        break
                    }
                } else {
                    if (bar.high >= sl) { exitIdx = j; exitPrice = sl; exitReason = "SL HIT"; break }
                    if (bar.low <= target) {
                        exitIdx = j; exitPrice = target
                        exitReason = if (settings.exitTarget == ExitTargetMode.T1) "T1 HIT" else "T2 HIT"
                        break
                    }
                }
            }

            val rawPnl = if (side == "BUY") (exitPrice - entry) * qty else (entry - exitPrice) * qty
            val netPnl = rawPnl - params.chargesPerTrade

            equity += netPnl
            if (equity > peakEquity) peakEquity = equity
            val dd = peakEquity - equity
            if (dd > maxDrawdown) maxDrawdown = dd

            trades.add(
                TradeRecord(
                    id = nextId++,
                    side = side,
                    entryTime = c.timestamp.replace("T", " ").take(16),
                    exitTime = candles[exitIdx].timestamp.replace("T", " ").take(16),
                    qty = qty,
                    entryPrice = entry,
                    exitPrice = exitPrice,
                    stopLoss = sl,
                    target = target,
                    exitReason = exitReason,
                    netPnl = netPnl,
                    matched = (if (side == "BUY") buyM else sellM).joinToString(",")
                )
            )

            i = exitIdx + 1
        }

        val wins = trades.count { it.netPnl > 0 }
        val losses = trades.count { it.netPnl <= 0 }
        val grossProfit = trades.filter { it.netPnl > 0 }.sumOf { it.netPnl }
        val grossLoss = trades.filter { it.netPnl < 0 }.sumOf { -it.netPnl }
        val netTotal = trades.sumOf { it.netPnl }
        val winRate = if (trades.isNotEmpty()) 100.0 * wins / trades.size else 0.0
        val pf = if (grossLoss > 0) grossProfit / grossLoss else if (grossProfit > 0) 99.9 else 0.0

        return BacktestResult(
            stockName = params.stockName,
            timeframeLabel = timeframeLabel,
            daysBack = params.daysBack,
            candleCount = n,
            totalTrades = trades.size,
            wins = wins,
            losses = losses,
            winRate = winRate,
            grossProfit = grossProfit,
            grossLoss = grossLoss,
            netPnl = netTotal,
            profitFactor = pf,
            maxDrawdown = maxDrawdown,
            trades = trades.reversed()
        )
    }
}
