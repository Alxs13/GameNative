package app.gamenative.security
import android.content.Context
import app.gamenative.utils.UpdateChecker
import app.gamenative.utils.UpdateInstaller
import kotlinx.coroutines.runBlocking
import org.junit.Assert.*
import org.junit.Test
import org.junit.runner.RunWith
import org.robolectric.RobolectricTestRunner
import org.robolectric.RuntimeEnvironment

@RunWith(RobolectricTestRunner::class)
class NexusUpdateIsolationTest {
    @Test fun upstreamCheckerReturnsNoUpdate() = runBlocking {
        val context: Context = RuntimeEnvironment.getApplication()
        assertNull(UpdateChecker.checkForUpdate(context))
    }
    @Test fun upstreamInstallerDoesNotStartDownload() = runBlocking {
        val context: Context = RuntimeEnvironment.getApplication()
        assertFalse(UpdateInstaller.downloadAndInstall(context,"https://example.invalid/app.apk","beta") {
            fail("Unexpected download progress")
        })
    }
}
