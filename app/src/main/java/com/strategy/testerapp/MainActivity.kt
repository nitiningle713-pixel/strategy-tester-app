package com.strategy.testerapp

import android.os.Bundle
import androidx.activity.ComponentActivity
import androidx.activity.compose.setContent
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.*
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.input.KeyboardType
import androidx.compose.ui.text.input.PasswordVisualTransformation
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.launch
import kotlinx.coroutines.withContext

private val BgDark = Color(0xFF0B1220)
private val CardDark = Color(0xFF131D31)
private val AccentGreen = Color(0xFF22C55E)
private val AccentRed = Color(0xFFEF4444)
private val AccentBlue = Color(0xFF38BDF8)
private val MutedText = Color(0xFF94A3B8)

private val TIMEFRAMES = listOf(
    "ONE_MINUTE" to "1m",
    "FIVE_MINUTE" to "5m",
    "FIFTEEN_MINUTE" to "15m",
    "THIRTY_MINUTE" to "30m",
    "ONE_HOUR" to "1h",
    "ONE_DAY" to "1D"
)

private val DAY_OPTIONS = listOf(7, 30, 60, 90)

class MainActivity : ComponentActivity() {
    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        val storage = Storage(this)

        setContent {
            val colors = darkColorScheme(
                primary = AccentBlue,
                secondary = AccentGreen,
                background = BgDark,
                surface = CardDark,
                onPrimary = BgDark,
                onBackground = Color.White,
                onSurface = Color.White
            )
            MaterialTheme(colorScheme = colors) {
                StrategyTesterApp(storage)
            }
        }
    }
}

@Composable
fun StrategyTesterApp(storage: Storage) {
    var tab by remember { mutableStateOf(0) }
    var params by remember { mutableStateOf(storage.loadParams()) }
    var stocks by remember { mutableStateOf(storage.loadStocks()) }
    var result by remember { mutableStateOf<BacktestResult?>(null) }

    Scaffold(
        containerColor = BgDark,
        bottomBar = {
            NavigationBar(containerColor = CardDark) {
                val items = listOf(
                    Triple(0, "Test", Icons.Default.PlayCircle),
                    Triple(1, "Stocks", Icons.Default.ShowChart),
                    Triple(2, "Indicators", Icons.Default.Tune),
                    Triple(3, "Results", Icons.Default.Assessment),
                    Triple(4, "Settings", Icons.Default.Settings)
                )
                items.forEach { (idx, label, icon) ->
                    NavigationBarItem(
                        selected = tab == idx,
                        onClick = { tab = idx },
                        icon = { Icon(icon, contentDescription = label) },
                        label = { Text(label, maxLines = 1, fontSize = 11.sp) }
                    )
                }
            }
        }
    ) { padding ->
        Box(Modifier.fillMaxSize().padding(padding)) {
            when (tab) {
                0 -> TestHomeScreen(
                    storage = storage,
                    params = params,
                    stocks = stocks,
                    latestResult = result,
                    onParamsChange = {
                        params = it
                        storage.saveParams(it)
                    },
                    onStocksUpdate = {
                        stocks = it
                        storage.saveStocks(it)
                    },
                    onPickStock = { tab = 1 },
                    onBacktestDone = {
                        result = it
                        tab = 3
                    }
                )
                1 -> StocksScreen(
                    stocks = stocks,
                    selectedSymbol = params.symbol,
                    onSelectStock = { s ->
                        params = params.copy(symbol = s.symbol, stockName = s.name)
                        storage.saveParams(params)
                        tab = 0
                    },
                    onStocksUpdate = {
                        stocks = it
                        storage.saveStocks(it)
                    }
                )
                2 -> IndicatorsScreen(storage)
                3 -> ResultsScreen(result)
                4 -> SettingsScreen(storage)
            }
        }
    }
}

