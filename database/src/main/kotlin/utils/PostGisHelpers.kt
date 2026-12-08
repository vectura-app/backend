package com.github.vectura.backend.database.utils

import org.jetbrains.exposed.v1.core.CustomFunction
import org.jetbrains.exposed.v1.core.Expression
import org.jetbrains.exposed.v1.core.StringColumnType
import org.jetbrains.exposed.v1.core.TextColumnType
import org.jetbrains.exposed.v1.core.doubleParam
import org.jetbrains.exposed.v1.core.intParam

val geometryColumnType = object : StringColumnType() {
    override fun sqlType() = "GEOMETRY"
}

val pointColumnType = object : StringColumnType() {
    override fun sqlType() = "GEOMETRY(Point, 4326)"
}

fun makePostGisPoint(lat: Double, long: Double) = CustomFunction(
    "ST_SetSRID",
    pointColumnType,
    CustomFunction(
        "ST_MakePoint",
        pointColumnType,
        doubleParam(long),
        doubleParam(lat)
    ),
    intParam(4326)
)

fun makePostGisEnvelope(minLon: Double, minLat: Double, maxLon: Double, maxLat: Double) = CustomFunction(
    "ST_MakeEnvelope",
    geometryColumnType,
    doubleParam(minLon),
    doubleParam(minLat),
    doubleParam(maxLon),
    doubleParam(maxLat),
    intParam(4326)
)

fun stAsGeoJson(expr: Expression<*>): CustomFunction<String> = CustomFunction(
    "ST_AsGeoJSON",
    TextColumnType(),
    expr
)
