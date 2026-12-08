package no.kartverket.matrikkel.serg.hendelser

import kotlinx.coroutines.awaitAll
import kotlinx.coroutines.runBlocking
import kotlinx.coroutines.withTimeout
import no.kartverket.heimdall.common.ktor.plugins.selftest.SelftestGenerator
import no.kartverket.matrikkel.kafkaclient.MessageProducer
import no.kartverket.matrikkel.kafkaclient.ProducerRecord
import no.kartverket.matrikkel.logger
import no.kartverket.matrikkel.resilience.retry
import no.kartverket.matrikkel.serg.repository.KeyValueRepository
import no.kartverket.matrikkel.serg.repository.withTransaction
import no.kartverket.tjenestespesifikasjoner.serg.hendelser.apis.HendelserApi
import no.kartverket.tjenestespesifikasjoner.serg.hendelser.models.Hendelse
import java.util.*
import javax.sql.DataSource
import kotlin.time.Duration.Companion.seconds

class HendelserSyncService(
    private val dataSource: DataSource,
    private val hendelserApi: HendelserApi,
    private val messageProducer : MessageProducer<Long, Hendelse>
) {
    private val sekvensnummerKey = "sekvensnummer"
    private val keyValueRepository = KeyValueRepository(dataSource)

    init {
        SelftestGenerator.Metadata(sekvensnummerKey) {
            runBlocking {
                keyValueRepository.getValue(sekvensnummerKey)
            }
        }
    }

    suspend fun sync(antall: Int = 1000): Result<List<Hendelse>> {
        return runCatching {
            dataSource.withTransaction { tx ->
                val sekvensnummer = keyValueRepository.getValueOrNull(tx, sekvensnummerKey)?.toLong() ?: 1
                val hendelser = retry(3) {
                    hendelserApi.hentHendelserFormuesobjektFastEiendom(
                        fraSekvensnummer = sekvensnummer,
                        antall = antall,
                        korrelasjonsid = UUID.randomUUID(),
                    )
                }.hendelser ?: emptyList()

                val pendingHendelser = buildList {
                    for (hendelse in hendelser) {
                        val hendelseId = "${hendelse.sekvensnummer}/${hendelse.hendelseidentifikator}"
                        if (hendelse.matrikkelUnikIdentifikator == null) {
                            logger.warn("Ignorerer hendelse: ${hendelseId}. Manglet matrikkelUnikIdentifikator")
                        } else if (hendelse.hendelsestype == null) {
                            logger.warn("Ignorerer hendelse: ${hendelseId}. Manglet hendelsetype")
                        } else {
                            add(
                                messageProducer.send(
                                    ProducerRecord(
                                        key = requireNotNull(hendelse.matrikkelUnikIdentifikator),
                                        value = hendelse
                                    )
                                )
                            )
                        }
                    }
                }

                logger.info("Publiserer ${pendingHendelser.size} hendelser til kafka")
                withTimeout(10.seconds) {
                    pendingHendelser.awaitAll()
                }
                logger.info("${pendingHendelser.size} hendelser publisert til kafka")

                val maxSekvensnummer = hendelser.maxOfOrNull { it.sekvensnummer ?: -1 } ?: -1
                if (maxSekvensnummer > -1) {
                    keyValueRepository.setValue(tx, sekvensnummerKey, maxSekvensnummer.toString())
                }

                hendelser
            }
        }
    }
}
