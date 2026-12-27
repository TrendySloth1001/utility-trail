package com.utilitytrail.app.core.data

import androidx.datastore.preferences.core.PreferenceDataStoreFactory
import com.google.common.truth.Truth.assertThat
import kotlinx.coroutines.flow.first
import kotlinx.coroutines.test.TestScope
import kotlinx.coroutines.test.runTest
import org.junit.Rule
import org.junit.Test
import org.junit.rules.TemporaryFolder
import java.io.File

class DataStoreClipsRepositoryTest {
    @get:Rule
    val temporaryFolder = TemporaryFolder()

    private fun TestScope.createRepository() =
        DataStoreClipsRepository(
            PreferenceDataStoreFactory.create(scope = backgroundScope) {
                File(temporaryFolder.root, "clips.preferences_pb")
            },
        )

    @Test
    fun `keeps newest first without duplicates`() =
        runTest {
            val repository = createRepository()

            listOf("one", "two, with \"quotes\"", "one").forEach { repository.add(it) }

            assertThat(repository.clips.first()).containsExactly("one", "two, with \"quotes\"").inOrder()
        }

    @Test
    fun `drops the oldest past the limit and ignores blanks`() =
        runTest {
            val repository = createRepository()

            repeat(DataStoreClipsRepository.MAX_CLIPS + 1) { repository.add("clip $it") }
            repository.add("  ")

            val clips = repository.clips.first()
            assertThat(clips).hasSize(DataStoreClipsRepository.MAX_CLIPS)
            assertThat(clips).doesNotContain("clip 0")
        }

    @Test
    fun `removes a clip`() =
        runTest {
            val repository = createRepository()

            repository.add("one")
            repository.remove("one")

            assertThat(repository.clips.first()).isEmpty()
        }
}
