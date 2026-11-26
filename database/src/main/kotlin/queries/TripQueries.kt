package com.github.vectura.backend.database.queries

import com.github.vectura.backend.database.config.DatabaseConfig
import com.github.vectura.backend.database.tables.AgencyTable
import com.github.vectura.backend.database.tables.RouteTable
import com.github.vectura.backend.database.tables.ShapeTable
import com.github.vectura.backend.database.tables.TripTable
import org.jetbrains.exposed.v1.core.JoinType
import org.jetbrains.exposed.v1.core.ResultRow
import org.jetbrains.exposed.v1.core.CustomFunction
import org.jetbrains.exposed.v1.core.TextColumnType
import org.jetbrains.exposed.v1.core.and
import org.jetbrains.exposed.v1.core.eq
import org.jetbrains.exposed.v1.jdbc.Database
import org.jetbrains.exposed.v1.jdbc.select
import org.jetbrains.exposed.v1.jdbc.transactions.transaction

// Convert PostGIS geography in SQL instead of passing driver-specific hex EWKB to the API.
val tripShapeGeoJson = CustomFunction<String>("ST_AsGeoJSON", TextColumnType(), ShapeTable.geometry)

/**
 * Returns a specific trip by city and trip ID, joined with its route, agency, and shape.
 */
fun getTripByCityAndTrip(
    cityName: String,
    tripId: String,
    db: Database = DatabaseConfig.connect()
): ResultRow? =
    transaction(db) {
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
                AgencyTable,
                JoinType.INNER,
                additionalConstraint = {
                    (RouteTable.cityName eq AgencyTable.cityName) and
                            (RouteTable.agencyId eq AgencyTable.agencyId)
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
            .select(TripTable.columns + RouteTable.columns + AgencyTable.columns + ShapeTable.columns + tripShapeGeoJson)
            .where {
                (TripTable.cityName eq cityName) and
                        (TripTable.tripId eq tripId)
            }
            .singleOrNull()
    }
