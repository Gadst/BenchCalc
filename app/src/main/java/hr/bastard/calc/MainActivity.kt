package hr.bastard.calc

import android.os.Bundle
import androidx.activity.ComponentActivity
import androidx.activity.compose.setContent
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.horizontalScroll
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.lazy.grid.GridCells
import androidx.compose.foundation.lazy.grid.LazyVerticalGrid
import androidx.compose.foundation.lazy.grid.items
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.foundation.verticalScroll
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.text.font.FontFamily
import androidx.compose.ui.text.input.KeyboardType
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import hr.bastard.calc.engine.*
import kotlin.math.abs
import kotlin.math.sqrt

// ---------- theme ----------
val Bg = Color(0xFF0E1116)
val Surface1 = Color(0xFF171B22)
val Surface2 = Color(0xFF1F2530)
val Accent = Color(0xFF4ADE80)
val AccentDim = Color(0xFF22C55E)
val Danger = Color(0xFFF87171)
val TextMain = Color(0xFFE5E9F0)
val TextDim = Color(0xFF8B95A5)

class MainActivity : ComponentActivity() {
    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        setContent { App() }
    }
}

// ---------- model ----------
data class CalcDef(val id: String, val title: String, val icon: String, val group: String)

// All icons: plain ASCII/mono glyphs, green (theme-styled)
val CALCS = listOf(
    CalcDef("calc", "Calculator", "=", "Core"),
    CalcDef("ohm", "Ohm's Law", "U=IxR", "Electronics"),
    CalcDef("smdr", "SMD Resistor", "472", "Electronics"),
    CalcDef("smdc", "SMD Capacitor", "104", "Electronics"),
    CalcDef("bands", "Color Bands", "III", "Electronics"),
    CalcDef("vdiv", "Voltage Divider", "|\\|", "Electronics"),
    CalcDef("eseries", "E-Series", "E24", "Electronics"),
    CalcDef("led", "LED Resistor", "o-|", "Electronics"),
    CalcDef("wire", "Wire Ampacity", "A", "Electronics"),
    CalcDef("vdrop", "Cable V-Drop", "V", "Electronics"),
    CalcDef("conv", "Units", "->", "Workshop"),
    CalcDef("batt", "Battery Runtime", "[]", "Power"),
    CalcDef("w2a", "W / VA / A", "W", "Power"),
    CalcDef("solar", "Solar Sizing", "|*", "Power"),
    CalcDef("fuse", "Fuse Size", "F", "Workshop"),
    CalcDef("adc", "ADC Divider", "ADC", "Electronics"),
    CalcDef("hz", "RPM<->Hz", "~/", "Workshop"),
    CalcDef("pct", "Percent +/-", "%", "Workshop"),
)

@Composable
fun App() {
    val sess = remember { Session() }
    MaterialTheme(colorScheme = darkColorScheme(background = Bg, surface = Surface1, primary = Accent)) {
        if (Nav.value == "home") {
            HomeScreen(onOpen = { id ->
                RECENTS = (listOf(id) + RECENTS.filter { r -> r != id }).take(4)
                Nav.value = id
            })
        } else {
            CalcScreen(id = Nav.value, sess = sess,
                openOther = { id -> RECENTS = (listOf(id) + RECENTS.filter { r -> r != id }).take(4); Nav.value = id })
        }
    }
}

/** app-lifetime session state: survives screen switches, forgotten when process dies */
class Session {
    val map = mutableStateMapOf<String, String>()
    val gen = mutableStateOf(0)
    fun reset() { map.clear(); gen.value++ }
}

/** write-through wrapper: state survives screen switches while the app runs */
@Composable
fun st(sess: Session, key: String, def: String = ""): MutableState<String> {
    val inner = remember(sess.gen.value, key) { mutableStateOf(sess.map[key] ?: def) }
    return object : MutableState<String> {
        override var value: String
            get() = inner.value
            set(v) { inner.value = v; sess.map[key] = v }
        override fun component1() = value
        override fun component2(): (String) -> Unit = { value = it }
    }
}

