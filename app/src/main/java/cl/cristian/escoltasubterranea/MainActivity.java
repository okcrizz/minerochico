package cl.cristian.escoltasubterranea;

import android.annotation.SuppressLint;
import android.app.Activity;
import android.app.AlertDialog;
import android.content.Intent;
import android.content.SharedPreferences;
import android.net.Uri;
import android.graphics.Color;
import android.os.Bundle;
import android.os.Handler;
import android.os.Looper;
import android.view.InputDevice;
import android.view.KeyEvent;
import android.view.MotionEvent;
import android.view.View;
import android.view.WindowManager;
import android.webkit.WebChromeClient;
import android.webkit.WebResourceRequest;
import android.webkit.WebResourceResponse;
import android.webkit.WebSettings;
import android.webkit.WebView;
import android.webkit.WebViewClient;
import android.widget.Toast;

import java.io.InputStream;
import java.util.Locale;

/**
 * Escolta Subterránea · cáscara WebView (v59 + prueba de control).
 *
 *  - Carga el juego local desde assets (offline) o la versión en línea de GitHub Pages (se elige al abrir).
 *  - El juego local se sirve en https://appassets.androidplatform.net/ (origen https real: localStorage estable
 *    y llamadas a Supabase sin problemas de CORS).
 *  - Control: el WebView recibe los eventos normales (Gamepad API de Chromium). Además, cada KeyEvent/MotionEvent
 *    del control se copia a un "gamepad virtual" estándar dentro de la página (window.__np). Si el WebView no
 *    expone el control por la Gamepad API, el juego usa ese gamepad virtual: "puente nativo".
 */
public class MainActivity extends Activity {

    private static final String LOCAL_URL = "https://appassets.androidplatform.net/index.html";
    private static final String WEB_URL = "https://okcrizz.github.io/minerochico/";
    private static final String ASSET_HOST = "appassets.androidplatform.net";

    private WebView web;
    private final Handler ui = new Handler(Looper.getMainLooper());

    /* estado del gamepad virtual, orden "standard" del W3C */
    private final float[] btn = new float[17];
    private final float[] ax = new float[4];
    private String padName = "";
    private boolean padSeen = false, pushQueued = false;

    /** Polyfill: si la Gamepad API del WebView no muestra ningún control, navigator.getGamepads() devuelve el virtual. */
    /**
     * Polyfill: navigator.getGamepads() devuelve el control real si el WebView lo expone y lo actualiza.
     * Si el control real no aparece, o aparece "congelado" (el puente nativo ve botones apretados y el real no,
     * durante más de 0,6 s), pasa al gamepad virtual del puente nativo y se queda en ese modo.
     */
    private static final String POLY =
        "(function(){if(window.__np)return;var st={b:[],a:[0,0,0,0],t:0,on:false,id:'Control',force:false,m0:0};for(var i=0;i<17;i++)st.b.push(0);" +
        "var o=navigator.getGamepads?navigator.getGamepads.bind(navigator):function(){return[]};window.__npOrig=o;" +
        "function mk(){return{id:st.id+' (puente nativo)',index:0,connected:true,mapping:'standard',timestamp:st.t,axes:st.a.slice()," +
        "buttons:st.b.map(function(v){return{pressed:v>0.5,touched:v>0.05,value:v}}),vibrationActuator:null}}" +
        "function real(){var r=[];try{r=o()||[]}catch(e){}for(var i=0;i<r.length;i++)if(r[i]&&r[i].connected)return r[i];return null}" +
        "window.__npReal=function(){return !st.force&&!!real()};window.__npMode=function(){return st.force?'puente':(real()?'api':'puente')};" +
        "function act(bs,as){for(var i=0;i<bs.length;i++){var v=bs[i];if(typeof v==='object')v=v.pressed?1:v.value;if(v>0.5)return true}for(i=0;i<as.length;i++)if(Math.abs(as[i])>0.6)return true;return false}" +
        "navigator.getGamepads=function(){var r=[];try{r=o()||[]}catch(e){}if(!st.on)return r;if(st.force)return[mk(),null,null,null];" +
        "var g=real();if(!g)return[mk(),null,null,null];" +
        "if(act(st.b,st.a)&&!act(g.buttons,g.axes)){var t=performance.now();if(!st.m0)st.m0=t;else if(t-st.m0>600){st.force=true;" +
        "try{window.EscoltaApp&&EscoltaApp.aviso('El WebView no entrega los botones: cambio a puente nativo')}catch(e){}return[mk(),null,null,null]}}else st.m0=0;return r};" +
        "window.__np=function(b,a,id){st.b=b;st.a=a;st.t=performance.now();if(id)st.id=id;" +
        "if(!st.on){st.on=true;if(!real()){try{var e=new Event('gamepadconnected');e.gamepad=mk();window.dispatchEvent(e)}catch(x){}}}}})();";

