package com.strategy.testerapp

import kotlin.math.abs
import kotlin.math.max
import kotlin.math.min
import kotlin.math.sqrt

object Indicators {

    fun ema(values: List<Double>, period: Int): List<Double> {
        if (values.isEmpty() || period <= 0) return emptyList()
        val k = 2.0 / (period + 1.0)
        val out = MutableList(values.size) { 0.0 }
        out[0] = values[0]
        for (i in 1 until values.size) {
            out[i] = values[i] * k + out[i - 1] * (1.0 - k)
        }
        return out
    }

    fun sma(values: List<Double>, period: Int): List<Double> {
        val out = MutableList(values.size) { 0.0 }
        if (period <= 0) return out
        var sum = 0.0
        for (i in values.indices) {
            sum += values[i]
            if (i >= period) sum -= values[i - period]
            out[i] = if (i >= period - 1) sum / period else sum / (i + 1)
        }
        return out
    }

    fun stdDev(values: List<Double>, period: Int): List<Double> {
        val out = MutableList(values.size) { 0.0 }
        val mean = sma(values, period)
        for (i in values.indices) {
            val start = max(0, i - period + 1)
            val count = i - start + 1
            var sq = 0.0
            for (j in start..i) {
                val d = values[j] - mean[i]
                sq += d * d
            }
            out[i] = sqrt(sq / count)
        }
        return out
    }

    fun trueRanges(candles: List<Candle>): List<Double> {
        if (candles.isEmpty()) return emptyList()
        val tr = MutableList(candles.size) { 0.0 }
        tr[0] = candles[0].high - candles[0].low
        for (i in 1 until candles.size) {
            val h = candles[i].high
            val l = candles[i].low
            val prevC = candles[i - 1].close
            tr[i] = max(h - l, max(abs(h - prevC), abs(l - prevC)))
        }
        return tr
    }

    fun atr(candles: List<Candle>, period: Int): List<Double> {
        val tr = trueRanges(candles)
        val out = MutableList(candles.size) { 0.0 }
        if (candles.size < period || period <= 0) return out
        var sum = 0.0
        for (i in 0 until period) sum += tr[i]
        out[period - 1] = sum / period
        for (i in period until candles.size) {
            out[i] = (out[i - 1] * (period - 1) + tr[i]) / period
        }
        return out
    }

    fun rsi(closes: List<Double>, period: Int): List<Double> {
        val out = MutableList(closes.size) { 50.0 }
        if (closes.size <= period) return out
        var gainSum = 0.0; var lossSum = 0.0
        for (i in 1..period) {
            val diff = closes[i] - closes[i - 1]
            if (diff >= 0) gainSum += diff else lossSum -= diff
        }
        var avgGain = gainSum / period; var avgLoss = lossSum / period
        out[period] = if (avgLoss == 0.0) 100.0 else 100.0 - (100.0 / (1.0 + avgGain / avgLoss))
        for (i in period + 1 until closes.size) {
            val diff = closes[i] - closes[i - 1]
            avgGain = (avgGain * (period - 1) + max(0.0, diff)) / period
            avgLoss = (avgLoss * (period - 1) + max(0.0, -diff)) / period
            out[i] = if (avgLoss == 0.0) 100.0 else 100.0 - (100.0 / (1.0 + avgGain / avgLoss))
        }
        return out
    }

    data class AdxResult(val adx: List<Double>, val plusDi: List<Double>, val minusDi: List<Double>)

    fun adx(candles: List<Candle>, period: Int): AdxResult {
        val n = candles.size
        val adxList = MutableList(n) { 0.0 }
        val plusDiList = MutableList(n) { 0.0 }
        val minusDiList = MutableList(n) { 0.0 }
        if (n <= period * 2) return AdxResult(adxList, plusDiList, minusDiList)

        val tr = trueRanges(candles)
        val plusDm = MutableList(n) { 0.0 }
        val minusDm = MutableList(n) { 0.0 }
        for (i in 1 until n) {
            val up = candles[i].high - candles[i - 1].high
            val dn = candles[i - 1].low - candles[i].low
            plusDm[i] = if (up > dn && up > 0) up else 0.0
            minusDm[i] = if (dn > up && dn > 0) dn else 0.0
        }

        var sTr = 0.0; var sP = 0.0; var sM = 0.0
        for (i in 1..period) { sTr += tr[i]; sP += plusDm[i]; sM += minusDm[i] }
        val dx = MutableList(n) { 0.0 }
        for (i in period until n) {
            if (i > period) {
                sTr = sTr - sTr / period + tr[i]
                sP = sP - sP / period + plusDm[i]
                sM = sM - sM / period + minusDm[i]
            }
            val pDi = if (sTr > 0) 100.0 * sP / sTr else 0.0
            val mDi = if (sTr > 0) 100.0 * sM / sTr else 0.0
            plusDiList[i] = pDi; minusDiList[i] = mDi
            val sum = pDi + mDi
            dx[i] = if (sum > 0) 100.0 * abs(pDi - mDi) / sum else 0.0
        }
        var dxSum = 0.0
        for (i in period until period * 2) dxSum += dx[i]
        adxList[period * 2 - 1] = dxSum / period
        for (i in period * 2 until n) adxList[i] = (adxList[i - 1] * (period - 1) + dx[i]) / period
        return AdxResult(adxList, plusDiList, minusDiList)
    }

