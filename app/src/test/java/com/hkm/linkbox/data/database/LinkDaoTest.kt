package com.hkm.linkbox.data.database

import androidx.room.Room
import com.google.common.truth.Truth.assertThat
import com.hkm.linkbox.data.entity.LinkEntity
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
class LinkDaoTest {
    private lateinit var database: LinkBoxDatabase

    @Before
    fun setUp() {
        database = Room.inMemoryDatabaseBuilder(
            RuntimeEnvironment.getApplication(),
            LinkBoxDatabase::class.java,
        ).allowMainThreadQueries().build()
    }

    @After
    fun tearDown() {
        database.close()
    }

    @Test
    fun canonicalUrlCanBeUsedForDuplicateDetection() = runTest {
        val dao = database.linkDao()
        dao.insertLink(link(title = "Example", canonicalUrl = "https://example.com"))

        val result = dao.getLinkByCanonicalUrl("https://example.com")

        assertThat(result?.title).isEqualTo("Example")
    }

    @Test
    fun archivedLinksAreHiddenFromTheActiveLibrary() = runTest {
        val dao = database.linkDao()
        val activeId = dao.insertLink(link(title = "Active", canonicalUrl = "https://active.test"))
        val archivedId = dao.insertLink(link(title = "Archived", canonicalUrl = "https://archived.test"))
        dao.updateArchived(archivedId, true)

        val active = dao.getAllLinks().first()
        val archived = dao.getArchivedLinks().first()

        assertThat(active.map { it.id }).containsExactly(activeId)
        assertThat(archived.map { it.id }).containsExactly(archivedId)
    }

    @Test
    fun searchUsesThePersistedIndexAndStillExcludesArchive() = runTest {
        val dao = database.linkDao()
        dao.insertLink(
            link(
                title = "Compose performance guide",
                canonicalUrl = "https://developer.android.com/compose",
                description = "Stable keys and recomposition",
            ),
        )
        val archivedId = dao.insertLink(
            link(
                title = "Compose archived",
                canonicalUrl = "https://example.com/old-compose",
            ),
        )
        dao.updateArchived(archivedId, true)

        val results = dao.searchLinks("compose*").first()

        assertThat(results.map { it.title }).containsExactly("Compose performance guide")
    }

    @Test
    fun statisticsCountOnlyTheActiveLibrary() = runTest {
        val dao = database.linkDao()
        dao.insertLink(
            link(title = "Active", canonicalUrl = "https://active.test").copy(
                category = "Work",
                isFavorite = true,
                isPinned = true,
            ),
        )
        val archivedId = dao.insertLink(
            link(title = "Archived", canonicalUrl = "https://archived.test").copy(
                category = "Hidden",
                isFavorite = true,
                isPinned = true,
            ),
        )
        dao.updateArchived(archivedId, true)

        assertThat(dao.getTotalLinkCount().first()).isEqualTo(1)
        assertThat(dao.getFavoriteCount().first()).isEqualTo(1)
        assertThat(dao.getPinnedCount().first()).isEqualTo(1)
        assertThat(dao.getCategoryCount().first()).isEqualTo(1)
    }

    private fun link(
        title: String,
        canonicalUrl: String,
        description: String = "",
    ) = LinkEntity(
        title = title,
        description = description,
        url = canonicalUrl,
        canonicalUrl = canonicalUrl,
    )
}
