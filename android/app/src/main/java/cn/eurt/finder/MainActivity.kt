package cn.eurt.finder

import android.Manifest
import android.content.pm.PackageManager
import android.os.Bundle
import android.view.WindowManager
import androidx.activity.ComponentActivity
import androidx.activity.compose.BackHandler
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.compose.setContent
import androidx.activity.enableEdgeToEdge
import androidx.activity.result.contract.ActivityResultContracts
import androidx.compose.foundation.Canvas
import androidx.compose.foundation.isSystemInDarkTheme
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.foundation.verticalScroll
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.geometry.*
import androidx.compose.ui.graphics.StrokeCap
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.semantics.*
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.input.KeyboardType
import androidx.compose.ui.text.input.PasswordVisualTransformation
import androidx.compose.ui.unit.dp
import java.text.SimpleDateFormat
import java.util.*

class MainActivity : ComponentActivity() {
    internal lateinit var f: Finder
        private set
    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        enableEdgeToEdge()
        f = Finder(applicationContext)
        setContent {
            val colors = if (isSystemInDarkTheme()) dynamicDarkColorScheme(this) else dynamicLightColorScheme(this)
            MaterialTheme(colorScheme=colors) { App(f) }
        }
    }
    override fun onStop() { f.interrupted(); super.onStop() }
}

private val full = Modifier.fillMaxWidth()
private val wideButton = full.heightIn(min=54.dp)
private val permissions = arrayOf(Manifest.permission.BLUETOOTH_SCAN, Manifest.permission.BLUETOOTH_CONNECT)
private fun seen(tag: Tag) = if (tag.seen == 0L) "暂无已验证记录" else
    "最后发现  " + SimpleDateFormat("MM月dd日 HH:mm",Locale.CHINA).format(Date(tag.seen))

@Composable
private fun App(f: Finder) {
    val activity = LocalContext.current as ComponentActivity
    var pending by remember { mutableStateOf<(() -> Unit)?>(null) }
    val permission = rememberLauncherForActivityResult(ActivityResultContracts.RequestMultiplePermissions()) { result ->
        val done = pending
        pending = null
        if (permissions.all { result[it] == true }) done?.invoke()
        else f.text = "需要附近设备权限。可以重试或在系统设置中授权，演示无需权限。"
    }
    val bluetooth: (() -> Unit) -> Unit = { action ->
        if (permissions.all { activity.checkSelfPermission(it) == PackageManager.PERMISSION_GRANTED }) action()
        else { pending = action; permission.launch(permissions) }
    }
    BackHandler(f.page != Page.HOME) { f.home() }
    DisposableEffect(f.page) {
        val protected = WindowManager.LayoutParams.FLAG_SECURE
        if (f.page == Page.PAIR) activity.window.addFlags(protected)
        onDispose { activity.window.clearFlags(protected) }
    }
    Surface(modifier=Modifier.fillMaxSize()) {
        Box(modifier=Modifier.fillMaxSize().windowInsetsPadding(WindowInsets.safeDrawing),
            contentAlignment=Alignment.TopCenter) {
            key(f.page) {
                Column(Modifier.widthIn(max=620.dp).fillMaxWidth().verticalScroll(rememberScrollState())
                    .imePadding().padding(horizontal=22.dp,vertical=14.dp),
                    verticalArrangement=Arrangement.spacedBy(14.dp)) {
                    Row(full,verticalAlignment=Alignment.CenterVertically,
                        horizontalArrangement=Arrangement.SpaceBetween) {
                        if (f.page == Page.HOME) Text("寻贴",style=MaterialTheme.typography.titleLarge,
                            fontWeight=FontWeight.Bold,color=MaterialTheme.colorScheme.primary)
                        else TextButton(onClick=f::home) { Text("‹  我的物品") }
                        Surface(color=MaterialTheme.colorScheme.secondaryContainer,shape=RoundedCornerShape(50)) {
                            Text(if (f.demo) "模拟体验" else "R0.2   /   联调版",Modifier.padding(14.dp,8.dp),
                                style=MaterialTheme.typography.labelLarge)
                        }
                    }
                    when (f.page) {
                        Page.HOME -> Home(f,bluetooth)
                        Page.PAIR -> PairCard(f,bluetooth)
                        Page.SEARCH -> Search(f,bluetooth)
                    }
                    Spacer(Modifier.height(8.dp))
                }
            }
        }
    }
}

