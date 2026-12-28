# Escolta Subterránea · proyecto Android Studio (v59 · prueba de control)

WebView a pantalla completa con el juego v59 (gráficos, control, cuentas y ranking).

## Qué trae
- Al abrir pregunta: **Local** (assets/index.html, sin Internet) o **En línea** (https://okcrizz.github.io/minerochico/). Recuerda la última.
- Permiso INTERNET (cuentas, guardado en la nube y ranking con Supabase).
- WebView con JavaScript, almacenamiento local (DOM storage) y Gamepad API.
- **Puente nativo del control**: cada botón/eje del control (KeyEvent/MotionEvent) se copia a un gamepad virtual dentro del juego.
  Si el WebView no expone el control por la Gamepad API, el juego usa el virtual. Al tocar el primer botón aparece un aviso:
  "Modo: Gamepad API del WebView" o "Modo: puente nativo".
- Los botones B / Select del control no cierran la app.
- targetSdk/compileSdk 36, minSdk 26, horizontal, pantalla siempre encendida.

## Abrir y compilar
1. Android Studio (Meerkat o más nuevo) → File ▸ Open → carpeta `EscoltaSubterranea` → espera el Gradle Sync.
2. Si pide el SDK 36 o el JDK 17/21, acepta instalarlo.
3. Conecta el celular por USB (Depuración USB activa) y presiona ▶ Run, o Build ▸ Build APK(s).

## Actualizar el juego
Reemplaza `app/src/main/assets/index.html` por el HTML nuevo y vuelve a compilar (o usa la opción "En línea").
