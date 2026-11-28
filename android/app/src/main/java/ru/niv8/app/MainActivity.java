package ru.niv8.app;

import android.app.Activity;
import android.app.AlertDialog;
import android.content.ActivityNotFoundException;
import android.content.ContentValues;
import android.content.Context;
import android.content.Intent;
import android.net.Uri;
import android.os.Build;
import android.os.Bundle;
import android.os.Environment;
import android.print.PrintAttributes;
import android.print.PrintDocumentAdapter;
import android.print.PrintManager;
import android.provider.MediaStore;
import android.util.Base64;
import android.webkit.JavascriptInterface;
import android.webkit.ValueCallback;
import android.webkit.WebChromeClient;
import android.webkit.WebResourceRequest;
import android.webkit.WebSettings;
import android.webkit.WebView;
import android.webkit.WebViewClient;
import android.widget.Toast;

import java.io.File;
import java.io.FileOutputStream;
import java.io.OutputStream;

/**
 * NIV8 (Нивейт) — программа для расчёта асфальтовых работ.
 * Работает без интернета: вся программа лежит внутри приложения (assets/index.html),
 * объекты хранятся в памяти телефона.
 * Создано: Claude & Denis.
 */
public class MainActivity extends Activity {
    private static final int REQ_FILE = 1001;
    private WebView web;
    private ValueCallback<Uri[]> fileCb;
    private long backAt = 0;

    @Override
    protected void onCreate(Bundle state) {
        super.onCreate(state);
        web = new WebView(this);
        setContentView(web);

        WebSettings s = web.getSettings();
        s.setJavaScriptEnabled(true);
        s.setDomStorageEnabled(true);
        s.setDatabaseEnabled(true);
        s.setAllowFileAccess(true);
        s.setAllowContentAccess(true);
        s.setUseWideViewPort(true);
        s.setLoadWithOverviewMode(true);
        s.setSupportZoom(false);
        s.setBuiltInZoomControls(false);
        s.setDisplayZoomControls(false);
        s.setTextZoom(100);                       // крупный шрифт в системе не ломает раскладку
        s.setCacheMode(WebSettings.LOAD_NO_CACHE);

        web.setWebViewClient(new WebViewClient() {
            @Override
            public boolean shouldOverrideUrlLoading(WebView view, WebResourceRequest req) {
                Uri u = req.getUrl();
                if ("file".equals(u.getScheme())) return false;
                try { startActivity(new Intent(Intent.ACTION_VIEW, u)); } catch (Exception e) { /* нет приложения */ }
                return true;
            }
        });

        web.setWebChromeClient(new WebChromeClient() {
            // alert / confirm / prompt показываются стандартными окнами
            @Override
            public boolean onShowFileChooser(WebView view, ValueCallback<Uri[]> cb, FileChooserParams params) {
                if (fileCb != null) fileCb.onReceiveValue(null);
                fileCb = cb;
                String[] acc = params.getAcceptTypes();
                String a0 = (acc != null && acc.length > 0 && acc[0] != null) ? acc[0] : "";
                boolean image = a0.startsWith("image");
                boolean pdf = a0.contains("pdf");
                Intent i = new Intent(Intent.ACTION_GET_CONTENT);
                i.addCategory(Intent.CATEGORY_OPENABLE);
                i.setType(image ? "image/*" : pdf ? "application/pdf" : "*/*");   // .niv8 не имеет MIME-типа — показываем все файлы
                try {
                    startActivityForResult(Intent.createChooser(i, image ? "Фото" : pdf ? "PDF проекта" : "Файл объекта"), REQ_FILE);
                } catch (ActivityNotFoundException e) {
                    fileCb = null;
                    return false;
                }
                return true;
            }
        });

        web.addJavascriptInterface(new Bridge(), "NIV8Android");
        web.loadUrl("file:///android_asset/index.html");
    }

    @Override
    protected void onActivityResult(int req, int res, Intent data) {
        if (req == REQ_FILE) {
            if (fileCb != null) {
                fileCb.onReceiveValue(WebChromeClient.FileChooserParams.parseResult(res, data));
                fileCb = null;
            }
            return;
        }
        super.onActivityResult(req, res, data);
    }

