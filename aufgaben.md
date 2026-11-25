## 2 Software Tests

Für die folgenden Aufgaben wird die Applikation **Notenkompass** aus dem ZIP-File verwendet. Gearbeitet wird im Verzeichnis `backend`. Die Aufgaben bauen aufeinander auf. 

1. Tests ausführen
    1. Entpacke das ZIP-File und führe im Verzeichnis `backend` die Tests mit `mvn test` aus. Wie viele Tests werden ausgeführt? Wie viele schlagen fehl? 

        > Es werden 44 Tests in 7 Testklassen ausgeführt.

    2. Erstelle im Hauptverzeichnis ein `Makefile` mit dem Target `test`, welches die Tests im Backend ausführt.
    3. Erweitere das `Makefile` um das Target `clean`, welches die von Maven erstellten Files (Verzeichnis `target`) löscht. 
    4. Ordne die vorhandenen Testklassen einer Testart zu: Unit Test, Controller Test, Repository Test oder Integration Test. Woran erkennst du die Testart im Code? 

        > 1. Unit Test-Klassen sind entweder gar nicht annotiert oder mit z.b. `@ExtendWith(MockitoExtension.class)`
        > 2. Controller Tests sind mit `@WebMvcTest` (z.b. `@WebMvcTest(SubjectController.class)`) annotiert
        > 3. Repository Tests sind mit `@DataJpaTest` annotiert
        > 4. Integration Tests sind mit `@SpringBootTest` und `@AutoConfigureMockMvc` annotiert

