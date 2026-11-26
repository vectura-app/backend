package com.github.vectura.backend.database.queries

import com.github.vectura.backend.database.config.DatabaseConfig
import com.github.vectura.backend.database.tables.StopTable
import org.jetbrains.exposed.v1.core.ResultRow
import org.jetbrains.exposed.v1.jdbc.Database
import org.jetbrains.exposed.v1.jdbc.transactions.transaction

fun getStopsByCity(cityName: String, db: Database = DatabaseConfig.connect()): List<ResultRow> =
    transaction(db) {
        val rows = mutableListOf<ResultRow>()
        exec("""
            SELECT stop_id, city_name, code, name, description, link,
                   ST_AsGeoJSON(point) AS point,
                   zone_id, type, parent_station, wheelchair_boarding, platform_code
            FROM stops
            WHERE city_name = '$cityName'
        """.trimIndent()
        ) { rs ->
            while (rs.next()) {
                rows.add(mapRow(rs))
            }
        }
        rows
    }

fun getStopsByBox(
    cityName: String,
    minLon: Double,
    minLat: Double,
    maxLon: Double,
    maxLat: Double,
    db: Database = DatabaseConfig.connect()
): List<ResultRow> =
    transaction(db) {
        val rows = mutableListOf<ResultRow>()
        exec("""
            SELECT stop_id, city_name, code, name, description, link,
                   ST_AsGeoJSON(point) AS point,
                   zone_id, type, parent_station, wheelchair_boarding, platform_code
            FROM stops
            WHERE city_name = '$cityName'
              AND point::geometry && ST_MakeEnvelope($minLon, $minLat, $maxLon, $maxLat, 4326)
        """.trimIndent()
        ) { rs ->
            while (rs.next()) {
                rows.add(mapRow(rs))
            }
        }
        rows
    }

private fun mapRow(rs: java.sql.ResultSet) =
    ResultRow.createAndFillValues(
        mapOf(
            StopTable.stopId to rs.getString("stop_id"),
            StopTable.cityName to rs.getString("city_name"),
            StopTable.code to rs.getString("code"),
            StopTable.name to rs.getString("name"),
            StopTable.description to rs.getString("description"),
            StopTable.link to rs.getString("link"),
            StopTable.point to rs.getString("point"),
            StopTable.zoneId to rs.getObject("zone_id"),
            StopTable.type to (rs.getObject("type") as? Int),
            StopTable.parentStation to rs.getString("parent_station"),
            StopTable.wheelchairBoarding to (rs.getObject("wheelchair_boarding") as? Int),
            StopTable.platformCode to rs.getString("platform_code")
        )
    )