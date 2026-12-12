package com.alhatami.clashoffline;

import android.content.Intent;
import android.graphics.Color;
import android.graphics.drawable.GradientDrawable;
import android.os.Bundle;
import android.os.Handler;
import android.os.Looper;
import android.view.Gravity;
import android.widget.Button;
import android.widget.LinearLayout;
import android.widget.ProgressBar;
import android.widget.TextView;
import android.widget.Toast;

import androidx.appcompat.app.AppCompatActivity;

public class SplashActivity extends AppCompatActivity {

    private ProgressBar progressBar;
    private TextView statusText;
    private int progressValue = 0;
    private final Handler handler = new Handler(Looper.getMainLooper());

    @Override
    protected void onCreate(Bundle savedInstanceState) {
        super.onCreate(savedInstanceState);

        GameData data = GameData.getInstance(this);

        LinearLayout root = new LinearLayout(this);
        root.setOrientation(LinearLayout.VERTICAL);
        root.setGravity(Gravity.CENTER);
        root.setBackgroundColor(Color.parseColor("#141E16"));
        int pad = (int) (24 * getResources().getDisplayMetrics().density);
        root.setPadding(pad, pad, pad, pad);

        TextView titleView = new TextView(this);
        titleView.setText("CLASH OF OFFLINE");
        titleView.setTextColor(Color.parseColor("#FFD54F"));
        titleView.setTextSize(28f);
        titleView.setGravity(Gravity.CENTER);
        root.addView(titleView);

        TextView idView = new TextView(this);
        idView.setText("رقم اللاعب (ID): " + data.playerId + "  |  منحة البداية: 5000 لكل مورد");
        idView.setTextColor(Color.parseColor("#E0F2F1"));
        idView.setTextSize(14f);
        idView.setGravity(Gravity.CENTER);
        LinearLayout.LayoutParams idParams = new LinearLayout.LayoutParams(
                LinearLayout.LayoutParams.WRAP_CONTENT, LinearLayout.LayoutParams.WRAP_CONTENT);
        idParams.topMargin = pad / 2;
        root.addView(idView, idParams);

        progressBar = new ProgressBar(this, null, android.R.attr.progressBarStyleHorizontal);
        progressBar.setMax(100);
        progressBar.setProgress(0);
        LinearLayout.LayoutParams pbParams = new LinearLayout.LayoutParams(
                LinearLayout.LayoutParams.MATCH_PARENT, (int) (18 * getResources().getDisplayMetrics().density));
        pbParams.topMargin = pad;
        root.addView(progressBar, pbParams);

        statusText = new TextView(this);
        statusText.setText("يتم التحميل بدون إنترنت...");
        statusText.setTextColor(Color.parseColor("#A5D6A7"));
        statusText.setTextSize(13f);
        statusText.setGravity(Gravity.CENTER);
        LinearLayout.LayoutParams stParams = new LinearLayout.LayoutParams(
                LinearLayout.LayoutParams.WRAP_CONTENT, LinearLayout.LayoutParams.WRAP_CONTENT);
        stParams.topMargin = pad / 3;
        root.addView(statusText, stParams);

        Button googleBtn = createStyledButton("ربط / دخول بحساب Google", "#1E88E5");
        LinearLayout.LayoutParams gParams = new LinearLayout.LayoutParams(
                LinearLayout.LayoutParams.MATCH_PARENT, LinearLayout.LayoutParams.WRAP_CONTENT);
        gParams.topMargin = pad;
        root.addView(googleBtn, gParams);

        Button offlineBtn = createStyledButton("اللعب دون حساب (أوفلاين)", "#43A047");
        LinearLayout.LayoutParams oParams = new LinearLayout.LayoutParams(
                LinearLayout.LayoutParams.MATCH_PARENT, LinearLayout.LayoutParams.WRAP_CONTENT);
        oParams.topMargin = pad / 2;
        root.addView(offlineBtn, oParams);

        googleBtn.setOnClickListener(v -> {
            data.googleLinked = true;
            if (data.googleEmail == null || data.googleEmail.isEmpty()) {
                data.googleEmail = "player_" + data.playerId + "@google.local";
            }
            data.save(this);
            Toast.makeText(this, "تم ربط الحساب (ID: " + data.playerId + ")", Toast.LENGTH_SHORT).show();
            openVillage();
        });

        offlineBtn.setOnClickListener(v -> openVillage());

        startLoadingAnimation();
    }

    private Button createStyledButton(String text, String bgHex) {
        Button btn = new Button(this);
        btn.setText(text);
        btn.setTextColor(Color.WHITE);
        btn.setTextSize(15f);
        btn.setAllCaps(false);
        GradientDrawable gd = new GradientDrawable();
        gd.setColor(Color.parseColor(bgHex));
        gd.setCornerRadius(18f);
        btn.setBackground(gd);
        return btn;
    }

    private void startLoadingAnimation() {
        handler.postDelayed(new Runnable() {
            @Override
            public void run() {
                if (progressValue < 100) {
                    progressValue += 10;
                    progressBar.setProgress(progressValue);
                    statusText.setText("يتم تجهيز القرية... " + progressValue + "%");
                    handler.postDelayed(this, 100);
                } else {
                    statusText.setText("جاهز للعب — اختر طريقة الدخول");
                }
            }
        }, 100);
    }

    private void openVillage() {
        handler.removeCallbacksAndMessages(null);
        Intent intent = new Intent(SplashActivity.this, MainActivity.class);
        startActivity(intent);
        finish();
    }

    @Override
    protected void onDestroy() {
        handler.removeCallbacksAndMessages(null);
        super.onDestroy();
    }
}
