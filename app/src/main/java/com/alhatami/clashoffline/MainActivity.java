package com.alhatami.clashoffline;

import android.app.AlertDialog;
import android.content.ClipData;
import android.content.ClipboardManager;
import android.content.Context;
import android.content.Intent;
import android.graphics.Color;
import android.graphics.drawable.GradientDrawable;
import android.net.Uri;
import android.os.Bundle;
import android.os.Handler;
import android.os.Looper;
import android.view.Gravity;
import android.view.View;
import android.widget.Button;
import android.widget.EditText;
import android.widget.FrameLayout;
import android.widget.LinearLayout;
import android.widget.TextView;
import android.widget.Toast;

import androidx.appcompat.app.AppCompatActivity;

public class MainActivity extends AppCompatActivity {

    private VillageView villageView;
    private TextView topResourcesText;
    private TextView guideBubbleText;
    private LinearLayout placementBar;
    private final Handler ticker = new Handler(Looper.getMainLooper());

    @Override
    protected void onCreate(Bundle savedInstanceState) {
        super.onCreate(savedInstanceState);

        GameData data = GameData.getInstance(this);

        FrameLayout root = new FrameLayout(this);
        villageView = new VillageView(this);
        root.addView(villageView, new FrameLayout.LayoutParams(
                FrameLayout.LayoutParams.MATCH_PARENT, FrameLayout.LayoutParams.MATCH_PARENT));

        LinearLayout topHud = new LinearLayout(this);
        topHud.setOrientation(LinearLayout.HORIZONTAL);
        topHud.setGravity(Gravity.CENTER_VERTICAL);
        topHud.setBackgroundColor(Color.parseColor("#CC1B261D"));
        int pad = (int) (10 * getResources().getDisplayMetrics().density);
        topHud.setPadding(pad, pad / 2, pad, pad / 2);

        topResourcesText = new TextView(this);
        topResourcesText.setTextColor(Color.WHITE);
        topResourcesText.setTextSize(13f);
        topHud.addView(topResourcesText, new LinearLayout.LayoutParams(
                0, LinearLayout.LayoutParams.WRAP_CONTENT, 1f));

        Button copyIdBtn = makeBtn("نسخ ID: " + data.playerId, "#2E7D32");
        copyIdBtn.setOnClickListener(v -> copyPlayerId());
        topHud.addView(copyIdBtn);

        FrameLayout.LayoutParams topParams = new FrameLayout.LayoutParams(
                FrameLayout.LayoutParams.MATCH_PARENT, FrameLayout.LayoutParams.WRAP_CONTENT, Gravity.TOP);
        root.addView(topHud, topParams);

        placementBar = new LinearLayout(this);
        placementBar.setOrientation(LinearLayout.HORIZONTAL);
        placementBar.setGravity(Gravity.CENTER);
        placementBar.setVisibility(View.GONE);
        placementBar.setBackgroundColor(Color.parseColor("#CC000000"));
        placementBar.setPadding(pad, pad / 2, pad, pad / 2);

        Button confirmPlaceBtn = makeBtn("✓ تأكيد البناء", "#00C853");
        Button cancelPlaceBtn = makeBtn("✗ إلغاء", "#D50000");
        confirmPlaceBtn.setOnClickListener(v -> villageView.confirmPendingPlacement());
        cancelPlaceBtn.setOnClickListener(v -> {
            villageView.clearPlacementMode();
            placementBar.setVisibility(View.GONE);
        });
        placementBar.addView(confirmPlaceBtn);
        LinearLayout.LayoutParams spaceP = new LinearLayout.LayoutParams(pad, 1);
        placementBar.addView(spaceP);
        placementBar.addView(cancelPlaceBtn);

        FrameLayout.LayoutParams placeParams = new FrameLayout.LayoutParams(
                FrameLayout.LayoutParams.WRAP_CONTENT, FrameLayout.LayoutParams.WRAP_CONTENT, Gravity.TOP | Gravity.CENTER_HORIZONTAL);
        placeParams.topMargin = (int) (54 * getResources().getDisplayMetrics().density);
        root.addView(placementBar, placeParams);

        LinearLayout bottomContainer = new LinearLayout(this);
        bottomContainer.setOrientation(LinearLayout.HORIZONTAL);
        bottomContainer.setGravity(Gravity.BOTTOM);
        bottomContainer.setPadding(pad, pad, pad, pad);

        guideBubbleText = new TextView(this);
        guideBubbleText.setBackgroundColor(Color.parseColor("#F5F5DC"));
        guideBubbleText.setTextColor(Color.parseColor("#212121"));
        guideBubbleText.setTextSize(12f);
        guideBubbleText.setPadding(pad, pad / 2, pad, pad / 2);
        guideBubbleText.setText("أهلاً يا زعيم! اضغط على أي مبنى للجمع أو الترقية، أو افتح المتجر.");
        bottomContainer.addView(guideBubbleText, new LinearLayout.LayoutParams(
                0, LinearLayout.LayoutParams.WRAP_CONTENT, 1f));

        LinearLayout actionsRow = new LinearLayout(this);
        actionsRow.setOrientation(LinearLayout.HORIZONTAL);

        Button attackBtn = makeBtn("⚔️ هجوم", "#D84315");
        Button armyBtn = makeBtn("🛡️ الجيش", "#5D4037");
        Button buildBtn = makeBtn("🔨 بناء", "#F9A825");
        Button shopBtn = makeBtn("💎 متجر جيب", "#1565C0");

        attackBtn.setOnClickListener(v -> startActivity(new Intent(this, BattleActivity.class)));
        armyBtn.setOnClickListener(v -> showArmyDialog());
        buildBtn.setOnClickListener(v -> showBuildMenuDialog());
        shopBtn.setOnClickListener(v -> showJaibShopDialog());

        actionsRow.addView(attackBtn);
        actionsRow.addView(armyBtn);
        actionsRow.addView(buildBtn);
        actionsRow.addView(shopBtn);

        bottomContainer.addView(actionsRow);

        FrameLayout.LayoutParams bottomParams = new FrameLayout.LayoutParams(
                FrameLayout.LayoutParams.MATCH_PARENT, FrameLayout.LayoutParams.WRAP_CONTENT, Gravity.BOTTOM);
        root.addView(bottomContainer, bottomParams);

        setContentView(root);

        villageView.setOnBuildingActionListener(new VillageView.OnBuildingActionListener() {
            @Override
            public void onBuildingClicked(Building building) {
                handleBuildingClick(building);
            }

            @Override
            public void onConfirmPlacement(Building.Type pendingType, int gx, int gy) {
                boolean ok = GameData.getInstance(MainActivity.this).placeNewBuilding(MainActivity.this, pendingType, gx, gy);
                if (ok) {
                    villageView.clearPlacementMode();
                    placementBar.setVisibility(View.GONE);
                    guideBubbleText.setText("ممتاز! بدأ العمال في تشييد " + pendingType.arabicName + ".");
                    refreshHud();
                } else {
                    Toast.makeText(MainActivity.this, "تأكد من خلو المكان وتوفر الموارد والعمال!", Toast.LENGTH_SHORT).show();
                }
            }

            @Override
            public void onCancelPlacement() {
                villageView.clearPlacementMode();
                placementBar.setVisibility(View.GONE);
            }
        });

        if (data.playerName == null || data.playerName.trim().isEmpty()) {
            askPlayerNameDialog();
        }

        startTicker();
    }

