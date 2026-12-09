# MagnetoMetalli — pre-onboarding Play

PDF checklist App Factory Google Play 09/12/2026, sez. 1–12. Snapshot c6a83694f11d3faac5eb391acb81a5197622cfc1, stato **SOURCE_NOT_IMPORTED**. README soltanto; import Android ZIP in PR non presente sul main

## Specificità
- [ ] Il magnetometro del telefono misura il campo magnetico; non vendere il dispositivo come rilevatore affidabile di oro/metalli preziosi o strumento professionale senza prove.
- [ ] Sensore magnetico e vibrazione: audit runtime, precisione, limiti hardware e falsi positivi, test con oggetti reali.
- [ ] Importare prima i sorgenti, determinare package/versione/firma e preservare provenienza e licenze del progetto originale.

## Checklist da eseguire quando esiste l'app Android
- [ ] Definire nome, package, account publisher, mercati/prezzo e regime trader/fiscale veritiero.
- [ ] Conservare codice Android verificabile, Gradle target API/manifest merged, build AAB, signing e SHA-256.
- [ ] Esaminare SDK/permessi, dati privacy, servizi di terzi e potenziali FGS/Ads/Billing se introdotti.
- [ ] Privacy Policy web HTTPS e accessibile in-app, Data Safety nel portale, contenuti età/pubblico e assistenza.
- [ ] Licenze commerciali, asset, screenshot reali, App Content e test device/Play Internal o closed test secondo account.
- [ ] Solo dopo verifiche del pacchetto attivare Release Kit ufficiale con 14 gate senza PASS inventati.

STAGING.json è **solo un marcatore di blocco**, non un manifest Android né un'autorizzazione alla pubblicazione.
