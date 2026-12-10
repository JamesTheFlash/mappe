# Mappe – app Android

## Primo avvio (Termux)
1. `pkg install unzip` poi `termux-setup-storage`
2. `cd ~ && unzip /sdcard/Download/Mappe.zip && cd Mappe`
3. `bash push.sh`  (usa il login di `gh` se c’è, altrimenti chiede un token)

Lo script crea il repo, carica i file, aspetta GitHub Actions e scarica `Mappe.apk` in Download.
Per installarlo: consenti "Installa app sconosciute" al file manager/Termux.

## Aggiornare
Modifica `www/index.html` e rilancia `bash push.sh`.

## Note
- Posizione: usa il GPS nativo (Google Fused Location) con aggiornamento ogni secondo e filtro anti-scatti.
- L'APK è "debug" (firmato con chiave di debug): installabile subito, non per il Play Store.

## Mappe offline (v1.1)
- Mappa → pulsante "Tipo di mappa" → **Mappe offline** → *Scarica la zona visibile*.
- Scarica tile vettoriali (zoom 0–14), rilievo e font della zona inquadrata; restano nella cache dell'app.
- Offline funzionano mappa, zoom, 3D e posizione GPS. Ricerca, percorsi, Look Around e foto dei monumenti richiedono Internet.
- La libreria MapLibre viene copiata in `www/lib/` dal workflow (non più da CDN), così l'app si apre anche senza rete.

## Isola dinamica Xiaomi (v1.2, chiarita in v1.3)
- Durante la navigazione l'app pubblica una notifica "in primo piano" (`miui.focus.param`) con distanza, manovra, tempo e arrivo. Il codice segue il protocollo ufficiale Xiaomi.
- **Perché "Mappe" non compare in Impostazioni → Xiaomi HyperIsland:** quell'elenco mostra solo le app autorizzate da Xiaomi (lista bianca per nome pacchetto). Non è un errore di configurazione dell'app: un'app non in lista pubblica una normale notifica di navigazione.
- Strade possibili:
  1. **Hyper Bridge** (gratis, Google Play): legge la notifica di navigazione di Mappe e la mostra nell'isola. Servono "Accesso alle notifiche", batteria "Nessuna restrizione" e blocco nelle app recenti; poi si sceglie Mappe tra le app.
  2. **Autorizzazione ufficiale**: email a `mipush-permission@xiaomi.com` con oggetto "【申请开通小米焦点通知使用权限】-aammgg-Mappe" (nome app, pacchetto `it.mappe.app`, scenario, screenshot, ente). Xiaomi la concede di norma ad app pubblicate, non è garantita per un APK di debug.
- Il plugin nativo è in `native/java/` e il workflow lo copia nel progetto Android.

## Novità v1.3
- **Descrizione del luogo** (da Wikipedia in italiano) con "Altro" e link alla voce; compare per monumenti, musei, chiese, parchi ecc.
- **Orari**: scelta più precisa dell'elemento OSM (scarta fermate/stazioni omonime, completa dagli omonimi vicini, cerca per Wikidata); se mancano, legge gli orari dal sito ufficiale (JSON-LD, solo app nativa). Mostra "Chiude alle…" / "Apre…".
- **Look Around**: dal tutto schermo il pulsante di riduzione porta alla vista divisa (come Apple) con il binocolo che compare con animazione e la scheda del luogo ridotta in basso. Ruotando la mappa la vista Street View si orienta di conseguenza e il cerchietto in alto a destra mostra N/NE/E/…
- **Mappa dezoomata**: vette con quota (es. "Corno Grande 2912 m"), parchi nazionali con icona verde, etichette dei Paesi in lilla, rilievo più marcato.

## Novità v1.4
- **Orari**: il parser capisce i periodi stagionali (`Mar 16-Oct 31 08:30-19:15`) e le date singole (`Dec 25 off`); Overpass usa 3 server alternativi e riprova se uno fallisce.
- **Foto**: striscia di foto (tag OSM, immagine principale di Wikipedia, foto geolocalizzate di Wikimedia Commons) sotto i pulsanti.
- **Isola**: `islandProperty` ora è anche al livello di `param_v2` come nello schema Xiaomi, più le chiavi Android 16. Per vederla: Impostazioni → Notifiche → Mappe → abilita «Notifiche in primo piano»/HyperIsland e «Notifiche fluttuanti».
- Look Around resta gratuito (nessuna chiave API).
- **Aggiornamenti senza disinstallare**: l'APK è firmato con la chiave fissa `native/debug.keystore` e il numero di versione cresce a ogni build. Dopo l'ultima disinstallazione, ogni nuova versione si installa sopra la precedente mantenendo preferiti e mappe offline.
- **Ricerca**: cerca sia vicino a te sia in tutta Italia/mondo; città e regioni compaiono in cima.
- **Plugin notifiche**: ora viene trovato in `Capacitor.Plugins` (prima risultava assente).