    private Button makeBtn(String label, String colorHex) {
        Button b = new Button(this);
        b.setText(label);
        b.setTextColor(Color.WHITE);
        b.setTextSize(12f);
        b.setAllCaps(false);
        GradientDrawable gd = new GradientDrawable();
        gd.setColor(Color.parseColor(colorHex));
        gd.setCornerRadius(14f);
        b.setBackground(gd);
        LinearLayout.LayoutParams lp = new LinearLayout.LayoutParams(
                LinearLayout.LayoutParams.WRAP_CONTENT, LinearLayout.LayoutParams.WRAP_CONTENT);
        lp.leftMargin = 6;
        lp.rightMargin = 6;
        b.setLayoutParams(lp);
        return b;
    }

    private void askPlayerNameDialog() {
        final EditText input = new EditText(this);
        input.setHint("اكتب اسمك هنا...");
        new AlertDialog.Builder(this)
                .setTitle("اسمي...")
                .setMessage("اختر اسماً لقريتك (يُحفظ أوفلاين):")
                .setView(input)
                .setCancelable(false)
                .setPositiveButton("تم", (d, w) -> {
                    String name = input.getText().toString().trim();
                    GameData data = GameData.getInstance(this);
                    data.playerName = name.isEmpty() ? "زعيم القرية" : name;
                    data.save(this);
                    guideBubbleText.setText("مرحباً بك يا " + data.playerName + "! لديك 5000 من كل مورد.");
                    refreshHud();
                })
                .show();
    }

