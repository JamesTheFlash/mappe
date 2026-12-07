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
