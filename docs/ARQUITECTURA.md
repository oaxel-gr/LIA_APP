# Lía · Arquitectura (Fase 1)

Lía complementa el bastón blanco; no lo sustituye. Prototipo en desarrollo.

## Capas
```
UI (Compose)  ──  ViewModels (Hilt)  ──  Dominio puro  ──  Datos / Servicios
 ui/*              ui/AppViewModels.kt     domain/*          data/ vision/ nav/ location/ sharing/ audio/ assistant/
```
- **domain/** (sin Android, con pruebas): `AlertEngine` (qué decir y cuándo), `DirectionClassifier` (izq/centro/der, RF04),
  `DistanceEstimator` (metros aproximados por tamaño), `LabelMapper` (etiqueta del modelo → tipo), `IntentParser` (voz → acción).
- **vision/**: `FrameSource` (cámara del celular con CameraX, o Wi-Fi MJPEG) → `ObjectDetectorWrapper` (MediaPipe) → `VisionEngine`.
- **audio/Speaker**: TextToSpeech es-MX + vibración. Un solo aviso a la vez.
- **nav/**: `NavigationService` (Directions API a pie) + `GuidanceController` (avanza pasos, pre-avisa, llegada).
- **sharing/**: `SharingRepository` (contrato). Hoy `DemoSharingRepository`; después Supabase (ver `backend/`).
- **data/**: DataStore (ajustes) y Room (lugares, alertas, mensajes, contactos, rutas).

## Flujo de detección
cámara → cuadro → detector → `Detection(kind, dirección, distancia)` → `AlertEngine` (2 cuadros seguidos, puntaje ≥ 0.5,
enfriamiento 4 s / 2 s urgentes, 1.2 s entre avisos) → `Speaker` + registro en Room + métricas en Pruebas.

## Navegación de la app
Onboarding (Bienvenida → Permisos → Cámara → Conexión) → Inicio / Mapa / Lía / Visión / Monitoreo, más Perfil, Apariencia,
Dispositivos, Contactos, Privacidad y Alerta. **Lía Familia** vive en la misma app como rol *acompañante*
(Inicio, Mapa, Cámara, Alertas, Vincular).

## Compartir ubicación (consentimiento)
Solo el caminante activa compartir; se puede cortar en cualquier momento. El acompañante necesita un código `LIA-####`.
Permisos por vínculo: ubicación, rutas, SOS y cámara (cámara = versión futura). Reglas RLS en `backend/001_esquema_y_semilla.sql`.

## Modelo propio
COCO no tiene puerta, ventana, banqueta ni escalón. Para RF03: reunir ~500+ fotos por clase, etiquetar, entrenar con
MediaPipe Model Maker y guardar `lia_detector.tflite` en `assets/`. La app lo prefiere sobre el modelo base.

## Fases
1. (esta) Todas las interfaces + cámara del celular + detección + audio + mapa + asistente básico.
2. Modelo propio y calibración de distancia; pruebas controladas.
3. Backend real (Supabase) para vincular y compartir ubicación en vivo; servicio en primer plano.
4. Cámara en vivo para la familia (WebRTC) con permiso explícito.
5. Ray-Ban Meta (Meta Wearables toolkit), GoPro, DJI.

## Riesgos
Falsos avisos (RNF05) → mitigados con confirmación en 2 cuadros y botón "Falso aviso"; latencia (RNF02) → medida en Pruebas;
privacidad → consentimiento, RLS, sin cámara a terceros sin permiso.
