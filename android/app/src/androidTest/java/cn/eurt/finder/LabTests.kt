package cn.eurt.finder

import android.app.Activity
import android.app.Instrumentation
import android.content.Intent
import android.graphics.Bitmap
import android.graphics.Canvas
import android.os.Bundle
import android.os.SystemClock
import java.io.File
import com.google.zxing.BarcodeFormat
import com.google.zxing.qrcode.QRCodeWriter

/** Runs only in the companion test APK. Use a dedicated blank emulator. */
class LabTests : Instrumentation() {
    override fun onCreate(arguments: Bundle?) { super.onCreate(arguments); start() }
    override fun onStart() {
        try {
            val launch=Intent(targetContext,MainActivity::class.java).addFlags(Intent.FLAG_ACTIVITY_NEW_TASK)
            val a=startActivitySync(launch) as MainActivity
            fun ui(block: ()->Unit) {
                var ex: Throwable? = null
                runOnMainSync { try { block() } catch (t: Throwable) { ex=t } }
                ex?.let { throw it }
            }
            fun render(name: String) {
                waitForIdleSync()
                SystemClock.sleep(700)
                ui {
                    val v=a.window.decorView
                    check(v.width > 0 && v.height > 0)
                    val image=Bitmap.createBitmap(v.width,v.height,Bitmap.Config.ARGB_8888)
                    v.draw(Canvas(image))
                    File(targetContext.getExternalFilesDir(null),name+".png").outputStream().use {
                        check(image.compress(Bitmap.CompressFormat.PNG,100,it))
                    }
                    image.recycle()
                }
            }
            val sample = "R02:10203040:" + java.util.Base64.getUrlEncoder().withoutPadding()
                .encodeToString(ByteArray(32){(it+1).toByte()})
            val qr=QRCodeWriter().encode(sample,BarcodeFormat.QR_CODE,512,512)
            val px=IntArray(512*512) { if (qr[it%512,it/512]) 0xff000000.toInt() else 0xffffffff.toInt() }
            val decoded=decode(Bitmap.createBitmap(px,512,512,Bitmap.Config.ARGB_8888))
            check(decoded==sample && Wire.parse(decoded)?.id=="10203040")
            ui { check(a.f.page==Page.HOME && a.f.list.isEmpty()) }
            render("home")
            ui { a.f.page=Page.PAIR }
            render("add")
            ui {
                a.f.pair("测试","invalid")
                check(a.f.page==Page.PAIR && a.f.list.isEmpty())
                a.f.home()
                val vault=TagStore(targetContext)
                val tag=Tag("AABBCCDD","测试")
                val secret=Wire.key(ByteArray(32){it.toByte()})
                vault.prepare(tag,secret)
                try {
                    val actual=checkNotNull(vault.key(tag.id))
                    check(actual.encoded==null)
                    val challenge=ByteArray(16){it.toByte()}
                    val phone=ByteArray(8){(it+10).toByte()}
                    check(Wire.request(actual,tag.id,challenge,2,phone).contentEquals(
                        Wire.request(secret,tag.id,challenge,2,phone)))
                    check(vault.tags().single().pending)
                    vault.seen(tag.id)
                    check(!vault.tags().single().pending)
                } finally { vault.forget(tag.id) }
                a.f.demoStart()
                check(a.f.online && a.f.demo && a.f.level==2)
                a.f.demoSignal(3)
            }
            render("near")
            ui { a.f.control(); check(a.f.seconds==10) }
            render("ring")
            ui {
                a.f.control()
                check(a.f.seconds==0)
                a.f.power=3
                a.f.control()
                check(a.f.seconds==0)
                a.f.demoStart()
                a.f.control()
                a.f.demoLost()
                check(!a.f.online && a.f.seconds>0)
            }
            SystemClock.sleep(10500)
            ui {
                check(!a.f.online && a.f.seconds==0)
                a.f.home()
                check(a.f.list.isEmpty())
                a.finish()
            }
            finish(Activity.RESULT_OK,Bundle().apply {
                putString("result","PASS: launch, add, QR bitmap decode, invalid card, keystore HMAC, pending/seen/remove, signal, start/stop, low battery, offline 10s, no demo records")
            })
        } catch (t: Throwable) {
            finish(Activity.RESULT_CANCELED,Bundle().apply { putString("failure", t.stackTraceToString().take(1200)) })
        }
    }
}
