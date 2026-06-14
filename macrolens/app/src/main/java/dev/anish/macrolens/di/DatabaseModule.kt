package dev.anish.macrolens.di

import android.content.Context
import androidx.room.Room
import dagger.Module
import dagger.Provides
import dagger.hilt.InstallIn
import dagger.hilt.android.qualifiers.ApplicationContext
import dagger.hilt.components.SingletonComponent
import dev.anish.macrolens.data.db.FoodDao
import dev.anish.macrolens.data.db.GoalsDao
import dev.anish.macrolens.data.db.LogEntryDao
import dev.anish.macrolens.data.db.MacroLensDatabase
import dev.anish.macrolens.data.db.SavedFoodDao
import javax.inject.Singleton

@Module
@InstallIn(SingletonComponent::class)
object DatabaseModule {

    @Provides
    @Singleton
    fun provideDatabase(@ApplicationContext context: Context): MacroLensDatabase =
        Room.databaseBuilder(context, MacroLensDatabase::class.java, "macrolens.db")
            .build()

    @Provides
    fun provideFoodDao(db: MacroLensDatabase): FoodDao = db.foodDao()

    @Provides
    fun provideLogEntryDao(db: MacroLensDatabase): LogEntryDao = db.logEntryDao()

    @Provides
    fun provideGoalsDao(db: MacroLensDatabase): GoalsDao = db.goalsDao()

    @Provides
    fun provideSavedFoodDao(db: MacroLensDatabase): SavedFoodDao = db.savedFoodDao()
}
