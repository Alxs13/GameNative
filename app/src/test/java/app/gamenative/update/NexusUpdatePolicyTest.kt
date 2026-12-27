package app.gamenative.update
import org.junit.Assert.assertEquals
import org.junit.Test
class NexusUpdatePolicyTest {
    private val current = NexusPackageIdentity("app.gamenative",30,setOf("a".repeat(64)))
    @Test fun rejectsMismatchedPackageAndCertificate() {
        assertEquals(NexusUpdateStatus.WRONG_PACKAGE,NexusUpdatePolicy.compare(current,current.copy(packageName="other")))
        assertEquals(NexusUpdateStatus.SIGNER_MISMATCH,NexusUpdatePolicy.compare(current,current.copy(signers=setOf("b".repeat(64)))))
        assertEquals(NexusUpdateStatus.UNKNOWN_SIGNER,NexusUpdatePolicy.compare(current,current.copy(signers=emptySet())))
    }
    @Test fun versionComparisonDoesNotClaimSameVersionIsNew() {
        assertEquals(NexusUpdateStatus.DOWNGRADE,NexusUpdatePolicy.compare(current,current.copy(version=29)))
        assertEquals(NexusUpdateStatus.SAME_VERSION,NexusUpdatePolicy.compare(current,current))
        assertEquals(NexusUpdateStatus.NEWER_VERSION,NexusUpdatePolicy.compare(current,current.copy(version=31)))
    }
}
