package com.github.vectura.backend.api

import io.ktor.http.ContentType
import io.ktor.openapi.OpenApiDoc
import io.ktor.openapi.OpenApiInfo
import io.ktor.server.application.Application
import io.ktor.server.plugins.swagger.swaggerUI
import io.ktor.server.response.respondText
import io.ktor.server.routing.get
import io.ktor.server.routing.routing
import io.ktor.server.routing.routingRoot
import io.ktor.server.routing.openapi.OpenApiDocSource
import io.ktor.server.routing.openapi.hide
import io.ktor.server.routing.openapi.plus
import io.ktor.utils.io.ExperimentalKtorApi
import kotlinx.serialization.json.Json

private fun apiInfo() = OpenApiInfo("Vectura API", "v1")

/** Builds the contract from the live route tree and serialization descriptors. */
fun Application.generatedOpenApi(): OpenApiDoc =
    OpenApiDoc(info = apiInfo()) + routingRoot.descendants()

@OptIn(ExperimentalKtorApi::class)
fun Application.configureDocumentation() {
    routing {
        get("/openapi.json") {
            call.respondText(Json.encodeToString(call.application.generatedOpenApi()), ContentType.Application.Json)
        }.hide()

        swaggerUI("/swagger") {
            info = apiInfo()
            remotePath = "openapi.json"
            deepLinking = true
            source = OpenApiDocSource.Routing(ContentType.Application.Json)
        }
    }
}
