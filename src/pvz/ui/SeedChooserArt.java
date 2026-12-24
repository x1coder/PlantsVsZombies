package pvz.ui;

import java.awt.*;
import java.util.EnumMap;
import pvz.model.*;

/** 选卡仅负责布局、飞牌和点击区域；牌组合法性由GameModel保证。 */
final class SeedChooserArt {
    static final Rectangle PANEL=new Rectangle(10,102,490,538);
    static final Rectangle START=new Rectangle(139,581,232,44);
    private static final int X=22,Y=153,STEP_X=47,STEP_Y=72,W=44,H=62,COLUMNS=10;
    private record Flight(PlantType type,Rectangle from,Rectangle to,double start){ }
    private final EnumMap<PlantType,Flight> flights=new EnumMap<>(PlantType.class);
    private final GameAssets assets;
    private final SeedBankArt packets;
    private final java.awt.image.BufferedImage skin;
    private PlantType hover;
    private boolean startHovered;
    private WaveManager previewWaves;
    private String previewStage, previewDetail;
    void setHover(PlantType type){hover=type;}
    PlantType hoveredCard() { return hover; }
    void setStartHovered(boolean value){startHovered=value;}
    boolean isAnimating(GameModel model){for(Flight f:flights.values()){double age=model.getPreviewTime()-f.start();if(age>=0 && age<.20){return true;}}return false;}
    void update(GameModel model){var iterator=flights.values().iterator();while(iterator.hasNext()){Flight f=iterator.next();double age=model.getPreviewTime()-f.start();if(!model.isChoosingSeeds() || age>=.20 || age<0){packets.setInFlight(f.type(),false);iterator.remove();}}}
    SeedChooserArt(GameAssets assets,SeedBankArt packets){this.assets=assets;this.packets=packets;
        skin=new java.awt.image.BufferedImage(PANEL.width,PANEL.height,java.awt.image.BufferedImage.TYPE_INT_ARGB_PRE);Graphics2D g=skin.createGraphics();
        g.setRenderingHint(RenderingHints.KEY_INTERPOLATION,RenderingHints.VALUE_INTERPOLATION_BILINEAR);var image=assets.image(GameAssets.Key.SEED_CHOOSER);
        if(image!=null){
            // 恢复原木框的整幅比例，避免把面板和边框横向拉胖。
            g.drawImage(image,0,0,PANEL.width,PANEL.height,null);
        }else{g.setColor(new Color(108,55,27));g.fillRoundRect(0,0,PANEL.width,PANEL.height,18,18);g.setColor(new Color(61,29,13));g.fillRoundRect(10,29,PANEL.width-20,PANEL.height-39,14,14);}
        g.dispose();
    }
    static Rectangle gridBounds(int index){return new Rectangle(X+(index%COLUMNS)*STEP_X,Y+(index/COLUMNS)*STEP_Y,W,H);}
    static PlantType cardAt(GameModel model, int x, int y) {
        int dx = x - X, dy = y - Y;
        if (dx < 0 || dy < 0 || dx >= COLUMNS * STEP_X || dx % STEP_X >= W || dy % STEP_Y >= H) { return null; }
        int index = dy / STEP_Y * COLUMNS + dx / STEP_X;
        var choices = model.getSelectablePlants();
        return index < choices.size() ? choices.get(index) : null;
    }

    void reset() {
        for (PlantType type : flights.keySet()) { packets.setInFlight(type, false); }
        flights.clear();
        previewWaves = null;
        hover = null;
        startHovered = false;
    }

