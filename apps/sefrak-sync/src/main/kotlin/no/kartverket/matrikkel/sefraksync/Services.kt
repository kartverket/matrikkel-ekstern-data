package no.kartverket.matrikkel.sefraksync

import io.ktor.server.application.Application

class Services(
    val config: Configuration,
) : AutoCloseable {
    override fun close() {}
}

fun Application.createServices(config: Configuration): Services = Services(config = config)
