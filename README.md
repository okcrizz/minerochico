# Escolta Subterránea · proyecto Android Studio (v16)

Cáscara mínima de Android: un `WebView` a pantalla completa que carga `app/src/main/assets/index.html`
(el juego completo, **100 % offline**: three.js y tipografías van dentro del HTML; la app no pide permiso de Internet).

## Generar el APK
1. Android Studio (Koala o más nuevo) → **File ▸ Open** → carpeta `EscoltaSubterranea`.
2. Espera el *Gradle Sync* (la primera vez descarga Gradle 8.7 y el plugin de Android 8.5.2; necesita Internet solo en ese momento).
   Si Android Studio pide instalar el SDK 34 (Android 14), acepta.
3. **Build ▸ Build Bundle(s) / APK(s) ▸ Build APK(s)** → el APK queda en
   `app/build/outputs/apk/debug/app-debug.apk`. Cópialo al celular e instálalo (activa "instalar apps desconocidas").
4. Para un APK firmado: **Build ▸ Generate Signed Bundle / APK ▸ APK**.

## Datos de la app
- Nombre: Escolta Subterránea · paquete `cl.cristian.escoltasubterranea` · versión 16.0 (código 16)
- minSdk 26 (Android 8.0) · targetSdk 34 · gira en vertical y horizontal · mantiene la pantalla encendida
- El botón "atrás" manda la app al fondo (no la cierra por accidente).

## Actualizar el juego más adelante
Reemplaza `app/src/main/assets/index.html` por el HTML nuevo (debe ser autocontenido) y vuelve a compilar.
Si falla el Sync: **File ▸ Invalidate Caches ▸ Invalidate and Restart**, o revisa que el JDK de Gradle sea 17 o 21 (Settings ▸ Build Tools ▸ Gradle).
