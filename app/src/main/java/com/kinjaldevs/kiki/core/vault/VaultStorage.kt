package com.kinjaldevs.kiki.core.vault

import android.content.ContentResolver
import android.content.Context
import android.net.Uri
import android.provider.OpenableColumns
import android.security.keystore.KeyGenParameterSpec
import android.security.keystore.KeyProperties
import java.io.DataInputStream
import java.io.DataOutputStream
import java.io.File
import java.io.FileInputStream
import java.io.FileOutputStream
import java.io.InputStream
import java.io.OutputStream
import java.security.KeyStore
import java.util.UUID
import javax.crypto.Cipher
import javax.crypto.CipherInputStream
import javax.crypto.CipherOutputStream
import javax.crypto.KeyGenerator
import javax.crypto.SecretKey
import javax.crypto.spec.GCMParameterSpec

/**
 * App-private encrypted media storage. The original shared-media URI is never
 * exposed from this class; every stored item is encrypted with AES-256-GCM.
 */
class VaultStorage(context: Context) {
    private val resolver: ContentResolver = context.contentResolver
    private val directory = File(context.filesDir, "private_vault").apply { mkdirs() }

    data class Entry(
        val id: String,
        val displayName: String,
        val mimeType: String,
        val sizeBytes: Long
    )

    fun import(uri: Uri): Entry {
        val displayName = queryDisplayName(uri) ?: "Private media"
        val mimeType = resolver.getType(uri) ?: "application/octet-stream"
        val id = UUID.randomUUID().toString()
        val destination = File(directory, "$id.kiki")
        val cipher = Cipher.getInstance(TRANSFORMATION).apply {
            init(Cipher.ENCRYPT_MODE, getOrCreateKey())
        }

        try {
            var plainSize = 0L
            resolver.openInputStream(uri)?.use { input ->
                FileOutputStream(destination).use { raw ->
                    raw.write(MAGIC)
                    raw.write(cipher.iv.size)
                    raw.write(cipher.iv)
                    CipherOutputStream(raw, cipher).use { encrypted ->
                        DataOutputStream(encrypted).use { data ->
                            data.writeUTF(displayName)
                            data.writeUTF(mimeType)
                            plainSize = input.copyTo(data, DEFAULT_BUFFER_SIZE)
                        }
                    }
                }
            } ?: error("Unable to open the selected media.")
            return Entry(id, displayName, mimeType, plainSize)
        } catch (error: Exception) {
            destination.delete()
            throw error
        }
    }

    fun list(): List<Entry> = directory.listFiles { file -> file.extension == "kiki" }
        .orEmpty()
        .mapNotNull { file ->
            runCatching { readEntry(file) }.getOrNull()
        }
        .sortedBy { it.displayName.lowercase() }

    fun read(id: String): Pair<Entry, ByteArray> {
        val file = fileFor(id)
        FileInputStream(file).use { raw ->
            val cipher = decryptCipher(raw)
            CipherInputStream(raw, cipher).use { decrypted ->
                val data = DataInputStream(decrypted)
                val name = data.readUTF()
                val mime = data.readUTF()
                val bytes = data.readBytes()
                return Entry(id, name, mime, bytes.size.toLong()) to bytes
            }
        }
    }

    fun export(id: String, destination: Uri) {
        resolver.openOutputStream(destination, "w")?.use { output ->
            copyDecryptedContent(id, output)
            output.flush()
        } ?: error("Unable to create the export destination.")
    }

    private fun copyDecryptedContent(id: String, output: OutputStream) {
        FileInputStream(fileFor(id)).use { raw ->
            val cipher = decryptCipher(raw)
            CipherInputStream(raw, cipher).use { decrypted ->
                val data = DataInputStream(decrypted)
                data.readUTF()
                data.readUTF()
                data.copyTo(output, DEFAULT_BUFFER_SIZE)
            }
        }
    }

    fun delete(id: String): Boolean = fileFor(id).delete()

    private fun readEntry(file: File): Entry {
        FileInputStream(file).use { raw ->
            val cipher = decryptCipher(raw)
            CipherInputStream(raw, cipher).use { decrypted ->
                val data = DataInputStream(decrypted)
                val name = data.readUTF()
                val mime = data.readUTF()
                var size = 0L
                val buffer = ByteArray(DEFAULT_BUFFER_SIZE)
                while (true) {
                    val count = data.read(buffer)
                    if (count < 0) break
                    size += count
                }
                buffer.fill(0)
                return Entry(file.nameWithoutExtension, name, mime, size)
            }
        }
    }

    private fun decryptCipher(input: InputStream): Cipher {
        val header = ByteArray(MAGIC.size)
        if (input.read(header) != MAGIC.size || !header.contentEquals(MAGIC)) {
            error("This vault item has an invalid header.")
        }
        val ivLength = input.read()
        if (ivLength !in 12..16) error("This vault item has an invalid encryption nonce.")
        val iv = ByteArray(ivLength)
        DataInputStream(input).readFully(iv)
        return Cipher.getInstance(TRANSFORMATION).apply {
            init(Cipher.DECRYPT_MODE, getOrCreateKey(), GCMParameterSpec(128, iv))
        }
    }

    private fun getOrCreateKey(): SecretKey {
        val keyStore = KeyStore.getInstance(ANDROID_KEY_STORE).apply { load(null) }
        (keyStore.getKey(KEY_ALIAS, null) as? SecretKey)?.let { return it }

        val generator = KeyGenerator.getInstance(KeyProperties.KEY_ALGORITHM_AES, ANDROID_KEY_STORE)
        generator.init(
            KeyGenParameterSpec.Builder(
                KEY_ALIAS,
                KeyProperties.PURPOSE_ENCRYPT or KeyProperties.PURPOSE_DECRYPT
            )
                .setBlockModes(KeyProperties.BLOCK_MODE_GCM)
                .setEncryptionPaddings(KeyProperties.ENCRYPTION_PADDING_NONE)
                .setKeySize(256)
                .setRandomizedEncryptionRequired(true)
                .build()
        )
        return generator.generateKey()
    }

    private fun queryDisplayName(uri: Uri): String? =
        resolver.query(uri, arrayOf(OpenableColumns.DISPLAY_NAME), null, null, null)?.use { cursor ->
            if (cursor.moveToFirst()) {
                val index = cursor.getColumnIndex(OpenableColumns.DISPLAY_NAME)
                if (index >= 0) cursor.getString(index) else null
            } else null
        }

    private fun fileFor(id: String): File {
        require(id.matches(Regex("[a-f0-9-]{36}"))) { "Invalid vault item identifier." }
        return File(directory, "$id.kiki").also {
            require(it.isFile && it.parentFile == directory) { "Vault item not found." }
        }
    }

    private companion object {
        const val ANDROID_KEY_STORE = "AndroidKeyStore"
        const val KEY_ALIAS = "kiki.gallery.vault.media.v1"
        const val TRANSFORMATION = "AES/GCM/NoPadding"
        val MAGIC = byteArrayOf(0x4B, 0x49, 0x4B, 0x49, 0x01)
    }
}
