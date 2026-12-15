# Android-Anforderungen: Gecko Shopping List

Stand: 15.12.2026

Dieses Dokument hält bekannte Anforderungen und offene Entscheidungen für die
Android- und Backend-Entwicklung fest. Es beschreibt auch geplante Funktionen;
aus einer Anforderung folgt nicht, dass sie bereits implementiert ist.

## 1. Ziel und Arbeitsweise

- Familien-Einkaufslisten-App mit Android-Client und gemeinsamem Backend.
- Der Entwickler möchte selbst programmieren und dabei lernen: kleine, konkrete
  Schritte und vollständig bereitgestellte Tests statt umfangreicher fertiger
  Implementierungen.
- Pragmatisch vorgehen; zuerst Login und Listenanzeige mit dem Backend verbinden.
- Spätere Anforderungen bereits bei Architektur und Schnittstellen beachten,
  ohne den ersten Schritt unnötig zu vergrößern.

## 2. Rahmenbedingungen

- Android-App in **Java**.
- Backend mit Spring Boot und SQLite; späterer Betrieb auf einem Raspberry Pi
  vorgesehen.
- Aktuelles Android-Projekt: `android_classic`; Backend: `backend`.
- Backend und Android-Client werden auch in getrennten Chat-Sessions bearbeitet.
  Änderungen an API-Verträgen sollen zwischen beiden Sessions abgestimmt werden.
- Lombok wurde für Android als Möglichkeit besprochen; die Verwendung ist noch
  keine verbindliche Vorgabe.

## 3. Funktionen

### 3.1 Erster Ausbauschritt

- Anmeldung eines bereits registrierten Benutzers über E-Mail und Passwort.
- Zugriff auf geschützte Einkaufslisten mit dem vom Backend gelieferten JWT.
- Einkaufslisten aus dem Backend laden und in der App anzeigen.
- Fehlgeschlagene Anmeldung und Verbindungsfehler für Benutzer erkennbar machen.
- Netzwerkzugriffe im Hintergrund ausführen, damit die Oberfläche bedienbar bleibt.
- Registrierung und JWT-Login sind im Backend bereits vorhanden. Eine
  Registrierungsoberfläche für Android ist bisher nicht festgelegt.

### 3.2 Später: Offline-Nutzung und Synchronisation

- Einkaufslisten und ihre Einträge sollen auf dem Android-Gerät lokal gespeichert,
  offline nutzbar und bearbeitbar sein.
- Lokale Änderungen sollen auch ohne Verbindung erhalten bleiben und bei
  verfügbarer Verbindung mit dem Server abgeglichen werden.
- **Kein Live-Sync erforderlich:** Änderungen dürfen verzögert auf anderen Geräten
  erscheinen. Der Server stellt den letztlich gemeinsamen Datenstand bereit;
  lokale Änderungen können bis zum Abgleich davon abweichen.
- Gewünscht ist bei bestehender Verbindung ein regelmäßiger Abgleich mehrmals pro
  Minute; exakte Zeitpunkte sind nicht erforderlich.
- Ein Hintergrundintervall von mehrmals pro Minute ist unter Android nicht
  zuverlässig garantiert: Periodische WorkManager-Aufgaben haben ein
  Mindestintervall von 15 Minuten und können weiter verzögert werden. Häufigerer
  Abgleich bei geöffneter App und zusätzliche einmalige Arbeit nach Änderungen
  oder wiederhergestellter Verbindung sind mögliche Ansätze, keine Garantie.

## 4. Architektur und Daten

- **API-DTOs** beschreiben die Nachrichten zwischen Android und Backend.
- **Lokale Entities** beschreiben die auf dem Gerät gespeicherten Daten,
  einschließlich künftig benötigter Synchronisationsinformationen. DTOs und
  Entities bleiben getrennt; die Umwandlung zwischen ihnen ist vorzusehen.
- Für lokale Persistenz ist Room über SQLite ein besprochener Kandidat; die
  konkrete Implementierung ist noch offen.
- Für die erste Listenanzeige vollständige Antwortdaten berücksichtigen,
  insbesondere die ID, statt ausschließlich Listennamen zu übernehmen.
- Synchronisation soll Netzwerkfehler und unterbrochene Verbindungen berücksichtigen,
  ohne lokale Änderungen stillschweigend zu verlieren.

## 5. Aktuelle Backend-Schnittstellen

Stand nach dem eingesehenen Backend-Code; künftige Änderungen müssen abgestimmt
werden.

### Login

