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

## Presupuesto participativo

El sistema permite seleccionar varios proyectos sujetos a un presupuesto limitado mediante dos reglas:

- **Voraz:** selecciona proyectos según el número de aprobaciones, respetando el presupuesto y el orden de desempate.
- **MES (Method of Equal Shares):** distribuye inicialmente el presupuesto a partes iguales entre los votantes y financia proyectos mediante las aportaciones de sus partidarios.

También se implementa un verificador exacto de EJR (representación justificada extendida), que permite identificar contraejemplos cuando una selección incumple esta propiedad.

Los escenarios presupuestarios reproducen la tabla 5 de la memoria:

| Escenario | Proyectos financiados | Gasto | Sobrante | EJR |
|---|---|---:|---:|---|
| presupuesto_voraz | Biblioteca y sala de estudio | 55 | 5 | No |
| presupuesto_mes | Sala de estudio y bicicletas | 35 | 25 | Sí |

Ambos escenarios utilizan cinco votantes sinceros, tres proyectos y un presupuesto de 60 unidades.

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

La semilla de los escenarios de validación originales es 42. Los nuevos escenarios experimentales utilizan perfiles generados con semillas entre 1001 y 1020.

## Generación de perfiles experimentales

El sistema incorpora un generador reproducible de perfiles de preferencias
para realizar los experimentos establecidos en la memoria.

### Configuración experimental

- Número de votantes: 5, 25 y 101.
- Número de proyectos: 3, 5 y 10.
- Modelos de preferencias:
  - Cultura imparcial.
  - Mallows con phi = 0,3.
  - Mallows con phi = 0,7.
  - Preferencias unimodales.
- Semillas: 1001 a 1020, ambas incluidas.

La combinación de estos parámetros produce 720 perfiles experimentales
y 31.440 registros individuales de votantes.

Cada perfil contiene las preferencias ordinales, las utilidades cardinales,
las aprobaciones sinceras y la prioridad de desempate. En Mallows también
se conserva el centro y la distancia media de Kendall normalizada.
En los perfiles unimodales se registra el eje de referencia.

La generación es independiente de la regla electoral y utiliza flujos
aleatorios separados para garantizar la reproducibilidad.

### Componentes

| Clase | Responsabilidad |
|---|---|
| ModelosPreferencias | Implementación de los modelos generativos y distancia de Kendall. |
| PerfilesExperimentales | Generación de perfiles completos reproducibles. |
| ExportadorPerfiles | Exportación de perfiles y datos individuales a CSV. |
| LectorPerfiles | Recuperación de los perfiles guardados. |
| GeneradorPerfiles | Integración de los perfiles experimentales con JaCaMo. |

### Generación de archivos

```powershell
.\gradlew.bat exportarPerfiles -q --console=plain
```

Se generan los siguientes archivos:

| Archivo | Registros |
|---|---:|
| resultados/perfiles_experimentales.csv | 720 |
| resultados/perfiles_votantes.csv | 31440 |

Los perfiles se conservan para reutilizar las mismas entradas en las
comparaciones entre reglas electorales.

### Pruebas del generador

```powershell
.\gradlew.bat pruebasModelosPreferencias
.\gradlew.bat pruebasPerfilesExperimentales
.\gradlew.bat pruebasLectorPerfiles
```

Estas pruebas incorporan 20 comprobaciones adicionales a las 108 existentes,
alcanzando un total de 128 comprobaciones Java.

También se ha comprobado mediante SHA-256 que dos exportaciones consecutivas
producen archivos idénticos.

### Validación experimental en JaCaMo

Se han incorporado tres escenarios de validación que utilizan el perfil
n5_m3_imparcial_s1001.

```powershell
.\gradlew.bat run "-Pescenario=experimental_pluralidad"
.\gradlew.bat run "-Pescenario=experimental_borda"
.\gradlew.bat run "-Pescenario=experimental_aprobacion"
```

| Regla | Ganador esperado | Resultado |
|---|---|---|
| Pluralidad | proyecto03 | PASS |
| Borda | proyecto03 | PASS |
| Aprobación | proyecto03 | PASS |

Los tres escenarios completan correctamente la convocatoria, confirmación,
votación, recuento y comunicación del resultado.

La integración experimental se ha validado inicialmente con cinco agentes
votantes. La ejecución automatizada y la parametrización del número de
agentes se desarrollarán en la siguiente fase.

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

### Pruebas presupuestarias

```powershell
.\gradlew.bat -q --console=plain pruebasPresupuesto
```

Incluyen 24 comprobaciones sobre las reglas voraz y MES y la verificación de EJR.

### Pruebas de axiomas

```powershell
.\gradlew.bat -q --console=plain pruebasAxiomas
```

Incluyen 25 comprobaciones sobre los axiomas electorales y los órdenes sociales.

### Pruebas de métricas

```powershell
.\gradlew.bat -q --console=plain pruebasMetricas
```

