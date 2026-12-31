package app.refyne;

import android.app.Activity;
import android.content.*;
import android.graphics.Bitmap;
import android.graphics.ImageDecoder;
import android.net.Uri;
import android.os.*;
import android.provider.MediaStore;
import android.util.Base64;
import android.webkit.*;
import java.io.ByteArrayOutputStream;
import java.io.OutputStream;

public class MainActivity extends Activity {
    private WebView web;

    @Override protected void onCreate(Bundle b) {
        super.onCreate(b);
        WebView w = new WebView(this);
        web = w;
        w.setFitsSystemWindows(true);
        w.setBackgroundColor(0xFF0F0F12);
        w.getSettings().setJavaScriptEnabled(true);
        w.addJavascriptInterface(this, "Android");
        w.loadUrl("file:///android_asset/index.html");
        setContentView(w);
    }

    @JavascriptInterface public void pick() {
        Intent i = new Intent(Intent.ACTION_GET_CONTENT).setType("image/*").addCategory(Intent.CATEGORY_OPENABLE);
        runOnUiThread(() -> startActivityForResult(i, 1));
    }

    @Override protected void onActivityResult(int req, int res, Intent data) {
        if (req != 1 || res != RESULT_OK || data == null || data.getData() == null) return;
        Uri uri = data.getData();
        new Thread(() -> {
            String js;
            try {
                Bitmap bmp = ImageDecoder.decodeBitmap(ImageDecoder.createSource(getContentResolver(), uri), (d, info, src) -> {
                    d.setAllocator(ImageDecoder.ALLOCATOR_SOFTWARE);
                    int w = info.getSize().getWidth(), h = info.getSize().getHeight();
                    float k = 3840f / Math.max(w, h);
                    if (k < 1) d.setTargetSize(Math.max(1, Math.round(w * k)), Math.max(1, Math.round(h * k)));
                });
                ByteArrayOutputStream out = new ByteArrayOutputStream();
                bmp.compress(Bitmap.CompressFormat.JPEG, 97, out);
                js = "load('data:image/jpeg;base64," + Base64.encodeToString(out.toByteArray(), Base64.NO_WRAP) + "')";
            } catch (Exception | OutOfMemoryError e) {
                js = "load('')";
            }
            String call = js;
            runOnUiThread(() -> web.evaluateJavascript(call, null));
        }).start();
    }

    @JavascriptInterface public boolean save(String base64, String name) {
        try {
            ContentValues v = new ContentValues();
            v.put(MediaStore.Images.Media.DISPLAY_NAME, name);
            v.put(MediaStore.Images.Media.MIME_TYPE, "image/jpeg");
            v.put(MediaStore.Images.Media.RELATIVE_PATH, "Pictures/Refyne");
            Uri u = getContentResolver().insert(MediaStore.Images.Media.EXTERNAL_CONTENT_URI, v);
            try (OutputStream o = getContentResolver().openOutputStream(u)) {
                o.write(Base64.decode(base64, Base64.DEFAULT));
            }
            return true;
        } catch (Exception e) {
            return false;
        }
    }
}
