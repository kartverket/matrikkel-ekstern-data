package no.kartverket.serg.mock

import com.fasterxml.jackson.annotation.JsonInclude
import tools.jackson.core.util.DefaultIndenter
import tools.jackson.core.util.DefaultPrettyPrinter
import tools.jackson.databind.DeserializationFeature
import io.ktor.http.*
import io.ktor.serialization.jackson3.JacksonConverter
import io.ktor.serialization.jackson3.jackson
import io.ktor.server.application.*
import io.ktor.server.netty.*
import io.ktor.server.plugins.callid.*
import io.ktor.server.plugins.calllogging.*
import io.ktor.server.plugins.contentnegotiation.*
import io.ktor.server.plugins.cors.routing.*
import io.ktor.server.plugins.forwardedheaders.*
import io.ktor.server.response.*
import io.ktor.server.routing.*
import no.kartverket.heimdall.common.ktor.plugins.Metrics
import no.kartverket.heimdall.common.ktor.plugins.selftest.Selftest
import no.kartverket.heimdall.common.ktor.utils.KtorServer
import no.kartverket.serg.mock.infrastructure.ErrorHandler
import org.openapitools.client.infrastructure.Serializer
import org.slf4j.Logger
import org.slf4j.LoggerFactory
import org.slf4j.event.Level
import tools.jackson.databind.cfg.DateTimeFeature
import tools.jackson.module.kotlin.kotlinModule
import java.util.*

val logger: Logger = LoggerFactory.getLogger("serg-mock")

fun main() {
    val config = SergMockConfig.fromEnv()
    val store = MockDataStore(maxGenerateBatch = config.maxGenerateBatch)

    logger.info("Starting serg-mock on port {} with max batch {}", config.httpPort, config.maxGenerateBatch)

    KtorServer
        .create(Netty, port = config.httpPort) {
            configureSergMockApp(config = config, store = store)
        }.start(wait = true)
}

internal fun Application.configureSergMockApp(
    config: SergMockConfig = SergMockConfig.fromEnv(),
    store: MockDataStore = MockDataStore(maxGenerateBatch = config.maxGenerateBatch),
) {
    install(XForwardedHeaders)
    install(ErrorHandler)
    install(CORS) {
        anyHost()
        allowMethod(HttpMethod.Get)
        allowMethod(HttpMethod.Post)
        allowHeader(HttpHeaders.ContentType)
        allowHeader("Korrelasjonsid")
    }
    install(ContentNegotiation) {
        register(
            ContentType.Application.Json,
            JacksonConverter(
                objectMapper = Serializer.jacksonObjectMapper.rebuild()
                    .defaultPrettyPrinter(DefaultPrettyPrinter().apply {
                        indentArraysWith(DefaultPrettyPrinter.FixedSpaceIndenter.instance())
                        indentObjectsWith(DefaultIndenter("  ", "\n"))
                    })
                    .addModule(kotlinModule())
                    .build(),
                streamBody = true
            ),
        )
        jackson {
            findAndAddModules()
            .changeDefaultPropertyInclusion { it.withValueInclusion(JsonInclude.Include.NON_ABSENT) }
            .disable(DateTimeFeature.WRITE_DATES_AS_TIMESTAMPS)
            .disable(DeserializationFeature.FAIL_ON_UNKNOWN_PROPERTIES)        }
    }
    install(Metrics.Plugin)
    install(Selftest.Plugin)
    install(CallId) {
        generate { UUID.randomUUID().toString() }
        header(HttpHeaders.XCorrelationId)
        header("Korrelasjonsid")
    }
    install(CallLogging) {
        level = Level.INFO
        disableDefaultColors()
        mdc("correlationId") { it.callId }
    }

    routing {
        get("/") {
            call.respondRedirect("/admin")
        }

        registerAdminRoutes(store = store, maxGenerateBatch = config.maxGenerateBatch)

        registerSergRoutes(store = store)
        route("/v1") {
            registerSergRoutes(store = store)
        }
    }
}
