package com.github.vectura.backend.database.repositories

import com.github.vectura.backend.database.tables.StopTimeTable
import com.github.vectura.backend.database.tables.TripTable
import com.github.vectura.backend.database.utils.dbQuery
import kotlinx.datetime.LocalDate
import kotlinx.datetime.TimeZone
import kotlinx.datetime.toLocalDateTime
import org.jetbrains.exposed.v1.core.JoinType
import org.jetbrains.exposed.v1.core.ResultRow
import org.jetbrains.exposed.v1.core.and
import org.jetbrains.exposed.v1.core.eq
import org.jetbrains.exposed.v1.core.greaterEq
import org.jetbrains.exposed.v1.core.inList
import org.jetbrains.exposed.v1.jdbc.Database
import org.jetbrains.exposed.v1.jdbc.deleteWhere
import org.jetbrains.exposed.v1.jdbc.selectAll
import org.jetbrains.exposed.v1.jdbc.transactions.transaction
import kotlin.time.Clock
import com.github.vectura.backend.database.types.StopTime as DatabaseStopTime
import com.github.vectura.backend.parser.types.StopTime as ParserStopTime

class StopTimeRepository(
    private val db: Database,
    private val calendarRepository: CalendarRepository
) {
    private fun ResultRow.toStopTime() = DatabaseStopTime(
        tripId = this[StopTimeTable.tripId],
        city = this[StopTimeTable.cityName],
        stopSequence = this[StopTimeTable.stopSequence],
        arrivalTime = this[StopTimeTable.arrivalTime],
        departureTime = this[StopTimeTable.departureTime],
        stopId = this[StopTimeTable.stopId],
        stopHeadsign = this[StopTimeTable.stopHeadsign],
        pickupType = this[StopTimeTable.pickupType],
        dropOffType = this[StopTimeTable.dropOffType],
        shapeDistanceTraveled = this[StopTimeTable.shapeDistanceTraveled],
        timepoint = this[StopTimeTable.timepoint]
    )

    suspend fun findByCityAndTrip(cityName: String, tripId: String): List<DatabaseStopTime> = dbQuery(db) {
        StopTimeTable
            .selectAll()
            .where { (StopTimeTable.cityName eq cityName) and (StopTimeTable.tripId eq tripId) }
            .orderBy(StopTimeTable.stopSequence)
            .map { it.toStopTime() }
    }

    suspend fun findByCityAndStop(cityName: String, stopId: String): List<DatabaseStopTime> = dbQuery(db) {
        StopTimeTable
            .selectAll()
            .where { (StopTimeTable.cityName eq cityName) and (StopTimeTable.stopId eq stopId) }
            .orderBy(StopTimeTable.arrivalTime)
            .map { it.toStopTime() }
    }

    suspend fun findByCityAndStopOnDate(
        cityName: String,
        stopId: String,
        date: LocalDate
    ): List<DatabaseStopTime> = dbQuery(db) {
        val activeServiceIds = calendarRepository.findActiveServiceIds(cityName, date)
        if (activeServiceIds.isEmpty()) return@dbQuery emptyList()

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
                        (TripTable.serviceId inList activeServiceIds)
            }
            .orderBy(StopTimeTable.arrivalTime)
            .map { it.toStopTime() }
    }

    suspend fun findNextByCityAndStop(cityName: String, stopId: String): List<DatabaseStopTime> = dbQuery(db) {
        val now = Clock.System.now().toLocalDateTime(TimeZone.currentSystemDefault())
        val activeServiceIds = calendarRepository.findActiveServiceIds(cityName, now.date)
        if (activeServiceIds.isEmpty()) return@dbQuery emptyList()

        val nowStr = "%02d:%02d:%02d".format(now.hour, now.minute, now.second)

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
                        (TripTable.serviceId inList activeServiceIds) and
                        (StopTimeTable.departureTime greaterEq nowStr)
            }
            .orderBy(StopTimeTable.departureTime)
            .limit(50)
            .map { it.toStopTime() }
    }

    fun deleteAllByCity(cityName: String) = transaction(db) {
        StopTimeTable.deleteWhere { StopTimeTable.cityName eq cityName }
    }

    // Keep the bulk UNNEST insert: stop_times is by far the largest GTFS file.
    fun batchInsertChunk(cityName: String, chunk: List<ParserStopTime>) = transaction(db) {
        if (chunk.isEmpty()) return@transaction

        val sql = """
            INSERT INTO ${StopTimeTable.tableName} (
                trip_id, stop_sequence, city_name, arrival_time, departure_time,
                stop_id, stop_headsign, pickup_type, drop_off_type,
                shape_distance_traveled, timepoint
            )
            SELECT * FROM UNNEST(
                ?::text[], ?::int[], ?::text[], ?::text[], ?::text[],
                ?::text[], ?::text[], ?::int[], ?::int[],
                ?::double precision[], ?::int[]
            )
        """.trimIndent()

        val pgConn = connection.connection as java.sql.Connection
        val arrays = mutableListOf<java.sql.Array>()
        try {
            pgConn.prepareStatement(sql).use { ps ->
                fun bind(index: Int, type: String, values: Array<*>) {
                    val array = pgConn.createArrayOf(type, values)
                    arrays.add(array)
                    ps.setArray(index, array)
                }

                bind(1, "text", Array(chunk.size) { chunk[it].tripId })
                bind(2, "int4", Array(chunk.size) { chunk[it].stopSequence })
                bind(3, "text", Array(chunk.size) { cityName })
                bind(4, "text", Array(chunk.size) { chunk[it].arrivalTime })
                bind(5, "text", Array(chunk.size) { chunk[it].departureTime })
                bind(6, "text", Array(chunk.size) { chunk[it].stopId })
                bind(7, "text", Array(chunk.size) { chunk[it].stopHeadsign })
                bind(8, "int4", Array(chunk.size) { chunk[it].pickupType })
                bind(9, "int4", Array(chunk.size) { chunk[it].dropOffType })
                bind(10, "float8", Array(chunk.size) { chunk[it].shapeDistanceTraveled })
                bind(11, "int4", Array(chunk.size) { chunk[it].timepoint })
                ps.executeUpdate()
            }
        } finally {
            arrays.forEach { it.free() }
        }
    }
}
