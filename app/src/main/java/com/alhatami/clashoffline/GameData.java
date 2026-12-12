package com.alhatami.clashoffline;

import android.content.Context;
import android.content.SharedPreferences;

import org.json.JSONArray;
import org.json.JSONException;
import org.json.JSONObject;

import java.util.ArrayList;
import java.util.HashMap;
import java.util.List;
import java.util.Map;
import java.util.Random;
import java.util.UUID;

public class GameData {

    private static final String PREFS_NAME = "clash_offline_prefs_v1";
    private static final String KEY_STATE_JSON = "game_state_json";

    public static final int GRID_SIZE = 24;
    public static final int INITIAL_RESOURCE_GIFT = 5000;

    private static GameData instance;

    public String playerId;
    public String playerName;
    public boolean googleLinked;
    public String googleEmail;

    public long gold;
    public long elixir;
    public long darkElixir;
    public long gems;
    public long shaddat;

    public int totalBuilders;
    public long lastTickMillis;

    public List<Building> buildings = new ArrayList<>();
    public Map<Troop.Kind, Integer> trainedTroops = new HashMap<>();

    private GameData() {
        resetToNewPlayer();
    }

    public static synchronized GameData getInstance(Context context) {
        if (instance == null) {
            instance = new GameData();
            instance.load(context.getApplicationContext());
        }
        instance.updateProductionAndTimers(System.currentTimeMillis());
        return instance;
    }

    public void resetToNewPlayer() {
        Random random = new Random();
        int numId = 10000000 + random.nextInt(89999999);
        this.playerId = String.valueOf(numId);
        this.playerName = "";
        this.googleLinked = false;
        this.googleEmail = "";

        this.gold = INITIAL_RESOURCE_GIFT;
        this.elixir = INITIAL_RESOURCE_GIFT;
        this.darkElixir = INITIAL_RESOURCE_GIFT;
        this.gems = INITIAL_RESOURCE_GIFT;
        this.shaddat = INITIAL_RESOURCE_GIFT;

        this.totalBuilders = 2;
        this.lastTickMillis = System.currentTimeMillis();

        buildings.clear();
        buildings.add(new Building("b_th_1", Building.Type.TOWN_HALL, 10, 10, 1));
        buildings.add(new Building("b_gm_1", Building.Type.GOLD_MINE, 7, 10, 1));
        buildings.add(new Building("b_ec_1", Building.Type.ELIXIR_COLLECTOR, 10, 7, 1));
        buildings.add(new Building("b_ded_1", Building.Type.DARK_ELIXIR_DRILL, 13, 10, 1));
        buildings.add(new Building("b_ac_1", Building.Type.ARMY_CAMP, 10, 13, 1));
        buildings.add(new Building("b_cn_1", Building.Type.CANNON, 8, 8, 1));

        trainedTroops.clear();
        for (Troop.Kind k : Troop.Kind.values()) {
            trainedTroops.put(k, 0);
        }
        trainedTroops.put(Troop.Kind.BARBARIAN, 20);
    }

    public long getMaxGoldStorage() {
        long cap = 10000;
        for (Building b : buildings) {
            if (b.type == Building.Type.GOLD_STORAGE || b.type == Building.Type.TOWN_HALL) {
                cap += b.getStorageCapacityBonus();
            }
        }
        return cap;
    }

    public long getMaxElixirStorage() {
        long cap = 10000;
        for (Building b : buildings) {
            if (b.type == Building.Type.ELIXIR_STORAGE || b.type == Building.Type.TOWN_HALL) {
                cap += b.getStorageCapacityBonus();
            }
        }
        return cap;
    }

    public long getMaxDarkElixirStorage() {
        long cap = 10000;
        for (Building b : buildings) {
            if (b.type == Building.Type.DARK_ELIXIR_DRILL || b.type == Building.Type.TOWN_HALL) {
                cap += b.getStorageCapacityBonus();
            }
        }
        return cap;
    }

    public int getUsedHousingSpace() {
        int used = 0;
        for (Map.Entry<Troop.Kind, Integer> entry : trainedTroops.entrySet()) {
            int count = entry.getValue() != null ? entry.getValue() : 0;
            used += count * entry.getKey().housingSpace;
        }
        return used;
    }

    public int getTotalHousingCapacity() {
        int cap = 0;
        for (Building b : buildings) {
            if (b.type == Building.Type.ARMY_CAMP) {
                cap += b.getArmyCapacityBonus();
            }
        }
        return Math.max(20, cap);
    }

