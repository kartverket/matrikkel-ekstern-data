# SEFRAK Sync

## Formål
Skal hente SEFRAK-bygninger fra Riksantikvarens Askeladden-API og publisere dem på Kafka for ingest til M22. Eies av team Heimdall.

Appen er foreløpig et skjelett med plassholderlogikk som kun logger. Faktisk synkronisering er ikke implementert.

## Kom i gang
Krever JDK 25.

| Variabel | Beskrivelse |
|---|---|
| `DRY_RUN` | `true` starter bare webserveren, uten jobber |
| `VERSION` | Valgfri |

## Bygg og test
```
./gradlew :apps:sefrak-sync:installDist
```
