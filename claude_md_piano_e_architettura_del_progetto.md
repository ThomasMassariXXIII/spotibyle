# CLAUDE.md — Piano di Sviluppo: MP3 Streaming & Upload App

Questo documento definisce l'architettura, le convenzioni tecniche e la scaletta operativa per sviluppare un'applicazione web full-stack containerizzata con Docker e deployabile su Microsoft Azure per l'upload, la gestione metadati e la riproduzione in streaming di file MP3 salvati su PostgreSQL.

---

## 1. Obiettivo e Vincoli del Progetto

- **Funzionalità core:**
  1. Caricamento (upload) di file `.mp3` con estrazione/inserimento dei metadati.
  2. Elenco e ricerca della libreria musicale.
  3. Riproduzione audio fluida nel browser con supporto allo *seek* (avanti/indietro nella traccia).
  4. Eliminazione delle tracce.
- **Stack infrastrutturale:**
  - **Storage dati e binari:** PostgreSQL (tabelle separate per metadati e `BYTEA`).
  - **Containerizzazione:** Docker & Docker Compose (sviluppo locale e produzione).
  - **Cloud target:** Microsoft Azure (Azure Container Apps + Azure Database for PostgreSQL + Azure Container Registry).
- **Vincoli tecnici:**
  - I container applicativi devono essere **stateless** (nessun file MP3 salvato sul filesystem locale del container).
  - L'endpoint di streaming **deve** supportare `HTTP 206 Partial Content` (`Range` requests) per garantire il funzionamento della barra di avanzamento su tutti i browser.
  - Limite dimensione upload configurato in modo coerente su reverse proxy, backend e validazione client (default consigliato: `25 MB`).

---

## 2. Architettura e Struttura Repository

```text
/
├── backend/                 # API REST (Upload, Metadati, Streaming Range)
│   ├── src/
│   │   ├── config/          # Connessione DB, env vars, costanti
│   │   ├── db/              # Migrazioni SQL e query repository
│   │   ├── routes/          # Endpoint /api/tracks, /api/tracks/:id/stream
│   │   ├── services/        # Validazione MP3, estrazione tag ID3, logica stream
│   │   └── index.ts|py|go   # Entrypoint server
│   ├── Dockerfile
│   └── .env.example
├── frontend/                # SPA Web + Player Audio HTML5 persistente
│   ├── src/
│   │   ├── components/      # TrackList, UploadModal/Form, AudioPlayerBar
│   │   ├── services/        # Client HTTP per le API backend
│   │   └── App.*
│   ├── nginx.conf           # Serve build statica + proxy /api + client_max_body_size
│   └── Dockerfile
├── db/
│   └── init.sql             # Schema iniziale PostgreSQL
├── docker-compose.yml       # Orchestrazione locale (frontend, backend, postgres)
├── .env.example             # Variabili d'ambiente condivise
└── CLAUDE.md                # Questo file
```

---

## 3. Schema Database (PostgreSQL)

Separare sempre i metadati (`tracks`) dal payload binario (`track_audio`) per evitare degrado delle prestazioni nelle query di elenco.

```sql
CREATE EXTENSION IF NOT EXISTS "pgcrypto";

CREATE TABLE IF NOT EXISTS tracks (
    id UUID PRIMARY KEY DEFAULT gen_random_uuid(),
    title VARCHAR(255) NOT NULL,
    artist VARCHAR(255) NOT NULL,
    album VARCHAR(255),
    duration_seconds INTEGER,
    mime_type VARCHAR(64) NOT NULL DEFAULT 'audio/mpeg',
    size_bytes BIGINT NOT NULL CHECK (size_bytes > 0),
    created_at TIMESTAMPTZ NOT NULL DEFAULT NOW()
);

CREATE TABLE IF NOT EXISTS track_audio (
    track_id UUID PRIMARY KEY REFERENCES tracks(id) ON DELETE CASCADE,
    audio_data BYTEA NOT NULL
);

CREATE INDEX IF NOT EXISTS idx_tracks_created_at ON tracks(created_at DESC);
```

---

## 4. Specifiche API Backend

| Metodo | Endpoint | Descrizione | Dettagli Risposta / Header |
| :--- | :--- | :--- | :--- |
| `GET` | `/api/health` | Healthcheck per Docker / Azure | `200 OK` `{ "status": "ok" }` |
| `GET` | `/api/tracks` | Lista tracce (solo metadati) | `200 OK` Array JSON ordinato per `created_at DESC` |
| `POST` | `/api/tracks` | Upload MP3 (`multipart/form-data`) | Valida MIME/header MP3, estrae ID3, salva in transazione (`tracks` + `track_audio`). Ritorna `201 Created` |
| `GET` | `/api/tracks/:id/stream` | Streaming audio MP3 | Supporta header `Range: bytes=start-end`. Risponde `206 Partial Content` (con `Content-Range`, `Accept-Ranges: bytes`, `Content-Length`) oppure `200 OK` se assente |
| `DELETE` | `/api/tracks/:id` | Elimina traccia e audio associato | `204 No Content` (cascade elimina anche `track_audio`) |

---

## 5. Scaletta Operativa di Sviluppo

Seguire queste fasi in ordine sequenziale, verificando il funzionamento al termine di ogni fase prima di passare alla successiva.

