package no.kartverket.matrikkel.sefraksync

import io.ktor.server.application.*
import io.ktor.server.netty.*
import kotlinx.coroutines.cancelAndJoin
import kotlinx.coroutines.launch
import kotlinx.coroutines.runBlocking
import no.kartverket.heimdall.common.ktor.plugins.Metrics
import no.kartverket.heimdall.common.ktor.plugins.selftest.Selftest
import no.kartverket.heimdall.common.ktor.utils.KtorServer
import org.slf4j.LoggerFactory

val logger = LoggerFactory.getLogger("sefrak-sync")

fun runApplication() {
    val config = Configuration()

    KtorServer
        .create(Netty, port = 8090) {
            install(Metrics.Plugin)
            install(Selftest.Plugin) {
                appname = "matrikkel-sefrak-sync"
                version = config.version
            }

            val services = createServices(config)

            val worker = if (config.dryRun) null else launch {
                startSefrakSyncJob(services)
            }

            monitor.subscribe(ApplicationStopping) {
                logger.info("Stopper services")
                runBlocking { worker?.cancelAndJoin() }
                services.close()
            }
        }.start(wait = true)
}
