package pvz.model;

/** 卡片的名称、价格和冷却集中管理，界面与种植规则读取同一份数据。 */
public enum PlantType {
    PEASHOOTER("豌豆射手", Peashooter.COST, Peashooter.COOLDOWN),
    SUNFLOWER("向日葵", Sunflower.COST, Sunflower.COOLDOWN),
    CHERRY_BOMB("樱桃炸弹", CherryBomb.COST, CherryBomb.COOLDOWN),
    POTATO_MINE("土豆地雷", PotatoMine.COST, PotatoMine.COOLDOWN),
    WALL_NUT("坚果",WallNut.COST,WallNut.COOLDOWN),
    SNOW_PEA("寒冰射手", SnowPea.COST, SnowPea.COOLDOWN),
    CHOMPER("大嘴花",Chomper.COST,Chomper.COOLDOWN), REPEATER("双发射手",Repeater.COST,Repeater.COOLDOWN),
    TORCHWOOD("火炬树桩",Torchwood.COST,Torchwood.COOLDOWN), GATLING_PEA("机枪豌豆",GatlingPea.COST,GatlingPea.COOLDOWN),
    KERNEL_PULT("玉米投手",KernelPult.COST,KernelPult.COOLDOWN), MELON_PULT("西瓜投手",MelonPult.COST,MelonPult.COOLDOWN),
    WINTER_MELON("冰西瓜",WinterMelon.COST,WinterMelon.COOLDOWN), COB_CANNON("玉米加农炮",CobCannon.COST,CobCannon.COOLDOWN),
    MARIGOLD("金盏花",Marigold.COST,Marigold.COOLDOWN),SUN_SHROOM("阳光菇",SunShroom.COST,SunShroom.COOLDOWN),PUFF_SHROOM("小喷菇",PuffShroom.COST,PuffShroom.COOLDOWN),
    FUME_SHROOM("大喷菇",FumeShroom.COST,FumeShroom.COOLDOWN), GLOOM_SHROOM("忧郁菇",GloomShroom.COST,GloomShroom.COOLDOWN), COFFEE_BEAN("咖啡豆",CoffeeBean.COST,CoffeeBean.COOLDOWN),
    GRAVE_BUSTER("墓碑吞噬者",GraveBuster.COST,GraveBuster.COOLDOWN),
    ICE_SHROOM("寒冰菇",IceShroom.COST,IceShroom.COOLDOWN),
    PUMPKIN("南瓜头",Pumpkin.COST,Pumpkin.COOLDOWN),
    LILY_PAD("莲叶",LilyPad.COST,LilyPad.COOLDOWN),
    CATTAIL("猫尾草",Cattail.COST,Cattail.COOLDOWN),
    IMITATER("变身茄子",0,7.5),
    UMBRELLA_LEAF("叶子保护伞",UmbrellaLeaf.COST,UmbrellaLeaf.COOLDOWN),
    SQUASH("窝瓜",Squash.COST,Squash.COOLDOWN),
    TALL_NUT("高坚果",TallNut.COST,TallNut.COOLDOWN),
    DOOM_SHROOM("毁灭菇",DoomShroom.COST,DoomShroom.COOLDOWN),
    JALAPENO("火爆辣椒",Jalapeno.COST,Jalapeno.COOLDOWN),
    FLOWER_POT("花盆",25,7.5),
    MAGNET_SHROOM("磁力菇",100,7.5),
    CABBAGE_PULT("卷心菜投手",CabbagePult.COST,CabbagePult.COOLDOWN),
    GARLIC("大蒜",Garlic.COST,Garlic.COOLDOWN),
    TWIN_SUNFLOWER("双子向日葵",TwinSunflower.COST,TwinSunflower.COOLDOWN),
    SPIKEWEED("地刺",Spikeweed.COST,Spikeweed.COOLDOWN),
    SPIKEROCK("地刺王",125,50), CACTUS("仙人掌",125,7.5),
    THREEPEATER("三线射手",325,7.5),STARFRUIT("杨桃",125,7.5);

