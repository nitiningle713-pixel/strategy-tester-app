# Strategy Tester (Android Backtesting App)

Standalone Kotlin + Jetpack Compose Android app to backtest NSE intraday & swing strategies using **Angel One SmartAPI** historical candle data.

## Features
- **5 Tabs:** Test, Stocks, Indicators, Results, Settings
- **24 Popular Angel One Indicators** (all with ON/OFF switches + editable settings):
  - Trend: EMA Cross, SMA Cross, Supertrend, Parabolic SAR, Ichimoku Cloud, Donchian Channel
  - Momentum: RSI, MACD, Stochastic (%K/%D), CCI, Williams %R, ROC, MFI
  - Strength: ADX, +DI / -DI, Aroon
  - Volatility: Bollinger Bands, Keltner Channel, ATR (SL / Target 1 / Target 2)
  - Volume & Levels: VWAP, OBV, Volume Filter, Pivot Points (Standard / Camarilla)
  - Price Action: Breakout (High/Low lookback)
- **Signal Rule Switch:** `ALL ON Agree` or `Minimum X Agree`
- **Multi-Timeframe:** `1m`, `5m`, `15m`, `30m`, `1h`, `1D` across `7d`, `30d`, `60d`, `90d`
- **Detailed Report:** Win Rate (%), Net P&L (₹), Total Trades (W/L), Profit Factor, Max Drawdown, Gross Profit/Loss, and trade-by-trade history
- **67 Pre-loaded NSE Stocks** + Custom Stock Add + Live Token Sync

## Build APK for Free on GitHub Actions
1. Create a **new Private repository** on GitHub (e.g. `strategy-tester-app`).
2. Extract this zip and upload all files/folders (including `.github/workflows/build.yml`).
3. Open **Actions → Build Strategy Tester APK** → wait ~3–5 min for the green tick.
4. Download **StrategyTester-APK** from **Artifacts**, extract, and install `app-debug.apk`.
