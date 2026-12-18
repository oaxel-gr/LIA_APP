# Modelos de detección (no incluidos: pesan varios MB y requieren descarga)

1. Descarga `efficientdet_lite0.tflite` (EfficientDet-Lite0 con metadatos, de MediaPipe Model Zoo / Kaggle) y cópialo aquí:
   `app/src/main/assets/efficientdet_lite0.tflite`
   Detecta personas, muebles, vehículos, animales y señales (etiquetas COCO).

2. Para puertas, ventanas, banquetas y escalones (RF03) COCO NO sirve. Hay que entrenar un modelo propio
   (MediaPipe Model Maker o TFLite Model Maker) con un conjunto de imágenes etiquetadas con las clases:
   `door`, `window`, `curb`, `stairs`, `pole`. Guárdalo como `lia_detector.tflite`; la app lo prefiere sobre el modelo base.
   Ver docs/ARQUITECTURA.md, sección "Modelo propio".