// ---------- home ----------
@Composable
fun HomeScreen(onOpen: (String) -> Unit) {
    Column(Modifier.fillMaxSize().background(Bg).systemBarsPadding()) {
        Text("BenchCalc", color = Accent, fontSize = 26.sp, fontFamily = FontFamily.Monospace,
            modifier = Modifier.padding(20.dp))
        LazyVerticalGrid(columns = GridCells.Fixed(3), contentPadding = PaddingValues(12.dp),
            horizontalArrangement = Arrangement.spacedBy(10.dp),
            verticalArrangement = Arrangement.spacedBy(10.dp),
            modifier = Modifier.weight(1f)) {
            items(CALCS) { c ->
                Surface(shape = RoundedCornerShape(14.dp), color = Surface1,
                    modifier = Modifier.height(96.dp).clickable { onOpen(c.id) }) {
                    Column(Modifier.fillMaxSize().padding(8.dp), horizontalAlignment = Alignment.CenterHorizontally,
                        verticalArrangement = Arrangement.Center) {
                        Text(c.icon, color = Accent, fontSize = 24.sp, fontFamily = FontFamily.Monospace)
                        Spacer(Modifier.height(6.dp))
                        Text(c.title, color = TextMain, fontSize = 13.sp, textAlign = TextAlign.Center)
                    }
                }
            }
        }
        Surface(color = Surface2) {
            Row(Modifier.fillMaxWidth().padding(10.dp), horizontalArrangement = Arrangement.SpaceEvenly) {
                val items = RECENTS.mapNotNull { r -> CALCS.firstOrNull { it.id == r } }
                if (items.isEmpty()) Text("last 4 used appear here", color = TextDim, fontSize = 12.sp)
                items.forEach { c ->
                    Column(horizontalAlignment = Alignment.CenterHorizontally,
                        modifier = Modifier.clickable { onOpen(c.id) }.padding(6.dp)) {
                        Text(c.icon, color = Accent, fontSize = 18.sp, fontFamily = FontFamily.Monospace)
                        Text(c.title, color = TextDim, fontSize = 10.sp)
                    }
                }
            }
        }
    }
}

// ---------- shared scaffolding ----------
@Composable
fun CalcScaffold(title: String, onBack: () -> Unit, onReset: (() -> Unit)?, content: @Composable ColumnScope.() -> Unit) {
    Column(Modifier.fillMaxSize().background(Bg).systemBarsPadding()) {
        Column(Modifier.weight(1f).verticalScroll(rememberScrollState())) {
            Row(Modifier.fillMaxWidth().padding(8.dp), verticalAlignment = Alignment.CenterVertically) {
                Text("<-", color = Accent, fontSize = 20.sp, fontFamily = FontFamily.Monospace,
                    modifier = Modifier.clickable { onBack() }.padding(12.dp))
                Text(title, color = TextMain, fontSize = 20.sp, modifier = Modifier.weight(1f))
                if (onReset != null)
                    Text("reset", color = Danger, fontSize = 14.sp, fontFamily = FontFamily.Monospace,
                        modifier = Modifier.clickable { onReset() }.padding(12.dp))
            }
            Column(Modifier.padding(horizontal = 16.dp, vertical = 8.dp), content = content)
            Spacer(Modifier.height(6.dp))
        }
        BottomBar()
    }
}

/** always-visible bottom bar: HOME + last 4 used */
@Composable
fun BottomBar() {
    Surface(color = Surface2) {
        Row(Modifier.fillMaxWidth().padding(10.dp), horizontalArrangement = Arrangement.SpaceEvenly) {
            val items = RECENTS.mapNotNull { id -> CALCS.firstOrNull { it.id == id } }
            Column(horizontalAlignment = Alignment.CenterHorizontally,
                modifier = Modifier.clickable { Nav.value = "home" }.padding(6.dp)) {
                Text("≡", color = Accent, fontSize = 18.sp, fontFamily = FontFamily.Monospace)
                Text("home", color = TextDim, fontSize = 10.sp)
            }
            items.forEach { c ->
                Column(horizontalAlignment = Alignment.CenterHorizontally,
                    modifier = Modifier.clickable { Nav.value = c.id }.padding(6.dp)) {
                    Text(c.icon, color = Accent, fontSize = 18.sp, fontFamily = FontFamily.Monospace)
                    Text(c.title, color = TextDim, fontSize = 10.sp, maxLines = 1)
                }
            }
        }
    }
}

/** global nav + recents (singletons for BottomBar access) */
object Nav { var value by mutableStateOf("home") }
var RECENTS by mutableStateOf(listOf<String>())

@Composable
fun NumField(label: String, value: String, numeric: Boolean = true, onChange: (String) -> Unit) {
    OutlinedTextField(value = value, onValueChange = onChange,
        label = { Text(label, color = TextDim) },
        keyboardOptions = KeyboardOptions(keyboardType = if (numeric) KeyboardType.Decimal else KeyboardType.Text),
        colors = OutlinedTextFieldDefaults.colors(focusedBorderColor = Accent, focusedLabelColor = Accent,
            cursorColor = Accent, focusedTextColor = TextMain, unfocusedTextColor = TextMain),
        modifier = Modifier.fillMaxWidth().padding(vertical = 4.dp), singleLine = true)
}

