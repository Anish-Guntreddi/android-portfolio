package dev.anish.receiptiq.di

import android.content.Context
import androidx.room.Room
import dagger.Module
import dagger.Provides
import dagger.hilt.InstallIn
import dagger.hilt.android.qualifiers.ApplicationContext
import dagger.hilt.components.SingletonComponent
import dev.anish.receiptiq.data.db.ExpenseDao
import dev.anish.receiptiq.data.db.ReceiptIQDatabase
import dev.anish.receiptiq.data.db.SettingsDao
import javax.inject.Singleton

@Module
@InstallIn(SingletonComponent::class)
object DatabaseModule {

    @Provides
    @Singleton
    fun provideDatabase(@ApplicationContext context: Context): ReceiptIQDatabase =
        Room.databaseBuilder(context, ReceiptIQDatabase::class.java, "receiptiq.db")
            .build()

    @Provides
    fun provideExpenseDao(db: ReceiptIQDatabase): ExpenseDao = db.expenseDao()

    @Provides
    fun provideSettingsDao(db: ReceiptIQDatabase): SettingsDao = db.settingsDao()
}
