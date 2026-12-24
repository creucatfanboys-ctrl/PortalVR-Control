package com.portalvr;

import android.Manifest;
import android.app.Activity;
import android.content.pm.PackageManager;
import android.os.Bundle;
import android.view.View;
import android.webkit.PermissionRequest;
import android.webkit.WebChromeClient;
import android.webkit.WebSettings;
import android.webkit.WebView;
import android.widget.Button;
import android.widget.EditText;
import android.widget.LinearLayout;
import android.widget.TextView;
import android.graphics.Color;
import android.view.WindowManager;

import org.json.JSONObject;

public class MainActivity extends Activity {
    private EditText hostInput;
    private TextView status;
    private WebView web;
    private PortalVrClient client;
    private static final int CAMERA_REQUEST = 8001;

    @Override public void onCreate(Bundle state) {
        super.onCreate(state);
        getWindow().addFlags(WindowManager.LayoutParams.FLAG_KEEP_SCREEN_ON);
        getWindow().getDecorView().setSystemUiVisibility(
            View.SYSTEM_UI_FLAG_FULLSCREEN | View.SYSTEM_UI_FLAG_HIDE_NAVIGATION |
            View.SYSTEM_UI_FLAG_IMMERSIVE_STICKY);

        LinearLayout root = new LinearLayout(this);
        root.setOrientation(LinearLayout.VERTICAL);
        root.setPadding(10, 8, 10, 4);
        root.setBackgroundColor(Color.rgb(8, 12, 22));

        LinearLayout bar = new LinearLayout(this);
        bar.setOrientation(LinearLayout.HORIZONTAL);
        hostInput = new EditText(this);
        hostInput.setSingleLine(true);
        hostInput.setText("192.168.1.100");
        hostInput.setHint("PC IP address");
        hostInput.setTextColor(Color.WHITE);
        hostInput.setHintTextColor(Color.LTGRAY);
        hostInput.setBackgroundTintList(android.content.res.ColorStateList.valueOf(Color.CYAN));
        bar.addView(hostInput, new LinearLayout.LayoutParams(0, 52, 1));

        Button wifi = new Button(this);
        wifi.setText("Wi-Fi connect");
        wifi.setOnClickListener(v -> connect("ws://" + hostInput.getText().toString().trim() + ":8765"));
        bar.addView(wifi);

        Button usb = new Button(this);
        usb.setText("USB connect");
        usb.setOnClickListener(v -> connect("ws://127.0.0.1:8765"));
        bar.addView(usb);
        root.addView(bar);

        status = new TextView(this);
        status.setTextColor(Color.WHITE);
        status.setText("Pair both Joy-Cons to the PC. Start portalvr_bridge.py, then connect.");
        root.addView(status);

        web = new WebView(this);
        WebSettings settings = web.getSettings();
        settings.setJavaScriptEnabled(true);
        settings.setDomStorageEnabled(true);
        settings.setMediaPlaybackRequiresUserGesture(false);
        settings.setAllowFileAccess(true);
        settings.setAllowContentAccess(true);
        web.setBackgroundColor(Color.BLACK);
        web.setWebChromeClient(new WebChromeClient() {
            @Override public void onPermissionRequest(PermissionRequest request) {
                runOnUiThread(() -> {
                    boolean cameraRequested = false;
                    for (String resource : request.getResources()) {
                        if (PermissionRequest.RESOURCE_VIDEO_CAPTURE.equals(resource)) cameraRequested = true;
                    }
                    if (cameraRequested && checkSelfPermission(Manifest.permission.CAMERA) == PackageManager.PERMISSION_GRANTED) {
                        request.grant(new String[]{PermissionRequest.RESOURCE_VIDEO_CAPTURE});
                    } else if (cameraRequested) {
                        request.deny();
                        requestCameraPermission();
                    } else request.deny();
                });
            }
        });
        root.addView(web, new LinearLayout.LayoutParams(
            LinearLayout.LayoutParams.MATCH_PARENT, 0, 1));
        setContentView(root);
        web.loadUrl("file:///android_asset/portalvr.html");
    }

    private void requestCameraPermission() {
        if (android.os.Build.VERSION.SDK_INT >= 23 &&
            checkSelfPermission(Manifest.permission.CAMERA) != PackageManager.PERMISSION_GRANTED) {
            requestPermissions(new String[]{Manifest.permission.CAMERA}, CAMERA_REQUEST);
        }
    }

    private void connect(String url) {
        try {
            if (client != null) client.close();
            client = new PortalVrClient(url, message -> {
                runOnUiThread(() -> {
                    if (web != null) {
                        String safe = JSONObject.quote(message);
                        web.evaluateJavascript("window.portalVrReceive && window.portalVrReceive(" + safe + ")", null);
                    }
                });
            }, text -> runOnUiThread(() -> status.setText(text)));
            client.connect();
            status.setText("Connecting to " + url);
        } catch (Exception e) {
            status.setText("Connection error: " + e.getMessage());
        }
    }

    @Override protected void onDestroy() {
        if (client != null) client.close();
        if (web != null) web.destroy();
        super.onDestroy();
    }
}
