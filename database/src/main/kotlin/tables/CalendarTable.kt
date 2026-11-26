package com.github.vectura.backend.database.tables

import org.jetbrains.exposed.v1.core.Table
import org.jetbrains.exposed.v1.datetime.date

object CalendarTable : Table("calendars") {
    val serviceId = varchar("service_id", 255)
    val cityName = varchar("city_name", 255).references(CityTable.name).index()
    val monday = integer("monday")
    val tuesday = integer("tuesday")
    val wednesday = integer("wednesday")
    val thursday = integer("thursday")
    val friday = integer("friday")
    val saturday = integer("saturday")
    val sunday = integer("sunday")
    val startDate = date("start_date")
    val endDate = date("end_date")

    override val primaryKey = PrimaryKey(serviceId, cityName)
}
