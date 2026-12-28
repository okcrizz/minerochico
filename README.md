# Minero Chico

Juego web 3D (un solo archivo `index.html`, 100 % offline) publicado en https://okcrizz.github.io/minerochico/
y, en la misma carpeta, el proyecto Android Studio que lo empaqueta como APK.

## Abrir en Android Studio
1. **File ▸ Open** → la carpeta raíz del repo (`minerochico`). No hace falta copiar nada a mano.
2. Espera el *Gradle Sync*. La primera vez descarga Gradle 8.11.1 y el plugin de Android 8.9.1 (usa el *wrapper* del repo).
   Si pide el SDK 36 (Android 16), acepta. JDK de Gradle: 17 o 21 (Settings ▸ Build, Execution, Deployment ▸ Build Tools ▸ Gradle).
3. **Build ▸ Build Bundle(s) / APK(s) ▸ Build APK(s)** → `app/build/outputs/apk/debug/app-debug.apk`.

Al compilar, la tarea `copyGame` toma el `index.html` de la raíz (el mismo de GitHub Pages) y lo mete en la APK.
Para actualizar el juego en la APK basta con actualizar `index.html` y volver a compilar.

## Datos de la app
- Paquete `com.minerochico.okcrizz` · minSdk 26 · targetSdk 36 · horizontal.
- Al abrir pregunta: **Local** (juego dentro de la APK) o **En línea** (GitHub Pages, siempre la última versión).
- Soporta control (Razer Kishi V2 u otros) con puente nativo si el WebView no lo detecta.
- El botón atrás manda la app al fondo.

## Google Play
- Privacidad: https://okcrizz.github.io/minerochico/privacidad.html
- Eliminar cuenta: https://okcrizz.github.io/minerochico/eliminar-cuenta.html
- La función SQL `servidor/eliminar_cuenta.sql` debe estar aplicada en Supabase para que funcione el botón "Eliminar mi cuenta".

## Otros archivos
- `escolta-subterranea-offline.html`: copia del juego para abrir sin internet.
- `prueba-graficos.html`: versión de prueba con cambios aún no publicados.
- `servidor/supabase_setup.sql`: tablas de cuentas y ranking.
