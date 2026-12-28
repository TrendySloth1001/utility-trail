package com.utilitytrail.app.feature.sidebar.key

import android.os.Build
import android.security.keystore.KeyGenParameterSpec
import android.security.keystore.KeyProperties
import io.github.muntashirakon.adb.AbsAdbConnectionManager
import java.io.IOException
import java.io.InputStream
import java.security.KeyPairGenerator
import java.security.KeyStore
import java.security.PrivateKey
import java.security.cert.Certificate
import java.util.concurrent.TimeUnit
import javax.security.auth.x500.X500Principal

/**
 * Talks to this phone's own wireless debugging, never to another device. The key that proves the pairing is kept by
 * Android and can't leave the phone.
 */
internal class PhoneAdb : AbsAdbConnectionManager() {
    private val keys = KeyStore.getInstance(KEY_STORE).apply { load(null) }

    init {
        if (!keys.containsAlias(ALIAS)) createKey()
        setApi(Build.VERSION.SDK_INT)
        setTimeout(TIMEOUT_SECONDS, TimeUnit.SECONDS)
        setThrowOnUnauthorised(true)
    }

    override fun getPrivateKey(): PrivateKey = keys.getKey(ALIAS, null) as PrivateKey

    override fun getCertificate(): Certificate = keys.getCertificate(ALIAS)

    /** Shown in the phone's list of paired devices. */
    override fun getDeviceName(): String = "Utility Trail"

    fun pairWith(
        port: Int,
        code: String,
    ): Boolean = pair(HOST, port, code)

    fun connectTo(port: Int): Boolean = connect(HOST, port)

    /** Waits until the command is done. It has to be silent, because the library misses the end after any output. */
    fun shell(arguments: List<String>) {
        openStream("shell:" + arguments.joinToString(" ") + " >/dev/null 2>&1").use { stream ->
            waitForEnd(stream.openInputStream(), stream::isClosed)
        }
    }

    private fun createKey() {
        val purposes = KeyProperties.PURPOSE_SIGN or KeyProperties.PURPOSE_DECRYPT
        val spec =
            KeyGenParameterSpec
                .Builder(ALIAS, purposes)
                .setKeySize(KEY_BITS)
                .setCertificateSubject(X500Principal("CN=Utility Trail"))
                .setDigests(
                    KeyProperties.DIGEST_NONE,
                    KeyProperties.DIGEST_SHA256,
                    KeyProperties.DIGEST_SHA384,
                    KeyProperties.DIGEST_SHA512,
                ).setSignaturePaddings(
                    KeyProperties.SIGNATURE_PADDING_RSA_PKCS1,
                    KeyProperties.SIGNATURE_PADDING_RSA_PSS,
                ).setEncryptionPaddings(KeyProperties.ENCRYPTION_PADDING_NONE)
                .build()
        KeyPairGenerator
            .getInstance(KeyProperties.KEY_ALGORITHM_RSA, KEY_STORE)
            .apply { initialize(spec) }
            .generateKeyPair()
    }

    companion object {
        private const val HOST = "127.0.0.1"
        private const val KEY_STORE = "AndroidKeyStore"
        private const val ALIAS = "own-wireless-debugging"
        private const val KEY_BITS = 2048
        private const val TIMEOUT_SECONDS = 8L

        fun deleteKey() = KeyStore.getInstance(KEY_STORE).apply { load(null) }.deleteEntry(ALIAS)
    }
}

/** The library reports the normal end of a command as an error, if it comes while waiting for output. */
internal fun waitForEnd(
    output: InputStream,
    isClosed: () -> Boolean,
) {
    val buffer = ByteArray(BUFFER_BYTES)
    try {
        var count: Int
        do {
            count = output.read(buffer)
        } while (count >= 0)
    } catch (error: IOException) {
        if (!isClosed()) throw error
    }
}

private const val BUFFER_BYTES = 1024