@Composable
fun Result(text: String) {
    Surface(color = Surface2, shape = RoundedCornerShape(10.dp), modifier = Modifier.fillMaxWidth().padding(vertical = 6.dp)) {
        Text(text, color = Accent, fontFamily = FontFamily.Monospace, fontSize = 14.sp,
            modifier = Modifier.padding(12.dp))
    }
}

@Composable
fun Chip(label: String, selected: Boolean, onClick: () -> Unit) {
    Surface(color = if (selected) AccentDim else Surface1, shape = RoundedCornerShape(8.dp),
        modifier = Modifier.clickable { onClick() }.padding(2.dp)) {
        Text(label, color = if (selected) Bg else TextMain, fontSize = 12.sp,
            modifier = Modifier.padding(horizontal = 10.dp, vertical = 6.dp))
    }
}

/** horizontally scrollable chip row — never clips */
@Composable
fun ChipRow(labels: List<String>, selected: String, onSelect: (String) -> Unit) {
    Row(Modifier.fillMaxWidth().horizontalScroll(rememberScrollState())) {
        labels.forEach { Chip(it, selected == it) { onSelect(it) } }
    }
}

fun d(s: String): Double? = s.trim().replace(',', '.').toDoubleOrNull()

// ---------- calculator with new keys ----------
object EvalKt {
    fun eval(e: String): Double {
        var s = e.replace("×", "*").replace("÷", "/").replace("−", "-").replace("√", "r").replace("²", "^2")
        val nums = ArrayDeque<Double>()
        val ops = ArrayDeque<Char>()
        fun apply() {
            if (ops.isEmpty() || nums.size < 2) return
            val b = nums.removeLast(); val a = nums.removeLast()
            nums.addLast(when (ops.removeLast()) {
                '+' -> a + b; '-' -> a - b; '*' -> a * b; '/' -> a / b
                '^' -> Math.pow(a, b); else -> return
            })
        }
        fun prec(c: Char) = when (c) { '+', '-' -> 1; '*', '/' -> 2; '^' -> 3; else -> 0 }
        var i = 0; var prevType = "" // "", "num", "op"
        var pendingSqrt = false
        while (i < s.length) {
            val c = s[i]
            when {
                c.isDigit() || c == '.' -> {
                    var j = i
                    while (j < s.length && (s[j].isDigit() || s[j] == '.')) j++
                    var v = s.substring(i, j).toDouble()
                    if (pendingSqrt) { v = sqrt(v); pendingSqrt = false }
                    // postfix ² handled by ^2
                    nums.addLast(v); i = j; prevType = "num"
                }
                c == 'r' -> { pendingSqrt = true; i++ }
                c == '(' -> { ops.addLast(c); i++ }
                c == ')' -> { while (ops.isNotEmpty() && ops.last() != '(') apply(); if (ops.isNotEmpty()) ops.removeLast(); i++ }
                c == '^' -> { s = s.substring(0, i + 1) + "2" + s.substring(i + 1); ops.addLast('^'); i += 2; prevType = "op" }
                c in "+-*/" -> {
                    if (c == '-' && (i == 0 || prevType == "op" || prevType == "(")) {
                        var j = i + 1
                        while (j < s.length && (s[j].isDigit() || s[j] == '.')) j++
                        var v = -s.substring(i + 1, j).toDouble()
                        if (pendingSqrt) { v = -0.0 + v; pendingSqrt = false }
                        nums.addLast(v); i = j; prevType = "num"
                    } else {
                        while (ops.isNotEmpty() && prec(ops.last()) >= prec(c)) apply()
                        ops.addLast(c); i++; prevType = "op"
                    }
                }
                else -> i++
            }
            if (prevType == "num" && pendingSqrt) pendingSqrt = false
        }
        while (ops.isNotEmpty()) if (ops.last() == '(') ops.removeLast() else apply()
        return nums.lastOrNull() ?: 0.0
    }
}

