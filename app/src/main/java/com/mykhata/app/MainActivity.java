package com.mykhata.app;

import android.app.Activity;
import android.content.Intent;
import android.net.Uri;
import android.os.Bundle;
import android.webkit.*;
import android.widget.Toast;
import android.content.ContentResolver;
import java.io.OutputStream;
import java.io.InputStream;
import java.nio.charset.StandardCharsets;

public class MainActivity extends Activity {
    private WebView web;
    private ValueCallback<Uri[]> fileCallback;
    private static final int PICK_IMAGE = 101;
    private static final int SAVE_BACKUP = 102;
    private static final int LOAD_BACKUP = 103;

    @Override public void onCreate(Bundle b) {
        super.onCreate(b);
        web = new WebView(this);
        web.getSettings().setJavaScriptEnabled(true);
        web.getSettings().setDomStorageEnabled(true);
        web.getSettings().setAllowFileAccess(true);
        web.setWebChromeClient(new WebChromeClient() {
            @Override public boolean onShowFileChooser(WebView v, ValueCallback<Uri[]> cb, FileChooserParams p) {
                if (fileCallback != null) fileCallback.onReceiveValue(null);
                fileCallback = cb;
                Intent i = new Intent(Intent.ACTION_GET_CONTENT);
                i.setType("image/*");
                i.addCategory(Intent.CATEGORY_OPENABLE);
                startActivityForResult(Intent.createChooser(i, "কাস্টমারের ছবি নির্বাচন করুন"), PICK_IMAGE);
                return true;
            }
        });
        web.addJavascriptInterface(new Bridge(), "Android");
        web.loadUrl("file:///android_asset/index.html");
        setContentView(web);
    }

    private class Bridge {
        @JavascriptInterface public void shareWhatsApp(String text) {
            runOnUiThread(() -> {
                try {
                    Intent i = new Intent(Intent.ACTION_SEND);
                    i.setType("text/plain");
                    i.setPackage("com.whatsapp");
                    i.putExtra(Intent.EXTRA_TEXT, text);
                    startActivity(i);
                } catch (Exception e) {
                    Intent i = new Intent(Intent.ACTION_SEND);
                    i.setType("text/plain");
                    i.putExtra(Intent.EXTRA_TEXT, text);
                    startActivity(Intent.createChooser(i, "হিসাব শেয়ার করুন"));
                }
            });
        }
        @JavascriptInterface public void saveBackup(String data) {
            runOnUiThread(() -> {
                Intent i = new Intent(Intent.ACTION_CREATE_DOCUMENT);
                i.addCategory(Intent.CATEGORY_OPENABLE);
                i.setType("application/json");
                i.putExtra(Intent.EXTRA_TITLE, "MyKhata-Backup.json");
                pendingBackup = data;
                startActivityForResult(i, SAVE_BACKUP);
            });
        }
        @JavascriptInterface public void loadBackup() {
            runOnUiThread(() -> {
                Intent i = new Intent(Intent.ACTION_OPEN_DOCUMENT);
                i.addCategory(Intent.CATEGORY_OPENABLE);
                i.setType("application/json");
                startActivityForResult(i, LOAD_BACKUP);
            });
        }
    }
    private String pendingBackup = "";
    @Override protected void onActivityResult(int requestCode, int resultCode, Intent data) {
        super.onActivityResult(requestCode, resultCode, data);
        if (requestCode == PICK_IMAGE && fileCallback != null) {
            Uri[] result = (resultCode == RESULT_OK && data != null && data.getData() != null) ? new Uri[]{data.getData()} : null;
            fileCallback.onReceiveValue(result); fileCallback = null;
        } else if (requestCode == SAVE_BACKUP && resultCode == RESULT_OK && data != null) {
            try (OutputStream out = getContentResolver().openOutputStream(data.getData())) {
                out.write(pendingBackup.getBytes(StandardCharsets.UTF_8));
                Toast.makeText(this, "Backup ফাইল সেভ হয়েছে", Toast.LENGTH_LONG).show();
            } catch (Exception e) { Toast.makeText(this, "Backup সেভ হয়নি", Toast.LENGTH_LONG).show(); }
        } else if (requestCode == LOAD_BACKUP && resultCode == RESULT_OK && data != null) {
            try (InputStream in = getContentResolver().openInputStream(data.getData())) {
                byte[] bytes = new byte[in.available()];
                int n = in.read(bytes);
                String json = new String(bytes, 0, Math.max(0,n), StandardCharsets.UTF_8);
                web.evaluateJavascript("restoreBackup(" + org.json.JSONObject.quote(json) + ")", null);
                Toast.makeText(this, "Backup Restore হয়েছে", Toast.LENGTH_LONG).show();
            } catch (Exception e) { Toast.makeText(this, "Backup পড়া যায়নি", Toast.LENGTH_LONG).show(); }
        }
    }
    @Override public void onBackPressed() {
        if (web != null && web.canGoBack()) web.goBack(); else super.onBackPressed();
    }
}
