package com.github.vectura.backend.database.tables

import org.jetbrains.exposed.v1.core.Table

object RouteTable : Table("routes") {
    val routeId = varchar("route_id", 255)
    val cityName = varchar("city_name", 255).references(CityTable.name).index()
    val agencyId = varchar("agency_id", 255).index()
    val shortName = varchar("short_name", 255).nullable()
    val longName = varchar("long_name", 255).nullable()
    val description = varchar("description", 255).nullable()
    val type = integer("type")
    val link = varchar("link", 255).nullable()
    val color = varchar("color", 255).nullable()
    val textColor = varchar("text_color", 255).nullable()

    // GTFS route_id is only unique per feed, so the key is scoped to the city.
    override val primaryKey = PrimaryKey(routeId, cityName)

    init {
        // GTFS agency_id is only unique per feed, so the reference is scoped to the city.
        foreignKey(
            cityName to AgencyTable.cityName,
            agencyId to AgencyTable.agencyId,
        )
    }
}