    fun vwap(candles: List<Candle>): List<Double> {
        val out = MutableList(candles.size) { 0.0 }
        var cumPv = 0.0; var cumVol = 0.0; var lastDate = ""
        for (i in candles.indices) {
            val c = candles[i]
            val date = c.timestamp.take(10)
            if (date != lastDate) { cumPv = 0.0; cumVol = 0.0; lastDate = date }
            val tp = (c.high + c.low + c.close) / 3.0
            cumPv += tp * c.volume; cumVol += c.volume
            out[i] = if (cumVol > 0) cumPv / cumVol else tp
        }
        return out
    }

    data class MacdResult(val macd: List<Double>, val signal: List<Double>)

    fun macd(closes: List<Double>, fast: Int, slow: Int, sig: Int): MacdResult {
        val f = ema(closes, fast); val s = ema(closes, slow)
        val line = closes.indices.map { f[it] - s[it] }
        return MacdResult(line, ema(line, sig))
    }

    fun supertrend(candles: List<Candle>, period: Int, mult: Double): List<Int> {
        val n = candles.size
        val dir = MutableList(n) { 1 }
        if (n < period) return dir
        val a = atr(candles, period)
        val fu = MutableList(n) { 0.0 }; val fl = MutableList(n) { 0.0 }
        for (i in candles.indices) {
            val hl2 = (candles[i].high + candles[i].low) / 2.0
            val bu = hl2 + mult * a[i]; val bl = hl2 - mult * a[i]
            if (i == 0) {
                fu[i] = bu; fl[i] = bl; dir[i] = 1
            } else {
                fu[i] = if (bu < fu[i - 1] || candles[i - 1].close > fu[i - 1]) bu else fu[i - 1]
                fl[i] = if (bl > fl[i - 1] || candles[i - 1].close < fl[i - 1]) bl else fl[i - 1]
                dir[i] = when {
                    dir[i - 1] == -1 && candles[i].close > fu[i] -> 1
                    dir[i - 1] == 1 && candles[i].close < fl[i] -> -1
                    else -> dir[i - 1]
                }
            }
        }
        return dir
    }

    // Parabolic SAR direction (+1 bullish / -1 bearish)
    fun psarDir(candles: List<Candle>, step: Double, maxStep: Double): List<Int> {
        val n = candles.size
        val dir = MutableList(n) { 1 }
        if (n < 3) return dir
        var bull = candles[1].close >= candles[0].close
        var af = step
        var ep = if (bull) candles[0].high else candles[0].low
        var sar = if (bull) candles[0].low else candles[0].high

        for (i in 1 until n) {
            sar += af * (ep - sar)
            if (bull) {
                if (i >= 2) sar = min(sar, min(candles[i - 1].low, candles[i - 2].low))
                if (candles[i].low < sar) {
                    bull = false; sar = ep; ep = candles[i].low; af = step
                } else if (candles[i].high > ep) {
                    ep = candles[i].high; af = min(maxStep, af + step)
                }
            } else {
                if (i >= 2) sar = max(sar, max(candles[i - 1].high, candles[i - 2].high))
                if (candles[i].high > sar) {
                    bull = true; sar = ep; ep = candles[i].high; af = step
                } else if (candles[i].low < ep) {
                    ep = candles[i].low; af = min(maxStep, af + step)
                }
            }
            dir[i] = if (bull) 1 else -1
        }
        return dir
    }

    data class StochResult(val k: List<Double>, val d: List<Double>)

