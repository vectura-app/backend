package com.github.vectura.backend.database.tables

import org.jetbrains.exposed.v1.core.StringColumnType
import org.jetbrains.exposed.v1.core.Table

object StopTable : Table("stops") {
    val stopId = varchar("stop_id", 255)
    val cityName = varchar("city_name", 255).references(CityTable.name).index()
    val code = varchar("code", 255).nullable()
    val name = varchar("name", 255)
    val description = varchar("description", 255).nullable()
    val link = varchar("link", 255).nullable()
    val point = registerColumn("point", object : StringColumnType() {
        override fun sqlType() = "GEOGRAPHY(Point, 4326)"
    })
    val zoneId = varchar("zone_id", 255).nullable()
    val type = integer("type").nullable()
    val parentStation = varchar("parent_station", 255).nullable()
    val wheelchairBoarding = integer("wheelchair_boarding").nullable()
    val platformCode = varchar("platform_code", 255).nullable()

    // GTFS stop_id is only unique per feed, so the key is scoped to the city.
    override val primaryKey = PrimaryKey(stopId, cityName)
}
