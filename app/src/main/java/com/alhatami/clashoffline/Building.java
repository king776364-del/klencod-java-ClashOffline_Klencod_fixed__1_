package com.alhatami.clashoffline;

public class Building {

    public enum Type {
        TOWN_HALL("قاعة المدينة", 3, 3, "GOLD", 500, 15),
        GOLD_MINE("منجم ذهب", 2, 2, "ELIXIR", 250, 10),
        ELIXIR_COLLECTOR("مجمع إكسير بنفسجي", 2, 2, "GOLD", 250, 10),
        DARK_ELIXIR_DRILL("مثقاب إكسير أسود", 2, 2, "ELIXIR", 600, 20),
        GOLD_STORAGE("مخزن ذهب", 2, 2, "ELIXIR", 300, 10),
        ELIXIR_STORAGE("مخزن إكسير بنفسجي", 2, 2, "GOLD", 300, 10),
        ARMY_CAMP("معسكر الجيش", 3, 3, "ELIXIR", 400, 12),
        CANNON("مدفع دفاعي", 2, 2, "GOLD", 350, 12);

        public final String arabicName;
        public final int gridWidth;
        public final int gridHeight;
        public final String costResource;
        public final int baseCost;
        public final int baseUpgradeSeconds;

        Type(String arabicName, int gridWidth, int gridHeight, String costResource, int baseCost, int baseUpgradeSeconds) {
            this.arabicName = arabicName;
            this.gridWidth = gridWidth;
            this.gridHeight = gridHeight;
            this.costResource = costResource;
            this.baseCost = baseCost;
            this.baseUpgradeSeconds = baseUpgradeSeconds;
        }
    }

    public String id;
    public Type type;
    public int gridX;
    public int gridY;
    public int level;
    public int hp;
    public int maxHp;
    public long upgradeEndTimeMillis;
    public long lastCollectTimeMillis;
    public double pendingResource;

    public Building(String id, Type type, int gridX, int gridY, int level) {
        this.id = id;
        this.type = type;
        this.gridX = gridX;
        this.gridY = gridY;
        this.level = Math.max(1, level);
        this.maxHp = calculateMaxHp(this.type, this.level);
        this.hp = this.maxHp;
        this.upgradeEndTimeMillis = 0L;
        this.lastCollectTimeMillis = System.currentTimeMillis();
        this.pendingResource = 0.0;
    }

    public static int calculateMaxHp(Type type, int level) {
        int base = (type == Type.TOWN_HALL) ? 800 : 350;
        return base + (level - 1) * 180;
    }

    public int getUpgradeCost() {
        return type.baseCost * level;
    }

    public long getUpgradeDurationMillis() {
        return (long) (type.baseUpgradeSeconds + (level - 1) * 10) * 1000L;
    }

    public int getGemSkipCost() {
        long remSeconds = Math.max(1L, getRemainingUpgradeMillis() / 1000L);
        return Math.max(1, (int) Math.ceil(remSeconds / 10.0));
    }

    public boolean isUpgrading() {
        return upgradeEndTimeMillis > System.currentTimeMillis();
    }

    public long getRemainingUpgradeMillis() {
        long diff = upgradeEndTimeMillis - System.currentTimeMillis();
        return Math.max(0L, diff);
    }

    public boolean finishUpgradeIfReady() {
        if (upgradeEndTimeMillis > 0L && System.currentTimeMillis() >= upgradeEndTimeMillis) {
            upgradeEndTimeMillis = 0L;
            level += 1;
            maxHp = calculateMaxHp(type, level);
            hp = maxHp;
            return true;
        }
        return false;
    }

    public void instantFinishUpgrade() {
        upgradeEndTimeMillis = 0L;
        level += 1;
        maxHp = calculateMaxHp(type, level);
        hp = maxHp;
    }

    public boolean isProducer() {
        return type == Type.GOLD_MINE || type == Type.ELIXIR_COLLECTOR || type == Type.DARK_ELIXIR_DRILL;
    }

    public double getProductionPerSecond() {
        if (!isProducer()) return 0.0;
        if (type == Type.DARK_ELIXIR_DRILL) {
            return 0.5 + (level - 1) * 0.35;
        }
        return 2.0 + (level - 1) * 1.5;
    }

    public int getStorageCapacityBonus() {
        if (type == Type.GOLD_STORAGE || type == Type.ELIXIR_STORAGE) {
            return 5000 + (level - 1) * 3000;
        }
        if (type == Type.TOWN_HALL) {
            return 3000 + (level - 1) * 2000;
        }
        return 0;
    }

    public int getArmyCapacityBonus() {
        if (type == Type.ARMY_CAMP) {
            return 20 + (level - 1) * 10;
        }
        return 0;
    }

    public int getAttackDamage() {
        if (type == Type.CANNON) {
            return 25 + (level - 1) * 15;
        }
        return 0;
    }
}
