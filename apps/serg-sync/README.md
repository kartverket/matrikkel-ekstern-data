# SERG Sync

Applikasjon for henting og synkroninsering av SERG-eiere fra skatteetateten til M22.

Applikasjonen består av to separate jobber, `HendelserSync` og `FormueobjektSync`.
Førstnevnte henter hendelser fra SERG og publiserer disse til en kafka-topic. 
Deretter henter `FormueobjektSync` hendelser fra kafka-topic, henter ut formueobjektene, og publiserer disse til nytt kafka-topic. 

Ett `SergDokument` er en samling av informasjon fra SERG for en gitt *matrikkelenhetId*. 
Dokumentet holder på siste *hendelse*, *formueobjekt* og en *status* som indikerer hvorvidt *formueobjektet* er synkronisert.

## Hendelser Sync

Henter hendelser fra SERG i bolk på `${config.antall}` (default: 1000), om jobben ser at det sannsynligvis finnes mer data hentes disse fortløpende.
Om det er sannsynlig at jobben har fått all dataen den trenger så ventes `${config.interval}` (default 60s) før det sjekkes på nytt.

**Prosess:**
1. Henting av bolk fra SERG fra forrige `sekvensnummer` (Retry: 3 ved feil)
2. For hver hendelse:
   1. Hendelsen publiseres til kafka topic`
3. `sekvensnummer` oppdateres


## Formueobjekt Sync

Henter formueobjekt fra SERG i bolk på `${config.antall}` (default: 10), om jobben ser at det sannsynligvis finnes mer data hentes disse fortløpende.
Om det er sannsynlig at jobben har fått all dataen den trenger så ventes `${config.interval}` (default 60s) før det sjekkes på nytt.

**Prosess:**
1. Hent de `${config.antall}` eldste innslagene fra kafka-topic for hendelser.
2. I parallell (10 om gangen) hentes formueobjektene (Retry: 3 ved feil)
3. Formueobjekt publiseres til ny kafka-topic