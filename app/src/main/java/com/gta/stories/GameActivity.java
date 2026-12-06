package com.gta.stories;

import android.content.Intent;
import android.view.View;
import android.graphics.Color;
import android.os.Bundle;
import org.ppsspp.ppsspp.PpssppActivity;

public class GameActivity extends PpssppActivity {
    @Override public void onCreate(Bundle state) {
        setRequestedOrientation(android.content.pm.ActivityInfo.SCREEN_ORIENTATION_SENSOR_LANDSCAPE);
        Intent incoming = getIntent();
        if (incoming != null && incoming.getData() != null) {
            Intent nativeIntent = new Intent(incoming);
            nativeIntent.setClass(this, GameActivity.class);
            setIntent(nativeIntent);
        }
        super.onCreate(state);
        getWindow().addFlags(android.view.WindowManager.LayoutParams.FLAG_FULLSCREEN);
        forceImmersive();
    }
    @Override public void onWindowFocusChanged(boolean focus) {
        super.onWindowFocusChanged(focus);
        if (focus) forceImmersive();
    }
    private void forceImmersive() {
        getWindow().getDecorView().setSystemUiVisibility(
            View.SYSTEM_UI_FLAG_FULLSCREEN | View.SYSTEM_UI_FLAG_HIDE_NAVIGATION |
            View.SYSTEM_UI_FLAG_IMMERSIVE_STICKY | View.SYSTEM_UI_FLAG_LAYOUT_STABLE |
            View.SYSTEM_UI_FLAG_LAYOUT_FULLSCREEN | View.SYSTEM_UI_FLAG_LAYOUT_HIDE_NAVIGATION);
    }
}
