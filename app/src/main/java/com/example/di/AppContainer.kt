package com.example.di

import android.content.Context
import com.example.data.backup.BackupManager
import com.example.data.catalog.CatalogRepository
import com.example.data.db.QuranDatabase
import com.example.data.db.UserDatabase
import com.example.data.importer.QuranPackImporter
import com.example.data.prefs.UserPreferencesRepository
import com.example.data.repository.NoorAyahRepository

/**
 * Manual Dependency Injection container per NoorAyah Section 2 (no Hilt).
 */
class AppContainer(context: Context) {
    private val appContext = context.applicationContext

    val quranDatabase: QuranDatabase by lazy { QuranDatabase.getInstance(appContext) }
    val userDatabase: UserDatabase by lazy { UserDatabase.getInstance(appContext) }
    val prefsRepository: UserPreferencesRepository by lazy { UserPreferencesRepository(appContext) }
    val catalogRepository: CatalogRepository by lazy { CatalogRepository(appContext) }
    val repository: NoorAyahRepository by lazy {
        NoorAyahRepository(
            quranDao = quranDatabase.quranDao(),
            userDao = userDatabase.userDao(),
            prefsRepo = prefsRepository,
            catalogRepo = catalogRepository
        )
    }
    val packImporter: QuranPackImporter by lazy {
        QuranPackImporter(appContext, quranDatabase.quranDao(), userDatabase.userDao())
    }
    val backupManager: BackupManager by lazy {
        BackupManager(appContext, userDatabase.userDao(), prefsRepository)
    }
}
