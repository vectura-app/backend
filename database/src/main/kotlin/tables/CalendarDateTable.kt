package com.github.vectura.backend.database.tables

import org.jetbrains.exposed.v1.core.Table
import org.jetbrains.exposed.v1.datetime.date

object CalendarDateTable : Table("calendar_dates") {
    val serviceId = varchar("service_id", 255)
    val date = date("date")
    val cityName = varchar("city_name", 255).references(CityTable.name).index()
    val exceptionType = integer("exception_type")

    override val primaryKey = PrimaryKey(serviceId, cityName, date)
}
