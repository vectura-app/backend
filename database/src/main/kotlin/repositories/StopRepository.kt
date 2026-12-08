package com.github.vectura.backend.database.repositories

import com.github.vectura.backend.database.tables.StopTable
import com.github.vectura.backend.database.utils.dbQuery
import com.github.vectura.backend.database.utils.geometryColumnType
import com.github.vectura.backend.database.utils.makePostGisEnvelope
import com.github.vectura.backend.database.utils.makePostGisPoint
import com.github.vectura.backend.database.utils.stAsGeoJson
import org.jetbrains.exposed.v1.core.BooleanColumnType
import org.jetbrains.exposed.v1.core.CustomOperator
import org.jetbrains.exposed.v1.core.Op
import com.github.vectura.backend.database.types.Stop as DatabaseStop
import com.github.vectura.backend.parser.types.Stop as ParserStop
import org.jetbrains.exposed.v1.core.ResultRow
import org.jetbrains.exposed.v1.core.and
import org.jetbrains.exposed.v1.core.castTo
import org.jetbrains.exposed.v1.core.eq
import org.jetbrains.exposed.v1.jdbc.Database
import org.jetbrains.exposed.v1.jdbc.batchInsert
import org.jetbrains.exposed.v1.jdbc.deleteWhere
import org.jetbrains.exposed.v1.jdbc.select
import org.jetbrains.exposed.v1.jdbc.transactions.transaction

class StopRepository(private val db: Database) {
    private fun ResultRow.toStop() = DatabaseStop(
        stopId = this[StopTable.stopId],
        city = this[StopTable.cityName],
        code = this[StopTable.code],
        name = this[StopTable.name],
        description = this[StopTable.description],
        link = this[StopTable.link],
        point = this[stAsGeoJson(StopTable.point)],
        zoneId = this[StopTable.zoneId],
        type = this[StopTable.type],
        parentStation = this[StopTable.parentStation],
        wheelchairBoarding = this[StopTable.wheelchairBoarding],
        platformCode = this[StopTable.platformCode]
    )

    suspend fun findByCity(cityName: String): List<DatabaseStop> = dbQuery(db) {
        StopTable
            .select(
                StopTable.stopId,
                StopTable.cityName,
                StopTable.code,
                StopTable.name,
                StopTable.description,
                StopTable.link,
                stAsGeoJson(StopTable.point),
                StopTable.zoneId,
                StopTable.type,
                StopTable.parentStation,
                StopTable.wheelchairBoarding,
                StopTable.platformCode
            )
            .where { StopTable.cityName eq cityName }
            .map { it.toStop() }
    }

    suspend fun findByBbox(cityName: String?, minLon: Double, minLat: Double, maxLon: Double, maxLat: Double): List<DatabaseStop> = dbQuery(db) {
        StopTable
            .select(
                StopTable.stopId,
                StopTable.cityName,
                StopTable.code,
                StopTable.name,
                StopTable.description,
                StopTable.link,
                stAsGeoJson(StopTable.point),
                StopTable.zoneId,
                StopTable.type,
                StopTable.parentStation,
                StopTable.wheelchairBoarding,
                StopTable.platformCode
            )
            .where {
                (if (!cityName.isNullOrBlank()) (StopTable.cityName eq cityName) else (Op.TRUE)) and
                CustomOperator(
                    "&&",
                    BooleanColumnType(),
                    StopTable.point.castTo(geometryColumnType),
                    makePostGisEnvelope(minLon, minLat, maxLon, maxLat)
                )
            }
            .map { it.toStop() }
    }

    fun deleteAllByCity(cityName: String) = transaction(db) {
        StopTable
            .deleteWhere { StopTable.cityName eq cityName }
    }

    fun batchInsertChunk(cityName: String, chunk: List<ParserStop>) = transaction(db) {
        StopTable.batchInsert(chunk, shouldReturnGeneratedValues = false) { s ->
            this[StopTable.stopId] = s.id
            this[StopTable.cityName] = cityName
            this[StopTable.code] = s.code
            this[StopTable.name] = s.name
            this[StopTable.description] = s.description
            this[StopTable.link] = s.link
            this[StopTable.point] = makePostGisPoint(s.lat, s.long)
            this[StopTable.zoneId] = s.zoneId
            this[StopTable.type] = s.type
            this[StopTable.parentStation] = s.parentStation
            this[StopTable.wheelchairBoarding] = s.wheelchairBoarding
            this[StopTable.platformCode] = s.platformCode
        }
    }
}
