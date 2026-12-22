package id.jejakgempa.core.data.local

import android.content.Context
import android.security.keystore.KeyGenParameterSpec
import android.security.keystore.KeyPermanentlyInvalidatedException
import android.security.keystore.KeyProperties
import android.util.AtomicFile
import java.io.File
import java.security.KeyStore
import java.security.SecureRandom
import javax.crypto.AEADBadTagException
import javax.crypto.Cipher
import javax.crypto.KeyGenerator
import javax.crypto.SecretKey
import javax.crypto.spec.GCMParameterSpec

internal class LostVaultKey : Exception()

/** One random SQLCipher passphrase per installation. Only the wrapped bytes leave memory. */
internal class DatabaseKey(context: Context) {
    private val file = AtomicFile(File(context.noBackupFilesDir, "vault.key"))

    fun discard() {
        val store = KeyStore.getInstance(PROVIDER).apply { load(null) }
        if (store.containsAlias(ALIAS)) store.deleteEntry(ALIAS)
        file.delete()
        check(!file.baseFile.exists())
    }

    fun load(databaseExists: Boolean): ByteArray = try {
        unwrapOrCreate(databaseExists)
    } catch (_: KeyPermanentlyInvalidatedException) {
        throw LostVaultKey()
    } catch (_: AEADBadTagException) {
        throw LostVaultKey()
    }

    private fun unwrapOrCreate(databaseExists: Boolean): ByteArray {
        val store = KeyStore.getInstance(PROVIDER).apply { load(null) }
        val key = store.getKey(ALIAS, null) as? SecretKey
        val cipher = Cipher.getInstance("AES/GCM/NoPadding")
        if (file.baseFile.exists()) {
            val wrapped = file.readFully()
            if (key == null || wrapped.size != IV_LENGTH + KEY_LENGTH + TAG_BITS / 8) throw LostVaultKey()
            cipher.init(Cipher.DECRYPT_MODE, key, GCMParameterSpec(TAG_BITS, wrapped, 0, IV_LENGTH))
            return cipher.doFinal(wrapped, IV_LENGTH, wrapped.size - IV_LENGTH)
        }
        if (databaseExists) throw LostVaultKey()
        val passphrase = ByteArray(KEY_LENGTH).also(SecureRandom()::nextBytes)
        cipher.init(Cipher.ENCRYPT_MODE, key ?: createWrappingKey())
        val iv = cipher.iv
        check(iv.size == IV_LENGTH)
        val wrapped = iv + cipher.doFinal(passphrase)
        val stream = file.startWrite()
        try {
            stream.write(wrapped)
            file.finishWrite(stream)
        } catch (error: Exception) {
            file.failWrite(stream)
            passphrase.fill(0)
            throw error
        }
        return passphrase
    }

    private fun createWrappingKey(): SecretKey {
        val generator = KeyGenerator.getInstance(KeyProperties.KEY_ALGORITHM_AES, PROVIDER)
        val purposes = KeyProperties.PURPOSE_ENCRYPT or KeyProperties.PURPOSE_DECRYPT
        generator.init(
            KeyGenParameterSpec.Builder(ALIAS, purposes)
                .setBlockModes(KeyProperties.BLOCK_MODE_GCM)
                .setEncryptionPaddings(KeyProperties.ENCRYPTION_PADDING_NONE)
                .setKeySize(256)
                .build()
        )
        return generator.generateKey()
    }

    private companion object {
        const val PROVIDER = "AndroidKeyStore"
        const val ALIAS = "id.jejakgempa.vault.v1"
        const val IV_LENGTH = 12
        const val KEY_LENGTH = 32
        const val TAG_BITS = 128
    }
}
