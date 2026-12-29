# Sistema de votación multiagente (JaCaMo 1.3)

Proyecto de Sistemas Basados en Agentes para la selección de proyectos universitarios mediante mecanismos de decisión colectiva.

El sistema permite comparar distintas reglas electorales y estudiar el comportamiento de votantes sinceros y estratégicos con diferentes niveles de información.

## Requisitos

- Java JDK 21.
- Git para la gestión del repositorio.
- JaCaMo 1.3.1.
- Jason 3.3.2.

Las dependencias se gestionan mediante Gradle Wrapper, incluido en el repositorio, por lo que no es necesario instalar Gradle manualmente.

## Cómo ejecutar

### Windows (PowerShell)

```powershell
.\gradlew.bat -q --console=plain
```

### Linux / macOS

```bash
bash gradlew -q --console=plain
```

La ejecución por defecto realiza una elección mediante pluralidad con cinco votantes sinceros y tres proyectos universitarios.

## Arquitectura multiagente

El sistema está formado por los siguientes agentes:

- **Secretario:** prepara la elección, abre la urna, convoca a los votantes, controla el plazo y comunica el resultado.
- **Votantes:** mantienen sus preferencias privadas, seleccionan una papeleta de acuerdo con su estrategia y emiten su voto.

El entorno CArtAgO contiene tres artefactos principales:

- **GeneradorPerfiles:** prepara el escenario, las preferencias verdaderas y las papeletas sinceras.
- **UrnaElectoral:** valida las papeletas, controla los permisos de acceso a la información y realiza el recuento.
- **Recolector:** registra los eventos y las métricas de cada ejecución en archivos CSV.

La comunicación entre los agentes se realiza mediante mensajes Jason. La decisión estratégica de cada votante se controla mediante sus propios planes, utilizando Java como apoyo para los cálculos.

## Reglas electorales

| Regla | Descripción |
|---|---|
| Pluralidad | Cuenta la primera opción de cada votante. |
| Borda | Asigna puntuaciones según la posición de cada alternativa. |
| Copeland | Compara las alternativas por parejas. |
| Kemeny | Calcula el orden óptimo mediante programación dinámica. |
| IRV | Elimina sucesivamente alternativas y transfiere sus votos. |
| Aprobación | Cuenta los apoyos recibidos por cada alternativa. |
| Dictadura | Selecciona la primera opción del votante1 como referencia. |

IRV corresponde a la variante de STV con un único ganador.

Los empates se resuelven mediante un orden de prioridad fijo, definido antes de la elección.

## Estrategias de los votantes

- **Sincera:** el agente emite la papeleta correspondiente a sus preferencias verdaderas.
- **Mejora:** el agente busca una papeleta que permita obtener un ganador mejor situado en sus preferencias.
- **Defensiva:** el agente intenta evitar que gane su alternativa menos preferida.

El votante conserva la papeleta sincera si no encuentra una candidata que mejore estrictamente su objetivo.

## Niveles de información

- **Ninguna:** el votante no consulta las papeletas de otros agentes.
- **Completa:** el votante conoce las papeletas sinceras de los demás participantes.
- **Parcial:** el votante recibe un sondeo anónimo del 40 % de los demás participantes, redondeado hacia arriba.

En el caso parcial, el agente completa el perfil estimado mediante muestreo con reemplazo a partir de las papeletas observadas.

Las semillas permiten reproducir los sondeos y la generación de candidatas.

## Selección de escenarios

Los escenarios se pueden seleccionar mediante el parámetro `escenario` de Gradle.

### Ejemplo en Windows

```powershell
.\gradlew.bat -q --console=plain "-Pescenario=borda"
```

### Ejemplo en Linux / macOS

```bash
bash gradlew -q --console=plain -Pescenario=borda
```

Los escenarios disponibles son:

| Escenario | Regla | Estrategia | Información | Ganador esperado |
|---|---|---|---|---|
| base | Pluralidad | Sincera | Ninguna | Biblioteca |
| borda | Borda | Sincera | Ninguna | Bicicletas |
| copeland | Copeland | Sincera | Ninguna | Bicicletas |
| kemeny | Kemeny | Sincera | Ninguna | Bicicletas |
| irv | IRV | Sincera | Ninguna | Bicicletas |
| aprobacion | Aprobación | Sincera | Ninguna | Bicicletas |
| dictadura | Dictadura | Sincera | Ninguna | Biblioteca |
| mejora_completa | Pluralidad | Mejora | Completa | Bicicletas |
| defensiva_completa | Pluralidad | Defensiva | Completa | Bicicletas |
| mejora_parcial | Pluralidad | Mejora | Parcial | Biblioteca |
| defensiva_parcial | Pluralidad | Defensiva | Parcial | Biblioteca |
| mejora_4 | Pluralidad | Mejora | Completa | Bicicletas |
| defensiva_4 | Pluralidad | Defensiva | Completa | Biblioteca |
| mejora_borda | Borda | Mejora | Completa | Bicicletas |
| mejora_copeland | Copeland | Mejora | Completa | Bicicletas |
| mejora_kemeny | Kemeny | Mejora | Completa | Bicicletas |
| mejora_irv | IRV | Mejora | Completa | Bicicletas |
| mejora_aprobacion | Aprobación | Mejora | Completa | Bicicletas |

