package com.github.vectura.backend.database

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
import org.jetbrains.exposed.v1.core.CustomFunction
import org.jetbrains.exposed.v1.core.Expression
import org.jetbrains.exposed.v1.core.QueryBuilder
import org.jetbrains.exposed.v1.core.Transaction
import org.jetbrains.exposed.v1.core.and
import org.jetbrains.exposed.v1.core.doubleParam
import org.jetbrains.exposed.v1.jdbc.SchemaUtils
import org.jetbrains.exposed.v1.jdbc.selectAll
import org.jetbrains.exposed.v1.jdbc.transactions.transaction
import org.jetbrains.exposed.v1.core.eq
import org.jetbrains.exposed.v1.core.inList
import org.jetbrains.exposed.v1.core.intParam
import org.jetbrains.exposed.v1.jdbc.Database
import org.jetbrains.exposed.v1.jdbc.batchInsert
import org.jetbrains.exposed.v1.jdbc.deleteWhere
import org.jetbrains.exposed.v1.jdbc.insert
import org.jetbrains.exposed.v1.jdbc.select
import org.jetbrains.exposed.v1.jdbc.transactions.TransactionManager
import org.jetbrains.exposed.v1.jdbc.update
import java.time.Instant

class Importer(private val db: Database) {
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
        transaction(db) { upsertCity(cityName) }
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

    // -- city management --

    private fun Transaction.upsertCity(name: String) {
        val now = Instant.now().toString()

        val cityExists = CityTable
            .selectAll()
            .where { CityTable.name eq name }
            .any()

        if (cityExists) {
            StopTimeTable.deleteWhere { StopTimeTable.cityName eq name }
            TripTable.deleteWhere { TripTable.cityName eq name }
            ShapeTable.deleteWhere { ShapeTable.cityName eq name }
            RouteTable.deleteWhere { RouteTable.cityName eq name }
            CalendarDateTable.deleteWhere { CalendarDateTable.cityName eq name }
            CalendarTable.deleteWhere { CalendarTable.cityName eq name }
            StopTable.deleteWhere { StopTable.cityName eq name }
            AgencyTable.deleteWhere { AgencyTable.cityName eq name }
            CityTable.update({ CityTable.name eq name }) {
                it[importedAt] = now
            }
        } else {
            CityTable.insert {
                it[CityTable.name] = name
                it[CityTable.importedAt] = now
            }
        }
    }

    // -- per-entity imports (chunked for memory efficiency) --

    private fun importAgencies(module: ParserInterface, cityName: String) {
        transaction {
            module.getAgencies().chunked(1000).forEach { chunk ->
                AgencyTable.batchInsert(chunk, shouldReturnGeneratedValues = false) { a ->
                    this[AgencyTable.agencyId] = a.id ?: "default"
                    this[AgencyTable.cityName] = cityName
                    this[AgencyTable.name] = a.name
                    this[AgencyTable.url] = a.url
                    this[AgencyTable.timezone] = a.timezone
                    this[AgencyTable.lang] = a.lang
                    this[AgencyTable.phone] = a.phone
                    this[AgencyTable.fareUrl] = a.fareUrl
                    this[AgencyTable.email] = a.email
                }
            }
        }
    }

    private fun importCalendars(module: ParserInterface, cityName: String) {
        transaction {
            module.getCalendars().chunked(1000).forEach { chunk ->
                CalendarTable.batchInsert(chunk, shouldReturnGeneratedValues = false) { c ->
                    this[CalendarTable.serviceId] = c.id
                    this[CalendarTable.cityName] = cityName
                    this[CalendarTable.monday] = c.monday
                    this[CalendarTable.tuesday] = c.tuesday
                    this[CalendarTable.wednesday] = c.wednesday
                    this[CalendarTable.thursday] = c.thursday
                    this[CalendarTable.friday] = c.friday
                    this[CalendarTable.saturday] = c.saturday
                    this[CalendarTable.sunday] = c.sunday
                    this[CalendarTable.startDate] = c.startDate
                    this[CalendarTable.endDate] = c.endDate
                }
            }
        }
    }

