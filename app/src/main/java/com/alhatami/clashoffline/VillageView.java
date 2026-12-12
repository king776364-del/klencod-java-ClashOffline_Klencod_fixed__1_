package com.alhatami.clashoffline;

import android.content.Context;
import android.graphics.Canvas;
import android.graphics.Color;
import android.graphics.Paint;
import android.graphics.RectF;
import android.util.AttributeSet;
import android.view.MotionEvent;
import android.view.ScaleGestureDetector;
import android.view.View;

public class VillageView extends View {

    public interface OnBuildingActionListener {
        void onBuildingClicked(Building building);
        void onConfirmPlacement(Building.Type pendingType, int gx, int gy);
        void onCancelPlacement();
    }

    private final Paint grassPaint = new Paint(Paint.ANTI_ALIAS_FLAG);
    private final Paint gridPaint = new Paint(Paint.ANTI_ALIAS_FLAG);
    private final Paint buildingPaint = new Paint(Paint.ANTI_ALIAS_FLAG);
    private final Paint borderPaint = new Paint(Paint.ANTI_ALIAS_FLAG);
    private final Paint textPaint = new Paint(Paint.ANTI_ALIAS_FLAG);
    private final Paint badgePaint = new Paint(Paint.ANTI_ALIAS_FLAG);
    private final Paint placementPaint = new Paint(Paint.ANTI_ALIAS_FLAG);

    private float baseTileSize = 48f;
    private float scaleFactor = 1.0f;
    private float panX = 120f;
    private float panY = 90f;

    private float lastTouchX;
    private float lastTouchY;
    private float downX;
    private float downY;
    private boolean isDragging = false;

    private Building selectedBuilding = null;
    private Building.Type pendingPlacementType = null;
    private int pendingGridX = 10;
    private int pendingGridY = 10;

    private OnBuildingActionListener actionListener;
    private final ScaleGestureDetector scaleDetector;

    public VillageView(Context context) {
        this(context, null);
    }

    public VillageView(Context context, AttributeSet attrs) {
        super(context, attrs);
        initPaints();
        scaleDetector = new ScaleGestureDetector(context, new ScaleGestureDetector.SimpleOnScaleGestureListener() {
            @Override
            public boolean onScale(ScaleGestureDetector detector) {
                float nextScale = scaleFactor * detector.getScaleFactor();
                scaleFactor = Math.max(0.55f, Math.min(2.4f, nextScale));
                invalidate();
                return true;
            }
        });
    }

    private void initPaints() {
        grassPaint.setColor(Color.parseColor("#689F38"));
        grassPaint.setStyle(Paint.Style.FILL);

        gridPaint.setColor(Color.parseColor("#33FFFFFF"));
        gridPaint.setStyle(Paint.Style.STROKE);
        gridPaint.setStrokeWidth(1.5f);

        buildingPaint.setStyle(Paint.Style.FILL);

        borderPaint.setStyle(Paint.Style.STROKE);
        borderPaint.setStrokeWidth(3f);

        textPaint.setColor(Color.WHITE);
        textPaint.setTextAlign(Paint.Align.CENTER);
        textPaint.setFakeBoldText(true);

        badgePaint.setStyle(Paint.Style.FILL);
        placementPaint.setStyle(Paint.Style.FILL);
    }

    public void setOnBuildingActionListener(OnBuildingActionListener listener) {
        this.actionListener = listener;
    }

    public void startPlacementMode(Building.Type type) {
        this.pendingPlacementType = type;
        this.selectedBuilding = null;
        this.pendingGridX = GameData.GRID_SIZE / 2 - type.gridWidth / 2;
        this.pendingGridY = GameData.GRID_SIZE / 2 - type.gridHeight / 2;
        invalidate();
    }

    public void clearPlacementMode() {
        this.pendingPlacementType = null;
        invalidate();
    }

    public boolean isInPlacementMode() {
        return pendingPlacementType != null;
    }

    public void confirmPendingPlacement() {
        if (pendingPlacementType != null && actionListener != null) {
            actionListener.onConfirmPlacement(pendingPlacementType, pendingGridX, pendingGridY);
        }
    }

    public Building getSelectedBuilding() {
        return selectedBuilding;
    }

    public void setSelectedBuilding(Building b) {
        this.selectedBuilding = b;
        invalidate();
    }

    private float tilePx() {
        return baseTileSize * scaleFactor;
    }

    private float gridToScreenX(int gx) {
        return panX + gx * tilePx();
    }

    private float gridToScreenY(int gy) {
        return panY + gy * tilePx();
    }

    private int screenToGridX(float sx) {
        return (int) Math.floor((sx - panX) / tilePx());
    }

    private int screenToGridY(float sy) {
        return (int) Math.floor((sy - panY) / tilePx());
    }

    @Override
    protected void onDraw(Canvas canvas) {
        super.onDraw(canvas);
        canvas.drawColor(Color.parseColor("#2E5A27"));

        GameData data = GameData.getInstance(getContext());
        float t = tilePx();
        float totalSize = GameData.GRID_SIZE * t;

        RectF villageRect = new RectF(panX, panY, panX + totalSize, panY + totalSize);
        canvas.drawRect(villageRect, grassPaint);

        for (int i = 0; i <= GameData.GRID_SIZE; i++) {
            float x = panX + i * t;
            float y = panY + i * t;
            canvas.drawLine(x, panY, x, panY + totalSize, gridPaint);
            canvas.drawLine(panX, y, panX + totalSize, y, gridPaint);
        }

        for (Building b : data.buildings) {
            drawBuilding(canvas, b, t);
        }

        if (pendingPlacementType != null) {
            boolean valid = data.canPlaceBuilding(pendingPlacementType, pendingGridX, pendingGridY, null);
            float left = gridToScreenX(pendingGridX);
            float top = gridToScreenY(pendingGridY);
            float right = left + pendingPlacementType.gridWidth * t;
            float bottom = top + pendingPlacementType.gridHeight * t;

            RectF slot = new RectF(left, top, right, bottom);
            placementPaint.setColor(valid ? Color.parseColor("#8800E676") : Color.parseColor("#88FF1744"));
            canvas.drawRect(slot, placementPaint);

            borderPaint.setColor(valid ? Color.parseColor("#00C853") : Color.parseColor("#D50000"));
            canvas.drawRect(slot, borderPaint);

            textPaint.setTextSize(Math.max(18f, t * 0.35f));
            canvas.drawText(valid ? "✓ جاهز" : "✗ مشغول", slot.centerX(), slot.centerY(), textPaint);
        }
    }

