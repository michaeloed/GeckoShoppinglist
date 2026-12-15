# Backend-Anforderungen und Frontend-Schnittstelle

Stand: 15.12.2026

Dieses Dokument ist die gemeinsame Grundlage für Backend und Android-Frontend. Es unterscheidet zwischen **Anforderungen**, dem **aktuellen API-Vertrag** und **offenen Entscheidungen**. Geplante Funktionen sind nicht automatisch implementiert. Die Android-spezifischen Anforderungen und der dortige Entwicklungsstand stehen ergänzend in [Android_Requirements.md](Android_Requirements.md).

## Ziel und Prioritäten

- Eine private Einkaufslisten-App für die Familie; das Backend soll später zu Hause auf einem Raspberry Pi laufen.
- Der erste Wurf soll einfach und funktional sein. Grundlegender Schutz von Zugangsdaten und Daten ist wichtig, aber aufwendige Absicherung gegen jede Eventualität hat keine Priorität.
- Zuerst soll die Android-App einen vorhandenen Benutzer anmelden und die Einkaufslisten vom Backend anzeigen. Danach folgen weitere Einkaufslistenfunktionen sowie Offline-Nutzung und Synchronisation.
- Aktuell sind alle Listen für jeden angemeldeten Benutzer sichtbar. Für den ersten Familien-Prototyp ist dies zunächst akzeptiert; eine Benutzer- oder Familienzuordnung und deren Regeln sind noch zu klären.
- Der Entwickler möchte selbst programmieren und lernen: kleine, konkrete Schritte, vollständige Testvorgaben und anschließende gemeinsame Prüfung statt umfangreicher fertiger Implementierungen.

## Weitere funktionale Anforderungen

Die folgenden Anforderungen stammen aus der Frontend-Abstimmung und sind noch nicht durch die aktuelle Backend-API abgedeckt:

- Einkaufslisten sollen Einträge enthalten und von mehreren Geräten aus nutzbar und bearbeitbar sein. Einzelheiten zu Feldern und Bedienung der Einträge sind noch offen.
- Die Android-App soll Listen und Einträge lokal speichern und offline bearbeitbar halten. Lokale Änderungen dürfen bei Verbindungsproblemen nicht verloren gehen und sollen später mit dem Server abgeglichen werden.
- Der Server stellt den letztlich gemeinsamen Datenstand bereit. Ein Live-Abgleich ist nicht erforderlich; Änderungen dürfen verzögert auf anderen Geräten erscheinen. Bei Verbindung ist ein regelmäßiger Abgleich mehrmals pro Minute gewünscht, wobei die tatsächliche Ausführung insbesondere im Android-Hintergrund eingeschränkt sein kann.
- Das konkrete Abgleichverfahren, Konfliktregeln und die Behandlung von Löschungen und wiederholten Anfragen sind noch nicht festgelegt. Dafür sind zusätzliche Backend-Schnittstellen erforderlich.

## Status und Rahmen

- Backend: Spring Boot 3.5, Java 21; REST-Endpunkte verwenden JSON.
- API-Pfad: `/api`; Standard-Port von Spring Boot ist `8080` (nicht projektspezifisch überschrieben).
- Persistenz: SQLite unter `./data/gecko-shopping-list.db`; Hibernate aktualisiert das Schema beim Start (`ddl-auto=update`).
- Die Datenbank enthält derzeit Benutzer und Einkaufslisten.
- Android-Client: Java laut aktueller Frontend-Abstimmung. Backend und Android werden auch in getrennten Chat-Sessions bearbeitet; Änderungen an Schnittstellen sollen in beiden Dokumenten abgestimmt werden.
- Lokales HTTP dient der Entwicklung; für den späteren Betrieb ist HTTPS zum Schutz von Zugangsdaten und Tokens vorgesehen. Adresse und konkrete Einrichtung des Raspberry Pi sind noch offen.
- Die folgenden Endpunkte sind im Code implementiert. Andere hier nicht aufgeführte Funktionen sind nicht als bestehende API vorauszusetzen.

## Authentifizierung

Geschützte Endpunkte erwarten:

```http
Authorization: Bearer <accessToken>
```

