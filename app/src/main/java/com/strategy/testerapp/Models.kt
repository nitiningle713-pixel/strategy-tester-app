package com.strategy.testerapp

data class Candle(
    val timestamp: String,
    val open: Double,
    val high: Double,
    val low: Double,
    val close: Double,
    val volume: Double
)

data class StockItem(
    val symbol: String,
    val name: String,
    val token: String = "",
    val isCustom: Boolean = false
)

enum class SignalRuleMode { ALL, MIN_COUNT }
enum class TradeSideFilter { BOTH, BUY_ONLY, SELL_ONLY }
enum class ExitTargetMode { T1, T2 }
enum class PivotType { STANDARD, CAMARILLA }

data class IndicatorSettings(
    val ruleMode: SignalRuleMode = SignalRuleMode.ALL,
    val minMatchCount: Int = 4,

    // Trend
    val emaEnabled: Boolean = true,
    val emaFast: Int = 9,
    val emaSlow: Int = 21,

    val smaEnabled: Boolean = false,
    val smaFast: Int = 20,
    val smaSlow: Int = 50,

    val supertrendEnabled: Boolean = false,
    val supertrendPeriod: Int = 10,
    val supertrendMultiplier: Double = 3.0,

    val psarEnabled: Boolean = false,
    val psarStep: Double = 0.02,
    val psarMaxStep: Double = 0.2,

    val ichimokuEnabled: Boolean = false,
    val ichiTenkan: Int = 9,
    val ichiKijun: Int = 26,
    val ichiSenkouB: Int = 52,

    val donchianEnabled: Boolean = false,
    val donchianPeriod: Int = 20,

    // Momentum
    val rsiEnabled: Boolean = false,
    val rsiPeriod: Int = 14,
    val rsiBuyMin: Double = 55.0,
    val rsiBuyMax: Double = 72.0,
    val rsiSellMin: Double = 28.0,
    val rsiSellMax: Double = 45.0,

    val macdEnabled: Boolean = false,
    val macdFast: Int = 12,
    val macdSlow: Int = 26,
    val macdSignal: Int = 9,

    val stochEnabled: Boolean = false,
    val stochK: Int = 14,
    val stochD: Int = 3,
    val stochBuyMin: Double = 50.0,
    val stochBuyMax: Double = 85.0,
    val stochSellMin: Double = 15.0,
    val stochSellMax: Double = 50.0,

    val cciEnabled: Boolean = false,
    val cciPeriod: Int = 20,
    val cciBuyLevel: Double = 100.0,
    val cciSellLevel: Double = -100.0,

    val willrEnabled: Boolean = false,
    val willrPeriod: Int = 14,
    val willrBuyLevel: Double = -20.0,
    val willrSellLevel: Double = -80.0,

    val rocEnabled: Boolean = false,
    val rocPeriod: Int = 12,
    val rocThreshold: Double = 0.2,

    val mfiEnabled: Boolean = false,
    val mfiPeriod: Int = 14,
    val mfiBuyMin: Double = 50.0,
    val mfiBuyMax: Double = 80.0,
    val mfiSellMin: Double = 20.0,
    val mfiSellMax: Double = 50.0,

    // Strength
    val adxEnabled: Boolean = true,
    val adxPeriod: Int = 14,
    val adxMin: Double = 22.0,

    val diEnabled: Boolean = true,

    val aroonEnabled: Boolean = false,
    val aroonPeriod: Int = 14,

    // Volatility
    val bbEnabled: Boolean = false,
    val bbPeriod: Int = 20,
    val bbStdDev: Double = 2.0,

    val keltnerEnabled: Boolean = false,
    val keltnerPeriod: Int = 20,
    val keltnerMult: Double = 1.5,

    // Volume & Levels
    val vwapEnabled: Boolean = true,

    val obvEnabled: Boolean = false,
    val obvEmaPeriod: Int = 14,

    val volumeEnabled: Boolean = true,
    val volumePeriod: Int = 20,
    val volumeMultiplier: Double = 1.2,

    val pivotEnabled: Boolean = false,
    val pivotType: PivotType = PivotType.STANDARD,

    // Price Action
    val breakoutEnabled: Boolean = false,
    val breakoutLookback: Int = 20,

    // ATR Risk Management
    val atrPeriod: Int = 14,
    val atrSlMultiplier: Double = 1.5,
    val target1RR: Double = 1.5,
    val target2RR: Double = 2.5,
    val exitTarget: ExitTargetMode = ExitTargetMode.T1
)

data class AppConfig(
    val clientId: String = "",
    val apiKey: String = "",
    val pin: String = "",
    val totpSecret: String = ""
)

data class BacktestParams(
    val symbol: String = "RELIANCE-EQ",
    val stockName: String = "RELIANCE",
    val timeframe: String = "FIVE_MINUTE",
    val daysBack: Int = 30,
    val capital: Double = 100000.0,
    val riskPercent: Double = 1.0,
    val chargesPerTrade: Double = 40.0,
    val maxHoldCandles: Int = 24,
    val sideFilter: TradeSideFilter = TradeSideFilter.BOTH
)

data class TradeRecord(
    val id: Int,
    val side: String,
    val entryTime: String,
    val exitTime: String,
    val qty: Int,
    val entryPrice: Double,
    val exitPrice: Double,
    val stopLoss: Double,
    val target: Double,
    val exitReason: String, // T1 HIT, T2 HIT, SL HIT, TIME EXIT
    val netPnl: Double,
    val matched: String
)

data class BacktestResult(
    val stockName: String,
    val timeframeLabel: String,
    val daysBack: Int,
    val candleCount: Int,
    val totalTrades: Int,
    val wins: Int,
    val losses: Int,
    val winRate: Double,
    val grossProfit: Double,
    val grossLoss: Double,
    val netPnl: Double,
    val profitFactor: Double,
    val maxDrawdown: Double,
    val trades: List<TradeRecord>
)
