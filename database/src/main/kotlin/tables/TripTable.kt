package com.github.vectura.backend.database.tables

import org.jetbrains.exposed.v1.core.Table

object TripTable : Table("trips") {
    val tripId = varchar("trip_id", 255)
    val cityName = varchar("city_name", 255).references(CityTable.name).index()
    val routeId = varchar("route_id", 255).index()
    val serviceId = varchar("service_id", 255)
    val headsign = varchar("headsign", 255).nullable()
    val name = varchar("name", 255).nullable()
    val block = varchar("block", 255).nullable()
    val shapeId = varchar("shape_id", 255).index().nullable()
    val wheelchairAccessible = integer("wheelchair_accessible").nullable()
    val bikeAccessible = integer("bike_accessible").nullable()

    // GTFS trip_id is only unique per feed, so the key is scoped to the city.
    override val primaryKey = PrimaryKey(tripId, cityName)

    init {
        // GTFS route_id is only unique per feed, so the reference is scoped to the city.
        foreignKey(
            cityName to RouteTable.cityName,
            routeId to RouteTable.routeId,
        )
        // GTFS shape_id is only unique per feed, so the reference is scoped to the city.
        // The importer nulls out shape_ids that don't exist in the feed's shapes, so
        // dangling references never violate this constraint.
        foreignKey(
            cityName to ShapeTable.cityName,
            shapeId to ShapeTable.shapeId,
        )

        // Resolving trips by service (calendar lookups) is city-scoped, so identical
        // service_ids in other cities never pollute the index scan.
        index("idx_trips_city_service", false, cityName, serviceId)
    }
}