@OptIn(ExperimentalLayoutApi::class)
@Composable
fun TestHomeScreen(
    storage: Storage,
    params: BacktestParams,
    stocks: List<StockItem>,
    latestResult: BacktestResult?,
    onParamsChange: (BacktestParams) -> Unit,
    onStocksUpdate: (List<StockItem>) -> Unit,
    onPickStock: () -> Unit,
    onBacktestDone: (BacktestResult) -> Unit
) {
    val scope = rememberCoroutineScope()
    var isRunning by remember { mutableStateOf(false) }
    var statusText by remember { mutableStateOf<String?>(null) }
    var errorText by remember { mutableStateOf<String?>(null) }

    LazyColumn(
        modifier = Modifier.fillMaxSize().padding(16.dp),
        verticalArrangement = Arrangement.spacedBy(12.dp)
    ) {
        item {
            Text("Strategy Tester", fontSize = 22.sp, fontWeight = FontWeight.Bold)
            Text("Backtest Angel One strategies on historical NSE data.", fontSize = 12.sp, color = MutedText)
        }

        item {
            Card(
                colors = CardDefaults.cardColors(containerColor = CardDark),
                shape = RoundedCornerShape(14.dp),
                modifier = Modifier.fillMaxWidth()
            ) {
                Row(
                    modifier = Modifier.fillMaxWidth().padding(14.dp),
                    horizontalArrangement = Arrangement.SpaceBetween,
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Column {
                        Text("Selected Stock", fontSize = 11.sp, color = MutedText)
                        Text(params.stockName, fontSize = 18.sp, fontWeight = FontWeight.Bold, color = AccentBlue)
                    }
                    OutlinedButton(onClick = onPickStock) {
                        Text("Change")
                    }
                }
            }
        }

        item {
            Card(colors = CardDefaults.cardColors(containerColor = CardDark), shape = RoundedCornerShape(14.dp)) {
                Column(Modifier.padding(14.dp), verticalArrangement = Arrangement.spacedBy(10.dp)) {
                    Text("Timeframe", fontWeight = FontWeight.SemiBold, color = MutedText, fontSize = 12.sp)
                    FlowRow(horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                        TIMEFRAMES.forEach { (apiVal, label) ->
                            FilterChip(
                                selected = params.timeframe == apiVal,
                                onClick = { onParamsChange(params.copy(timeframe = apiVal)) },
                                label = { Text(label) }
                            )
                        }
                    }

                    Text("History Range (Days)", fontWeight = FontWeight.SemiBold, color = MutedText, fontSize = 12.sp)
                    FlowRow(horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                        DAY_OPTIONS.forEach { days ->
                            FilterChip(
                                selected = params.daysBack == days,
                                onClick = { onParamsChange(params.copy(daysBack = days)) },
                                label = { Text("${days}d") }
                            )
                        }
                    }

                    Text("Trade Direction", fontWeight = FontWeight.SemiBold, color = MutedText, fontSize = 12.sp)
                    FlowRow(horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                        listOf(
                            TradeSideFilter.BOTH to "BOTH",
                            TradeSideFilter.BUY_ONLY to "BUY ONLY",
                            TradeSideFilter.SELL_ONLY to "SELL ONLY"
                        ).forEach { (side, label) ->
                            FilterChip(
                                selected = params.sideFilter == side,
                                onClick = { onParamsChange(params.copy(sideFilter = side)) },
                                label = { Text(label) }
                            )
                        }
                    }

                    Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                        NumField("Capital (₹)", params.capital.toLong().toString(), Modifier.weight(1f)) {
                            it.toDoubleOrNull()?.let { v -> onParamsChange(params.copy(capital = v)) }
                        }
                        NumField("Risk / Trade %", params.riskPercent.toString(), Modifier.weight(1f)) {
                            it.toDoubleOrNull()?.let { v -> onParamsChange(params.copy(riskPercent = v)) }
                        }
                    }
                    Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                        NumField("Charges / Trade ₹", params.chargesPerTrade.toString(), Modifier.weight(1f)) {
                            it.toDoubleOrNull()?.let { v -> onParamsChange(params.copy(chargesPerTrade = v)) }
                        }
                        NumField("Max Hold Candles", params.maxHoldCandles.toString(), Modifier.weight(1f)) {
                            it.toIntOrNull()?.let { v -> onParamsChange(params.copy(maxHoldCandles = v)) }
                        }
                    }
                }
            }
        }

        if (!errorText.isNullOrBlank()) {
            item {
                Card(colors = CardDefaults.cardColors(containerColor = Color(0xFF3F1D24)), shape = RoundedCornerShape(12.dp)) {
                    Text("Error: $errorText", color = Color(0xFFFCA5A5), fontSize = 13.sp, modifier = Modifier.padding(12.dp))
                }
            }
        }

        if (!statusText.isNullOrBlank()) {
            item { Text(statusText!!, color = AccentBlue, fontSize = 12.sp) }
        }

        item {
            Button(
                onClick = {
                    scope.launch {
                        isRunning = true
                        errorText = null
                        statusText = "Connecting to Angel One..."
                        val outcome = withContext(Dispatchers.IO) {
                            runCatching {
                                val cfg = storage.loadConfig()
                                val ind = storage.loadIndicators()
                                val client = AngelOneClient()

                                var currentStocks = stocks
                                var target = currentStocks.find { it.symbol.equals(params.symbol, ignoreCase = true) }
                                    ?: StockItem(params.symbol, params.stockName)

                                if (target.token.isBlank()) {
                                    statusText = "Syncing NSE token..."
                                    val scripMap = client.fetchNseEqScripMap()
                                    currentStocks = currentStocks.map { s ->
                                        val t = scripMap[s.symbol.uppercase()].orEmpty()
                                        if (t.isNotBlank()) s.copy(token = t) else s
                                    }
                                    withContext(Dispatchers.Main) { onStocksUpdate(currentStocks) }
                                    val resolved = scripMap[target.symbol.uppercase()].orEmpty()
                                    if (resolved.isBlank()) throw Exception("Token not found for ${target.symbol}")
                                    target = target.copy(token = resolved)
                                }

                                statusText = "Logging in..."
                                client.login(cfg).getOrThrow()

                                statusText = "Downloading ${params.daysBack}d historical candles..."
                                val candles = client.fetchHistoricalChunked(cfg, target.token, params.timeframe, params.daysBack)

                                statusText = "Running backtest on ${candles.size} candles..."
                                val tfLabel = TIMEFRAMES.find { it.first == params.timeframe }?.second ?: params.timeframe
                                BacktestEngine.run(candles, ind, params, tfLabel)
                            }
                        }

                        isRunning = false
                        statusText = null
                        outcome.onSuccess { res ->
                            onBacktestDone(res)
                        }.onFailure { err ->
                            errorText = err.message ?: "Backtest failed"
                        }
                    }
                },
                enabled = !isRunning,
                colors = ButtonDefaults.buttonColors(containerColor = AccentGreen, contentColor = Color.White),
                shape = RoundedCornerShape(12.dp),
                modifier = Modifier.fillMaxWidth().height(54.dp)
            ) {
                if (isRunning) {
                    CircularProgressIndicator(modifier = Modifier.size(20.dp), strokeWidth = 2.dp, color = Color.White)
                    Spacer(Modifier.width(10.dp))
                    Text("RUNNING...", fontWeight = FontWeight.Bold)
                } else {
                    Icon(Icons.Default.PlayArrow, contentDescription = null)
                    Spacer(Modifier.width(8.dp))
                    Text("RUN BACKTEST", fontWeight = FontWeight.Bold, fontSize = 16.sp)
                }
            }
        }

        if (latestResult != null) {
            item {
                Card(colors = CardDefaults.cardColors(containerColor = CardDark), shape = RoundedCornerShape(12.dp)) {
                    Column(Modifier.padding(12.dp), verticalArrangement = Arrangement.spacedBy(4.dp)) {
                        Text("Last Run: ${latestResult.stockName} (${latestResult.timeframeLabel}, ${latestResult.daysBack}d)", fontSize = 12.sp, color = MutedText)
                        Row(Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.SpaceBetween) {
                            Text("Win Rate: ${"%.1f".format(latestResult.winRate)}%", fontWeight = FontWeight.Bold)
                            Text(
                                "Net: ₹${"%.0f".format(latestResult.netPnl)}",
                                color = if (latestResult.netPnl >= 0) AccentGreen else AccentRed,
                                fontWeight = FontWeight.Bold
                            )
                        }
                    }
                }
            }
        }
    }
}

