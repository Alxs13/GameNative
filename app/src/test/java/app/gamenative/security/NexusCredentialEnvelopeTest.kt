package app.gamenative.security
import javax.crypto.spec.SecretKeySpec
import org.junit.Assert.*
import org.junit.Test

class NexusCredentialEnvelopeTest {
    private val key=SecretKeySpec(ByteArray(32){it.toByte()},"AES")
    @Test fun authenticatesPayloadAndProvider() {
        val data="test-only credential".toByteArray()
        val a=NexusCredentialEnvelope.seal(key,"amazon",data)
        val b=NexusCredentialEnvelope.seal(key,"amazon",data)
        assertFalse(a.contentEquals(b))
        assertTrue(NexusCredentialEnvelope.encrypted(a))
        assertArrayEquals(data,NexusCredentialEnvelope.open(key,"amazon",a))
        assertTrue(runCatching { NexusCredentialEnvelope.open(key,"epic",a) }.isFailure)
        a[a.lastIndex]=(a.last().toInt() xor 1).toByte()
        assertTrue(runCatching { NexusCredentialEnvelope.open(key,"amazon",a) }.isFailure)
    }
    @Test fun rejectsInvalidAndOversizedRecords() {
        assertFalse(NexusCredentialEnvelope.encrypted("{}".toByteArray()))
        assertTrue(runCatching { NexusCredentialEnvelope.open(key,"amazon",byteArrayOf(1)) }.isFailure)
        assertTrue(runCatching { NexusCredentialEnvelope.seal(key,"amazon",ByteArray(NexusCredentialEnvelope.MAX_BYTES+1)) }.isFailure)
    }
}
