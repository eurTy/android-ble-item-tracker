package cn.eurt.finder

import android.content.Context
import android.security.keystore.KeyProperties
import android.security.keystore.KeyProtection
import java.security.KeyStore
import javax.crypto.SecretKey

data class Tag(val id: String, val name: String, val seen: Long = 0L) {
    val pending get() = seen == 0L
}

/** Store only the derived owner key in the Android keystore. No factory card is saved. */
class TagStore(ctx: Context) {
    private val prefs = ctx.getSharedPreferences("r02_local", Context.MODE_PRIVATE)
    private val ks = KeyStore.getInstance("AndroidKeyStore").apply { load(null) }
    private fun alias(id: String) = "r02_owner_" + id
    fun tags() = prefs.all.keys.filter { it.startsWith("name_") }.sorted().map {
        val id = it.removePrefix("name_")
        Tag(id, prefs.getString(it,"物品") ?: "物品", prefs.getLong("seen_" + id,0L))
    }
    fun key(id: String) = ks.getKey(alias(id),null) as? SecretKey
    fun prepare(tag: Tag, k: SecretKey) {
        require(tags().none { it.id == tag.id } && tags().size < 5)
        val spec = KeyProtection.Builder(KeyProperties.PURPOSE_SIGN)
            .setDigests(KeyProperties.DIGEST_SHA256).build()
        ks.setEntry(alias(tag.id), KeyStore.SecretKeyEntry(k),spec)
        check(prefs.edit().putString("name_" + tag.id,tag.name).commit())
    }
    fun seen(id: String) {
        if (prefs.contains("name_" + id)) prefs.edit().putLong("seen_" + id,System.currentTimeMillis()).apply()
    }
    fun forget(id: String) {
        ks.deleteEntry(alias(id))
        check(prefs.edit().remove("name_" + id).remove("seen_" + id).commit())
    }
}
