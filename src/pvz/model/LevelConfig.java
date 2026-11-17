package pvz.model;

import java.util.List;

/** 关卡只描述规则差异；移动、射击、碰撞仍复用同一个GameModel。行号从0开始。 */
public enum LevelConfig {
    FIRST(1, 2, 1, false, false, new int[]{6}, List.of(PlantType.PEASHOOTER), PlantType.SUNFLOWER),
    SECOND(2, 1, 3, false, true, new int[]{3, 13},
            List.of(PlantType.PEASHOOTER, PlantType.SUNFLOWER), PlantType.CHERRY_BOMB),
    THIRD(3, 0, 5, true, true, new int[]{5, 25},
            List.of(PlantType.PEASHOOTER, PlantType.SUNFLOWER, PlantType.CHERRY_BOMB), PlantType.POTATO_MINE),
    FOURTH(4, 0, 5, true, true, new int[]{6, 10, 20},
            List.of(PlantType.PEASHOOTER, PlantType.SUNFLOWER, PlantType.CHERRY_BOMB, PlantType.POTATO_MINE), PlantType.WALL_NUT),
    FIFTH(5,0,5,true,true,new int[]{6,10,20},
            List.of(PlantType.PEASHOOTER,PlantType.SUNFLOWER,PlantType.CHERRY_BOMB,PlantType.POTATO_MINE,PlantType.WALL_NUT),PlantType.SNOW_PEA),
    SIXTH(6,0,5,true,true,new int[]{6,10,12,14},
            List.of(PlantType.PEASHOOTER,PlantType.SUNFLOWER,PlantType.CHERRY_BOMB,PlantType.POTATO_MINE,PlantType.WALL_NUT,PlantType.SNOW_PEA),PlantType.CHOMPER),
    SEVENTH(7,0,5,true,true,new int[]{8,12,14,16},
            List.of(PlantType.PEASHOOTER,PlantType.SUNFLOWER,PlantType.CHERRY_BOMB,PlantType.POTATO_MINE,PlantType.WALL_NUT,PlantType.SNOW_PEA,PlantType.CHOMPER),PlantType.REPEATER),
    EIGHTH(8,0,5,true,true,new int[]{8,10,12,14,16},
            List.of(PlantType.PEASHOOTER,PlantType.SUNFLOWER,PlantType.CHERRY_BOMB,PlantType.POTATO_MINE,PlantType.WALL_NUT,PlantType.SNOW_PEA,PlantType.CHOMPER,PlantType.REPEATER),PlantType.SUN_SHROOM),
    NINTH(9,0,5,true,true,new int[]{5,8,12},
            List.of(PlantType.PEASHOOTER,PlantType.SUNFLOWER,PlantType.CHERRY_BOMB,PlantType.POTATO_MINE,PlantType.WALL_NUT,PlantType.SNOW_PEA,PlantType.CHOMPER,PlantType.REPEATER,PlantType.SUN_SHROOM),PlantType.PUFF_SHROOM),
    TENTH(10,0,5,true,true,new int[]{6,10,14},
            List.of(PlantType.PEASHOOTER,PlantType.SUNFLOWER,PlantType.CHERRY_BOMB,PlantType.POTATO_MINE,PlantType.WALL_NUT,PlantType.SNOW_PEA,PlantType.CHOMPER,PlantType.REPEATER,PlantType.SUN_SHROOM,PlantType.PUFF_SHROOM),PlantType.FUME_SHROOM),
    ELEVENTH(11,0,5,true,true,new int[]{7,9,10,13},
            List.of(PlantType.PEASHOOTER,PlantType.SUNFLOWER,PlantType.CHERRY_BOMB,PlantType.POTATO_MINE,PlantType.WALL_NUT,PlantType.SNOW_PEA,PlantType.CHOMPER,PlantType.REPEATER,PlantType.SUN_SHROOM,PlantType.PUFF_SHROOM,PlantType.FUME_SHROOM),PlantType.GRAVE_BUSTER),
    TWELFTH(12,0,5,true,true,new int[]{8,10,12,15},
            List.of(PlantType.PEASHOOTER,PlantType.SUNFLOWER,PlantType.CHERRY_BOMB,PlantType.POTATO_MINE,PlantType.WALL_NUT,PlantType.SNOW_PEA,PlantType.CHOMPER,PlantType.REPEATER,PlantType.SUN_SHROOM,PlantType.PUFF_SHROOM,PlantType.FUME_SHROOM,PlantType.GRAVE_BUSTER),PlantType.ICE_SHROOM),
    THIRTEENTH(13,0,5,true,true,new int[]{9,9,10,11,14},
            List.of(PlantType.PEASHOOTER,PlantType.SUNFLOWER,PlantType.CHERRY_BOMB,PlantType.POTATO_MINE,PlantType.WALL_NUT,PlantType.SNOW_PEA,PlantType.CHOMPER,PlantType.REPEATER,PlantType.SUN_SHROOM,PlantType.PUFF_SHROOM,PlantType.FUME_SHROOM,PlantType.GRAVE_BUSTER,PlantType.ICE_SHROOM),PlantType.DOOM_SHROOM),
    FOURTEENTH(14,0,5,true,true,new int[]{10,10,11,12,14},
            List.of(PlantType.PEASHOOTER,PlantType.SUNFLOWER,PlantType.CHERRY_BOMB,PlantType.POTATO_MINE,PlantType.WALL_NUT,PlantType.SNOW_PEA,PlantType.CHOMPER,PlantType.REPEATER,PlantType.SUN_SHROOM,PlantType.PUFF_SHROOM,PlantType.FUME_SHROOM,PlantType.GRAVE_BUSTER,PlantType.ICE_SHROOM,PlantType.DOOM_SHROOM),null);