`POST /api/auth/login` erwartet JSON mit `email` und `password`. Bei Erfolg
enthält die Antwort `accessToken`. Bei ungültigen Zugangsdaten antwortet das
Backend laut bestehenden Tests mit HTTP 401.

### Einkaufslisten

`GET /api/shopping-lists` ist geschützt und benötigt den Header
`Authorization: Bearer <accessToken>`. Die Antwort ist ein JSON-Array mit
`id`, `name` und `createdAt` je Liste; `id` ist eine UUID, `createdAt` ein
Zeitpunkt.

`POST /api/shopping-lists` erwartet derzeit ein JSON-Objekt mit `name` und
liefert bei Erfolg HTTP 201 sowie die erstellte Liste zurück. Das Backend erzeugt
die UUID und `createdAt` beim Anlegen.

**Wichtig:** Die aktuelle Implementierung von `GET /api/shopping-lists` ruft
`findAll()` auf. Der Endpunkt verlangt zwar Authentifizierung, filtert die Listen
aber derzeit nicht nach Benutzer oder Familie. Die gewünschte Zuordnung und
Autorisierung sind noch zu klären.

## 6. Sicherheit und Entwicklungsumgebung

- Zugangsdaten und JWT nicht protokollieren oder unnötig offenlegen; kein
  `toString()` verwenden, das solche Werte ausgibt.
- HTTP ist ausschließlich für lokale Entwicklung vorgesehen. Für den späteren
  Betrieb ist HTTPS erforderlich, damit Zugangsdaten und Token auf dem
  Übertragungsweg geschützt sind.
- Im Android-Emulator verweist `10.0.2.2` auf den Entwicklungsrechner; für den
  späteren Raspberry Pi wird eine geeignete, möglichst stabile Erreichbarkeit
  benötigt. Die konkrete Adressierung ist noch offen.
- Bei Android 17 / API 37 und entsprechendem Target SDK benötigt direkter
  lokaler Netzwerkzugriff `ACCESS_LOCAL_NETWORK` als Laufzeitberechtigung.
  Ablehnung und späterer Entzug müssen behandelbar sein. Ältere unterstützte
  Android-Versionen sollen weiterhin funktionieren.
- Der Prototyp hält das JWT zunächst nur im Speicher der Activity. Dauerhafte
  Anmeldung und sichere Token-Speicherung sind noch nicht entschieden.

## 7. Offene Punkte für Android und Backend

- **Zugriffsmodell:** Welche Benutzer gehören zu welcher Familie, und wer darf
  welche Liste und Einträge lesen oder ändern?
- **Identität offline angelegter Daten:** Soll der Client IDs erzeugen oder
  werden lokale IDs später Server-IDs zugeordnet? Die heutige Backend-API
  erzeugt die Listen-ID selbst.
- **Änderungsschnittstellen:** Welche APIs werden für Bearbeitung, Einträge und
  Löschungen benötigt? Das derzeit betrachtete Backend stellt für Listen GET
  und POST bereit.
- **Konflikte:** Was geschieht bei parallelen Änderungen auf mehreren Geräten,
  insbesondere bei Bearbeitung und Löschung desselben Datensatzes?
- **Abgleichprotokoll:** Wie werden ausstehende Änderungen, Wiederholungen,
  doppelte Anfragen, Versionen und Löschungen erkannt und zuverlässig verarbeitet?
- **Initialer und erneuter Abgleich:** Wie werden Serveränderungen erkannt, und
  wie wird verhindert, dass ein Abruf unübertragene lokale Änderungen überschreibt?
- **Zeitverhalten:** Welche tatsächliche Aktualität ist im Vordergrund und im
  Hintergrund akzeptabel, wenn Android die Ausführung einschränkt?
- **Anmeldung:** Token-Lebensdauer, erneute Anmeldung, Speicherung und Verhalten
  bei abgelaufenem Token sowie offline beim App-Start.
- **Betrieb:** Stabile Adresse bzw. Namensauflösung und HTTPS für den Raspberry Pi.

## 8. Bisheriger Entwicklungsstand

- Login-Client und Login-Oberfläche wurden erarbeitet; die Anmeldung gegen das
  Backend wurde erfolgreich ausprobiert.
- Die Abfrage der lokalen Netzwerkberechtigung wurde ergänzt; Anmeldung und
  Berechtigungstest wurden vom Entwickler als funktionierend bestätigt.
- Ein Listen-Client mit DTO und Listenanzeige ist der nächste geplante Schritt.
- Lokale Datenbank, Offline-Bearbeitung und Synchronisation sind Zukunftsarbeit,
  noch keine als fertig bestätigten Funktionen.
