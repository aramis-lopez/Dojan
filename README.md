# PlanetGo · EcoBit (Hackatón ODS 13)

App familiar para aprender a cuidar el planeta jugando, medir la huella de carbono del hogar y ahorrar.
Brote, el arbolito, acompaña a toda la familia como amigo virtual con IA.

| Carpeta | Qué es |
|---|---|
| `PlanetGoAndroid/` | App Android · Kotlin + Jetpack Compose |
| `PlanetGoiOS/` | App iOS · SwiftUI (Xcode 27, formato `project.xcproj`) |
| `PlanetGoSensores/` | Simulador web 2D de los medidores de agua y luz (para Vercel) |
| `shared/` | Contenido educativo (`content.json`), mascota (`brote.svg`), reglas de Firestore y herramientas |
| `model/` | Modelo original del clasificador de residuos (Teachable Machine, `.tflite`) |

## Qué hace cada pantalla

- **Registro**: inicio de sesión con Google → Brote se presenta → nombre → familia (añadir peques) → quiz de rutina y conciencia → plan personalizado con huella estimada y temas recomendados.
- **¿Quién juega?**: perfiles de la familia; el PIN de adulto evita que los peques entren al perfil del administrador.
- **Inicio (adulto)**: racha, estrellas, herramientas (Escanear, Brote, Consumos) y camino de niveles por tema (Energía, Agua, Aire, Suelo) con Brote junto a la lección actual.
- **Inicio (peque)**: saludo de Brote, misión del día (“¡Lo hice!” → la confirma un adulto en Cuenta) y cuadrícula de temas.
- **Lecciones** (1–2 min): opción múltiple, verdadero/falso, tarjeta deslizable “¿Ahorra o gasta?” y arrastrar residuos a su bote. Brote aparece entre ejercicios para animar. Los errores usan mensajes amables, sin vidas ni castigos. Cada tema tiene 3 lecciones, una **lección hecha a la medida por IA** y un repaso. Al terminar: XP + pesos ahorrados al mes + CO₂ evitado (para peques: hojas y CO₂).
- **Escáner**: cámara + clasificador de residuos, puntos, consejo e ideas de segundo uso; si duda, ofrece las 3 opciones más probables. Android reconoce actualmente Baterias, Vidrio y Plastico; iOS aún usa el paquete anterior de 10 clases. “Más ideas” abre a Brote.
- **Brote (chat)**: Gemini vía Firebase AI Logic con personalidad para adultos o peques, conoce la rutina, la huella y los eventos cercanos. Si no hay IA disponible responde con conocimiento local.
- **Consumos**: huella del mes (estimada o real), comparación con el mes anterior, recibos con nivel Bajo/Medio/Alto (gratis). Premium: Brote lee la foto del recibo.
- **Premium (demo, sin cobro)**: “Tu semana” con medidores en vivo, gráfica con días atípicos, análisis de rutina con IA y consejos con doble resultado ($ y CO₂); cupones con QR y vencimiento.
- **Eventos**: acopios, reforestaciones y talleres (de `content.json` + colección `events` de Firestore), “¡Asistiré!” y “Cómo llegar”.
- **Cuenta**: aprobar misiones de peques, añadir/editar peques, Amigo para peques, PIN, Premium, medidores, cambiar de perfil, cerrar sesión y borrar todos los datos.

Todo funciona también en **modo demo** (“Explorar sin cuenta”), guardado en el teléfono, para presentar aunque falle la red.

## Configuración de Firebase (proyecto `planetgo-7aa88`)

1. **Authentication → Método de acceso → Google**: actívalo.
2. **Android** ✅ ya configurado: la app tiene las huellas SHA-1/SHA-256 de depuración de la Mac de Eddy y `PlanetGoAndroid/app/google-services.json` ya trae el cliente OAuth de Android. Cada integrante que compile desde su propia computadora debe agregar su SHA-1 (`./gradlew signingReport`) en Configuración del proyecto → app Android, y volver a descargar `google-services.json`.
3. **iOS** ✅ ya configurado: app iOS `com.EcoBit.PlanetGo` registrada, `PlanetGoiOS/PlanetGo/GoogleService-Info.plist` incluido y `GOOGLE_REVERSED_CLIENT_ID` puesto en el proyecto. (Ojo: iOS usa `GoogleService-Info.plist`, no `google-services.json`.)
4. **Firestore Database**: créala y publica las reglas de `shared/firestore.rules`.
5. **Firebase AI Logic**: actívalo con la *Gemini Developer API* (plan gratuito). Los modelos se prueban en orden en `BroteAI` (`gemini-3.6-flash`, `gemini-3.5-flash`, `gemini-2.5-flash`); cambia la lista si tu proyecto usa otro.
6. **Simulador web**: agrega una app Web en el mismo proyecto y copia `apiKey` y `appId` en `PlanetGoSensores/firebase-config.js`.

## Simulador de sensores (Vercel)

```bash
cd PlanetGoSensores && npx vercel --prod
```

Es un sitio estático (sin build). En la app: Premium → “Tu semana” muestra el **código de la casa**; escríbelo en el simulador y abre la llave del lavabo, la regadera o los aparatos: la app se actualiza en vivo. “Generar semana de ejemplo” llena la gráfica con 6 días (incluye un martes con más luz).

## Modelo de residuos

- `model/model_unquant.tflite` y `model/labels.txt` son la fuente del clasificador Android de 3 clases; sus copias están en `PlanetGoAndroid/app/src/main/assets/`.
- iOS todavía usa el `WasteClassifier.mlpackage` anterior de 10 clases. Para sincronizarlo con un modelo TFLite nuevo, conviértanlo con `shared/tools/convert_tflite_to_coreml.py` en un entorno compatible con Core ML y reemplacen el paquete de `PlanetGoiOS/PlanetGo/ML/`.

## Contenido

Las lecciones, quiz, misiones, residuos, cupones, eventos y consejos viven en `shared/content.json`, copiado en `PlanetGoAndroid/app/src/main/assets/` y `PlanetGoiOS/PlanetGo/Resources/`. Si lo editan, copien el archivo a ambas apps.
