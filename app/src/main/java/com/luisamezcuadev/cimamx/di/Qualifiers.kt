package com.luisamezcuadev.cimamx.di

import javax.inject.Qualifier

/** Distingue la instancia de Retrofit de Open-Meteo. */
@Qualifier
@Retention(AnnotationRetention.BINARY)
annotation class OpenMeteo

/** Distingue la instancia de Retrofit de CONAGUA/SMN. */
@Qualifier
@Retention(AnnotationRetention.BINARY)
annotation class Conagua