@Composable
fun StandardCalc(sess: Session) {
    var expr by st(sess, "calc.expr")
    var history by st(sess, "calc.hist").let { m -> object : MutableState<List<String>> {
        override var value: List<String>
            get() = m.value.split("\u0001").filter { it.isNotEmpty() }
            set(v) { m.value = v.joinToString("\u0001") }
        override fun component1() = value
        override fun component2(): (List<String>) -> Unit = { value = it }
    } }
    val mainKeys = listOf("7","8","9","÷","4","5","6","×","1","2","3","−","0",".","⌫","+")
    fun evaluate(): String {
        val e = expr
        if (e.isBlank()) return ""
        return try {
            val r = EvalKt.eval(e)
            val txt = if (r == r.toLong().toDouble()) r.toLong().toString() else r.toString()
            history = (listOf("$expr = $txt") + history).take(30)
            expr = txt
            txt
        } catch (ex: Exception) { "ERR" }
    }
    Result(if (expr.isBlank()) " " else expr)
    Row(Modifier.fillMaxWidth().padding(vertical = 2.dp), horizontalArrangement = Arrangement.spacedBy(6.dp)) {
        Surface(color = Surface2, shape = RoundedCornerShape(10.dp), modifier = Modifier.weight(1f).height(48.dp).clickable { expr = "" }) {
            Box(contentAlignment = Alignment.Center) { Text("C", color = Danger, fontSize = 18.sp) }
        }
        Surface(color = AccentDim, shape = RoundedCornerShape(10.dp), modifier = Modifier.weight(1f).height(48.dp).clickable { evaluate() }) {
            Box(contentAlignment = Alignment.Center) { Text("=", color = Bg, fontSize = 18.sp) }
        }
    }
    // function row: √ ( x² )
    Row(Modifier.fillMaxWidth().padding(vertical = 2.dp), horizontalArrangement = Arrangement.spacedBy(6.dp)) {
        listOf("√", "(", ")", "x²").forEach { k ->
            Surface(color = Surface2, shape = RoundedCornerShape(10.dp),
                modifier = Modifier.weight(1f).height(44.dp).clickable {
                    expr = when (k) {
                        "√" -> expr + "√"
                        "x²" -> expr + "^2"
                        else -> expr + k
                    }
                }) {
                Box(contentAlignment = Alignment.Center) { Text(k, color = Accent, fontSize = 18.sp) }
            }
        }
    }
    Column {
        mainKeys.chunked(4).forEach { row ->
            Row(Modifier.fillMaxWidth().padding(vertical = 2.dp), horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                row.forEach { k ->
                    Surface(color = Surface1, shape = RoundedCornerShape(10.dp),
                        modifier = Modifier.weight(1f).height(52.dp).clickable {
                            expr = if (k == "⌫") expr.dropLast(1) else expr + k
                        }) {
                        Box(contentAlignment = Alignment.Center) { Text(k, color = TextMain, fontSize = 20.sp) }
                    }
                }
            }
        }
    }
    if (history.isNotEmpty()) {
        Spacer(Modifier.height(8.dp))
        Text("history", color = TextDim, fontSize = 12.sp)
        history.take(6).forEach { h ->
            Text(h, color = TextDim, fontSize = 13.sp, fontFamily = FontFamily.Monospace,
                modifier = Modifier.clickable { /* tap history entry copies result */ })
        }
    }
}

// ---------- color band calculator ----------
object BandColors {
    val colors = listOf("black","brown","red","orange","yellow","green","blue","violet","grey","white")
    val hex = listOf(
        Color(0xFF000000), Color(0xFF795548), Color(0xFFF44336), Color(0xFFFF9800), Color(0xFFFFEB3B),
        Color(0xFF4CAF50), Color(0xFF2196F3), Color(0xFF9C27B0), Color(0xFF9E9E9E), Color(0xFFFFFFFF))
    val multipliers = listOf(1.0, 10.0, 100.0, 1e3, 1e4, 1e5, 1e6, 1e7, 0.1, 0.01) // gold/silver beyond
    val tolerances = mapOf("brown" to 1.0, "red" to 2.0, "green" to 0.5, "blue" to 0.25,
        "violet" to 0.1, "grey" to 0.05, "gold" to 5.0, "silver" to 10.0)
    val multExtras = linkedMapOf("gold" to 0.1, "silver" to 0.01)

    fun bandValue(name: String): Int? = colors.indexOf(name).let { if (it >= 0) it else null }
}

