package com.spades.di

import android.content.Context
import androidx.room.Room
import com.spades.data.local.database.SpadesDatabase
import com.spades.data.local.database.dao.AchievementDao
import com.spades.data.local.database.dao.ChallengeDao
import com.spades.data.local.database.dao.EconomyDao
import com.spades.data.local.database.dao.GameDao
import com.spades.data.local.database.dao.ProfileDao
import com.spades.data.local.database.dao.StatsDao
import dagger.Module
import dagger.Provides
import dagger.hilt.InstallIn
import dagger.hilt.android.qualifiers.ApplicationContext
import dagger.hilt.components.SingletonComponent
import javax.inject.Singleton

@Module
@InstallIn(SingletonComponent::class)
object DatabaseModule {

    @Provides
    @Singleton
    fun provideDatabase(@ApplicationContext context: Context): SpadesDatabase =
        Room.databaseBuilder(context, SpadesDatabase::class.java, "spades.db")
            .fallbackToDestructiveMigration()
            .build()

    @Provides fun provideGameDao(db: SpadesDatabase): GameDao = db.gameDao()
    @Provides fun provideStatsDao(db: SpadesDatabase): StatsDao = db.statsDao()
    @Provides fun provideAchievementDao(db: SpadesDatabase): AchievementDao = db.achievementDao()
    @Provides fun provideChallengeDao(db: SpadesDatabase): ChallengeDao = db.challengeDao()
    @Provides fun provideEconomyDao(db: SpadesDatabase): EconomyDao = db.economyDao()
    @Provides fun provideProfileDao(db: SpadesDatabase): ProfileDao = db.profileDao()
}