    private void handleBuildingClick(Building b) {
        GameData data = GameData.getInstance(this);
        if (b.isProducer() && b.pendingResource >= 1.0) {
            long collected = data.collectBuildingResources(b);
            data.save(this);
            Toast.makeText(this, "تم جمع +" + collected + " من " + b.type.arabicName, Toast.LENGTH_SHORT).show();
            refreshHud();
            return;
        }

        StringBuilder msg = new StringBuilder();
        msg.append("المستوى الحالي: ").append(b.level).append("\n");
        msg.append("نقاط الإصابة: ").append(b.hp).append(" / ").append(b.maxHp).append("\n");
        if (b.isProducer()) {
            msg.append("الإنتاج: ").append(String.format("%.1f", b.getProductionPerSecond())).append(" / ثانية\n");
        }

        AlertDialog.Builder builder = new AlertDialog.Builder(this)
                .setTitle(b.type.arabicName)
                .setMessage(msg.toString())
                .setNegativeButton("إغلاق", null);

        if (b.isUpgrading()) {
            int gemCost = b.getGemSkipCost();
            builder.setPositiveButton("إنهاء الآن (" + gemCost + " جوهرة)", (d, w) -> {
                if (data.speedUpUpgradeWithGems(this, b)) {
                    Toast.makeText(this, "تمت الترقية فوراً!", Toast.LENGTH_SHORT).show();
                    refreshHud();
                } else {
                    Toast.makeText(this, "لا توجد جواهر كافية!", Toast.LENGTH_SHORT).show();
                }
            });
        } else {
            int upCost = b.getUpgradeCost();
            String resName = "GOLD".equals(b.type.costResource) ? "ذهب" : "إكسير";
            builder.setPositiveButton("ترقية (" + upCost + " " + resName + ")", (d, w) -> {
                if (data.startUpgradeBuilding(this, b)) {
                    guideBubbleText.setText("بدأت ترقية " + b.type.arabicName + " إلى المستوى " + (b.level + 1) + "!");
                    refreshHud();
                } else {
                    Toast.makeText(this, "الموارد أو العمال غير كافين للترقية!", Toast.LENGTH_SHORT).show();
                }
            });
        }
        builder.show();
    }

    private void showBuildMenuDialog() {
        final Building.Type[] types = Building.Type.values();
        String[] items = new String[types.length];
        for (int i = 0; i < types.length; i++) {
            String res = "GOLD".equals(types[i].costResource) ? "ذهب" : "إكسير";
            items[i] = types[i].arabicName + " (" + types[i].baseCost + " " + res + ")";
        }
        new AlertDialog.Builder(this)
                .setTitle("المباني والدفاعات")
                .setItems(items, (d, which) -> {
                    villageView.startPlacementMode(types[which]);
                    placementBar.setVisibility(View.VISIBLE);
                    guideBubbleText.setText("انقر على المكان الأخضر في القرية ثم اضغط تأكيد البناء.");
                })
                .setNegativeButton("إغلاق", null)
                .show();
    }

