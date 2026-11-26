package com.github.vectura.backend.database.queries

import com.github.vectura.backend.database.config.DatabaseConfig
import com.github.vectura.backend.database.tables.AgencyTable
import com.github.vectura.backend.database.tables.RouteTable
import com.github.vectura.backend.database.tables.ShapeTable
import com.github.vectura.backend.database.tables.TripTable
import org.jetbrains.exposed.v1.core.JoinType
import org.jetbrains.exposed.v1.core.ResultRow
import org.jetbrains.exposed.v1.core.and
import org.jetbrains.exposed.v1.core.eq
import org.jetbrains.exposed.v1.jdbc.Database
import org.jetbrains.exposed.v1.jdbc.selectAll
import org.jetbrains.exposed.v1.jdbc.transactions.transaction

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
            .selectAll()
            .where {
                (TripTable.cityName eq cityName) and
                        (TripTable.tripId eq tripId)
            }
            .singleOrNull()
    }
