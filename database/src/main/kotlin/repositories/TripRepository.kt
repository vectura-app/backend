package com.github.vectura.backend.database.repositories

import com.github.vectura.backend.database.tables.RouteTable
import com.github.vectura.backend.database.tables.ShapeTable
import com.github.vectura.backend.database.tables.TripTable
import com.github.vectura.backend.database.types.Route
import com.github.vectura.backend.database.types.Shape
import com.github.vectura.backend.database.utils.dbQuery
import com.github.vectura.backend.database.utils.stAsGeoJson
import kotlinx.serialization.json.Json
import kotlinx.serialization.json.jsonObject
import org.jetbrains.exposed.v1.core.JoinType
import org.jetbrains.exposed.v1.core.ResultRow
import org.jetbrains.exposed.v1.core.and
import org.jetbrains.exposed.v1.core.eq
import org.jetbrains.exposed.v1.core.inList
import org.jetbrains.exposed.v1.jdbc.Database
import org.jetbrains.exposed.v1.jdbc.batchInsert
import org.jetbrains.exposed.v1.jdbc.deleteWhere
import org.jetbrains.exposed.v1.jdbc.select
import org.jetbrains.exposed.v1.jdbc.transactions.transaction
import com.github.vectura.backend.database.types.Trip as DatabaseTrip
import com.github.vectura.backend.parser.types.Trip as ParserTrip

class TripRepository(private val db: Database) {
    private fun ResultRow.toTrip() = DatabaseTrip(
        tripId = this[TripTable.tripId],
        city = this[TripTable.cityName],
        routeId = this[TripTable.routeId],
        serviceId = this[TripTable.serviceId],
        headsign = this[TripTable.headsign],
        name = this[TripTable.name],
        block = this[TripTable.block],
        shapeId = this[TripTable.shapeId],
        wheelchairAccessible = this[TripTable.wheelchairAccessible],
        bikeAccessible = this[TripTable.bikeAccessible],
        route = Route(
            routeId = this[RouteTable.routeId],
            city = this[RouteTable.cityName],
            shortName = this[RouteTable.shortName],
            longName = this[RouteTable.longName],
            description = this[RouteTable.description],
            type = this[RouteTable.type],
            link = this[RouteTable.link],
            color = this[RouteTable.color],
            textColor = this[RouteTable.textColor],
            agency = this[RouteTable.agencyId]
        ),
        shape = getOrNull(ShapeTable.shapeId)?.let { shapeId ->
            Shape(
                shapeId = shapeId,
                cityName = this[ShapeTable.cityName],
                geometry = Json.parseToJsonElement(this[stAsGeoJson(ShapeTable.geometry)]).jsonObject
            )
        }
    )

    suspend fun findByCityAndTrip(cityName: String, tripId: String): DatabaseTrip? = dbQuery(db) {
        TripTable
            .join(
                RouteTable,
                JoinType.INNER,
                additionalConstraint = {
                    (TripTable.cityName eq RouteTable.cityName) and
                            (TripTable.routeId eq RouteTable.routeId)
                }
            )
            .join(
                ShapeTable,
                JoinType.LEFT,
                additionalConstraint = {
                    (TripTable.cityName eq ShapeTable.cityName) and
                            (TripTable.shapeId eq ShapeTable.shapeId)
                }
            )
            .select(TripTable.columns + RouteTable.columns + listOf(
                ShapeTable.shapeId, ShapeTable.cityName, stAsGeoJson(ShapeTable.geometry)
            ))
            .where { (TripTable.cityName eq cityName) and (TripTable.tripId eq tripId) }
            .singleOrNull()
            ?.toTrip()
    }

    fun deleteAllByCity(cityName: String) = transaction(db) {
        TripTable.deleteWhere { TripTable.cityName eq cityName }
    }

    fun batchInsertChunk(cityName: String, chunk: List<ParserTrip>) = transaction(db) {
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
