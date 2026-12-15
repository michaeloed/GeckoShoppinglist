# Backend-Anforderungen und Frontend-Schnittstelle

Dieses Dokument hält den **im Backend derzeit erkennbaren Ist-Stand** als gemeinsame Grundlage für Backend- und Frontend-Arbeit fest. Es beschreibt implementierte Verträge und kennzeichnet offene Punkte ausdrücklich, damit bestehendes Verhalten nicht mit noch zu treffenden Produktentscheidungen verwechselt wird.

## Status und Rahmen

- Backend: Spring Boot 3.5, Java 21; REST-Endpunkte verwenden JSON.
- API-Pfad: `/api`; Standard-Port von Spring Boot ist `8080` (nicht projektspezifisch überschrieben).
- Persistenz: SQLite unter `./data/gecko-shopping-list.db`; Hibernate aktualisiert das Schema beim Start (`ddl-auto=update`).
- Die Datenbank enthält derzeit Benutzer und Einkaufslisten.
- Die folgenden Endpunkte sind im Code implementiert. Andere hier nicht aufgeführte Funktionen sind nicht als bestehende API vorauszusetzen.

## Authentifizierung

Geschützte Endpunkte erwarten:

```http
Authorization: Bearer <accessToken>
```

- Anmeldung gibt ein signiertes JWT (HS256) mit UUID des Benutzers als Subject zurück. Das Token läuft nach einer Stunde ab.
- Der Signaturschlüssel wird über `GECKO_SHOPPING_LIST_JWT_SECRET` als Base64-kodierter Wert konfiguriert.
- Registrierung und Anmeldung sind ohne Token zugänglich. Andere Anfragen erfordern Authentifizierung.
- Ein fehlendes Token wird für geschützte Endpunkte abgewiesen (der aktuelle Controller-Test erwartet `403`). Ein ungültiges oder abgelaufenes Bearer-Token wird mit `401` abgewiesen.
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
- Stacktraces, Exception-Klassen und Meldungen zu internen Serverfehlern werden in Standard-Fehlerantworten nicht offengelegt.

## Bekannte Lücken und offene Abstimmungen

Diese Punkte sind **keine bereits umgesetzten Anforderungen** und sollten vor entsprechender Frontend-Integration geklärt werden:

- **Listen-Zugriff pro Benutzer:** JWTs identifizieren einen Benutzer, aber Einkaufslisten besitzen derzeit keine Benutzerzuordnung. `GET /api/shopping-lists` liefert alle gespeicherten Listen und `POST` speichert ohne Eigentümer. Falls Listen privat sein sollen, müssen Datenmodell und Zugriffskontrolle ergänzt werden.
- **Einträge in Einkaufslisten:** Es gibt noch kein Modell und keine API für Produkte/Positionen (z. B. Menge, erledigt/unerledigt), Reihenfolge oder gemeinsame Bearbeitung.
- **CORS:** Eine CORS-Konfiguration ist nicht vorhanden. Für ein Browser-Frontend auf einem anderen Origin muss der erlaubte Origin und ggf. die Header-/Methodenfreigabe festgelegt werden.
- **WebSocket/Echtzeit:** Eine WebSocket-Abhängigkeit ist vorhanden, aber es gibt derzeit keine implementierte WebSocket-Konfiguration oder Endpunkte. Echtzeit-Synchronisierung ist daher kein verfügbarer Vertrag.
- **Weitere Authentifizierungsabläufe:** Registrierung gibt kein Token zurück; das Frontend muss anschließend `POST /api/auth/login` aufrufen. Refresh-Token, Logout/Token-Widerruf und Benutzerprofil-Endpunkte sind nicht implementiert. Die Selbstverwaltung ist die aktuelle Entscheidung; bei geänderten Anforderungen kann eine Migration zu einem Identity-Provider neu bewertet werden.
- **Weitere API-Verträge:** Pagination, Sortierung, eindeutige Namen für Listen, Versionierung, Rate-Limits und ein einheitliches Fehlerformat sind nicht festgelegt.

## Frontend-Integrationscheckliste

- [ ] Registrierung mit `displayName`, `email`, `password`; anschließend separat anmelden.
- [ ] Nach erfolgreicher Anmeldung `accessToken` speichern und als Bearer-Token mitsenden.
- [ ] `401` und `403` als nicht autorisierten Zugriff behandeln; Token-Lebensdauer von einer Stunde berücksichtigen.
- [ ] Beim Erstellen einer Liste `name` senden und Antwortfelder `id`, `name`, `createdAt` verwenden.
- [ ] Vor Implementierung privater Listen klären und sicherstellen, dass Listen serverseitig Benutzern zugeordnet und gefiltert werden.
- [ ] Für Browser-Clients die CORS-Freigabe abstimmen.
- [ ] Gemeinsame Definition für Validierungs- und sonstige Fehlerantworten abstimmen, falls das Frontend Fehlerdetails anzeigen muss.