    public int getBusyBuildersCount() {
        int busy = 0;
        long now = System.currentTimeMillis();
        for (Building b : buildings) {
            if (b.upgradeEndTimeMillis > now) {
                busy++;
            }
        }
        return busy;
    }

    public int getAvailableBuildersCount() {
        return Math.max(0, totalBuilders - getBusyBuildersCount());
    }

    public synchronized void updateProductionAndTimers(long nowMillis) {
        if (lastTickMillis <= 0L) {
            lastTickMillis = nowMillis;
        }
        double elapsedSec = Math.max(0.0, (nowMillis - lastTickMillis) / 1000.0);

        for (Building b : buildings) {
            b.finishUpgradeIfReady();
            if (b.isProducer()) {
                double prod = b.getProductionPerSecond() * elapsedSec;
                b.pendingResource += prod;
            }
        }
        lastTickMillis = nowMillis;
    }

    public long collectBuildingResources(Building b) {
        if (b == null || !b.isProducer()) return 0L;
        updateProductionAndTimers(System.currentTimeMillis());
        long whole = (long) Math.floor(b.pendingResource);
        if (whole <= 0L) return 0L;

        b.pendingResource -= whole;
        if (b.type == Building.Type.GOLD_MINE) {
            long before = gold;
            gold = Math.min(getMaxGoldStorage(), gold + whole);
            return gold - before;
        } else if (b.type == Building.Type.ELIXIR_COLLECTOR) {
            long before = elixir;
            elixir = Math.min(getMaxElixirStorage(), elixir + whole);
            return elixir - before;
        } else if (b.type == Building.Type.DARK_ELIXIR_DRILL) {
            long before = darkElixir;
            darkElixir = Math.min(getMaxDarkElixirStorage(), darkElixir + whole);
            return darkElixir - before;
        }
        return 0L;
    }

    public boolean canPlaceBuilding(Building.Type type, int gx, int gy, String ignoreBuildingId) {
        if (gx < 0 || gy < 0 || gx + type.gridWidth > GRID_SIZE || gy + type.gridHeight > GRID_SIZE) {
            return false;
        }
        for (Building other : buildings) {
            if (ignoreBuildingId != null && ignoreBuildingId.equals(other.id)) continue;
            boolean overlapX = gx < other.gridX + other.type.gridWidth && gx + type.gridWidth > other.gridX;
            boolean overlapY = gy < other.gridY + other.type.gridHeight && gy + type.gridHeight > other.gridY;
            if (overlapX && overlapY) {
                return false;
            }
        }
        return true;
    }

    public boolean placeNewBuilding(Context context, Building.Type type, int gx, int gy) {
        if (!canPlaceBuilding(type, gx, gy, null)) return false;
        if (getAvailableBuildersCount() <= 0) return false;

        int cost = type.baseCost;
        if ("GOLD".equals(type.costResource)) {
            if (gold < cost) return false;
            gold -= cost;
        } else {
            if (elixir < cost) return false;
            elixir -= cost;
        }

        Building created = new Building("b_" + UUID.randomUUID().toString().substring(0, 8), type, gx, gy, 1);
        created.upgradeEndTimeMillis = System.currentTimeMillis() + type.baseUpgradeSeconds * 1000L;
        buildings.add(created);
        save(context);
        return true;
    }

    public boolean startUpgradeBuilding(Context context, Building b) {
        if (b == null || b.isUpgrading()) return false;
        if (getAvailableBuildersCount() <= 0) return false;

        int cost = b.getUpgradeCost();
        if ("GOLD".equals(b.type.costResource)) {
            if (gold < cost) return false;
            gold -= cost;
        } else {
            if (elixir < cost) return false;
            elixir -= cost;
        }
        b.upgradeEndTimeMillis = System.currentTimeMillis() + b.getUpgradeDurationMillis();
        save(context);
        return true;
    }

    public boolean speedUpUpgradeWithGems(Context context, Building b) {
        if (b == null || !b.isUpgrading()) return false;
        int gemCost = b.getGemSkipCost();
        if (gems < gemCost) return false;
        gems -= gemCost;
        b.instantFinishUpgrade();
        save(context);
        return true;
    }

    public boolean trainTroop(Context context, Troop.Kind kind) {
        if (getUsedHousingSpace() + kind.housingSpace > getTotalHousingCapacity()) return false;
        if (elixir < kind.elixirCost) return false;
        elixir -= kind.elixirCost;
        int current = trainedTroops.containsKey(kind) ? trainedTroops.get(kind) : 0;
        trainedTroops.put(kind, current + 1);
        save(context);
        return true;
    }

    public void addShaddat(Context context, long amount) {
        if (amount <= 0L) return;
        shaddat += amount;
        save(context);
    }

