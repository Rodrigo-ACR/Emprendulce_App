# Emprendulce App (Android)

App de Emprendulce **para pastelerías**. Va en su propio repositorio, separada de `Emprendulce` (web, BFF y microservicios).
Las clientas compran en la web; la pastelería administra su negocio desde aquí.

- Repositorio: https://github.com/Rodrigo-ACR/Emprendulce_App.git
- Mismas reglas que `Emprendulce`: `main` protegida, `develop` para juntar cambios y una rama `feature/...` por tarea.

## Cómo se conecta con lo demás

```
App Android --https--> BFF (/api) --> microservicios --> sus bases de datos
Web (React) --https--> BFF (/api) --> los mismos microservicios
```

- La app **nunca** toca una base de datos: le habla solo al BFF, igual que la web.
- El ingreso es con la misma cuenta de Firebase Auth (mismo proyecto) y la misma verificación en dos pasos.
- Si la app necesita respuestas armadas distinto, se le agrega su propio BFF (patrón "un BFF por tipo de pantalla").

## Lo que vive solo en la app

Producción, Merma Cero (gestión de packs), Ganancias, Inventario de insumos y Predicción de demanda.

## Tecnología (todo gratis y de código abierto)

| Parte | Qué se usa |
|---|---|
| Lenguaje y pantallas | Kotlin 2.5 + Jetpack Compose (Material 3) |
| Ingreso | Firebase Auth (plan Spark) |
| Conexión con el BFF | Retrofit + OkHttp + kotlinx.serialization |
| Imágenes y avatares | Coil (los mismos SVG de la web) |
| Preferencias | DataStore |
| Pruebas | JUnit, Robolectric y Roborazzi (capturas de cada pantalla sin emulador) |

Android 8.0 o más nuevo (minSdk 26). Se compila con Android 37.2 porque lo piden las librerías actuales.

## Carpetas

```
app/src/main/java/cl/emprendulce/app/
  EmprendulceApp.kt, MainActivity.kt, Contenedor.kt   inicio de la app y piezas compartidas
  datos/red/          conexión con el BFF, errores y cookies cifradas
  datos/modelos/      lo que viaja entre la app y el BFF
  datos/sesion/       ingreso con Firebase + verificación en dos pasos
  datos/pedidos/      pedidos de la pastelería
  datos/preferencias/ cosas pequeñas guardadas en el teléfono
  ui/tema/            colores, fuentes y tema (los mismos de la web)
  ui/componentes/     botones, campos, menú de abajo, tarjetas, avatar
  ui/pantallas/       una carpeta por pantalla
  ui/navegacion/      qué pantalla se ve según la sesión
  util/               fechas en español de Chile
app/src/main/res/font       fuentes de la marca (ADLaM Display, Fraunces, Baloo 2, Poppins, Quicksand, Caveat)
app/src/main/res/drawable   íconos y logo en vector (salen de los SVG de la web)
app/src/main/assets/avatares  los mismos avatares SVG de la web
```

## Para correrla la primera vez

1. **Firebase** (una sola vez, gratis): en la consola de Firebase, en el mismo proyecto de la web,
   agrega una app Android con el paquete `cl.emprendulce.app`. Descarga `google-services.json` y déjalo en la carpeta `app`.
   Ese archivo **no va a GitHub** (está en `.gitignore`). Sin él la app abre igual, pero avisa que falta.
2. **local.properties**: Android Studio lo crea solo. Agrega la dirección del BFF copiando lo de `local.properties.ejemplo`
   (`api.debug=http://localhost:8080/api/`).
3. Levanta Emprendulce con Docker (`docker compose up -d` en la carpeta `Emprendulce`).
4. Conecta el celular por cable (o abre el emulador) y conecta su localhost con el BFF del PC.
   Hay que hacerlo cada vez que se conecta el cable o se abre el emulador:
   ```
   & "$env:LOCALAPPDATA\Android\Sdk\platform-tools\adb.exe" reverse tcp:8080 tcp:8080
   ```
   Así no hay que abrir puertos ni tocar el firewall: el BFF sigue escuchando solo en el PC (127.0.0.1).
5. Abre esta carpeta en Android Studio y corre la app.

> En pruebas (http) la opción "No pedir el código en este teléfono por 30 días" no se guarda, porque el BFF manda esa cookie
> solo por HTTPS. En la versión final (https) funciona normal.

## Seguridad

- La contraseña nunca se guarda: va directo a Firebase. El campo de contraseña es el seguro de Compose (no deja copiarla).
- Cada petición lleva el token de Firebase; el BFF lo revisa igual que con la web.
- La cookie de "confiar en este teléfono" se guarda cifrada con AES-256-GCM y una llave del Android Keystore.
- La versión final solo permite HTTPS, no deja capturas de pantalla, no se copia a respaldos en la nube y va reducida y ofuscada (R8).
- Solo entran cuentas de pastelería; si entra una clienta, se cierra la sesión y se le indica la web.

## Comandos

```
gradlew assembleDebug            arma la app de pruebas
gradlew testDebugUnitTest        corre las pruebas
gradlew recordRoborazziDebug     guarda una captura de cada pantalla en app/build/outputs/roborazzi
```

## Avisos al celular

- Usa Firebase Cloud Messaging (gratis). La app pide el permiso una vez (Android 13 o más nuevo) y registra el celular al entrar; al cerrar sesión lo quita.
- Tres canales que la pastelería puede ajustar en Android: **Pedidos** (alta prioridad), **Inventario** y **Resumen de la mañana**.
- Al tocar un aviso se abre el pedido, el inventario o la producción del día. Solo se aceptan enlaces con forma conocida (`pedido:ED-20512`, `inventario`, `produccion`).
- Para que lleguen de verdad, el servidor necesita la llave de la cuenta de servicio (ver `infraestructura/claves/firebase/LEEME.md` en el repo Emprendulce). Sin ella, los avisos igual quedan en Más > Notificaciones.

## Miga y Mi carta

- **Chat con Miga** (Más): la misma asistente de la web, por `/api/miga/...`. Muestra los productos que encuentra, la receta en un papelito y de dónde sacó la información. Respeta el cupo diario de mensajes y "Nueva" empieza una conversación de cero.
- **Mi carta** (Más): la tienda tal como la ve la clienta (perfil público `/api/pastelerias/{slug}`), por categoría, con el detalle de cada producto: tamaños y precios, alérgenos y anticipación. Avisa si un producto no tiene descripción o si la tienda está pausada.

## Avance

| Parte | Estado |
|---|---|
| 1. Esqueleto, ingreso, verificación en dos pasos, bienvenida, Inicio y Más | Listo |
| 2. Pedidos (aceptar, preparar, entregar, rechazar con motivo y devolución) | Listo |
| 3. Producción (con sugerencia) y Merma Cero (packs sorpresa) | Listo |
| 4. Ganancias (por mes, por semana, producto más rentable y Merma Cero) | Listo |
| 5. Productos (crear, editar, pausar y borrar), Mi tienda (pausa, tema, horarios y días cerrados) e Inventario (aviso de lo que se acaba y pedido al proveedor) | Listo |
| 6. Avisos al celular (pedido nuevo, por vencer y vencido, insumo por acabarse, resumen de las 8:00) y Más > Notificaciones | Listo |
| 7. Chat con Miga y Mi carta | Listo |