    private final int number, firstRow, rowCount;
    private final boolean cones;
    private final boolean mowers;
    private final PlantType reward;
    private final int[] counts;
    private final List<PlantType> plants;
    LevelConfig(int number, int firstRow, int rowCount, boolean cones, boolean mowers,
                int[] counts, List<PlantType> plants, PlantType reward) {
        this.number = number;this.firstRow = firstRow;this.rowCount = rowCount;
        this.cones = cones;this.counts = counts;this.plants = plants;
        this.mowers = mowers;this.reward = reward;
    }
    public int getNumber() { return number; }
    public String getName() { return isNight()?"2-"+(number-8):"1-" + number; }
    public boolean isNight(){return number>=9;}
    public List<PlantType> getDefaultDeck(){return switch(this){
        case FOURTEENTH -> List.of(PlantType.PEASHOOTER,PlantType.SUN_SHROOM,PlantType.PUFF_SHROOM,PlantType.FUME_SHROOM,PlantType.CHERRY_BOMB,PlantType.GRAVE_BUSTER,PlantType.WALL_NUT,PlantType.DOOM_SHROOM);
        case THIRTEENTH -> List.of(PlantType.PEASHOOTER,PlantType.SUN_SHROOM,PlantType.PUFF_SHROOM,PlantType.FUME_SHROOM,PlantType.CHOMPER,PlantType.CHERRY_BOMB,PlantType.GRAVE_BUSTER,PlantType.ICE_SHROOM);
        case TWELFTH -> List.of(PlantType.PEASHOOTER,PlantType.SUN_SHROOM,PlantType.PUFF_SHROOM,PlantType.FUME_SHROOM,PlantType.CHOMPER,PlantType.WALL_NUT,PlantType.CHERRY_BOMB,PlantType.GRAVE_BUSTER);
        case ELEVENTH -> List.of(PlantType.PEASHOOTER,PlantType.SUN_SHROOM,PlantType.PUFF_SHROOM,PlantType.FUME_SHROOM,PlantType.POTATO_MINE,PlantType.WALL_NUT,PlantType.CHERRY_BOMB,PlantType.REPEATER);
        case TENTH -> List.of(PlantType.PEASHOOTER,PlantType.SUN_SHROOM,PlantType.PUFF_SHROOM,PlantType.CHERRY_BOMB,PlantType.POTATO_MINE,PlantType.WALL_NUT,PlantType.SNOW_PEA,PlantType.REPEATER);
        case NINTH -> plants.stream().map(p->p==PlantType.SUNFLOWER?PlantType.SUN_SHROOM:p).distinct().limit(8).toList();
        default -> plants;
    };}
    public int getFirstRow() { return firstRow; }
    public int getRowCount() { return rowCount; }
    public boolean hasConeheads() { return cones; }
    public boolean hasPoleVaulters() { return number>=4 && (!isNight() || number>=10); }
    public boolean hasBucketheads(){return number>=5 && (!isNight() || number>=11);}
    public boolean hasScreenDoors(){return number>=11 || !isNight() && number>=6;}
    public boolean hasAdvancedZombies(){return hasFootballZombies();}
    public boolean hasFootballZombies(){return number>=7 && (!isNight() || number>=12);}
    public boolean hasNewspaperZombies(){return number>=8 && (!isNight() || number>=13);}
    public boolean hasMowers() { return mowers; }
    public boolean hasHugeWaves() { return counts.length > 1; }
    /** 首项是前奏，后面的每项才是一面旗帜领队的大波，最多四波。 */
    public int getHugeWaveCount() { return counts.length-1; }
    public PlantType getReward() { return reward; }
    public List<PlantType> getRewards(){return reward==null?List.of():List.of(reward);}
    public LevelConfig next() { return number < values().length ? values()[number] : null; }
    public boolean isRowActive(int row) { return row >= firstRow && row < firstRow + rowCount; }
    public List<PlantType> getPlants() { return plants; }
    public int[] getWaveCounts() { return counts.clone(); }
}
