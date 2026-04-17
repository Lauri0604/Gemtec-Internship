# Features und Komponenten

## Projektübersicht

Dieses Projekt besteht aus drei Hauptbereichen:
- `backend/`: Java-REST-API mit Quarkus und PostgreSQL
- `frontend/telegram-bot/`: Vue 3 + Vuetify Web-Frontend für Personen-, Gruppen- und Nachrichtenverwaltung
- `db-data/`: PostgreSQL-Datenbankdaten und Docker-Compose-Konfiguration

Zusätzlich gibt es generierte/nutzbare Diagramme in `output/`.

---

## Root-Dateien

- `README.md`
  - Einstiegspunkt, Projektübersicht mit Kernfunktionen des Backends, der Datenbank, Frontend und Telegram-Bot.
- `Task.md`
  - Aufgabe für das Praktikum bei der Gemtec GmbH.
- `UserStory.md`
  - Definition der User Stories und funktionalen Anforderungen.

---

## Backend

### `backend/pom.xml`
- Maven-Build-Konfiguration für das Quarkus-Projekt.
- Definiert Abhängigkeiten, Plugins und Build-Schritte für Packaging, Tests und Native Builds.

### `backend/README.md`
- Anleitung zum Starten des Quarkus-Backends.
- Beschreibt Dev-Modus, Packaging, Native Build und zugehörige Quarkus-Guides.

### `backend/src/main/resources/application.properties`
- Quarkus-Konfiguration und Datenbank-/Telegram-Bot-Parameter.
- Verwendet wahrscheinlich Einstellungen wie JDBC-URL, Benutzername, Passwort und Telegram-Bot-Token.

### `backend/src/main/resources/import.sql`
- Startdaten für die Datenbank beim ersten Hochfahren.

### `backend/src/main/java/de/gemtec/entity`
- `Person.java`
  - Datenbank-Entität für Personen.
  - Enthält `name`, `aktiv`, `telegramChatId` und Many-to-Many-Beziehung zu `Group`.
- `Group.java`
  - Datenbank-Entität für Gruppen.
  - Enthält `name` und Owning-Seite der Many-to-Many-Beziehung zu `Person`.
- `Message.java`
  - Datenbank-Entität für versendete Nachrichten.
  - Enthält `title`, `content`, `sentAt`, `status`, `errorMessage`, `assigneeName` und Referenz auf `Group`.
- `MessageDelete.java`
  - Entität zur Speicherung von Telegram-Nachrichten-IDs für Lösch-/Edit-Operationen.
  - Spannt Relation zu `Person` und `Message` auf.

### `backend/src/main/java/de/gemtec/resource`
- `PersonResource.java`
  - REST-Controller für `/api/person`.
  - GET `/api/person`: Alle Personen als DTO zurückgeben.
  - GET `/api/person/{id}`: Einzelne Person laden.
  - POST `/api/person`: Neue Person anlegen, optional Gruppen zuweisen.
  - PUT `/api/person/{id}`: Person aktualisieren, bestehende Gruppenbeziehungen anpassen.
  - DELETE `/api/person/{id}`: Person löschen und Gruppenbeziehungen aufräumen.
  - Enthält DTO-Klassen `PersonDTO` und `PersonRequest` sowie Validierung für Name und Gruppen-IDs.

- `GroupResource.java`
  - REST-Controller für `/api/group`.
  - GET `/api/group`: Alle Gruppen zurückgeben.
  - GET `/api/group/{id}`: Einzelne Gruppe laden.
  - POST `/api/group`: Gruppe anlegen, optional Personen zuweisen, Name validieren.
  - PUT `/api/group/{id}`: Gruppe bearbeiten, Name prüfen und neue Personenliste speichern.
  - DELETE `/api/group/{id}`: Gruppe löschen.
  - Definiert `GroupDTO`, `GroupRequest` und `ErrorResponse`.

