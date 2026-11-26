package com.github.vectura.backend.database.tables

import org.jetbrains.exposed.v1.core.Table

object StopTimeTable : Table("stop_times") {
    val tripId = varchar("trip_id", 255)
    val stopSequence = integer("stop_sequence")
    val cityName = varchar("city_name", 255).references(CityTable.name)
    val arrivalTime = varchar("arrival_time", 255)
    val departureTime = varchar("departure_time", 255)
    val stopId = varchar("stop_id", 255)
    val stopHeadsign = varchar("stop_headsign", 255).nullable()
    val pickupType = integer("pickup_type").nullable()
    val dropOffType = integer("drop_off_type").nullable()
    val shapeDistanceTraveled = float("shape_distance_traveled").nullable()
    val timepoint = integer("timepoint").nullable()

    // GTFS trip_id is only unique per feed, so the key is scoped to the city.
    override val primaryKey = PrimaryKey(tripId, cityName, stopSequence)

    init {
        // GTFS trip_id is only unique per feed, so the reference is scoped to the city.
        foreignKey(
            cityName to TripTable.cityName,
            tripId to TripTable.tripId,
        )
        // GTFS stop_id is only unique per feed, so the reference is scoped to the city.
        foreignKey(
            cityName to StopTable.cityName,
            stopId to StopTable.stopId,
        )

        // Per-stop lookups (stop times by stop / next departures): city-scoped so
        // identical stop_ids in other cities never pollute the index scan, and the
        // departure_time column serves the "next departures" ordering without a sort.
        index("idx_stop_times_city_stop_departure", false, cityName, stopId, departureTime)
        // Per-trip lookups (stop times by trip) and city-scoped deletes.
        index("idx_stop_times_city_trip", false, cityName, tripId)
    }
}
