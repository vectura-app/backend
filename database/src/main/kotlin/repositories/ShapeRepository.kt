package com.github.vectura.backend.database.repositories

import com.github.vectura.backend.database.tables.ShapeTable
import com.github.vectura.backend.database.tables.StagingShapeTable
import com.github.vectura.backend.database.tables.TripTable
import com.github.vectura.backend.database.utils.dbQuery
import com.github.vectura.backend.database.utils.stAsGeoJson
import kotlinx.serialization.json.Json
import kotlinx.serialization.json.jsonObject
import com.github.vectura.backend.database.types.Shape as DatabaseShape
import com.github.vectura.backend.parser.types.Shape as ParserShape
import org.jetbrains.exposed.v1.core.ResultRow
import org.jetbrains.exposed.v1.core.Expression
import org.jetbrains.exposed.v1.core.QueryBuilder
import org.jetbrains.exposed.v1.core.JoinType
import org.jetbrains.exposed.v1.core.and
import org.jetbrains.exposed.v1.core.eq
import org.jetbrains.exposed.v1.jdbc.Database
import org.jetbrains.exposed.v1.jdbc.batchInsert
import org.jetbrains.exposed.v1.jdbc.deleteWhere
import org.jetbrains.exposed.v1.jdbc.insert
import org.jetbrains.exposed.v1.jdbc.select
import org.jetbrains.exposed.v1.jdbc.transactions.transaction

class ShapeRepository(private val db: Database) {
    private fun ResultRow.toShape() = DatabaseShape(
        shapeId = this[ShapeTable.shapeId],
        cityName = this[ShapeTable.cityName],
        geometry = Json.parseToJsonElement(this[stAsGeoJson(ShapeTable.geometry)]).jsonObject
    )

    suspend fun findByCity(cityName: String): List<DatabaseShape> = dbQuery(db) {
        ShapeTable
            .select(ShapeTable.shapeId, ShapeTable.cityName, stAsGeoJson(ShapeTable.geometry))
            .where { ShapeTable.cityName eq cityName }
            .map { it.toShape() }
    }

    suspend fun findByCityAndTrip(cityName: String, tripId: String): DatabaseShape? = dbQuery(db) {
        ShapeTable
            .join(
                TripTable,
                JoinType.INNER,
                additionalConstraint = {
                    (ShapeTable.cityName eq TripTable.cityName) and
                            (ShapeTable.shapeId eq TripTable.shapeId)
                }
            )
            .select(ShapeTable.shapeId, ShapeTable.cityName, stAsGeoJson(ShapeTable.geometry))
            .where { (TripTable.cityName eq cityName) and (TripTable.tripId eq tripId) }
            .singleOrNull()
            ?.toShape()
    }

    fun deleteAllByCity(cityName: String) = transaction(db) {
        StagingShapeTable.deleteWhere { StagingShapeTable.cityName eq cityName }
        ShapeTable.deleteWhere { ShapeTable.cityName eq cityName }
    }

    fun batchInsertChunk(cityName: String, chunk: List<ParserShape>) = transaction(db) {
        StagingShapeTable.batchInsert(chunk, shouldReturnGeneratedValues = false) { s ->
            this[StagingShapeTable.shapeId] = s.id
            this[StagingShapeTable.sequence] = s.sequence
            this[StagingShapeTable.cityName] = cityName
            this[StagingShapeTable.latitude] = s.latitude
            this[StagingShapeTable.longitude] = s.longitude
            this[StagingShapeTable.distanceTraveled] = s.distanceTraveled
        }
    }

    fun finishImport(cityName: String) = transaction(db) {
        val geometry = object : Expression<String>() {
            override fun toQueryBuilder(queryBuilder: QueryBuilder) {
                queryBuilder.append("ST_MakeLine(ST_SetSRID(ST_MakePoint(")
                queryBuilder.append(StagingShapeTable.longitude)
                queryBuilder.append(", ")
                queryBuilder.append(StagingShapeTable.latitude)
                queryBuilder.append("), 4326) ORDER BY ")
                queryBuilder.append(StagingShapeTable.sequence)
                queryBuilder.append(")::geography")
            }
        }

        val query = StagingShapeTable
            .select(StagingShapeTable.shapeId, StagingShapeTable.cityName, geometry)
            .where { StagingShapeTable.cityName eq cityName }
            .groupBy(StagingShapeTable.shapeId, StagingShapeTable.cityName)

        ShapeTable.insert(
            query,
            columns = listOf(ShapeTable.shapeId, ShapeTable.cityName, ShapeTable.geometry)
        )

        StagingShapeTable.deleteWhere { StagingShapeTable.cityName eq cityName }
    }
}
