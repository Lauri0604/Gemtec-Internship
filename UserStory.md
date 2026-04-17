# User Stories - Gemtec Projekt

Dieses Dokument enthält die formulierten User Stories und Epics basierend auf den ursprünglichen Projektanforderungen.

## Epic 1: Personen- und Gruppenmanagement (Backend & Frontend)
**Technologie-Stack:** Java (Quarkus), PostgreSQL, Vue.js, Vuetify

### US 1.1: Verwaltung von Personen
* **Als** Administrator
* **möchte ich** Personen im System anlegen, abrufen, aktualisieren und löschen können (REST: GET, PUT, POST, DELETE),
* **um** die Personendatenbank stets aktuell zu halten.
* **Akzeptanzkriterien:**
  * Personen können im Frontend über die UI verwaltet werden.
  * Daten werden persistent in der PostgreSQL-Datenbank gespeichert.

### US 1.2: Verwaltung von Gruppen
* **Als** Administrator
* **möchte ich** Gruppen erstellen, abrufen, bearbeiten und löschen können (REST: GET, PUT, POST, DELETE),
* **um** Personen für Benachrichtigungen sinnvoll organisieren zu können.
* **Akzeptanzkriterien:**
  * Übersicht aller bestehenden Gruppen im Frontend sichtbar.
  * Gruppen-Daten werden ebenfalls im Backend verwaltet.

### US 1.3: Gruppenzuordnung
* **Als** Administrator
* **möchte ich** Personen zu einer bestehenden Gruppe hinzufügen oder aus dieser entfernen können,
* **um** flexibel steuern zu können, wer zu welcher Basisgruppe gehört.

### US 1.4: Status von Personen verwalten
* **Als** Administrator
* **möchte ich** bestimmte Personen aktivieren oder deaktivieren können,
* **um** sie temporär von Benachrichtigungen auszunehmen, ohne sie komplett löschen zu müssen.


## Epic 2: Telegram Bot & Benachrichtigungen

### US 2.1: Nachrichtenversand an Gruppen
* **Als** System/Administrator
* **möchte ich** eine Nachricht, die mit einem Bestätigungs-Button (Inline-Keyboard) versehen ist, per Telegram an definierte Personengruppen senden können,
* **um** gezielt Rückmeldungen oder Bestätigungen von den Mitgliedern einzuholen.

### US 2.2: Bestätigung durch Nutzer
* **Als** Telegram-Nutzer (Empfänger)
* **möchte ich** unterhalte der empfangenen Nachricht einen Button drücken können,
* **um** einfach und schnell zurückzumelden, dass ich die Aufgabe übernehme oder den Inhalt bestätige.

### US 2.3: Erfolgs-Feedback
* **Als** Telegram-Nutzer (Empfänger)
* **möchte ich** nach dem Klick auf den Bestätigungs-Button eine Bestätigungsnachricht erhalten,
* **um** sicherzugehen, dass meine Rückmeldung erfolgreich vom System registriert wurde.

### US 2.4: Synchronisierung der restlichen Empfänger
* **Als** System (Java Backend)
* **möchte ich**, sobald eine Person durch den Button bestätigt hat, die offene Nachricht bei den restlichen Empfängern der Gruppe entsprechend aktualisieren oder entfernen,
* **um** zu vermeiden, dass mehrere Personen fälschlicherweise dieselbe Aufgabe annehmen.