    /** Avisos desde la página (toast nativo). */
    public class Bridge {
        @android.webkit.JavascriptInterface
        public void aviso(final String msg) {
            ui.post(() -> Toast.makeText(MainActivity.this, "Control: " + padName + "\n" + msg, Toast.LENGTH_LONG).show());
        }
    }

    @Override
    @SuppressLint("SetJavaScriptEnabled") // el juego es JavaScript y solo carga su propio HTML
    protected void onCreate(Bundle savedInstanceState) {
        super.onCreate(savedInstanceState);
        getWindow().addFlags(WindowManager.LayoutParams.FLAG_KEEP_SCREEN_ON);

        web = new WebView(this);
        web.setBackgroundColor(Color.parseColor("#0d0c0a"));
        web.setOverScrollMode(View.OVER_SCROLL_NEVER);
        web.setVerticalScrollBarEnabled(false);
        web.setHorizontalScrollBarEnabled(false);
        web.setLongClickable(false);
        web.setOnLongClickListener(v -> true);
        web.setFocusable(true);
        web.setFocusableInTouchMode(true);

        WebSettings s = web.getSettings();
        s.setJavaScriptEnabled(true);
        s.setDomStorageEnabled(true);                    // localStorage: partidas, avance, botones, sesión
        s.setDatabaseEnabled(true);
        s.setMediaPlaybackRequiresUserGesture(false);    // audio del motor / radio
        s.setAllowFileAccess(false);
        s.setAllowContentAccess(false);
        s.setBuiltInZoomControls(false);
        s.setSupportZoom(false);
        s.setCacheMode(WebSettings.LOAD_DEFAULT);
        s.setMixedContentMode(WebSettings.MIXED_CONTENT_NEVER_ALLOW);

        web.addJavascriptInterface(new Bridge(), "EscoltaApp");
        web.setWebChromeClient(new WebChromeClient());
        web.setWebViewClient(new WebViewClient() {
            @Override
            public boolean shouldOverrideUrlLoading(WebView view, WebResourceRequest req) {
                // Privacidad, eliminar cuenta y otros enlaces se abren en el navegador, sin sacar al jugador del juego.
                Uri u = req.getUrl();
                String path = u.getPath() == null ? "" : u.getPath();
                boolean juego = ASSET_HOST.equals(u.getHost())
                        || ("okcrizz.github.io".equals(u.getHost()) && !path.endsWith("privacidad.html") && !path.endsWith("eliminar-cuenta.html"));
                if (juego || !req.isForMainFrame()) return false;
                try { startActivity(new Intent(Intent.ACTION_VIEW, u)); } catch (Exception e) { /* sin navegador */ }
                return true;
            }

            @Override
            public WebResourceResponse shouldInterceptRequest(WebView view, WebResourceRequest req) {
                if (!ASSET_HOST.equals(req.getUrl().getHost())) return null;
                String path = req.getUrl().getPath();
                if (path == null || path.equals("/") || path.isEmpty()) path = "/index.html";
                try {
                    InputStream in = getAssets().open(path.substring(1));
                    String mime = path.endsWith(".html") ? "text/html" : path.endsWith(".js") ? "application/javascript"
                            : path.endsWith(".png") ? "image/png" : path.endsWith(".json") ? "application/json" : "application/octet-stream";
                    return new WebResourceResponse(mime, "UTF-8", in);
                } catch (Exception e) {
                    return new WebResourceResponse("text/plain", "UTF-8", 404, "Not Found", null, null);
                }
            }

            @Override
            public void onPageFinished(WebView view, String url) {
                view.evaluateJavascript(POLY, null);
                view.requestFocus();
            }
        });
        setContentView(web);
        hideSystemBars();
        chooseSource();
    }

