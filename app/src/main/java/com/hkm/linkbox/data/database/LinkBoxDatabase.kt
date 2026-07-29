package com.hkm.linkbox.data.database

import android.content.Context
import androidx.room.Database
import androidx.room.Room
import androidx.room.RoomDatabase
import androidx.room.migration.Migration
import androidx.sqlite.db.SupportSQLiteDatabase
import com.hkm.linkbox.data.dao.CategoryDao
import com.hkm.linkbox.data.dao.LinkDao
import com.hkm.linkbox.data.dao.TagDao
import com.hkm.linkbox.data.entity.CategoryEntity
import com.hkm.linkbox.data.entity.LinkEntity
import com.hkm.linkbox.data.entity.LinkFtsEntity
import com.hkm.linkbox.data.entity.LinkTagCrossRef
import com.hkm.linkbox.data.entity.TagEntity
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.launch

@Database(
    entities = [
        LinkEntity::class,
        LinkFtsEntity::class,
        LinkTagCrossRef::class,
        CategoryEntity::class,
        TagEntity::class,
    ],
    version = 2,
    exportSchema = true
)
abstract class LinkBoxDatabase : RoomDatabase() {
    abstract fun linkDao(): LinkDao
    abstract fun categoryDao(): CategoryDao
    abstract fun tagDao(): TagDao

    companion object {
        @Volatile
        private var INSTANCE: LinkBoxDatabase? = null

        fun getDatabase(context: Context): LinkBoxDatabase {
            return INSTANCE ?: synchronized(this) {
                val instance = Room.databaseBuilder(
                    context.applicationContext,
                    LinkBoxDatabase::class.java,
                    "linkbox_database"
                )
                    .addMigrations(MIGRATION_1_2)
                    .addCallback(DatabaseCallback())
                    .build()
                INSTANCE = instance
                instance
            }
        }
    }

    private class DatabaseCallback : Callback() {
        override fun onCreate(db: SupportSQLiteDatabase) {
            super.onCreate(db)
            INSTANCE?.let { database ->
                CoroutineScope(Dispatchers.IO).launch {
                    populateDefaultCategories(database.categoryDao())
                }
            }
        }

        private suspend fun populateDefaultCategories(categoryDao: CategoryDao) {
            val defaultCategories = listOf(
                CategoryEntity(name = "Work", isDefault = true),
                CategoryEntity(name = "Study", isDefault = true),
                CategoryEntity(name = "AI", isDefault = true),
                CategoryEntity(name = "Development", isDefault = true),
                CategoryEntity(name = "Social", isDefault = true),
                CategoryEntity(name = "Entertainment", isDefault = true),
                CategoryEntity(name = "Finance", isDefault = true),
                CategoryEntity(name = "Shopping", isDefault = true),
                CategoryEntity(name = "Other", isDefault = true)
            )
            defaultCategories.forEach { categoryDao.insertCategory(it) }
        }
    }
}

