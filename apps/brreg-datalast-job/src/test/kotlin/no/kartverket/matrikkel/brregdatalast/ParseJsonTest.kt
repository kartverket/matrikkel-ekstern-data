package no.kartverket.matrikkel.brregdatalast

import assertk.assertThat
import assertk.assertions.hasSize
import kotlinx.coroutines.flow.toList
import kotlinx.coroutines.runBlocking
import kotlinx.serialization.Serializable
import org.junit.jupiter.api.Test

class ParseJsonTest {
    @Serializable
    data class Dummy(
        val name: String
    )

    @Test
    fun `stream parsing til flow`(): Unit = runBlocking {
        val input = """
            [
              { "name": "Ola" },
              { "name": "Kari" }
            ]
        """.trimIndent()
        val stream = input.byteInputStream()

        val elements = stream.parseJson<Dummy>().toList()

        assertThat(elements).hasSize(2)
    }
}