    /** Al abrir: elegir juego local (offline) o en línea. Se recuerda la última elección. */
    private void chooseSource() {
        final SharedPreferences p = getSharedPreferences("es", MODE_PRIVATE);
        boolean lastWeb = p.getBoolean("web", false);
        new AlertDialog.Builder(this)
                .setTitle("Minero Chico")
                .setMessage("¿Qué versión quieres abrir?\n\nLocal: la que viene dentro del APK (funciona sin Internet).\nEn línea: la última publicada en GitHub Pages.\n\nÚltima usada: " + (lastWeb ? "en línea" : "local"))
                .setCancelable(false)
                .setPositiveButton("Local", (d, w) -> { p.edit().putBoolean("web", false).apply(); load(LOCAL_URL); })
                .setNegativeButton("En línea", (d, w) -> { p.edit().putBoolean("web", true).apply(); load(WEB_URL); })
                .show();
    }

    private void load(String url) {
        web.loadUrl(url);
        web.requestFocus();
        hideSystemBars();
    }

    /* ---------------- control: puente nativo ---------------- */

    private static boolean isPad(int src) {
        return (src & InputDevice.SOURCE_GAMEPAD) == InputDevice.SOURCE_GAMEPAD
                || (src & InputDevice.SOURCE_JOYSTICK) == InputDevice.SOURCE_JOYSTICK
                || (src & InputDevice.SOURCE_DPAD) == InputDevice.SOURCE_DPAD;
    }

    private static int stdIndex(int code) {
        switch (code) {
            case KeyEvent.KEYCODE_BUTTON_A: return 0;
            case KeyEvent.KEYCODE_BUTTON_B: return 1;
            case KeyEvent.KEYCODE_BUTTON_X: return 2;
            case KeyEvent.KEYCODE_BUTTON_Y: return 3;
            case KeyEvent.KEYCODE_BUTTON_L1: return 4;
            case KeyEvent.KEYCODE_BUTTON_R1: return 5;
            case KeyEvent.KEYCODE_BUTTON_L2: return 6;
            case KeyEvent.KEYCODE_BUTTON_R2: return 7;
            case KeyEvent.KEYCODE_BUTTON_SELECT:
            case KeyEvent.KEYCODE_BACK: return 8;
            case KeyEvent.KEYCODE_BUTTON_START:
            case KeyEvent.KEYCODE_MENU: return 9;
            case KeyEvent.KEYCODE_BUTTON_THUMBL: return 10;
            case KeyEvent.KEYCODE_BUTTON_THUMBR: return 11;
            case KeyEvent.KEYCODE_DPAD_UP: return 12;
            case KeyEvent.KEYCODE_DPAD_DOWN: return 13;
            case KeyEvent.KEYCODE_DPAD_LEFT: return 14;
            case KeyEvent.KEYCODE_DPAD_RIGHT: return 15;
            case KeyEvent.KEYCODE_BUTTON_MODE: return 16;
            default: return -1;
        }
    }

    @Override
    public boolean dispatchKeyEvent(KeyEvent e) {
        if (web != null && isPad(e.getSource()) && e.getDevice() != null && !e.getDevice().isVirtual()) {
            int i = stdIndex(e.getKeyCode());
            if (i >= 0) {
                if (e.getAction() == KeyEvent.ACTION_DOWN) btn[i] = 1f;
                else if (e.getAction() == KeyEvent.ACTION_UP) btn[i] = 0f;
                seen(e.getDevice());
                push();
                web.dispatchKeyEvent(e);   // el WebView también lo recibe (Gamepad API de Chromium)
                return true;               // nunca cae al "atrás" del sistema (B o Select no cierran el juego)
            }
        }
        return super.dispatchKeyEvent(e);
    }