Todos los escenarios utilizan cinco votantes y tres proyectos, excepto `mejora_4` y `defensiva_4`, que utilizan cuatro proyectos.

En los escenarios estratégicos, el votante5 utiliza la estrategia indicada mientras que los otros cuatro mantienen una estrategia sincera.

La semilla de los escenarios de validación es 42.

## Pruebas

### Compilación

```powershell
.\gradlew.bat compileJava
```

### Pruebas base del sistema

```powershell
.\gradlew.bat -q --console=plain runPruebas
```

Comprueban los permisos, el rechazo de votos duplicados, el cierre prematuro, el cierre correcto y el vencimiento del plazo electoral.

### Pruebas de reglas electorales

```powershell
.\gradlew.bat -q --console=plain pruebasReglas
```

Incluyen 15 comprobaciones de resultados conocidos, empates, ciclos de Condorcet y el orden óptimo de Kemeny.

### Pruebas de estrategias

```powershell
.\gradlew.bat -q --console=plain pruebasEstrategias
```

Incluyen 16 comprobaciones sobre generación de candidatas, reproducibilidad, información completa y parcial y objetivos estratégicos.

En Linux y macOS se pueden ejecutar las mismas tareas sustituyendo `.\gradlew.bat` por `bash gradlew`.

## Resultados y métricas

Los resultados de cada elección se generan en la carpeta `resultados/`.

Cada archivo CSV contiene las siguientes columnas:

```text
ejecucion_id,semilla,configuracion,tiempo_ciclo,agente,evento,metrica,valor
```

Entre las métricas registradas se incluyen:

- Votos recibidos, aceptados y rechazados.
- Mensajes intercambiados.
- Cantidad de información consultada.
- Tiempo de recuento.
- Número de papeletas candidatas evaluadas.
- Tiempo acumulado de evaluación de candidatas.
- Tiempo acumulado de evaluación hasta la primera mejora.
- Ganador sincero previsto.
- Ganador estratégico previsto.
- Ganador oficial.

El campo `tiempo_ciclo` representa actualmente el tiempo transcurrido en milisegundos desde el inicio del registro.

El valor -1 en `primera_mejora_ns` indica que no se ha encontrado ninguna mejora respecto a la papeleta sincera.

Los bytes registrados corresponden a una estimación del contenido de los mensajes.

Al repetir un escenario con el mismo identificador se sobrescribe su archivo CSV anterior.

## Limitaciones actuales

- Los escenarios de validación utilizan perfiles de preferencias fijos.
- La información completa se refiere a las papeletas sinceras de los demás agentes, no a sus futuras decisiones estratégicas.
- Para configuraciones ordinales grandes, la búsqueda utiliza un muestreo reproducible de hasta 1000 candidatas, por lo que no garantiza encontrar la manipulación óptima.
- La aprobación utiliza una enumeración exhaustiva de subconjuntos para el rango de alternativas soportado.
- La dictadura se utiliza únicamente como referencia sincera.
- Las pruebas funcionales no sustituyen los experimentos estadísticos con múltiples perfiles y semillas.
- La selección presupuestaria, los criterios de proporcionalidad y el análisis experimental general quedan pendientes de integración.

## Estructura del proyecto

```text
votacion_campus/
├── votacion_campus.jcm
├── pruebas_base.jcm
├── build.gradle
├── gradlew
├── gradlew.bat
├── src/
│   ├── agt/
│   │   ├── secretario.asl
│   │   ├── votante.asl
│   │   ├── secretario_test.asl
│   │   └── votante_test.asl
│   ├── env/
│   │   └── votacion/
│   │       ├── GeneradorPerfiles.java
│   │       ├── UrnaElectoral.java
│   │       ├── Recolector.java
│   │       ├── ReglasVotacion.java
│   │       ├── EstrategiasVotacion.java
│   │       ├── PruebasReglas.java
│   │       ├── PruebasEstrategias.java
│   │       ├── configuracion_escenario.java
│   │       ├── preparar_busqueda.java
│   │       └── evaluar_candidata.java
│   └── org/
├── resultados/
└── README.md
```