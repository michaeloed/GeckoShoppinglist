# Gecko Shopping List

Eine Einkaufslisten-App für die Familie mit Android-Client und gemeinsamem
Backend. Das Backend soll später auf einem Raspberry Pi laufen.

**Status:** Das Projekt befindet sich in Entwicklung und ist noch nicht für
den produktiven Einsatz vorgesehen.

## Projektübersicht

- `android_classic`: aktuelles Android-Projekt in Java mit lokaler
  Datenspeicherung über Room.
- `android`: früheres Android-Projekt in Kotlin.
- `backend\src\gecko-shopping-list-server`: Spring-Boot-Backend mit SQLite,
  REST-API und JWT-Anmeldung.
- `docs`: Anforderungen, API-Beschreibungen und offene Entscheidungen.

Die App unterstützt bereits lokale Einkaufslisten und Artikel. Der Abgleich
mit dem Backend ist erst teilweise umgesetzt; insbesondere fehlen noch die
Synchronisation von Artikeln und Listeneinträgen sowie die Konfliktauflösung.
Angemeldete Benutzer sehen derzeit dieselben Einkaufslisten; eine Zuordnung zu
Benutzern oder Familien ist noch nicht implementiert.

## Voraussetzungen

- JDK 21 für das Backend.
- Android Studio und Android SDK 37 für die Android-App. Die App unterstützt
  Geräte ab Android 8.0 (API 26).
- Eine Internetverbindung zum erstmaligen Herunterladen der Abhängigkeiten.
  Maven und Gradle werden über die enthaltenen Wrapper gestartet.

## Backend lokal starten

Die folgenden Befehle sind für PowerShell unter Windows und werden im
Hauptverzeichnis des Repositories gestartet:

```powershell
Set-Location 'backend\src\gecko-shopping-list-server'
New-Item -ItemType Directory -Path 'data' -Force | Out-Null

$bytes = New-Object byte[] 32
$rng = [System.Security.Cryptography.RandomNumberGenerator]::Create()
try { $rng.GetBytes($bytes) } finally { $rng.Dispose() }
$env:GECKO_SHOPPING_LIST_JWT_SECRET = [Convert]::ToBase64String($bytes)

.\mvnw.cmd spring-boot:run
```

Der Server verwendet standardmäßig Port `8080`. Die SQLite-Datenbank liegt
relativ zum Backend-Verzeichnis unter `data\gecko-shopping-list.db`.

Der JWT-Signaturschlüssel muss Base64-kodiert sein und mindestens 32 Bytes
enthalten. Das Beispiel erzeugt einen neuen Schlüssel für die aktuelle
PowerShell-Sitzung. Ein neuer Schlüssel macht bisher ausgestellte Tokens
ungültig. Für einen dauerhaften Betrieb denselben Schlüssel sicher außerhalb
des Repositories speichern und erneut als Umgebungsvariable setzen. Keine
echten Schlüssel oder Datenbanken ins Repository einchecken.

## Android-App starten

Das Verzeichnis `android_classic` in Android Studio öffnen, das Projekt
synchronisieren und die Debug-App auf einem Emulator oder Gerät starten. Die
voreingestellte Backend-Adresse in `MainActivity.java` verweist auf den
Entwicklungsrechner aus Sicht des Android-Emulators (`10.0.2.2`, Port `8080`).
Für ein echtes Gerät muss die Adresse an die erreichbare Backend-Adresse
angepasst werden.

HTTP ist nur für die lokale Entwicklung vorgesehen und in der App nur für den
Debug-Build freigeschaltet. Für den späteren Betrieb ist HTTPS erforderlich.

## Tests und Entwicklungsstand

Im Backend verweist ein vorhandener Test bereits auf den noch nicht
implementierten `ShoppingItemService`. Deshalb können derzeit nicht alle
Backend-Tests kompiliert und ausgeführt werden. Der vollständige Offline-Abgleich
und die Absicherung für den Betrieb sind ebenfalls noch offen.

Weitere Informationen stehen in den [Backend-Anforderungen](docs/Backend_Requirements.md)
und den [Android-Anforderungen](docs/Android_Requirements.md). Die Dokumente
enthalten neben dem Entwicklungsstand auch Planungen und teilweise ältere
Angaben.
