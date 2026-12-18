# Lía — Android (Kotlin + Compose)
Camina con Lía. Prototipo en desarrollo. Complementa tu bastón, no lo sustituye.

## Configuración
1. Configura `MAPS_API_KEY` en el panel de **Secrets** de AI Studio (o en `.env` tomando como base `.env.example`, con Maps SDK y Directions API habilitadas) para habilitar el mapa interactivo y el cálculo de rutas a pie.
2. Descarga el modelo de detección (ver `app/src/main/assets/LEEME_MODELOS.md`) y colócalo en `app/src/main/assets/` para activar la detección de obstáculos con MediaPipe.
3. Base de datos en la nube (opcional): `backend/001_esquema_y_semilla.sql`.

## Arquitectura y pruebas
Ver `docs/ARQUITECTURA.md`.
Pruebas unitarias: `./gradlew testDebugUnitTest`.
