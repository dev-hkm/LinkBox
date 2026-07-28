package com.hkm.linkbox.data.database

import android.content.Context
import androidx.room.Database
import androidx.room.Room
import androidx.room.RoomDatabase
import androidx.sqlite.db.SupportSQLiteDatabase
import com.hkm.linkbox.data.dao.CategoryDao
import com.hkm.linkbox.data.dao.LinkDao
import com.hkm.linkbox.data.dao.TagDao
import com.hkm.linkbox.data.entity.CategoryEntity
import com.hkm.linkbox.data.entity.LinkEntity
import com.hkm.linkbox.data.entity.TagEntity
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.launch

@Database(
    entities = [LinkEntity::class, CategoryEntity::class, TagEntity::class],
    version = 1,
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