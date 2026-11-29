package com.luisamezcuadev.cimamx.di

import com.luisamezcuadev.cimamx.data.repository.ConaguaRepositoryImpl
import com.luisamezcuadev.cimamx.data.repository.LocationRepositoryImpl
import com.luisamezcuadev.cimamx.data.repository.OpenMeteoRepositoryImpl
import com.luisamezcuadev.cimamx.domain.repository.ConaguaRepository
import com.luisamezcuadev.cimamx.domain.repository.LocationRepository
import com.luisamezcuadev.cimamx.domain.repository.OpenMeteoRepository
import dagger.Binds
import dagger.Module
import dagger.hilt.InstallIn
import dagger.hilt.components.SingletonComponent
import javax.inject.Singleton

@Module
@InstallIn(SingletonComponent::class)
abstract class RepositoryModule {
    @Binds @Singleton abstract fun bindLocation(impl: LocationRepositoryImpl): LocationRepository
    @Binds @Singleton abstract fun bindOpenMeteo(impl: OpenMeteoRepositoryImpl): OpenMeteoRepository
    @Binds @Singleton abstract fun bindConagua(impl: ConaguaRepositoryImpl): ConaguaRepository
}