## Novità v1.6
- **Aggiornamento senza disinstallare**: l'APK ora è firmato in modo esplicito con `native/debug.keystore` e la build **fallisce** se l'impronta della firma non coincide con quella della chiave (la trovi nel log di GitHub Actions, passo «Verifica firma»). Android rifiuta ("App non installata") solo se la versione già installata è stata firmata con un'altra chiave: in quel caso serve un'ultima disinstallazione, poi ogni versione si installa sopra.
- **Trasporti pubblici**: nelle indicazioni c'è il quarto pulsante (autobus). Mostra le soluzioni con autobus/pullman, treni, metro, tram e traghetti (orari, linee, cambi, fermate, tempo reale se disponibile). «Mezzi» filtra per tipo di mezzo, «Dettagli» elenca i passaggi. Dati: Transitous (gratuito, nessuna chiave). La copertura dipende dai dati caricati da Transitous nella tua zona.
- **Minuti sul percorso**: bolle molto più piccole, non coprono più la mappa.
- **Link Google Maps**: Android assegna i link `maps.google.com` ecc. alle app Google, quindi Mappe non può aprirli da sola. Modi per usarli: *Condividi → Mappe* da Google Maps; copiare il link e aprire Mappe (compare «Apri»); incollarlo nella barra di ricerca; selezionare del testo in qualsiasi app e scegliere *Mappe*.
- **Navigazione**: voce nativa Android (Text-to-Speech), servizio in primo piano per tenere attivi GPS e voce quando esci dall'app, GPS meno "pigro" con riavvio automatico se il segnale si ferma, schermata Indicazioni che non riappare più sotto la navigazione, tolti i popup di diagnostica e la simulazione automatica.
- Su Xiaomi: Impostazioni → App → Mappe → Risparmio energetico → «Nessuna restrizione», altrimenti il sistema può fermare il GPS a schermo spento.

## Novità v1.7
- **Banner di navigazione**: ora è sottile, in vetro semitrasparente (sfocatura), con icona colorata, distanza e istruzione; sotto compare un'etichetta «Poi …» con la manovra successiva. La barra in basso è più piccola e trasparente. La mappa si vede molto di più.
- **Navigazione sui mezzi**: nelle indicazioni, con l'icona autobus, «Avvia» ti guida passo per passo: a piedi fino alla fermata (con curve), «Sali sul 3M direzione …, parte tra N min» (avvisa se rischi di perderlo), a bordo «Scendi tra N fermate» con voce («tra due fermate…», «la prossima è la tua»), poi i cambi e l'ultimo tratto a piedi. I pulsanti «Sono salito» / «Sono sceso» servono se il GPS non basta (metro, gallerie). Il pulsante elenco mostra i dettagli del viaggio.
- **Posizione agganciata al percorso** (v1.7.1): il puntino resta sulla strada anche con GPS impreciso, fix scadenti ignorati, «Ricentra» riporta davvero sul punto; il banner lascia liberi i pulsanti a destra (tipo di mappa, 3D).
- **Ricerca di riserva** (v1.7.2): se Photon non risponde («Servizio non disponibile»), la ricerca passa a Nominatim; le richieste dall’app nativa non dipendono più dal browser.
- **GPS ogni secondo**: la posizione ora viene dal GPS nativo di Android (1 Hz) invece che dal plugin Geolocation; se non disponibile, torna al vecchio metodo.
- **Isola dinamica Xiaomi**: layout nuovo (icona + titolo a sinistra, testo breve a destra), anello di avanzamento nell'isola piccola, icone disegnate (freccia, pedone, autobus, bandierina), conto alla rovescia per l'attesa del mezzo.