- Anmeldung gibt ein signiertes JWT (HS256) mit UUID des Benutzers als Subject zurück. Das Token läuft nach einer Stunde ab.
- Der Signaturschlüssel wird über `GECKO_SHOPPING_LIST_JWT_SECRET` als Base64-kodierter Wert konfiguriert.
- Registrierung und Anmeldung sind ohne Token zugänglich. Andere Anfragen erfordern Authentifizierung.
- Ein fehlendes Token wird für geschützte Endpunkte abgewiesen (der aktuelle Controller-Test erwartet `403`). Ein ungültiges oder abgelaufenes Bearer-Token wird mit `401` abgewiesen. Das Frontend muss beide Fälle als abgelehnten Zugriff behandeln, ohne aus `403` allein auf ein abgelaufenes Token zu schließen.
- Die API-Endpunkte `/api/**` sind von der CSRF-Prüfung ausgenommen; HTTP-Sessions, Formularanmeldung und HTTP Basic werden nicht verwendet.
- Für diese private Anwendung bleibt die Benutzerverwaltung vorerst im Backend: Es speichert Benutzerkonten, prüft Passwörter und stellt selbst JWTs aus. Ein externer Identity-Provider ist derzeit nicht vorgesehen.

## Endpunkte

### `POST /api/auth/register`

Registriert einen Benutzer. Erfolgreich: `201 Created`, leerer Response-Body.

```json
{
  "displayName": "Mika",
  "email": "mika@example.com",
  "password": "example-password"
}
```

Validierung: `displayName` ist erforderlich, nicht leer und höchstens 100 Zeichen; `email` ist erforderlich, gültig formatiert und höchstens 255 Zeichen; `password` ist erforderlich und höchstens **72 UTF-8-Bytes** (BCrypt-Limit). Anzeigename und E-Mail werden außen getrimmt; die E-Mail wird für Speicherung und Suche kleingeschrieben. Das Passwort wird als BCrypt-Hash gespeichert.

Fehler: ungültige Eingaben `400`; bereits registrierte E-Mail `409 Conflict` mit Problem-Detail (`detail: "Email already exists"`).

### `POST /api/auth/login`

Meldet einen Benutzer an. Erfolgreich: `200 OK`.

```json
{
  "email": "mika@example.com",
  "password": "example-password"
}
```

Antwort:

```json
{
  "accessToken": "<JWT>"
}
```

Validierung: E-Mail ist erforderlich und gültig formatiert; Passwort ist erforderlich und höchstens 72 UTF-8-Bytes. Die E-Mail-Suche ignoriert Groß-/Kleinschreibung und entfernt äußere Leerzeichen. Ungültige Eingaben ergeben `400`; falsche Zugangsdaten ergeben `401 Unauthorized` (generische Meldung „Invalid email or password“).

### `GET /api/shopping-lists`

Erfordert Authentifizierung. Antwort bei Erfolg: `200 OK`, JSON-Array:

```json
[
  {
    "id": "00000000-0000-0000-0000-000000000001",
    "name": "Wocheneinkauf",
    "createdAt": "2026-12-15T09:00:00Z"
  }
]
```

`id` ist eine UUID, `createdAt` ein ISO-8601-Zeitstempel. Ein leeres Ergebnis ist `[]`.

### `POST /api/shopping-lists`

Erfordert Authentifizierung. Erfolgreich: `201 Created`.

Anfrage:

```json
{
  "name": "Wocheneinkauf"
}
```

`name` muss nicht leer sein und darf höchstens 100 Zeichen umfassen; außenliegende Leerzeichen werden entfernt. Die Antwort enthält dieselben Felder wie ein Element aus `GET /api/shopping-lists` (`id`, `name`, `createdAt`).

Ungültige Eingaben ergeben `400`. Es gibt derzeit keine Endpunkte zum Abrufen einer einzelnen Liste, Ändern oder Löschen einer Liste.

## Fehler- und JSON-Verhalten

- Anfragen mit JSON sollten `Content-Type: application/json` setzen.
- Für ungültige Request-Validierung ist der Status `400` getestet. Ein projektspezifisches, stabiles Fehlerobjekt für Validierungsfehler ist derzeit nicht festgelegt; das konkrete Fehlerformat sollte das Frontend daher nicht als stabilen Vertrag voraussetzen.
- Benutzerdefinierte Fehler für doppelte E-Mail und falsche Zugangsdaten liefern Problem-Details. Fehlerantworten können je nach Sicherheits- oder Framework-Schicht ein anderes Format haben.
- Für Spring Boots Standard-Fehlerantworten sind Stacktraces, Exception-Klassen, Fehlermeldungen und Binding-Fehler deaktiviert. Eigene Exception-Handler müssen weiterhin selbst darauf achten, keine internen Details offenzulegen.
- Ungültiges JSON beim Login wurde nach Freigabe des internen Fehler-Dispatches manuell mit `400 Bad Request` geprüft. Ein automatisierter Integrationstest dafür wurde vorgeschlagen; seine Fertigstellung ist noch nicht bestätigt.

