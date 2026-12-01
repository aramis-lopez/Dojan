# PlanetGo · Android

App Android de PlanetGo (Kotlin + Jetpack Compose). Paquete: `com.EcoBit.PlanetGo`.

## Requisitos

- Android Studio con JDK 21+ (Gradle 9.4.1, AGP 9.2.1, compileSdk 36, minSdk 26).
- `app/google-services.json` del proyecto de Firebase `planetgo-7aa88`.

## Estructura

```
app/src/main/
  assets/        content.json (lecciones, quiz, residuos…), modelo TFLite y labels.txt (3 clases)
  java/com/EcoBit/PlanetGo/
    AppViewModel.kt      lógica de la app (perfiles, lecciones, racha, misiones, cupones, premium)
    data/                modelos, Firestore + modo demo, cálculo de huella
    ai/BroteAI.kt        Gemini vía Firebase AI Logic (chat, lección personalizada, recibos, análisis)
    ml/WasteClassifier   clasificador TFLite de residuos
    ui/mascot/Brote.kt   mascota animada (respira, parpadea, saluda, salta, habla)
    ui/screens/          pantallas
```

El escáner Android reconoce actualmente `Baterias`, `Vidrio` y `Plastico`. El modelo y las etiquetas fuente están en `../model/`; al reemplazarlos, sincroniza ambos archivos con `app/src/main/assets/`.

## Firebase

1. Activa Google en Authentication y agrega la SHA-1 de depuración de tu equipo a la app Android.
2. Vuelve a descargar `google-services.json` (debe incluir un cliente OAuth de Android).
3. Publica las reglas de `../shared/firestore.rules` y activa Firebase AI Logic (Gemini Developer API).

Sin estos pasos la app funciona en **modo demo** (“Explorar sin cuenta”).
