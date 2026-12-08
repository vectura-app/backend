package com.github.vectura.backend.database

import com.github.vectura.backend.database.repositories.AgencyRepository
import com.github.vectura.backend.database.repositories.CalendarDateRepository
import com.github.vectura.backend.database.repositories.CalendarRepository
import com.github.vectura.backend.database.repositories.CityRepository
import com.github.vectura.backend.database.repositories.RouteRepository
import com.github.vectura.backend.database.repositories.ShapeRepository
import com.github.vectura.backend.database.repositories.StopRepository
import com.github.vectura.backend.database.repositories.StopTimeRepository
import com.github.vectura.backend.database.repositories.TripRepository
import com.github.vectura.backend.database.tables.AgencyTable
import com.github.vectura.backend.database.tables.CalendarDateTable
import com.github.vectura.backend.database.tables.CalendarTable
import com.github.vectura.backend.database.tables.CityTable
import com.github.vectura.backend.database.tables.RouteTable
import com.github.vectura.backend.database.tables.ShapeTable
import com.github.vectura.backend.database.tables.StagingShapeTable
import com.github.vectura.backend.database.tables.StopTable
import com.github.vectura.backend.database.tables.StopTimeTable
import com.github.vectura.backend.database.tables.TripTable
import com.github.vectura.backend.parser.ParserInterface
import org.jetbrains.exposed.v1.jdbc.Database
import org.jetbrains.exposed.v1.jdbc.SchemaUtils
import org.jetbrains.exposed.v1.jdbc.transactions.transaction

class Importer(
    private val db: Database,
    private val agencyRepository: AgencyRepository,
    private val calendarDateRepository: CalendarDateRepository,
    private val calendarRepository: CalendarRepository,
    private val stopRepository: StopRepository,
    private val routeRepository: RouteRepository,
    private val shapeRepository: ShapeRepository,
    private val tripRepository: TripRepository,
    private val stopTimeRepository: StopTimeRepository,
    private val cityRepository: CityRepository
) {
    fun ensureSchema() {
        transaction(db) {
            SchemaUtils.create(
                CityTable,
                AgencyTable,
                CalendarTable,
                CalendarDateTable,
                RouteTable,
                ShapeTable,
                StagingShapeTable,
                StopTable,
                StopTimeTable,
                TripTable,
            )
        }
    }

    fun prepareCity(cityName: String) {
        transaction(db) {
            if (cityRepository.exists(cityName)) {
                stopTimeRepository.deleteAllByCity(cityName)
                tripRepository.deleteAllByCity(cityName)
                shapeRepository.deleteAllByCity(cityName)
                routeRepository.deleteAllByCity(cityName)
                calendarDateRepository.deleteAllByCity(cityName)
                calendarRepository.deleteAllByCity(cityName)
                stopRepository.deleteAllByCity(cityName)
                agencyRepository.deleteAllByCity(cityName)
            }
            cityRepository.upsert(cityName)
        }
    }

    fun import(module: ParserInterface, cityName: String, onStep: (() -> Unit)? = null) {
        importAgencies(module, cityName)
        onStep?.invoke()
        importStops(module, cityName)
        onStep?.invoke()
        importCalendars(module, cityName)
        onStep?.invoke()
        importCalendarDates(module, cityName)
        onStep?.invoke()
        importRoutes(module, cityName)
        onStep?.invoke()
        importShapes(module, cityName)
        onStep?.invoke()
        importTrips(module, cityName)
        onStep?.invoke()
        importStopTimes(module, cityName)
        onStep?.invoke()
    }

    // -- per-entity imports (chunked for memory efficiency) --

    private fun importAgencies(module: ParserInterface, cityName: String) {
        transaction(db) {
            module.getAgencies().chunked(1000).forEach { chunk ->
                agencyRepository.batchInsertChunk(cityName, chunk)
            }
        }
    }

    private fun importCalendars(module: ParserInterface, cityName: String) {
        transaction(db) {
            module.getCalendars().chunked(1000).forEach { chunk ->
                calendarRepository.batchInsertChunk(cityName, chunk)
            }
        }
    }

    private fun importCalendarDates(module: ParserInterface, cityName: String) {
        transaction(db) {
            module.getCalendarDates().chunked(1000).forEach { chunk ->
                calendarDateRepository.batchInsertChunk(cityName, chunk)
            }
        }
    }

    private fun importStops(module: ParserInterface, cityName: String) {
        transaction(db) {
            module.getStops().chunked(1000).forEach { chunk ->
                stopRepository.batchInsertChunk(cityName, chunk)
            }
        }
    }

    private fun importRoutes(module: ParserInterface, cityName: String) {
        transaction(db) {
            val fallbackAgencyId = agencyRepository.findFallbackAgency(cityName)
            module.getRoutes().chunked(1000).forEach { chunk ->
                routeRepository.batchInsertChunk(cityName, fallbackAgencyId, chunk)
            }
        }
    }

    private fun importShapes(module: ParserInterface, cityName: String) {
        transaction(db) {
            module.getShapes().chunked(5000).forEach { chunk ->
                shapeRepository.batchInsertChunk(cityName, chunk)
            }
            shapeRepository.finishImport(cityName)
        }
    }

    private fun importTrips(module: ParserInterface, cityName: String) {
        transaction(db) {
            module.getTrips().chunked(1000).forEach { chunk ->
                tripRepository.batchInsertChunk(cityName, chunk)
            }
        }
    }

    private fun importStopTimes(module: ParserInterface, cityName: String) {
        transaction(db) {
            module.getStopTimes().chunked(5000).forEach { chunk ->
                stopTimeRepository.batchInsertChunk(cityName, chunk)
            }
        }
    }
}