    private fun importCalendarDates(module: ParserInterface, cityName: String) {
        transaction {
            module.getCalendarDates().chunked(1000).forEach { chunk ->
                CalendarDateTable.batchInsert(chunk, shouldReturnGeneratedValues = false) { cd ->
                    this[CalendarDateTable.serviceId] = cd.id
                    this[CalendarDateTable.date] = cd.date
                    this[CalendarDateTable.cityName] = cityName
                    this[CalendarDateTable.exceptionType] = cd.type
                }

            }
        }
    }

    private fun importStops(module: ParserInterface, cityName: String) {
        transaction {
            module.getStops().chunked(1000).forEach { chunk ->
                StopTable.batchInsert(chunk, shouldReturnGeneratedValues = false) { s ->
                    this[StopTable.stopId] = s.id
                    this[StopTable.cityName] = cityName
                    this[StopTable.code] = s.code
                    this[StopTable.name] = s.name
                    this[StopTable.description] = s.description
                    this[StopTable.link] = s.link
                    this[StopTable.point] = CustomFunction(
                        "ST_SetSRID",
                        StopTable.point.columnType,
                        CustomFunction(
                            "ST_MakePoint",
                            StopTable.point.columnType,
                            doubleParam(s.long),
                            doubleParam(s.lat)
                        ),
                        intParam(4326)
                    )
                    this[StopTable.zoneId] = s.zoneId
                    this[StopTable.type] = s.type
                    this[StopTable.parentStation] = s.parentStation
                    this[StopTable.wheelchairBoarding] = s.wheelchairBoarding
                    this[StopTable.platformCode] = s.platformCode
                }
            }
        }
    }

    private fun importRoutes(module: ParserInterface, cityName: String) {
        transaction {
            val fallbackAgencyId = AgencyTable
                .selectAll()
                .where { AgencyTable.cityName eq cityName }
                .map { it[AgencyTable.agencyId] }
                .distinct()
                .singleOrNull()
                ?: "default"

            module.getRoutes().chunked(1000).forEach { chunk ->
                RouteTable.batchInsert(chunk, shouldReturnGeneratedValues = false) { r ->
                    this[RouteTable.routeId] = r.id
                    this[RouteTable.cityName] = cityName
                    this[RouteTable.agencyId] = r.agency ?: fallbackAgencyId
                    this[RouteTable.shortName] = r.shortName
                    this[RouteTable.longName] = r.longName
                    this[RouteTable.description] = r.description
                    this[RouteTable.type] = r.type
                    this[RouteTable.link] = r.link
                    this[RouteTable.color] = r.color
                    this[RouteTable.textColor] = r.textColor
                }
            }
        }
    }

    private fun importShapes(module: ParserInterface, cityName: String) {
        transaction {
            module.getShapes().chunked(5000).forEach { chunk ->
                StagingShapeTable.batchInsert(chunk, shouldReturnGeneratedValues = false) { s ->
                    this[StagingShapeTable.shapeId] = s.id
                    this[StagingShapeTable.sequence] = s.sequence
                    this[StagingShapeTable.cityName] = cityName
                    this[StagingShapeTable.latitude] = s.latitude
                    this[StagingShapeTable.longitude] = s.longitude
                    this[StagingShapeTable.distanceTraveled] = s.distanceTraveled
                }
            }


            val geometry = object : Expression<String>() {
                override fun toQueryBuilder(queryBuilder: QueryBuilder) {
                    queryBuilder.append("ST_MakeLine(ST_SetSRID(ST_MakePoint(")
                    queryBuilder.append(StagingShapeTable.longitude)
                    queryBuilder.append(", ")
                    queryBuilder.append(StagingShapeTable.latitude)
                    queryBuilder.append("), 4326) ORDER BY ")
                    queryBuilder.append(StagingShapeTable.sequence)
                    queryBuilder.append(")::geography")
                }
            }

            val query = StagingShapeTable
                .select(
                    StagingShapeTable.shapeId,
                    StagingShapeTable.cityName,
                    geometry
                )
                .where { StagingShapeTable.cityName eq cityName }
                .groupBy(
                    StagingShapeTable.shapeId,
                    StagingShapeTable.cityName
                )

            ShapeTable.insert(
                query,
                columns = listOf(
                    ShapeTable.shapeId,
                    ShapeTable.cityName,
                    ShapeTable.geometry
                )
            )

            StagingShapeTable.deleteWhere {
                StagingShapeTable.cityName eq cityName
            }
        }
    }