    private void drawBuilding(Canvas canvas, Building b, float t) {
        float left = gridToScreenX(b.gridX);
        float top = gridToScreenY(b.gridY);
        float right = left + b.type.gridWidth * t;
        float bottom = top + b.type.gridHeight * t;
        RectF rect = new RectF(left + 2f, top + 2f, right - 2f, bottom - 2f);

        buildingPaint.setColor(getColorForBuilding(b.type));
        canvas.drawRoundRect(rect, 10f * scaleFactor, 10f * scaleFactor, buildingPaint);

        boolean isSelected = selectedBuilding != null && selectedBuilding.id.equals(b.id);
        borderPaint.setColor(isSelected ? Color.YELLOW : Color.parseColor("#3E2723"));
        borderPaint.setStrokeWidth(isSelected ? 5f : 2.5f);
        canvas.drawRoundRect(rect, 10f * scaleFactor, 10f * scaleFactor, borderPaint);

        textPaint.setTextSize(Math.max(16f, t * 0.30f));
        canvas.drawText(b.type.arabicName, rect.centerX(), rect.centerY() - 4f, textPaint);

        textPaint.setTextSize(Math.max(15f, t * 0.26f));
        String info = "Lv." + b.level;
        if (b.isUpgrading()) {
            long sec = Math.max(1L, b.getRemainingUpgradeMillis() / 1000L);
            info = "⏳ " + sec + "ث";
        } else if (b.isProducer() && b.pendingResource >= 1.0) {
            badgePaint.setColor(Color.parseColor("#FFB300"));
            RectF badge = new RectF(rect.centerX() - 32f, top - 24f, rect.centerX() + 32f, top - 2f);
            canvas.drawRoundRect(badge, 8f, 8f, badgePaint);
            textPaint.setTextSize(15f);
            canvas.drawText("+" + (long) b.pendingResource, badge.centerX(), badge.centerY() + 5f, textPaint);
        }
        canvas.drawText(info, rect.centerX(), rect.centerY() + 18f, textPaint);
    }

    private int getColorForBuilding(Building.Type type) {
        switch (type) {
            case TOWN_HALL:
                return Color.parseColor("#D87A15");
            case GOLD_MINE:
            case GOLD_STORAGE:
                return Color.parseColor("#FBC02D");
            case ELIXIR_COLLECTOR:
            case ELIXIR_STORAGE:
                return Color.parseColor("#AB47BC");
            case DARK_ELIXIR_DRILL:
                return Color.parseColor("#37474F");
            case ARMY_CAMP:
                return Color.parseColor("#6D4C41");
            case CANNON:
                return Color.parseColor("#546E7A");
            default:
                return Color.GRAY;
        }
    }

    @Override
    public boolean onTouchEvent(MotionEvent event) {
        scaleDetector.onTouchEvent(event);

        float x = event.getX();
        float y = event.getY();

        switch (event.getActionMasked()) {
            case MotionEvent.ACTION_DOWN:
                lastTouchX = x;
                lastTouchY = y;
                downX = x;
                downY = y;
                isDragging = false;
                return true;

            case MotionEvent.ACTION_MOVE:
                float dx = x - lastTouchX;
                float dy = y - lastTouchY;
                if (Math.hypot(x - downX, y - downY) > 12f) {
                    isDragging = true;
                }
                if (isDragging && event.getPointerCount() == 1) {
                    panX += dx;
                    panY += dy;
                    invalidate();
                }
                lastTouchX = x;
                lastTouchY = y;
                return true;

            case MotionEvent.ACTION_UP:
                if (!isDragging) {
                    handleTap(x, y);
                }
                return true;
        }
        return super.onTouchEvent(event);
    }

    private void handleTap(float sx, float sy) {
        int gx = screenToGridX(sx);
        int gy = screenToGridY(sy);

        if (pendingPlacementType != null) {
            if (gx >= 0 && gy >= 0 && gx < GameData.GRID_SIZE && gy < GameData.GRID_SIZE) {
                pendingGridX = Math.min(gx, GameData.GRID_SIZE - pendingPlacementType.gridWidth);
                pendingGridY = Math.min(gy, GameData.GRID_SIZE - pendingPlacementType.gridHeight);
                invalidate();
            }
            return;
        }

        GameData data = GameData.getInstance(getContext());
        Building clicked = null;
        for (int i = data.buildings.size() - 1; i >= 0; i--) {
            Building b = data.buildings.get(i);
            if (gx >= b.gridX && gx < b.gridX + b.type.gridWidth &&
                gy >= b.gridY && gy < b.gridY + b.type.gridHeight) {
                clicked = b;
                break;
            }
        }

        selectedBuilding = clicked;
        invalidate();

        if (clicked != null && actionListener != null) {
            actionListener.onBuildingClicked(clicked);
        }
    }
}
