**Release:** 2. Release · **Priority:** Should · [**Epic**](https://github.com/Luitzzi/RecipeMate/issues/50)

## Goal

Transaktionale E-Mails aus dem Backend versenden (aktuell: Proof-of-Concept-Endpunkt; geplant: Resend als
Produktions-SMTP-Anbieter).

## Features

- Template-basierter Mailversand (Thymeleaf)
- Asynchroner Versand, Retry bei transienten SMTP-Fehlern
- Lokale Entwicklung gegen Mailpit

## Umsetzung in RecipeMate

### Überblick

Jeder Versand läuft über `EmailService.sendTemplateMail(...)`. Die Methode rendert ein Thymeleaf-Template zu HTML,
baut die `MimeMessage` und delegiert den eigentlichen Versand an `MailDeliveryService`. Diese Aufteilung ist bewusst:
`@Retryable` läuft über einen Spring-AOP-Proxy und würde bei einem Aufruf innerhalb derselben Klasse (Self-Invocation)
wirkungslos bleiben.

```mermaid
sequenceDiagram
    participant Caller as Aufrufender Service
    participant ES as EmailService
    participant MDS as MailDeliveryService
    participant SMTP as SMTP-Server (Mailpit / Resend)
    Caller ->> ES: sendTemplateMail(to, subject, template, variables, locale)
    Note over ES: läuft async auf mailTaskExecutor
    ES ->> ES: Thymeleaf rendert Template zu HTML
    ES ->> MDS: send(MimeMessage)
    MDS ->> SMTP: send
    alt Transport schlägt fehl (MailException)
        SMTP --) MDS: Fehler
        MDS ->> SMTP: Retry (bis zu 3x, Backoff)
        SMTP --) MDS: endgültiger Fehler
        MDS ->> MDS: @Recover wirft MailSendFailedException
    end
    MDS -->> ES: ok / Exception
    ES -->> Caller: CompletableFuture<Void>
```

### Verwendung durch andere Services

```java
@Service
@RequiredArgsConstructor
public class SomeOtherService {
    private final EmailService emailService;

    public void notifyUser() {
        emailService.sendTemplateMail(
                "user@example.com",
                "Betreff",
                "welcome",                  // Template-Name ohne .html, unter templates/mail/
                Map.of("name", "Max"),      // Variablen fürs Template
                Locale.GERMAN               // keine automatische User-Locale, siehe "Offene Punkte"
        ).join();                          // s. u. – ohne join()/get() bleibt ein Fehlschlag unsichtbar
    }
}
```

Voraussetzung ist ein Thymeleaf-Template unter `backend/src/main/resources/templates/mail/<name>.html` mit
`th:text="${variable}"` für jede übergebene Variable.

**Fehlerbehandlung:** Nach Ausschöpfen der Retries wirft `MailDeliveryService` eine `MailSendFailedException`
(unchecked). Wird sie – z.B. über `.join()` in einem Controller – innerhalb eines Request-Threads sichtbar, mappt der
`GlobalExceptionHandler` sie auf ein `ProblemDetail` (Status 500, Titel "Mail could not be sent"). Wer die Exception
selbst behandeln will, fängt sie am Aufrufort ab.

Ob `.join()`/`.get()` aufgerufen wird, entscheidet nur, ob der *Aufrufer* synchron vom Fehlschlag erfährt – verloren
geht ein Fehlschlag in keinem Fall mehr: jeder Sendeversuch wird unabhängig davon in der `mails`-Tabelle protokolliert
(siehe "Historie einsehen").

### Regeln

| Regel                        | Wert                    | Ort                              |
|-------------------------------|--------------------------|-----------------------------------|
| Retry-Versuche                | 3                        | `MailDeliveryService`, `application.properties` (`mail.retry.*`) |
| Retry-Backoff                 | 1s, dann ×2 je Versuch   | `MailDeliveryService`, `application.properties` |
| Async-Thread-Pool              | 2–5 Threads, Queue 50    | `MailConfig#mailTaskExecutor`, `application.properties` (`mail.async.*`) |
| Retry-würdiger Fehler          | `org.springframework.mail.MailException` (Transport, z.B. SMTP down) | `MailDeliveryService` |
| Nicht retry-würdiger Fehler    | `jakarta.mail.MessagingException` (Nachricht fehlerhaft gebaut) | `EmailService`, sofortiger Fehlschlag |
| `to`-Validierung               | muss eine E-Mail-Adresse sein | `MailUiDTO` |
| Max. Länge `subject` / `body`  | 255 / 10.000 Zeichen     | `MailUiDTO` |
| Absenderadresse                | aus `MAIL_FROM`, muss bei echten Anbietern (z.B. Resend) auf einer verifizierten Domain liegen | `EmailService`, `application.properties` (`mail.from`) |

### Code

| Datei                                                           | Aufgabe                                                        |
|------------------------------------------------------------------|------------------------------------------------------------------|
| `config/MailConfig.java`                                        | `JavaMailSender`-Bean, `mailTaskExecutor`, `@EnableAsync`/`@EnableRetry` |
| `service/EmailService.java`                                      | Template rendern, `MimeMessage` bauen, asynchroner Einstiegspunkt |
| `service/MailDeliveryService.java`                                | Eigentlicher Versand mit `@Retryable`/`@Recover`                |
| `service/exception/mail/MailSendFailedException.java`            | Domain-Exception für endgültigen Fehlschlag                     |
| `boundary/controller/EmailUiController.java`                      | `/api/mail` – aktuell ein Test-Endpunkt, kein echter Use Case    |
| `boundary/dto/mail/MailUiDTO.java`                                | Request-DTO für den Test-Endpunkt                                |
| `resources/templates/mail/*.html`                                 | Thymeleaf-Templates, ein File pro Mail-Art                       |
| `entity/mail/MailEntity.java`                                     | Audit-Datensatz pro Sendeversuch (`PENDING`/`SENT`/`FAILED`)     |
| `repository/MailRepository.java`                                  | JPA-Repository für `MailEntity`                                 |

### Lokale Entwicklung

`mise run dev:db` startet Mailpit (`compose.yaml`) mit – SMTP auf `localhost:1025`, Web-UI auf
[`localhost:8025`](http://localhost:8025), kein Auth/TLS nötig.

Benötigte Variablen in `.env` (siehe `.env.example`): `MAIL_HOST`, `MAIL_PORT`, `MAIL_USERNAME`, `MAIL_PASSWORD`,
`MAIL_SMTP_AUTH_ENABLED`, `MAIL_SMTP_TLS_ENABLED`, `MAIL_FROM`. Für Mailpit bleiben Username/Passwort leer, Auth/TLS
auf `false`, `MAIL_FROM` kann eine beliebige Adresse sein (Mailpit prüft sie nicht).

Versendete Mails landen ausschließlich in Mailpit, nie bei echten Empfängern – zum Testen einfach die Weboberfläche
öffnen.

### Historie einsehen

Jeder Sendeversuch wird als `MailEntity` in der Tabelle `mails` protokolliert (`PENDING` beim Start, danach `SENT`
oder `FAILED` inkl. Fehlermeldung) – auch wenn der Aufrufer das `CompletableFuture` nicht abwartet. Die Zeile enthält
außerdem Template-Name, Locale und die Template-Variablen als JSON, sodass ein fehlgeschlagener Versand bei Bedarf
später aus der DB heraus rekonstruierbar wäre (ein Resend-Mechanismus selbst existiert noch nicht).

Zugriff aktuell nur über die Datenbank, nicht über einen Endpunkt (im Backend gibt es kein Rollen-/Admin-Konzept,
ein offener `/api/mail/history`-Endpunkt würde jedem eingeloggten User jede Mail-Adresse/jeden Betreff zeigen):

- `mise run mail:stats`: Anzahl Mails je Status
- `mise run mail:failed`: die letzten 20 fehlgeschlagenen Mails mit Fehlermeldung

### Produktion

Ein Wechsel auf einen echten Anbieter braucht keine weitere Code-Änderung.

| Variable                  | Wert für Resend                        |
|----------------------------|-----------------------------------------|
| `MAIL_HOST`                | `smtp.resend.com`                       |
| `MAIL_PORT`                | `587`                                   |
| `MAIL_USERNAME`            | `resend` (literal, kein Account-Name)   |
| `MAIL_PASSWORD`            | Resend-API-Key                          |
| `MAIL_SMTP_AUTH_ENABLED`   | `true`                                  |
| `MAIL_SMTP_TLS_ENABLED`    | `true`                                  |
| `MAIL_FROM`                | Adresse auf einer in Resend verifizierten Domain (DNS: SPF/DKIM) |

### Offene Punkte

- `/api/mail` ist ein generischer Test-Endpunkt ohne Berechtigungsprüfung über den eigentlichen Inhalt hinaus: jeder
  eingeloggte User kann an jede beliebige Adresse senden. Für echte Use Cases sollte es pro Anwendungsfall einen
  eigenen, berechtigungsgeprüften Aufruf geben statt diesen offenen Endpunkt zu nutzen.
- Keine User-Locale: `sendTemplateMail` bekommt die `Locale` als Parameter, es gibt aber keinen Mechanismus, die
  tatsächliche Sprachpräferenz eines Users zu ermitteln (kein Feld in `UserEntity`, kein JWT-Claim).
- Registrierung/Passwort-Reset laufen nicht über dieses Feature, sondern sollen über Keycloaks eigene
  SMTP-Konfiguration laufen (noch nicht eingerichtet, siehe `docker/keycloak/import/recipemate-realm.json`).
- Resend ist noch nicht angebunden – die nötigen `MAIL_*`-Werte sind oben dokumentiert, aber noch nicht in einer
  produktiven `.env` gesetzt; dafür ist ein Resend-Account mit verifizierter Sendedomain nötig. `compose.prod.yaml`
  braucht dafür keinen eigenen Mailserver-Container, da Resend extern per SMTP angesprochen wird.