@Composable
fun StocksScreen(
    stocks: List<StockItem>,
    selectedSymbol: String,
    onSelectStock: (StockItem) -> Unit,
    onStocksUpdate: (List<StockItem>) -> Unit
) {
    val scope = rememberCoroutineScope()
    var search by remember { mutableStateOf("") }
    var customInput by remember { mutableStateOf("") }
    var msg by remember { mutableStateOf<String?>(null) }
    var syncing by remember { mutableStateOf(false) }

    val filtered = stocks.filter { search.isBlank() || it.name.contains(search.trim(), ignoreCase = true) }

    Column(Modifier.fillMaxSize().padding(16.dp), verticalArrangement = Arrangement.spacedBy(10.dp)) {
        Text("Pick Stock (${stocks.size})", fontSize = 20.sp, fontWeight = FontWeight.Bold)

        Row(horizontalArrangement = Arrangement.spacedBy(8.dp), verticalAlignment = Alignment.CenterVertically) {
            OutlinedTextField(
                value = customInput,
                onValueChange = { customInput = it.uppercase() },
                placeholder = { Text("Add NSE stock (e.g. ZOMATO)") },
                singleLine = true,
                modifier = Modifier.weight(1f)
            )
            Button(
                onClick = {
                    val clean = customInput.trim().removeSuffix("-EQ").uppercase()
                    if (clean.isNotEmpty() && stocks.none { it.name.equals(clean, ignoreCase = true) }) {
                        onStocksUpdate(listOf(StockItem("$clean-EQ", clean, isCustom = true)) + stocks)
                        customInput = ""
                        msg = "Added $clean — tap Sync Tokens"
                    }
                },
                enabled = customInput.isNotBlank()
            ) { Text("Add") }
        }

        Row(horizontalArrangement = Arrangement.spacedBy(8.dp), verticalAlignment = Alignment.CenterVertically) {
            OutlinedTextField(
                value = search,
                onValueChange = { search = it },
                placeholder = { Text("Search...") },
                leadingIcon = { Icon(Icons.Default.Search, contentDescription = null) },
                singleLine = true,
                modifier = Modifier.weight(1f)
            )
            Button(
                onClick = {
                    scope.launch {
                        syncing = true
                        msg = "Syncing tokens..."
                        val r = withContext(Dispatchers.IO) { runCatching { AngelOneClient().fetchNseEqScripMap() } }
                        r.onSuccess { map ->
                            var count = 0
                            val updated = stocks.map { s ->
                                val tok = map[s.symbol.uppercase()].orEmpty()
                                if (tok.isNotBlank()) count++
                                if (tok.isNotBlank()) s.copy(token = tok) else s
                            }
                            onStocksUpdate(updated)
                            msg = "Synced $count / ${updated.size} tokens"
                        }.onFailure { msg = "Sync failed: ${it.message}" }
                        syncing = false
                    }
                },
                enabled = !syncing
            ) { Text(if (syncing) "..." else "Sync") }
        }

        if (!msg.isNullOrBlank()) Text(msg!!, fontSize = 12.sp, color = AccentBlue)

        LazyColumn(modifier = Modifier.weight(1f), verticalArrangement = Arrangement.spacedBy(6.dp)) {
            items(filtered, key = { it.symbol }) { item ->
                val isSelected = item.symbol.equals(selectedSymbol, ignoreCase = true)
                Card(
                    onClick = { onSelectStock(item) },
                    colors = CardDefaults.cardColors(containerColor = CardDark),
                    border = if (isSelected) BorderStroke(1.5.dp, AccentGreen) else null,
                    shape = RoundedCornerShape(10.dp),
                    modifier = Modifier.fillMaxWidth()
                ) {
                    Row(
                        modifier = Modifier.fillMaxWidth().padding(horizontal = 12.dp, vertical = 10.dp),
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        Column(Modifier.weight(1f)) {
                            Text(item.name, fontWeight = FontWeight.SemiBold, maxLines = 1, overflow = TextOverflow.Ellipsis)
                            Text(
                                if (item.token.isNotBlank()) "Token: ${item.token}" else "Token pending",
                                fontSize = 11.sp,
                                color = if (item.token.isNotBlank()) AccentGreen else MutedText
                            )
                        }
                        if (isSelected) Text("SELECTED", fontSize = 11.sp, color = AccentGreen, fontWeight = FontWeight.Bold)
                        if (item.isCustom) {
                            IconButton(onClick = { onStocksUpdate(stocks.filterNot { it.symbol == item.symbol }) }) {
                                Icon(Icons.Default.Delete, contentDescription = "Delete", tint = AccentRed)
                            }
                        }
                    }
                }
            }
        }
    }
}

