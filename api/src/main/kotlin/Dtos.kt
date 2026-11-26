package com.github.vectura.backend.api

import com.github.vectura.backend.database.tables.*
import kotlinx.serialization.Serializable
import kotlinx.serialization.json.Json
import kotlinx.serialization.json.JsonArray
import kotlinx.serialization.json.JsonObject
import kotlinx.serialization.json.JsonPrimitive
import org.jetbrains.exposed.v1.core.ResultRow

@Serializable
data class CityDto(
    val id: Int,
    val name: String,
    val importedAt: String
) {
    companion object {
        fun fromQuery(row: ResultRow) = CityDto(
            id = row[CityTable.id],
            name = row[CityTable.name],
            importedAt = row[CityTable.importedAt]
        )
    }
}

@Serializable
data class AgencyDto(
    val agencyId: String,
    val city: String,
    val name: String,
    val url: String,
    val timezone: String,
    val lang: String?,
    val phone: String?,
    val fareUrl: String?,
    val email: String?
) {
    companion object {
        fun fromQuery(row: ResultRow) = AgencyDto(
            agencyId = row[AgencyTable.agencyId],
            city = row[AgencyTable.cityName],
            name = row[AgencyTable.name],
            url = row[AgencyTable.url],
            timezone = row[AgencyTable.timezone],
            lang = row[AgencyTable.lang],
            phone = row[AgencyTable.phone],
            fareUrl = row[AgencyTable.fareUrl],
            email = row[AgencyTable.email]
        )
    }
}

@Serializable
data class RouteDto(
    val routeId: String,
    val city: String,
    val shortName: String?,
    val longName: String?,
    val description: String?,
    val type: Int,
    val link: String?,
    val color: String?,
    val textColor: String?,
    val agency: AgencyDto?
) {
    companion object {
        fun fromQuery(row: ResultRow) = RouteDto(
            routeId = row[RouteTable.routeId],
            city = row[RouteTable.cityName],
            shortName = row[RouteTable.shortName],
            longName = row[RouteTable.longName],
            description = row[RouteTable.description],
            type = row[RouteTable.type],
            link = row[RouteTable.link],
            color = row[RouteTable.color],
            textColor = row[RouteTable.textColor],
            agency = AgencyDto(
                agencyId = row[AgencyTable.agencyId],
                city = row[AgencyTable.cityName],
                name = row[AgencyTable.name],
                url = row[AgencyTable.url],
                timezone = row[AgencyTable.timezone],
                lang = row[AgencyTable.lang],
                phone = row[AgencyTable.phone],
                fareUrl = row[AgencyTable.fareUrl],
                email = row[AgencyTable.email]
            )
        )
    }
}

@Serializable
data class StopDto(
    val stopId: String,
    val city: String,
    val code: String?,
    val name: String,
    val description: String?,
    val link: String?,
    val point: JsonObject,
    val zoneId: String?,
    val type: Int?,
    val parentStation: String?,
    val wheelchairBoarding: Int?,
    val platformCode: String?
) {
    companion object {
        private val json = Json { ignoreUnknownKeys = true }

        fun fromQuery(row: ResultRow) = StopDto(
            stopId = row[StopTable.stopId],
            city = row[StopTable.cityName],
            code = row[StopTable.code],
            name = row[StopTable.name],
            description = row[StopTable.description],
            link = row[StopTable.link],
            point = json.parseToJsonElement(row[StopTable.point]) as JsonObject,
            zoneId = row[StopTable.zoneId],
            type = row[StopTable.type],
            parentStation = row[StopTable.parentStation],
            wheelchairBoarding = row[StopTable.wheelchairBoarding],
            platformCode = row[StopTable.platformCode]
        )
    }
}

