package ir.renpy.tool

import android.app.*
import android.content.Intent
import android.content.Context
import android.net.Uri
import android.os.IBinder
import androidx.core.app.NotificationCompat
import androidx.documentfile.provider.DocumentFile
import com.chaquo.python.Python
import com.chaquo.python.android.AndroidPlatform
import kotlinx.coroutines.*
import java.io.File
import java.io.InputStream
import java.util.zip.ZipInputStream

class ConversionService : Service() {
    private val scope = CoroutineScope(SupervisorJob() + Dispatchers.IO)
    private var active = false
    override fun onBind(intent: Intent?): IBinder? = null
    override fun onStartCommand(intent: Intent?, flags: Int, startId: Int): Int {
        if (active) return START_NOT_STICKY
        val inputs = intent?.getStringArrayListExtra("inputs")?.map(Uri::parse).orEmpty()
        val output = intent?.getStringExtra("output")
        if (inputs.isEmpty() || output == null) { stopSelf(); return START_NOT_STICKY }
        active = true
        val job = Job(inputs, intent!!.getBooleanExtra("tree", false), Uri.parse(output), Options(
            intent.getBooleanExtra("overwrite", false), intent.getBooleanExtra("harder", false),
            intent.getBooleanExtra("tl", true), intent.getBooleanExtra("offset", true)), intent.getBooleanExtra("compile", false))
        getSystemService(NotificationManager::class.java).createNotificationChannel(NotificationChannel("conversion", "تبدیل فایل", NotificationManager.IMPORTANCE_LOW))
        startForeground(1, notification("آماده‌سازی…"))
        JobState.set(Progress(running = true))
        scope.launch {
            try { process(job) }
            catch (e: Exception) { JobState.log("خطای پردازش: ${e.message}") }
            finally {
                JobState.set(JobState.state.value.copy(running = false))
                active = false
                stopForeground(STOP_FOREGROUND_REMOVE)
                stopSelf()
            }
        }
        return START_NOT_STICKY
    }
    private fun notification(text: String): Notification {
        val open = PendingIntent.getActivity(this, 0, Intent(this, MainActivity::class.java), PendingIntent.FLAG_IMMUTABLE)
        return NotificationCompat.Builder(this, "conversion").setSmallIcon(android.R.drawable.stat_sys_download)
            .setContentTitle("تبدیل Ren’Py").setContentText(text).setContentIntent(open).setOngoing(true).build()
    }
    private fun copyLimited(input: InputStream, file: File) {
        input.use { src -> file.outputStream().use { out ->
            val buffer = ByteArray(8192); var total = 0L
            while (true) { val n = src.read(buffer); if (n < 0) break; total += n
                require(total <= 32L * 1024 * 1024) { "فایل بیش از ۳۲ مگابایت" }; out.write(buffer, 0, n) }
        } }
    }
    private fun process(job: Job) {
        val work = File(cacheDir, "work").apply { deleteRecursively(); mkdirs() }
        val results = File(cacheDir, "results").apply { deleteRecursively(); mkdirs() }
        val files = mutableListOf<Pair<String, File>>()
        val inputSuffix = if (job.compile) ".rpy" else ".rpyc"
        var bytes = 0L
        fun stage(name: String, input: () -> InputStream) {
            require(files.size < 3000) { "حداکثر ۳۰۰۰ فایل در هر نوبت" }
            val parts = name.replace('\\', '/').split('/')
            require(parts.none { it == ".." || it.isBlank() } && !name.startsWith('/')) { "مسیر ناامن: $name" }
            if (!name.endsWith(inputSuffix, true) || (!job.options.translations && "tl" in parts)) return
            val f = File(work, "${files.size}$inputSuffix")
            copyLimited(input(), f); bytes += f.length()
            require(bytes <= 256L * 1024 * 1024) { "حجم ورودی‌ها بیش از ۲۵۶ مگابایت" }
            files.add(name to f)
        }
        fun walk(doc: DocumentFile, prefix: String, depth: Int) {
            require(depth < 64) { "عمق پوشه بیش از حد مجاز" }
            doc.listFiles().forEach { child ->
                val name = prefix + (child.name ?: "unknown")
                runCatching {
                    if (child.isDirectory) walk(child, "$name/", depth + 1)
                    else stage(name) { contentResolver.openInputStream(child.uri) ?: error("فایل خوانده نشد") }
                }.onFailure { JobState.log("ورودی $name: ${it.message}") }
            }
        }
        if (job.tree) walk(DocumentFile.fromTreeUri(this, job.inputs.first()) ?: error("پوشه نامعتبر"), "", 0)
        else job.inputs.forEach { uri ->
            val name = DocumentFile.fromSingleUri(this, uri)?.name ?: "input.rpyc"
            runCatching {
                if (name.endsWith(".zip", true)) {
                    ZipInputStream(contentResolver.openInputStream(uri) ?: error("ZIP خوانده نشد")).use { zip ->
                        var entries = 0
                        while (true) {
                            val entry = zip.nextEntry ?: break
                            require(++entries <= 10000) { "تعداد ورودی ZIP بیش از حد" }
                            if (!entry.isDirectory) stage(entry.name) {
                                // stage closes its stream; retain the parent ZIP for the next entry.
                                object : java.io.FilterInputStream(zip) { override fun close() {} }
                            }
                            zip.closeEntry()
                        }
                    }
                } else stage(name) { contentResolver.openInputStream(uri) ?: error("فایل خوانده نشد") }
            }.onFailure { JobState.log("ورودی $name: ${it.message}") }
        }
        JobState.set(JobState.state.value.copy(total = files.size))
        if (files.isEmpty()) { JobState.log("فایل $inputSuffix پیدا نشد"); return }
        val root = DocumentFile.fromTreeUri(this, job.output) ?: error("پوشه خروجی نامعتبر")
        if (!Python.isStarted()) Python.start(AndroidPlatform(this))
        val bridge = Python.getInstance().getModule("bridge")
        files.forEach { (name, local) ->
            var skipped = false
            val result = runCatching {
                val path = if (job.compile) name + "c" else name.dropLast(1)
                var dir = root
                val parts = path.split('/')
                parts.dropLast(1).forEach { part ->
                    dir = dir.findFile(part)?.also { require(it.isDirectory) { "نام پوشه با فایل تداخل دارد" } }
                        ?: dir.createDirectory(part) ?: error("ساخت پوشه ناموفق")
                }
                val old = dir.findFile(parts.last())
                if (old != null && !job.options.overwrite) { skipped = true; return@runCatching null }
                val response = BridgeResult.parse(if (job.compile)
                    bridge.callAttr("compile_file", local.absolutePath, "8.3.7", name).toString()
                    else bridge.callAttr("convert", local.absolutePath, job.options.harder, job.options.initOffset).toString())
                if (response.log.isNotBlank()) JobState.log(response.log.takeLast(6000))
                check(response.ok) { response.error.ifBlank { "فایل خراب یا نسخه ناسازگار" } }
                val generated = File(response.output)
                val dest = old ?: dir.createFile(if (job.compile) "application/octet-stream" else "text/plain", parts.last()) ?: error("ایجاد خروجی ناموفق")
                (contentResolver.openOutputStream(dest.uri, "wt") ?: error("خروجی قابل نوشتن نیست")).use { out -> generated.inputStream().use { it.copyTo(out) } }
                val preview = File(results, "${JobState.state.value.done}${if (job.compile) ".rpyc" else ".rpy"}")
                generated.copyTo(preview, overwrite = true)
                ResultFile(path, preview.absolutePath, job.compile)
            }
            val s = JobState.state.value
            JobState.set(s.copy(done = s.done + 1, success = s.success + if (result.isSuccess && !skipped) 1 else 0,
                failed = s.failed + if (result.isFailure) 1 else 0, skipped = s.skipped + if (skipped) 1 else 0,
                results = s.results + listOfNotNull(result.getOrNull())))
            JobState.log("${if (skipped) "رد شد" else if (result.isSuccess) "موفق" else "ناموفق"}: $name ${result.exceptionOrNull()?.message.orEmpty()}")
            getSystemService(NotificationManager::class.java).notify(1, notification("${s.done + 1} از ${files.size}"))
        }
        work.deleteRecursively()
    }
    override fun onDestroy() { scope.cancel(); super.onDestroy() }
    companion object {
        fun start(context: Context, job: Job) {
            context.startForegroundService(Intent(context, ConversionService::class.java).apply {
                putStringArrayListExtra("inputs", ArrayList(job.inputs.map(Uri::toString)))
                putExtra("compile", job.compile)
                putExtra("output", job.output.toString()); putExtra("tree", job.tree)
                putExtra("overwrite", job.options.overwrite); putExtra("harder", job.options.harder)
                putExtra("tl", job.options.translations); putExtra("offset", job.options.initOffset)
            })
        }
    }
}
