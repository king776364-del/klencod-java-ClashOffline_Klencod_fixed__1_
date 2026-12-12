package com.alhatami.clashoffline;

import android.app.AlertDialog;
import android.content.Context;
import android.graphics.Canvas;
import android.graphics.Color;
import android.graphics.Paint;
import android.graphics.RectF;
import android.os.Bundle;
import android.os.Handler;
import android.os.Looper;
import android.view.Gravity;
import android.view.MotionEvent;
import android.view.View;
import android.widget.Button;
import android.widget.FrameLayout;
import android.widget.LinearLayout;
import android.widget.TextView;

import androidx.appcompat.app.AppCompatActivity;

import java.util.ArrayList;
import java.util.List;

public class BattleActivity extends AppCompatActivity {

    private BattleCanvasView battleView;
    private TextView infoText;
    private Troop.Kind selectedKind = Troop.Kind.BARBARIAN;
    private final Handler loopHandler = new Handler(Looper.getMainLooper());
    private boolean battleFinished = false;

    @Override
    protected void onCreate(Bundle savedInstanceState) {
        super.onCreate(savedInstanceState);

        FrameLayout root = new FrameLayout(this);
        battleView = new BattleCanvasView(this);
        root.addView(battleView, new FrameLayout.LayoutParams(
                FrameLayout.LayoutParams.MATCH_PARENT, FrameLayout.LayoutParams.MATCH_PARENT));

        infoText = new TextView(this);
        infoText.setBackgroundColor(Color.parseColor("#CC1B261D"));
        infoText.setTextColor(Color.WHITE);
        infoText.setTextSize(14f);
        infoText.setPadding(18, 12, 18, 12);
        root.addView(infoText, new FrameLayout.LayoutParams(
                FrameLayout.LayoutParams.MATCH_PARENT, FrameLayout.LayoutParams.WRAP_CONTENT, Gravity.TOP));

        LinearLayout bottomBar = new LinearLayout(this);
        bottomBar.setOrientation(LinearLayout.HORIZONTAL);
        bottomBar.setGravity(Gravity.CENTER);
        bottomBar.setBackgroundColor(Color.parseColor("#CC000000"));
        bottomBar.setPadding(12, 12, 12, 12);

        for (Troop.Kind kind : Troop.Kind.values()) {
            Button b = new Button(this);
            b.setText(kind.arabicName);
            b.setTextColor(Color.WHITE);
            b.setBackgroundColor(Color.parseColor("#4E342E"));
            b.setOnClickListener(v -> selectedKind = kind);
            bottomBar.addView(b);
        }

        Button retreatBtn = new Button(this);
        retreatBtn.setText("إنهاء الهجوم");
        retreatBtn.setTextColor(Color.WHITE);
        retreatBtn.setBackgroundColor(Color.parseColor("#C62828"));
        retreatBtn.setOnClickListener(v -> finishBattle());
        bottomBar.addView(retreatBtn);

        root.addView(bottomBar, new FrameLayout.LayoutParams(
                FrameLayout.LayoutParams.MATCH_PARENT, FrameLayout.LayoutParams.WRAP_CONTENT, Gravity.BOTTOM));

        setContentView(root);
        startBattleLoop();
    }

    private void startBattleLoop() {
        loopHandler.postDelayed(new Runnable() {
            @Override
            public void run() {
                if (battleFinished) return;
                battleView.stepSimulation(0.1f);
                int pct = battleView.getDestructionPercent();
                GameData data = GameData.getInstance(BattleActivity.this);
                int rem = data.getUsedHousingSpace();
                infoText.setText("⚔️ ساحة الهجوم (أوفلاين)  |  الضرر الإجمالي: " + pct + "%  |  القوات المتبقية: " + rem);

                if (pct >= 100) {
                    finishBattle();
                    return;
                }
                loopHandler.postDelayed(this, 100);
            }
        }, 100);
    }

    private void finishBattle() {
        if (battleFinished) return;
        battleFinished = true;
        loopHandler.removeCallbacksAndMessages(null);

        int pct = battleView.getDestructionPercent();
        int stars = pct >= 100 ? 3 : (pct >= 50 ? 2 : (pct > 0 ? 1 : 0));
        long lootGold = stars * 500L;
        long lootElixir = stars * 500L;
        long lootDark = stars * 150L;

        GameData data = GameData.getInstance(this);
        data.gold += lootGold;
        data.elixir += lootElixir;
        data.darkElixir += lootDark;
        data.save(this);

        String message = "الضرر الإجمالي: " + pct + "%\n"
                + "الغنائم:\n"
                + "+" + lootGold + " ذهب\n"
                + "+" + lootElixir + " إكسير\n"
                + "+" + lootDark + " إكسير أسود";

        new AlertDialog.Builder(this)
                .setTitle(stars > 0 ? "انتصار! (" + stars + " نجوم)" : "انتهت المعركة")
                .setMessage(message)
                .setCancelable(false)
                .setPositiveButton("العودة للصفحة الرئيسية", (d, w) -> finish())
                .show();
    }