@Composable
fun BandsScreen(sess: Session) {
    val bandsS = st(sess, "bands.n", "4"); var bands = bandsS.value.toIntOrNull() ?: 4
    ChipRow(listOf("4-band", "5-band"), if (bands == 4) "4-band" else "5-band") { bands = if (it == "4-band") 4 else 5 }
    Spacer(Modifier.height(8.dp))
    val n = bands + 1 // + tolerance band
    val picks = remember(bands) { mutableStateListOf(*Array(n) { "black" }) }
    val allColors = BandColors.colors + BandColors.multExtras.keys.toList() + listOf("gold","silver")
    Text("pick band colors (left to right)", color = TextDim, fontSize = 12.sp)
    repeat(n) { bi ->
        val relevant = when {
            bi < n - 1 && bi < 2 -> BandColors.colors
            bi == n - 2 -> BandColors.colors + BandColors.multExtras.keys.toList() // multiplier
            else -> listOf("brown","red","green","blue","violet","grey","gold","silver") // tolerance
        }
        val isTol = bi == n - 1
        val isMult = bi == n - 2
        Spacer(Modifier.height(4.dp))
        Row(Modifier.fillMaxWidth(), verticalAlignment = Alignment.CenterVertically) {
            Text(if (isTol) "tol" else if (isMult) "×" else "${bi + 1}", color = Accent, fontSize = 13.sp,
                fontFamily = FontFamily.Monospace, modifier = Modifier.width(32.dp))
            ChipRow(relevant, picks[bi]) { picks[bi] = it }
        }
    }
    Spacer(Modifier.height(8.dp))
    val digits = (0 until n - 2).map { BandColors.bandValue(picks[it]) ?: 0 }
    val multStr = picks[n - 2]
    val mult = (BandColors.multipliers.getOrNull(BandColors.bandValue(multStr) ?: -1)
        ?: BandColors.multExtras[multStr] ?: 1.0)
    val tolStr = picks[n - 1]
    val tol = BandColors.tolerances[tolStr] ?: 20.0
    val v = (digits[0] * 10 + digits[1]) * mult * (if (bands == 5) digits.getOrNull(2)?.let { 10 } ?: 1 else 1).let {
        if (bands == 5) (digits[0] * 100 + digits[1] * 10 + digits[2]) * mult else (digits[0] * 10 + digits[1]) * mult
    }
    Result("R = ${ESeries.formatOhms(v)} ±${tol}%")
}

// ---------- voltage divider with unit selector ----------
object SelUnit {
    val ohmOpts = listOf("Ω", "kΩ", "MΩ")
    fun toOhms(v: Double, unit: String): Double = when (unit) { "kΩ" -> v * 1e3; "MΩ" -> v * 1e6; else -> v }
}

@Composable
fun VDivScreen(sess: Session) {
    var r1 by st(sess, "vdiv.r1"); var r2 by st(sess, "vdiv.r2")
    var u1 by st(sess, "vdiv.u1", "Ω"); var u2 by st(sess, "vdiv.u2", "Ω")
    var vin by st(sess, "vdiv.vin")
    NumField("Vin — volts", vin) { vin = it }
    NumField("R1 (top) — value", r1) { r1 = it }
    ChipRow(SelUnit.ohmOpts, u1) { u1 = it }
    NumField("R2 (bottom) — value", r2) { r2 = it }
    ChipRow(SelUnit.ohmOpts, u2) { u2 = it }
    val V = d(vin); val R1 = d(r1)?.let { SelUnit.toOhms(it, u1) }; val R2 = d(r2)?.let { SelUnit.toOhms(it, u2) }
    if (V != null && R1 != null && R2 != null) {
        val v = VoltageDivider.vout(R1, R2, V)
        val i = V / (R1 + R2)
        val pR1 = i * i * R1; val pR2 = i * i * R2
        Result("Vout = ${String.format("%.4g", v)} V\nI = ${String.format("%.4g", i * 1000)} mA\nR1 burn = ${String.format("%.3g", pR1)} W, R2 = ${String.format("%.3g", pR2)} W")
    }
    Spacer(Modifier.height(10.dp))
    Text("…or target Vout → best E24 pair", color = TextDim, fontSize = 13.sp)
    var vwant by remember { mutableStateOf("") }
    NumField("wanted Vout", vwant) { vwant = it }
    val W = d(vwant)
    if (V != null && W != null) {
        val (a, b) = VoltageDivider.bestPair(V, W)
        Result("R1 = ${ESeries.formatOhms(a)}, R2 = ${ESeries.formatOhms(b)} → Vout = ${String.format("%.4g", VoltageDivider.vout(a, b, V))} V")
    }
}

// ---------- units with picker ----------
@Composable
fun ConvScreen(sess: Session) {
    var v by st(sess, "conv.v")
    var sel by st(sess, "conv.sel", "mm → in")
    // extended categories incl. power + torque
    val all = UnitConv.categories.entries.flatMap { (cat, defs) -> defs.map { cat to it } } +
        listOf(
            "Power" to UnitConv.PairDef("kW → HP", 1.34102),
            "Power" to UnitConv.PairDef("HP → kW", 0.745699),
            "Power" to UnitConv.PairDef("PS → kW", 0.735499),
            "Power" to UnitConv.PairDef("kW → PS", 1.35962),
            "Torque" to UnitConv.PairDef("Nm → in·lb", 8.85075),
            "Torque" to UnitConv.PairDef("ft·lb → Nm", 1.35582)
        )
    val cats = all.map { it.first }.distinct()
    var cat by st(sess, "conv.cat", cats.first())
    Text("category", color = TextDim, fontSize = 12.sp)
    ChipRow(cats, cat) { cat = it }
    Spacer(Modifier.height(6.dp))
    val defs = all.filter { it.first == cat }.map { it.second }
    Text("conversion", color = TextDim, fontSize = 12.sp)
    Column {
        defs.forEach { pd -> Chip(pd.label, sel == pd.label) { sel = pd.label } }
    }
    NumField("value", v) { v = it }
    val V = d(v)
    Result(if (V != null) "$sel: ${String.format("%.4g", UnitConv.convert(sel, V))}" else "—")
}

