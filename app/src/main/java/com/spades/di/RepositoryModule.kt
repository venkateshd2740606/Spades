package com.spades.di

import com.spades.data.repository.ChallengeRepositoryImpl
import com.spades.data.repository.GameRepositoryImpl
import com.spades.data.repository.PreferencesRepositoryImpl
import com.spades.data.repository.ProgressionRepositoryImpl
import com.spades.domain.repository.ChallengeRepository
import com.spades.domain.repository.GameRepository
import com.spades.domain.repository.PreferencesRepository
import com.spades.domain.repository.ProgressionRepository
import dagger.Binds
import dagger.Module
import dagger.hilt.InstallIn
import dagger.hilt.components.SingletonComponent
import javax.inject.Singleton

@Module
@InstallIn(SingletonComponent::class)
abstract class RepositoryModule {
    @Binds @Singleton abstract fun bindGameRepository(impl: GameRepositoryImpl): GameRepository
    @Binds @Singleton abstract fun bindChallengeRepository(impl: ChallengeRepositoryImpl): ChallengeRepository
    @Binds @Singleton abstract fun bindProgressionRepository(impl: ProgressionRepositoryImpl): ProgressionRepository
    @Binds @Singleton abstract fun bindPreferencesRepository(impl: PreferencesRepositoryImpl): PreferencesRepository
}
