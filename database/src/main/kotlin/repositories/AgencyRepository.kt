package com.github.vectura.backend.database.repositories

import com.github.vectura.backend.database.types.Agency as DatabaseAgency
import com.github.vectura.backend.parser.types.Agency as ParserAgency
import com.github.vectura.backend.database.tables.AgencyTable
import com.github.vectura.backend.database.utils.dbQuery
import org.jetbrains.exposed.v1.core.ResultRow
import org.jetbrains.exposed.v1.core.eq
import org.jetbrains.exposed.v1.jdbc.Database
import org.jetbrains.exposed.v1.jdbc.batchInsert
import org.jetbrains.exposed.v1.jdbc.deleteWhere
import org.jetbrains.exposed.v1.jdbc.selectAll
import org.jetbrains.exposed.v1.jdbc.transactions.transaction

class AgencyRepository(private val db: Database) {
    private fun ResultRow.toAgency() = DatabaseAgency(
        agencyId = this[AgencyTable.agencyId],
        city = this[AgencyTable.cityName],
        name = this[AgencyTable.name],
        url = this[AgencyTable.url],
        timezone = this[AgencyTable.timezone],
        lang = this[AgencyTable.lang],
        phone = this[AgencyTable.phone],
        fareUrl = this[AgencyTable.fareUrl],
        email = this[AgencyTable.email],
    )

    suspend fun findByCity(cityName: String): List<DatabaseAgency> = dbQuery(db) {
        AgencyTable
            .selectAll()
            .where { AgencyTable.cityName eq cityName }
            .map { it.toAgency() }
    }

    fun deleteAllByCity(cityName: String) = transaction(db) {
        AgencyTable
            .deleteWhere { AgencyTable.cityName eq cityName }
    }

    fun batchInsertChunk(cityName: String, chunk: List<ParserAgency>) = transaction(db) {
        AgencyTable.batchInsert(chunk, shouldReturnGeneratedValues = false) { a ->
            this[AgencyTable.agencyId] = a.id ?: "default"
            this[AgencyTable.cityName] = cityName
            this[AgencyTable.name] = a.name
            this[AgencyTable.url] = a.url
            this[AgencyTable.timezone] = a.timezone
            this[AgencyTable.lang] = a.lang
            this[AgencyTable.phone] = a.phone
            this[AgencyTable.fareUrl] = a.fareUrl
            this[AgencyTable.email] = a.email
        }
    }

    fun findFallbackAgency(cityName: String) = transaction(db) {
        AgencyTable
            .selectAll()
            .where { AgencyTable.cityName eq cityName }
            .map { it[AgencyTable.agencyId] }
            .distinct()
            .singleOrNull()
            ?: "default"
    }
}
