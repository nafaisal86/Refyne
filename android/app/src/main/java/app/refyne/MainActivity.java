package app.refyne;

import android.app.Activity;
import android.content.*;
import android.net.Uri;
import android.os.*;
import android.provider.MediaStore;
import android.util.Base64;
import android.webkit.*;
import java.io.OutputStream;

public class MainActivity extends Activity {
    private ValueCallback<Uri[]> pick;

    @Override protected void onCreate(Bundle b) {
        super.onCreate(b);
        WebView w = new WebView(this);
        w.setFitsSystemWindows(true);
        w.setBackgroundColor(0xFF0F0F12);
        w.getSettings().setJavaScriptEnabled(true);
        w.addJavascriptInterface(this, "Android");
        w.setWebChromeClient(new WebChromeClient() {
            @Override public boolean onShowFileChooser(WebView v, ValueCallback<Uri[]> cb, FileChooserParams p) {
                if (pick != null) pick.onReceiveValue(null);
                pick = cb;
                startActivityForResult(p.createIntent(), 1);
                return true;
            }
        });
        w.loadUrl("file:///android_asset/index.html");
        setContentView(w);
    }

    @Override protected void onActivityResult(int req, int res, Intent data) {
        if (req == 1 && pick != null) {
            pick.onReceiveValue(WebChromeClient.FileChooserParams.parseResult(res, data));
            pick = null;
        }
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