2. Test Coverage
    1. Binde JaCoCo in das `pom.xml` ein (siehe Kapitel [Software Tests](https://infmod.gitlab.io/m324/automation/swtest/index.html)). 

        > `jacoco-maven-plugin` (Version 0.8.14) mit den Goals `prepare-agent` und `report` (Phase `test`) im `pom.xml` ergänzt. Nach `mvn test` liegt der Report unter `backend/target/site/jacoco/index.html`.

    2. Wie hoch sind die Line Coverage und die Branch Coverage der Packages `subject` und `grade`? 

        > | Package   | Line Coverage             | Branch Coverage           |
        > |-----------|---------------------------|---------------------------|
        > | `subject` | 59.5 % (22 von 37 Zeilen) | 33.3 % (2 von 6 Branches) |
        > | `grade`   | 89.5 % (34 von 38 Zeilen) | 83.3 % (5 von 6 Branches) |

    3. Welche Klassen und Methoden sind nicht abgedeckt? Notiere mindestens drei Stellen. 

        > 1. `SubjectService.update`: komplett ungetestet (0 von 7 Zeilen, 0 von 2 Branches)
        > 2. `SubjectService.delete`: komplett ungetestet (0 von 4 Zeilen, 0 von 2 Branches)
        > 3. `SubjectController.update` und `SubjectController.delete`: die Endpoints `PUT` und `DELETE /api/subjects/{id}` werden nie aufgerufen
        > 4. `GradeController.create` und `GradeController.list`: Es gibt keinen Controller- oder Integration-Test für `/api/grades`
        > 5. `GradeService.create`: Der leere `catch`-Block (Zeile 37) wird nie erreicht, und ein Branch der Bedingung `value < 1 || value > 6` ist nicht abgedeckt
        > 6. Setter `Subject.setName` und `Grade.setValue` werden nie aufgerufen

3. Unit Tests für `SubjectService`\
    Die Methoden `update` und `delete` des `SubjectService` sind nicht getestet. Schreibe dafür Unit Tests mit JUnit und Mockito: 
    1. `update`: Der Name wird geändert und von Leerzeichen am Anfang und Ende befreit.
    2. `update`: Existiert die ID nicht, wird der Status **404** ausgelöst und nichts gespeichert. 
    3. `update`: Existiert der Name bereits bei einem anderen Fach, wird der Status **409** ausgelöst und nichts gespeichert. 
    4. `delete`: Das Fach wird gelöscht. 
    5. `delete`: Existiert die ID nicht, wird der Status **404** ausgelöst und nichts gelöscht. 

4. Unit Tests für `GradeService`
    1. Eine Note muss zwischen 1 und 6 liegen. Teste die Grenzwerte mit einem `@ParameterizedTest`: Die Werte **1.0** und **6.0** sind gültig, die Werte **0.99** und **6.01** werden abgelehnt. 

    2. Eine Note wird auf zwei Nachkommastellen gerundet. Schreibe einen Test, der dies überprüft. 
    3. Das Repository wirft beim Speichern eine Exception (z. B. weil die Datenbank nicht erreichbar ist). Schreibe einen Test, der erwartet, dass der Fehler an den Aufrufer weitergegeben wird. Was stellst du fest? Finde die Ursache und korrigiere den Code. 

        > Der Test schlägt fehl (`Expecting code to raise a throwable`): Es wird keine Exception geworfen, obwohl das Speichern fehlschlägt. `GradeService.create` liefert sogar eine Antwort mit `id` 0 zurück, als ob die Note gespeichert worden wäre. Ursache ist der leere `catch (Exception e) {}`-Block um `repository.save(grade)`, der den Fehler stillschweigend verschluckt. Korrektur: `try`/`catch` entfernt, `create` gibt nun direkt `GradeResponse.from(repository.save(grade))` zurück, sodass die Exception an den Aufrufer weitergegeben wird.

5. Controller Tests
    1. Schreibe die Klasse `GradeControllerTest` mit `@WebMvcTest`. Teste: 
        - `POST /api/grades` mit gültigem Body liefert **201** und die erstellte Note
        - `POST /api/grades` ohne `subjectId` oder ohne `value` liefert **400**, der Service wird nicht aufgerufen
        - `GET /api/grades` liefert alle Noten

    2. Ergänze den `SubjectControllerTest` um Tests für `PUT /api/subjects/{id}` und `DELETE /api/subjects/{id}`, jeweils für den Erfolgsfall (**200** bzw. **204**) und für eine unbekannte ID (**404**). Ein ungültiger Name bei `PUT` liefert **400**. 

6. Integration Test
    1. Schreibe die Klasse `GradeIntegrationTest` mit `@SpringBootTest`. Teste mit der echten (In-Memory-)Datenbank: 
        - Eine Note wird erstellt und anschliessend in der Liste angezeigt. 
        - Eine ungültige Note (Wert **7**) liefert **400** und es wird nichts gespeichert. 
        - Eine Note mit mehr als zwei Nachkommastellen wird gerundet gespeichert. 

    2. Was passiert, wenn eine Note für ein Fach erstellt wird, das gar nicht existiert? Schreibe einen Test, der das aktuelle Verhalten dokumentiert. Ist dieses Verhalten sinnvoll? Begründe. 

        > Die Note wird ohne Fehler angenommen (**201**) und mit der unbekannten `subjectId` gespeichert (Test `GradeIntegrationTest.create_unknownSubject_isCurrentlyAcceptedAndStored`). Weder `GradeService` prüft, ob das Fach existiert, noch gibt es in der Datenbank einen Foreign Key von `grade.subject_id` auf `subject.id`. Das ist nicht sinnvoll: Es entstehen verwaiste Noten, die keinem Fach zugeordnet werden können, und Tippfehler des Clients bleiben unbemerkt. Auch beim Löschen eines Fachs bleiben dessen Noten zurück. Besser wäre, im Service mit `SubjectRepository.existsById` zu prüfen und **404** (bzw. **400**/**422**) zurückzugeben, zusätzlich abgesichert durch einen Foreign Key (z. B. `@ManyToOne` auf `Subject`).

7. Tests optimieren
    1. Im `SubjectControllerTest` prüfen drei Tests ungültige Namen (leer, nur Leerzeichen, fehlend) mit demselben Ablauf. Fasse sie zu einem `@ParameterizedTest` zusammen. 

    2. Welche Testklasse ist die langsamste? Weshalb? Überlege, ob sich das ändern lässt. 

        > Am langsamsten sind `GradeControllerTest` (ca. 11 s) und `GradeIntegrationTest` (ca. 10 s), alle anderen Klassen brauchen höchstens ca. 1 s. Die Zeit geht nicht in die Tests selbst, sondern in den Start des Spring-Kontexts: `GradeControllerTest` läuft als erste Spring-Testklasse und bezahlt das Aufwärmen der JVM und das Laden der Spring-Klassen. `GradeIntegrationTest` (`@SpringBootTest`) startet als Erstes den vollständigen Kontext inklusive Hibernate und H2-Datenbank. Spring speichert Kontexte mit gleicher Konfiguration zwischen, darum sind `GradeCompassApplicationTests` und `SubjectIntegrationTest` danach schnell (vor Aufgabe 5 war noch `GradeCompassApplicationTests` mit ca. 8.5 s die langsamste Klasse, weil sie damals als Erste einen Kontext startete). Verbessern lässt sich das, indem möglichst viele Tests denselben Kontext verwenden (gleiche Konfiguration, keine unterschiedlichen `@MockitoBean`s pro Klasse, gemeinsame Basisklasse), indem `@SpringBootTest` nur dort eingesetzt wird, wo es nötig ist (sonst Unit Tests oder Slices wie `@WebMvcTest`/`@DataJpaTest`), oder mit `spring.main.lazy-initialization=true` in den Test-Properties. Ganz vermeiden lässt sich der erste Kontextstart aber nicht.

    3. Führe `make test` aus. Wie hoch ist die Coverage nach deinen Ergänzungen? Ziel: **Line Coverage mindestens 90 %** und **Branch Coverage 100 %** in den Packages `subject` und `grade`. 

        > Es laufen jetzt 75 Tests ohne Fehler.
        >
        > | Package   | Line Coverage              | Branch Coverage            |
        > |-----------|----------------------------|----------------------------|
        > | `subject` | 100 % (37 von 37 Zeilen)   | 100 % (6 von 6 Branches)   |
        > | `grade`   | 97.1 % (34 von 35 Zeilen)  | 100 % (6 von 6 Branches)   |
        >
        > Das Ziel ist erreicht. Nicht abgedeckt ist nur noch der Setter `Grade.setValue`, der im Code nirgends verwendet wird.

8. Zusatzaufgabe: Integration Test mit Datenbank im Container\
    Die Tests laufen mit einer In-Memory-Datenbank (H2). In Produktion wird jedoch PostgreSQL eingesetzt. Ein Integration Test soll deshalb gegen eine echte PostgreSQL-Datenbank laufen, welche für den Test in einem Container gestartet und danach wieder beendet wird. Dazu wird die Library **Testcontainers** verwendet. 
    1. Ergänze die notwendigen Dependencies im `pom.xml`. 

        > `spring-boot-testcontainers`, `org.testcontainers:testcontainers-junit-jupiter` und `org.testcontainers:testcontainers-postgresql` im Scope `test` ergänzt. Die Versionen (Testcontainers 2.0.5) werden vom Spring Boot Parent verwaltet. Der PostgreSQL-Treiber ist bereits im Scope `runtime` vorhanden.

    2. Schreibe eine Testklasse `SubjectPostgresTest`, welche einen Container mit `postgres:18` startet. Teste, dass ein Fach gespeichert und wieder gelesen werden kann und dass ein doppelter Name abgelehnt wird. 
    3. Weshalb ist ein solcher Test langsamer als die bisherigen Tests? Wann lohnt er sich trotzdem? 

        > Vor dem Test muss Docker einen Container starten (beim ersten Mal sogar das Image `postgres:18` herunterladen), PostgreSQL muss hochfahren und bereit sein, und zusätzlich wird der Ryuk-Container für das Aufräumen gestartet. Danach wird für diese Klasse ein eigener Spring-Kontext aufgebaut, der nicht mit den H2-Tests geteilt werden kann, und am Ende wird alles wieder gestoppt. Die Kommunikation läuft über echtes TCP statt im selben Prozess. Bei uns dauert die Klasse ca. 8 s statt unter 1 s für einen vergleichbaren H2-Test. Ausserdem braucht der Test eine laufende Docker-Umgebung.
        >
        > Er lohnt sich trotzdem, weil er gegen dieselbe Datenbank wie in Produktion läuft. H2 verhält sich in vielen Punkten anders als PostgreSQL (SQL-Dialekt, Datentypen, Gross-/Kleinschreibung, Constraints, Sequenzen bzw. Identity). Sinnvoll ist er besonders bei datenbankspezifischen Dingen wie Constraints, nativen Queries, Migrationen (Flyway/Liquibase), Transaktionen und Locking oder PostgreSQL-spezifischen Features. Ein solcher Test findet Fehler, die mit H2 erst in Produktion auftauchen würden. Wegen der Laufzeit setzt man nur wenige solche Tests gezielt ein, z. B. in der CI-Pipeline, und lässt die schnellen Tests weiterhin mit H2 laufen.


## 3 Linting

Auch für diese Aufgaben wird die Applikation **Notenkompass** verwendet. 

1. Code Analyse durchführen
    1. Starte SonarQube mit der Konfiguration im Projekt (siehe Kapitel [Installation](https://infmod.gitlab.io/m324/automation/linting/installation/index.html)) und reproduziere die Code Analyse aus dem Kapitel [Code Analyse](https://infmod.gitlab.io/m324/automation/linting/scan/index.html). 

        > SonarQube mit `docker compose -f local/compose.yaml up -d sonarqube` gestartet (http://localhost:9000). Unter Administration → Security → Users einen Token erzeugt. Im Hauptverzeichnis die Datei `sonar-project.properties` angelegt (Projekt-Key `grade-compass`, Quellen und Tests von Backend und Frontend, kompilierte Klassen und Libraries, JaCoCo-Report, `sonar.coverage.exclusions=frontend/**`). Danach die Tests mit Coverage ausgeführt, die Libraries kopiert und den Scanner `sonarsource/sonar-scanner-cli` im Netzwerk `sonar-net` gestartet: `ANALYSIS SUCCESSFUL`.

    2. Automatisiere die Analyse mit einem Target `linting` im `Makefile`. Der Token darf nicht im `Makefile` stehen. 

        > Das Target `coverage` führt `mvn test dependency:copy-dependencies` aus. Das Target `linting` hängt von `coverage` ab und startet danach den Scanner-Container. Der Token steht in der Datei `.env` (`SONAR_TOKEN=...`), die das `Makefile` mit `-include .env` einliest. `.env` ist in der `.gitignore` und wird nicht committet, als Vorlage dient `.env.example`. Fehlt der Token, bricht `make linting` mit einer Meldung ab. Ebenfalls in der `.gitignore`: `.scannerwork` und `.sonar`.

    3. Wie hoch ist die Test Coverage? 

        > **96.8 %** (Line Coverage 96.3 %, Branch Coverage 100 %). Gemessen wird nur das Backend, weil das Frontend per `sonar.coverage.exclusions` ausgeschlossen ist. Nicht abgedeckt sind nur `GradeCompassApplication.main` (33.3 %) und `Grade.setValue` (`Grade.java` 88.9 %).

    4. Wie viele *Bugs*, *Vulnerabilities* und *Code Smells* meldet SonarQube mit dem Standard Quality Profile? Wo befinden sie sich? 

        > Mit dem Standardprofil **Sonar way core** gibt es **0 Bugs**, **0 Vulnerabilities**, 0 Security Hotspots und **2 Code Smells**, beide im Frontend: Regel `typescript:S8786` (reguläre Ausdrücke mit super-linearer Laufzeit wegen Backtracking) in `frontend/src/app/grades/grade.service.ts` Zeile 15 und in `frontend/src/app/subjects/subject.service.ts` Zeile 10. Im Backend findet SonarQube nichts. Der leere `catch`-Block im `GradeService` (Regel `java:S108`) erscheint nicht mehr, weil er schon in Software Tests Aufgabe 4.3 entfernt wurde.

    5. Weise dem Projekt für alle Sprachen das Quality Profile **Sonar way comprehensive** zu und führe die Analyse erneut aus. Wie viele Befunde sind es nun im Backend und im Frontend? 

        > Mit **Sonar way comprehensive** sind es insgesamt **22 Befunde** (alle Code Smells):
        >
        > | Teil | Befunde | Regeln |
        > |---|---|---|
        > | Backend | **15** | `java:S116` Feldnamen `Id`/`Comment` (3×), `java:S1135` TODO-Kommentare (2×), `java:S1128` unbenutzte Imports (2×), `java:S9438` Feld nicht `final` (3×), `java:S1068` unbenutztes Feld `unusedCounter`, `java:S106` `System.out` statt Logger, `java:S1481`/`java:S1854` unbenutzte Variable `unusedVariable` (2×), `java:S125` auskommentierter Code |
        > | Frontend | **7** | `typescript:S8786` Regex mit Backtracking (2×), `typescript:S1128` unbenutzter Import, `typescript:S1854` nie gelesene Zuweisung (2×), `Web:S6819` `<output>` statt `role="status"`, `Web:S7927` sichtbares Label nicht im Accessible Name |

2. Befunde im Backend korrigieren
    1. Gehe alle Befunde des Backends durch. Entscheide bei jedem: Wird er korrigiert oder bewusst akzeptiert? Begründe. 

        > | Regel | Stelle | Entscheid | Begründung |
        > |---|---|---|---|
        > | `java:S116` Feldname | `Grade.Id`, `Grade.Comment`, `Subject.Id` | korrigiert | Java-Konvention: Felder beginnen klein. Die Spaltennamen bleiben gleich (`id`, `comment`). |
        > | `java:S1128` unbenutzter Import | `GradeController` (`IOException`), `GradeService` (`Map`) | korrigiert | Toter Code ohne Nutzen. |
        > | `java:S9438` Feld nicht `final` | `GradeController.service`, `GradeService.repository`, `GradeService.unusedCounter` | korrigiert | Die Abhängigkeiten werden nur im Konstruktor gesetzt, `final` verhindert versehentliches Überschreiben. |
        > | `java:S1068` unbenutztes Feld | `GradeService.unusedCounter` | korrigiert | Wird nie gelesen, darum entfernt. |
        > | `java:S106` `System.out` | `GradeService.create` | korrigiert | Logger (SLF4J) verwenden: Log-Level, Format und Ziel lassen sich konfigurieren. |
        > | `java:S1481`, `java:S1854` unbenutzte Variable | `GradeService.create` (`unusedVariable`) | korrigiert | Toter Code, entfernt. |
        > | `java:S125` auskommentierter Code | `GradeService.average` | korrigiert | Alter Code gehört in die Git-History, nicht als Kommentar in den Code. |
        > | `java:S1135` TODO-Kommentar | `Grade` (Datum und Gewichtung) | **akzeptiert** | Die TODOs markieren geplante Features, die noch nicht umgesetzt sind. In SonarQube auf *Accepted* gesetzt, mit Kommentar. |

    2. Korrigiere die Befunde. Die Tests müssen danach weiterhin erfolgreich durchlaufen. 

        > Alle Befunde ausser den TODOs korrigiert. Zusätzlich die Raw Types in `GradeService.findAll` durch einen Stream mit `toList()` ersetzt und `DEFAULT_COMMENT` als `static final` deklariert. Alle 80 Tests laufen weiterhin erfolgreich.

    3. Führe die Analyse erneut aus. Ziel: Das Backend enthält keine Befunde mehr. 

        > Nach `make linting` meldet SonarQube im Backend **0 offene Befunde**. Die zwei TODO-Befunde sind als *Accepted* markiert. Im Frontend bleiben die 7 Befunde aus Aufgabe 1.5.

    4. Einer der Befunde betrifft einen Fehler, den du bereits in der Aufgabe **2 Software Tests** entdeckt hast. Um welchen handelt es sich? 

        > Um den leeren `catch`-Block in `GradeService.create` (Regel `java:S108`, *Nested blocks of code should not be left empty*). Er hat die Exception beim Speichern verschluckt, wie der Test in Software Tests Aufgabe 4.3 gezeigt hat. Weil der Fehler dort bereits korrigiert wurde, taucht der Befund in dieser Analyse nicht mehr auf.

3. Tests oder Code Analyse?
    1. Nenne je ein Beispiel für einen Fehler, den nur ein Test findet, und einen, den nur SonarQube findet. 

        1. Test: Fehler in der Business Logik, z. B. ein falscher Grenzwert (`value <= 6` statt `value < 6`) oder eine falsch berechnete `average`. Der Code ist sauber und kompiliert, Sonar sieht keinen Fehler, nur ein Test mit erwartetem Wert deckt ihn auf.
        2. Sonar: Ein hartkodiertes Passwort oder eine unbenutzte Variable. Das Programm verhält sich korrekt, darum schlägt kein Test fehl, aber Sonar erkennt das Problem im Quelltext.

    2. Weshalb ergänzen sich die beiden Werkzeuge? 

        Tests prüfen dynamisch, ob das Verhalten korrekt ist. SonarQube analysiert den Code statisch auf Bugs, Sicherheitslücken (Vulnerabilities, Hotspots) und Wartbarkeit, auch in Stellen, die kein Test ausführt (z. B. Credentials im Code). Die Coverage zeigt zudem, wo Tests fehlen, und die Tests sichern ab, dass Korrekturen aus der Analyse das Verhalten nicht verändern (wie bei den Korrekturen in Aufgabe 2.2).

4. Zugangsdaten im Code
    1. Ergänze im Backend im Package `ch.bbzw.m324.grade_compass` diese Klasse: 
        ```java
        @Configuration
        public class AdminConfig {

            private static final String PASSWORD = "Sup3rS3cret!";

            public boolean isAdmin(String user, String password) {
                return "admin".equals(user) && PASSWORD.equals(password);
            }
        }
        ```

    2. Führe die Analyse aus. Wie reagiert SonarQube? Welche Regel schlägt an und wie lautet das Ergebnis des Quality Gates?

        > Die Regel "Credentials should not be hard-codedjava:S2068" schlägt an. Das Quality Gate ist "Failed".

    3. Wie lautet der Vorschlag von SonarQube zur Optimierung des Codes?

        > SonarQube empfiehlt, Zugangsdaten nicht im Quellcode zu speichern, sondern in einer Konfigurationsdatei, die nicht ins Repository committet wird, in einer Datenbank oder in einem Secrets Manager. Ein bereits veröffentlichtes Passwort muss sofort geändert werden. Im Compliant-Beispiel wird das Passwort deshalb von aussen gelesen (`getEncryptedPassword()`) statt als Literal im Code zu stehen.

    4. Übernimm die Korrektur in deinem Code. Die Tests müssen weiterhin erfolgreich durchlaufen.

        > `AdminConfig` bekommt das Passwort per Konstruktor aus der Property `admin.password` (`@Value("${admin.password}")`). In `application.properties` steht `admin.password=${ADMIN_PASSWORD:}`, der Wert kommt also aus der Umgebungsvariable `ADMIN_PASSWORD`. Ist sie nicht gesetzt, ist das Passwort leer und `isAdmin` liefert immer `false`. In den Tests ist `admin.password=test-password` in `src/test/resources/application.properties` gesetzt, sonst findet der Kontext die Property nicht. Alle 80 Tests laufen weiterhin erfolgreich. Nach `make linting` meldet SonarQube **0 Vulnerabilities** und das Quality Gate ist wieder **Passed**.


5. Schau dir die Regeln an, welche SonarQube für HTML nutzt. 
    1. Wähle eine beliebige Regel und überprüfe deren Funktionalität in einem neuen Projekt. 

        > Gewählt: `Web:PageWithoutTitleCheck` (*"<title>" should be present in all pages*, im Profil **Sonar way core** aktiv). Regeln anschauen: **Rules** → links Filter *Language* = **HTML** (bzw. *Web*).
        >
        > Vorgehen:
        >
        > 1. Neues Verzeichnis `html-test` mit einer `index.html` ohne `<title>` im `<head>` anlegen:
        >    ```html
        >    <!DOCTYPE html>
        >    <html lang="de">
        >    <head>
        >        <meta charset="UTF-8">
        >    </head>
        >    <body>
        >        <h1>Test</h1>
        >    </body>
        >    </html>
        >    ```
        > 2. Im selben Verzeichnis die Datei `sonar-project.properties` anlegen:
        >    ```properties
        >    sonar.projectKey=html-test
        >    sonar.sources=.
        >    ```
        > 3. Analyse im Verzeichnis `html-test` mit dem Scanner-Container im Netzwerk `sonar-net` starten (Token aus `.env`):
        >    ```bash
        >    docker run --rm --network sonar-net -e SONAR_HOST_URL=http://sonarqube:9000 -e SONAR_TOKEN=$SONAR_TOKEN -v "$(pwd):/usr/src" sonarsource/sonar-scanner-cli
        >    ```
        > 4. In SonarQube das Projekt `html-test` öffnen → **Issues**: **1 Befund** (`Web:PageWithoutTitleCheck`, `Add a <title> tag to this page.`, Zeile 3).
        > 5. `<title>Test</title>` im `<head>` ergänzen und den Scanner erneut starten. Ergebnis: **0 Befunde**.
        >
        > Die Regel funktioniert also wie beschrieben. Regeln wie `Web:ImgWithoutAltCheck` sind dagegen nur in *Sonar way extended/comprehensive* aktiv und würden im Standardprofil nichts melden.

6. Dokumentation prüfen\
    Der Code soll gut dokumentiert werden. Die Prüfung, ob der Code mit Javadoc dokumentiert ist, soll SonarQube durchführen. Gehe dazu wie folgt vor: 
    1. Erstelle ein neues Quality Profile für Java, welches das bestehende Profil **Sonar way core** ergänzt (*Extend*). 

        > Profil **Javadoc** erstellt (Quality Profiles → Java → Create, *Extend* von **Sonar way core**). Es erbt die 263 Regeln des Elternprofils.

    2. Aktiviere für das erstellte Profil zusätzlich die Regel **Public types, methods and fields (API) should be documented with Javadoc**. 

        > Regel `java:S1176` im Profil **Javadoc** aktiviert. Es sind nun 264 aktive Regeln.
    3. Füge das Projekt dem neuen Quality Profile hinzu und führe die Analyse aus. Wie viele Befunde meldet SonarQube? Falls es keine sind: Was könnte der Grund sein? Schau dir die Parameter der Regel an. 

        > Das Projekt `grade-compass` dem Profil **Javadoc** zugewiesen und `make linting` ausgeführt: **0 Befunde** für `java:S1176`. Der Grund ist der Parameter `forClasses` mit dem Standardwert `**.api.**`. Die Regel prüft nur Klassen in Packages namens `api`, und solche gibt es im Projekt nicht (`ch.bbzw.m324.grade_compass.subject` usw.). Zusätzlich schliesst `exclusion` (`**.internal.**`) interne Packages aus. Nach dem Setzen von `forClasses` auf `**` (alle Klassen) meldet SonarQube **40 Befunde** in 15 Dateien, davon 6 in `SubjectService`.
    4. Dokumentiere die Klasse `SubjectService` vollständig und führe die Analyse erneut aus. Wie viele Befunde sind es nun noch? 

        > Klasse, Konstruktor und die vier Methoden `create`, `findAll`, `update` und `delete` mit Javadoc versehen (Beschreibung, `@param`, `@return`, `@throws` für 404 bzw. 409). Danach meldet SonarQube noch **34 Befunde** (vorher 40), alle in anderen Klassen. `SubjectService` hat keine Befunde mehr. Das Quality Gate steht auf *Failed*, weil `new_violations` die neuen Javadoc-Befunde der übrigen Klassen zählt.


## 4 Abhängigkeiten

Auch für diese Aufgaben wird die Applikation **Notenkompass** verwendet. 

1. Abhängigkeiten verstehen
    1. Welche Probleme können auftreten, wenn beim Ausführen von Softwares die notwendigen Abhängigkeiten fehlen? 

        > Die Software kann nicht starten oder bricht später ab: Beim Ausführen treten `ClassNotFoundException`, `NoClassDefFoundError` oder andere `LinkageError` auf. Fehler zeigen sich teils erst zur Laufzeit, wenn der Code den betroffenen Pfad zum ersten Mal ausführt, oder schon beim Build (Compile-Fehler). Auch falsche Versionen verursachen Probleme (z. B. `NoSuchMethodError`), und auf einer anderen Maschine läuft die Software nur, wenn dort dieselben Abhängigkeiten vorhanden sind.

    2. Backend: Wie viele direkte Abhängigkeiten deklariert das `pom.xml`? Wie viele Libraries enthält der gesamte Abhängigkeitsbaum (`mvn dependency:tree`)? 

        > Das `pom.xml` deklariert **11 direkte Abhängigkeiten**. Der Abhängigkeitsbaum (`mvn dependency:tree`) enthält **132 Libraries**, jede genau einmal, denn Maven wählt pro Library eine Version. Die meisten davon sind transitive Abhängigkeiten (Spring, Hibernate, Jackson, Tomcat usw.).
    3. Weshalb haben die meisten Abhängigkeiten im `pom.xml` keine Version? Wo ist sie festgelegt? 

        > Die Versionen sind im `dependencyManagement` des Parents `spring-boot-starter-parent` (4.1.2, der von `spring-boot-dependencies` erbt) festgelegt. Das Management bindet die Libraries nicht selbst ein, es legt nur die Version fest, sobald eine Abhängigkeit deklariert wird. So sind alle Libraries aufeinander abgestimmt. Eine eigene `<version>` im `pom.xml` überschreibt den Wert.
    4. Was bedeuten die Scopes `runtime` und `test`? Weshalb ist die H2-Datenbank im Scope `test` und der PostgreSQL-Treiber im Scope `runtime`? 

        > `runtime`: Die Abhängigkeit wird nicht zum Kompilieren, aber zur Laufzeit gebraucht (z. B. ein DB-Treiber). `test`: Die Abhängigkeit steht nur beim Kompilieren und Ausführen der Tests zur Verfügung. Sie wird nicht ins JAR verpackt und ist im Produktionscode nicht sichtbar.
        > >
        > > H2 ist im Scope `test`, weil sie nur als schnelle In-Memory-Datenbank für die Tests dient und nicht ausgeliefert werden soll. Der PostgreSQL-Treiber ist im Scope `runtime`, weil der Code nur die Standard-API (JPA/JDBC) verwendet und nie eine PostgreSQL-Klasse direkt. Der Treiber wird erst zur Laufzeit geladen, wird aber in Produktion gebraucht.
    5. Frontend: Was ist der Unterschied zwischen `dependencies` und `devDependencies`? Wozu dient das File `package-lock.json` und was ist der Unterschied zwischen `npm install` und `npm ci`? 

        > `dependencies` (z. B. `@angular/core`, `rxjs`) werden vom Code importiert und landen beim Build als JavaScript im Bundle. `devDependencies` (z. B. `@angular/cli`, `typescript`, `eslint`, `vitest`, `prettier`) braucht man nur für Build, Lint und Tests. Sie sind nicht im ausgelieferten Bundle.
        > >
        > > `package-lock.json` hält die exakten Versionen aller Pakete fest, auch der transitiven, inklusive Prüfsummen. So sind Installationen wiederholbar und nachvollziehbar (z. B. in CI/CD).
        > >
        > > `npm install` richtet sich nach der `package-lock.json`, solange sie zu `package.json` passt. Fehlt sie oder wurde `package.json` geändert, werden passende (ggf. neuere) Versionen installiert und die Lock-Datei aktualisiert. `npm ci` löscht `node_modules`, installiert exakt nach der Lock-Datei, schreibt sie nie um und bricht ab, wenn sie nicht zu `package.json` passt. Darum wird es in CI und in Docker-Builds verwendet.

2. Backend als Container\
    Das Backend soll als Docker Image ausgeliefert werden. Die notwendigen Abhängigkeiten werden beim Erstellen des Images automatisch geladen. 
    1. Erstelle ein `Dockerfile` im Verzeichnis `backend`. Es soll aus zwei Teilen bestehen: Im ersten Teil wird das JAR-File gebaut (Maven, JDK), im zweiten Teil wird es mit einem Image ausgeführt, das nur Java (JRE) enthält. Erstelle auch ein `.dockerignore`, welches das Verzeichnis `target` ausschliesst. Weshalb sind zwei Teile sinnvoll? Vergleiche die Grösse der Images (`docker images`). 

> `backend/Dockerfile` mit zwei Stages (`maven:3-eclipse-temurin-25` zum Bauen mit `mvn package -DskipTests`, `eclipse-temurin:25-jre` zum Ausführen) und `backend/.dockerignore` mit `target`. Zuerst werden nur `pom.xml` und die Abhängigkeiten (`dependency:go-offline`) kopiert, danach der Quellcode. Die Tests werden beim Image-Build übersprungen, da sie teilweise Docker brauchen.
>
> Zwei Teile sind sinnvoll, weil zum Bauen Maven, das volle JDK, der Quellcode und der Maven-Cache (`~/.m2`) gebraucht werden, zum Ausführen aber nur Java (JRE) und das fertige JAR. Das finale Image enthält nur den zweiten Teil. Es ist kleiner, startet schneller, hat weniger Angriffsfläche (kein Compiler, kein Maven, kein Quellcode) und enthält nichts, was nicht für den Betrieb gebraucht wird.
>
> | Image | Grösse |
> |---|---|
> | `grade-compass-backend:latest` (nur JRE + JAR, 53 MB) | 599 MB |
> | Build-Stage (JDK + Maven + Abhängigkeiten + Quellcode, `--target build`) | 1.15 GB |
>
> Das finale Image ist also etwa halb so gross wie ein Image mit allem aus dem Build.

    2. Erstelle im `Makefile` ein Target `docker`, welches das Image `grade-compass-backend:latest` erstellt. 

        > Target `docker` im `Makefile` ergänzt: `docker build -t grade-compass-backend:latest backend`. Aufruf mit `make docker`.
    3. Starte die Datenbank mit dem Compose-File im Backend (`backend/compose.yaml`) und das Backend als Container im selben Docker-Netzwerk. Rufe `http://localhost:8080/api/subjects` auf. Wie heisst das Netzwerk und weshalb darf in der `DB_URL` nicht `localhost` stehen? 

> Datenbank starten: `docker compose up -d` im Verzeichnis `backend` (Container `grade-compass-postgres`). Backend im selben Netzwerk starten:
> ```bash
> docker run -d --name grade-compass-backend --network backend_default -p 8080:8080 -e DB_URL=jdbc:postgresql://grade-compass-postgres:5432/gcdb grade-compass-backend:latest
> ```
> `http://localhost:8080/api/subjects` liefert `[]` mit Status 200.
>
> Das Netzwerk heisst **`backend_default`**. Compose legt es automatisch an: Projektname (= Verzeichnisname `backend`) + `_default`.
>
> In der `DB_URL` darf nicht `localhost` stehen, weil jeder Container sein eigenes Netzwerk-Interface hat. `localhost` bedeutet dort der Container selbst, und in ihm läuft keine Datenbank. Mit `localhost` meldet das Backend `Connection to localhost:5432 refused`. Stattdessen wird der Containername (`grade-compass-postgres`) verwendet. Docker löst ihn im selben Netzwerk per DNS zur IP des Datenbank-Containers auf.
    4. Ändere eine Java-Datei (z. B. einen Kommentar) und erstelle das Image erneut. Welche Schritte werden aus dem Zwischenspeicher verwendet (`Using cache` bzw. `CACHED`)? Ergänze danach im `pom.xml` eine Abhängigkeit (z. B. `spring-boot-starter-actuator`) und erstelle das Image erneut. Was ändert sich? Vergleiche die Dauer der Builds. 

        > Vorgehen: Kommentar in `GradeCompassApplication.java` ergänzen, `docker build --progress=plain .` ausführen; danach `spring-boot-starter-actuator` im `pom.xml` ergänzen und erneut bauen. Beide Änderungen habe ich danach wieder rückgängig gemacht.
        >
        > **Nach der Änderung der Java-Datei** (Dauer **18 s**): `CACHED` sind das Base Image, `WORKDIR /app`, `COPY pom.xml .` und `RUN mvn dependency:go-offline`. Neu ausgeführt werden `COPY src ./src`, `RUN mvn package` und `COPY --from=build ... app.jar`. Die Abhängigkeiten müssen nicht neu geladen werden, weil nur `pom.xml` sie bestimmt und diese Schichten unverändert sind.
        >
        > **Nach der Änderung im `pom.xml`** (Dauer **1 min 4 s**): Nur `WORKDIR /app` (und das Base Image) bleibt `CACHED`. Ab `COPY pom.xml .` wird alles neu ausgeführt: `dependency:go-offline` lädt die Abhängigkeiten neu (inklusive Actuator), danach wird kompiliert und das JAR kopiert. Der Cache wird ab der ersten geänderten Schicht ungültig.
        >
        > Die Reihenfolge im `Dockerfile` (zuerst `pom.xml` und Abhängigkeiten, dann `src`) macht Code-Änderungen schnell, weil die selten ändernden Abhängigkeiten im Cache bleiben.
    5. Erstelle ein Target `docker-clean`, welches die Container und die Images wieder entfernt. 

        > Target `docker-clean` im `Makefile`:
        > ```makefile
        > docker-clean:
        > 	-docker rm -f grade-compass-backend gc-backend-1 gc-backend-2
        > 	cd backend && docker compose down
        > 	-docker rmi grade-compass-backend:latest grade-compass-backend:1.0 grade-compass-backend:2.0
        > ```
        > Es entfernt die Backend-Container, stoppt und entfernt mit `docker compose down` die Datenbank samt Netzwerk `backend_default` (das Volume `pgdata` bleibt erhalten) und löscht die Images. Das `-` vor einem Befehl lässt `make` weiterlaufen, wenn ein Container oder Image nicht existiert. Mit `make -n docker-clean` geprüft, ausgeführt habe ich es nicht, damit das Image `1.0` erhalten bleibt.

3. Versionen nebeneinander betreiben\
    Das bestehende Image wird als Version `1.0` bezeichnet. 
    1. Ändere im `CreateSubjectRequest` die maximale Länge des Namens von 100 auf 50 Zeichen (`@Size(max = 50)`). Führe die Tests aus. Welcher Test schlägt fehl? Passe ihn an die neue Regel an. 

        > Schritte:
        >
        > 1. Das bestehende Image als Version 1.0 markieren (vor der Änderung): `docker tag grade-compass-backend:latest grade-compass-backend:1.0`
        > 2. In `CreateSubjectRequest` `@Size(max = 100)` auf `@Size(max = 50)` ändern.
        > 3. `make test` ausführen: von 80 Tests schlägt **1** fehl: `CreateSubjectRequestTest.nameWithExactly100Characters_isAccepted`, weil ein Name mit 100 Zeichen nun abgelehnt wird.
        > 4. Test angepasst: `nameWithExactly50Characters_isAccepted` (50 Zeichen gültig) und `nameWith51Characters_isRejected` (51 Zeichen abgelehnt). Im `SubjectControllerTest` heisst der Test nun `post_nameLongerThan50Characters_returns400` mit 51 Zeichen. Er wäre auch mit 101 Zeichen grün geblieben.
        > 5. `make test`: alle 80 Tests laufen wieder erfolgreich.

    2. Erstelle ein Image `grade-compass-backend:2.0`. Starte `1.0` und `2.0` gleichzeitig (Ports 8080 und 8081). Sende an beide ein neues Fach mit einem Namen aus 60 Zeichen. Was stellst du fest? 

        > Schritte:
        >
        > 1. `docker build -t grade-compass-backend:2.0 backend`
        > 2. Version 1.0 starten: `docker run -d --name gc-backend-1 --network backend_default -p 8080:8080 -e DB_URL=jdbc:postgresql://grade-compass-postgres:5432/gcdb grade-compass-backend:1.0`
        > 3. Version 2.0 starten: `docker run -d --name gc-backend-2 --network backend_default -p 8081:8080 -e DB_URL=jdbc:postgresql://grade-compass-postgres:5432/gcdb grade-compass-backend:2.0`
        > 4. Fach mit 60 Zeichen an beide senden: `curl -X POST localhost:8080/api/subjects -H "Content-Type: application/json" -d '{"name":"<60 mal a>"}'` (und dasselbe auf Port 8081).
        >
        > Beobachtung: Version **1.0** (Port 8080) akzeptiert den Namen (Status **201**), Version **2.0** (Port 8081) lehnt ihn ab (Status **400 Bad Request**). Beide Versionen laufen gleichzeitig, weil sie verschiedene Container sind und verschiedene Host-Ports verwenden. Docker-Tags erlauben es, mehrere Versionen derselben Applikation parallel zu betreiben und zu vergleichen.
    3. Version 2.0 macht Probleme. Wie gehst du auf den alten Stand zurück? 

        > Schritte:
        >
        > 1. Den Container mit der Version 2.0 entfernen: `docker rm -f gc-backend-2`
        > 2. Der Container mit Version 1.0 läuft weiter auf Port 8080. Wäre 2.0 bereits produktiv (z. B. als `latest`), würde man das alte Image wieder verwenden: `docker tag grade-compass-backend:1.0 grade-compass-backend:latest`, den Container entfernen und mit `grade-compass-backend:1.0` neu starten.
        >
        > Das geht schnell, weil das Image `1.0` mit festem Tag noch vorhanden ist und nichts neu gebaut werden muss. Darum sollte man Produktivsysteme nicht auf `latest` verlassen, sondern konkrete Versionen verwenden.
    4. Beide Versionen verwenden dieselbe Datenbank. Welche Probleme können entstehen, wenn Version 2.0 das Datenbankschema ändert (z. B. eine Spalte umbenennt)? 

        > Das Zurückrollen des Images macht Änderungen an der Datenbank nicht rückgängig. Benennt 2.0 z. B. die Spalte `name` in `title` um, erwartet Version 1.0 weiterhin `name`: Lesen und Schreiben schlagen mit SQL-Fehlern fehl (Spalte existiert nicht, oder bei `ddl-auto=update` entsteht eine neue Spalte und die Daten der alten werden nicht übernommen). Während beide Versionen parallel laufen, sehen sie unterschiedliche oder inkonsistente Daten. Das Zurückrollen auf 1.0 funktioniert dann nicht mehr ohne die Datenbank ebenfalls zurückzusetzen, wobei Daten verloren gehen können.
        >
        > Gegenmassnahmen: Schemaänderungen rückwärtskompatibel in mehreren Schritten durchführen (*expand/contract*: erst neue Spalte ergänzen und beide beschreiben, später die alte entfernen), Migrationen mit einem Tool wie Flyway oder Liquibase versionieren statt `ddl-auto=update` zu verwenden und vor der Migration ein Backup erstellen.

4. Zusatzaufgabe: Frontend als Container\
    Das Frontend (Angular) soll ebenfalls als Image ausgeliefert werden. 
    1. Erstelle im Verzeichnis `frontend` ein `Dockerfile` mit zwei Teilen: Im ersten wird die Applikation mit Node gebaut (`npm ci`, `npm run build`), im zweiten wird das Ergebnis von **nginx** ausgeliefert. 

    2. Die Applikation hat mehrere Seiten (`/subjects`, `/grades`). Weshalb braucht nginx dafür eine eigene Konfiguration? 
    3. Erstelle im `Makefile` ein Target `docker-frontend`, welches das Image erstellt. Starte den Container und rufe die Seite im Browser auf. 