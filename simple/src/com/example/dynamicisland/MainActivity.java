package com.example.dynamicisland;

import android.app.Activity;
import android.content.Intent;
import android.net.Uri;
import android.os.Build;
import android.os.Bundle;
import android.provider.Settings;
import android.widget.Button;
import android.widget.LinearLayout;
import android.widget.TextView;

public class MainActivity extends Activity {
    @Override
    protected void onCreate(Bundle b) {
        super.onCreate(b);
        LinearLayout l = new LinearLayout(this);
        l.setOrientation(LinearLayout.VERTICAL);
        l.setPadding(32,32,32,32);
        TextView t = new TextView(this); t.setText("Dynamic Island"); t.setTextSize(22);
        l.addView(t);
        Button perm = new Button(this); perm.setText("Grant overlay permission");
        perm.setOnClickListener(new android.view.View.OnClickListener() {
            public void onClick(android.view.View v) {
                if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.M && !Settings.canDrawOverlays(MainActivity.this)) {
                    startActivity(new Intent(Settings.ACTION_MANAGE_OVERLAY_PERMISSION, Uri.parse("package:" + getPackageName())));
                }
            }
        });
        l.addView(perm);
        Button start = new Button(this); start.setText("Start island");
        start.setOnClickListener(new android.view.View.OnClickListener() {
            public void onClick(android.view.View v) { startService(new Intent(MainActivity.this, IslandService.class)); }
        });
        l.addView(start);
        Button stop = new Button(this); stop.setText("Stop island");
        stop.setOnClickListener(new android.view.View.OnClickListener() {
            public void onClick(android.view.View v) { stopService(new Intent(MainActivity.this, IslandService.class)); }
        });
        l.addView(stop);
        setContentView(l);
    }
}