// ---------- battery with chemistry picker ----------
@Composable
fun BattScreen(sess: Session) {
    var ah by st(sess, "batt.ah"); var pv by st(sess, "batt.pv", "3.7")
    var w by st(sess, "batt.w")
    var chem by st(sess, "batt.chem", "Li-ion 18650")
    var svar by st(sess, "batt.s")
    var per = if (chem == "LiFePO4") 3.2 else 3.7
    val chems = listOf("Li-ion 18650", "LiPo", "LiFePO4", "raw (no DoD)")
    NumField("capacity (Ah, or mAh with 'm' suffix)", ah) { ah = it }
    Text("chemistry → DoD", color = TextDim, fontSize = 12.sp)
    Column {
        chems.forEach { c -> Chip(c, chem == c) { chem = c } }
    }
    Text("…or pick S-count", color = TextDim, fontSize = 12.sp)
    ChipRow(listOf("2s","3s","4s","5s","6s","7s","8s"), svar) {
        svar = it
        val per2 = when (chem) { "LiFePO4" -> 3.2; else -> 3.7 }
        pv = String.format("%.2f", per2 * it.removeSuffix("s").toInt())
    }
    Text("nominal cell: ${if (chem == "LiFePO4") 3.2 else 3.7} V — pack voltage stays editable", color = TextDim, fontSize = 11.sp)
    NumField("pack voltage (V)", pv) { pv = it }
    NumField("load (W)", w) { w = it }
    var ahVal = d(ah.replace(Regex("[a-zA-Z]"), ""))
    if (ah.trim().lowercase().endsWith("m") == true && ahVal != null) ahVal = ahVal / 1000.0
    val dod = when (chem) { "raw (no DoD)" -> 1.0; else -> 0.8 }
    val A = ahVal; val P = d(pv); val W = d(w)
    val h = if (A != null && P != null && W != null && W > 0) A * P * dod / W else null
    Result(if (h != null) "usable = ${String.format("%.2f", (A ?: 0.0) * (P ?: 0.0) * dod)} Wh (${dod * 100}% DoD)\nruntime ≈ ${String.format("%.2f", h)} h (${String.format("%.1f", h * 60)} min)" else "—")
}

// ---------- remaining (unchanged logic) ----------
@Composable
fun OhmScreen(sess: Session) {
    var u by st(sess, "ohm.u"); var i by st(sess, "ohm.i")
    var r by st(sess, "ohm.r"); var p by st(sess, "ohm.p")
    val res = OhmsLaw.solve(d(u), d(i), d(r), d(p))
    NumField("U — volts (blank if unknown)", u) { u = it }
    NumField("I — amps", i) { i = it }
    NumField("R — ohms", r) { r = it }
    NumField("P — watts", p) { p = it }
    val f = { v: Double? -> if (v == null) "?" else String.format("%.4g", v) }
    Result("U = ${f(res.u)} V\nI = ${f(res.i)} A\nR = ${if (res.r != null) ESeries.formatOhms(res.r!!) else "?"}\nP = ${f(res.p)} W")
}

@Composable
fun SmdResScreen(sess: Session) {
    var code by st(sess, "smdr.code")
    val v = SmdResistor.decode(code)
    Column {
        NumField("SMD code (472, 4702, 4R7, 01C)", code, numeric = false) { code = it }
        Result(if (v != null) "R = ${ESeries.formatOhms(v)}" else "—")
        Spacer(Modifier.height(8.dp))
        var valS by st(sess, "smdr.val")
        NumField("…or value → code (e.g. 4700)", valS) { valS = it }
        val vv = d(valS)
        Result(if (vv != null && vv > 0) "code = ${SmdResistor.encode(vv)}" else "—")
    }
}

