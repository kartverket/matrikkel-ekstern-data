package no.kartverket.matrikkel.sefraksync

import kotlinx.coroutines.*
import kotlin.time.Duration
import kotlin.time.Duration.Companion.seconds
import kotlin.time.times

// Placeholder. Erstattes av faktisk synkronisering mot SEFRAK.
fun CoroutineScope.startSefrakSyncJob(services: Services): Job {
    return launchJob("synkronisering av SEFRAK") {
        logger.info("SEFRAK-sync kjører (ingen synkronisering implementert ennå)")
        JobStatus.WAIT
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
                continue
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