### Fase 1: Setup Repository e Database Locale
- [ ] Inizializzare la struttura delle cartelle (`backend/`, `frontend/`, `db/`).
- [ ] Creare `db/init.sql` con le tabelle `tracks` e `track_audio`.
- [ ] Configurare `docker-compose.yml` con il servizio `postgres` (con volume persistente `pgdata` e healthcheck `pg_isready`).
- [ ] Verificare che il container PostgreSQL si avvii e crei correttamente le tabelle.

### Fase 2: Sviluppo Backend (Upload & Metadati)
- [ ] Inizializzare il progetto backend e configurare la connessione a PostgreSQL tramite variabili d'ambiente (`DATABASE_URL`).
- [ ] Implementare `GET /api/health` e `GET /api/tracks`.
- [ ] Implementare `POST /api/tracks`:
  - Accettare file `multipart/form-data` con limite massimo esplicito (es. `25MB`).
  - Validare estensione, MIME type (`audio/mpeg`) e magic bytes (header `ID3` o frame sync MP3).
  - Estrarre metadati ID3 (titolo, artista, album, durata) con fallback sul nome file pulito.
  - Eseguire `INSERT` su `tracks` e `track_audio` all'interno di una singola transazione SQL (`BEGIN` ... `COMMIT`).
- [ ] Implementare `DELETE /api/tracks/:id`.

### Fase 3: Streaming Audio con HTTP Range
- [ ] Implementare `GET /api/tracks/:id/stream`:
  - Leggere `size_bytes` e `mime_type` da `tracks`.
  - Se l'header `Range` non è presente: restituire il file intero con status `200`, `Accept-Ranges: bytes`, `Content-Length`.
  - Se l'header `Range` è presente (es. `bytes=0-65535`): calcolare `start` e `end`, estrarre il slice di byte (o usare `substring(audio_data from start+1 for length)` in PostgreSQL per evitare di caricare tutto il file in RAM nel backend) e rispondere con status `206 Partial Content` e `Content-Range: bytes start-end/size_bytes`.
  - Gestire intervalli fuori limite con status `416 Range Not Satisfiable`.
- [ ] Testare lo streaming con `curl -I -H "Range: bytes=0-1023" http://localhost:.../api/tracks/<id>/stream`.

### Fase 4: Sviluppo Frontend & Player Audio
- [ ] Inizializzare il progetto frontend.
- [ ] Creare il componente di **Upload** (drag & drop o file picker, barra di avanzamento caricamento, gestione errori dimensione/formato).
- [ ] Creare il componente **Libreria Tracce** (visualizzazione titolo, artista, album, durata, pulsante play, pulsante elimina).
- [ ] Creare il **Player Audio Persistente** basato su tag HTML5 `<audio>`:
  - Collegare `src` all'endpoint `/api/tracks/:id/stream`.
  - Implementare controlli Play/Pausa, barra di avanzamento interattiva (*seek*), controllo volume, traccia successiva/precedente.
  - Verificare che il salto a metà brano (*seek*) funzioni istantaneamente grazie alle risposte `206 Partial Content`.

### Fase 5: Dockerizzazione Completa e Reverse Proxy
- [ ] Scrivere `backend/Dockerfile` multi-stage leggero (eseguendo il processo con utente non-root).
- [ ] Configurare `frontend/nginx.conf`:
  - Servire i file statici della build frontend (fallback SPA su `index.html`).
  - Inoltrare `/api/*` al container `backend`.
  - Impostare `client_max_body_size 30M;` per permettere gli upload MP3 senza errori `413`.
- [ ] Scrivere `frontend/Dockerfile` multi-stage (build + runtime Nginx).
- [ ] Aggiornare `docker-compose.yml` includendo `frontend`, `backend` e `postgres` sulla stessa rete interna e testare l'intero flusso end-to-end in locale.

### Fase 6: Deploy su Microsoft Azure
- [ ] Creare un **Resource Group** dedicato su Azure (es. `rg-mp3player-prod`).
- [ ] Creare un **Azure Container Registry (ACR)**, fare build e push delle immagini `backend` e `frontend`.
- [ ] Creare un'istanza **Azure Database for PostgreSQL (Flexible Server)**:
  - Configurare firewall/rete e applicare lo schema `db/init.sql`.
  - Impostare un taglio di storage adeguato ai file MP3 previsti.
- [ ] Creare un ambiente **Azure Container Apps**:
  - Deployare il container `backend` (ingress interno o pubblico, secrets per `DATABASE_URL`).
  - Deployare il container `frontend` (ingress pubblico HTTPS su porta 80/443).
- [ ] Configurare un **Budget Alert** su Azure Cost Management per monitorare i consumi di database e traffico in uscita.

---

## 6. Regole per l'Assistente AI (Claude)

- **Lingua:** Rispondere e commentare il codice/commit in italiano (mantenendo identificativi e nomi tecnici in inglese).
- **Sicurezza:** Non hardcodare mai password, stringhe di connessione o chiavi API nel codice o nei Dockerfile; usare sempre variabili d'ambiente.
- **Gestione memoria:** Nello streaming dal database, preferire l'estrazione parziale dei byte tramite `substring(audio_data from $1 for $2)` in SQL invece di caricare l'intero `BYTEA` in memoria ad ogni richiesta `Range`.
- **Qualità del codice:** Prima di considerare completata una fase, verificare sempre che `docker compose up --build` parta senza errori e che i test principali (upload, lista, streaming con `Range`, eliminazione) passino.