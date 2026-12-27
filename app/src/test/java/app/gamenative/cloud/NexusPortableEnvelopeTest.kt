package app.gamenative.cloud
import org.junit.Assert.*
import org.junit.Test

class NexusPortableEnvelopeTest {
    @Test fun roundTripAndRandomizedEncryption() {
        val pass="test-only-long-passphrase".toCharArray()
        val data="test-only file".toByteArray()
        val a=NexusPortableEnvelope.encrypt(data,pass)
        val b=NexusPortableEnvelope.encrypt(data,pass)
        assertFalse(a.contentEquals(b))
        assertArrayEquals(data,NexusPortableEnvelope.decrypt(a,pass))
    }
    @Test fun tamperingAndWrongPasswordFailClosed() {
        val pass="test-only-long-passphrase".toCharArray()
        val a=NexusPortableEnvelope.encrypt(byteArrayOf(1,2,3),pass)
        assertTrue(runCatching { NexusPortableEnvelope.decrypt(a,"different-long-passphrase".toCharArray()) }.isFailure)
        a[a.lastIndex]=(a.last().toInt() xor 1).toByte()
        assertTrue(runCatching { NexusPortableEnvelope.decrypt(a,pass) }.isFailure)
        assertTrue(runCatching { NexusPortableEnvelope.decrypt(byteArrayOf(1),pass) }.isFailure)
        assertTrue(runCatching { NexusPortableEnvelope.encrypt(byteArrayOf(1),"short".toCharArray()) }.isFailure)
    }
}