@Composable
fun SmdCapScreen(sess: Session) {
    var code by st(sess, "smdc.code")
    val pf = SmdCapacitor.decode(code)
    NumField("SMD code (104)", code, numeric = false) { code = it }
    Result(if (pf != null) {
        val f = when { pf >= 1e6 -> "${pf / 1e6} µF"; pf >= 1e3 -> "${pf / 1e3} nF"; else -> "$pf pF" }
        "C = $f"
    } else "—")
}

@Composable
fun ESeriesScreen(sess: Session) {
    var v by st(sess, "es.v")
    var series by st(sess, "es.series", "E24")
    ChipRow(listOf("E6", "E12", "E24", "E96"), series) { series = it }
    NumField("value (ohms)", v) { v = it }
    val V = d(v)
    Result(if (V != null) "nearest $series: ${ESeries.nearest(V, series)}" else "—")
}

@Composable
fun LedScreen(sess: Session) {
    var vin by st(sess, "led.vin"); var vf by st(sess, "led.vf", "2.0"); var ma by st(sess, "led.ma", "20")
    NumField("supply V", vin) { vin = it }
    NumField("LED Vf (V)", vf) { vf = it }
    NumField("current (mA)", ma) { ma = it }
    val V = d(vin); val F = d(vf); val M = d(ma)
    val r = if (V != null && F != null && M != null) LedResistor.calc(V, F, M) else null
    Result(if (r != null) "R = ${ESeries.formatOhms(r.ohms)} (nearest: ${ESeries.nearest(r.ohms)})\ndissipation = ${String.format("%.3g", r.watts)} W" else "need Vin > Vf and I > 0")
}

@Composable
fun WireScreen(sess: Session) {
    var mm by st(sess, "wire.mm")
    NumField("copper mm²", mm) { mm = it }
    val M = d(mm)
    Result(if (M != null) "ampacity ≈ ${Wire.ampacity(M)} A (short run, conservative)" else "—")
}

@Composable
fun VDropScreen(sess: Session) {
    var len by st(sess, "vd.len"); var mm by st(sess, "vd.mm")
    var a by st(sess, "vd.a"); var sys by st(sess, "vd.sys")
    NumField("cable length (m, one-way)", len) { len = it }
    NumField("cross-section mm²", mm) { mm = it }
    NumField("load (A)", a) { a = it }
    NumField("system voltage (V)", sys) { sys = it }
    val L = d(len); val M = d(mm); val A = d(a); val S = d(sys)
    val res = if (L != null && M != null && A != null && S != null) Wire.voltageDrop(L, M, A, S) else null
    Result(if (res != null) "drop = ${String.format("%.3g", res.first)} V (${String.format("%.2f", res.second)} %)\nrecommend < 3 % for loads, < 10 % for charging" else "—")
}

@Composable
fun W2AScreen(sess: Session) {
    var w by st(sess, "w2a.w"); var v by st(sess, "w2a.v", "230")
    var mode by st(sess, "w2a.mode", "DC")
    var pfS by st(sess, "w2a.pf", "0.8")
    ChipRow(listOf("DC", "AC"), mode) { mode = it }
    if (mode == "AC") NumField("power factor (cos φ, 0–1)", pfS) { pfS = it }
    val pf = d(pfS)?.coerceIn(0.01, 1.0) ?: 0.8
    Text("power (W) ↔ current", color = TextDim, fontSize = 12.sp)
    NumField("power (W)", w) { w = it }
    NumField("voltage (V)", v) { v = it }
    val W = d(w); val V = d(v)
    if (W != null && V != null && V > 0) {
        val i = W / V
        Result(if (mode == "AC")
            "I = ${String.format("%.4g", i)} A\nP(real) = ${String.format("%.4g", W * pf)} W · S(apparent) = ${String.format("%.4g", W)} VA · PF = $pf"
        else "I = ${String.format("%.4g", i)} A")
    }
    Spacer(Modifier.height(8.dp))
    var cur by st(sess, "w2a.cur")
    NumField("…or current (A) → W", cur) { cur = it }
    val I = d(cur)
    Result(if (I != null && V != null) "P = ${String.format("%.4g", I * V)} W (${if (mode == "AC") "S = VA; real W = VA × $pf" else "DC"})" else "—")
}

@Composable
fun SolarScreen(sess: Session) {
    var pw by st(sess, "sol.pw")
    var n by st(sess, "sol.n"); var sun by st(sess, "sol.sun", "4.5")
    NumField("panel W", pw) { pw = it }
    NumField("panel count", n) { n = it }
    NumField("peak sun hours/day", sun) { sun = it }
    val P = d(pw); val N = d(n); val S = d(sun)
    val wh = if (P != null && N != null && S != null) Solar.dailyWh(P, N.toInt(), S) else null
    Result(if (wh != null) "≈ ${String.format("%.1f", wh / 1000)} kWh/day (into batteries, 85 % eff)\n≈ ${String.format("%.0f", wh / 12)} Ah/day @12V" else "—")
}