Incluyen 28 comprobaciones sobre satisfacción, bienestar, distorsión y comportamiento estratégico.

### Ejecución conjunta de las pruebas Java

```powershell
.\gradlew.bat -q --console=plain pruebasReglas pruebasEstrategias pruebasPresupuesto pruebasAxiomas pruebasMetricas pruebasModelosPreferencias pruebasPerfilesExperimentales pruebasLectorPerfiles
```

En total se realizan 128 comprobaciones Java.

En Linux y macOS se pueden ejecutar las mismas tareas sustituyendo `.\gradlew.bat` por `bash gradlew`.

## Resultados y métricas

Los resultados de cada elección se generan en la carpeta `resultados/`.

Cada archivo CSV de registro de eventos electorales contiene las siguientes columnas:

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

Los bytes registrados se calculan sobre una representación canónica en UTF-8 que incluye el emisor, receptor, performativa, identificador y contenido completo del mensaje. No representan el tráfico real de red.

Las operaciones electorales entre agentes y artefactos se registran mediante eventos separados de solicitud y finalización. Los eventos internos se registran por separado y la finalización de una operación no implica necesariamente su aceptación.

Al repetir un escenario con el mismo identificador se sobrescribe su archivo CSV anterior.

## Métricas adicionales

Para las elecciones con un único ganador:

- Puntuación de Borda normalizada.
- Bienestar social y bienestar máximo.
- Distorsión.
- Cumplimiento del criterio de Condorcet.
- Ganador de referencia con votación sincera.

Para las elecciones presupuestarias:

- Gasto, sobrante y fracción del presupuesto utilizada.
- Satisfacción individual y media.
- Porcentaje de votantes sin cobertura.
- Exhaustividad de la selección.
- Cumplimiento de EJR y tiempo de certificación.

Para el comportamiento estratégico:

- Cambio de papeleta y de ganador.
- Mejora ordinal y variación de utilidad.
- Amenaza real y bloqueo defensivo.
- Cambios innecesarios y perjudiciales.

## Análisis de axiomas electorales

Se implementan verificadores de los siguientes axiomas y propiedades:

- Criterio de Condorcet.
- Monotonía.
- Independencia de alternativas irrelevantes (IIA).
- Retirada de alternativas perdedoras.
- Consistencia.

Cada comprobación devuelve CUMPLE, INCUMPLE o NO_APLICA.

### Ejecución del análisis exhaustivo

```powershell
.\gradlew.bat -q --console=plain analisisAxiomas
```

El análisis enumera todos los perfiles ordinales con tres proyectos y entre uno y tres votantes para seis reglas electorales. Las comprobaciones de consistencia combinan electorados disjuntos.

| Indicador | Cantidad |
|---|---:|
| Perfiles enumerados | 258 |
| Comprobaciones totales | 605121 |
| Comprobaciones aplicables | 120019 |
| Cumplimientos | 113597 |
| Incumplimientos | 6422 |
| No aplicables | 485102 |

Los resultados se almacenan en:

- `resultados/axiomas_perfiles.csv`
- `resultados/axiomas_casos.csv`
- `resultados/axiomas_resumen.csv`

El cumplimiento en los perfiles analizados no constituye por sí solo una demostración general del axioma.

## Limitaciones actuales

- Los escenarios de validación utilizan perfiles de preferencias fijos.
- La información completa se refiere a las papeletas sinceras de los demás agentes, no a sus futuras decisiones estratégicas.
- Para configuraciones ordinales grandes, la búsqueda utiliza un muestreo reproducible de hasta 1000 candidatas, por lo que no garantiza encontrar la manipulación óptima.
- La aprobación utiliza una enumeración exhaustiva de subconjuntos para el rango de alternativas soportado.
- La dictadura se utiliza únicamente como referencia sincera.
- Las pruebas funcionales no sustituyen los experimentos estadísticos con múltiples perfiles y semillas.
- El análisis exhaustivo de axiomas se limita a perfiles ordinales pequeños.
- Quedan pendientes los experimentos estadísticos con electorados mayores, diferentes culturas de preferencias y múltiples semillas.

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
│   │       ├── ModelosPreferencias.java
│   │       ├── PerfilesExperimentales.java
│   │       ├── ExportadorPerfiles.java
│   │       ├── LectorPerfiles.java
│   │       ├── PruebasModelosPreferencias.java
│   │       ├── PruebasPerfilesExperimentales.java
│   │       ├── PruebasLectorPerfiles.java
│   │       ├── UrnaElectoral.java
│   │       ├── Recolector.java
│   │       ├── ReglasVotacion.java
│   │       ├── ReglasPresupuestarias.java
│   │       ├── AxiomasElectorales.java
│   │       ├── AnalisisAxiomas.java
│   │       ├── MetricasElectorales.java
│   │       ├── PruebasPresupuesto.java
│   │       ├── PruebasAxiomas.java
│   │       ├── PruebasMetricas.java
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