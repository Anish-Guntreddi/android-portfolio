package dev.anish.focusgrid.di

import android.content.Context
import androidx.room.Room
import dagger.Module
import dagger.Provides
import dagger.hilt.InstallIn
import dagger.hilt.android.qualifiers.ApplicationContext
import dagger.hilt.components.SingletonComponent
import dev.anish.focusgrid.data.db.FocusGridDatabase
import dev.anish.focusgrid.data.db.FocusSessionDao
import dev.anish.focusgrid.data.db.RoutineCompletionDao
import dev.anish.focusgrid.data.db.RoutineDao
import dev.anish.focusgrid.data.db.TaskDao
import javax.inject.Singleton

@Module
@InstallIn(SingletonComponent::class)
object DatabaseModule {

    @Provides
    @Singleton
    fun provideDatabase(@ApplicationContext context: Context): FocusGridDatabase =
        Room.databaseBuilder(context, FocusGridDatabase::class.java, "focusgrid.db")
            .build()

    @Provides
    fun provideTaskDao(db: FocusGridDatabase): TaskDao = db.taskDao()

    @Provides
    fun provideRoutineDao(db: FocusGridDatabase): RoutineDao = db.routineDao()

    @Provides
    fun provideRoutineCompletionDao(db: FocusGridDatabase): RoutineCompletionDao =
        db.routineCompletionDao()

    @Provides
    fun provideFocusSessionDao(db: FocusGridDatabase): FocusSessionDao = db.focusSessionDao()
}
