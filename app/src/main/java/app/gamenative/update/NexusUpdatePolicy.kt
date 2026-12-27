package app.gamenative.update

data class NexusPackageIdentity(val packageName: String, val version: Long, val signers: Set<String>)
enum class NexusUpdateStatus { WRONG_PACKAGE, UNKNOWN_SIGNER, SIGNER_MISMATCH, DOWNGRADE, SAME_VERSION, NEWER_VERSION }

object NexusUpdatePolicy {
    private val digest = Regex("[a-f0-9]{64}")
    fun compare(installed: NexusPackageIdentity, candidate: NexusPackageIdentity): NexusUpdateStatus = when {
        candidate.packageName != installed.packageName -> NexusUpdateStatus.WRONG_PACKAGE
        installed.signers.isEmpty() || candidate.signers.isEmpty() ||
            (installed.signers + candidate.signers).any { !digest.matches(it) } -> NexusUpdateStatus.UNKNOWN_SIGNER
        installed.signers != candidate.signers -> NexusUpdateStatus.SIGNER_MISMATCH
        candidate.version < installed.version -> NexusUpdateStatus.DOWNGRADE
        candidate.version == installed.version -> NexusUpdateStatus.SAME_VERSION
        else -> NexusUpdateStatus.NEWER_VERSION
    }
}
