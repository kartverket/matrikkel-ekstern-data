package no.kartverket.matrikkel.sefraksync

import no.kartverket.heimdall.common.kotlin.EnvUtils
import no.kartverket.heimdall.common.kotlin.EnvUtils.getConfig
import no.kartverket.matrikkel.kafka.KafkaConfiguration

data class Configuration(
    val dryRun: Boolean = getConfig("DRY_RUN").toBooleanStrict(),
    val version: String = EnvUtils.getConfigOrNull("VERSION") ?: "N/A",
)
