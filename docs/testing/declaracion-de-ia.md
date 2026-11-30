# Declaración y plan de uso de IA

## 8.1 IA usada para testear
| Herramienta | Para qué | Cómo se verificó |
| --- | --- | --- |
| Claude Code (modelo Claude Sonnet 5.5, `claude-sonnet-5-5`), aplicación de escritorio | Escribir y ejecutar pruebas (unitarias, E2E, API, carga, seguridad), configurar el CI, diagnosticar fallas y corregir defectos, con revisión del equipo | Toda prueba se ejecutó localmente y en el CI; el build exige cobertura y mutación; los fallos del CI se leyeron en las anotaciones |
| Claude Code (modelo Claude Opus 5.5, `claude-opus-5-5`), extensión de VS Code, 28 al 30/11 | Corregir el comando de Newman del CI, configurar las claves de SonarCloud, crear los tags `v1.0-final` y `v1.0-testing`, corregir los hallazgos de SonarCloud y del contrato (`fd9a34c`) con 5 pruebas nuevas (2 de backend y 3 de frontend), completar el README y redactar el borrador de la presentación, del guion y de las actualizaciones de estos documentos. También insertó las líneas de firma de backend y API a pedido de Juan Peiretti, que informó haber revisado esas pruebas | Suites completas en local (521 de backend y 220 de frontend, sin fallos) y CI de `fd9a34c` en verde. Se comprobó que `ProductSchemaTest` falla si se quita la corrección. Revisión del equipo: Nicolás Alfonsin, según informó el equipo el 30/11 |
| Playwright, axe, Lighthouse, ZAP, Schemathesis, Trivy, gitleaks, k6, PIT | Herramientas de prueba (no son IA generativa) | Sus resultados son los de este informe |

**Documentos redactados con IA (27/11):** la matriz de trazabilidad, los escenarios en Gherkin, el manual de usuario y la actualización del registro de defectos. Claude Code los redactó leyendo el código, los tests y las pantallas reales; después se verificó con un script que las 64 pruebas citadas en la matriz existen en el repositorio y que los 98 casos coinciden entre los dos documentos. Lo que no se pudo verificar (IDs de HU contra la lista del 03/11 y Jira) está marcado como provisorio.

**Prompt representativo (resumido):** "Revisá la rúbrica de aprobación y verificá qué cumple el proyecto; seguí con el punto 3 (headers, 401/403, timeouts, DLQ, ETag, BOLA, XXE)".

**Qué se aceptó:** pruebas con comportamiento verificable (acceso, límites, estados, concurrencia), la sonda de seguridad, la colección de Postman generada desde una tabla, el CI.
**Qué se corrigió o descartó, y cómo se detectó:**
- La expresión regular del filtro de HTML rechazaba textos legítimos como `"a < b"`: la detectó una prueba propia y se corrigió.
- Una prueba de persistencia del broker falla con Java 26 por un problema de Netty, no de la aplicación: se limitó a Java ≤ 24 con la justificación escrita en el código y corre en el CI (Java 21).
- Selectores de Playwright inventados al principio (botón "Ingresar"): los detectó la ejecución real y se corrigieron.
- **Error grave de la IA:** se corrió Schemathesis con token de administrador contra la base local de desarrollo; vació las preguntas frecuentes y creó datos basura. Se detectó por la salida del propio contrato, se restauró desde una copia y se fijó la regla de correr esas herramientas solo contra el sistema efímero del CI.
- Primer intento de la sonda: varias "fallas" eran errores de la propia sonda (cuerpos mal formados, comparaciones erróneas); se separaron de los defectos reales revisando el código.
- **Diagnóstico incorrecto de la IA (28/11):** informó que todas las pruebas de Newman habían pasado mirando solo el color del paso. El mismo paso también salía en verde con el comando mal escrito, sin informar resultados. Se comprobó después con las anotaciones del CI (227 aserciones, 0 fallidas).
- **Diagnóstico incorrecto de la IA (28/11):** informó que no había nada que corregir en SonarCloud porque el Quality Gate estaba aprobado. El Gate evalúa el código nuevo; las métricas del código total mostraron 2 bugs Critical y confiabilidad D. Se detectó al contrastar cada criterio de la rúbrica.

**Responsabilidad:** todo test generado con IA debe ser revisado y firmado por un integrante (autor en Git) que pueda explicarlo en la defensa. **Cada integrante tiene que revisar los tests que firma antes de la presentación.**

## 8.2 IA por usar (plan)
| Herramienta / uso | Objetivo medible | Riesgo que controla |
| --- | --- | --- |
| Generación de casos de prueba a partir de las HU en Gherkin | 100 % de las HU con ≥ 3 criterios y ≥ 40 % de casos negativos o de borde | Huecos en la trazabilidad |
| Triage de defectos con IA sobre los reportes del CI | Reducir el tiempo de diagnóstico de un fallo del CI a < 15 min | Fallos que se arrastran |
| Pruebas visuales automáticas (capturas por viewport) | 0 regresiones visuales en 360/768/1280 px | Cambios de estilo no detectados |
| Revisión defensiva del código con IA antes de cada entrega | 0 hallazgos críticos nuevos por entrega | Defectos de seguridad tardíos |

Toda salida de IA se acepta solo con una prueba ejecutada que la respalde.

## 8.3 Funcionalidad de IA del sistema
Salchi Bot **no usa un modelo de lenguaje**: es determinista (`ChatAdvisor` y `FaqMatcher`, ver el código y la Javadoc), funciona sin conexión y sin claves. Por eso no aplican la inyección de prompt ni la fuga de datos de un modelo. Sus reglas están cubiertas por pruebas unitarias y por el E2E de preguntas frecuentes.
## 8.4 Revisión y firma de pruebas
| Área | Suites revisadas y ejecutadas | Responsable (firma en Git) |
| --- | --- | --- |
| Frontend (unitarias y componentes) | `app/src/app/test/**` (23 archivos: routing, validaciones de checkout, pantallas de tienda, carrito, ruleta, Salchi Bot y admin) | Marco Gillone |
| End-to-End, responsive y accesibilidad | `app/src/app/e2e/**` (4 specs: compra, administración/ayuda, responsive + axe-core WCAG 2.2 AA y CSP en navegador) | Marco Gillone |
| Backend (unitarias, de componente y de integración) | `app/src/test/**` (53 archivos: controladores, servicios, pagos, seguridad, configuración, modelo y repositorios con MySQL real) | Juan Peiretti |
| API, carga y seguridad | `app/tests-api/**` (sonda de seguridad, concurrencia de stock, carga con k6, demo y generador de la colección Postman) | Juan Peiretti |
