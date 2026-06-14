package dev.anish.accesscheck.di

import android.content.Context
import androidx.room.Room
import dagger.Module
import dagger.Provides
import dagger.hilt.InstallIn
import dagger.hilt.android.qualifiers.ApplicationContext
import dagger.hilt.components.SingletonComponent
import dev.anish.accesscheck.data.db.AccessCheckDatabase
import dev.anish.accesscheck.data.db.AuditDao
import dev.anish.accesscheck.data.db.AuditItemDao
import dev.anish.accesscheck.data.db.SavedCheckDao
import dev.anish.accesscheck.data.db.TemplateDao
import javax.inject.Singleton

@Module
@InstallIn(SingletonComponent::class)
object DatabaseModule {

    @Provides
    @Singleton
    fun provideDatabase(@ApplicationContext context: Context): AccessCheckDatabase =
        Room.databaseBuilder(context, AccessCheckDatabase::class.java, "accesscheck.db")
            .build()

    @Provides
    fun provideAuditDao(db: AccessCheckDatabase): AuditDao = db.auditDao()

    @Provides
    fun provideAuditItemDao(db: AccessCheckDatabase): AuditItemDao = db.auditItemDao()

    @Provides
    fun provideTemplateDao(db: AccessCheckDatabase): TemplateDao = db.templateDao()

    @Provides
    fun provideSavedCheckDao(db: AccessCheckDatabase): SavedCheckDao = db.savedCheckDao()
}
