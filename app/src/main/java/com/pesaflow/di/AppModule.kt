package com.pesaflow.di

import android.content.Context
import com.pesaflow.data.database.AppDatabase
import com.pesaflow.data.database.ContactSummaryDao
import com.pesaflow.data.database.TransactionDao
import com.pesaflow.data.parser.SmsParser
import com.pesaflow.data.preferences.AppPreferences
import com.pesaflow.data.repository.TransactionRepository
import dagger.Module
import dagger.Provides
import dagger.hilt.InstallIn
import dagger.hilt.android.qualifiers.ApplicationContext
import dagger.hilt.components.SingletonComponent
import javax.inject.Singleton

@Module
@InstallIn(SingletonComponent::class)
object AppModule {

    @Provides
    @Singleton
    fun provideDatabase(@ApplicationContext context: Context): AppDatabase {
        return AppDatabase.getInstance(context)
    }

    @Provides
    fun provideTransactionDao(database: AppDatabase): TransactionDao {
        return database.transactionDao()
    }

    @Provides
    fun provideContactSummaryDao(database: AppDatabase): ContactSummaryDao {
        return database.contactSummaryDao()
    }

    @Provides
    @Singleton
    fun provideSmsParser(): SmsParser {
        return SmsParser()
    }

    @Provides
    @Singleton
    fun provideTransactionRepository(
        @ApplicationContext context: Context,
        database: AppDatabase,
        smsParser: SmsParser
    ): TransactionRepository {
        return TransactionRepository(context, database, smsParser)
    }

    @Provides
    @Singleton
    fun provideAppPreferences(@ApplicationContext context: Context): AppPreferences {
        return AppPreferences(context)
    }
}