    @Override
    public boolean dispatchGenericMotionEvent(MotionEvent e) {
        if (web != null && e.getAction() == MotionEvent.ACTION_MOVE
                && ((e.getSource() & InputDevice.SOURCE_JOYSTICK) == InputDevice.SOURCE_JOYSTICK
                    || (e.getSource() & InputDevice.SOURCE_GAMEPAD) == InputDevice.SOURCE_GAMEPAD)) {
            InputDevice d = e.getDevice();
            ax[0] = axis(e, d, MotionEvent.AXIS_X);
            ax[1] = axis(e, d, MotionEvent.AXIS_Y);
            ax[2] = axis(e, d, MotionEvent.AXIS_Z);
            ax[3] = axis(e, d, MotionEvent.AXIS_RZ);
            float lt = Math.max(axis(e, d, MotionEvent.AXIS_LTRIGGER), axis(e, d, MotionEvent.AXIS_BRAKE));
            float rt = Math.max(axis(e, d, MotionEvent.AXIS_RTRIGGER), axis(e, d, MotionEvent.AXIS_GAS));
            if (lt > 0.02f || btn[6] < 1f) btn[6] = lt;
            if (rt > 0.02f || btn[7] < 1f) btn[7] = rt;
            float hx = e.getAxisValue(MotionEvent.AXIS_HAT_X), hy = e.getAxisValue(MotionEvent.AXIS_HAT_Y);
            if (hx != 0 || hy != 0 || hatActive) {
                btn[14] = hx < -0.5f ? 1f : 0f; btn[15] = hx > 0.5f ? 1f : 0f;
                btn[12] = hy < -0.5f ? 1f : 0f; btn[13] = hy > 0.5f ? 1f : 0f;
                hatActive = hx != 0 || hy != 0;
            }
            seen(d);
            push();
            web.dispatchGenericMotionEvent(e);
            return true;
        }
        return super.dispatchGenericMotionEvent(e);
    }

    private boolean hatActive = false;

    private static float axis(MotionEvent e, InputDevice d, int a) {
        float v = e.getAxisValue(a);
        if (d != null) {
            InputDevice.MotionRange r = d.getMotionRange(a, e.getSource());
            if (r != null && Math.abs(v) <= r.getFlat()) v = 0f;
        }
        return v;
    }

    private void seen(InputDevice d) {
        if (padSeen || d == null) return;
        padSeen = true;
        padName = d.getName() == null ? "Control" : d.getName().replace("'", " ").replace("\\", " ");
        ui.postDelayed(() -> {
            if (web == null) return;
            web.evaluateJavascript("window.__npMode?__npMode():'puente'", v -> {
                String modo = v != null && v.contains("api") ? "Gamepad API del WebView (si no responde, cambia solo a puente nativo)" : "puente nativo";
                Toast.makeText(this, "Control: " + padName + "\nModo: " + modo, Toast.LENGTH_LONG).show();
            });
        }, 1200);
    }

    /** Envía el estado a la página como máximo una vez por cuadro (~60 por segundo). */
    private void push() {
        if (pushQueued || web == null) return;
        pushQueued = true;
        ui.postDelayed(() -> {
            pushQueued = false;
            if (web == null) return;
            StringBuilder b = new StringBuilder("window.__np&&window.__np([");
            for (int i = 0; i < btn.length; i++) { if (i > 0) b.append(','); b.append(String.format(Locale.US, "%.3f", btn[i])); }
            b.append("],[");
            for (int i = 0; i < ax.length; i++) { if (i > 0) b.append(','); b.append(String.format(Locale.US, "%.3f", ax[i])); }
            b.append("],'").append(padName).append("')");
            web.evaluateJavascript(b.toString(), null);
        }, 16);
    }

    /* ---------------- pantalla completa / ciclo de vida ---------------- */

    @SuppressWarnings("deprecation") // funciona en todas las versiones desde Android 8
    private void hideSystemBars() {
        getWindow().getDecorView().setSystemUiVisibility(
                View.SYSTEM_UI_FLAG_LAYOUT_STABLE
                        | View.SYSTEM_UI_FLAG_LAYOUT_HIDE_NAVIGATION
                        | View.SYSTEM_UI_FLAG_LAYOUT_FULLSCREEN
                        | View.SYSTEM_UI_FLAG_HIDE_NAVIGATION
                        | View.SYSTEM_UI_FLAG_FULLSCREEN
                        | View.SYSTEM_UI_FLAG_IMMERSIVE_STICKY);
    }

    @Override
    public void onWindowFocusChanged(boolean hasFocus) {
        super.onWindowFocusChanged(hasFocus);
        if (hasFocus) hideSystemBars();
    }

    @Override
    protected void onPause() {
        super.onPause();
        if (web != null) web.onPause();
    }

    @Override
    protected void onResume() {
        super.onResume();
        if (web != null) web.onResume();
    }

    @SuppressWarnings("deprecation")
    @Override
    public void onBackPressed() {
        // El botón atrás del teléfono no cierra el juego por accidente: lo manda al fondo.
        moveTaskToBack(true);
    }

    @Override
    protected void onDestroy() {
        if (web != null) { web.destroy(); web = null; }
        super.onDestroy();
    }
}
