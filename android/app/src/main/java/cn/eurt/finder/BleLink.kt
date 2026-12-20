@file:Suppress("DEPRECATION", "MissingPermission")

package cn.eurt.finder

import android.annotation.SuppressLint
import android.bluetooth.*
import android.bluetooth.le.*
import android.content.Context
import android.os.Build
import android.os.Handler
import android.os.Looper
import android.os.ParcelUuid
import java.security.SecureRandom
import java.util.UUID
import javax.crypto.SecretKey

/** One foreground search. A closed link never processes a late scanner/GATT callback. */
@SuppressLint("MissingPermission")
class BleLink(
    private val ctx: Context, private val store: TagStore, private val tag: Tag,
    private var card: Wire.Card?, private val info: (String)->Unit,
    private val reply: (Wire.Reply)->Unit, private val strength: (Int)->Unit,
    private val ended: (String)->Unit
) {
    private enum class Step { NEW, SCAN, CONNECT, DISCOVER, NONCE, WRITE, REPLY, IDLE, RSSI, CLOSED }
    private var step = Step.NEW
    private val h = Handler(Looper.getMainLooper())
    private var scanner: BluetoothLeScanner? = null
    private var gatt: BluetoothGatt? = null
    private var owner: SecretKey? = null
    private val rng = SecureRandom()
    private var nonce = byteArrayOf()
    private var packet = byteArrayOf()
    private var op = 0
    private var queued = 0
    private var verified = false
    private val expire = Runnable { fail("本次查找已到 60 秒。需要时可再次查找。") }
    private val deadline = Runnable {
        fail(when(step) {
            Step.SCAN -> if (card != null) "未发现配对广播。核对内卡并长按 2 秒再试。"
                         else "10 秒内未发现。回到上次使用物品的地方重试。"
            Step.CONNECT -> "连接超时，请靠近贴片。"
            else -> "贴片未回复，状态未确认。请重新查找。"
        })
    }
    private val poll = Runnable { guard { readSignal() } }
    private fun waitFor(s: Step, ms: Long = 4500L) {
        h.removeCallbacks(deadline)
        step = s
        h.postDelayed(deadline,ms)
    }
    private fun guard(action: ()->Unit) {
        if (step == Step.CLOSED) return
        try { action() }
        catch (_: SecurityException) { fail("需要附近设备权限，请在应用设置中允许。") }
        catch (_: Exception) { fail("本机密钥或蓝牙操作失败，请检查绑定状态后重试。") }
    }
    private fun post(g: BluetoothGatt, action: ()->Unit) {
        h.post { if (g === gatt) guard(action) }
    }
    fun start() = guard {
        check(step == Step.NEW)
        val adapter = ctx.getSystemService(BluetoothManager::class.java)?.adapter
        if (adapter == null || !adapter.isEnabled) {
            fail("蓝牙不可用，请先在系统设置中打开蓝牙。")
            return@guard
        }
        if (card == null) {
            owner = store.key(tag.id)
            if (owner == null) { fail("缺少本机绑定记录。请在贴片旁重置后重新添加。"); return@guard }
        }
        val le = adapter.bluetoothLeScanner
        if (le == null) { fail("无法使用蓝牙扫描。"); return@guard }
        scanner = le
        info("正在扫描 · 最多 10 秒")
        waitFor(Step.SCAN,10000)
        val prefix = if (card != null) 0x10 else 0x11
        val wanted = ScanFilter.Builder().setServiceData(ParcelUuid(Wire.service),byteArrayOf(prefix.toByte())).build()
        val settings = ScanSettings.Builder().setScanMode(ScanSettings.SCAN_MODE_LOW_LATENCY).build()
        le.startScan(listOf(wanted),settings,scan)
    }
    private val scan = object: ScanCallback() {
        override fun onScanFailed(errorCode: Int) {
            h.post { if (step == Step.SCAN) fail("扫描失败（$errorCode），稍后再试。") }
        }
        override fun onScanResult(callbackType: Int, r: ScanResult) {
            h.post { guard {
                if (step != Step.SCAN || !r.isConnectable) return@guard
                val bytes = r.scanRecord?.getServiceData(ParcelUuid(Wire.service))
                if (!Wire.matches(bytes,tag.id,owner)) return@guard
                scanner?.stopScan(this)
                scanner = null
                info("发现候选贴片，正在验证")
                waitFor(Step.CONNECT,12000)
                gatt = r.device.connectGatt(ctx,false,callback,BluetoothDevice.TRANSPORT_LE)
                if (gatt == null) fail("无法建立连接，请重试。")
            } }
        }
    }
    private fun attr(g: BluetoothGatt, uuid: UUID) = g.getService(Wire.service)?.getCharacteristic(uuid)

    private val callback = object : BluetoothGattCallback() {
        override fun onConnectionStateChange(g: BluetoothGatt, status: Int, newState: Int) = post(g) {
            if (status != BluetoothGatt.GATT_SUCCESS || newState == BluetoothProfile.STATE_DISCONNECTED) {
                fail("连接已断开，状态未确认。若仍响铃，可短按贴片停止。")
            } else if (step == Step.CONNECT && newState == BluetoothProfile.STATE_CONNECTED) {
                waitFor(Step.DISCOVER)
                if (!g.discoverServices()) fail("无法发现服务。")
            }
        }
        override fun onServicesDiscovered(g: BluetoothGatt, status: Int) = post(g) {
            if (step != Step.DISCOVER) return@post
            fun has(id: UUID, property: Int) = ((attr(g,id)?.properties ?: 0) and property) != 0
            if (status != 0 || !has(Wire.challenge, BluetoothGattCharacteristic.PROPERTY_READ) ||
                !has(Wire.command, BluetoothGattCharacteristic.PROPERTY_WRITE) ||
                !has(Wire.response, BluetoothGattCharacteristic.PROPERTY_READ)) {
                fail("贴片协议不匹配，请核对固件版本。"); return@post
            }
            begin(if (card == null) Wire.STATUS else Wire.BIND)
        }
        override fun onCharacteristicRead(g: BluetoothGatt, c: BluetoothGattCharacteristic, status: Int) {
            if (Build.VERSION.SDK_INT < 33) read(g,c.uuid,c.value?.copyOf() ?: byteArrayOf(),status)
        }
        override fun onCharacteristicRead(g: BluetoothGatt, c: BluetoothGattCharacteristic, value: ByteArray, status: Int) =
            read(g,c.uuid,value.copyOf(),status)
        override fun onCharacteristicWrite(g: BluetoothGatt, c: BluetoothGattCharacteristic, status: Int) = post(g) {
            if (step != Step.WRITE || c.uuid != Wire.command) return@post
            if (status != 0) { fail("指令被拒绝，请检查配对卡与绑定。"); return@post }
            waitFor(Step.REPLY)
            if (!g.readCharacteristic(checkNotNull(attr(g,Wire.response)))) fail("读回确认失败。")
        }
        override fun onReadRemoteRssi(g: BluetoothGatt, rssi: Int, status: Int) = post(g) {
            if (step != Step.RSSI) return@post
            if (status == 0) strength(rssi)
            takeNext()
        }
    }

    private fun read(g: BluetoothGatt, uuid: UUID, value: ByteArray, status: Int) = post(g) {
        if (status != 0) { fail("读取失败，请确认按键状态及固件。"); return@post }
        if (step == Step.NONCE && uuid == Wire.challenge) {
            if (value.size != 16) { fail("贴片随机数格式错误。"); return@post }
            nonce = value
            val fresh = ByteArray(8).also { rng.nextBytes(it) }
            val root = card
            packet = Wire.request(root?.key ?: checkNotNull(owner),tag.id,nonce,op,fresh)
            if (op == Wire.BIND) {
                val next = Wire.derive(checkNotNull(root),nonce,packet)
                // Retain a provisional key if power or the radio fails after the tag commits.
                store.prepare(tag,next)
                owner = checkNotNull(store.key(tag.id))
                card = null
            }
            val c = checkNotNull(attr(g,Wire.command))
            val mode = BluetoothGattCharacteristic.WRITE_TYPE_DEFAULT
            waitFor(Step.WRITE)
            val started = if (Build.VERSION.SDK_INT >= 33) {
                g.writeCharacteristic(c,packet,mode) == BluetoothStatusCodes.SUCCESS
            } else {
                c.writeType = mode
                c.value = packet
                g.writeCharacteristic(c)
            }
            if (!started) fail("未能写入指令，请重试。")
        } else if (step == Step.REPLY && uuid == Wire.response) {
            val result = Wire.verify(checkNotNull(owner),tag.id,nonce,packet,value)
            if (result == null) { fail("贴片确认无效，未更新最后发现时间。"); return@post }
            if (op == Wire.BIND && result.result != 0) { fail("绑定未完成，请核对配对卡。"); return@post }
            h.removeCallbacks(deadline)
            if (!verified) h.postDelayed(expire,60000L)
            verified = true
            store.seen(tag.id)
            reply(result)
            if (queued != 0) takeNext()
            else {
                step = Step.IDLE
                h.postDelayed(poll,if (result.seconds > 0) 700L else 1250L)
            }
        }
    }

    private fun readSignal() {
        if (step != Step.IDLE) return
        waitFor(Step.RSSI)
        if (gatt?.readRemoteRssi() != true) takeNext()
    }
    private fun takeNext() {
        val action = queued
        queued = 0
        begin(if (action == 0) Wire.STATUS else action)
    }
    private fun begin(action: Int) {
        val g = checkNotNull(gatt)
        op = action
        waitFor(Step.NONCE)
        if (!g.readCharacteristic(checkNotNull(attr(g,Wire.challenge)))) fail("无法读取贴片状态。")
    }
    fun send(action: Int) = guard {
        if (!verified || action !in Wire.RING..Wire.STOP) return@guard
        h.removeCallbacks(poll)
        if (step == Step.IDLE) begin(action) else queued = action
    }
    private fun fail(message: String) {
        if (step == Step.CLOSED) return
        close()
        ended(message)
    }
    fun close() {
        step = Step.CLOSED
        h.removeCallbacksAndMessages(null)
        runCatching { scanner?.stopScan(scan) }
        scanner = null
        val old = gatt
        gatt = null
        runCatching { old?.disconnect() }
        runCatching { old?.close() }
        card = null
        owner = null
    }
}
