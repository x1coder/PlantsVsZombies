package pvz.model;

/** 按初代 PC 版的格子原点和骨骼连接点定位植物，补偿现有图集的裁边与缩放。 */
public final class PlantPlacement {
    public static final int LAWN_SOURCE_LEFT = 190, LAWN_SOURCE_WIDTH = 845;
    public static final int LAWN_SOURCE_TOP = 85, LAWN_SOURCE_BOTTOM = 575;
    // 初代正常对局只显示背景的220..1020，右侧木围栏属于开场巡视区域。
    public static final int POOL_SOURCE_LEFT = 220, POOL_SOURCE_WIDTH = 800;
    // 右看时展示原背景最右侧的街道；木围栏在1020..1150，候场身体不能站在围栏上。
    public static final int POOL_PREVIEW_SOURCE_LEFT=600,POOL_STREET_SOURCE_LEFT=1160;
    public static final int POOL_SOURCE_TOP = 85, POOL_SOURCE_NEAR = 263, POOL_SOURCE_FAR = 448;
    public static final int BACKGROUND_HEIGHT = 600;
    public static final int LAWN_VIEW_LEFT = 96, POOL_VIEW_LEFT = 58;
    public static final int VIEW_WIDTH = 1160;
    public static final double LAWN_VIEW_SCALE_X = 80.0*VIEW_WIDTH/(LAWN_SOURCE_WIDTH*GameConfig.CELL_WIDTH);
    public static final double POOL_VIEW_SCALE_X = 80.0*VIEW_WIDTH/(POOL_SOURCE_WIDTH*GameConfig.CELL_WIDTH);
    public static final double POOL_VIEW_SCALE = 1.09;
    public static final int ROOF_LEFT=40,ROOF_CELL_WIDTH=80,ROOF_ROW_HEIGHT=85;

    // 原版格子原点为 (40, 80)，背景横向平移 -220 像素。
    private static final int ORIGINAL_BACKGROUND_X = 260;
    private static final int ORIGINAL_TOP = 80;
    private static final int ORIGINAL_COLUMN_WIDTH = 80;

    private PlantPlacement() { }
    public static double poolWorldX(double backgroundX){
        return ((backgroundX-POOL_SOURCE_LEFT)*VIEW_WIDTH/POOL_SOURCE_WIDTH-POOL_VIEW_LEFT)/POOL_VIEW_SCALE_X;
    }

    public static double roofX(double worldX){
        return ROOF_LEFT+worldX*ROOF_CELL_WIDTH/GameConfig.CELL_WIDTH;
    }
    public static double roofWorldX(double screenX){
        return (screenX-ROOF_LEFT)*GameConfig.CELL_WIDTH/ROOF_CELL_WIDTH;
    }
    public static double roofY(double worldX,double worldY){return 70+worldY*85/GameConfig.CELL_HEIGHT+Math.max(0,(440-roofX(worldX))/4);}
    public static double roofWorldY(double worldX,double screenY){return (screenY-70-Math.max(0,(440-roofX(worldX))/4))*GameConfig.CELL_HEIGHT/85;}
    public static int roofTileTop(int row,int col){
        return 70+row*ROOF_ROW_HEIGHT+Math.max(0,5-col)*20;
    }
    public static int roofGroundY(int row,double screenX){
        return 150+row*ROOF_ROW_HEIGHT+(int)Math.max(0,(440-screenX)/4);
    }
    public static int roofPlantY(int row,int col){
        return roofTileTop(row,col)+20;
    }
    public static int roofBungeeY(int row,int col){
        return roofPlantY(row,col)+34;
    }
    public static int roofPottedPlantY(PlantType type,int row,int col){
        return roofPlantY(row,col)+(int)Math.round(pottedOffset(type).y());
    }
    public static int roofPottedPlantX(PlantType type,int col){return ROOF_LEFT+col*ROOF_CELL_WIDTH+ROOF_CELL_WIDTH/2+(int)Math.round(pottedOffset(type).x());}
    public static ActorGeometry.Offset pottedOffset(PlantType type){return Potted.OFFSETS[type.ordinal()];}
    private static int legacyPotLift(PlantType type){
        // 不同图集的绘制原点不同。以盆口的土面为准，补偿根部到原点的距离。
        int lift=switch(type){
            case FLOWER_POT -> 0;
            case CABBAGE_PULT -> 20;
            case CHOMPER, PUMPKIN -> 15;
            case MELON_PULT, TALL_NUT -> 4;
            default -> 9;
        };
        return lift;
    }
    private static final class Potted {
        private static final ActorGeometry.Offset[] OFFSETS=load();
        private static ActorGeometry.Offset[] load(){var values=new java.util.Properties();
            try(var in=PlantPlacement.class.getResourceAsStream("/graphics/Column/potted-plants.properties")){if(in!=null){values.load(in);}}catch(java.io.IOException e){System.err.println("盆栽连接点不可用");}
            var result=new ActorGeometry.Offset[PlantType.values().length];for(PlantType type:PlantType.values()){
                String key=type.name();result[type.ordinal()]=new ActorGeometry.Offset(Double.parseDouble(values.getProperty(key+".x","0")),Double.parseDouble(values.getProperty(key+".y",""+(-legacyPotLift(type)))));
            }return result;
        }
    }
    /** 原版根部参考点与当前成图的接点；开发工具据此把植物根部放回盆口。 */
    public static ActorGeometry.Offset originalContact(PlantType type){var a=ANCHORS[type.ordinal()];return new ActorGeometry.Offset(a.originalX(),a.originalY());}
    public static ActorGeometry.Offset artworkContact(PlantType type){var a=ANCHORS[type.ordinal()];return new ActorGeometry.Offset(a.spriteX(),a.spriteY());}

