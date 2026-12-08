package com.github.vectura.backend.api

import com.github.vectura.backend.database.repositories.*
import io.ktor.http.*
import io.ktor.server.application.*
import io.ktor.server.response.*
import io.ktor.server.routing.*
import io.ktor.utils.io.*
import kotlinx.datetime.LocalDate
import org.koin.ktor.ext.inject

@OptIn(ExperimentalKtorApi::class)
fun Application.configureRouting() {
    val agencyRepository: AgencyRepository by inject()
    val stopRepository: StopRepository by inject()
    val routeRepository: RouteRepository by inject()
    val tripRepository: TripRepository by inject()
    val stopTimeRepository: StopTimeRepository by inject()
    val cityRepository: CityRepository by inject()

    routing {
        get("/") {
            call.respondText("Vectura API")
        }

        route("/api/v1") {
            get("cities") {
                val cities = cityRepository.findAll()
                call.respond(cities)
            }

            get("{city}/agencies") {
                val city = call.parameters["city"] ?: return@get call.respondText(
                    "Missing city parameter", status = HttpStatusCode.BadRequest
                )
                val agencies = agencyRepository.findByCity(city)
                call.respond(agencies)
            }

            get("{city}/stops") {
                val city = call.parameters["city"] ?: return@get call.respondText(
                    "Missing city parameter", status = HttpStatusCode.BadRequest
                )
                val stops = stopRepository.findByCity(city)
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
                val stops = stopRepository.findByBbox(city, minLon, minLat, maxLon, maxLat)
                call.respond(stops)
            }

            get("{city}/routes") {
                val city = call.parameters["city"] ?: return@get call.respondText(
                    "Missing city parameter", status = HttpStatusCode.BadRequest
                )
                val routes = routeRepository.findByCity(city)
                call.respond(routes)
            }

            get("{city}/stops/{stopId}/times") {
                val city = call.parameters["city"] ?: return@get call.respondText(
                    "Missing city parameter", status = HttpStatusCode.BadRequest
                )
                val stopId = call.parameters["stopId"] ?: return@get call.respondText(
                    "Missing stopId parameter", status = HttpStatusCode.BadRequest
                )
                val stopTimes = stopTimeRepository.findByCityAndStop(city, stopId)
                call.respond(stopTimes)
            }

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
                val stopTimes = stopTimeRepository.findByCityAndStopOnDate(city, stopId, date)
                call.respond(stopTimes)
            }

            get("{city}/stops/{stopId}/next") {
                val city = call.parameters["city"] ?: return@get call.respondText(
                    "Missing city parameter", status = HttpStatusCode.BadRequest
                )
                val stopId = call.parameters["stopId"] ?: return@get call.respondText(
                    "Missing stopId parameter", status = HttpStatusCode.BadRequest
                )
                val stopTimes = stopTimeRepository.findNextByCityAndStop(city, stopId)
                call.respond(stopTimes)
            }

            get("{city}/trips/{tripId}") {
                val city = call.parameters["city"] ?: return@get call.respondText(
                    "Missing city parameter", status = HttpStatusCode.BadRequest
                )
                val tripId = call.parameters["tripId"] ?: return@get call.respondText(
                    "Missing tripId parameter", status = HttpStatusCode.BadRequest
                )
                val trip = tripRepository.findByCityAndTrip(city, tripId)
                if (trip != null) {
                    val stopTimes = stopTimeRepository.findByCityAndTrip(city, tripId)
                    call.respond(trip.copy(stopTimes = stopTimes))
                } else {
                    call.respondText("Trip not found", status = HttpStatusCode.NotFound)
                }
            }
        }
    }
}
