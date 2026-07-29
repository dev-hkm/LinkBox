package com.hkm.linkbox.data.repository

import androidx.room.Room
import com.google.common.truth.Truth.assertThat
import com.hkm.linkbox.data.database.LinkBoxDatabase
import com.hkm.linkbox.data.model.Link
import com.hkm.linkbox.domain.url.UrlNormalizer
import kotlinx.coroutines.flow.first
import kotlinx.coroutines.test.runTest
import org.junit.After
import org.junit.Before
import org.junit.Test
import org.junit.runner.RunWith
import org.robolectric.RobolectricTestRunner
import org.robolectric.RuntimeEnvironment
import org.robolectric.annotation.Config

@RunWith(RobolectricTestRunner::class)
@Config(sdk = [35])
class LinkRepositoryTest {
    private lateinit var database: LinkBoxDatabase
    private lateinit var repository: LinkRepository

    @Before
    fun setUp() {
        database = Room.inMemoryDatabaseBuilder(
            RuntimeEnvironment.getApplication(),
            LinkBoxDatabase::class.java,
        ).allowMainThreadQueries().build()
        repository = LinkRepository(database)
    }

    @After
    fun tearDown() {
        database.close()
    }

    @Test
    fun saveNormalizesUrlAndReturnsExistingDuplicate() = runTest {
        val created = repository.saveLink(
            Link(title = "First", url = "Example.com/article/"),
        )
        val duplicate = repository.saveLink(
            Link(title = "Second", url = "https://example.com/article#section"),
        )

        assertThat(created).isInstanceOf(SaveLinkResult.Created::class.java)
        assertThat(duplicate).isInstanceOf(SaveLinkResult.Duplicate::class.java)
        assertThat(repository.getAllLinks().first()).hasSize(1)
        assertThat(repository.getAllLinks().first().single().canonicalUrl)
            .isEqualTo("https://example.com/article")
    }

    @Test
    fun saveSynchronizesNormalizedTagsWithoutCommaCorruption() = runTest {
        val result = repository.saveLink(
            Link(
                title = "Design",
                url = "https://example.com/design",
                tags = listOf("UI,UX", " Android ", "android"),
            ),
        ) as SaveLinkResult.Created

        assertThat(database.tagDao().getTagNamesForLink(result.id))
            .containsExactly("Android", "UI,UX")
        assertThat(repository.getLinkById(result.id)?.tags)
            .containsExactly("Android", "UI,UX")
    }

    @Test
    fun archiveIsReversibleAndHiddenFromActiveLibrary() = runTest {
        val id = (repository.saveLink(
            Link(title = "Archive me", url = "https://example.com/archive"),
        ) as SaveLinkResult.Created).id

        val undo = repository.archiveLink(id)
        assertThat(repository.getAllLinks().first()).isEmpty()
        assertThat(repository.getArchivedLinks().first()).hasSize(1)

        repository.restoreArchivedLink(undo!!.id)
        assertThat(repository.getAllLinks().first()).hasSize(1)
    }

    @Test
    fun invalidReplacementLeavesExistingLibraryUntouched() = runTest {
        repository.saveLink(Link(title = "Keep", url = "https://example.com/keep"))

        val result = repository.replaceAllLinks(
            listOf(
                Link(title = "Valid", url = "https://example.com/new"),
                Link(title = "Unsafe", url = "javascript:alert(1)"),
            ),
        )

        assertThat(result).isEqualTo(ImportCommitResult.Rejected)
        assertThat(repository.getAllLinks().first().map { it.title }).containsExactly("Keep")
    }

    @Test
    fun oversizedReplacementFieldsCannotEraseTheExistingLibrary() = runTest {
        repository.saveLink(Link(title = "Keep", url = "https://example.com/keep"))

        val result = repository.replaceAllLinks(
            listOf(
                Link(
                    title = "Oversized",
                    url = "https://example.com/oversized",
                    category = "x".repeat(UrlNormalizer.MAX_CATEGORY_LENGTH + 1),
                ),
            ),
        )

        assertThat(result).isEqualTo(ImportCommitResult.Rejected)
        assertThat(repository.getAllLinks().first().map { it.title }).containsExactly("Keep")
    }
}
