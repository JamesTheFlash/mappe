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

## Isola dinamica Xiaomi (v1.2)
- Durante la navigazione l'app pubblica una notifica "in primo piano" (`miui.focus.param`) con distanza, manovra, tempo e arrivo.
- Il plugin nativo è in `native/android/` e il workflow lo copia nel progetto Android.
- Su HyperOS: Impostazioni → App → Mappe → Notifiche → attiva le notifiche e le notifiche in primo piano.
- Xiaomi può limitare l'isola alle app approvate: in quel caso compare una normale notifica di navigazione.
