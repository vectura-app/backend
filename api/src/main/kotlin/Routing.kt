package com.github.vectura.backend.api

import com.github.vectura.backend.database.queries.getAgenciesByCity
import com.github.vectura.backend.database.queries.getAllCities
import com.github.vectura.backend.database.queries.getRoutesByCity
import com.github.vectura.backend.database.queries.getShapeByCityForTrip
import com.github.vectura.backend.database.queries.getStopTimesByCityAndTrip
import com.github.vectura.backend.database.queries.getStopTimesByCityForStop
import com.github.vectura.backend.database.queries.getStopTimesByCityForStopOnDate
import com.github.vectura.backend.database.queries.getStopTimesByCityNext
import com.github.vectura.backend.database.queries.getStopsByBox
import com.github.vectura.backend.database.queries.getStopsByCity
import com.github.vectura.backend.database.queries.getTripByCityAndTrip
import io.ktor.http.*
import io.ktor.server.application.*
import io.ktor.server.response.*
import io.ktor.server.routing.*
import io.ktor.utils.io.ExperimentalKtorApi
import kotlinx.datetime.LocalDate


@OptIn(ExperimentalKtorApi::class)
fun Application.configureRouting() {
    routing {
        get("/") {
            call.respondText("Vectura API")
        }

        route("/api/v1") {
            get("cities") {
                val cities = getAllCities().map { CityDto.fromQuery(it) }
                call.respond(cities)
            }

            // ── Agencies ────────────────────────────────────────────────────
            get("{city}/agencies") {
                val city = call.parameters["city"] ?: return@get call.respondText(
                    "Missing city parameter", status = HttpStatusCode.BadRequest
                )
                val agencies = getAgenciesByCity(city).map { AgencyDto.fromQuery(it) }
                call.respond(agencies)
            }

            // ── Stops ───────────────────────────────────────────────────────
            get("{city}/stops") {
                val city = call.parameters["city"] ?: return@get call.respondText(
                    "Missing city parameter", status = HttpStatusCode.BadRequest
                )
                val stops = getStopsByCity(city).map { StopDto.fromQuery(it) }
                call.respond(stops)
            }

            get("{city}/stops/byBox") {
                val city = call.parameters["city"] ?: return@get call.respondText(
                    "Missing city parameter", status = HttpStatusCode.BadRequest
                )
                val minLon = call.request.queryParameters["minLon"]?.toDoubleOrNull()
                    ?: return@get call.respondText(
                        "Missing or invalid minLon", status = HttpStatusCode.BadRequest
                    )
                val minLat = call.request.queryParameters["minLat"]?.toDoubleOrNull()
                    ?: return@get call.respondText(
                        "Missing or invalid minLat", status = HttpStatusCode.BadRequest
                    )
                val maxLon = call.request.queryParameters["maxLon"]?.toDoubleOrNull()
                    ?: return@get call.respondText(
                        "Missing or invalid maxLon", status = HttpStatusCode.BadRequest
                    )
                val maxLat = call.request.queryParameters["maxLat"]?.toDoubleOrNull()
                    ?: return@get call.respondText(
                        "Missing or invalid maxLat", status = HttpStatusCode.BadRequest
                    )
                val stops = getStopsByBox(city, minLon, minLat, maxLon, maxLat).map { StopDto.fromQuery(it) }
                call.respond(stops)
            }

            // ── Routes (with agency info) ───────────────────────────────────
            get("{city}/routes") {
                val city = call.parameters["city"] ?: return@get call.respondText(
                    "Missing city parameter", status = HttpStatusCode.BadRequest
                )
                val routes = getRoutesByCity(city).map { RouteDto.fromQuery(it) }
                call.respond(routes)
            }

            // ── Stop times for a stop ───────────────────────────────────────
            get("{city}/stops/{stopId}/times") {
                val city = call.parameters["city"] ?: return@get call.respondText(
                    "Missing city parameter", status = HttpStatusCode.BadRequest
                )
                val stopId = call.parameters["stopId"] ?: return@get call.respondText(
                    "Missing stopId parameter", status = HttpStatusCode.BadRequest
                )
                val stopTimes = getStopTimesByCityForStop(city, stopId).map { StopTimeDto.fromQuery(it) }
                call.respond(stopTimes)
            }

            // ── Stop times for a stop on a specific date ────────────────────
            get("{city}/stops/{stopId}/times/{date}") {
                val city = call.parameters["city"] ?: return@get call.respondText(
                    "Missing city parameter", status = HttpStatusCode.BadRequest
                )
                val stopId = call.parameters["stopId"] ?: return@get call.respondText(
                    "Missing stopId parameter", status = HttpStatusCode.BadRequest
                )
                val dateStr = call.parameters["date"] ?: return@get call.respondText(
                    "Missing date parameter", status = HttpStatusCode.BadRequest
                )
                val date = try {
                    LocalDate.parse(dateStr)
                } catch (e: Exception) {
                    return@get call.respondText(
                        "Invalid date format, expected yyyy-MM-dd",
                        status = HttpStatusCode.BadRequest
                    )
                }
                val stopTimes = getStopTimesByCityForStopOnDate(city, stopId, date).map { StopTimeDto.fromQuery(it) }
                call.respond(stopTimes)
            }

            // ── Next departures for today ───────────────────────────────────
            get("{city}/stops/{stopId}/next") {
                val city = call.parameters["city"] ?: return@get call.respondText(
                    "Missing city parameter", status = HttpStatusCode.BadRequest
                )
                val stopId = call.parameters["stopId"] ?: return@get call.respondText(
                    "Missing stopId parameter", status = HttpStatusCode.BadRequest
                )
                val stopTimes = getStopTimesByCityNext(city, stopId).map { StopTimeDto.fromQuery(it) }
                call.respond(stopTimes)
            }

            // ── Trip by ID (with route, agency, shape & stop times) ──────────
            get("{city}/trips/{tripId}") {
                val city = call.parameters["city"] ?: return@get call.respondText(
                    "Missing city parameter", status = HttpStatusCode.BadRequest
                )
                val tripId = call.parameters["tripId"] ?: return@get call.respondText(
                    "Missing tripId parameter", status = HttpStatusCode.BadRequest
                )
                val trip = getTripByCityAndTrip(city, tripId)
                if (trip != null) {
                    val stopTimes = getStopTimesByCityAndTrip(city, tripId)
                        .map { StopTimeDto.fromQuery(it) }
                    call.respond(TripDto.fromQuery(trip, stopTimes))
                } else {
                    call.respondText("Trip not found", status = HttpStatusCode.NotFound)
                }
            }

            // ── Shapes for a trip ───────────────────────────────────────────
            get("{city}/trips/{tripId}/shape") {
                val city = call.parameters["city"] ?: return@get call.respondText(
                    "Missing city parameter", status = HttpStatusCode.BadRequest
                )
                val tripId = call.parameters["tripId"] ?: return@get call.respondText(
                    "Missing tripId parameter", status = HttpStatusCode.BadRequest
                )
                val shape = getShapeByCityForTrip(city, tripId)
                call.respond(shape)
            }
        }
    }
}
