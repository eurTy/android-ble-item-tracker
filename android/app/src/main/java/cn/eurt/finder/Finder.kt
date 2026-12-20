package cn.eurt.finder

import android.content.Context
import android.media.Ringtone
import android.media.RingtoneManager
import android.os.Handler
import android.os.Looper
import android.os.SystemClock
import androidx.compose.runtime.*

enum class Page { HOME, PAIR, SEARCH }

class Finder(private val ctx: Context) {
    private val store = TagStore(ctx)
    private val h = Handler(Looper.getMainLooper())
    private var monitor: BleLink? = null
    private var tone: Ringtone? = null
    private var smooth = Strength()
    private var lastBtn: Int? = null
    private var pending = 0
    private var demoUntil = 0L

    var page by mutableStateOf(Page.HOME)
    var selected by mutableStateOf(Tag("",""))
    var list by mutableStateOf(store.tags())
    var demo by mutableStateOf(false)
    var online by mutableStateOf(false)
    var busy by mutableStateOf(false)
    var waiting by mutableStateOf(false)
    var text by mutableStateOf("")
    var note by mutableStateOf("")
    var power by mutableIntStateOf(0)
    var mv by mutableIntStateOf(0)
    var seconds by mutableIntStateOf(0)
    var level by mutableIntStateOf(0)
    var rssi by mutableStateOf<Int?>(null)
    var reverse by mutableStateOf(false)

    fun home() {
        stop()
        page = Page.HOME
        demo = false
        text = ""
        note = ""
        list = store.tags()
    }
    fun stop() {
        monitor?.close()
        monitor = null
        h.removeCallbacksAndMessages(null)
        runCatching { tone?.stop() }
        tone = null
        busy = false
        online = false
        waiting = false
        reverse = false
        pending = 0
        power = 0
        mv = 0
        seconds = 0
        level = 0
        rssi = null
        lastBtn = null
        smooth = Strength()
        note = ""
        matchList()
    }
    private fun matchList() {
        list = store.tags()
        if (!demo) list.firstOrNull { it.id == selected.id }?.let { selected = it }
    }
    fun interrupted() {
        val active = busy || online
        stop()
        if (active) text = "已暂停查找。若贴片仍在响，可短按停止。"
    }
    fun remove(tag: Tag) {
        runCatching { store.forget(tag.id) }
            .onSuccess { home() }
            .onFailure { text = "移除失败，请检查手机存储。" }
    }
    fun pair(name: String, raw: String) {
        val card = Wire.parse(raw)
        when {
            card == null -> text = "请使用此贴片的 R02 内卡。"
            name.isBlank() -> text = "请输入一个物品名称。"
            list.any { it.id == card.id } -> text = "该编号已在列表。请先回首页验证原记录。"
            list.size >= 5 -> text = "联调版最多保存 5 片。"
            else -> search(Tag(card.id,name.trim().take(20)),card)
        }
    }
    fun search(tag: Tag, card: Wire.Card? = null) {
        stop()
        demo = false
        selected = tag
        page = Page.SEARCH
        busy = true
        text = "准备连接"
        val l = BleLink(ctx,store,tag,card,{ text = it },::onReply,{ d ->
            smooth.push(d)
            level = smooth.level
            rssi = smooth.filtered
        },{ msg -> stop(); text = msg })
        monitor = l
        l.start()
    }
    private fun onReply(r: Wire.Reply) {
        val first = !online
        if (lastBtn != null && lastBtn != r.button && reverse) {
            runCatching {
                tone?.stop()
                tone = RingtoneManager.getRingtone(ctx,RingtoneManager.getDefaultUri(RingtoneManager.TYPE_NOTIFICATION))
                tone?.play()
                val activeTone = tone
                h.postDelayed({ activeTone?.stop() },2000)
            }
            note = "贴片已发来找手机请求"
        }
        lastBtn = r.button
        matchList()
        val previouslyRinging = seconds > 0
        power = r.power
        mv = r.mv
        seconds = r.seconds
        online = true
        busy = false
        if (pending == r.op) {
            pending = 0
            waiting = false
        }
        if (waiting) return
        text = when {
            r.result == 1 -> "低电保护，已禁止响铃"
            r.result == 2 -> "贴片忙，请稍后重试"
            r.result == 3 -> "贴片暂时无法执行"
            r.seconds > 0 -> "贴片响铃中"
            r.op == Wire.BIND -> "绑定成功，可试响"
            previouslyRinging && r.end == 2 -> "已按贴片按键停响"
            previouslyRinging && r.end == 3 -> "贴片已自动停响"
            previouslyRinging && r.end == 4 -> "低电保护已停响"
            previouslyRinging || r.op == Wire.STOP -> "贴片已停响"
            first || r.op == Wire.RING -> "已验证贴片"
            else -> text
        }
    }
    fun control() {
        if (!online || waiting) return
        val action = if (seconds > 0) Wire.STOP else Wire.RING
        if (action == Wire.RING && power == 3) return
        if (!demo) {
            waiting = true
            pending = action
            text = "正在等待贴片确认"
            monitor?.send(action)
        } else if (action == Wire.STOP) {
            demoStop("已停止模拟响铃")
        } else {
            demoUntil = SystemClock.elapsedRealtime()+10000
            text = "模拟响铃中"
            tick()
        }
    }
    fun demoStart() {
        stop()
        demo = true
        page = Page.SEARCH
        selected = Tag("DEMO","钱包")
        text = "已模拟连接"
        online = true
        power = 1
        mv = 2990
        demoSignal(2)
    }
    fun demoSignal(value: Int) {
        if (!demo) return
        level = value
        rssi = listOf(-95,-86,-69,-53)[value]
    }
    fun demoStop(msg: String) {
        if (!demo) return
        demoUntil = 0
        seconds = 0
        text = msg
        h.removeCallbacksAndMessages(null)
    }
    fun demoLost() {
        if (!demo) return
        online = false
        level = 0
        rssi = null
        power = 0
        mv = 0
        text = "模拟断连，手机已无法发送指令"
    }
    private fun tick() {
        seconds = ((demoUntil-SystemClock.elapsedRealtime()+999)/1000).toInt().coerceAtLeast(0)
        if (seconds == 0) text = if (online) "已模拟自动停响" else "模拟断连，贴片本地计时已结束"
        else h.postDelayed({ tick() },250)
    }
}
