package pvz.ui;

import java.util.List;
import pvz.model.GameModel;
import pvz.model.PlantType;

/** 数字键的输入与卡槽上的标记共用一个映射，旧键位可用 -Dpvz.controls.classic=true 启用。 */
enum BattleKeys {
    SLOTS, CLASSIC;

    static final BattleKeys ACTIVE = Boolean.getBoolean("pvz.controls.classic") ? CLASSIC : SLOTS;
    static final String DIGITS = "1234567890";
    private static final String[] LABELS = DIGITS.split("");
    static final int SHOVEL = -2;
    private static final PlantType[] CLASSIC_CARDS = {
        PlantType.PEASHOOTER, PlantType.SUNFLOWER, null, PlantType.CHERRY_BOMB, PlantType.POTATO_MINE,
        PlantType.WALL_NUT, PlantType.SNOW_PEA, PlantType.CHOMPER, PlantType.REPEATER
    };

    int slot(GameModel model, int index) {
        List<PlantType> bank = model.getBankPlants();
        if (index < 0 || index >= DIGITS.length()) { return -1; }
        if (this == SLOTS || index == 9) { return index < bank.size() ? index : -1; }
        if (index == 2) { return SHOVEL; }
        PlantType card = index == 1 && model.isNight() && bank.contains(PlantType.SUN_SHROOM)
                ? PlantType.SUN_SHROOM : CLASSIC_CARDS[index];
        return bank.indexOf(card);
    }

    String range(int count) {
        if (count <= 0) { return ""; }
        if (this == CLASSIC) { return "数字键"; }
        if (count == 1) { return "1"; }
        return count >= DIGITS.length() ? "1–9 / 0" : "1–" + count;
    }

    String label(GameModel model, int slot) {
        if (slot < 0 || slot >= DIGITS.length()) { return ""; }
        if (this == SLOTS || slot == 9) { return LABELS[slot]; }
        for (int i = 0; i < CLASSIC_CARDS.length; i++) {
            if (slot(model, i) == slot) { return LABELS[i]; }
        }
        return "";
    }
}