@Serializable
data class ShapeDto(
    val shapeId: String,
    val cityName: String,
    val geometry: JsonObject
) {
    companion object {
        fun fromQuery(row: ResultRow): ShapeDto? {
            val geom = row[ShapeTable.geometry] ?: return null
            return ShapeDto(
                shapeId = row[ShapeTable.shapeId],
                cityName = row[ShapeTable.cityName],
                geometry = parseWktGeometry(geom)
            )
        }

        private fun parseWktGeometry(wkt: String): JsonObject {
            val t = wkt.trim()
            return when {
                t.startsWith("LINESTRING") -> {
                    val coords = t.removePrefix("LINESTRING").trimStart('(').trimEnd(')')
                    val points = coords.split(",").map { pt ->
                        val (lon, lat) = pt.trim().split("\\s+".toRegex())
                        JsonArray(listOf(JsonPrimitive(lon.toDouble()), JsonPrimitive(lat.toDouble())))
                    }
                    JsonObject(mapOf(
                        "type" to JsonPrimitive("LineString"),
                        "coordinates" to JsonArray(points)
                    ))
                }
                t.startsWith("MULTILINESTRING") -> {
                    val inner = t.removePrefix("MULTILINESTRING").trimStart('(').trimEnd(')')
                    val lines = inner.split("\\),\\s*\\(".toRegex()).map { seg ->
                        val coords = seg.trimStart('(').trimEnd(')')
                        val points = coords.split(",").map { pt ->
                            val (lon, lat) = pt.trim().split("\\s+".toRegex())
                            JsonArray(listOf(JsonPrimitive(lon.toDouble()), JsonPrimitive(lat.toDouble())))
                        }
                        JsonArray(points)
                    }
                    JsonObject(mapOf(
                        "type" to JsonPrimitive("MultiLineString"),
                        "coordinates" to JsonArray(lines)
                    ))
                }
                else -> throw IllegalArgumentException("Unsupported geom type: ${t.take(30)}")
            }
        }
    }
}

@Serializable
data class StopTimeDto(
    val tripId: String,
    val city: String,
    val stopSequence: Int,
    val arrivalTime: String,
    val departureTime: String,
    val stopId: String,
    val stopHeadsign: String?,
    val pickupType: Int?,
    val dropOffType: Int?,
    val shapeDistanceTraveled: Float?,
    val timepoint: Int?
) {
    companion object {
        fun fromQuery(row: ResultRow) = StopTimeDto(
            tripId = row[StopTimeTable.tripId],
            city = row[StopTimeTable.cityName],
            stopSequence = row[StopTimeTable.stopSequence],
            arrivalTime = row[StopTimeTable.arrivalTime],
            departureTime = row[StopTimeTable.departureTime],
            stopId = row[StopTimeTable.stopId],
            stopHeadsign = row[StopTimeTable.stopHeadsign],
            pickupType = row[StopTimeTable.pickupType],
            dropOffType = row[StopTimeTable.dropOffType],
            shapeDistanceTraveled = row[StopTimeTable.shapeDistanceTraveled],
            timepoint = row[StopTimeTable.timepoint]
        )
    }
}

@Serializable
data class TripDto(
    val tripId: String,
    val city: String,
    val routeId: String,
    val serviceId: String,
    val headsign: String?,
    val name: String?,
    val block: String?,
    val shapeId: String?,
    val wheelchairAccessible: Int?,
    val bikeAccessible: Int?,
    val route: RouteDto?,
    val shape: ShapeDto?,
    val stopTimes: List<StopTimeDto> = emptyList()
) {
    companion object {
        fun fromQuery(row: ResultRow, stopTimes: List<StopTimeDto> = emptyList()) = TripDto(
            tripId = row[TripTable.tripId],
            city = row[TripTable.cityName],
            routeId = row[TripTable.routeId],
            serviceId = row[TripTable.serviceId],
            headsign = row[TripTable.headsign],
            name = row[TripTable.name],
            block = row[TripTable.block],
            shapeId = row[TripTable.shapeId],
            wheelchairAccessible = row[TripTable.wheelchairAccessible],
            bikeAccessible = row[TripTable.bikeAccessible],
            route = RouteDto(
                routeId = row[RouteTable.routeId],
                city = row[RouteTable.cityName],
                shortName = row[RouteTable.shortName],
                longName = row[RouteTable.longName],
                description = row[RouteTable.description],
                type = row[RouteTable.type],
                link = row[RouteTable.link],
                color = row[RouteTable.color],
                textColor = row[RouteTable.textColor],
                agency = AgencyDto(
                    agencyId = row[AgencyTable.agencyId],
                    city = row[AgencyTable.cityName],
                    name = row[AgencyTable.name],
                    url = row[AgencyTable.url],
                    timezone = row[AgencyTable.timezone],
                    lang = row[AgencyTable.lang],
                    phone = row[AgencyTable.phone],
                    fareUrl = row[AgencyTable.fareUrl],
                    email = row[AgencyTable.email]
                )
            ),
            shape = ShapeDto.fromQuery(row),
            stopTimes = stopTimes
        )
    }
}