    private void showArmyDialog() {
        GameData data = GameData.getInstance(this);
        Troop.Kind[] kinds = Troop.Kind.values();
        String[] labels = new String[kinds.length];
        for (int i = 0; i < kinds.length; i++) {
            int count = data.trainedTroops.containsKey(kinds[i]) ? data.trainedTroops.get(kinds[i]) : 0;
            labels[i] = kinds[i].arabicName + " (العدد: " + count + ") - تدريب: " + kinds[i].elixirCost + " إكسير";
        }
        new AlertDialog.Builder(this)
                .setTitle("جيشي (" + data.getUsedHousingSpace() + "/" + data.getTotalHousingCapacity() + ")")
                .setItems(labels, (d, which) -> {
                    if (data.trainTroop(this, kinds[which])) {
                        Toast.makeText(this, "تم تدريب " + kinds[which].arabicName, Toast.LENGTH_SHORT).show();
                        refreshHud();
                    } else {
                        Toast.makeText(this, "المعسكر ممتلئ أو الإكسير غير كافٍ!", Toast.LENGTH_SHORT).show();
                    }
                })
                .setNegativeButton("تم", null)
                .show();
    }

    private void showJaibShopDialog() {
        GameData data = GameData.getInstance(this);
        String[] packs = new String[]{
                "باقة 100 شدة — 1$ عبر محفظة جيب",
                "باقة 250 شدة — 2$ عبر محفظة جيب",
                "باقة 700 شدة — 5$ عبر محفظة جيب",
                "تحويل 100 شدة إلى 2000 جوهرة + 5000 إكسير أسود"
        };
        new AlertDialog.Builder(this)
                .setTitle("المتجر والشحن (ID: " + data.playerId + ")")
                .setItems(packs, (d, which) -> {
                    if (which == 3) {
                        if (data.shaddat >= 100) {
                            data.shaddat -= 100;
                            data.gems += 2000;
                            data.darkElixir += 5000;
                            data.save(this);
                            refreshHud();
                            Toast.makeText(this, "تم استبدال 100 شدة بنجاح!", Toast.LENGTH_SHORT).show();
                        } else {
                            Toast.makeText(this, "رصيد الشدات غير كافٍ!", Toast.LENGTH_SHORT).show();
                        }
                    } else {
                        copyPlayerId();
                        openJaibWalletApp(which == 0 ? "1$" : (which == 1 ? "2$" : "5$"));
                    }
                })
                .setNegativeButton("إغلاق", null)
                .show();
    }

    private void copyPlayerId() {
        GameData data = GameData.getInstance(this);
        ClipboardManager cm = (ClipboardManager) getSystemService(Context.CLIPBOARD_SERVICE);
        if (cm != null) {
            cm.setPrimaryClip(ClipData.newPlainText("PlayerID", data.playerId));
        }
        Toast.makeText(this, "تم نسخ رقم الـ ID: " + data.playerId, Toast.LENGTH_SHORT).show();
    }

    private void openJaibWalletApp(String amountUsd) {
        GameData data = GameData.getInstance(this);
        Toast.makeText(this, "اكتب رقم ID (" + data.playerId + ") في وصف التحويل بمبلغ " + amountUsd, Toast.LENGTH_LONG).show();
        Intent launchIntent = getPackageManager().getLaunchIntentForPackage("com.jaib.wallet");
        if (launchIntent != null) {
            startActivity(launchIntent);
        } else {
            try {
                startActivity(new Intent(Intent.ACTION_VIEW, Uri.parse("market://search?q=Jaib")));
            } catch (Exception ignored) {
            }
        }
    }

    private void refreshHud() {
        GameData data = GameData.getInstance(this);
        data.updateProductionAndTimers(System.currentTimeMillis());
        String hud = "🪙 ذهب: " + data.gold +
                "  |  🧪 إكسير: " + data.elixir +
                "  |  🛢️ أسود: " + data.darkElixir +
                "  |  💎 جواهر: " + data.gems +
                "  |  ⚡ شدات: " + data.shaddat +
                "  |  👷 عمال: " + data.getAvailableBuildersCount() + "/" + data.totalBuilders;
        topResourcesText.setText(hud);
        villageView.invalidate();
    }

    private void startTicker() {
        ticker.postDelayed(new Runnable() {
            @Override
            public void run() {
                refreshHud();
                ticker.postDelayed(this, 1000);
            }
        }, 1000);
    }

    @Override
    protected void onResume() {
        super.onResume();
        refreshHud();
    }

    @Override
    protected void onDestroy() {
        ticker.removeCallbacksAndMessages(null);
        super.onDestroy();
    }
}