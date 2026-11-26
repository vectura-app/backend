package com.github.vectura.backend.database.tables

import org.jetbrains.exposed.v1.core.Table

object CityTable : Table("cities") {
    val id = integer("id").autoIncrement()
    val name = varchar("name", 255).uniqueIndex()
    val importedAt = varchar("imported_at", 255)

    override val primaryKey = PrimaryKey(id)
}
