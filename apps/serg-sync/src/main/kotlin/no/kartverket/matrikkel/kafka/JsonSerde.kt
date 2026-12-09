package no.kartverket.matrikkel.config

import tools.jackson.databind.DeserializationFeature
import tools.jackson.databind.ObjectMapper
import no.kartverket.matrikkel.kafkaclient.Serde
import tools.jackson.databind.cfg.DateTimeFeature
import tools.jackson.databind.json.JsonMapper
import tools.jackson.module.kotlin.kotlinModule

inline fun <reified T> JsonSerde(): Serde<T> {

    val kafkaJsonMapper: ObjectMapper = JsonMapper.builder()
        .addModule(kotlinModule())
        .findAndAddModules()
        .disable(DateTimeFeature.WRITE_DATES_AS_TIMESTAMPS)
        .disable(DeserializationFeature.FAIL_ON_UNKNOWN_PROPERTIES)
        .build()

    return object : Serde<T> {
        override fun serialize(data: T): ByteArray {
            return kafkaJsonMapper.writeValueAsBytes(data)
        }

        override fun deserialize(data: ByteArray): T {
            return kafkaJsonMapper.readValue<T>(data, T::class.java)
        }
    }
}