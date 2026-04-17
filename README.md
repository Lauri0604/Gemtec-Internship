
[**👉 Zur Aufgabenstellung (Task.md)**](./Task.md)

## 🚀 Kernfunktionen

- **Personen- & Gruppenverwaltung (CRUD)**: Intuitive Verwaltungsoberfläche für das Anlegen, Bearbeiten, Löschen und Zuweisen von Personen zu Benutzergruppen.
- **Telegram Bot Integration**: Zielgerichteter Versand von Nachrichten an Gruppenmitglieder via Telegram direkt aus dem Frontend.
- **Interaktive Bestätigungs-Buttons**: Telegram-Nachrichten enthalten Bestätigungs-Buttons (Callbacks). Bestätigungen werden per Webhook an das Backend gemeldet und verarbeitet.
- **Live-Status**: Der Sendestatus (`PENDING`, `SENT`, `FAILED`) sowie Lesebestätigungen werden erfasst und im Nachrichtenverlauf des Frontends bereitgestellt.
- **Modernes Dashboard**: Responsive Webanwendung, die auf Vue.js und Vuetify basiert.

## 🛠️ Tech-Stack

### Backend
- **Framework**: Java mit [Quarkus](https://quarkus.io/)
- **API**: RESTEasy (JAX-RS) für REST-Endpunkte
- **ORM / Datenbank-Zugriff**: Hibernate ORM mit Panache
- **Telegram-Anbindung**: `pengrad` (Java Telegram Bot API)

### Datenbank
- **System**: PostgreSQL
- **Bereitstellung**: Docker-Compose

### Frontend
- **Framework**: Vue 3 (Composition API)
- **Tooling**: Vite
- **UI-Bibliothek**: Vuetify 3
- **State-Management & Routing**: Pinia, Vue Router

---

## 📁 Projektstruktur

```text
.
├── README.md                 # Diese Datei
├── backend/                  # Java/Quarkus Backend (REST-API & Bot-Logik)
├── frontend/telegram-bot/    # Vue 3 / Vite Frontend (Dashboard)
├── db-data/                  # Docker-Compose und Konfiguration für PostgreSQL
├── Features.md               # Detaillierte Featureübersicht und Endpunkt-Beschreibung
├── Task.md                   # Ausformulierte Praktikumsaufgabe (nicht-technisch)
└── UserStory.md              # User Stories
```

---

## ⚙️ Lokale Entwicklungsumgebung starten

### 1. Datenbank & pgAdmin starten
Stelle sicher, dass Docker installiert ist und läuft.
```bash
cd db-data
docker-compose up -d
```
Dies startet die Datenbank (`mein-postgres`) sowie ein Tool zur Datenbankverwaltung (`mein-pgadmin`).  
**Tipp:** Wenn die Docker-Container einmal erstellt wurden, kannst du sie nach einem Stopp alternativ auch direkt so wieder starten:
```bash
docker start mein-postgres
docker start mein-pgadmin
```
Die pgAdmin Verwaltungsoberfläche ist danach unter `http://localhost:8080/` in deinem Browser erreichbar.

### 2. Backend starten (Quarkus)
Da der pgAdmin-Docker-Container standardmäßig Port `8080` belegt, würde ein normaler Quarkus-Start fehlschlagen. Wir zwingen Quarkus also einfach auf Port `8081`:
```bash
cd backend
./mvnw compile quarkus:dev -Dquarkus.http.port=8081
```
Das Backend (inkl. Hot-Reload) ist nun erreichbar unter `http://localhost:8081/`.

### 3. Frontend starten (Vue 3)
Wechsele in das Projektverzeichnis des Frontends, installiere die Abhängigkeiten und starte den Dev-Server:
```bash
cd frontend/telegram-bot
npm install
npm run dev
```
Das Frontend ist im Standardfall über `http://localhost:5173/` in deinem Browser erreichbar.

---

## 🤖 Telegram Bot einrichten

Die Telegram-Funktionalitäten basieren auf einem echten Bot, der mit der Anwendung kommuniziert.
1. Erstelle über den **[@BotFather](https://t.me/botfather)** auf Telegram einen neuen Bot.
2. Kopiere den Access-Token, den du vom BotFather erhältst.
3. Trage den Token in der Backend-Konfiguration (`backend/src/main/resources/application.properties`) ein.
4. Für lokale Webhook-Tests (Bestätigungs-Buttons) kann ggf. ein Tool wie **ngrok** eingesetzt werden, da Telegram eine öffentlich erreichbare HTTPS-URL (`/api/telegram/webhook`) für Callbacks benötigt.

### 🌐 Lokalen Webhook (ngrok) starten

Damit Telegram Callbacks wie Button-Klicks an deine lokale Entwicklungsumgebung senden kann, muss der Backend-Port (`8081`) temporär von außen erreichbar sein.

1. Installiere [ngrok](https://download.ngrok.com) (falls noch nicht vorhanden).
2. Führe in einem neuen Terminal-Fenster den folgenden Befehl aus:
   ```bash
   ngrok http 8081
   ```
3. Kopiere aus der ngrok-Ausgabe die generierte **Forwarding HTTPS-URL** (z. B. `https://<deine-id>.ngrok-free.app`).
4. Registriere diese URL als Webhook bei Telegram. Dafür hast du zwei Möglichkeiten:

   **Möglichkeit 1: Direkt über das ngrok Terminal (curl)**
   ```bash
   curl -X POST "https://api.telegram.org/bot<DEIN_BOT_TOKEN>/setWebhook?url=https://<deine-id>.ngrok-free.app/api/telegram/webhook"
   ```

   **Möglichkeit 2: Über den Webbrowser**
   Rufe einfach den folgenden Link in deinem Browser auf:
   `https://api.telegram.org/bot<DEIN_BOT_TOKEN>/setWebhook?url=https://<deine-id>.ngrok-free.app/api/telegram/webhook`

Alle Telegram-Antworten werden danach von ngrok direkt an die lokale Quarkus-Instanz durchgereicht.

---

## 📄 Weiterführende Dokumentation

- **[Task.md](./Task.md)**: Die genaue Praktikumsaufgabe in menschlicher Sprache (ohne Technologie-Fokus).
- **[Features.md](./Features.md)**: Detaillierte Übersicht aller Module, Entitäten und REST-Routen.
- **[UserStory.md](./UserStory.md)**: User Stories.