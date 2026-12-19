# Projekt TBO – Proces DevSecOps CI/CD

Repozytorium zawiera implementację zautomatyzowanego procesu **CI/CD z mechanizmami bezpieczeństwa (DevSecOps)** dla aplikacji webowej **SpringThymeleafCRUD** (`com.example:thymeleaf`, Java 11, Spring Boot 2.5.3).

## Zespół

* [Imię i nazwisko 1]
* [Imię i nazwisko 2]
* [Imię i nazwisko 3]

## Wykorzystane środowisko i narzędzia

* **Platforma i repozytorium kodu:** GitHub (`e66e/tbo_proj`)
* **System CI/CD:** GitHub Actions (`.github/workflows/ci-cd.yml`)
* **Aplikacja:** `SpringThymeleafCRUD` (Maven, Java 11, Spring Boot 2.5.3, Thymeleaf, H2)
* **Rejestr obrazów:** Docker Hub (`[DOCKERHUB_USERNAME]/spring-thymeleaf-crud`)
* **Testy i skanery bezpieczeństwa:**
  * **Testy jednostkowe:** Maven Surefire (`mvn -B test`)
  * **SAST:** [Semgrep](https://semgrep.dev/) (`p/java`, `p/owasp-top-ten`)
  * **SCA:** [Trivy](https://trivy.dev/) (`trivy fs` – zależności projektu)
  * **DAST:** [OWASP ZAP](https://www.zaproxy.org/) (`zap-full-scan.py`)
  * **Skan obrazu Docker:** Trivy (`trivy image`)

## Architektura procesu CI/CD

Workflow `DevSecOps CI/CD` uruchamia się automatycznie przy:
* każdym `push` na dowolną gałąź (`branches: ["**"]`),
* każdym `pull_request` kierowanym do gałęzi `main`.

### Kolejność i bramki bezpieczeństwa (quality gates)

```text
push / pull_request
   ├── unit-tests (Maven: mvn -B test)
   ├── sast       (Semgrep: p/java, p/owasp-top-ten)
   ├── sca        (Trivy fs: HIGH, CRITICAL)
   └── dast       (OWASP ZAP: zap-full-scan.py na http://localhost:8080)
           │
           ▼  (wyłącznie dla zdarzenia push i gdy WSZYSTKIE powyższe etapy zakończą się sukcesem)
   docker-build-push
     ├── Określenie tagu (main → :latest, pozostałe gałęzie → :beta)
     ├── docker build
     ├── Trivy image (HIGH, CRITICAL → exit code 1)
     └── docker push do Docker Hub
```

### Opis poszczególnych etapów

1. **`Unit Tests`** – kompiluje projekt na JDK 11 (Temurin) z wykorzystaniem cache Mavena i uruchamia testy poleceniem `mvn -B test`.
2. **`SAST (Semgrep)`** – statyczna analiza kodu źródłowego z regułami `p/java` oraz `p/owasp-top-ten` i flagą `--error` (wykrycie problemu przerywa pipeline). Wyłączono wyłącznie plik `src/main/resources/static/vendors/jquery-mask/Dockerfile` pochodzący z zewnętrznej biblioteki front-endowej. Raport zapisywany jest jako artefakt `semgrep-report`.
3. **`SCA (Trivy fs)`** – buduje paczkę JAR (`mvn -B -DskipTests package`), a następnie skanuje zależności pod kątem podatności o poziomie `HIGH` i `CRITICAL` (`--exit-code 1`). Raport zapisywany jest jako artefakt `trivy-fs-report`.
4. **`DAST (OWASP ZAP)`** – buduje i uruchamia aplikację Spring Boot w tle na porcie `8080`, weryfikuje jej dostępność przez `curl`, wykonuje pełny skan dynamiczny (`zap-full-scan.py`), a następnie niezależnie od wyniku zatrzymuje proces aplikacji (`if: always()`) i zapisuje raporty HTML i JSON jako artefakt `zap-report`.
5. **`Build, Scan and Push Docker Image`** – uruchamia się wyłącznie dla zdarzenia `push` i wymaga powodzenia wszystkich 4 powyższych etapów (`needs: [unit-tests, sast, sca, dast]`). Buduje obraz lokalnie z tagiem:
   * `:latest` – dla gałęzi `main`,
   * `:beta` – dla każdej pozostałej gałęzi.
   
   Przed wypchnięciem do Docker Hub obraz jest dodatkowo skanowany narzędziem `trivy image` (`HIGH`/`CRITICAL`, `--exit-code 1`). Logowanie i publikacja korzystają z sekretów repozytorium `DOCKERHUB_USERNAME` i `DOCKERHUB_TOKEN`.

### Dobrze zastosowane praktyki bezpieczeństwa w workflow

* Ograniczenie uprawnień tokenu `GITHUB_TOKEN` do minimum (`permissions: contents: read`).
* Przypięcie akcji zewnętrznych (`actions/checkout`, `actions/setup-java`, `actions/upload-artifact`, `docker/login-action`) do pełnych hashy commitów (SHA).
* Brak wykonywania etapu logowania i publikacji obrazu na zdarzeniach `pull_request`.

## Konfiguracja repozytorium (GitHub)

### Ochrona gałęzi `main` (Ruleset: `Default-branch-rules`)

Dostęp do gałęzi domyślnej (`main`) zabezpieczony jest aktywnym Rulesetem (`Settings → Rules → Rulesets → Default-branch-rules`, status: **Active**), obejmującym wyłącznie cel `Default` (`main`).

* **Bypass list:** `Repository admin` (tryb `Always allow`) – wyłącznie właściciel repozytorium (`e66e`) może omijać reguły ochrony i wprowadzać bezpośrednie zmiany na `main`.
* **Reguły ochrony:**
  * `Restrict deletions` – blokuje usunięcie gałęzi `main`.
  * `Block force pushes` – blokuje nadpisywanie historii (`git push --force`) na `main`.
  * `Restrict updates` – ogranicza aktualizowanie gałęzi `main` (zarówno bezpośredni `push`, jak i `Merge pull request`) wyłącznie do osób z *Bypass list* (`Repository admin`).
  * `Require a pull request before merging` – wymaga wprowadzania zmian przez Pull Request dla użytkowników spoza *Bypass list*.
  * `Require status checks to pass` – wymaga pozytywnego przejścia poniższych jobów CI/CD przed zmergowaniem PR:
    * `Unit Tests`
    * `SAST (Semgrep)`
    * `SCA (Trivy fs)`
    * `DAST (OWASP ZAP)`
* **Pozostałe ustawienia:** opcja `Restrict creations` pozostaje odznaczona, aby nie blokować pracy na gałęziach roboczych.

### Tworzenie nowych gałęzi i ograniczenia platformy GitHub

* Wypchnięcie zmiany na gałąź inną niż `main` uruchamia workflow CI/CD i buduje obraz Docker z tagiem `:beta`, natomiast push na `main` – z tagiem `:latest`.
* **Ograniczenie konta osobistego GitHub:** osoby z zewnątrz nie mogą samodzielnie tworzyć gałęzi bezpośrednio w cudzym repozytorium, a samego otwierania Pull Requestów (np. z forków) nie da się całkowicie zablokować. Dlatego:
  * **Nowe gałęzie** mogą tworzyć zaproszeni współpracownicy (*Collaborators*, bez roli administratora – obejmują ich reguły na `main`), a pozostali użytkownicy pracują w modelu *fork → Pull Request*.
  * **Bezpośrednie pushe oraz mergowanie zmian do `main`** pozostają zablokowane dla wszystkich użytkowników poza właścicielem repozytorium (`e66e`).

### Uprawnienia, sekrety i rejestr obrazów

* **Dostęp dla prowadzącego:** nadano uprawnienia użytkownikowi `@siewer` **[potwierdź w `Settings → Collaborators`]**.
* **Sekrety (`Settings → Secrets and variables → Actions`):**
  * `DOCKERHUB_USERNAME`
  * `DOCKERHUB_TOKEN`
* **Repozytorium obrazów Docker Hub:** [link do publicznego repozytorium na hub.docker.com]

## Raport z bazowego uruchomienia pipeline'u

Przykładowy przebieg dla commita `16819130a75da07be8cef884c118e069f8d16bfe`:

| Etap | Status | Podsumowanie |
| :--- | :--- | :--- |
| Unit Tests | FAIL | 37/85 testów zakończonych niepowodzeniem (`CreateStudentDTOValidationTest`) – [uzupełnij po naprawie] |
| SAST (Semgrep) | PASS | 207 uruchomionych reguł na 1777 plikach, 0 znalezisk |
| SCA (Trivy fs) | FAIL (`exit 1`) | 78 znanych podatności w `pom.xml` (`HIGH: 55`, `CRITICAL: 23`), m.in. `spring-boot` 2.5.3, `spring-*` 5.3.9, `tomcat-embed-core` 9.0.50, `h2` 1.4.200, `thymeleaf` 3.0.12.RELEASE |
| DAST (OWASP ZAP full) | FAIL (`exit 2`) | 37 URL, `FAIL-NEW: 0`, `WARN-NEW: 10`, `PASS: 133` (czas: ~38 min; kod wyjścia `2` oznacza wyłącznie ostrzeżenia, m.in. brak nagłówków bezpieczeństwa, brak Anti-CSRF, `jsessionid` w URL) |
| Build, Scan & Push | SKIPPED | Zablokowany przez niepowodzenie wcześniejszych etapów zgodnie z założeniami bramki bezpieczeństwa |

*Uwaga: Zgodnie z założeniami projektu celem Zadania 1 nie jest usuwanie podatności występujących fabrycznie w wybranej aplikacji bazowej – ich wykrywanie potwierdza poprawne działanie mechanizmów bezpieczeństwa. Pełne raporty z każdego uruchomienia dostępne są jako artefakty w zakładce **Actions** (`semgrep-report`, `trivy-fs-report`, `zap-report`, `trivy-image-report`).*

*(Wcześniejsze porównawcze uruchomienie z użyciem `zap-baseline.py` trwało ok. 1 min i zwróciło `FAIL-NEW: 0`, `WARN-NEW: 11`, `PASS: 57`, jednak z uwagi na brak aktywnego skanowania wariantem docelowym pozostał `zap-full-scan.py`.)*

## Zadanie 2 – Weryfikacja procesu CI/CD

* **Gałąź z podatnościami:** 
* **Link do uruchomienia workflow:**
* **Opis wprowadzonych podatności:**