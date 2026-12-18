package network.cardinal.client

import android.content.Context
import android.security.keystore.KeyGenParameterSpec
import android.security.keystore.KeyProperties
import java.io.File
import java.security.KeyStore
import java.security.SecureRandom
import javax.crypto.Cipher
import javax.crypto.KeyGenerator
import javax.crypto.SecretKey
import javax.crypto.spec.GCMParameterSpec

/**
 * The device's one key for its secrets at rest (D147,
 * `crypto.md#secrets-at-rest`), kept by the Android Keystore and given to
 * the service on its standard input (`CARDINAL2_SECRETS=stdin`).
 *
 * The Keystore never lets a key's bytes out, and the service needs the 32
 * bytes themselves. So the key is 32 random bytes, kept in the app's files
 * only wrapped (AES-GCM) under a Keystore key made for that alone, which
 * never leaves the phone's secure hardware where it has some. A copy of
 * the app's files (a backup) holds nothing that opens them. Lost or
 * refused, the wrapping key gives nothing, and the service is started
 * without one: it keeps its secrets as files and says so (`status`'
 * `secrets`), or, where they were kept under this key, does not start and
 * says why, which the window shows.
 */
object DeviceKey {
    private const val STORE = "AndroidKeyStore"

    /** The Keystore key that wraps it: the app's own. */
    private const val ALIAS = "cardinal2-secrets"

    /** The wrapped key, in the app's files: a 12-byte nonce, then the sealed 32 bytes. */
    private const val FILE = "secrets-key"

    /** What the service is given on standard input: 64 hex digits and a newline. Null where the Keystore cannot. */
    fun line(context: Context): String? = try {
        hex(key(context)) + "\n"
    } catch (e: java.security.GeneralSecurityException) {
        android.util.Log.w("Cardinal", "secrets key: ${e.message}")
        null
    } catch (e: java.io.IOException) {
        android.util.Log.w("Cardinal", "secrets key: ${e.message}")
        null
    }

    /** The key, unwrapped; made once, the first time. */
    private fun key(context: Context): ByteArray {
        val file = File(context.filesDir, FILE)
        val wrapping = wrapping()
        if (file.exists()) return unwrap(wrapping, file.readBytes())
        val key = ByteArray(32).also { SecureRandom().nextBytes(it) }
        val made = File(context.filesDir, "$FILE.new")
        made.writeBytes(wrap(wrapping, key))
        // Whole or not at all: a key written half is never read.
        if (!made.renameTo(file)) throw java.io.IOException("the secrets key could not be kept")
        return key
    }

    private fun wrapping(): SecretKey {
        val store = KeyStore.getInstance(STORE).apply { load(null) }
        (store.getKey(ALIAS, null) as? SecretKey)?.let { return it }
        val gen = KeyGenerator.getInstance(KeyProperties.KEY_ALGORITHM_AES, STORE)
        gen.init(
            KeyGenParameterSpec.Builder(ALIAS, KeyProperties.PURPOSE_ENCRYPT or KeyProperties.PURPOSE_DECRYPT)
                .setBlockModes(KeyProperties.BLOCK_MODE_GCM)
                .setEncryptionPaddings(KeyProperties.ENCRYPTION_PADDING_NONE)
                .setKeySize(256)
                .build(),
        )
        return gen.generateKey()
    }

    private fun wrap(k: SecretKey, plain: ByteArray): ByteArray {
        val c = Cipher.getInstance("AES/GCM/NoPadding")
        c.init(Cipher.ENCRYPT_MODE, k)
        val iv = c.iv
        require(iv.size == 12)
        return iv + c.doFinal(plain)
    }

    private fun unwrap(k: SecretKey, sealed: ByteArray): ByteArray {
        if (sealed.size != 12 + 32 + 16) throw java.io.IOException("the secrets key is damaged")
        val c = Cipher.getInstance("AES/GCM/NoPadding")
        c.init(Cipher.DECRYPT_MODE, k, GCMParameterSpec(128, sealed, 0, 12))
        return c.doFinal(sealed, 12, sealed.size - 12)
    }

    private fun hex(b: ByteArray) = b.joinToString("") { "%02x".format(it) }
}
