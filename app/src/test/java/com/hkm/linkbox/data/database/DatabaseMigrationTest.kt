package com.hkm.linkbox.data.database

import androidx.room.Room
import androidx.sqlite.db.SupportSQLiteDatabase
import androidx.sqlite.db.SupportSQLiteOpenHelper
import androidx.sqlite.db.framework.FrameworkSQLiteOpenHelperFactory
import com.google.common.truth.Truth.assertThat
import kotlinx.coroutines.flow.first
import kotlinx.coroutines.test.runTest
import org.junit.After
import org.junit.Test
import org.junit.runner.RunWith
import org.robolectric.RobolectricTestRunner
import org.robolectric.RuntimeEnvironment
import org.robolectric.annotation.Config

@RunWith(RobolectricTestRunner::class)
@Config(sdk = [35])
class DatabaseMigrationTest {
    private val context = RuntimeEnvironment.getApplication()
    private val databaseName = "linkbox-migration-test.db"

    @After
    fun cleanUp() {
        context.deleteDatabase(databaseName)
    }

    @Test
    fun migrationFromOneToTwoPreservesLinksAndBuildsSearchAndTags() = runTest {
        createVersionOneDatabase()

        val database = Room.databaseBuilder(context, LinkBoxDatabase::class.java, databaseName)
            .addMigrations(MIGRATION_1_2)
            .allowMainThreadQueries()
            .build()

        val migrated = database.linkDao().getLinkById(1)
        assertThat(migrated?.title).isEqualTo("Compose guide")
        assertThat(migrated?.canonicalUrl).isEqualTo("https://example.com/guide")
        assertThat(migrated?.isArchived).isFalse()
        assertThat(database.tagDao().getTagNamesForLink(1))
            .containsExactly("Compose", "Kotlin")
        assertThat(database.linkDao().searchLinks("recomposition*").first())
            .comparingElementsUsing(LINK_TITLE_CORRESPONDENCE)
            .containsExactly("Compose guide")

        database.close()
    }

    private fun createVersionOneDatabase() {
        val callback = object : SupportSQLiteOpenHelper.Callback(1) {
            override fun onCreate(db: SupportSQLiteDatabase) {
                db.execSQL(
                    """CREATE TABLE IF NOT EXISTS `links` (`id` INTEGER PRIMARY KEY AUTOINCREMENT NOT NULL, `title` TEXT NOT NULL, `description` TEXT NOT NULL, `url` TEXT NOT NULL, `category` TEXT NOT NULL, `tags` TEXT NOT NULL, `isFavorite` INTEGER NOT NULL, `isPinned` INTEGER NOT NULL, `createdAt` INTEGER NOT NULL, `updatedAt` INTEGER NOT NULL, `openCount` INTEGER NOT NULL, `lastOpenedAt` INTEGER, `colorLabel` TEXT NOT NULL, `iconUrl` TEXT NOT NULL, `faviconUrl` TEXT NOT NULL, `thumbnailUrl` TEXT NOT NULL, `notes` TEXT NOT NULL)""",
                )
                db.execSQL(
                    """CREATE TABLE IF NOT EXISTS `categories` (`id` INTEGER PRIMARY KEY AUTOINCREMENT NOT NULL, `name` TEXT NOT NULL, `isDefault` INTEGER NOT NULL, `createdAt` INTEGER NOT NULL)""",
                )
                db.execSQL(
                    """CREATE TABLE IF NOT EXISTS `tags` (`id` INTEGER PRIMARY KEY AUTOINCREMENT NOT NULL, `name` TEXT NOT NULL, `createdAt` INTEGER NOT NULL)""",
                )
                db.execSQL(
                    """INSERT INTO links (`id`,`title`,`description`,`url`,`category`,`tags`,`isFavorite`,`isPinned`,`createdAt`,`updatedAt`,`openCount`,`lastOpenedAt`,`colorLabel`,`iconUrl`,`faviconUrl`,`thumbnailUrl`,`notes`) VALUES (1,'Compose guide','recomposition reference','https://example.com/guide/','Study','Kotlin, Compose',1,0,100,100,0,NULL,'Default','','','','')""",
                )
                db.execSQL(
                    """INSERT INTO categories (`name`,`isDefault`,`createdAt`) VALUES ('Study',1,100)""",
                )
            }

            override fun onUpgrade(db: SupportSQLiteDatabase, oldVersion: Int, newVersion: Int) = Unit
        }
        FrameworkSQLiteOpenHelperFactory().create(
            SupportSQLiteOpenHelper.Configuration.builder(context)
                .name(databaseName)
                .callback(callback)
                .build(),
        ).use { helper -> helper.writableDatabase }
    }

    private companion object {
        val LINK_TITLE_CORRESPONDENCE = com.google.common.truth.Correspondence.from(
            { actual: com.hkm.linkbox.data.entity.LinkWithTags?, expected: String? ->
                actual?.title == expected
            },
            "has title",
        )
    }
}