    @Override
    public void onBackPressed() {
        web.evaluateJavascript("(window.niv8Back&&window.niv8Back())?'1':'0'", v -> {
            if (v != null && v.contains("1")) return;          // закрыли окно или отменили рисование
            long now = System.currentTimeMillis();
            if (now - backAt < 2000) { finish(); return; }
            backAt = now;
            Toast.makeText(MainActivity.this, "Нажмите «Назад» ещё раз, чтобы выйти", Toast.LENGTH_SHORT).show();
        });
    }

    @Override
    protected void onPause() {
        if (web != null) web.evaluateJavascript("window.niv8Pause&&window.niv8Pause()", null);
        super.onPause();
    }

    private void toast(final String t) {
        runOnUiThread(() -> Toast.makeText(MainActivity.this, t, Toast.LENGTH_LONG).show());
    }

    private void offerOpen(final Uri uri, final String mime, final String where) {
        runOnUiThread(() -> new AlertDialog.Builder(MainActivity.this)
                .setTitle("Файл сохранён")
                .setMessage(where)
                .setPositiveButton("Открыть", (d, w) -> {
                    Intent i = new Intent(Intent.ACTION_VIEW);
                    i.setDataAndType(uri, mime);
                    i.addFlags(Intent.FLAG_GRANT_READ_URI_PERMISSION);
                    try { startActivity(i); } catch (Exception e) { toast("Нет приложения, чтобы открыть этот файл"); }
                })
                .setNeutralButton("Отправить", (d, w) -> {
                    Intent i = new Intent(Intent.ACTION_SEND);
                    i.setType(mime);
                    i.putExtra(Intent.EXTRA_STREAM, uri);
                    i.addFlags(Intent.FLAG_GRANT_READ_URI_PERMISSION);
                    try { startActivity(Intent.createChooser(i, "Отправить файл")); } catch (Exception e) { toast("Не удалось отправить"); }
                })
                .setNegativeButton("OK", null)
                .show());
    }

    /** Мост для страницы: сохранение файлов (Excel, PNG, .niv8) и печать / PDF. */
    class Bridge {
        @JavascriptInterface
        public String saveFile(String name, String mime, String b64) {
            try {
                byte[] data = Base64.decode(b64, Base64.DEFAULT);
                String safe = name.replaceAll("[\\\\/:*?\"<>|]", "_");
                if (mime == null || mime.isEmpty()) mime = "application/octet-stream";
                if (Build.VERSION.SDK_INT >= 29) {
                    ContentValues cv = new ContentValues();
                    cv.put(MediaStore.MediaColumns.DISPLAY_NAME, safe);
                    cv.put(MediaStore.MediaColumns.MIME_TYPE, mime);
                    cv.put(MediaStore.MediaColumns.RELATIVE_PATH, Environment.DIRECTORY_DOWNLOADS + "/NIV8");
                    Uri uri = getContentResolver().insert(MediaStore.Downloads.EXTERNAL_CONTENT_URI, cv);
                    if (uri == null) throw new Exception("нет доступа к папке «Загрузки»");
                    OutputStream os = getContentResolver().openOutputStream(uri);
                    if (os == null) throw new Exception("нет доступа к файлу");
                    os.write(data);
                    os.close();
                    String where = "Загрузки/NIV8/" + safe;
                    offerOpen(uri, mime, where);
                    return where;
                } else {
                    File dir = new File(getExternalFilesDir(null), "NIV8");
                    if (!dir.exists() && !dir.mkdirs()) throw new Exception("не удалось создать папку");
                    File f = new File(dir, safe);
                    FileOutputStream fo = new FileOutputStream(f);
                    fo.write(data);
                    fo.close();
                    toast("Сохранено: " + f.getAbsolutePath());
                    return f.getAbsolutePath();
                }
            } catch (Exception e) {
                toast("Не удалось сохранить: " + e.getMessage());
                return "";
            }
        }

        @JavascriptInterface
        public void print(final String title) {
            runOnUiThread(() -> {
                PrintManager pm = (PrintManager) getSystemService(Context.PRINT_SERVICE);
                if (pm == null) { toast("Печать недоступна"); return; }
                String t = (title == null || title.isEmpty()) ? "NIV8" : title;
                PrintDocumentAdapter ad = web.createPrintDocumentAdapter(t);
                pm.print(t, ad, new PrintAttributes.Builder().setMediaSize(PrintAttributes.MediaSize.ISO_A4).build());
            });
        }

        @JavascriptInterface
        public String version() { return BuildConfig.VERSION_NAME; }
    }
}
