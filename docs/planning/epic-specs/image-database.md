**Release:** MVP · **Priority:** Must · [**Epic**](https://github.com/Luitzzi/RecipeMate/issues/29)

## Goal

Upload and download images into an Object Storage

## Features

- Get upload url
- Get download url
- Implement garbage collection for unused images

## Documentation

**Definition:**

Ein Object Storage speichert Daten als **Objekte** (Key, Inhalt, Metadaten) in **Buckets** mit flachem Namensraum. Der
Zugriff erfolgt über eine HTTP-API.

**Am besten geeignet für** große oder zahlreiche unstrukturierte Daten, die selten teilweise geändert werden:

- Backups und Archive
- Bilder, Videos, Dokumente
- Statische Website-Inhalte
- Logs und Data Lakes

**Weniger geeignet für** häufige kleine Änderungen, Transaktionen über mehrere Datensätze und komplexe Abfragen.

## Produkte

### AWS S3

Der vollständig verwaltete Objektspeicher-Dienst von Amazon (Simple Storage Service).
API wird von vielen anderen Anbietern übernommen.

### Garage

Ein S3-kompatibler, verteilter Objektspeicher zum Selbsthosten im kleinen bis mittleren Maßstab, entwickelt von
Deuxfleurs als freie Software. [Doku](https://garagehq.deuxfleurs.fr/documentation/quick-start/)

- **Betrieb:** auf eigener Hardware
- **Schwerpunkt:** leichtgewichtig, Verteilung über mehrere Standorte
- **Redundanz:** Kopien, kein Erasure Coding
- **Einschränkungen:** keine Versionierung, kein Object Lock, nur ein Teil der S3-API

## Umsetzung in RecipeMate

### Überblick

Bilder liegen in einem Garage-Bucket, nicht in der Datenbank. Das Backend speichert nur den **Key** des Bildes in der
Tabelle `images` und stellt **Presigned URLs** aus. Der Browser lädt Bilder direkt hoch und herunter, die Bilddaten
laufen nie durch das Backend.

```mermaid
sequenceDiagram
    participant FE as Frontend
    participant BE as Backend
    participant DB as Postgres
    participant S3 as Garage
    FE ->> BE: GET /api/images/uploadUrl?contentType=image/png
    BE ->> DB: ImageEntity (RESERVED) speichern
    BE -->> FE: { key, url }
    FE ->> S3: PUT url (Bilddatei)
    FE ->> BE: Rezept/Ordner speichern mit imageKeys
    BE ->> S3: HEAD key (existiert? Typ? Größe?)
    BE ->> DB: Status ACTIVE
    FE ->> BE: GET /api/images/downloadUrl?key=...
    BE -->> FE: { key, url }
    FE ->> S3: GET url
```

### Ablauf

1. **Upload-URL anfordern:** `GET /api/images/uploadUrl` prüft den Content-Type, erzeugt den Key
   `users/<user-id>/<uuid>`, speichert ein `ImageEntity` mit Status `RESERVED` und gibt eine Presigned-PUT-URL zurück
   (gültig 5 Minuten, an den Content-Type gebunden).
2. **Hochladen:** Das Frontend lädt die Datei per `PUT` direkt zu Garage (`putFile.ts`, `useImageUpload.ts`).
3. **Verknüpfen:** Beim Speichern eines Rezepts (`imageKeys`) oder Ordners (`imageKey`) lädt
   `ImageStorageService.loadReservedImages`
   die Bilder. Geprüft wird:
    - Keys sind eindeutig, gehören dem User und haben Status `RESERVED`.
    - Das Objekt existiert in Garage (`HEAD`), Content-Type ist erlaubt, Größe ≤ 10 MB.

   Danach setzt die Entity (`RecipeEntity` / `FolderEntity`) den Status auf `ACTIVE`.
4. **Anzeigen:** `GET /api/images/downloadUrl` prüft, ob das Bild dem User gehört, und gibt eine Presigned-GET-URL
   zurück (gültig 15 Minuten).

### Vom Backend erzeugte Bilder

Beim [Bild-Import im Chat](ai-image-import.md) schneidet das Backend Teilbilder aus und lädt sie selbst hoch
(`ImageStorageService.storeImage`, ohne Presigned URL). Sie werden wie ein Presigned Upload als `RESERVED`
gespeichert und beim Verknüpfen mit einem Rezept `ACTIVE`. Die Originalbilder aus dem Chat werden nie gespeichert.

### Garbage Collection

Bilder, die hochgeladen, aber nie verknüpft wurden, bleiben `RESERVED`. Ein Job (`imageGarbageCollector`, montags 6 Uhr
Europe/Berlin) löscht alle `RESERVED`-Bilder, die älter als 24 Stunden sind: erst in Garage (`DeleteObjects`, Batches
à 1000), dann in der Datenbank. Schlägt das Löschen eines Objekts fehl, bleibt der DB-Eintrag für den nächsten Lauf
erhalten.

### Regeln

| Regel               | Wert                                    | Ort                                       |
|---------------------|-----------------------------------------|-------------------------------------------|
| Erlaubte Typen      | `image/jpeg`, `image/png`, `image/webp` | Backend und Frontend                      |
| Max. Größe          | 10 MB (Backend), 5 MB (Frontend)        | `ImageStorageService`, `imageUploadUtils` |
| Max. Bilder/Rezept  | 5                                       | Frontend (`MAX_IMAGE_AMOUNT`)             |
| Upload-URL gültig   | 5 Minuten                               | `ImageStorageService`                     |
| Download-URL gültig | 15 Minuten                              | `ImageStorageService`                     |

### Code

| Datei                                            | Aufgabe                                                    |
|--------------------------------------------------|------------------------------------------------------------|
| `config/ImageStorageConfig.java`                 | `S3Client` und `S3Presigner` (AWS SDK, Path-Style-Zugriff) |
| `service/image_storage/ImageStorageService.java` | URLs ausstellen, Bilder prüfen und speichern, Garbage Collection |
| `boundary/controller/ImageUiController.java`     | Endpunkte `/api/images/uploadUrl` und `/downloadUrl`       |
| `entity/image/ImageEntity.java`                  | Key, Besitzer, Erstellzeit, Status `RESERVED` / `ACTIVE`   |
| `frontend/src/common/hooks/useImageUpload.ts`    | Validierung und Upload für antd `Upload`                   |
| `frontend/src/common/hooks/useImageUrls.ts`      | Download-URLs für Keys laden                               |

### Lokale Entwicklung

`mise run dev:db` startet Garage aus `compose.yaml`:

- **`garage`**: Single-Node (`replication_factor = 1`), S3-API auf `localhost:3900`, Region `garage`. Access Key und
  Bucket werden beim Start aus `.env` angelegt (`--single-node --default-bucket`). Konfiguration: `docker/garage/garage.toml`.
- **`garage-init`**: setzt einmalig die CORS-Regeln aus `docker/garage/cors.json`, damit der Browser von `localhost:5173` die
  Presigned URLs nutzen darf (`GET`, `PUT`, `HEAD`).

Benötigte Variablen in `.env` (siehe `.env.example`): `S3_ENDPOINT`, `S3_REGION`, `S3_ACCESS_KEY`, `S3_SECRET_KEY`,
`S3_BUCKET_NAME`, `GARAGE_RPC_SECRET`, `GARAGE_ADMIN_TOKEN`. `S3_REGION` muss mit `s3_region` in `garage.toml`
übereinstimmen, sonst lehnt Garage die Signaturen ab.

Hilfs-Tasks:

- `mise run s3:stats`: Anzahl und Größe der Objekte im Bucket
- `mise run s3:exists <key>`: prüft, ob ein Key im Bucket existiert

### Offene Punkte

- Objekte von `ACTIVE`-Bildern werden nie aus Garage gelöscht, auch wenn Rezept oder Ordner gelöscht werden
  (`RecipeEntity.removeImage` ist
  nicht implementiert).
- Größenlimit unterscheidet sich zwischen Frontend (5 MB) und Backend (10 MB).
- `compose.prod.yaml` enthält noch keinen Object Storage.
