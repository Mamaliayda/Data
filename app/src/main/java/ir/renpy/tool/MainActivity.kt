package ir.renpy.tool

import android.Manifest
import android.content.Intent
import android.net.Uri
import android.os.Build
import android.os.Bundle
import androidx.activity.ComponentActivity
import androidx.activity.compose.setContent
import androidx.activity.result.contract.ActivityResultContracts
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.compose.foundation.background
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.text.selection.SelectionContainer
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.platform.LocalLayoutDirection
import androidx.compose.ui.text.AnnotatedString
import androidx.compose.ui.text.SpanStyle
import androidx.compose.ui.text.buildAnnotatedString
import androidx.compose.ui.text.font.Font
import androidx.compose.ui.text.font.FontFamily
import androidx.compose.ui.text.withStyle
import androidx.compose.ui.unit.LayoutDirection
import androidx.compose.ui.unit.dp
import androidx.core.content.FileProvider
import androidx.lifecycle.viewmodel.compose.viewModel
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import java.io.File
import kotlinx.coroutines.launch
import kotlinx.coroutines.withContext
import kotlinx.coroutines.Dispatchers

class MainActivity : ComponentActivity() {
    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        setContent { MaterialTheme(typography = persianTypography(), colorScheme = darkColorScheme(primary = Color(0xFFB8A3FF), background = Color(0xFF111019))) {
            CompositionLocalProvider(LocalLayoutDirection provides LayoutDirection.Rtl) { App() }
        } }
    }
    private fun persist(uri: Uri) { runCatching { contentResolver.takePersistableUriPermission(uri, Intent.FLAG_GRANT_READ_URI_PERMISSION or Intent.FLAG_GRANT_WRITE_URI_PERMISSION) } }
    @Composable private fun App(vm: MainViewModel = viewModel()) {
        val state by vm.progress.collectAsStateWithLifecycle()
        val uiScope = rememberCoroutineScope()
        var page by remember { mutableStateOf("خانه") }
        var compileMode by remember { mutableStateOf(false) }
        var inputCount by remember { mutableIntStateOf(vm.inputs.size) }
        var outputText by remember { mutableStateOf(vm.output?.toString().orEmpty()) }
        var error by remember { mutableStateOf("") }
        val prefs = remember { getSharedPreferences("settings", MODE_PRIVATE) }
        var overwrite by remember { mutableStateOf(prefs.getBoolean("overwrite", false)) }
        var harder by remember { mutableStateOf(prefs.getBoolean("harder", false)) }
        var tl by remember { mutableStateOf(prefs.getBoolean("tl", true)) }
        var offset by remember { mutableStateOf(prefs.getBoolean("offset", true)) }
        var preview by remember { mutableStateOf<ResultFile?>(null) }
        var previewText by remember { mutableStateOf("") }
        var saving by remember { mutableStateOf<ResultFile?>(null) }
        val permissions = rememberLauncherForActivityResult(ActivityResultContracts.RequestPermission()) { }
        val files = rememberLauncherForActivityResult(ActivityResultContracts.OpenMultipleDocuments()) { uris ->
            if (uris.isNotEmpty()) { uris.forEach(::persist); vm.inputs = uris; vm.tree = false; inputCount = uris.size }
        }
        val folder = rememberLauncherForActivityResult(ActivityResultContracts.OpenDocumentTree()) { uri ->
            if (uri != null) { persist(uri); vm.inputs = listOf(uri); vm.tree = true; inputCount = 1 }
        }
        val output = rememberLauncherForActivityResult(ActivityResultContracts.OpenDocumentTree()) { uri ->
            if (uri != null) { persist(uri); vm.output = uri; outputText = uri.toString() }
        }
        val save = rememberLauncherForActivityResult(ActivityResultContracts.CreateDocument("application/octet-stream")) { uri ->
            val source = saving
            if (uri != null && source != null) uiScope.launch {
                val saved = withContext(Dispatchers.IO) { runCatching {
                    contentResolver.openOutputStream(uri, "wt")!!.use { out -> File(source.path).inputStream().use { it.copyTo(out) } }
                } }
                saved.onFailure { error = it.message.orEmpty() }
            }
        }
        LaunchedEffect(preview) {
            previewText = ""
            preview?.let { file ->
                previewText = kotlinx.coroutines.withContext(kotlinx.coroutines.Dispatchers.IO) {
                    if (file.compiled) "فایل باینری RPYC2 است؛ آن را در پروژهٔ Ren’Py 8.3.7 آزمایش کنید. پیش‌نمایش متنی ندارد." else runCatching { File(file.path).reader().use { reader -> val chars = CharArray(100000); val n = reader.read(chars); if (n > 0) String(chars, 0, n) else "" } }.getOrDefault("خواندن پیش‌نمایش ناموفق")
                }
            }
        }
        Surface(Modifier.fillMaxSize()) { Column(Modifier.fillMaxSize().padding(20.dp)) {
            Text("مبدل Ren’Py", style = MaterialTheme.typography.headlineMedium)
            Text("${BuildConfig.VERSION_NAME} • آفلاین • بدون روت", color = MaterialTheme.colorScheme.primary)
            Spacer(Modifier.height(16.dp))
            Row(horizontalArrangement = Arrangement.spacedBy(4.dp)) {
                listOf("خانه", "پردازش", "تنظیمات", "درباره").forEach { title -> TextButton(onClick = { page = title }) { Text(title) } }
            }
            if (error.isNotBlank()) { Text(error, color = MaterialTheme.colorScheme.error); TextButton(onClick = { error = "" }) { Text("بستن پیام") } }
            LazyColumn(Modifier.weight(1f), verticalArrangement = Arrangement.spacedBy(14.dp)) {
                when (page) {
                    "خانه" -> {
                        item { Card(Modifier.fillMaxWidth()) { Column(Modifier.padding(20.dp), verticalArrangement = Arrangement.spacedBy(10.dp)) {
                            Text(if (compileMode) "کامپایل آزمایشی" else "دیکامپایل", style = MaterialTheme.typography.headlineSmall)
                            Row {
                                TextButton(enabled = !state.running, onClick = { compileMode = false }) { Text("دیکامپایل") }
                                TextButton(enabled = !state.running, onClick = { compileMode = true }) { Text("کامپایل") }
                            }
                            Text(if (compileMode) "سورس ‎.rpy → فایل ‎.rpyc • هدف فقط Ren’Py 8.3.7" else "فایل کامپایل‌شده ‎.rpyc → سورس ‎.rpy")
                            if (compileMode) Text("syntax check خودکار پیش از ذخیره. Screen Language استاندارد پشتیبانی می‌شود؛ نسخهٔ ۷ و style/layeredimage/python early پشتیبانی نمی‌شوند. حداکثر سورس ۲ مگابایت.")
                            Text("فقط فایل‌های مجاز خود را انتخاب کنید. حداکثر ۳۲ مگابایت برای هر فایل.")
                            Button(enabled = !state.running, onClick = { files.launch(arrayOf("*/*")) }) { Text("انتخاب فایل‌ها یا ZIP") }
                            OutlinedButton(enabled = !state.running, onClick = { folder.launch(null) }) { Text("انتخاب پوشهٔ ورودی (بازگشتی)") }
                            Text("ورودی انتخاب‌شده: $inputCount")
                            OutlinedButton(enabled = !state.running, onClick = { output.launch(null) }) { Text("انتخاب پوشهٔ خروجی") }
                            Text(if (outputText.isBlank()) "خروجی انتخاب نشده" else "پوشهٔ خروجی انتخاب شد")
                            Button(enabled = !state.running && inputCount > 0 && vm.output != null, onClick = {
                                runCatching {
                                    if (vm.tree && vm.inputs.first() == vm.output) kotlin.error("پوشهٔ ورودی و خروجی باید متفاوت باشند")
                                    if (Build.VERSION.SDK_INT >= 33) permissions.launch(Manifest.permission.POST_NOTIFICATIONS)
                                    ConversionService.start(this@MainActivity, Job(vm.inputs, vm.tree, vm.output!!, Options(overwrite, harder, tl, offset), compileMode))
                                    page = "پردازش"
                                }.onFailure { error = it.message.orEmpty() }
                            }) { Text(if (compileMode) "بررسی نحو و کامپایل" else "شروع دیکامپایل") }
                        } } }
                        item { Card(Modifier.fillMaxWidth()) { Column(Modifier.padding(20.dp)) {
                            Text("کامپایل • آزمایشی", style = MaterialTheme.typography.headlineSmall)
                            Spacer(Modifier.height(8.dp))
                            Text("سورس ‎.rpy → فایل ‎.rpyc")
                            Text("parser اصلی Ren’Py 8.3.7 برای دیالوگ، label، menu، screen استاندارد، شرط/حلقه، Python، تصویر/ATL و دستورات استاندارد صدا و window. فقط هدف 8.3.7؛ سازگاری سایر نسخه‌ها تضمین نمی‌شود.")
                            Button(enabled = !state.running, onClick = { compileMode = true }) { Text("انتخاب حالت کامپایل") }
                        } } }
                    }
                    "پردازش" -> {
                        item {
                            Text(if (state.running) "در حال پردازش…" else "آماده / پایان پردازش", style = MaterialTheme.typography.titleLarge)
                            LinearProgressIndicator(progress = { if (state.total == 0) 0f else state.done.toFloat() / state.total }, modifier = Modifier.fillMaxWidth().padding(vertical = 16.dp))
                            Text("${state.done} از ${state.total} • موفق ${state.success} • ناموفق ${state.failed} • ردشده ${state.skipped}")
                            Text("نتیجه‌ها در پوشهٔ انتخابی ذخیره می‌شوند. پیش‌نمایش موقت تا اجرای بعدی موجود است.")
                        }
                        items(state.results) { result -> OutlinedButton(onClick = { preview = result }) { Text("${if (result.compiled) "دریافت خروجی" else "پیش‌نمایش"}: ${result.name}") } }
                        item { Text("گزارش زنده", style = MaterialTheme.typography.titleMedium) }
                        items(state.log) { line -> SelectionContainer { Text(line, style = MaterialTheme.typography.bodySmall) } }
                    }
                    "تنظیمات" -> {
                        item { Text("گزینه‌های تبدیل", style = MaterialTheme.typography.titleLarge) }
                        item { Toggle("بازنویسی خروجی موجود", overwrite) { overwrite = it; prefs.edit().putBoolean("overwrite", it).apply() } }
                        item { Toggle("تلاش بیشتر (try-harder؛ بازیابی فایل غیرمعمول)", harder) { harder = it; prefs.edit().putBoolean("harder", it).apply() } }
                        item { Toggle("شامل ترجمه‌های پوشهٔ tl", tl) { tl = it; prefs.edit().putBoolean("tl", it).apply() } }
                        item { Toggle("init-offset (برای نسخه‌های قبل از 6.99.10 خاموش کنید)", offset) { offset = it; prefs.edit().putBoolean("offset", it).apply() } }
                        item { Text("انتخاب tl یعنی تبدیل فایل‌های آن پوشه؛ ترجمهٔ خودکار یا ادغام ترجمه انجام نمی‌شود. فایل‌های بسیار بزرگ یا مبهم ممکن است قابل بازیابی نباشند.") }
                    }
                    else -> {
                        item { Text("دربارهٔ مبدل", style = MaterialTheme.typography.titleLarge) }
                        item { Text("فقط برای بازی‌های خودت یا پروژه‌هایی که اجازه‌ی تغییرشان را داری (مود، ترجمه، بازیابی سورس) استفاده کن.") }
                        item { Text("unrpyc v2.0.3 — MIT License\n© 2012–2024 Yuri K. Schlesner, CensoredUsername, Jackmcbarn\nhttps://github.com/CensoredUsername/unrpyc\nپشتیبانی اعلام‌شده: Ren’Py 6.18 تا 8.x؛ تضمین همهٔ فایل‌ها نیست.") }
                        item { Text("کامپایل: زیرمجموعهٔ Ren’Py 8.3.7 — © 2004–2025 Tom Rothamel — MIT. Python future — MIT — Ed Schofield و همکاران.") }
                        item { SelectionContainer { Text(remember { assets.open("Future-LICENSE.txt").bufferedReader().use { it.readText() } }, style = MaterialTheme.typography.bodySmall) } }
                        item { SelectionContainer { Text(remember { assets.open("python/renpy_compile/LICENSE").bufferedReader().use { it.readText() } }, style = MaterialTheme.typography.bodySmall) } }
                        item { SelectionContainer { Text(remember { assets.open("python/unrpyc/LICENSE").bufferedReader().use { it.readText() } }, style = MaterialTheme.typography.bodySmall) } }
                    }
                }
            }
        } }
        if (preview != null) AlertDialog(onDismissRequest = { preview = null }, title = { Text(preview!!.name) }, text = {
            Column(Modifier.heightIn(max = 420.dp)) {
                Text("پیش‌نمایش تا ۱۰۰هزار نویسه؛ خروجی ذخیره‌شده کامل است.")
                CompositionLocalProvider(LocalLayoutDirection provides LayoutDirection.Ltr) {
                    LazyColumn { item { SelectionContainer { Text(highlight(previewText), fontFamily = FontFamily.Monospace) } } }
                }
            }
        }, confirmButton = { TextButton(onClick = {
            runCatching {
                val uri = FileProvider.getUriForFile(this, "$packageName.files", File(preview!!.path))
                startActivity(Intent.createChooser(Intent(Intent.ACTION_SEND).setType(if (preview!!.compiled) "application/octet-stream" else "text/plain").putExtra(Intent.EXTRA_STREAM, uri).addFlags(Intent.FLAG_GRANT_READ_URI_PERMISSION), "اشتراک‌گذاری"))
            }.onFailure { error = it.message.orEmpty() }
        }) { Text("اشتراک") } }, dismissButton = { Row {
            TextButton(onClick = { saving = preview; save.launch(preview!!.name.substringAfterLast('/')) }) { Text("ذخیره") }
            TextButton(onClick = { preview = null }) { Text("بستن") }
        } })
    }
}
@Composable private fun Toggle(label: String, checked: Boolean, change: (Boolean) -> Unit) {
    Row(Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.SpaceBetween) {
        Text(label, Modifier.weight(1f)); Switch(checked = checked, onCheckedChange = change)
    }
}
private fun highlight(source: String): AnnotatedString = buildAnnotatedString {
    val regex = Regex("#[^\\n]*|\"[^\"\\n]*\"|\\b(label|menu|if|else|elif|return|jump|call|scene|show|hide|define|screen|python|init|translate)\\b")
    var pos = 0
    regex.findAll(source).forEach { match ->
        append(source.substring(pos, match.range.first))
        withStyle(SpanStyle(color = if (match.value.startsWith('#')) Color(0xFF80A18A) else if (match.value.startsWith('"')) Color(0xFFE6C384) else Color(0xFFC8AAFF))) { append(match.value) }
        pos = match.range.last + 1
    }
    append(source.substring(pos))
}

private fun persianTypography(): Typography {
    val font = FontFamily(Font(R.font.vazirmatn))
    val base = Typography()
    return Typography(
        displayLarge = base.displayLarge.copy(fontFamily = font),
        displayMedium = base.displayMedium.copy(fontFamily = font),
        displaySmall = base.displaySmall.copy(fontFamily = font),
        headlineLarge = base.headlineLarge.copy(fontFamily = font),
        headlineMedium = base.headlineMedium.copy(fontFamily = font),
        headlineSmall = base.headlineSmall.copy(fontFamily = font),
        titleLarge = base.titleLarge.copy(fontFamily = font),
        titleMedium = base.titleMedium.copy(fontFamily = font),
        titleSmall = base.titleSmall.copy(fontFamily = font),
        bodyLarge = base.bodyLarge.copy(fontFamily = font),
        bodyMedium = base.bodyMedium.copy(fontFamily = font),
        bodySmall = base.bodySmall.copy(fontFamily = font),
        labelLarge = base.labelLarge.copy(fontFamily = font),
        labelMedium = base.labelMedium.copy(fontFamily = font),
        labelSmall = base.labelSmall.copy(fontFamily = font)
    )
}