@Composable
fun IndicatorsScreen(storage: Storage) {
    var s by remember { mutableStateOf(storage.loadIndicators()) }
    fun upd(n: IndicatorSettings) { s = n; storage.saveIndicators(n) }

    LazyColumn(
        modifier = Modifier.fillMaxSize().padding(16.dp),
        verticalArrangement = Arrangement.spacedBy(10.dp)
    ) {
        item {
            Text("Angel One Indicators", fontSize = 20.sp, fontWeight = FontWeight.Bold)
            Text("Toggle ON/OFF & edit parameters (auto-saved).", fontSize = 12.sp, color = MutedText)
        }

        // Rule Mode
        item {
            Card(colors = CardDefaults.cardColors(containerColor = CardDark), shape = RoundedCornerShape(12.dp)) {
                Column(Modifier.padding(12.dp), verticalArrangement = Arrangement.spacedBy(8.dp)) {
                    Text("Signal Match Rule", fontWeight = FontWeight.SemiBold, color = AccentBlue)
                    Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                        FilterChip(selected = s.ruleMode == SignalRuleMode.ALL, onClick = { upd(s.copy(ruleMode = SignalRuleMode.ALL)) }, label = { Text("ALL ON Agree") })
                        FilterChip(selected = s.ruleMode == SignalRuleMode.MIN_COUNT, onClick = { upd(s.copy(ruleMode = SignalRuleMode.MIN_COUNT)) }, label = { Text("Minimum Count") })
                    }
                    if (s.ruleMode == SignalRuleMode.MIN_COUNT) {
                        NumField("Min indicators agreeing", s.minMatchCount.toString()) {
                            it.toIntOrNull()?.let { v -> upd(s.copy(minMatchCount = v.coerceIn(1, 23))) }
                        }
                    }
                }
            }
        }

        // ATR Exit Settings
        item {
            Card(colors = CardDefaults.cardColors(containerColor = CardDark), shape = RoundedCornerShape(12.dp)) {
                Column(Modifier.padding(12.dp), verticalArrangement = Arrangement.spacedBy(8.dp)) {
                    Text("ATR (SL & Targets)", fontWeight = FontWeight.SemiBold, color = AccentBlue)
                    Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                        NumField("ATR Period", s.atrPeriod.toString(), Modifier.weight(1f)) { it.toIntOrNull()?.let { v -> upd(s.copy(atrPeriod = v)) } }
                        NumField("SL Mult (x)", s.atrSlMultiplier.toString(), Modifier.weight(1f)) { it.toDoubleOrNull()?.let { v -> upd(s.copy(atrSlMultiplier = v)) } }
                    }
                    Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                        NumField("T1 R:R", s.target1RR.toString(), Modifier.weight(1f)) { it.toDoubleOrNull()?.let { v -> upd(s.copy(target1RR = v)) } }
                        NumField("T2 R:R", s.target2RR.toString(), Modifier.weight(1f)) { it.toDoubleOrNull()?.let { v -> upd(s.copy(target2RR = v)) } }
                    }
                    Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                        FilterChip(selected = s.exitTarget == ExitTargetMode.T1, onClick = { upd(s.copy(exitTarget = ExitTargetMode.T1)) }, label = { Text("Exit at T1") })
                        FilterChip(selected = s.exitTarget == ExitTargetMode.T2, onClick = { upd(s.copy(exitTarget = ExitTargetMode.T2)) }, label = { Text("Exit at T2") })
                    }
                }
            }
        }

        // Trend
        item { SectionHeader("Trend Indicators") }
        item { IndCard("EMA Cross", s.emaEnabled, { upd(s.copy(emaEnabled = it)) }) {
            Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                NumField("Fast", s.emaFast.toString(), Modifier.weight(1f)) { it.toIntOrNull()?.let { v -> upd(s.copy(emaFast = v)) } }
                NumField("Slow", s.emaSlow.toString(), Modifier.weight(1f)) { it.toIntOrNull()?.let { v -> upd(s.copy(emaSlow = v)) } }
            }
        }}
        item { IndCard("SMA Cross", s.smaEnabled, { upd(s.copy(smaEnabled = it)) }) {
            Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                NumField("Fast", s.smaFast.toString(), Modifier.weight(1f)) { it.toIntOrNull()?.let { v -> upd(s.copy(smaFast = v)) } }
                NumField("Slow", s.smaSlow.toString(), Modifier.weight(1f)) { it.toIntOrNull()?.let { v -> upd(s.copy(smaSlow = v)) } }
            }
        }}
        item { IndCard("Supertrend", s.supertrendEnabled, { upd(s.copy(supertrendEnabled = it)) }) {
            Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                NumField("Period", s.supertrendPeriod.toString(), Modifier.weight(1f)) { it.toIntOrNull()?.let { v -> upd(s.copy(supertrendPeriod = v)) } }
                NumField("Multiplier", s.supertrendMultiplier.toString(), Modifier.weight(1f)) { it.toDoubleOrNull()?.let { v -> upd(s.copy(supertrendMultiplier = v)) } }
            }
        }}
        item { IndCard("Parabolic SAR", s.psarEnabled, { upd(s.copy(psarEnabled = it)) }) {
            Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                NumField("Step", s.psarStep.toString(), Modifier.weight(1f)) { it.toDoubleOrNull()?.let { v -> upd(s.copy(psarStep = v)) } }
                NumField("Max Step", s.psarMaxStep.toString(), Modifier.weight(1f)) { it.toDoubleOrNull()?.let { v -> upd(s.copy(psarMaxStep = v)) } }
            }
        }}
        item { IndCard("Ichimoku Cloud", s.ichimokuEnabled, { upd(s.copy(ichimokuEnabled = it)) }) {
            Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                NumField("Tenkan", s.ichiTenkan.toString(), Modifier.weight(1f)) { it.toIntOrNull()?.let { v -> upd(s.copy(ichiTenkan = v)) } }
                NumField("Kijun", s.ichiKijun.toString(), Modifier.weight(1f)) { it.toIntOrNull()?.let { v -> upd(s.copy(ichiKijun = v)) } }
                NumField("Senkou B", s.ichiSenkouB.toString(), Modifier.weight(1f)) { it.toIntOrNull()?.let { v -> upd(s.copy(ichiSenkouB = v)) } }
            }
        }}
        item { IndCard("Donchian Channel", s.donchianEnabled, { upd(s.copy(donchianEnabled = it)) }) {
            NumField("Period", s.donchianPeriod.toString()) { it.toIntOrNull()?.let { v -> upd(s.copy(donchianPeriod = v)) } }
        }}

        // Momentum
        item { SectionHeader("Momentum Indicators") }
        item { IndCard("RSI", s.rsiEnabled, { upd(s.copy(rsiEnabled = it)) }) {
            NumField("Period", s.rsiPeriod.toString()) { it.toIntOrNull()?.let { v -> upd(s.copy(rsiPeriod = v)) } }
            Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                NumField("Buy Min", s.rsiBuyMin.toString(), Modifier.weight(1f)) { it.toDoubleOrNull()?.let { v -> upd(s.copy(rsiBuyMin = v)) } }
                NumField("Buy Max", s.rsiBuyMax.toString(), Modifier.weight(1f)) { it.toDoubleOrNull()?.let { v -> upd(s.copy(rsiBuyMax = v)) } }
            }
            Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                NumField("Sell Min", s.rsiSellMin.toString(), Modifier.weight(1f)) { it.toDoubleOrNull()?.let { v -> upd(s.copy(rsiSellMin = v)) } }
                NumField("Sell Max", s.rsiSellMax.toString(), Modifier.weight(1f)) { it.toDoubleOrNull()?.let { v -> upd(s.copy(rsiSellMax = v)) } }
            }
        }}
        item { IndCard("MACD", s.macdEnabled, { upd(s.copy(macdEnabled = it)) }) {
            Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                NumField("Fast", s.macdFast.toString(), Modifier.weight(1f)) { it.toIntOrNull()?.let { v -> upd(s.copy(macdFast = v)) } }
                NumField("Slow", s.macdSlow.toString(), Modifier.weight(1f)) { it.toIntOrNull()?.let { v -> upd(s.copy(macdSlow = v)) } }
                NumField("Signal", s.macdSignal.toString(), Modifier.weight(1f)) { it.toIntOrNull()?.let { v -> upd(s.copy(macdSignal = v)) } }
            }
        }}
        item { IndCard("Stochastic (%K / %D)", s.stochEnabled, { upd(s.copy(stochEnabled = it)) }) {
            Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                NumField("K Period", s.stochK.toString(), Modifier.weight(1f)) { it.toIntOrNull()?.let { v -> upd(s.copy(stochK = v)) } }
                NumField("D Period", s.stochD.toString(), Modifier.weight(1f)) { it.toIntOrNull()?.let { v -> upd(s.copy(stochD = v)) } }
            }
            Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                NumField("Buy Min", s.stochBuyMin.toString(), Modifier.weight(1f)) { it.toDoubleOrNull()?.let { v -> upd(s.copy(stochBuyMin = v)) } }
                NumField("Buy Max", s.stochBuyMax.toString(), Modifier.weight(1f)) { it.toDoubleOrNull()?.let { v -> upd(s.copy(stochBuyMax = v)) } }
            }
        }}
        item { IndCard("CCI", s.cciEnabled, { upd(s.copy(cciEnabled = it)) }) {
            Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                NumField("Period", s.cciPeriod.toString(), Modifier.weight(1f)) { it.toIntOrNull()?.let { v -> upd(s.copy(cciPeriod = v)) } }
                NumField("Buy >=", s.cciBuyLevel.toString(), Modifier.weight(1f)) { it.toDoubleOrNull()?.let { v -> upd(s.copy(cciBuyLevel = v)) } }
                NumField("Sell <=", s.cciSellLevel.toString(), Modifier.weight(1f)) { it.toDoubleOrNull()?.let { v -> upd(s.copy(cciSellLevel = v)) } }
            }
        }}
        item { IndCard("Williams %R", s.willrEnabled, { upd(s.copy(willrEnabled = it)) }) {
            Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                NumField("Period", s.willrPeriod.toString(), Modifier.weight(1f)) { it.toIntOrNull()?.let { v -> upd(s.copy(willrPeriod = v)) } }
                NumField("Buy >=", s.willrBuyLevel.toString(), Modifier.weight(1f)) { it.toDoubleOrNull()?.let { v -> upd(s.copy(willrBuyLevel = v)) } }
                NumField("Sell <=", s.willrSellLevel.toString(), Modifier.weight(1f)) { it.toDoubleOrNull()?.let { v -> upd(s.copy(willrSellLevel = v)) } }
            }
        }}
        item { IndCard("ROC (Rate of Change)", s.rocEnabled, { upd(s.copy(rocEnabled = it)) }) {
            Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                NumField("Period", s.rocPeriod.toString(), Modifier.weight(1f)) { it.toIntOrNull()?.let { v -> upd(s.copy(rocPeriod = v)) } }
                NumField("Threshold %", s.rocThreshold.toString(), Modifier.weight(1f)) { it.toDoubleOrNull()?.let { v -> upd(s.copy(rocThreshold = v)) } }
            }
        }}
        item { IndCard("MFI (Money Flow Index)", s.mfiEnabled, { upd(s.copy(mfiEnabled = it)) }) {
            NumField("Period", s.mfiPeriod.toString()) { it.toIntOrNull()?.let { v -> upd(s.copy(mfiPeriod = v)) } }
            Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                NumField("Buy Min", s.mfiBuyMin.toString(), Modifier.weight(1f)) { it.toDoubleOrNull()?.let { v -> upd(s.copy(mfiBuyMin = v)) } }
                NumField("Buy Max", s.mfiBuyMax.toString(), Modifier.weight(1f)) { it.toDoubleOrNull()?.let { v -> upd(s.copy(mfiBuyMax = v)) } }
            }
        }}

        // Strength
        item { SectionHeader("Strength & Direction") }
        item { IndCard("ADX", s.adxEnabled, { upd(s.copy(adxEnabled = it)) }) {
            Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                NumField("Period", s.adxPeriod.toString(), Modifier.weight(1f)) { it.toIntOrNull()?.let { v -> upd(s.copy(adxPeriod = v)) } }
                NumField("Min ADX", s.adxMin.toString(), Modifier.weight(1f)) { it.toDoubleOrNull()?.let { v -> upd(s.copy(adxMin = v)) } }
            }
        }}
        item { IndCard("+DI / -DI Direction", s.diEnabled, { upd(s.copy(diEnabled = it)) }) {
            Text("BUY when +DI > -DI, SELL when -DI > +DI.", fontSize = 12.sp, color = MutedText)
        }}
        item { IndCard("Aroon", s.aroonEnabled, { upd(s.copy(aroonEnabled = it)) }) {
            NumField("Period", s.aroonPeriod.toString()) { it.toIntOrNull()?.let { v -> upd(s.copy(aroonPeriod = v)) } }
        }}

        // Volatility
        item { SectionHeader("Volatility & Channels") }
        item { IndCard("Bollinger Bands", s.bbEnabled, { upd(s.copy(bbEnabled = it)) }) {
            Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                NumField("Period", s.bbPeriod.toString(), Modifier.weight(1f)) { it.toIntOrNull()?.let { v -> upd(s.copy(bbPeriod = v)) } }
                NumField("Std Dev", s.bbStdDev.toString(), Modifier.weight(1f)) { it.toDoubleOrNull()?.let { v -> upd(s.copy(bbStdDev = v)) } }
            }
        }}
        item { IndCard("Keltner Channel", s.keltnerEnabled, { upd(s.copy(keltnerEnabled = it)) }) {
            Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                NumField("Period", s.keltnerPeriod.toString(), Modifier.weight(1f)) { it.toIntOrNull()?.let { v -> upd(s.copy(keltnerPeriod = v)) } }
                NumField("Multiplier", s.keltnerMult.toString(), Modifier.weight(1f)) { it.toDoubleOrNull()?.let { v -> upd(s.copy(keltnerMult = v)) } }
            }
        }}

        // Volume & Levels
        item { SectionHeader("Volume, Levels & Price Action") }
        item { IndCard("VWAP", s.vwapEnabled, { upd(s.copy(vwapEnabled = it)) }) {
            Text("BUY when price > VWAP, SELL when price < VWAP.", fontSize = 12.sp, color = MutedText)
        }}
        item { IndCard("OBV (On Balance Volume)", s.obvEnabled, { upd(s.copy(obvEnabled = it)) }) {
            NumField("OBV EMA Period", s.obvEmaPeriod.toString()) { it.toIntOrNull()?.let { v -> upd(s.copy(obvEmaPeriod = v)) } }
        }}
        item { IndCard("Volume Filter", s.volumeEnabled, { upd(s.copy(volumeEnabled = it)) }) {
            Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                NumField("Avg Candles", s.volumePeriod.toString(), Modifier.weight(1f)) { it.toIntOrNull()?.let { v -> upd(s.copy(volumePeriod = v)) } }
                NumField("Multiplier (x)", s.volumeMultiplier.toString(), Modifier.weight(1f)) { it.toDoubleOrNull()?.let { v -> upd(s.copy(volumeMultiplier = v)) } }
            }
        }}
        item { IndCard("Pivot Points", s.pivotEnabled, { upd(s.copy(pivotEnabled = it)) }) {
            Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                FilterChip(selected = s.pivotType == PivotType.STANDARD, onClick = { upd(s.copy(pivotType = PivotType.STANDARD)) }, label = { Text("Standard") })
                FilterChip(selected = s.pivotType == PivotType.CAMARILLA, onClick = { upd(s.copy(pivotType = PivotType.CAMARILLA)) }, label = { Text("Camarilla") })
            }
        }}
        item { IndCard("Breakout (High/Low)", s.breakoutEnabled, { upd(s.copy(breakoutEnabled = it)) }) {
            NumField("Lookback Candles", s.breakoutLookback.toString()) { it.toIntOrNull()?.let { v -> upd(s.copy(breakoutLookback = v)) } }
        }}
    }
}