val MIGRATION_1_2 = object : Migration(1, 2) {
    override fun migrate(db: SupportSQLiteDatabase) {
        db.execSQL("ALTER TABLE `links` ADD COLUMN `canonicalUrl` TEXT NOT NULL DEFAULT ''")
        db.execSQL("ALTER TABLE `links` ADD COLUMN `isArchived` INTEGER NOT NULL DEFAULT 0")

        db.query("SELECT `id`, `url` FROM `links`").use { cursor ->
            val idIndex = cursor.getColumnIndexOrThrow("id")
            val urlIndex = cursor.getColumnIndexOrThrow("url")
            while (cursor.moveToNext()) {
                val id = cursor.getLong(idIndex)
                val url = cursor.getString(urlIndex)
                val canonicalUrl = when (
                    val normalized = com.hkm.linkbox.domain.url.UrlNormalizer.normalize(url)
                ) {
                    is com.hkm.linkbox.domain.url.UrlValidation.Valid -> normalized.canonicalUrl
                    is com.hkm.linkbox.domain.url.UrlValidation.Invalid -> url.trim().trimEnd('/')
                }
                db.execSQL(
                    "UPDATE `links` SET `canonicalUrl` = ? WHERE `id` = ?",
                    arrayOf<Any?>(canonicalUrl, id),
                )
            }
        }

        db.execSQL("CREATE INDEX IF NOT EXISTS `index_links_canonicalUrl` ON `links` (`canonicalUrl`)")
        db.execSQL("CREATE INDEX IF NOT EXISTS `index_links_isArchived` ON `links` (`isArchived`)")
        db.execSQL("CREATE INDEX IF NOT EXISTS `index_links_isFavorite` ON `links` (`isFavorite`)")
        db.execSQL("CREATE INDEX IF NOT EXISTS `index_links_isPinned` ON `links` (`isPinned`)")
        db.execSQL("CREATE INDEX IF NOT EXISTS `index_links_updatedAt` ON `links` (`updatedAt`)")

        db.execSQL("ALTER TABLE `categories` ADD COLUMN `normalizedName` TEXT NOT NULL DEFAULT ''")
        db.execSQL("ALTER TABLE `categories` ADD COLUMN `color` INTEGER NOT NULL DEFAULT 0")
        db.execSQL("ALTER TABLE `categories` ADD COLUMN `sortOrder` INTEGER NOT NULL DEFAULT 0")
        db.execSQL("UPDATE `categories` SET `normalizedName` = lower(trim(`name`))")
        db.execSQL("CREATE INDEX IF NOT EXISTS `index_categories_normalizedName` ON `categories` (`normalizedName`)")

        db.execSQL("ALTER TABLE `tags` ADD COLUMN `normalizedName` TEXT NOT NULL DEFAULT ''")
        db.execSQL("UPDATE `tags` SET `normalizedName` = lower(trim(`name`))")
        db.execSQL("CREATE INDEX IF NOT EXISTS `index_tags_normalizedName` ON `tags` (`normalizedName`)")

        db.execSQL(
            """CREATE TABLE IF NOT EXISTS `link_tag_cross_ref` (`linkId` INTEGER NOT NULL, `tagId` INTEGER NOT NULL, PRIMARY KEY(`linkId`, `tagId`), FOREIGN KEY(`linkId`) REFERENCES `links`(`id`) ON UPDATE NO ACTION ON DELETE CASCADE , FOREIGN KEY(`tagId`) REFERENCES `tags`(`id`) ON UPDATE NO ACTION ON DELETE CASCADE )""",
        )
        db.execSQL("CREATE INDEX IF NOT EXISTS `index_link_tag_cross_ref_tagId` ON `link_tag_cross_ref` (`tagId`)")
        migrateLegacyTags(db)

        db.execSQL(
            """CREATE VIRTUAL TABLE IF NOT EXISTS `links_fts` USING FTS4(`title` TEXT NOT NULL, `description` TEXT NOT NULL, `url` TEXT NOT NULL, `notes` TEXT NOT NULL, content=`links`)""",
        )
        db.execSQL("""CREATE TRIGGER IF NOT EXISTS room_fts_content_sync_links_fts_BEFORE_UPDATE BEFORE UPDATE ON `links` BEGIN DELETE FROM `links_fts` WHERE `docid`=OLD.`rowid`; END""")
        db.execSQL("""CREATE TRIGGER IF NOT EXISTS room_fts_content_sync_links_fts_BEFORE_DELETE BEFORE DELETE ON `links` BEGIN DELETE FROM `links_fts` WHERE `docid`=OLD.`rowid`; END""")
        db.execSQL("""CREATE TRIGGER IF NOT EXISTS room_fts_content_sync_links_fts_AFTER_UPDATE AFTER UPDATE ON `links` BEGIN INSERT INTO `links_fts`(`docid`, `title`, `description`, `url`, `notes`) VALUES (NEW.`rowid`, NEW.`title`, NEW.`description`, NEW.`url`, NEW.`notes`); END""")
        db.execSQL("""CREATE TRIGGER IF NOT EXISTS room_fts_content_sync_links_fts_AFTER_INSERT AFTER INSERT ON `links` BEGIN INSERT INTO `links_fts`(`docid`, `title`, `description`, `url`, `notes`) VALUES (NEW.`rowid`, NEW.`title`, NEW.`description`, NEW.`url`, NEW.`notes`); END""")
        db.execSQL("INSERT INTO `links_fts`(`links_fts`) VALUES ('rebuild')")
    }

    private fun migrateLegacyTags(db: SupportSQLiteDatabase) {
        db.query("SELECT `id`, `tags` FROM `links` WHERE trim(`tags`) != ''").use { cursor ->
            val idIndex = cursor.getColumnIndexOrThrow("id")
            val tagsIndex = cursor.getColumnIndexOrThrow("tags")
            while (cursor.moveToNext()) {
                val linkId = cursor.getLong(idIndex)
                cursor.getString(tagsIndex)
                    .split(',')
                    .map(String::trim)
                    .filter(String::isNotEmpty)
                    .distinctBy { it.lowercase() }
                    .forEach { tagName ->
                        val normalizedName = tagName.lowercase()
                        db.execSQL(
                            """INSERT INTO `tags` (`name`, `normalizedName`, `createdAt`) SELECT ?, ?, ? WHERE NOT EXISTS (SELECT 1 FROM `tags` WHERE `normalizedName` = ?)""",
                            arrayOf<Any?>(
                                tagName,
                                normalizedName,
                                System.currentTimeMillis(),
                                normalizedName,
                            ),
                        )
                        db.query(
                            "SELECT `id` FROM `tags` WHERE `normalizedName` = ? ORDER BY `id` LIMIT 1",
                            arrayOf(normalizedName),
                        ).use { tagCursor ->
                            if (tagCursor.moveToFirst()) {
                                db.execSQL(
                                    "INSERT OR IGNORE INTO `link_tag_cross_ref` (`linkId`, `tagId`) VALUES (?, ?)",
                                    arrayOf(linkId, tagCursor.getLong(0)),
                                )
                            }
                        }
                    }
            }
        }
    }
}