## Novità v1.9.9
- **Cono/direzione del pallino**: causa 1) la direzione dipendeva solo dagli eventi `deviceorientation` della WebView, spesso assenti o limitati, e il cono restava nascosto finché non ne arrivava uno; causa 2) il marker era in `rotationAlignment:'map'`, che toglie il bearing della mappa una seconda volta (cono sbagliato con mappa ruotata o in «segui»). Ora: bussola **nativa** (`NavKitPlugin.startOri`, sensore Android *rotation vector*, con riserva accelerometro+magnetometro) corretta per rotazione dello schermo e declinazione magnetica (nord geografico), spenta in secondo piano; il JS la insegue con un filtro circolare a tempo a 60 fps (nessuno scatto a 359°→0°); in marcia (>1,5 m/s) vale la rotta GPS, da fermo la bussola. Gli eventi web restano come riserva.
- **Ricerca veloce**: ogni tasto annulla subito le richieste precedenti (`AbortController`); TomTom Search (autocompletamento) + Photon in parallelo con timeout di 3,2 s; la lista si aggiorna appena risponde ogni fonte; Nominatim solo come riserva (e non resta più in coda per ricerche vecchie); civico verificato in coda su OpenStreetMap senza bloccare la lista; geocodifica inversa con TomTom per prima (≈300 ms), civico in aggiornamento successivo.
- **Ricerca offline**: cache persistente su IndexedDB (riserva localStorage) di ricerche e luoghi visti; offline risponde subito con i dati salvati e le mappe sul dispositivo, con la scritta «Offline · risultati salvati sul dispositivo», senza inventare nulla.
- **Civici**: solo «Point Address» TomTom o tag OpenStreetMap; altrimenti «Civico non presente nei dati» (o «non verificabile» se la rete non permette di controllare).

