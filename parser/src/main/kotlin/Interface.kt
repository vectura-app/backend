package com.github.vectura.backend.parser

import com.github.vectura.backend.parser.types.Agency
import com.github.vectura.backend.parser.types.Calendar
import com.github.vectura.backend.parser.types.CalendarDate
import com.github.vectura.backend.parser.types.Route
import com.github.vectura.backend.parser.types.Shape
import com.github.vectura.backend.parser.types.Stop
import com.github.vectura.backend.parser.types.StopTime
import com.github.vectura.backend.parser.types.Trip
import java.io.OutputStream

interface ParserInterface {
    fun configureModule(configurator: Configurator)
    fun cleanUp()

    fun getAgencies(): Sequence<Agency>
    fun getCalendars(): Sequence<Calendar>
    fun getCalendarDates(): Sequence<CalendarDate>
    fun getStops(): Sequence<Stop>
    fun getRoutes(): Sequence<Route>
    fun getShapes(): Sequence<Shape>
    fun getStopTimes(): Sequence<StopTime>
    fun getTrips(): Sequence<Trip>
}