@Composable private fun Heading(s: String) {
    Text(s,Modifier.semantics { heading() },style=MaterialTheme.typography.headlineLarge,fontWeight=FontWeight.Bold)
}
@Composable private fun Detail(s: String) {
    Text(s,style=MaterialTheme.typography.bodyMedium,color=MaterialTheme.colorScheme.onSurfaceVariant)
}
@Composable private fun Info(s: String) {
    if (s.isNotBlank()) Text(s,Modifier.semantics { liveRegion=LiveRegionMode.Polite },
        style=MaterialTheme.typography.titleMedium,color=MaterialTheme.colorScheme.primary)
}
@Composable private fun Panel(content: @Composable ColumnScope.()->Unit) {
    Surface(modifier=full,shape=RoundedCornerShape(24.dp),color=MaterialTheme.colorScheme.surfaceContainer) {
        Column(Modifier.padding(18.dp),verticalArrangement=Arrangement.spacedBy(10.dp),content=content)
    }
}
@Composable private fun Home(f: Finder, ble: (() -> Unit)->Unit) {
    var remove by remember { mutableStateOf<Tag?>(null) }
    Heading("我的物品")
    if (f.list.isEmpty()) {
        Radar(0,"添加第一张贴片",null)
        Detail("长按未绑定贴片的按键 2 秒，准备好包装内卡。连接后即可查看信号并让物品响铃。")
    } else f.list.forEach { tag ->
        Panel {
            Text(tag.name,style=MaterialTheme.typography.titleLarge,fontWeight=FontWeight.SemiBold)
            Detail(if (tag.pending) "绑定待确认 · 先尝试验证" else seen(tag))
            Detail("编号  " + tag.id)
            Row(verticalAlignment=Alignment.CenterVertically) {
                Button({ ble { f.search(tag) } },modifier=Modifier.weight(1f).heightIn(min=48.dp)) {
                    Text(if (tag.pending) "验证绑定" else "附近查找")
                }
                TextButton({ remove=tag }) { Text("移除") }
            }
        }
    }
    Info(f.text)
    if (f.list.size < 5) {
        Button({ f.text=""; f.page=Page.PAIR },modifier=wideButton) { Text("＋  添加贴片") }
    }
    OutlinedButton(f::demoStart,modifier=wideButton) { Text("体验模拟找物") }
    Detail("真机查找需要“附近设备”权限，仅在前台连接。最多保存 5 件物品。演示不访问蓝牙。")
    if (f.list.isNotEmpty()) Detail("换机前保留内卡。长按贴片约 8 秒清除旧绑定，再在新手机添加。")
    remove?.let { t ->
        AlertDialog(onDismissRequest={ remove=null },title={ Text("移除“" + t.name + "”？") },
            text={ Text("将删除本机控制权限。贴片仍保留绑定。请确认内卡在手，重新添加前需长按贴片 8 秒重置。") },
            confirmButton={ TextButton({ f.remove(t); remove=null }) { Text("移除本机记录") } },
            dismissButton={ TextButton({ remove=null }) { Text("取消") } })
    }
}

@Composable private fun PairCard(f: Finder, ble: (() -> Unit)->Unit) {
    var name by remember { mutableStateOf("钱包") }
    var raw by remember { mutableStateOf("") }
    var camera by remember { mutableStateOf(false) }
    var manual by remember { mutableStateOf(false) }
    val ctx = LocalContext.current
    val permit = rememberLauncherForActivityResult(ActivityResultContracts.RequestPermission()) {
        camera = it
        if (!it) { manual=true; f.text="未允许相机，可以手动输入内卡内容。" }
    }
    Heading("添加贴片")
    Detail("1   扫描包装内卡。相机只在本页读码，图片不会保存或上传。")
    if (camera) {
        QrPreview(full.aspectRatio(1f).clip(RoundedCornerShape(24.dp)),
            { raw=it; camera=false; manual=false; f.text="" },
            { camera=false; manual=true; f.text="相机不可用，请手动输入。" })
        TextButton({ camera=false }) { Text("关闭相机") }
    } else {
        OutlinedButton({
            f.text = ""
            if (ctx.checkSelfPermission(Manifest.permission.CAMERA)==PackageManager.PERMISSION_GRANTED) camera=true
            else permit.launch(Manifest.permission.CAMERA)
        },modifier=wideButton) { Text(if (raw.isBlank()) "扫描配对卡" else "重新扫码") }
        TextButton({ manual = !manual }) { Text(if (manual) "收起输入框" else "手动输入配对卡") }
    }
    if (manual && !camera) OutlinedTextField(raw,{ raw=it.trim().take(96) },modifier=full,
        label={ Text("内卡完整内容") },singleLine=true,visualTransformation=PasswordVisualTransformation(),
        keyboardOptions=KeyboardOptions(keyboardType=KeyboardType.Password))
    val parsed = remember(raw) { Wire.parse(raw) }
    if (parsed != null) Info("已识别编号  " + parsed.id)
    else if (raw.isNotBlank()) Detail("格式应为 R02、8 位编号与 43 位配对内容，用英文冒号分隔。")
    OutlinedTextField(name,{ name=it.take(20) },modifier=full,label={ Text("物品名称") },singleLine=true)
    Detail("2   长按未绑定贴片 2 秒，在 60 秒内开始添加。允许“附近设备”以验证贴片。")
    Info(f.text)
    Button({ camera=false; ble { f.pair(name,raw) } },enabled=parsed!=null && name.isNotBlank() && !camera,
        modifier=wideButton) { Text("验证并添加") }
    Detail("请妥善保留内卡，换机和重置时需要它。")
}

