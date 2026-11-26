package com.github.vectura.backend.database.queries

import com.github.vectura.backend.database.config.DatabaseConfig
import com.github.vectura.backend.database.tables.CalendarDateTable
import com.github.vectura.backend.database.tables.CalendarTable
import com.github.vectura.backend.database.tables.StopTimeTable
import com.github.vectura.backend.database.tables.TripTable
import org.jetbrains.exposed.v1.core.JoinType
import org.jetbrains.exposed.v1.core.ResultRow
import org.jetbrains.exposed.v1.core.SortOrder
import org.jetbrains.exposed.v1.core.and
import org.jetbrains.exposed.v1.core.eq
import org.jetbrains.exposed.v1.core.greaterEq
import org.jetbrains.exposed.v1.core.inList
import org.jetbrains.exposed.v1.core.lessEq
import org.jetbrains.exposed.v1.jdbc.Database
import org.jetbrains.exposed.v1.jdbc.selectAll
import org.jetbrains.exposed.v1.jdbc.transactions.transaction
import kotlin.time.Clock
import kotlinx.datetime.DayOfWeek
import kotlinx.datetime.LocalDate
import kotlinx.datetime.TimeZone
import kotlinx.datetime.toLocalDateTime

/**
 * Returns stop times for a given city and trip, ordered by stop sequence.
 */
fun getStopTimesByCityAndTrip(
    cityName: String,
    tripId: String,
    db: Database = DatabaseConfig.connect()
): List<ResultRow> =
    transaction(db) {
        StopTimeTable
            .selectAll()
            .where {
                (StopTimeTable.cityName eq cityName) and
                        (StopTimeTable.tripId eq tripId)
            }
            .orderBy(StopTimeTable.stopSequence)
            .toList()
    }

/**
 * Returns stop times for a given city and stop.
 */
fun getStopTimesByCityForStop(
    cityName: String,
    stopId: String,
    db: Database = DatabaseConfig.connect()
): List<ResultRow> =
    transaction(db) {
        StopTimeTable
            .selectAll()
            .where {
                (StopTimeTable.cityName eq cityName) and
                        (StopTimeTable.stopId eq stopId)
            }
            .orderBy(StopTimeTable.arrivalTime)
            .toList()
    }

/**
 * Returns stop times for a given city, stop, and date.
 * Filters by trips that are active on the given date (via calendars and calendar_dates).
 */
fun getStopTimesByCityForStopOnDate(
    cityName: String,
    stopId: String,
    date: LocalDate,
    db: Database = DatabaseConfig.connect()
): List<ResultRow> =
    transaction(db) {

        val activeServiceIds = getActiveServiceIds(cityName, date, db)

        if (activeServiceIds.isEmpty()) return@transaction emptyList()

        StopTimeTable
            .join(
                TripTable,
                JoinType.INNER,
                additionalConstraint = {
                    (StopTimeTable.cityName eq TripTable.cityName) and
                            (StopTimeTable.tripId eq TripTable.tripId)
                }
            )
            .selectAll()
            .where {
                (StopTimeTable.cityName eq cityName) and
                        (StopTimeTable.stopId eq stopId) and
                        (TripTable.serviceId inList activeServiceIds.keys.toList())
            }
            .orderBy(StopTimeTable.arrivalTime)
            .toList()
    }

/**
 * Returns the next departures for today for a given city and stop.
 * Filters to trips that are active today and have a departure time >= current time.
 */
fun getStopTimesByCityNext(
    cityName: String,
    stopId: String,
    db: Database = DatabaseConfig.connect()
): List<ResultRow> =
    transaction(db) {

        val today = Clock.System
            .now()
            .toLocalDateTime(TimeZone.currentSystemDefault())
            .date

        val activeServiceIds = getActiveServiceIds(cityName, today, db)

        if (activeServiceIds.isEmpty()) return@transaction emptyList()

        val now = Clock.System
            .now()
            .toLocalDateTime(TimeZone.currentSystemDefault())

        val nowStr = "%02d:%02d:%02d".format(
            now.hour,
            now.minute,
            now.second
        )

        StopTimeTable
            .join(
                TripTable,
                JoinType.INNER,
                additionalConstraint = {
                    (StopTimeTable.cityName eq TripTable.cityName) and
                            (StopTimeTable.tripId eq TripTable.tripId)
                }
            )
            .selectAll()
            .where {
                (StopTimeTable.cityName eq cityName) and
                        (StopTimeTable.stopId eq stopId) and
                        (TripTable.serviceId inList activeServiceIds.keys.toList()) and
                        (StopTimeTable.departureTime greaterEq nowStr)
            }
            .orderBy(StopTimeTable.departureTime to SortOrder.ASC)
            .limit(50)
            .toList()
    }

/**
 * Resolves the service IDs that are active on a given date.
 * Returns a map of serviceId -> exceptionType for easy lookup.
 *
 * Logic:
 * - A service is active if its calendar covers the date and the day-of-week bit is set.
 * - Calendar dates can add (exception_type = 1) or remove (exception_type = 2) service.
 */
private fun getActiveServiceIds(
    cityName: String,
    date: LocalDate,
    db: Database
): Map<String, Int> {
    val dayColumn = when (date.dayOfWeek) {
        DayOfWeek.MONDAY -> CalendarTable.monday
        DayOfWeek.TUESDAY -> CalendarTable.tuesday
        DayOfWeek.WEDNESDAY -> CalendarTable.wednesday
        DayOfWeek.THURSDAY -> CalendarTable.thursday
        DayOfWeek.FRIDAY -> CalendarTable.friday
        DayOfWeek.SATURDAY -> CalendarTable.saturday
        DayOfWeek.SUNDAY -> CalendarTable.sunday
    }

    val activeFromCalendars = CalendarTable
        .selectAll()
        .where {
            (CalendarTable.cityName eq cityName) and
                    (dayColumn eq 1) and
                    (CalendarTable.startDate lessEq date) and
                    (CalendarTable.endDate greaterEq date)
        }
        .map { it[CalendarTable.serviceId] }
        .toSet()

    val exceptions = CalendarDateTable
        .selectAll()
        .where {
            (CalendarDateTable.cityName eq cityName) and
                    (CalendarDateTable.date eq date)
        }
        .map { it[CalendarDateTable.serviceId] to it[CalendarDateTable.exceptionType] }

    val result = mutableMapOf<String, Int>()

    // Start with services active from the regular calendar
    for (serviceId in activeFromCalendars) {
        result[serviceId] = 1
    }

    // Apply calendar date exceptions
    for ((serviceId, exceptionType) in exceptions) {
        when (exceptionType) {
            1 -> result[serviceId] = 1  // Service added
            2 -> result.remove(serviceId) // Service removed
        }
    }

    return result
}
