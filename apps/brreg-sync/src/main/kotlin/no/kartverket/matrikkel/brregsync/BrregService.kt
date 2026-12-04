package no.kartverket.matrikkel.brregsync

import com.fasterxml.jackson.module.kotlin.readValue
import no.kartverket.eksterndata.domene.Brreg
import no.kartverket.tjenestespesifikasjoner.brreg.apis.EnheterApi
import no.kartverket.tjenestespesifikasjoner.brreg.apis.OppdateringerApi
import no.kartverket.tjenestespesifikasjoner.brreg.apis.UnderenheterApi
import no.kartverket.tjenestespesifikasjoner.brreg.models.*
import org.openapitools.client.infrastructure.ClientError
import org.openapitools.client.infrastructure.ClientException
import org.openapitools.client.infrastructure.Serializer

const val ENHET_OFFSET = "enhet_offset"
const val UNDERENHET_OFFSET = "underenhet_offset"

class BrregService(
    val enheterApi: EnheterApi,
    val underenheterApi: UnderenheterApi,
    val oppdateringerApi: OppdateringerApi,
) {
    data class HendelserResponse(
        val hendelser: List<Brreg.Hendelse>,
        val harFlere: Boolean
    )
    fun hentStartEnhetSekvensnummerForDato(dato: String): Long {
        val response = oppdateringerApi.hentOppdateringerForEnheter(dato = dato, size = "1")
        val oppdateringId = response.embedded?.oppdaterteEnheter?.get(0)?.oppdateringsid?.toLong()
        return requireNotNull(oppdateringId) {
            "Kunne ikke hente oppdateringId for enheter for dato $dato"
        }
    }

    fun hentStartUnderenhetSekvensnummerForDato(dato: String): Long {
        val response = oppdateringerApi.hentOppdateringerForUnderenheter(dato = dato, size = "1")
        val oppdateringId = response.embedded?.oppdaterteUnderenheter?.get(0)?.oppdateringsid?.toLong()
        return requireNotNull(oppdateringId) {
            "Kunne ikke hente oppdateringId for underenheter for dato $dato"
        }
    }

    fun hentOppdateringerForEnheter(sekvensnummer: Long): HendelserResponse {
        val response = oppdateringerApi.hentOppdateringerForEnheter(oppdateringsid = "$sekvensnummer", size = "100")
        val oppdateringer = response.embedded?.oppdaterteEnheter ?: emptyList()
        return HendelserResponse(
            hendelser = oppdateringer.map { it.toKafkaDTO() },
            harFlere = (response.page?.totalPages?.toInt() ?: 1) > 1
        )
    }

    fun hentOppdateringerForUnderenheter(sekvensnummer: Long): HendelserResponse {
        val response = oppdateringerApi.hentOppdateringerForUnderenheter(oppdateringsid = "$sekvensnummer", size = "100")
        val oppdateringer = response.embedded?.oppdaterteUnderenheter ?: emptyList()
        return HendelserResponse(
            hendelser = oppdateringer.map { it.toKafkaDTO() },
            harFlere = (response.page?.totalPages?.toInt() ?: 1) > 1
        )
    }

    fun hentVirksomhet(
        hendelse: Brreg.Hendelse,
    ): Brreg.Virksomhet {
        return when (hendelse.registerType) {
            Brreg.RegisterType.ENHET -> hentEnhet(hendelse.organisasjonsnr)
            Brreg.RegisterType.UNDERENHET -> hentUnderenhet(hendelse.organisasjonsnr)
        }
    }

    private fun hentEnhet(
        organisasjonsnr: String,
    ): Brreg.Virksomhet {
        return runCatching {
            val response = enheterApi.hentEnhet(organisasjonsnr)
            when (response) {
                is Enhet -> response.toKafkaDTO()
                is SlettetEnhet -> response.toKafkaDTO()
                else -> error("ukjent respons type ${response.responsKlasse}")
            }
        }
            .recoverCatching(goneExceptionHandling<GoneEnhet> { it.toKafkaDTO() })
            .getOrThrow()
    }

    private fun hentUnderenhet(
        organisasjonsnr: String
    ): Brreg.Virksomhet {
        return runCatching {
            val response = underenheterApi.hentUnderenhet(organisasjonsnr)
            when (response) {
                is Underenhet -> response.toKafkaDTO()
                is SlettetUnderEnhet -> response.toKafkaDTO()
                else -> error("ukjent respons type ${response.responsKlasse}")
            }
        }
            .recoverCatching(goneExceptionHandling<GoneUnderenhet> { it.toKafkaDTO() })
            .getOrThrow()
    }

    private inline fun <reified T> goneExceptionHandling(
        crossinline handler: (value: T) -> Brreg.Virksomhet
    ): (Throwable) -> Brreg.Virksomhet {
        return {
            if (it !is ClientException) throw it
            if (it.statusCode != 410) throw it

            val response = it.response
            if (response !is ClientError<*>) throw it

            val body = response.body
            if (body !is String) throw it

            handler(Serializer.jacksonObjectMapper.readValue<T>(body))
        }
    }
}