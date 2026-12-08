package com.github.vectura.backend.database.repositories

import com.github.vectura.backend.database.tables.RouteTable
import com.github.vectura.backend.database.utils.dbQuery
import org.jetbrains.exposed.v1.core.ResultRow
import org.jetbrains.exposed.v1.core.eq
import org.jetbrains.exposed.v1.jdbc.Database
import org.jetbrains.exposed.v1.jdbc.batchInsert
import org.jetbrains.exposed.v1.jdbc.deleteWhere
import org.jetbrains.exposed.v1.jdbc.selectAll
import org.jetbrains.exposed.v1.jdbc.transactions.transaction
import com.github.vectura.backend.database.types.Route as DatabaseRoute
import com.github.vectura.backend.parser.types.Route as ParserRoute

class RouteRepository(private val db: Database) {
    private fun ResultRow.toRoute() = DatabaseRoute(
        routeId = this[RouteTable.routeId],
        city = this[RouteTable.cityName],
        shortName = this[RouteTable.shortName],
        longName = this[RouteTable.longName],
        description = this[RouteTable.description],
        type = this[RouteTable.type],
        link = this[RouteTable.link],
        color = this[RouteTable.color],
        textColor = this[RouteTable.textColor],
        agency = this[RouteTable.agencyId]
    )

    fun batchInsertChunk(cityName: String, fallbackAgencyId: String, chunk: List<ParserRoute>) = transaction(db) {
        RouteTable.batchInsert(chunk, shouldReturnGeneratedValues = false) { r ->
            this[RouteTable.routeId] = r.id
            this[RouteTable.cityName] = cityName
            this[RouteTable.agencyId] = r.agency ?: fallbackAgencyId
            this[RouteTable.shortName] = r.shortName
            this[RouteTable.longName] = r.longName
            this[RouteTable.description] = r.description
            this[RouteTable.type] = r.type
            this[RouteTable.link] = r.link
            this[RouteTable.color] = r.color
            this[RouteTable.textColor] = r.textColor
        }
    }

    fun deleteAllByCity(cityName: String) = transaction(db) {
        RouteTable
            .deleteWhere { RouteTable.cityName eq cityName }
    }
    
    suspend fun findByCity(cityName: String): List<DatabaseRoute> = dbQuery(db) {
        RouteTable
            .selectAll()
            .where { RouteTable.cityName eq cityName }
            .map { it.toRoute() }
    }
}