    public static int x(PlantType type, boolean pool, int col) {
        Anchor anchor = ANCHORS[type.ordinal()];
        return (int) Math.round(projectX(pool,col,anchor.originalX()) - anchor.spriteX());
    }

    public static double projectX(boolean pool, int col, double offset) {
        double originalX = ORIGINAL_BACKGROUND_X + col * ORIGINAL_COLUMN_WIDTH + offset;
        int left = pool ? POOL_SOURCE_LEFT : LAWN_SOURCE_LEFT;
        int width = pool ? POOL_SOURCE_WIDTH : LAWN_SOURCE_WIDTH;
        int viewLeft = pool ? POOL_VIEW_LEFT : LAWN_VIEW_LEFT;
        double scale = pool ? POOL_VIEW_SCALE_X : LAWN_VIEW_SCALE_X;
        double viewX = (originalX - left) * VIEW_WIDTH / width;
        return (viewX - viewLeft) / scale;
    }

    public static int y(PlantType type, boolean pool, int row, double waterBob) {
        return y(type,pool,row,0,waterBob);
    }
    public static int y(PlantType type, boolean pool, int row,int col, double waterBob) {
        Anchor anchor = ANCHORS[type.ordinal()];
        double originalY = ORIGINAL_TOP + row * (pool ? 85 : 100) + anchor.originalY();
        if(type==PlantType.SPIKEWEED || type==PlantType.SPIKEROCK){
            // 原版 GetPlantDrawHeightOffset：末排右端随池岸收高，石刺另下沉6像素。
            int bottom=pool?5:4;
            originalY+=(row==bottom?(pool && col>=7?1:col<7?12:15):15)
                    +(type==PlantType.SPIKEROCK?6:0);
        }
        int base = (int) Math.round(projectY(pool, row, originalY) - anchor.spriteY());
        int floating = (int) Math.round(waterBob * (2 * GameConfig.CELL_HEIGHT) / (POOL_SOURCE_FAR - POOL_SOURCE_NEAR));
        return base + floating;
    }

    public static double projectRowY(boolean pool, int row, double offset) {
        return projectY(pool,row,ORIGINAL_TOP + row * (pool ? 85 : 100) + offset);
    }

    /** 泳池背景分段缩放，连接点也按池岸分段换算。 */
    private static double projectY(boolean pool, int row, double originalY) {
        if (!pool) {
            return (originalY - LAWN_SOURCE_TOP) * GameConfig.LAWN_HEIGHT
                    / (LAWN_SOURCE_BOTTOM - LAWN_SOURCE_TOP);
        }
        int sectionHeight = 2 * GameConfig.CELL_HEIGHT;
        if (row < 2) {
            return (originalY - POOL_SOURCE_TOP) * sectionHeight / (POOL_SOURCE_NEAR - POOL_SOURCE_TOP);
        }
        if (row < 4) {
            return sectionHeight + (originalY - POOL_SOURCE_NEAR) * sectionHeight
                    / (POOL_SOURCE_FAR - POOL_SOURCE_NEAR);
        }
        return 2 * sectionHeight + (originalY - POOL_SOURCE_FAR) * sectionHeight
                / (BACKGROUND_HEIGHT - POOL_SOURCE_FAR);
    }