@Composable
fun SectionHeader(title: String) {
    Text(title, fontSize = 13.sp, fontWeight = FontWeight.Bold, color = AccentBlue, modifier = Modifier.padding(top = 6.dp))
}

@Composable
fun IndCard(title: String, enabled: Boolean, onToggle: (Boolean) -> Unit, content: @Composable ColumnScope.() -> Unit) {
    Card(colors = CardDefaults.cardColors(containerColor = CardDark), shape = RoundedCornerShape(12.dp)) {
        Column(Modifier.padding(12.dp), verticalArrangement = Arrangement.spacedBy(8.dp)) {
            Row(Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.SpaceBetween, verticalAlignment = Alignment.CenterVertically) {
                Text(title, fontWeight = FontWeight.SemiBold, fontSize = 15.sp)
                Switch(checked = enabled, onCheckedChange = onToggle)
            }
            if (enabled) content()
        }
    }
}

@Composable
fun NumField(label: String, value: String, modifier: Modifier = Modifier, onValueChange: (String) -> Unit) {
    var text by remember(value) { mutableStateOf(value) }
    OutlinedTextField(
        value = text,
        onValueChange = { text = it; onValueChange(it) },
        label = { Text(label, fontSize = 11.sp) },
        singleLine = true,
        keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Decimal),
        modifier = modifier
    )
}