    @Override
    protected void onDestroy() {
        loopHandler.removeCallbacksAndMessages(null);
        super.onDestroy();
    }

    private class BattleCanvasView extends View {

        private final List<Building> enemyBuildings = new ArrayList<>();
        private final List<Troop> deployedTroops = new ArrayList<>();
        private final Paint bgPaint = new Paint(Paint.ANTI_ALIAS_FLAG);
        private final Paint enemyPaint = new Paint(Paint.ANTI_ALIAS_FLAG);
        private final Paint troopPaint = new Paint(Paint.ANTI_ALIAS_FLAG);
        private final Paint textPaint = new Paint(Paint.ANTI_ALIAS_FLAG);

        public BattleCanvasView(Context context) {
            super(context);
            bgPaint.setColor(Color.parseColor("#558B2F"));
            enemyPaint.setColor(Color.parseColor("#D84315"));
            troopPaint.setColor(Color.parseColor("#FFD600"));
            textPaint.setColor(Color.WHITE);
            textPaint.setTextSize(26f);
            textPaint.setTextAlign(Paint.Align.CENTER);

            enemyBuildings.add(new Building("e_th", Building.Type.TOWN_HALL, 10, 8, 1));
            enemyBuildings.add(new Building("e_cn", Building.Type.CANNON, 7, 9, 1));
            enemyBuildings.add(new Building("e_gm", Building.Type.GOLD_MINE, 13, 9, 1));
            enemyBuildings.add(new Building("e_ec", Building.Type.ELIXIR_COLLECTOR, 10, 12, 1));
        }

        public int getDestructionPercent() {
            if (enemyBuildings.isEmpty()) return 100;
            int destroyed = 0;
            for (Building b : enemyBuildings) {
                if (b.hp <= 0) destroyed++;
            }
            return (destroyed * 100) / enemyBuildings.size();
        }

        public void stepSimulation(float dt) {
            for (Troop t : deployedTroops) {
                if (!t.isAlive()) continue;
                Building target = findNearestBuilding(t.x, t.y);
                if (target == null) continue;
                float tx = (target.gridX + 1) * 45f;
                float ty = (target.gridY + 1) * 45f;
                float dx = tx - t.x;
                float dy = ty - t.y;
                float dist = (float) Math.hypot(dx, dy);
                if (dist > 35f) {
                    t.x += (dx / dist) * t.kind.speedTilesPerSec * 45f * dt;
                    t.y += (dy / dist) * t.kind.speedTilesPerSec * 45f * dt;
                } else {
                    target.hp = Math.max(0, target.hp - (int) (t.damage * dt * 2f));
                }
            }
            invalidate();
        }

        private Building findNearestBuilding(float x, float y) {
            Building best = null;
            float bestDist = Float.MAX_VALUE;
            for (Building b : enemyBuildings) {
                if (b.hp <= 0) continue;
                float bx = (b.gridX + 1) * 45f;
                float by = (b.gridY + 1) * 45f;
                float d = (float) Math.hypot(bx - x, by - y);
                if (d < bestDist) {
                    bestDist = d;
                    best = b;
                }
            }
            return best;
        }

        @Override
        public boolean onTouchEvent(MotionEvent event) {
            if (event.getAction() == MotionEvent.ACTION_DOWN) {
                GameData data = GameData.getInstance(getContext());
                int avail = data.trainedTroops.containsKey(selectedKind) ? data.trainedTroops.get(selectedKind) : 0;
                if (avail > 0) {
                    data.trainedTroops.put(selectedKind, avail - 1);
                    data.save(getContext());
                    deployedTroops.add(new Troop(selectedKind, 1, event.getX(), event.getY()));
                    invalidate();
                }
                return true;
            }
            return super.onTouchEvent(event);
        }

        @Override
        protected void onDraw(Canvas canvas) {
            super.onDraw(canvas);
            canvas.drawRect(0, 0, getWidth(), getHeight(), bgPaint);

            for (Building b : enemyBuildings) {
                if (b.hp <= 0) continue;
                float left = b.gridX * 45f;
                float top = b.gridY * 45f;
                float right = left + b.type.gridWidth * 45f;
                float bottom = top + b.type.gridHeight * 45f;
                canvas.drawRoundRect(new RectF(left, top, right, bottom), 12f, 12f, enemyPaint);
                canvas.drawText(b.type.arabicName + " (" + b.hp + ")", (left + right) / 2f, top - 8f, textPaint);
            }

            for (Troop t : deployedTroops) {
                if (!t.isAlive()) continue;
                canvas.drawCircle(t.x, t.y, 16f, troopPaint);
            }
        }
    }
}
