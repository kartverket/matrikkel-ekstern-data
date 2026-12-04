package no.kartverket.matrikkel.brregsync

import kotlinx.coroutines.*
import no.kartverket.matrikkel.concurrency.mapInParallell
import no.kartverket.matrikkel.kafkaclient.ProducerRecord
import no.kartverket.matrikkel.resilience.retry
import kotlin.time.Duration
import kotlin.time.Duration.Companion.seconds
import kotlin.time.times

fun CoroutineScope.startEnhetOppdateringJob(services: Services): Job {
    return launchJob("henting av oppdatering for enheter") {
        val sekvensnummer = requireNotNull(services.offsetSync.getValue(ENHET_OFFSET)) {
            "Sekvenummer for enhet kan ikke være null"
        }

        val (oppdateringer, harFlere) = services.brregService.hentOppdateringerForEnheter(sekvensnummer + 1)
        val pendingSends = oppdateringer.map {
            services.hendelseProducer.send(
                ProducerRecord(
                    key = it.organisasjonsnr,
                    value = it
                )
            )
        }

        withTimeout(10.seconds) {
            pendingSends.awaitAll()
        }

        if (oppdateringer.isNotEmpty()) {
            services.offsetSync.setValue(ENHET_OFFSET, oppdateringer.last().oppdateringsId)
        }
        logger.info("Publiserte ${oppdateringer.size} hendelser for enheter")

        when (harFlere) {
            true -> JobStatus.RERUN_AT_ONCE
            false -> JobStatus.WAIT
        }
    }
}

fun CoroutineScope.startUnderenhetOppdateringJob(services: Services): Job {
    return launchJob("henting av oppdatering for underenheter") {
        val sekvensnummer = requireNotNull(services.offsetSync.getValue(UNDERENHET_OFFSET)) {
            "Sekvenummer for underenhet kan ikke være null"
        }
        val (oppdateringer, harFlere) = services.brregService.hentOppdateringerForUnderenheter(sekvensnummer + 1)

        val pendingSends = oppdateringer.map {
            services.hendelseProducer.send(
                ProducerRecord(
                    key = it.organisasjonsnr,
                    value = it
                )
            )
        }

        withTimeout(10.seconds) {
            pendingSends.awaitAll()
        }

        if (oppdateringer.isNotEmpty()) {
            services.offsetSync.setValue(UNDERENHET_OFFSET, oppdateringer.last().oppdateringsId)
        }

        logger.info("Publiserte ${oppdateringer.size} hendelser for underenheter")
        when (harFlere) {
            true -> JobStatus.RERUN_AT_ONCE
            false -> JobStatus.WAIT
        }
    }
}

private const val maxVirksomhetParallell = 10
fun CoroutineScope.startVirksomhetSyncJob(services: Services): Job {

    return launchJob("syncing av virksomheter basert på hendelser") {
        val response = services.hendelseConsumer.poll(maxRecords = maxVirksomhetParallell)
        val harFlere = response.records.size == maxVirksomhetParallell
        logger.info("Fant ${response.records.size} virksomheter som trenger oppdatering")

        val virksomheter = response.records.mapInParallell(parallellism = maxVirksomhetParallell) { it, _ ->
            retry(attempts = 3) {
                val hendelse = requireNotNull(it.value)
                services.brregService.hentVirksomhet(hendelse)
            }
        }

        val pendingSends = virksomheter.map {
            services.virksomhetProducer.send(
                ProducerRecord(
                    key = it.organisasjonsnr,
                    value = it
                )
            )
        }

        withTimeout(10.seconds) {
            pendingSends.awaitAll()
        }

        services.hendelseConsumer.commitSync()

        logger.info("Publiserte ${response.records.size} oppdaterte virksomheter")
        when (harFlere) {
            true -> JobStatus.RERUN_AT_ONCE
            false -> JobStatus.WAIT
        }
    }
}


enum class JobStatus {
    WAIT, RERUN_AT_ONCE
}
private fun CoroutineScope.launchJob(
    name: String,
    backoff: Duration = 60.seconds,
    action: suspend () -> JobStatus,
): Job {
    val job = launch(Dispatchers.IO) {
        logger.info("Starter jobb: '$name'")
        while (isActive) {
            val result = try {
                withTimeout(2 * backoff) {
                    action()
                }
            } catch (e: Exception) {
                currentCoroutineContext().ensureActive()

                if (e is CancellationException &&
                    e !is TimeoutCancellationException
                ) {
                    throw e
                }

                logger.warn("Jobb feilet: '$name'. Prøver igjen om $backoff", e)
                delay(backoff)
            }

            if (result == JobStatus.WAIT) {
                delay(backoff)
            }
        }
    }

    job.invokeOnCompletion {
        logger.info("Stoppet jobb: '$name'")
    }

    return job
}