    private final String name;
    private final int cost;
    private final double cooldown;

    PlantType(String name, int cost, double cooldown) {
        this.name = name;
        this.cost = cost;
        this.cooldown = cooldown;
    }
    public String getName() { return name; }
    public int getCost() { return cost; }
    public double getCooldown() { return cooldown; }
    public boolean canBeImitated(){return this!=IMITATER && upgradeBase()==null;}
    public boolean isMushroom(){return this==SUN_SHROOM || this==PUFF_SHROOM || this==FUME_SHROOM || this==GLOOM_SHROOM || this==ICE_SHROOM || this==DOOM_SHROOM || this==MAGNET_SHROOM;}
    public PlantType upgradeBase(){return switch(this){
        case CATTAIL -> LILY_PAD;
        case GATLING_PEA -> REPEATER;
        case WINTER_MELON -> MELON_PULT;
        case COB_CANNON -> KERNEL_PULT;
        case GLOOM_SHROOM -> FUME_SHROOM;
        case TWIN_SUNFLOWER -> SUNFLOWER;
        case SPIKEROCK -> SPIKEWEED;
        default -> null;
    };}
    public Plant create(int row, int col) {
        return switch (this) {
            case TALL_NUT -> new TallNut(row,col);
            case UMBRELLA_LEAF -> new UmbrellaLeaf(row,col);
            case SQUASH -> new Squash(row,col);
            case IMITATER -> new Imitater(row,col,PEASHOOTER);
            case CATTAIL -> new Cattail(row,col);
            case PEASHOOTER -> new Peashooter(row, col);
            case SUNFLOWER -> new Sunflower(row, col);
            case CHERRY_BOMB -> new CherryBomb(row, col);
            case POTATO_MINE -> new PotatoMine(row, col);
            case WALL_NUT -> new WallNut(row,col);
            case SNOW_PEA -> new SnowPea(row,col);
            case CHOMPER -> new Chomper(row,col);
            case REPEATER -> new Repeater(row,col);
            case TORCHWOOD -> new Torchwood(row,col);
            case GATLING_PEA -> new GatlingPea(row,col);
            case KERNEL_PULT -> new KernelPult(row,col);
            case MELON_PULT -> new MelonPult(row,col);
            case WINTER_MELON -> new WinterMelon(row,col);
            case COB_CANNON -> new CobCannon(row,col);
            case MARIGOLD -> new Marigold(row,col);
            case SUN_SHROOM -> new SunShroom(row,col);
            case PUFF_SHROOM -> new PuffShroom(row,col);
            case FUME_SHROOM -> new FumeShroom(row,col);
            case GLOOM_SHROOM -> new GloomShroom(row,col);
            case COFFEE_BEAN -> new CoffeeBean(row,col);
            case GRAVE_BUSTER -> new GraveBuster(row,col);
            case ICE_SHROOM -> new IceShroom(row,col);
            case DOOM_SHROOM -> new DoomShroom(row,col);
            case JALAPENO -> new Jalapeno(row,col);
            case PUMPKIN -> new Pumpkin(row,col);
            case LILY_PAD -> new LilyPad(row,col);
            case FLOWER_POT -> new FlowerPot(row,col);
            case MAGNET_SHROOM -> new MagnetShroom(row,col);
            case CABBAGE_PULT -> new CabbagePult(row,col);
            case GARLIC -> new Garlic(row,col);
            case TWIN_SUNFLOWER -> new TwinSunflower(row,col);
            case SPIKEWEED -> new Spikeweed(row,col);
            case SPIKEROCK -> new Spikerock(row,col);
            case CACTUS -> new Cactus(row,col);
            case THREEPEATER -> new Threepeater(row,col);
            case STARFRUIT -> new Starfruit(row,col);
        };
    }
}
