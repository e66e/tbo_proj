# tbo_proj

### Specyfikacja:

- Platforma: GitHub
- Język/Framework: Java/Spring + Maven

### Kolejność w potoku CI/CD

1. Testy jednostkowe
2. Semgrep
3. Trivy fs
4. OWASP ZAP
5. Budowanie obrazu
6. Trivy image
7. Jeżeli wszystkie poprzednie kroki zakończyły się sukcesem, wtedy wykonywany jest push na DockerHub

### Zasady tagowania:

- main → :latest
- każda inna gałąź → :beta

### Credits:

- App: https://github.com/pedrohenriquelacombe/spring-thymeleaf-crud-example
