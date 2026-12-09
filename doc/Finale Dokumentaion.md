# E-Vote

Finale Dokumentation der semesterbegleitenden Projektarbeit - Team 13

## Teammitglieder

| Name           |
|----------------|
| Daniel Riel    |
| Hassan Mahmoud |
| Ronny Krone    |

### Modul

Moderne Softwareentwicklung

### Hochschule

BHT Berliner Hochschule für Technik <br>

[//]: # (Ostfalia Hochschule für angewandte Wissenschaften)

### Studiengang

Master Medieninformatik (online)

### Dozentin

Prof. Dr. Selcan Ipek-Ugay

### Abgabedatum

TT.MM.2027

## Projektthema

eVote ist eine webbasierte Plattform zur Durchführung sicherer Bürgerbefragungen und Online-Abstimmungen. Bürgerinnen und Bürger können digital an Entscheidungen zu städtischen Projekten, Maßnahmen und weiteren kommunalen Themen teilnehmen.

## Einführung und Kontext

### Motivation

Die digitale Beteiligung der Bürgerinnen und Bürger gewinnt für moderne Kommunen zunehmend an Bedeutung. Gleichzeitig bestehen bei klassischen Abstimmungsverfahren häufig Hürden hinsichtlich Erreichbarkeit, Aufwand und Teilnahmebereitschaft. Vor diesem Hintergrund verfolgt das Projekt eVote das Ziel, eine webbasierte Plattform für sichere Online-Bürgerbefragungen und Abstimmungen zu entwickeln.

Die Anwendung soll eine einfache und transparente Beteiligung an kommunalen Entscheidungen ermöglichen und dadurch die demokratische Teilhabe fördern. Aus technischer Sicht bietet das Projekt die Möglichkeit, zentrale Anforderungen moderner Informationssysteme wie Benutzerauthentifizierung, Datensicherheit, Eingabevalidierung und nutzerfreundliche Oberflächengestaltung in einem praxisnahen Anwendungsszenario umzusetzen. Darüber hinaus können Konzepte der Softwareentwicklung, Softwarearchitektur und Usability im Rahmen eines realitätsnahen Projekts angewendet und evaluiert werden.

## Zielsetzung

Ziel des Projekts eVote ist die Entwicklung einer webbasierten Plattform für sichere Bürgerbefragungen und Online-Abstimmungen im kommunalen Umfeld. Die Anwendung soll Bürgerinnen und Bürgern die digitale Teilnahme an Abstimmungen zu städtischen Projekten und Maßnahmen ermöglichen sowie Verwaltungsangestellte bei der Verwaltung und Durchführung von Abstimmungen unterstützen.

Hierfür werden Funktionen zur Registrierung und Authentifizierung von Bürgerinnen und Bürgern sowie Verwaltungsangestellten bereitgestellt. Zur Erhöhung der Sicherheit unterstützt das System eine Zwei-Faktor-Authentifizierung. Verwaltungsangestellte können Abstimmungen mit einem definierten Abstimmungszeitraum und mehreren Antwortoptionen erstellen und verwalten. Bürgerinnen und Bürger können an aktiven Abstimmungen teilnehmen und ihre Stimme abgeben.

Nach Ablauf des jeweiligen Abstimmungszeitraums werden die Ergebnisse automatisiert bereitgestellt und können von den Nutzenden eingesehen werden. Die Anwendung verfolgt das Ziel, eine transparente, sichere und benutzerfreundliche digitale Bürgerbeteiligung zu ermöglichen und dabei die Nachvollziehbarkeit kommunaler Entscheidungsprozesse zu fördern.

## Technologie-Stack

### Eingesetzte Technologien

## Chronologische Projektentwicklung

Der vollständige Quellcode des Projekts sowie die Versionshistorie sind im GitHub-Repository moderne_softwareentwicklung_gruppe_13 verfügbar: https://github.com/MyLittlePenguin/moderne_softwareentwicklung_gruppe_13

### CI/(CD-)Implementation/Pipeline Aufbau

Für das Backend von eVote wurde eine Continuous-Integration-Pipeline auf Basis von GitHub Actions eingerichtet. Die Konfiguration erfolgt über den Workflow „Java CI with Maven“. Ziel der Pipeline ist die automatische Prüfung, Kompilierung und Testausführung des Helidon-Backends bei Änderungen am Quellcode.

Der Workflow wird durch zwei Ereignisse ausgelöst. Zum einen erfolgt eine Ausführung bei jedem Push auf den Branch main, zum anderen bei jedem Pull Request. Dadurch werden sowohl direkte Änderungen am Hauptzweig als auch vorgeschlagene Änderungen aus Feature-Branches automatisch überprüft.

```yaml
on:
push:
branches: [ main ]
pull_request:
```

Zusätzlich enthält die Pipeline eine Concurrency-Konfiguration. Wird ein neuer Commit auf denselben Branch übertragen, während ein Workflow noch ausgeführt wird, wird der ältere Lauf automatisch abgebrochen. Dadurch werden nur die aktuellsten Änderungen verarbeitet und unnötige Build-Prozesse vermieden.

```yaml
concurrency:
group: ${{ github.workflow }}-${{ github.ref }}
cancel-in-progress: true
```

Die eigentliche Verarbeitung erfolgt innerhalb des Jobs build, der auf einer Ubuntu-Linux-Umgebung ausgeführt wird.

```yaml
jobs:
build:
runs-on: ubuntu-latest
```

Im ersten Schritt wird der aktuelle Quellcode des Repositorys ausgecheckt.

```yaml
- uses: actions/checkout@v7
```

Anschließend wird die benötigte Java-Laufzeitumgebung eingerichtet. Hierfür kommt Temurin JDK 27 zum Einsatz. Gleichzeitig wird der Maven-Cache aktiviert, um bereits heruntergeladene Abhängigkeiten wiederzuverwenden und die Ausführungszeit zu reduzieren.

```yaml
- name: Set up JDK 27
  uses: actions/setup-java@v6
  with:
  java-version: "27"
  distribution: "temurin"
  cache: maven
```

Nach der Initialisierung der Entwicklungsumgebung wird eine statische Codeanalyse mit Checkstyle durchgeführt. Dabei prüft Maven den Quellcode anhand der im Projekt hinterlegten Regeln in der Datei checkstyle.xml.

```yaml
- name: Lint
  run: ./mvnw -B checkstyle:check
```

Im nächsten Schritt wird der Maven-Befehl verify ausgeführt. Dieser kompiliert das Backend, führt vorhandene automatisierte Tests aus und erstellt das resultierende JAR-Artefakt.

```yaml
- name: Build and test with Maven
  run: ./mvnw -B verify
```

Unabhängig davon, ob die Tests erfolgreich waren oder nicht, werden die erzeugten Testberichte anschließend als Artefakte gespeichert. Dadurch können Testergebnisse später eingesehen und analysiert werden.

```yaml
- name: Upload test reports
  if: always()
  uses: actions/upload-artifact@v7
  with:
  name: test-reports
  path: target/surefire-reports/
```

Zusätzlich wird bei erfolgreichen Pushes auf den Branch main das erzeugte Backend-Artefakt archiviert. Dabei werden sowohl die Datei votee_backend.jar als auch die zugehörigen Bibliotheken aus dem Verzeichnis target/libs/ gespeichert.

```yaml
- name: Upload application jar
  if: github.event_name == 'push' &&
  github.ref == 'refs/heads/main'
  uses: actions/upload-artifact@v7
  with:
  name: votee_backend
  path: |
  target/votee_backend.jar
  target/libs/
```

Die Pipeline automatisiert damit die Schritte Quellcode-Checkout, Einrichtung der Java-Umgebung, statische Codeanalyse, Build-Prozess, Testausführung sowie die Archivierung von Testergebnissen und Build-Artefakten. Dadurch wird sichergestellt, dass Änderungen am Helidon-Backend kontinuierlich geprüft und in einer lauffähigen Form bereitgestellt werden.
