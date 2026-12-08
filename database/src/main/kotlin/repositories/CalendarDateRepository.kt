package com.github.vectura.backend.database.repositories

import com.github.vectura.backend.database.tables.CalendarDateTable
import com.github.vectura.backend.database.utils.dbQuery
import com.github.vectura.backend.database.types.CalendarDate as DatabaseCalendarDate
import com.github.vectura.backend.parser.types.CalendarDate as ParserCalendarDate
import kotlinx.datetime.LocalDate
import org.jetbrains.exposed.v1.core.ResultRow
import org.jetbrains.exposed.v1.core.and
import org.jetbrains.exposed.v1.core.eq
import org.jetbrains.exposed.v1.jdbc.Database
import org.jetbrains.exposed.v1.jdbc.batchInsert
import org.jetbrains.exposed.v1.jdbc.deleteWhere
import org.jetbrains.exposed.v1.jdbc.selectAll
import org.jetbrains.exposed.v1.jdbc.transactions.transaction

class CalendarDateRepository(private val db: Database) {
    private fun ResultRow.toCalendarDate() = DatabaseCalendarDate(
        serviceId = this[CalendarDateTable.serviceId],
        city = this[CalendarDateTable.cityName],
        date = this[CalendarDateTable.date],
        exceptionType = this[CalendarDateTable.exceptionType]
    )

    suspend fun findByCity(cityName: String): List<DatabaseCalendarDate> = dbQuery(db) {
        CalendarDateTable
            .selectAll()
            .where { CalendarDateTable.cityName eq cityName }
            .map { it.toCalendarDate() }
    }

    fun findByCityAndDate(cityName: String, date: LocalDate): List<DatabaseCalendarDate> = transaction(db) {
        CalendarDateTable
            .selectAll()
            .where { (CalendarDateTable.cityName eq cityName) and (CalendarDateTable.date eq date) }
            .map { it.toCalendarDate() }
    }

    fun deleteAllByCity(cityName: String) = transaction(db) {
        CalendarDateTable
            .deleteWhere { CalendarDateTable.cityName eq cityName }
    }

    fun batchInsertChunk(cityName: String, chunk: List<ParserCalendarDate>) = transaction(db) {
        CalendarDateTable.batchInsert(chunk, shouldReturnGeneratedValues = false) { cd ->
            this[CalendarDateTable.serviceId] = cd.id
            this[CalendarDateTable.date] = cd.date
            this[CalendarDateTable.cityName] = cityName
            this[CalendarDateTable.exceptionType] = cd.type
        }
    }
}
