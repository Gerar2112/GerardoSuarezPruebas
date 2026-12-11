# Portafolio de Pruebas — Calidad de Software

[![CircleCI](https://dl.circleci.com/status-badge/img/gh/Gerar2112/GerardoSuarezPruebas/tree/main.svg?style=svg)](https://dl.circleci.com/status-badge/redirect/gh/Gerar2112/GerardoSuarezPruebas/tree/main)

Proyecto Java con Maven enfocado en pruebas automatizadas (unitarias, integración y funcionales):

- **Pruebas unitarias (Mockito):** `src/test/java/com/fca/desarrollo/unitarias/UsuarioServicioTest.java` (9 escenarios).
- **Pruebas de integración (DBUnit + MySQL):** `src/test/java/com/fca/desarrollo/integracion/UsuarioServicioIntegrationTest.java` (5 escenarios).
- **Pruebas funcionales (Selenium WebDriver):** `src/test/java/com/fca/desarrollo/funcionales/UsuarioSeleniumTest.java` (6 escenarios).

## Ejecución con Maven

```bash
mvn clean test
```