@Composable
fun FuseScreen(sess: Session) {
    var a by st(sess, "fuse.a")
    NumField("load current (A)", a) { a = it }
    val A = d(a)
    Result(if (A != null) "fuse = ${Fuse.next(A)} A (load × 1.25, next standard)" else "—")
}

@Composable
fun AdcScreen(sess: Session) {
    var r1 by st(sess, "adc.r1"); var r2 by st(sess, "adc.r2")
    var vin by st(sess, "adc.vin"); var vref by st(sess, "adc.vref", "3.3"); var bits by st(sess, "adc.bits", "10")
    NumField("R1 (top) Ω", r1) { r1 = it }
    NumField("R2 (bottom) Ω", r2) { r2 = it }
    NumField("Vin", vin) { vin = it }
    val R1 = d(r1); val R2 = d(r2); val V = d(vin); val Ref = d(vref)
    val res = if (R1 != null && R2 != null && V != null && Ref != null) AdcDivider.calc(R1, R2, V, Ref, bits.toIntOrNull() ?: 10) else null
    Result(if (res != null) "pin V = ${String.format("%.4g", res.pinV)} (clipped ${if (res.pinV > (Ref ?: 0.0)) "! above vref" else "ok"})\ncounts = ${res.counts} / ${(1 shl (bits.toIntOrNull() ?: 10)) - 1}\nresolution = ${String.format("%.2f", res.mvPerCount)} mV/count" else "—")
}

@Composable
fun HzScreen(sess: Session) {
    var rpm by st(sess, "hz.rpm")
    NumField("RPM → Hz", rpm) { rpm = it }
    val R = d(rpm)
    Result(if (R != null) "Hz = ${String.format("%.4g", R / 60)}" else "—")
    Spacer(Modifier.height(8.dp))
    var hz by st(sess, "hz.hz")
    NumField("Hz → RPM", hz) { hz = it }
    val H = d(hz)
    Result(if (H != null) "RPM = ${String.format("%.4g", H * 60)}" else "—")
}

@Composable
fun PctScreen(sess: Session) {
    var base by st(sess, "pct.base"); var pct by st(sess, "pct.pct")
    NumField("base value", base) { base = it }
    NumField("+/- % (e.g. 5 or -5)", pct) { pct = it }
    val B = d(base); val P = d(pct)
    Result(if (B != null && P != null) "result = ${String.format("%.4g", B * (1 + P / 100))}" else "—")
}

// ---------- router ----------
// state-key prefix per screen id; screens sharing multiple prefixes list them all
val PREFIXES = mapOf(
    "calc" to "calc", "ohm" to "ohm", "smdr" to "smdr", "smdc" to "smdc",
    "bands" to "bands", "vdiv" to "vdiv", "eseries" to "es", "led" to "led",
    "wire" to "wire", "vdrop" to "vd", "conv" to "conv", "batt" to "batt",
    "w2a" to "w2a", "solar" to "sol", "fuse" to "fuse", "adc" to "adc",
    "hz" to "hz", "pct" to "pct"
)
@Composable
fun CalcScreen(id: String, sess: Session, openOther: (String) -> Unit) {
    val def = CALCS.first { it.id == id }
    CalcScaffold(title = def.title, onBack = { Nav.value = "home" }, onReset = {
        val pfx = PREFIXES[id] ?: id.takeWhile { it.isLetter() }
        sess.map.keys.filter { it.startsWith(pfx) }.forEach { sess.map.remove(it) }
        sess.gen.value++
    }) {
        when (id) {
            "calc" -> StandardCalc(sess)
            "ohm" -> OhmScreen(sess)
            "smdr" -> SmdResScreen(sess)
            "smdc" -> SmdCapScreen(sess)
            "bands" -> BandsScreen(sess)
            "vdiv" -> VDivScreen(sess)
            "eseries" -> ESeriesScreen(sess)
            "led" -> LedScreen(sess)
            "wire" -> WireScreen(sess)
            "vdrop" -> VDropScreen(sess)
            "conv" -> ConvScreen(sess)
            "batt" -> BattScreen(sess)
            "w2a" -> W2AScreen(sess)
            "solar" -> SolarScreen(sess)
            "fuse" -> FuseScreen(sess)
            "adc" -> AdcScreen(sess)
            "hz" -> HzScreen(sess)
            "pct" -> PctScreen(sess)
            else -> Text("TODO", color = TextMain)
        }
    }
}
