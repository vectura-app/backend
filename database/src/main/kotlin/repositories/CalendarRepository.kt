package com.github.vectura.backend.database.repositories

import com.github.vectura.backend.database.tables.CalendarTable
import com.github.vectura.backend.database.utils.dbQuery
import com.github.vectura.backend.database.types.Calendar as DatabaseCalendar
import com.github.vectura.backend.parser.types.Calendar as ParserCalendar
import kotlinx.datetime.DayOfWeek
import kotlinx.datetime.LocalDate
import org.jetbrains.exposed.v1.core.ResultRow
import org.jetbrains.exposed.v1.core.and
import org.jetbrains.exposed.v1.core.eq
import org.jetbrains.exposed.v1.core.greaterEq
import org.jetbrains.exposed.v1.core.lessEq
import org.jetbrains.exposed.v1.jdbc.Database
import org.jetbrains.exposed.v1.jdbc.batchInsert
import org.jetbrains.exposed.v1.jdbc.deleteWhere
import org.jetbrains.exposed.v1.jdbc.selectAll
import org.jetbrains.exposed.v1.jdbc.transactions.transaction

class CalendarRepository(
    private val db: Database,
    private val calendarDateRepository: CalendarDateRepository
) {
    private fun ResultRow.toCalendar() = DatabaseCalendar(
        serviceId = this[CalendarTable.serviceId],
        city = this[CalendarTable.cityName],
        monday = this[CalendarTable.monday],
        tuesday = this[CalendarTable.tuesday],
        wednesday = this[CalendarTable.wednesday],
        thursday = this[CalendarTable.thursday],
        friday = this[CalendarTable.friday],
        saturday = this[CalendarTable.saturday],
        sunday = this[CalendarTable.sunday],
        startDate = this[CalendarTable.startDate],
        endDate = this[CalendarTable.endDate]
    )

    suspend fun findByCity(cityName: String): List<DatabaseCalendar> = dbQuery(db) {
        CalendarTable
            .selectAll()
            .where { CalendarTable.cityName eq cityName }
            .map { it.toCalendar() }
    }

    fun findActiveServiceIds(cityName: String, date: LocalDate): Set<String> = transaction(db) {
        val dayColumn = when (date.dayOfWeek) {
            DayOfWeek.MONDAY -> CalendarTable.monday
            DayOfWeek.TUESDAY -> CalendarTable.tuesday
            DayOfWeek.WEDNESDAY -> CalendarTable.wednesday
            DayOfWeek.THURSDAY -> CalendarTable.thursday
            DayOfWeek.FRIDAY -> CalendarTable.friday
            DayOfWeek.SATURDAY -> CalendarTable.saturday
            DayOfWeek.SUNDAY -> CalendarTable.sunday
        }

        val activeServiceIds = CalendarTable
            .selectAll()
            .where {
                (CalendarTable.cityName eq cityName) and
                        (dayColumn eq 1) and
                        (CalendarTable.startDate lessEq date) and
                        (CalendarTable.endDate greaterEq date)
            }
            .mapTo(HashSet()) { it[CalendarTable.serviceId] }

        calendarDateRepository.findByCityAndDate(cityName, date).forEach { exception ->
            when (exception.exceptionType) {
                1 -> activeServiceIds.add(exception.serviceId)
                2 -> activeServiceIds.remove(exception.serviceId)
            }
        }

        activeServiceIds
    }

    fun deleteAllByCity(cityName: String) = transaction(db) {
        CalendarTable
            .deleteWhere { CalendarTable.cityName eq cityName }
    }

    fun batchInsertChunk(cityName: String, chunk: List<ParserCalendar>) = transaction(db) {
        CalendarTable.batchInsert(chunk, shouldReturnGeneratedValues = false) { c ->
            this[CalendarTable.serviceId] = c.id
            this[CalendarTable.cityName] = cityName
            this[CalendarTable.monday] = c.monday
            this[CalendarTable.tuesday] = c.tuesday
            this[CalendarTable.wednesday] = c.wednesday
            this[CalendarTable.thursday] = c.thursday
            this[CalendarTable.friday] = c.friday
            this[CalendarTable.saturday] = c.saturday
            this[CalendarTable.sunday] = c.sunday
            this[CalendarTable.startDate] = c.startDate
            this[CalendarTable.endDate] = c.endDate
        }
    }
}
