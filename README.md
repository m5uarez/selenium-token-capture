# Selenium Keycloak Token Capture

Automatización en **Java 21 + Selenium 4** que inicia sesión en una aplicación protegida por **Keycloak** y captura el `token` **leyendo el tráfico de red del navegador con Chrome DevTools Protocol (CDP)**. El token se guarda en un archivo para que otro proceso lo consuma, y el proyecto se distribuye como un `.jar` ejecutable que corre de forma programada.

## El problema

La aplicación obtiene sus tokens mediante el flujo **OAuth2 / OpenID Connect Authorization Code**: después del login, el JavaScript del navegador hace un `POST` al endpoint `/protocol/openid-connect/token` y recibe un JSON con `access_token` y `refresh_token`.

Ese token **nunca se muestra en pantalla**, así que una automatización de UI tradicional (leer elementos del DOM) no puede obtenerlo. La solución fue escuchar la red del navegador mientras Selenium realiza el login.

## Cómo funciona

```mermaid
sequenceDiagram
    participant App
    participant Chrome
    participant Keycloak
    App->>Chrome: Abre el navegador (Selenium)
    App->>Chrome: Activa la escucha de red (CDP Network.enable)
    App->>Chrome: Completa usuario y contraseña, clic en ingresar
    Chrome->>Keycloak: POST /protocol/openid-connect/token
    Keycloak-->>Chrome: JSON { access_token, refresh_token, ... }
    Chrome-->>App: Evento Network.responseReceived (requestId)
    App->>Chrome: Network.getResponseBody(requestId)
    App->>App: Extrae refresh_token y lo guarda en archivo
```

1. `DriverFactory` crea Chrome con la configuración del proyecto (modo headless opcional).
2. `TokenCapture` abre una sesión CDP y registra un listener de respuestas **antes** del login.
3. `LoginPage` (Page Object) completa el formulario de Keycloak.
4. El listener identifica la respuesta del endpoint de token y guarda su `requestId`.
5. Se pide el cuerpo de esa respuesta, se parsea el JSON y se toma el `refresh_token`.
6. `TokenFileWriter` lo escribe en disco. El proceso termina con código `0` (éxito) o `1` (error).

## Tecnologías

| | |
|---|---|
| Lenguaje | Java 21 |
| Automatización | Selenium 4 (WebDriver + Chrome DevTools Protocol) |
| Tests | TestNG |
| Build | Maven, `maven-shade-plugin` (fat jar ejecutable) |
| Patrones | Page Object, Factory, configuración externa |

## Decisiones técnicas destacadas

- **CDP independiente de la versión de Chrome.** En lugar de las clases tipadas de Selenium (`devtools.v153`, `v154`…), que quedan atadas a una versión específica de Chrome, se usan comandos y eventos CDP **por nombre** (`Network.enable`, `Network.responseReceived`, `Network.getResponseBody`). Así, las actualizaciones automáticas de Chrome no rompen la captura.
- **Filtro del preflight CORS.** El navegador envía una petición `OPTIONS` previa al mismo endpoint, que no tiene cuerpo. El listener solo acepta respuestas JSON para quedarse con la correcta.
- **Concurrencia.** El listener de CDP corre en otro hilo; el `requestId` se comparte con un `AtomicReference` y se espera con `WebDriverWait`, sin `Thread.sleep`.
- **Esperas explícitas** en todas las interacciones con la página (`BasePage`).
- **Configuración fuera del código.** URL, credenciales y rutas viven en `config.properties`, excluido del repositorio. `Config` lo busca en este orden: ruta indicada con `-Dconfig`, carpeta del `.jar` y classpath de tests. Si falta una clave, falla de inmediato con un mensaje claro.
- **Fat jar ejecutable.** `maven-shade-plugin` empaqueta Selenium y sus dependencias en un solo archivo. Usa `ServicesResourceTransformer` para conservar los registros de `ServiceLoader` de Selenium y excluye las firmas de los jars originales.
- **Pensado para ejecución desatendida.** Modo headless configurable, recursos que se liberan siempre en un bloque `finally` y código de salida apto para el Programador de tareas o scripts.

## Estructura

```
src/
├── main/java/com/tokencapture/
│   ├── App.java                  Punto de entrada del .jar
│   ├── core/
│   │   ├── BasePage.java         Acciones comunes con esperas explícitas
│   │   ├── Config.java           Lectura de config.properties
│   │   ├── DriverFactory.java    Creación y configuración de Chrome
│   │   ├── TokenCapture.java     Captura de red con CDP
│   │   └── TokenFileWriter.java  Escritura del token en disco
│   └── pages/
│       └── LoginPage.java        Page Object del login de Keycloak
└── test/
    ├── java/com/tokencapture/steps/
    │   └── LoginTest.java        Test TestNG del flujo completo
    └── resources/
        └── config.properties.example
```

## Requisitos

- Java 21
- Maven 3.9+
- Google Chrome (el chromedriver lo descarga Selenium Manager automáticamente)

## Configuración

Copiar la plantilla y completar los valores:

```
src/test/resources/config.properties.example  →  config.properties
```

```properties
keycloak.url=https://keycloak.ejemplo.com/realms/MiRealm/protocol/openid-connect/auth?...
usuario=mi_usuario
password=mi_password
token.ruta=D:/Tokens
token.archivo=token.txt
headless=false
```

`config.properties` está en el `.gitignore`: las credenciales nunca se suben al repositorio.

## Ejecución

**Tests (TestNG):**

```bash
mvn test
```

**Generar el `.jar` ejecutable:**

```bash
mvn clean package -DskipTests
```

**Ejecutar el `.jar`** (con `config.properties` en la misma carpeta, o indicando su ruta):

```bash
java -jar target/selenium-token.jar
java -Dconfig=C:/ruta/config.properties -jar target/selenium-token.jar
```

**Desde VS Code:** crear una configuración en `.vscode/launch.json` que ejecute `com.tokencapture.App` con `"vmArgs": "-Dconfig=<ruta a config.properties>"`.

## Autor

**Maximiliano Suarez**