    fun stochastic(candles: List<Candle>, kPeriod: Int, dPeriod: Int): StochResult {
        val n = candles.size
        val kList = MutableList(n) { 50.0 }
        for (i in kPeriod - 1 until n) {
            var hh = Double.NEGATIVE_INFINITY; var ll = Double.POSITIVE_INFINITY
            for (j in (i - kPeriod + 1)..i) {
                if (candles[j].high > hh) hh = candles[j].high
                if (candles[j].low < ll) ll = candles[j].low
            }
            val span = hh - ll
            kList[i] = if (span > 0) 100.0 * (candles[i].close - ll) / span else 50.0
        }
        return StochResult(kList, sma(kList, dPeriod))
    }

    fun cci(candles: List<Candle>, period: Int): List<Double> {
        val n = candles.size
        val tp = candles.map { (it.high + it.low + it.close) / 3.0 }
        val tpSma = sma(tp, period)
        val out = MutableList(n) { 0.0 }
        for (i in period - 1 until n) {
            var devSum = 0.0
            for (j in (i - period + 1)..i) devSum += abs(tp[j] - tpSma[i])
            val meanDev = devSum / period
            out[i] = if (meanDev > 0) (tp[i] - tpSma[i]) / (0.015 * meanDev) else 0.0
        }
        return out
    }

    fun williamsR(candles: List<Candle>, period: Int): List<Double> {
        val n = candles.size
        val out = MutableList(n) { -50.0 }
        for (i in period - 1 until n) {
            var hh = Double.NEGATIVE_INFINITY; var ll = Double.POSITIVE_INFINITY
            for (j in (i - period + 1)..i) {
                if (candles[j].high > hh) hh = candles[j].high
                if (candles[j].low < ll) ll = candles[j].low
            }
            val span = hh - ll
            out[i] = if (span > 0) -100.0 * (hh - candles[i].close) / span else -50.0
        }
        return out
    }

    fun roc(closes: List<Double>, period: Int): List<Double> {
        val out = MutableList(closes.size) { 0.0 }
        for (i in period until closes.size) {
            val prev = closes[i - period]
            out[i] = if (prev > 0) 100.0 * (closes[i] - prev) / prev else 0.0
        }
        return out
    }

    fun mfi(candles: List<Candle>, period: Int): List<Double> {
        val n = candles.size
        val out = MutableList(n) { 50.0 }
        val tp = candles.map { (it.high + it.low + it.close) / 3.0 }
        val pos = MutableList(n) { 0.0 }; val neg = MutableList(n) { 0.0 }
        for (i in 1 until n) {
            val mf = tp[i] * candles[i].volume
            if (tp[i] > tp[i - 1]) pos[i] = mf else if (tp[i] < tp[i - 1]) neg[i] = mf
        }
        for (i in period until n) {
            var pSum = 0.0; var nSum = 0.0
            for (j in (i - period + 1)..i) { pSum += pos[j]; nSum += neg[j] }
            out[i] = if (nSum == 0.0) 100.0 else 100.0 - 100.0 / (1.0 + pSum / nSum)
        }
        return out
    }

    data class AroonResult(val up: List<Double>, val down: List<Double>)

    fun aroon(candles: List<Candle>, period: Int): AroonResult {
        val n = candles.size
        val up = MutableList(n) { 50.0 }; val dn = MutableList(n) { 50.0 }
        for (i in period until n) {
            var maxIdx = i; var minIdx = i
            for (j in (i - period)..i) {
                if (candles[j].high >= candles[maxIdx].high) maxIdx = j
                if (candles[j].low <= candles[minIdx].low) minIdx = j
            }
            up[i] = 100.0 * (period - (i - maxIdx)) / period
            dn[i] = 100.0 * (period - (i - minIdx)) / period
        }
        return AroonResult(up, dn)
    }

    fun obv(candles: List<Candle>): List<Double> {
        val out = MutableList(candles.size) { 0.0 }
        for (i in 1 until candles.size) {
            out[i] = when {
                candles[i].close > candles[i - 1].close -> out[i - 1] + candles[i].volume
                candles[i].close < candles[i - 1].close -> out[i - 1] - candles[i].volume
                else -> out[i - 1]
            }
        }
        return out
    }

    fun midpointHighLow(candles: List<Candle>, period: Int): List<Double> {
        val n = candles.size
        val out = MutableList(n) { candles[it].close }
        for (i in period - 1 until n) {
            var hh = Double.NEGATIVE_INFINITY; var ll = Double.POSITIVE_INFINITY
            for (j in (i - period + 1)..i) {
                if (candles[j].high > hh) hh = candles[j].high
                if (candles[j].low < ll) ll = candles[j].low
            }
            out[i] = (hh + ll) / 2.0
        }
        return out
    }
}
