package com.utilitytrail.app.core.update

import androidx.test.ext.junit.runners.AndroidJUnit4
import com.google.common.truth.Truth.assertThat
import com.utilitytrail.app.core.model.UpdateMode
import com.utilitytrail.app.testing.FakeSettingsRepository
import kotlinx.coroutines.ExperimentalCoroutinesApi
import kotlinx.coroutines.awaitCancellation
import kotlinx.coroutines.flow.first
import kotlinx.coroutines.test.TestScope
import kotlinx.coroutines.test.runCurrent
import kotlinx.coroutines.test.runTest
import org.junit.Test
import org.junit.runner.RunWith
import org.robolectric.RuntimeEnvironment
import java.io.File
import java.io.IOException
import java.security.MessageDigest

@OptIn(ExperimentalCoroutinesApi::class)
@RunWith(AndroidJUnit4::class)
class AppUpdaterTest {
    private val content = "the new version".toByteArray()
    private val release =
        Release("99.0.0", "", "", "", content.size.toLong(), content.sha256())
    private val source = FakeSource()
    private val installer = FakeInstaller()
    private val settings = FakeSettingsRepository()

    @Test
    fun `finds, verifies and installs a new version`() =
        runTest {
            val updater = updater()

            updater.check()
            runCurrent()
            assertThat(updater.state.value).isEqualTo(UpdateState.Available(release))
            assertThat(updater.newerVersion.first()).isEqualTo("99.0.0")

            updater.download(release)
            runCurrent()
            assertThat(updater.state.value).isEqualTo(UpdateState.Installing(release))
            assertThat(installer.installed).isEqualTo(content)
        }

    @Test
    fun `is up to date when the release is not newer`() =
        runTest {
            source.latest = release.copy(version = "0.1.0")
            val updater = updater()

            updater.check()
            runCurrent()

            assertThat(updater.state.value).isEqualTo(UpdateState.UpToDate)
            assertThat(updater.newerVersion.first()).isNull()
        }

    @Test
    fun `never installs a download that does not match`() =
        runTest {
            source.content = "something else".toByteArray()
            val updater = updater()

            updater.download(release)
            runCurrent()

            assertThat(updater.state.value).isEqualTo(UpdateState.Failed(UpdateProblem.Damaged, release))
            assertThat(installer.installed).isNull()
        }

    @Test
    fun `never installs another app`() =
        runTest {
            installer.isThisApp = false
            val updater = updater()

            updater.download(release)
            runCurrent()

            assertThat(updater.state.value).isEqualTo(UpdateState.Failed(UpdateProblem.Damaged, release))
            assertThat(installer.installed).isNull()
        }

    @Test
    fun `waits until installing is allowed`() =
        runTest {
            installer.isAllowed = false
            val updater = updater()

            updater.download(release)
            runCurrent()
            assertThat(updater.state.value).isEqualTo(UpdateState.Ready(release))

            installer.isAllowed = true
            updater.install()
            runCurrent()
            assertThat(updater.state.value).isEqualTo(UpdateState.Installing(release))
        }

    @Test
    fun `can be tried again after the user cancels`() =
        runTest {
            val updater = updater()
            updater.download(release)
            runCurrent()

            updater.onNotInstalled(canceled = true)

            assertThat(updater.state.value).isEqualTo(UpdateState.Ready(release))
        }

    @Test
    fun `cancels a download`() =
        runTest {
            source.hangs = true
            val updater = updater()
            updater.download(release)
            runCurrent()

            updater.cancelDownload()
            runCurrent()

            assertThat(updater.state.value).isEqualTo(UpdateState.Available(release))
        }

    @Test
    fun `goes online by itself only if turned on, and once a day`() =
        runTest {
            val updater = updater()
            val now = System.currentTimeMillis()
            updater.checkIfDue(now)
            runCurrent()
            assertThat(source.checks).isEqualTo(0)

            settings.setUpdateMode(UpdateMode.Daily)
            updater.checkIfDue(now)
            runCurrent()
            assertThat(source.checks).isEqualTo(1)

            updater().checkIfDue(now)
            runCurrent()
            assertThat(source.checks).isEqualTo(1)
        }

    @Test
    fun `never goes online if the user chose that`() =
        runTest {
            settings.setUpdateMode(UpdateMode.Offline)
            val updater = updater()

            updater.checkIfDue()
            updater.check()
            runCurrent()
            updater.download(release)
            runCurrent()

            assertThat(source.checks).isEqualTo(0)
            assertThat(source.downloads).isEqualTo(0)
            assertThat(updater.state.value).isEqualTo(UpdateState.Idle)
        }

    @Test
    fun `going offline stops a download`() =
        runTest {
            source.hangs = true
            val updater = updater()
            updater.download(release)
            runCurrent()

            updater.goOffline()
            runCurrent()

            assertThat(updater.state.value).isEqualTo(UpdateState.Idle)
        }

    @Test
    fun `only reports a failed check the user asked for`() =
        runTest {
            source.latest = null
            source.offline = true
            settings.setUpdateMode(UpdateMode.Daily)
            val updater = updater()

            updater.checkIfDue()
            runCurrent()
            assertThat(updater.state.value).isEqualTo(UpdateState.Idle)

            updater.check()
            runCurrent()
            assertThat(updater.state.value).isEqualTo(UpdateState.Failed(UpdateProblem.Offline))
        }

    private fun TestScope.updater() =
        AppUpdater(RuntimeEnvironment.getApplication(), backgroundScope, source, installer, settings)

    private inner class FakeSource : ReleaseSource {
        var latest: Release? = release
        var content = this@AppUpdaterTest.content
        var offline = false
        var hangs = false
        var checks = 0
        var downloads = 0

        override suspend fun latest(): Release? {
            checks++
            if (offline) throw IOException("offline")
            return latest
        }

        override suspend fun download(
            release: Release,
            into: File,
            onProgress: (bytes: Long) -> Unit,
        ) {
            downloads++
            if (hangs) awaitCancellation()
            into.writeBytes(content)
            onProgress(content.size.toLong())
        }
    }

    private class FakeInstaller : UpdateInstaller {
        override var isAllowed = true
        var isThisApp = true
        var installed: ByteArray? = null

        override fun isThisApp(apk: File) = isThisApp

        override fun install(apk: File) {
            installed = apk.readBytes()
        }
    }
}

private fun ByteArray.sha256() =
    MessageDigest.getInstance("SHA-256").digest(this).joinToString("") { "%02x".format(it) }
