package com.example.dynamicisland;

import android.app.Service;
import android.content.Context;
import android.content.Intent;
import android.graphics.PixelFormat;
import android.os.Build;
import android.os.IBinder;
import android.view.Gravity;
import android.view.WindowManager;
import android.widget.TextView;

public class IslandService extends Service {
    private WindowManager wm;
    private TextView view;
    @Override
    public void onCreate() {
        super.onCreate();
        wm = (WindowManager) getSystemService(Context.WINDOW_SERVICE);
        view = new TextView(this);
        view.setText("Dynamic Island");
        view.setTextColor(0xFFFFFFFF);
        view.setBackgroundColor(0xFF000000);
        view.setPadding(40,20,40,20);
        WindowManager.LayoutParams p = new WindowManager.LayoutParams(
            WindowManager.LayoutParams.WRAP_CONTENT,
            WindowManager.LayoutParams.WRAP_CONTENT,
            Build.VERSION.SDK_INT >= Build.VERSION_CODES.O ? WindowManager.LayoutParams.TYPE_APPLICATION_OVERLAY : WindowManager.LayoutParams.TYPE_PHONE,
            WindowManager.LayoutParams.FLAG_NOT_FOCUSABLE,
            PixelFormat.TRANSLUCENT);
        p.gravity = Gravity.TOP | Gravity.CENTER_HORIZONTAL;
        p.y = 60;
        wm.addView(view, p);
    }
    @Override
    public void onDestroy() {
        if (view != null) wm.removeView(view);
        super.onDestroy();
    }
    @Override
    public IBinder onBind(Intent i) { return null; }
}
