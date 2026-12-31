# Sticker Sound Studio 0.4
Editor local experimental para Android 9+ ARM64. Selección de video, recorte temporal, audio original o archivo alternativo, imágenes estáticas y exportación por paquetes a WhatsApp. Cada paquete debe contener 3–30 stickers del mismo tipo. Se conserva el prototipo anterior como aplicación separada. Requiere prueba física de conversión y exportación.
Motor multimedia: FFmpegKit mantenido, variante LGPL, versión 8.1.7. Fuente y condiciones de licencia: https://github.com/ffmpegkit-maintained/ffmpeg . Antes de distribución comercial, revisar las obligaciones LGPL y de las dependencias.


Versión 0.3: portada en verde petróleo y turquesa, navegación fija Inicio/Editor/Paquetes, selector multimedia nativo de Android 13 y respaldo de galería para versiones anteriores. Conserva applicationId y paquetes locales de 0.2. Sin cambios al motor de conversión.

0.4: inicio con dos acciones, paleta azul/turquesa/violeta, recorte cuadrado con gestos y zoom, vista previa del WebP/Opus generado antes de guardar. Conserva selector multimedia y proveedor de WhatsApp. Requiere validación en dispositivo.

## 0.13 – estabilización (base 0.12)
- Conserva el recorte, audio, WebP 512 x 512, límites de exportación, reproductor y diseño de 0.12.
- Si FFmpeg no puede leer el descriptor del selector, reintenta el motor rápido con una copia local antes de usar el compatible.
- Conversión FFmpeg cancelable por sesión, plazo de etapa y plazo general de 75 s. En caso de bloqueo nativo Android, el vigilante devuelve el control de la pantalla, descarta resultados tardíos y evita trabajos paralelos hasta que termine el anterior. Puede requerir forzar cierre si el sistema multimedia no responde a la cancelación.
- Limpia solamente borradores temporales propios con más de una hora; los paquetes guardados permanecen en filesDir.
- Registro de etapas y tiempos con etiqueta StickerRender sin registrar rutas de archivos.
- Prueba con y sin audio, regresión de reproducción y recorte, limpieza y cancelación.
- APK de actualización conserva el applicationId de 0.12; solo puede instalarse sobre ella si el certificado coincide. APK independiente tiene otro applicationId y permite probar sin desinstalar 0.12. No comparte sus paquetes locales.

## 0.14 – compresión adaptativa para clips largos
- En fragmentos desde 5 s, prueba cuatro fotogramas distribuidos por cada calidad antes de codificar toda la animación. Reutiliza las muestras y evita intentos completos cuyo tamaño estimado excede el presupuesto.
- Conserva recorte de hasta 10 s, canvas 512 x 512, 10–15 fps, límite estricto de 490000 bytes y audio Opus. La resolución de detalle y calidad se adaptan a la complejidad del video.
- No reintenta el decodificador si el problema es el límite de tamaño WebP. Los errores de procesamiento conservan la fase exacta.
- Agrega regresión de 10 segundos con y sin audio, con un video sintético VFR de 716 x 552 con audio como primera pista; el video privado del usuario no se sube al repositorio.
- La APK de actualización conserva el applicationId de 0.13 independiente (trial13); la APK de prueba paralela usa trial14 para preservar datos si la firma de depuración no coincide.

## 0.15 – presupuesto exacto por fotograma
- La selección de calidad de 0.14 no era suficiente en el teléfono real: si todos los perfiles fijos excedían 490 KB, podía fallar el resultado incluso después de codificar.
- Para clips de 5–10 segundos, estima tamaños en el codificador real y distribuye el presupuesto restante entre fotogramas, ajustando solamente los que excedan su cuota. Mantiene canvas 512 x 512 y duración exacta de 10 s a 10–15 fps; en escenas complejas puede reducir la resolución interna/compresión.
- Incorpora niveles de emergencia de detalle (64, 48, 32, 24 y 16 px) para escenas de tamaño difícil, priorizando completar la duración dentro del límite real. No amplía el límite ni el plazo de 75 s.
- Prueba sintética adicional con presupuesto de solo 260 KB, más exigente que producción, sin subir el video privado del usuario.
- Actualización conserva trial14; independiente usa trial15 para evitar conflicto de firma y preservar datos anteriores.
