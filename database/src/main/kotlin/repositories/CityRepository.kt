package com.github.vectura.backend.database.repositories

import com.github.vectura.backend.database.tables.CityTable
import com.github.vectura.backend.database.types.City
import com.github.vectura.backend.database.utils.dbQuery
import org.jetbrains.exposed.v1.core.ResultRow
import org.jetbrains.exposed.v1.core.eq
import org.jetbrains.exposed.v1.jdbc.Database
import org.jetbrains.exposed.v1.jdbc.selectAll
import org.jetbrains.exposed.v1.jdbc.transactions.transaction
import org.jetbrains.exposed.v1.jdbc.upsert
import java.time.Instant

class CityRepository(private val db: Database) {
    private fun ResultRow.toCity() = City(
        id = this[CityTable.id],
        name = this[CityTable.name],
        importedAt = this[CityTable.importedAt]
    )

    suspend fun findAll(): List<City> = dbQuery(db) {
        CityTable.selectAll().map { it.toCity() }
    }

    fun exists(name: String): Boolean = transaction(db) {
        CityTable.selectAll().where { CityTable.name eq name }.any()
    }

    fun upsert(name: String) = transaction(db) {
        CityTable.upsert(CityTable.name) {
            it[CityTable.name] = name
            it[CityTable.importedAt] = Instant.now().toString()
        }
    }
}