    // 前两个值为原版参考帧中的连接点，后两个为当前成图的同一处相对绘制原点的位置。
    private record Anchor(int originalX, int originalY, int spriteX, int spriteY) { }
    private static final Anchor SHOOTER = new Anchor(40, 76, -2, 36);
    private static final Anchor[] ANCHORS = new Anchor[PlantType.values().length];
    static {
        for (PlantType type : PlantType.values()) {
            ANCHORS[type.ordinal()] = switch (type) {
                case PEASHOOTER, SNOW_PEA, REPEATER, GATLING_PEA -> SHOOTER;
                case SUNFLOWER -> new Anchor(40, 76, -1, 37);
                case CHERRY_BOMB -> new Anchor(42, 65, 0, 36);
                case POTATO_MINE -> new Anchor(41, 74, 0, 33);
                case WALL_NUT -> new Anchor(43, 74, 0, 36);
                case TALL_NUT -> new Anchor(38, 81, 0, 34);
                case CHOMPER -> new Anchor(31, 84, -4, 34);
                case TORCHWOOD -> new Anchor(37, 77, 0, 39);
                case KERNEL_PULT -> new Anchor(42, 74, -2, 31);
                case MELON_PULT -> new Anchor(42, 73, 0, 25);
                case WINTER_MELON -> new Anchor(42, 73, 0, 32);
                // 用车轮底部定位，图集和发射点仍接收左格坐标。
                case COB_CANNON -> new Anchor(73, 81, GameConfig.CELL_WIDTH / 2, 34);
                case MARIGOLD -> new Anchor(40, 76, 0, 33);
                case SUN_SHROOM -> new Anchor(41, 64, -1, 32);
                case PUFF_SHROOM -> new Anchor(42, 67, 2, 34);
                case FUME_SHROOM -> new Anchor(41, 77, -3, 33);
                case GLOOM_SHROOM -> new Anchor(41, 73, 0, 34);
                // 咖啡豆有独立高度，原版在 (12,-10) 绘制 0.8 倍骨骼。
                case COFFEE_BEAN -> new Anchor(48, 43, 0, -32);
                case GRAVE_BUSTER -> new Anchor(39, 32, 0, 9);
                case ICE_SHROOM -> new Anchor(42, 76, 0, 36);
                case DOOM_SHROOM -> new Anchor(40, 76, 0, 35);
                case JALAPENO -> new Anchor(40, 76, 0, 35);
                case PUMPKIN -> new Anchor(41, 88, -1, 46);
                case LILY_PAD -> new Anchor(40, 68, 0, 35);
                case CATTAIL -> new Anchor(46, 75, 3, 33);
                case IMITATER -> new Anchor(40, 71, -1, 34);
                case UMBRELLA_LEAF -> new Anchor(45, 68, 4, 34);
                case SQUASH -> new Anchor(40, 79, 0, 33);
                case FLOWER_POT -> new Anchor(42,60,0,31);
                case MAGNET_SHROOM -> new Anchor(40,72,0,34);
                case CABBAGE_PULT -> new Anchor(42,73,0,29);
                // 原版骨骼直接保留格子原点，醒睡/吹风均用同一个 (40,76) 锚点。
                case HYPNO_SHROOM, BLOVER -> new Anchor(40,76,0,35);
                case SCAREDY_SHROOM,SPLIT_PEA -> new Anchor(40,76,0,35);
                case PLANTERN -> new Anchor(40,76,0,43);
                // 图集已包含原版水生高度偏移：海草24，海蘑菇28；水线仍落在本格。
                case TANGLE_KELP, SEA_SHROOM -> new Anchor(40,76,0,35);
                case GARLIC, SPIKEWEED, SPIKEROCK, CACTUS, TWIN_SUNFLOWER,THREEPEATER,STARFRUIT -> new Anchor(40,76,0,35);
            };
        }
    }
}
