package com.github.vectura.backend.database.di

import com.github.vectura.backend.database.Importer
import com.github.vectura.backend.database.config.DatabaseConfig
import com.github.vectura.backend.database.repositories.AgencyRepository
import com.github.vectura.backend.database.repositories.CalendarDateRepository
import com.github.vectura.backend.database.repositories.CalendarRepository
import com.github.vectura.backend.database.repositories.CityRepository
import com.github.vectura.backend.database.repositories.RouteRepository
import com.github.vectura.backend.database.repositories.ShapeRepository
import com.github.vectura.backend.database.repositories.StopRepository
import com.github.vectura.backend.database.repositories.StopTimeRepository
import com.github.vectura.backend.database.repositories.TripRepository
import org.koin.core.module.dsl.singleOf
import org.koin.dsl.module

val databaseModule = module {
    single { DatabaseConfig.connect() }

    singleOf(::AgencyRepository)
    singleOf(::CalendarDateRepository)
    singleOf(::CalendarRepository)
    singleOf(::CityRepository)
    singleOf(::StopRepository)
    singleOf(::RouteRepository)
    singleOf(::ShapeRepository)
    singleOf(::TripRepository)
    singleOf(::StopTimeRepository)

    singleOf(::Importer)
}
