package com.github.vectura.backend.database.tables

import org.jetbrains.exposed.v1.core.StringColumnType
import org.jetbrains.exposed.v1.core.Table

object ShapeTable : Table("shapes") {
    val shapeId = varchar("shape_id", 255)
    val cityName = varchar("city_name", 255).references(CityTable.name).index()
    val geometry = registerColumn("geom", object : StringColumnType() {
        override fun sqlType() = "GEOGRAPHY(LineString, 4326)"
    })
    override val primaryKey = PrimaryKey(shapeId, cityName)
}

object StagingShapeTable : Table("staging_shapes") {
    val shapeId = varchar("shape_id", 255)
    val sequence = integer("sequence")
    val cityName = varchar("city_name", 255).references(CityTable.name).index()
    val latitude = double("latitude")
    val longitude = double("longitude")
    val distanceTraveled = float("distance_traveled").nullable()

    override val primaryKey = PrimaryKey(shapeId, cityName, sequence)
}