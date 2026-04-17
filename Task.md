# Projektaufgabe

Dieses Projekt wurde als Aufgabe für ein Praktikum bei der Gemtec GmbH bearbeitet. Ziel der Aufgabe war die Entwicklung einer webbasierten Anwendung zur Verwaltung von Personen und Gruppen mit einem integrierten Benachrichtigungssystem.

## Funktionalitäten und Anforderungen

- **Zentrale Datenverwaltung:**
  - Dauerhafte und sichere Speicherung aller anfallenden Daten.
  - Verwaltung von Personen (Erstellen, Anzeigen, Aktualisieren und Löschen von Datensätzen).
  - Verwaltung von Gruppen (Erstellen, Anzeigen, Aktualisieren und Löschen von Datensätzen).
  - Verwaltung von Nachrichten (Senden, Anzeigen, Aktualisieren und Löschen von Datensätzen).

- **Benutzeroberfläche:**
  - Entwicklung einer webbasierten, interaktiven und benutzerfreundlichen Oberfläche.
  - Übersichtliche Darstellung bestehender Personen, Gruppen und gesendeter Nachrichten.
  - Detaillierte Bearbeitung im System:
    - Bestehende und neue Personen zu einer Gruppe hinzufügen.
    - Den Status von Personen innerhalb der Gruppe ändern (aktivieren oder deaktivieren).

- **Benachrichtigungssystem (Bot-Integration):**
  - Anbindung eines Messenger-Dienstes zum automatisierten Versenden von Nachrichten.
  - Verschickte Nachrichten sollen einen interaktiven Bestätigungs-Button für die Empfänger enthalten.
  - Sobald ein Empfänger die Nachricht über den Button bestätigt:
    - Erhält der Bestätigende eine Rückmeldung (Bestätigungs-Nachricht).
    - Wird serverseitig gesteuert, dass die ausstehende Nachricht bei allen anderen Empfängern der Gruppe gelöscht bzw. zurückgezogen wird.