## Bekannte Lücken und offene Abstimmungen

Diese Punkte sind **keine bereits umgesetzten Anforderungen** und sollten vor entsprechender Frontend-Integration geklärt werden:

- **Listen-Zugriff pro Benutzer:** JWTs identifizieren einen Benutzer, aber Einkaufslisten besitzen derzeit keine Benutzerzuordnung. `GET /api/shopping-lists` liefert alle gespeicherten Listen und `POST` speichert ohne Eigentümer. Falls Listen privat sein sollen, müssen Datenmodell und Zugriffskontrolle ergänzt werden.
- **Einträge und Änderungen:** Es gibt noch kein Modell und keine API für Produkte/Positionen (z. B. Menge, erledigt/unerledigt), Reihenfolge oder Änderungen und Löschungen.
- **Offline-Synchronisation:** Das aktuelle API-Modell erzeugt Listen-IDs auf dem Server. Client-IDs oder eine Zuordnung lokaler und serverseitiger IDs, Erkennung von Änderungen, Konflikte, Löschungen sowie wiederholbare Übertragungen sind für den späteren Abgleich noch festzulegen.
- **CORS:** Eine CORS-Konfiguration ist nicht vorhanden. Für den nativen Android-Client ist Browser-CORS nicht erforderlich; bei einem späteren Browser-Frontend auf einem anderen Origin wäre sie abzustimmen.
- **WebSocket/Echtzeit:** Eine WebSocket-Abhängigkeit ist vorhanden, aber es gibt derzeit keine implementierte WebSocket-Konfiguration oder Endpunkte. Echtzeit-Synchronisierung ist daher kein verfügbarer Vertrag.
- **Weitere Authentifizierungsabläufe:** Registrierung gibt kein Token zurück; das Frontend muss anschließend `POST /api/auth/login` aufrufen. Refresh-Token, Logout/Token-Widerruf und Benutzerprofil-Endpunkte sind nicht implementiert. Eine Registrierungsoberfläche für Android ist noch nicht festgelegt. Das Verhalten bei abgelaufenem Token und offline beim App-Start ist noch abzustimmen.
- **Weitere API-Verträge:** Pagination, Sortierung, eindeutige Namen für Listen, Versionierung, Rate-Limits und ein einheitliches Fehlerformat sind nicht festgelegt.

## Frontend-Integrationscheckliste

- [ ] Registrierung mit `displayName`, `email`, `password`; anschließend separat anmelden.
- [ ] Nach erfolgreicher Anmeldung `accessToken` als Bearer-Token mitsenden; dauerhafte Speicherung ist noch nicht entschieden.
- [ ] `401` und `403` als nicht autorisierten Zugriff behandeln; Token-Lebensdauer von einer Stunde berücksichtigen.
- [ ] Beim Erstellen einer Liste `name` senden und Antwortfelder `id`, `name`, `createdAt` verwenden.
- [ ] Vor Implementierung privater Listen klären und sicherstellen, dass Listen serverseitig Benutzern zugeordnet und gefiltert werden.
- [ ] Vor der Offline-Synchronisation Identitäten, Änderungen, Konflikte und Löschungen gemeinsam festlegen.
- [ ] Für einen späteren Browser-Client die CORS-Freigabe abstimmen.
- [ ] Gemeinsame Definition für Validierungs- und sonstige Fehlerantworten abstimmen, falls das Frontend Fehlerdetails anzeigen muss.

## Aktueller nächster Schritt

Die Android-Anmeldung gegen das Backend wurde laut Frontend-Dokument bereits erfolgreich ausprobiert. Als Nächstes sollen die vollständigen Einkaufslistendaten (`id`, `name`, `createdAt`) abgerufen und angezeigt werden. Listen sind dabei vorerst gemeinsam sichtbar; Offline-Funktionen und Synchronisation folgen später.
