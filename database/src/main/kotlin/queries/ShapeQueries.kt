package com.github.vectura.backend.database.queries

import com.github.vectura.backend.database.config.DatabaseConfig
import com.github.vectura.backend.database.tables.TripTable
import org.jetbrains.exposed.v1.core.and
import org.jetbrains.exposed.v1.core.eq
import org.jetbrains.exposed.v1.jdbc.Database
import org.jetbrains.exposed.v1.jdbc.selectAll
import org.jetbrains.exposed.v1.jdbc.transactions.transaction

/**
 * Returns the shape points for a given city and trip.
 * Resolves the shapeId via the trip, then returns all shape points for that shape.
 */
fun getShapeByCityForTrip(
    cityName: String,
    tripId: String,
    db: Database = DatabaseConfig.connect()
): String = transaction(db) {

    val trip = TripTable
        .selectAll()
        .where { (TripTable.cityName eq cityName) and (TripTable.tripId eq tripId) }
        .singleOrNull()
        ?: return@transaction ""

    val shapeId = trip[TripTable.shapeId] ?: return@transaction ""

    var geoJson = ""
    exec("""
          SELECT ST_AsGeoJSON(geom)
          FROM shapes
          WHERE shape_id = '$shapeId' AND city_name = '$cityName'
      """.trimIndent()
    ) { rs ->
        if (rs.next()) geoJson = rs.getString(1)
    }

    geoJson
}