- `MessageResource.java`
  - REST-Controller für `/api/message`.
  - GET `/api/message`: Alle Nachrichten zurückgeben.
  - POST `/api/message/send`: Nachricht an eine ausgewählte Gruppe senden.
    - Gruppendaten laden.
    - Nur aktive Personen mit gültiger `telegramChatId` versenden.
    - Nachricht als `Message` persistieren und `TelegramService` aufrufen.
    - Status `PENDING`, `SENT` oder `FAILED` auswerten.
  - DELETE `/api/message/{id}`: Telegram-Nachricht anhand gespeicherter `MessageDelete`-Datensätze bei allen Empfängern löschen.
  - ToDo: PUT `/api/message/{id}`: Bestehende Nachricht editieren und bei allen Empängern in Telegram aktualisieren.
  - Unterstützt Markdown-Escaping und Fehlerbehandlung.

- `TelegramWebhookResource.java`
  - REST-Controller für `/api/telegram/webhook`.
  - Empfängt Webhook-JSON von Telegram.
  - Verarbeitet Callback-Queries mit `verify:{messageId}`.
  - Sucht Person anhand `telegramChatId` und schreibt `assigneeName` in das zugehörige `Message`-Objekt.
  - Löscht die ursprüngliche Telegram-Anfrage bei allen Personen über die gespeicherten `MessageDelete`-Einträge.
  - Sendet dem Bestätigenden (Assignee) nochmal eine Bestätigungsnachricht.
  - Antwortet auf Telegram Callback-Query und protokolliert den Vorgang.
  - Enthält DTO-Klassen für Telegram-Update, CallbackQuery, User, Message und Chat.

### `backend/src/main/java/de/gemtec/service`
- `TelegramService.java`
  - Kapselt Telegram Bot-Logik über die `pengrad`-Bibliothek.
  - Setzt Webhook mit `SetWebhook`.
  - `sendMessage(chatId, text)`: Einfaches Senden einer Telegram-Nachricht.
  - `sendMessageWithButton(...)`: Generische Methode zum Senden von Nachrichten mit Inline-Buttons.
  - `sendMessageWithVerifyButton(chatId, text, messageId)`: Sendet Nachricht mit Inline-Button zur Verifikation (`verify:{messageId}`).
  - `sendMessageWithCancelButton(chatId, text, messageId)`: Sendet Nachricht mit Abbrechen-Button (not used yet).
  - `answerCallbackQuery(callbackQueryId, text)`: Sendet Antwort auf Callback-Query.
  - `sendMessageToGroup(...)`: Versendet eine Nachricht an mehrere Empfänger, speichert `MessageDelete`-Datensätze und protokolliert Erfolg/Fehler.
  - `deleteMessageCopies(Message message)`: Löscht eine Telegram-Nachricht bei allen hinterlegten Empfängern (z.B. nach Bestätigung).
  - `deleteMessage(chatId, messageId)`: Löscht eine spezifische Telegram-Nachricht.
  - `editMessage(chatId, messageId, newText)`: Bearbeitet den Text einer spezifischen Telegram-Nachricht nachträglich.
  - Hilfsmethoden: `escapeMarkdown(String)` und `safeValue(String)`.

### Backend-Tests
- `backend/src/test/java/de/gemtec/GreetingResourceTest.java`
- `backend/src/test/java/de/gemtec/GreetingResourceIT.java`
  - Standard-Quarkus-Testklassen aus dem Template.

---

## Frontend: `frontend/telegram-bot/`

### `package.json`
- Projektkonfiguration für Vue 3 / Vite.
- `scripts` für `dev`, `build`, `preview`, `test:unit`, `test:e2e`, `lint`.
- Abhängigkeiten: `vue`, `vue-router`, `pinia`, `vuetify`, `vite-plugin-vuetify`.

### `src/main.ts`
- Erstellt Vue-App.
- Bindet `router` und `vuetify` ein.
- Definiert globale Vuetify-Konfiguration und Icon-Setup.

### `src/router/index.ts`
- Vue Router Setup.
- Routen:
  - `/personen` → `PersonenView.vue`
  - `/gruppen` → `GruppenView.vue`
  - `/nachrichten` → `NachrichtenView.vue`
- Root `/` leitet auf `/personen` weiter.

