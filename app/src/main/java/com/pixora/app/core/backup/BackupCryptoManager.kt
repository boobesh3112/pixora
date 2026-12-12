package com.pixora.app.core.backup

import java.io.EOFException
import java.io.InputStream
import java.io.OutputStream
import java.security.SecureRandom
import java.util.Arrays
import javax.crypto.AEADBadTagException
import javax.crypto.Cipher
import javax.crypto.SecretKeyFactory
import javax.crypto.spec.GCMParameterSpec
import javax.crypto.spec.PBEKeySpec
import javax.crypto.spec.SecretKeySpec

class InvalidBackupFormatException(message: String) : Exception(message)

/**
 * Authenticated AES-256-GCM cryptography helper for PIXORA's custom `.pxb` (`PXB1`) backup format.
 *
 * Binary format (`PXB1`):
 *  - Bytes  0..3  : ASCII Magic Header `"PXB1"` (4 bytes)
 *  - Bytes  4..19 : Per-backup random PBKDF2 salt (16 bytes)
 *  - Bytes 20..31 : Per-backup random GCM IV / nonce (12 bytes)
 *  - Bytes 32..N  : AES-256-GCM ciphertext + 128-bit authentication tag
 *
 * Security guarantees:
 *  - PBKDF2WithHmacSHA256 with 100,000 iterations and 256-bit derived key.
 *  - Never persists or logs passphrases or key material.
 *  - Explicitly wipes sensitive [CharArray] and [ByteArray] buffers via [Arrays.fill] inside `finally`.
 *  - Uses manual [Cipher.update] / [Cipher.doFinal] streaming so [AEADBadTagException] always
 *    propagates reliably on wrong password or tampered files across all Android API levels.
 */
object BackupCryptoManager {

    private val MAGIC_HEADER: ByteArray = byteArrayOf(
        'P'.code.toByte(),
        'X'.code.toByte(),
        'B'.code.toByte(),
        '1'.code.toByte(),
    )

    private const val SALT_LENGTH_BYTES = 16
    private const val IV_LENGTH_BYTES = 12
    private const val GCM_TAG_LENGTH_BITS = 128
    private const val PBKDF2_ITERATIONS = 100_000
    private const val AES_KEY_LENGTH_BITS = 256
    private const val KDF_ALGORITHM = "PBKDF2WithHmacSHA256"
    private const val CIPHER_TRANSFORMATION = "AES/GCM/NoPadding"
    private const val STREAM_BUFFER_SIZE = 8 * 1024

    /**
     * Validates the first 4 bytes of [inputStream] against ASCII `"PXB1"`.
     */
    fun hasValidMagicHeader(inputStream: InputStream): Boolean {
        val header = ByteArray(MAGIC_HEADER.size)
        val read = readFullyOrLess(inputStream, header)
        return read == MAGIC_HEADER.size && Arrays.equals(header, MAGIC_HEADER)
    }

    /**
     * Encrypts [plainInput] into the `.pxb` (`PXB1`) binary format written to [encryptedOutput].
     * Always wipes [password] and derived key material in `finally`.
     */
    fun encryptStream(
        plainInput: InputStream,
        encryptedOutput: OutputStream,
        password: CharArray,
    ) {
        val secureRandom = SecureRandom()
        val salt = ByteArray(SALT_LENGTH_BYTES).also { secureRandom.nextBytes(it) }
        val iv = ByteArray(IV_LENGTH_BYTES).also { secureRandom.nextBytes(it) }
        var derivedKeyBytes: ByteArray? = null
        val buffer = ByteArray(STREAM_BUFFER_SIZE)

        try {
            derivedKeyBytes = deriveAesKeyBytes(password, salt)
            val keySpec = SecretKeySpec(derivedKeyBytes, "AES")
            val cipher = Cipher.getInstance(CIPHER_TRANSFORMATION)
            cipher.init(Cipher.ENCRYPT_MODE, keySpec, GCMParameterSpec(GCM_TAG_LENGTH_BITS, iv))

            // 1. Write PXB1 header + salt + IV
            encryptedOutput.write(MAGIC_HEADER)
            encryptedOutput.write(salt)
            encryptedOutput.write(iv)

            // 2. Stream plaintext through AES-256-GCM
            while (true) {
                val bytesRead = plainInput.read(buffer)
                if (bytesRead == -1) break
                val encryptedChunk = cipher.update(buffer, 0, bytesRead)
                if (encryptedChunk != null && encryptedChunk.isNotEmpty()) {
                    encryptedOutput.write(encryptedChunk)
                }
            }

            // 3. Finalize ciphertext + 128-bit GCM auth tag
            val finalBlock = cipher.doFinal()
            if (finalBlock != null && finalBlock.isNotEmpty()) {
                encryptedOutput.write(finalBlock)
            }
            encryptedOutput.flush()
        } finally {
            Arrays.fill(password, '\u0000')
            Arrays.fill(buffer, 0.toByte())
            derivedKeyBytes?.let { Arrays.fill(it, 0.toByte()) }
        }
    }

