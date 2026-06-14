package dev.anish.knowflow.di

import android.content.Context
import androidx.room.Room
import dagger.Module
import dagger.Provides
import dagger.hilt.InstallIn
import dagger.hilt.android.qualifiers.ApplicationContext
import dagger.hilt.components.SingletonComponent
import dev.anish.knowflow.data.db.KnowFlowDatabase
import dev.anish.knowflow.data.db.NoteLinkDao
import dev.anish.knowflow.data.db.NoteDao
import dev.anish.knowflow.data.db.TagDao
import javax.inject.Singleton

@Module
@InstallIn(SingletonComponent::class)
object DatabaseModule {

    @Provides
    @Singleton
    fun provideDatabase(@ApplicationContext context: Context): KnowFlowDatabase =
        Room.databaseBuilder(context, KnowFlowDatabase::class.java, "knowflow.db")
            .build()

    @Provides
    fun provideNoteDao(db: KnowFlowDatabase): NoteDao = db.noteDao()

    @Provides
    fun provideTagDao(db: KnowFlowDatabase): TagDao = db.tagDao()

    @Provides
    fun provideNoteLinkDao(db: KnowFlowDatabase): NoteLinkDao = db.noteLinkDao()
}