@Composable private fun Radar(level: Int, label: String, detail: String?) {
    val c=MaterialTheme.colorScheme
    Surface(modifier=full,shape=RoundedCornerShape(30.dp),color=c.primaryContainer) {
        Column(modifier=Modifier.padding(18.dp),horizontalAlignment=Alignment.CenterHorizontally,
            verticalArrangement=Arrangement.spacedBy(5.dp)) {
            Canvas(modifier=Modifier.size(138.dp)) {
                val r = size.minDimension/2
                val center = Offset(r,r)
                for (i in 1..3) drawCircle(c.onPrimaryContainer.copy(alpha=if (level>=i) .6f else .1f),
                    r*(.17f + .25f*i),center,style=Stroke(if(level>=i) 3.dp.toPx() else 1.5.dp.toPx()))
                drawRoundRect(c.primary,Offset(.61f*r,.75f*r),Size(.78f*r,.50f*r),CornerRadius(.12f*r))
                drawCircle(c.onPrimary,.065f*r,Offset(.8f*r,r))
                drawLine(c.onPrimary,Offset(1.03f*r,r),Offset(1.2f*r,r),3.dp.toPx(),StrokeCap.Round)
            }
            Text(label,style=MaterialTheme.typography.headlineSmall,fontWeight=FontWeight.Bold)
            if (detail!=null) Text(detail,style=MaterialTheme.typography.bodyMedium)
        }
    }
}

@Composable private fun Search(f: Finder, ble: (() -> Unit)->Unit) {
    Heading(f.selected.name)
    val signal = listOf("正在获取信号","信号弱","信号中等","信号强")[f.level]
    val label = when {
        f.busy -> "寻找贴片"
        !f.online -> "未连接"
        f.seconds > 0 -> (if (f.demo) "模拟响铃  " else "响铃  ") + f.seconds + " 秒"
        else -> signal
    }
    Radar(f.level,label,f.rssi?.let { if (f.seconds>0) "$signal   ·   $it dBm" else "蓝牙信号   $it dBm" } ?: if (f.demo) "设备模拟" else seen(f.selected))
    if (f.busy || f.waiting) LinearProgressIndicator(modifier=full)
    Info(f.text)
    if (f.selected.pending && !f.demo && !f.busy && !f.online)
        Detail("若绑定时失去连接，请先回首页验证待确认记录。卡片有误时仅移除待确认记录再试。")
    if (f.online) {
        Detail("缓慢走动，留意信号变化。遮挡和摆放角度会影响强度。")
        Button(f::control,modifier=wideButton,enabled=!f.waiting && (f.power!=3 || f.seconds>0)) {
            Text(when {
                f.waiting -> "等待贴片确认"
                f.seconds>0 -> "停止响铃"
                f.power==3 -> "低电保护"
                f.demo -> "模拟响铃 10 秒"
                else -> "让贴片响铃 10 秒"
            })
        }
        if (f.seconds>0) Detail("短按贴片也能停响。即使手机断开，贴片仍会按本地计时停止。")
        Panel {
            Text(listOf("电量待标定","电量正常","电量偏低","电量过低，已限制响铃")[f.power] +
                (if (f.mv>0) "   ·   " + f.mv + " mV" else ""))
            if (!f.demo) {
                Detail(seen(f.selected))
                Row(verticalAlignment=Alignment.CenterVertically) {
                    Text("双击贴片找手机",Modifier.weight(1f))
                    Switch(checked=f.reverse,onCheckedChange={ f.reverse=it },
                        modifier=Modifier.semantics { contentDescription="双击贴片找手机" })
                }
                Detail("仅在此连接期间有效，使用手机系统通知音，遵循静音设置。一次查找最长 60 秒。")
                Info(f.note)
            }
        }
    }
    if (f.demo) {
        Detail("模拟模式不播放声音，不写入真实记录。")
        if (f.online) {
            Row(full,horizontalArrangement=Arrangement.spacedBy(8.dp)) {
                listOf("弱","中","强").forEachIndexed { n,v ->
                    OutlinedButton({ f.demoSignal(n+1) },Modifier.weight(1f).heightIn(min=48.dp)) { Text(v) }
                }
            }
            if (f.seconds>0) OutlinedButton({f.demoStop("已模拟短按停响")},wideButton){Text("模拟短按贴片")}
            else OutlinedButton({
                if(f.power==3) f.demoStart() else { f.power=3; f.mv=0; f.text="模拟低电保护" }
            },wideButton){ Text(if(f.power==3) "恢复电量" else "模拟低电") }
            TextButton(f::demoLost,wideButton){Text("模拟断开连接")}
        } else Button(f::demoStart,wideButton){Text("重新演示")}
    } else if (!f.online && !f.busy && f.list.any { it.id==f.selected.id }) {
        Button({ ble { f.search(f.selected) } },wideButton){Text("重新查找")}
    }
    TextButton(f::home,wideButton) { Text(if (f.demo) "结束演示" else "退出查找") }
}