- **Font (Fase 6)**: i 6 `.otf` completi di `font.zip` sono in `fonts-full/` (fuori da `www`: non finiscono nell'APK, +38 MB inutili e avvio più lento); `www/fonts/` contiene i subset rigenerati da quelli completi con copertura più ampia (1528 caratteri: latino esteso, greco, cirillico, punteggiatura, valute, frecce, matematica; tutte le feature OpenType). `native/make_glyphs.js` genera i glifi della mappa dai file completi (più intervalli). Heavy e Regular restano quelli di prima (non sono in `font.zip`).
- **Stile**: pin rossi per indirizzi/luoghi, primo risultato con pulsante «Indicazioni», nomi di mari/oceani in corsivo con spaziatura larga, continenti con tracking ampio.
- **Trasporti (Fase 5)**: orari da Transitous con cache offline degli ultimi orari reali; `TR_EXTRA` è il punto dove collegare un feed ufficiale Ferrotramviaria quando ne esiste uno verificabile (oggi: nessuno, quindi link ufficiale e nessun orario inventato).

## Novità v1.9.7
- **Ricentra in navigazione**: il pulsante posizione (e «Ricentra») riporta subito la camera sul pallino con direzione di marcia e zoom di navigazione, come in Mappe di Apple, e riattiva il «segui».
- **GPS offline**: i primi fix imprecisi (senza A-GPS) non vengono più scartati se non ce ne sono di recenti; il GPS nativo si riaggancia da solo al cambio di rete/modalità aereo e quando l'app torna in primo piano (watchdog sempre attivo, non solo in navigazione).
- **Vie e indirizzi**: niente più «Orari N/D» e nessuna ricerca di orari per strade, indirizzi, quartieri e città.
- **Stile mappa Dark (Apple Maps)**: 6 font SF Pro con nome univoco (`SF-Pro-Display-Semibold/Bold`, `SF-Pro-Text-Medium/Semibold/SemiboldItalic/Bold`), halo #181C20 85 %, palette terra/parchi/acqua/edifici/strade come da specifica, badge A/SS verde #2E7D32 e blu #1565C0, testi POI per categoria. Aggiunte etichette di continenti e di fiumi/canali.
- **Font**: i 6 file caricati sono ridotti a latino/greco/cirillico (≈200–260 KB l'uno) in `www/fonts/`; `native/make_glyphs.js` genera i glifi con gli stessi nomi.
- **Ferrotramviaria**: la fonte Transitous dell'operatore risulta non raggiungibile; nelle schede di stazioni/fermate della Bari–Barletta compare il link agli orari ufficiali (www.ferrotramviaria.it).

## Novità v1.9.6
- **Pan e tocchi mentre sei centrato**: mentre il dito è sulla mappa la camera non viene più spostata dal codice (jumpTo/easeTo azzeravano i gesti). Ora puoi trascinare, zoomare e toccare monti, parcheggi e altre icone anche con il pallino in movimento; in navigazione il tuo zoom viene mantenuto.
- **Movimento fluido**: un solo ciclo a ogni fotogramma muove pallino e camera insieme, con predizione tra un fix GPS e il successivo (niente più scatti ogni secondo); zoom che si allarga con la velocità.
- **Direzione del telefono**: in marcia la freccia usa la rotta GPS; da fermo la bussola con compensazione dell'inclinazione (telefono dritto sul supporto, piatto o inclinato) e filtro circolare.
- **Font SF Pro sulla mappa** anche se la build non riesce a creare `/glyphs`: i glifi vengono generati sul telefono. Lo stato è scritto in Tipo di mappa.
- **Colori** ricampionati dagli screenshot di Mappe di Apple (terra, parchi, mare, ghiacci, pianure/foreste/deserto alle scale ampie, testi POI pastello).
- **Civici**: lettura del numero solo se attaccato al nome della via, campionamento parallelo lungo la via, interpolazione tra i panorami che racchiudono il civico, lato pari/dispari dalla stima OSM. Si usa solo se la posizione è una stima.
- **Orari**: se OpenStreetMap non ha gli orari si interroga TomTom con la chiave integrata nell'app (nessuna chiave da inserire; rimossi HERE e la relativa schermata).
- **Orari solo dove hanno senso**: la sezione appare solo per attività e servizi (negozi, ristoranti, farmacie, musei, strutture…). Mai su strade, piazze, quartieri, comuni, regioni, mari, boschi, montagne, parchi, coordinate. Per un'attività senza orari nei dati compare «Non disponibili» in grigio, senza inventare nulla.
- **Tocco su boschi, montagne, parchi, parcheggi**: ogni tocco su vette, parchi/riserve, aree boschive e verdi, zone umide, ghiacciai, cimiteri, campi sportivi e parcheggi (anche senza nome) apre la scheda con nome o denominazione descrittiva (es. «Area boschiva», «Rilievo / Montagna»), categoria, coordinate, distanza da te, indicazioni e, se presenti su OpenStreetMap, quota, tipo di parcheggio, accesso, costo, capienza, operatore, superficie.
- **Numeri civici reali (v1.9.8)**: eliminate stime, interpolazioni e lettura dei numeri da Street View. Il civico compare solo se presente nei dati: tag `addr:housenumber`/`addr:street` di OpenStreetMap (Overpass), TomTom Search/Reverse solo se «Point Address»/«AddressPoint» (gli intervalli di numeri sono scartati), Nominatim solo come riserva e solo se l'oggetto è entro 35 m dal punto. Se il civico non esiste si propone la via senza numero («Civico non presente nei dati»). Cache locale 7 giorni, Nominatim a 1 richiesta al secondo, User-Agent identificativo nelle chiamate native.

## Novità v1.9.5
- **Metro**: la M è ridisegnata come in Mappe di Apple (M pesante bianca in quadrato rosso arrotondato), anche nei badge dei risultati.
- **Marker Wikipedia = marker del luogo**: se il luogo selezionato ha una voce su Wikipedia (es. «Bari»), il pin diventa il marker Wikipedia (bandiera rettangolare per le città, foto tonda per gli altri) e si sposta sulla posizione di Wikipedia, non sul centroide in campagna. Non compare più un secondo marker con lo stesso nome. I risultati di ricerca duplicati della stessa città (centro e campagna) sono uniti.
- **Civici da Street View**: ogni panorama di Google riporta l'indirizzo più vicino (es. «49 Via Friuli»). Per un civico l'app percorre la via (geometria OSM) chiedendo a Street View il numero scritto sui panorami lungo la via (metodo della secante, 3-8 richieste) finché trova quello cercato, poi sposta il marker lì. Le richieste sono JSONP, quindi funzionano anche nel browser. Street View parte dal panorama trovato guardando verso il numero. Se Google non risponde resta la stima da OpenStreetMap.

## Novità v1.9.4
- **Ricerca**: Nominatim sempre in parallelo a Photon, Photon senza bias di posizione, risultati ordinati per corrispondenza del nome (es. «Corato»). Le città si inquadrano per intero invece di zoomare sul punto.
- **Civici**: formati «via X 5», «5 via X», «n. 12/a», con città; se il civico non è in OSM stima la posizione tra i civici vicini della stessa via.
- **Metro**: M ridisegnata; il pulsante Metro compare solo se nella zona (25 km) ci sono stazioni della metropolitana.

## Novità v1.9.3
- Font SF Pro al posto di Inter, secondo la tua tabella.

## Novità v1.9.2
- **Metro**: l’elenco unisce i risultati online alle stazioni già presenti nelle mappe sul telefono; esclusi depositi e officine. La «M» ora è dritta.
- **Numeri civici**: ricerca strutturata su Nominatim; se il civico non esiste nei dati, propone la posizione stimata sulla via.
- **Font SF Pro** (forniti da te): etichette mappa (strade Medium, POI Semibold, quartieri Bold, città Display Bold) e interfaccia (titoli Display, testi Text). Font ridotti a latino/greco/cirillico.

## Novità v1.9.1
- **Crash**: tolta la lettura nativa degli appunti (andava in errore con appunti vuoti).
- **Istruzioni**: niente più «passerella» a voce e nel banner.
- **Mappa**: dopo aver scelto un luogo non ti riporta più sulla tua posizione.
- **Numeri civici**: se scrivi cifre, la ricerca interroga anche Nominatim e mette in cima i civici.
- **GPS**: scartati fix imprecisi e rete quando c’è il GPS; filtro più stabile da fermo.

## Novità v1.9
- **Metro** con icona rossa «M» come in Mappe di Apple; **stazioni** (blu, treno) e **fermate bus** (verde) separate, più la categoria «Metro».
- **Categorie** (Cibo, Bar, Benzina…) più robuste: Overpass e Photon in gara, timeout, ultimi risultati salvati, POI dalle mappe sul dispositivo (anche offline), pulsante Riprova.
- **Offline**: ricerca testuale e categorie anche dalle tile scaricate; risposte di ricerca e dettagli luogo salvate in cache.
- **Animazioni** sheet con curva iOS, righe che entrano a cascata, skeleton pulsante, spinner a raggi.
- **Font** Inter (simile a SF) nell’interfaccia, incluso nell’app. I font originali Apple non sono ridistribuibili.

## Novità v1.8
- **Stazioni e fermate separate**: nella schermata iniziale ci sono «Stazioni» (treni e metro, icona verde acqua) e «Fermate bus» (icona verde). Aggiunte anche le categorie Bar e Ospedale. Se Overpass non risponde, le categorie usano Photon come riserva.
- **Orari**: aprendo una stazione o una fermata compare «Prossime partenze» (ora, linea, destinazione, binario/stallo, ritardo e tempo reale se disponibili) da Transitous. La copertura dipende dai dati caricati per la tua zona.
- **Aggiornamento dall'app**: Mappa → tipo di mappa → «Controlla aggiornamenti» (e controllo automatico ogni 6 ore). Scarica l'APK dall'ultima release e apre l'installazione sopra la versione attuale. La prima volta Android chiede di consentire «Installa app sconosciute» per Mappe. Richiede una nuova build con il workflow aggiornato (scrive `www/build.json` e il numero di build nella release).

## v1.9.12
- Civico: la ricerca legge tutti i civici OSM della via; se quello cercato non esiste mostra «Civico non presente nei dati (nei dati: ...)» con i numeri reali più vicini. Via trovata anche quando TomTom risponde solo con intervalli.
- Ferrotramviaria: orari programmati dal dataset aperto dati-trasporti (Punto di Accesso Nazionale), senza tempo reale; se non raggiungibile resta il link ufficiale.
- Font: ultimi font:system-ui sostituiti con SF Pro.

## Novità v1.9.15
- **Font delle etichette**: corretto il generatore di glifi SF Pro sul telefono (usato quando la build non crea `/glyphs`): il carattere spazio faceva scartare tutto il blocco e le etichette non comparivano.

## Licenze icone (fase 2)
I glifi dei POI (forchetta, cocktail, cornetto, carrello, videocamera, borsa, cappello accademico, albero, pompa, chiesa, istituzione) sono tratti da **Material Design Icons** di Google, licenza Apache 2.0 (https://www.apache.org/licenses/LICENSE-2.0). I percorsi SVG sono incorporati in `www/index.html`; nessuna dipendenza aggiunta.
