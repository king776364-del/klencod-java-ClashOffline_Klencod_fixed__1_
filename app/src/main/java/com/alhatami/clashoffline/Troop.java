package com.alhatami.clashoffline;

public class Troop {

    public enum Kind {
        BARBARIAN("بربري", 120, 18, 1, 50, 2.2f),
        ARCHER("رامية سهام", 85, 22, 1, 75, 2.5f),
        GIANT("عملاق", 450, 35, 5, 250, 1.5f);

        public final String arabicName;
        public final int baseHp;
        public final int baseDamage;
        public final int housingSpace;
        public final int elixirCost;
        public final float speedTilesPerSec;

        Kind(String arabicName, int baseHp, int baseDamage, int housingSpace, int elixirCost, float speedTilesPerSec) {
            this.arabicName = arabicName;
            this.baseHp = baseHp;
            this.baseDamage = baseDamage;
            this.housingSpace = housingSpace;
            this.elixirCost = elixirCost;
            this.speedTilesPerSec = speedTilesPerSec;
        }
    }

    public Kind kind;
    public int level;
    public float x;
    public float y;
    public int hp;
    public int maxHp;
    public int damage;
    public long lastAttackMillis;

    public Troop(Kind kind, int level, float x, float y) {
        this.kind = kind;
        this.level = Math.max(1, level);
        this.x = x;
        this.y = y;
        this.maxHp = kind.baseHp + (this.level - 1) * 30;
        this.hp = this.maxHp;
        this.damage = kind.baseDamage + (this.level - 1) * 6;
        this.lastAttackMillis = 0L;
    }

    public boolean isAlive() {
        return hp > 0;
    }
}