    void animate(GameModel model,PlantType type,int previousIndex){
        int currentIndex = model.getBankPlants().indexOf(type);
        Rectangle from = position(model, type, previousIndex);
        Rectangle to = position(model, type, currentIndex);
        flights.put(type, new Flight(type, from, to, model.getPreviewTime()));
        packets.setInFlight(type,true);
    }
    private static Rectangle position(GameModel model, PlantType type, int slot) {
        if (slot < 0) { return gridBounds(model.getSelectablePlants().indexOf(type)); }
        return new Rectangle(GamePanel.CARD_X + slot * GamePanel.CARD_SPACING, GamePanel.CARD_Y,
                GamePanel.CARD_WIDTH, GamePanel.CARD_HEIGHT);
    }
    void draw(Graphics2D g,GameModel model){
        g.setColor(new Color(0,0,0,45));g.fillRoundRect(PANEL.x+5,PANEL.y+7,PANEL.width,PANEL.height,24,24);g.drawImage(skin,PANEL.x,PANEL.y,null);
        centered(g,"选择你的植物",256,140,25,new Color(29,16,9));centered(g,"选择你的植物",255,138,25,new Color(255,225,157));
        for(int i=0;i<model.getSelectablePlants().size();i++){
            PlantType type=model.getSelectablePlants().get(i);Rectangle r=gridBounds(i);
            boolean picked=model.getBankPlants().contains(type);
            packets.drawPacket(g,type,r.x,r.y,r.width,r.height,picked || flights.containsKey(type));
            if(type==hover){g.setStroke(new BasicStroke(1.3f));g.setColor(new Color(255,239,182));g.drawRoundRect(r.x-3,r.y-3,r.width+5,r.height+5,5,5);}
        }
        g.setColor(new Color(143,89,47,100));g.drawLine(34,519,476,519);
        String action = hover != null && BattleKeys.ACTIVE == BattleKeys.SLOTS && !model.getBankPlants().isEmpty()
                ? model.getBankPlants().contains(hover) ? "按数字键调换位置" : "按数字键替换卡槽"
                : "点击顶栏放回";
        if (hover == PlantType.IMITATER && model.getImitaterTarget() == null) { action = "点击选择复制目标"; }
        String detail = "已选 " + model.getBankPlants().size() + " / " + model.getRequiredSeedCount()
                + "   ·   " + action + "   ·   退格移除末张   ·   回车开始";
        String title=hover==null?"挑选你的防守阵容":hover==PlantType.IMITATER && model.getImitaterTarget()==null?"变身茄子 · 先选择复制目标":hover.getName()+"  ·  "+model.getPlantCost(hover)+" 阳光"+(model.isSurvival() && hover.isMushroom()?" · 白天睡眠":"");
        centered(g,title,255,538,16,new Color(248,223,166));
        String hint=hover==null?"鼠标移到卡片上查看用途，点击即可携带。":description(hover);
        centered(g,hint,255,554,12,new Color(237,215,171));
        centered(g,detail,255,574,12,new Color(195,167,118));
        boolean ready=model.canConfirmSeeds();
        if(!assets.drawStretch(ready?startHovered?GameAssets.Key.CHOOSER_GLOW:GameAssets.Key.SEED_CHOOSER_BUTTON:GameAssets.Key.CHOOSER_DISABLED,g,START.x,START.y,START.width,START.height)){
            g.setColor(new Color(150,132,87));g.fillRoundRect(START.x,START.y,START.width,START.height,12,12);
        }
        centered(g,"一起摇滚吧！",256,611,22,new Color(45,25,15));centered(g,"一起摇滚吧！",255,609,22,ready?new Color(255,238,180):new Color(173,164,136));
        centered(g,model.getSeedSelectionProblem(),255,628,11,new Color(240,208,151));
        drawPreviewSummary(g, model);
        var iterator=flights.values().iterator();
        while(iterator.hasNext()){
            Flight f=iterator.next();double p=Math.min(1,(model.getPreviewTime()-f.start())/.20);
            if(p>=1 || p<0){packets.setInFlight(f.type(),false);iterator.remove();continue;}
            double t=p*p*(3-2*p);Rectangle a=f.from(),b=f.to();
            packets.drawPacket(g,f.type(),mix(a.x,b.x,t),mix(a.y,b.y,t)- (int)(Math.sin(p*Math.PI)*9),mix(a.width,b.width,t),mix(a.height,b.height,t),false);
        }
    }
    private static String description(PlantType type){return switch(type){
        case SCAREDY_SHROOM->"25阳光 · 长程孢子；敌人靠近会躲藏，白天需咖啡豆。";
        case PLANTERN->"25阳光 · 照亮周围、驱散浓雾；没有攻击。";
        case SPLIT_PEA->"125阳光 · 前头单发、后头双发，分别寻找同排目标。";
        case TANGLE_KELP->"直接种在空水格；抓住并拖走一只附近的水中僵尸。";
        case SEA_SHROOM->"直接种在空水格；短程孢子，白天需咖啡豆唤醒。";
        case HYPNO_SHROOM->"醒着时被咬会使僵尸倒戈；白天需要咖啡豆。";
        case BLOVER->"一次性吹走全场气球僵尸，并暂时吹散迷雾。";
        case FLOWER_POT->"可放在空陆地格，上面还能种植物。";
        case MAGNET_SHROOM->"吸走附近的金属护具，白天需要咖啡豆。";
        case TALL_NUT->"8000生命，挡住撑杆与海豚跳跃；仍需提防扶梯和巨人。";
        case UMBRELLA_LEAF->"保护周围3×3区域，挡开篮球、弹走蹦极僵尸。";
        case SQUASH->"发现近处僵尸后跳起压击，范围内每只1800伤害。";
        case IMITATER->"先指定普通植物，种下3.2秒后变身；冷却独立。";
        case CATTAIL->"紫卡 · 升级水中的莲叶，全场追踪并优先扎破气球。";
        case GATLING_PEA->"紫卡 · 种在双发射手上，每轮连射四颗豌豆。";
        case WINTER_MELON->"紫卡 · 种在西瓜投手上，冰瓜溅射并减速。";
        case COB_CANNON->"紫卡 · 升级相邻两株玉米投手；手动瞄准，范围"+(int)CobProjectile.DAMAGE+"伤害。";
        case FUME_SHROOM->"向前四格喷雾，穿过铁门；白天可用咖啡豆唤醒。";
        case GLOOM_SHROOM->"紫卡 · 升级大喷菇，连续四次喷向周围八格。";
        case GRAVE_BUSTER->"只能种在墓碑上，吃完后可以在空格种植。";
        case ICE_SHROOM->"冻结全场并减速 · 白天用咖啡豆唤醒。";
        case DOOM_SHROOM->"大范围爆炸，留下180秒弹坑；白天用咖啡豆唤醒。";
        case JALAPENO->"烧毁整行僵尸，融化冰道并烧掉梯子。";
        case PUMPKIN->"可套在植物外面 · 优先承受啃食 · 4000 生命。";
        case LILY_PAD->"只能种在水路，作为其他植物的底座。";
        case COFFEE_BEAN->"种在睡着的蘑菇上，将这一株唤醒。";
        case KERNEL_PULT->"抛出玉米粒，偶尔用黄油定住僵尸。";
        case CABBAGE_PULT->"越过前排植物投掷卷心菜，对单只僵尸造成40伤害。";
        case MELON_PULT->"西瓜造成伤害，碎片溅射邻近三行。";
        case SUNFLOWER->"定期产出阳光，为种植植物提供资源。";
        case GARLIC->"僵尸咬到后会改走相邻的同类路线。";
        case SPIKEWEED->"陆地陷阱，扎伤踩过的僵尸，也能扎破车辆轮胎。";
        case SPIKEROCK->"紫卡 · 升级地刺；每次40伤害，可承受十八次砸击或扎胎。";
        case CACTUS->"发射尖刺；同路出现气球时伸高，扎破气球。";
        case THREEPEATER->"同时向本行与相邻两行发射豌豆，边界只发两行。";
        case STARFRUIT->"向左、上、下、右上、右下发射五颗20伤害星星。";
        case TWIN_SUNFLOWER->"紫卡 · 升级向日葵，每次产出两份阳光。";
        case CHERRY_BOMB->"短暂蓄力后，在附近三行范围内爆炸。";
        case WALL_NUT->"坚硬的外壳能长时间阻挡僵尸。";
        case POTATO_MINE->"先埋伏准备，浮出地面后接触爆炸。";
        case SNOW_PEA->"冰豌豆降低僵尸移动和啃食速度。";
        case CHOMPER->"吞掉近处的僵尸，消化时需要保护。";
        case TORCHWOOD->"让经过的普通豌豆变成火球。";
        case REPEATER->"每轮连续发射两颗豌豆。";
        case MARIGOLD->"自动收集全场已有阳光；不产金币或额外阳光。";
        default->"向同一行前方的僵尸发射豌豆。";
    };}
    private static int mix(int a,int b,double t){return (int)Math.round(a+(b-a)*t);}
    /** 展示预览名单中的种类数，不计入战斗中额外召唤的单位。 */
    private void drawPreviewSummary(Graphics2D graphics, GameModel model) {
        if (previewWaves != model.getWaves()) {
            previewWaves = model.getWaves();
            previewStage = model.isSurvival() ? model.getStageName() : "冒险模式 · " + model.getStageName();
            long types = model.getPreviewZombies().stream().map(Zombie::getName).distinct().count();
            int waves = previewWaves.getHugeWaveCount();
            previewDetail = (waves > 0 ? waves + " 大波   ·   " : "") + "预览 " + types + " 种僵尸";
        }
        Graphics2D g = (Graphics2D) graphics.create();
        g.translate(PANEL.x + PANEL.width + 16, PANEL.y);
        g.setColor(new Color(16, 25, 19, 85));
        g.fillRoundRect(2, 4, 280, 70, 18, 18);
        g.setColor(new Color(29, 47, 37, 232));
        g.fillRoundRect(0, 0, 280, 70, 18, 18);
        g.setColor(new Color(195, 165, 99));
        g.setStroke(new BasicStroke(1.2f));
        g.drawRoundRect(3, 3, 274, 64, 14, 14);
        centered(g, previewStage, 140, 30, 18, new Color(255, 236, 183));
        centered(g, previewDetail, 140, 53, 14, new Color(211, 236, 183));
        g.dispose();
    }

    private static void centered(Graphics2D g,String s,int x,int y,int size,Color color){g.setFont(new Font("Microsoft YaHei",Font.BOLD,size));g.setColor(color);g.drawString(s,x-g.getFontMetrics().stringWidth(s)/2,y);}
}
