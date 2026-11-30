package ir.renpy.tool

import android.app.Application
import android.net.Uri
import androidx.lifecycle.AndroidViewModel
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.asStateFlow
import org.json.JSONObject

data class Options(val overwrite: Boolean = false, val harder: Boolean = false, val translations: Boolean = true, val initOffset: Boolean = true)
data class Job(val inputs: List<Uri>, val tree: Boolean, val output: Uri, val options: Options, val compile: Boolean = false)
data class ResultFile(val name: String, val path: String, val compiled: Boolean = false)
data class Progress(val running: Boolean = false, val done: Int = 0, val total: Int = 0, val success: Int = 0, val failed: Int = 0, val skipped: Int = 0, val log: List<String> = emptyList(), val results: List<ResultFile> = emptyList())
object JobState {
    private val mutable = MutableStateFlow(Progress())
    val state = mutable.asStateFlow()
    @Synchronized fun set(value: Progress) { mutable.value = value }
    @Synchronized fun log(line: String) { mutable.value = mutable.value.copy(log = (mutable.value.log + line).takeLast(400)) }
}
class MainViewModel(app: Application) : AndroidViewModel(app) {
    val progress = JobState.state
    var inputs: List<Uri> = emptyList()
    var tree = false
    var output: Uri? = null
}
data class BridgeResult(val ok: Boolean, val output: String, val log: String, val error: String) {
    companion object {
        fun parse(json: String): BridgeResult {
            val o = JSONObject(json)
            return BridgeResult(o.getBoolean("ok"), o.optString("output"), o.optString("log"), o.optString("error"))
        }
    }
}