    // Below is a function that is generated by Gemini 3.8 Flash, i am not responsible for what the fuck does it do
    // and why is it 2x faster, but I ain't complaining. TODO: Rewrite someday to be handwritten and not ai generated
    private fun importStopTimes(module: ParserInterface, cityName: String) {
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

        transaction {
            val pgConn = (TransactionManager.current().connection.connection as java.sql.Connection)

            module.getStopTimes().chunked(5000).forEach { chunk ->
                val size = chunk.size
                val tripIds = Array(size) { chunk[it].tripId }
                val sequences = Array(size) { chunk[it].stopSequence }
                val cityNames = Array(size) { cityName }
                val arrivals = Array(size) { chunk[it].arrivalTime }
                val departures = Array(size) { chunk[it].departureTime }
                val stopIds = Array(size) { chunk[it].stopId }
                val headsigns = Array(size) { chunk[it].stopHeadsign }
                val pickupTypes = Array(size) { chunk[it].pickupType }
                val dropOffTypes = Array(size) { chunk[it].dropOffType }
                val distances = Array(size) { chunk[it].shapeDistanceTraveled }
                val timepoints = Array(size) { chunk[it].timepoint }

                pgConn.prepareStatement(sql).use { ps ->
                    ps.setArray(1, pgConn.createArrayOf("text", tripIds))
                    ps.setArray(2, pgConn.createArrayOf("int4", sequences))
                    ps.setArray(3, pgConn.createArrayOf("text", cityNames))
                    ps.setArray(4, pgConn.createArrayOf("text", arrivals))
                    ps.setArray(5, pgConn.createArrayOf("text", departures))
                    ps.setArray(6, pgConn.createArrayOf("text", stopIds))
                    ps.setArray(7, pgConn.createArrayOf("text", headsigns))
                    ps.setArray(8, pgConn.createArrayOf("int4", pickupTypes))
                    ps.setArray(9, pgConn.createArrayOf("int4", dropOffTypes))
                    ps.setArray(10, pgConn.createArrayOf("float8", distances))
                    ps.setArray(11, pgConn.createArrayOf("int4", timepoints))
                    ps.executeUpdate()
                }
            }
        }
    }

    private fun importTrips(module: ParserInterface, cityName: String) {
        transaction {
            module.getTrips().chunked(1000).forEach { chunk ->
                val referencedShapeIds = chunk
                    .mapNotNullTo(HashSet()) { it.shapeId?.takeIf { id -> id.isNotBlank() } }

                val validShapeIds = if (referencedShapeIds.isEmpty()) {
                    emptySet()
                } else {
                    ShapeTable
                        .select(ShapeTable.shapeId)
                        .where {
                            (ShapeTable.cityName eq cityName) and
                                    (ShapeTable.shapeId inList referencedShapeIds)
                        }
                        .mapTo(HashSet()) { it[ShapeTable.shapeId] }
                }

                TripTable.batchInsert(chunk, shouldReturnGeneratedValues = false) { t ->
                    this[TripTable.tripId] = t.id
                    this[TripTable.cityName] = cityName
                    this[TripTable.routeId] = t.routeId
                    this[TripTable.serviceId] = t.serviceId
                    this[TripTable.headsign] = t.headsign
                    this[TripTable.name] = t.name
                    this[TripTable.block] = t.block
                    this[TripTable.shapeId] = t.shapeId?.takeIf { it in validShapeIds }
                    this[TripTable.wheelchairAccessible] = t.wheelchairAccessible
                    this[TripTable.bikeAccessible] = t.bikeAccessible
                }
            }
        }
    }
}
