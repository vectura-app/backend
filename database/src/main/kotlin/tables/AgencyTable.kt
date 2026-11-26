package com.github.vectura.backend.database.tables

import org.jetbrains.exposed.v1.core.Table

object AgencyTable : Table("agencies") {
    val agencyId = varchar("agency_id", 255)
    val cityName = varchar("city_name", 255).references(CityTable.name).index()
    val name = varchar("name", 255)
    val url = varchar("url", 255)
    val timezone = varchar("timezone", 255)
    val lang = varchar("lang", 255).nullable()
    val phone = varchar("phone", 255).nullable()
    val fareUrl = varchar("fare_url", 255).nullable()
    val email = varchar("email", 255).nullable()

    override val primaryKey = PrimaryKey(agencyId, cityName)
}