@Composable
fun ResultsScreen(result: BacktestResult?) {
    if (result == null) {
        Box(Modifier.fillMaxSize(), contentAlignment = Alignment.Center) {
            Text("No backtest run yet. Open Test tab and tap RUN BACKTEST.", color = MutedText, fontSize = 13.sp)
        }
        return
    }

    LazyColumn(
        modifier = Modifier.fillMaxSize().padding(16.dp),
        verticalArrangement = Arrangement.spacedBy(10.dp)
    ) {
        item {
            Text("${result.stockName} • ${result.timeframeLabel} (${result.daysBack}d)", fontSize = 20.sp, fontWeight = FontWeight.Bold)
            Text("Tested on ${result.candleCount} candles", fontSize = 12.sp, color = MutedText)
        }

        item {
            Row(horizontalArrangement = Arrangement.spacedBy(8.dp), modifier = Modifier.fillMaxWidth()) {
                StatCard("Win Rate", "${"%.1f".format(result.winRate)}%", if (result.winRate >= 50) AccentGreen else AccentRed, Modifier.weight(1f))
                StatCard("Net P&L", "₹${"%.0f".format(result.netPnl)}", if (result.netPnl >= 0) AccentGreen else AccentRed, Modifier.weight(1f))
            }
        }
        item {
            Row(horizontalArrangement = Arrangement.spacedBy(8.dp), modifier = Modifier.fillMaxWidth()) {
                StatCard("Trades (W/L)", "${result.totalTrades} (${result.wins}/${result.losses})", Color.White, Modifier.weight(1f))
                StatCard("Profit Factor", "${"%.2f".format(result.profitFactor)}", AccentBlue, Modifier.weight(1f))
            }
        }
        item {
            Row(horizontalArrangement = Arrangement.spacedBy(8.dp), modifier = Modifier.fillMaxWidth()) {
                StatCard("Max Drawdown", "₹${"%.0f".format(result.maxDrawdown)}", AccentRed, Modifier.weight(1f))
                StatCard("Gross P / L", "+₹${"%.0f".format(result.grossProfit)} / -₹${"%.0f".format(result.grossLoss)}", MutedText, Modifier.weight(1f))
            }
        }

        item {
            Text("Trade History (${result.trades.size})", fontWeight = FontWeight.Bold, color = AccentBlue, modifier = Modifier.padding(top = 6.dp))
        }

        items(result.trades, key = { it.id }) { t ->
            val pnlColor = if (t.netPnl >= 0) AccentGreen else AccentRed
            val sideColor = if (t.side == "BUY") AccentGreen else AccentRed
            Card(colors = CardDefaults.cardColors(containerColor = CardDark), shape = RoundedCornerShape(12.dp)) {
                Column(Modifier.padding(12.dp), verticalArrangement = Arrangement.spacedBy(3.dp)) {
                    Row(Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.SpaceBetween) {
                        Text("#${t.id} ${t.side} (${t.qty} qty)", color = sideColor, fontWeight = FontWeight.Bold)
                        Text("${if (t.netPnl >= 0) "+" else ""}₹${"%.0f".format(t.netPnl)}", color = pnlColor, fontWeight = FontWeight.Bold)
                    }
                    Text("${t.entryTime} → ${t.exitTime}", fontSize = 11.sp, color = MutedText)
                    Text("Entry: ₹${"%.2f".format(t.entryPrice)}  |  Exit: ₹${"%.2f".format(t.exitPrice)} (${t.exitReason})", fontSize = 12.sp)
                    Text("Matched: ${t.matched}", fontSize = 11.sp, color = MutedText)
                }
            }
        }
    }
}

