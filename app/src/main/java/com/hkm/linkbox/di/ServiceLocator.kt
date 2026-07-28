package com.hkm.linkbox.di

import android.content.Context
import com.hkm.linkbox.data.database.LinkBoxDatabase
import com.hkm.linkbox.data.repository.LinkRepository
import com.hkm.linkbox.data.repository.PreferencesRepository

object ServiceLocator {
    @Volatile
    private var database: LinkBoxDatabase? = null

    @Volatile
    private var linkRepository: LinkRepository? = null

    @Volatile
    private var preferencesRepository: PreferencesRepository? = null

    fun provideDatabase(context: Context): LinkBoxDatabase {
        return database ?: synchronized(this) {
            database ?: LinkBoxDatabase.getDatabase(context).also { database = it }
        }
    }

    fun provideLinkRepository(context: Context): LinkRepository {
        return linkRepository ?: synchronized(this) {
            val db = provideDatabase(context)
            linkRepository ?: LinkRepository(
                db.linkDao(),
                db.categoryDao(),
                db.tagDao()
            ).also { linkRepository = it }
        }
    }

    fun providePreferencesRepository(context: Context): PreferencesRepository {
        return preferencesRepository ?: synchronized(this) {
            preferencesRepository ?: PreferencesRepository(context).also { preferencesRepository = it }
        }
    }
}