    /**
     * Authenticates and decrypts a `.pxb` (`PXB1`) stream from [encryptedInput] into [plainOutput].
     *
     * Throws:
     *  - [InvalidBackupFormatException] if `"PXB1"` header or salt/IV header is invalid/truncated.
     *  - [AEADBadTagException] if the passphrase is wrong or the file has been modified/corrupted.
     *
     * Always wipes [password] and derived key material in `finally`.
     */
    @Throws(InvalidBackupFormatException::class, AEADBadTagException::class)
    fun decryptStream(
        encryptedInput: InputStream,
        plainOutput: OutputStream,
        password: CharArray,
    ) {
        val header = ByteArray(MAGIC_HEADER.size)
        val salt = ByteArray(SALT_LENGTH_BYTES)
        val iv = ByteArray(IV_LENGTH_BYTES)
        var derivedKeyBytes: ByteArray? = null
        val buffer = ByteArray(STREAM_BUFFER_SIZE)

        try {
            if (readFullyOrLess(encryptedInput, header) != MAGIC_HEADER.size ||
                !Arrays.equals(header, MAGIC_HEADER)
            ) {
                throw InvalidBackupFormatException("Invalid PIXORA backup header")
            }

            if (readFullyOrLess(encryptedInput, salt) != SALT_LENGTH_BYTES ||
                readFullyOrLess(encryptedInput, iv) != IV_LENGTH_BYTES
            ) {
                throw InvalidBackupFormatException("Truncated PIXORA backup header")
            }

            derivedKeyBytes = deriveAesKeyBytes(password, salt)
            val keySpec = SecretKeySpec(derivedKeyBytes, "AES")
            val cipher = Cipher.getInstance(CIPHER_TRANSFORMATION)
            cipher.init(Cipher.DECRYPT_MODE, keySpec, GCMParameterSpec(GCM_TAG_LENGTH_BITS, iv))

            var totalCipherBytes = 0L
            while (true) {
                val bytesRead = encryptedInput.read(buffer)
                if (bytesRead == -1) break
                totalCipherBytes += bytesRead
                val decryptedChunk = cipher.update(buffer, 0, bytesRead)
                if (decryptedChunk != null && decryptedChunk.isNotEmpty()) {
                    plainOutput.write(decryptedChunk)
                }
            }

            if (totalCipherBytes < (GCM_TAG_LENGTH_BITS / 8)) {
                throw EOFException("Backup payload is truncated")
            }

            // Verifies the 128-bit GCM authentication tag; throws AEADBadTagException on mismatch
            val finalPlain = cipher.doFinal()
            if (finalPlain != null && finalPlain.isNotEmpty()) {
                plainOutput.write(finalPlain)
            }
            plainOutput.flush()
        } finally {
            Arrays.fill(password, '\u0000')
            Arrays.fill(buffer, 0.toByte())
            derivedKeyBytes?.let { Arrays.fill(it, 0.toByte()) }
        }
    }

    private fun deriveAesKeyBytes(password: CharArray, salt: ByteArray): ByteArray {
        val keySpec = PBEKeySpec(password, salt, PBKDF2_ITERATIONS, AES_KEY_LENGTH_BITS)
        return try {
            val factory = SecretKeyFactory.getInstance(KDF_ALGORITHM)
            factory.generateSecret(keySpec).encoded
        } finally {
            keySpec.clearPassword()
        }
    }

    private fun readFullyOrLess(input: InputStream, target: ByteArray): Int {
        var offset = 0
        while (offset < target.size) {
            val count = input.read(target, offset, target.size - offset)
            if (count == -1) break
            offset += count
        }
        return offset
    }
}