### `src/App.vue`
- App-Shell mit Navigation Drawer und Toolbar.
- Menüpunkte für Personen, Gruppen und Nachrichten.
- Anzeige des aktuellen Bereichs über `router-view`.

### `src/views/PersonenView.vue`
- Personenverwaltung.
- Listet Personen in einer Tabelle mit Name, Aktiv-Status, Telegram Chat ID und Gruppen.
- Unterstützt:
  - Hinzufügen einer neuen Person
  - Bearbeiten einer Person
  - Löschen einer Person
- Formularfelder:
  - Name
  - Telegram Chat ID
  - Aktiv-Status
  - Gruppen-Auswahl
- API-Aufrufe:
  - GET `/api/person`
  - GET `/api/group`
  - POST `/api/person`
  - PUT `/api/person/{id}`
  - DELETE `/api/person/{id}`

### `src/views/GruppenView.vue`
- Gruppenverwaltung.
- Listet Gruppen in einer Tabelle mit Name und zugewiesenen Personen-IDs.
- Unterstützt:
  - Gruppe anlegen
  - Gruppe bearbeiten
  - Gruppe löschen
- Formularfelder:
  - Gruppenname
  - Personen-Auswahl
- API-Aufrufe:
  - GET `/api/group`
  - GET `/api/person`
  - POST `/api/group`
  - PUT `/api/group/{id}`
  - DELETE `/api/group/{id}`

### `src/views/NachrichtenView.vue`
- Nachrichtenverwaltung und Verlauf.
- Zwei Tabs:
  - `send`: Nachricht an ausgewählte Gruppe senden.
  - `history`: Verlauf der gesendeten Nachrichten anzeigen.
- Key-Features:
  - Gruppenauswahl
  - Nachrichtentitel und -text
  - Vorschau aktiver Empfänger
  - Sendebutton für `/api/message/send`
  - Löschbutton zum Zurücksetzen des Formulars
  - Verlaufstabelle mit Filtern und Aktionen
  - Zwecks Aktualisierung Polling alle 10 Sekunden
- API-Aufrufe:
  - GET `/api/group`
  - GET `/api/person`
  - GET `/api/message`
  - POST `/api/message/send`
  - DELETE `/api/message/{id}`

### `src/old temp/`
- Alte Beispiel-Template-Dateien aus dem ursprünglichen Vue-Template.
- Sie werden aktuell nicht aktiv verwendet.

---

## Datenbank / Infrastruktur

### `db-data/docker-compose.yml`
- Docker Compose Konfiguration für die PostgreSQL-Datenbank.
- Stellt vermutlich den DB-Container und ggf. Volumes/Netzwerk bereit.

### `db-data/db-data/`
- Enthält die PostgreSQL-Datenbankdatenbank-Dateien und Konfigurationsdateien.
- Wichtige Dateien:
  - `postgresql.conf`, `pg_hba.conf`, `pg_ident.conf`
  - WAL- und Systemdaten im `base/`, `global/`, `pg_wal/`, etc.

---

## Zusammenfassung der wichtigsten Funktionen

- Personen verwalten:
  - Anlegen, aktualisieren, löschen
  - Aktiv/Deaktiv-Status
  - Telegram Chat ID speichern
  - Personen Gruppen zuweisen
- Gruppen verwalten:
  - Anlegen, aktualisieren, löschen
  - Personen einer Gruppe zuweisen
- Nachrichtenversand über Telegram:
  - Nachricht an alle aktiven Gruppenmitglieder senden
  - Inline-Button zur Verifikation
  - Webhook-Auswertung zur Bestätigung von Nachrichten
  - Nachrichten bei allen Empfängern löschen (automatisch bei Bestätigung oder via API)
  - ToDo: Versendete Nachrichten im Nachhinein editieren
  - Nachrichtenstatus speichern und auswerten
- Frontend-Steuerung:
  - Verwaltungsoberfläche für Personen, Gruppen und Nachrichten
  - Echtzeit-Historie und Filter
  - Moderne Vue 3 + Vuetify UI