@Composable
fun StatCard(label: String, value: String, valueColor: Color, modifier: Modifier = Modifier) {
    Card(colors = CardDefaults.cardColors(containerColor = CardDark), shape = RoundedCornerShape(12.dp), modifier = modifier) {
        Column(Modifier.padding(12.dp), verticalArrangement = Arrangement.spacedBy(4.dp)) {
            Text(label, fontSize = 11.sp, color = MutedText)
            Text(value, fontSize = 16.sp, fontWeight = FontWeight.Bold, color = valueColor, maxLines = 1, overflow = TextOverflow.Ellipsis)
        }
    }
}

@Composable
fun SettingsScreen(storage: Storage) {
    var cfg by remember { mutableStateOf(storage.loadConfig()) }
    var savedMsg by remember { mutableStateOf<String?>(null) }

    LazyColumn(
        modifier = Modifier.fillMaxSize().padding(16.dp),
        verticalArrangement = Arrangement.spacedBy(10.dp)
    ) {
        item {
            Text("Settings", fontSize = 20.sp, fontWeight = FontWeight.Bold)
            Text("Angel One login saved privately on your phone only.", fontSize = 12.sp, color = MutedText)
        }
        item {
            Card(colors = CardDefaults.cardColors(containerColor = CardDark), shape = RoundedCornerShape(12.dp)) {
                Column(Modifier.padding(12.dp), verticalArrangement = Arrangement.spacedBy(8.dp)) {
                    OutlinedTextField(value = cfg.clientId, onValueChange = { cfg = cfg.copy(clientId = it) }, label = { Text("Client ID") }, singleLine = true, modifier = Modifier.fillMaxWidth())
                    OutlinedTextField(value = cfg.apiKey, onValueChange = { cfg = cfg.copy(apiKey = it) }, label = { Text("API Key") }, singleLine = true, visualTransformation = PasswordVisualTransformation(), modifier = Modifier.fillMaxWidth())
                    OutlinedTextField(value = cfg.pin, onValueChange = { cfg = cfg.copy(pin = it) }, label = { Text("PIN / MPIN") }, singleLine = true, visualTransformation = PasswordVisualTransformation(), keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.NumberPassword), modifier = Modifier.fillMaxWidth())
                    OutlinedTextField(value = cfg.totpSecret, onValueChange = { cfg = cfg.copy(totpSecret = it) }, label = { Text("TOTP Secret Key") }, singleLine = true, visualTransformation = PasswordVisualTransformation(), modifier = Modifier.fillMaxWidth())
                }
            }
        }
        item {
            Button(
                onClick = { storage.saveConfig(cfg); savedMsg = "Settings saved!" },
                modifier = Modifier.fillMaxWidth().height(48.dp)
            ) { Text("Save Settings") }
            if (!savedMsg.isNullOrBlank()) {
                Spacer(Modifier.height(4.dp))
                Text(savedMsg!!, color = AccentGreen, fontSize = 12.sp)
            }
        }
    }
}