    public void save(Context context) {
        if (context == null) return;
        try {
            JSONObject root = new JSONObject();
            root.put("playerId", playerId);
            root.put("playerName", playerName);
            root.put("googleLinked", googleLinked);
            root.put("googleEmail", googleEmail);
            root.put("gold", gold);
            root.put("elixir", elixir);
            root.put("darkElixir", darkElixir);
            root.put("gems", gems);
            root.put("shaddat", shaddat);
            root.put("totalBuilders", totalBuilders);
            root.put("lastTickMillis", lastTickMillis);

            JSONArray bArr = new JSONArray();
            for (Building b : buildings) {
                JSONObject bo = new JSONObject();
                bo.put("id", b.id);
                bo.put("type", b.type.name());
                bo.put("gridX", b.gridX);
                bo.put("gridY", b.gridY);
                bo.put("level", b.level);
                bo.put("hp", b.hp);
                bo.put("maxHp", b.maxHp);
                bo.put("upgradeEndTimeMillis", b.upgradeEndTimeMillis);
                bo.put("lastCollectTimeMillis", b.lastCollectTimeMillis);
                bo.put("pendingResource", b.pendingResource);
                bArr.put(bo);
            }
            root.put("buildings", bArr);

            JSONObject tObj = new JSONObject();
            for (Troop.Kind k : Troop.Kind.values()) {
                int val = trainedTroops.containsKey(k) ? trainedTroops.get(k) : 0;
                tObj.put(k.name(), val);
            }
            root.put("troops", tObj);

            SharedPreferences prefs = context.getApplicationContext().getSharedPreferences(PREFS_NAME, Context.MODE_PRIVATE);
            prefs.edit().putString(KEY_STATE_JSON, root.toString()).apply();
        } catch (JSONException ignored) {
        }
    }

    public void load(Context context) {
        if (context == null) return;
        SharedPreferences prefs = context.getApplicationContext().getSharedPreferences(PREFS_NAME, Context.MODE_PRIVATE);
        String jsonStr = prefs.getString(KEY_STATE_JSON, null);
        if (jsonStr == null || jsonStr.isEmpty()) {
            resetToNewPlayer();
            save(context);
            return;
        }
        try {
            JSONObject root = new JSONObject(jsonStr);
            this.playerId = root.optString("playerId", this.playerId);
            this.playerName = root.optString("playerName", "");
            this.googleLinked = root.optBoolean("googleLinked", false);
            this.googleEmail = root.optString("googleEmail", "");

            this.gold = root.optLong("gold", INITIAL_RESOURCE_GIFT);
            this.elixir = root.optLong("elixir", INITIAL_RESOURCE_GIFT);
            this.darkElixir = root.optLong("darkElixir", INITIAL_RESOURCE_GIFT);
            this.gems = root.optLong("gems", INITIAL_RESOURCE_GIFT);
            this.shaddat = root.optLong("shaddat", INITIAL_RESOURCE_GIFT);
            this.totalBuilders = root.optInt("totalBuilders", 2);
            this.lastTickMillis = root.optLong("lastTickMillis", System.currentTimeMillis());

            JSONArray bArr = root.optJSONArray("buildings");
            if (bArr != null && bArr.length() > 0) {
                buildings.clear();
                for (int i = 0; i < bArr.length(); i++) {
                    JSONObject bo = bArr.getJSONObject(i);
                    Building.Type type = Building.Type.valueOf(bo.optString("type", Building.Type.TOWN_HALL.name()));
                    Building b = new Building(
                            bo.optString("id", "b_" + i),
                            type,
                            bo.optInt("gridX", 10),
                            bo.optInt("gridY", 10),
                            bo.optInt("level", 1)
                    );
                    b.hp = bo.optInt("hp", b.maxHp);
                    b.maxHp = bo.optInt("maxHp", b.maxHp);
                    b.upgradeEndTimeMillis = bo.optLong("upgradeEndTimeMillis", 0L);
                    b.lastCollectTimeMillis = bo.optLong("lastCollectTimeMillis", System.currentTimeMillis());
                    b.pendingResource = bo.optDouble("pendingResource", 0.0);
                    buildings.add(b);
                }
            }

            JSONObject tObj = root.optJSONObject("troops");
            trainedTroops.clear();
            for (Troop.Kind k : Troop.Kind.values()) {
                trainedTroops.put(k, tObj != null ? tObj.optInt(k.name(), 0) : 0);
            }
        } catch (Exception e) {
            resetToNewPlayer();
            save(context);
        }
    }
}
