package pvz.model;

import java.io.Serializable;
import java.util.ArrayList;
import java.util.List;
import java.util.Random;
import java.util.function.Consumer;

/** 进阶排山倒海只配置卡池和阵容，整列种植、动作及伤害仍走公共战斗逻辑。 */
final class AdvancedColumnRules implements Serializable {
    private static final long serialVersionUID=1L;
    static final List<PlantType> PLANTS=List.of(PlantType.POTATO_MINE,PlantType.TALL_NUT,PlantType.MELON_PULT,
            PlantType.MAGNET_SHROOM,PlantType.COFFEE_BEAN,PlantType.FLOWER_POT,PlantType.CHOMPER,
            PlantType.PUMPKIN,PlantType.JALAPENO,PlantType.SQUASH,PlantType.CABBAGE_PULT,
            PlantType.KERNEL_PULT,PlantType.ICE_SHROOM,PlantType.CHERRY_BOMB,PlantType.UMBRELLA_LEAF,
            PlantType.WALL_NUT,PlantType.WINTER_MELON);
    static final List<PlantType> OPENING=List.of(PlantType.CABBAGE_PULT,PlantType.MELON_PULT,
            PlantType.TALL_NUT,PlantType.KERNEL_PULT,PlantType.MAGNET_SHROOM,PlantType.COFFEE_BEAN,
            PlantType.CHERRY_BOMB,PlantType.MELON_PULT);
    private final Random cards,spawns;
    private int introduction,laneIndex=5;
    private final int[] lanes={0,1,2,3,4};
    private enum Enemy {
        NORMAL(1),CONE(2),PAPER(3),BUCKET(4),FOOTBALL(7),POGO(8),LADDER(12),
        CATAPULT(14),BUNGEE(16),JACK(18),GARGANTUAR(20),RED_GARGANTUAR(30);
        final int firstWave;
        Enemy(int firstWave){this.firstWave=firstWave;}
        Zombie create(int row,double x){return switch(this){
            case NORMAL->new NormalZombie(row,x);case CONE->new ConeheadZombie(row,x);
            case PAPER->new NewspaperZombie(row,x);case BUCKET->new BucketheadZombie(row,x);
            case FOOTBALL->new FootballZombie(row,x);case POGO->new PogoZombie(row,x);
            case LADDER->new LadderZombie(row,x);case CATAPULT->new CatapultZombie(row,x);
            case BUNGEE->new BungeeZombie(row,x);case JACK->new JackInTheBoxZombie(row,x);
            case GARGANTUAR->new GargantuarZombie(row,x);case RED_GARGANTUAR->new RedEyeGargantuarZombie(row,x);
        };}
    }
    AdvancedColumnRules(long seed){cards=new Random(seed^0x434f4c32L);spawns=new Random(~seed);}
    PlantType draw(GameModel game,List<ColumnChallenge.Packet> packets){
        int pots=0,melons=0,sleeping=0;
        for(int r=0;r<5;r++){for(int c=0;c<9;c++){
            if(game.getFlowerPot(r,c)!=null){pots++;}
            Plant p=game.getPlant(r,c);if(p!=null){if(p.getType()==PlantType.MELON_PULT){melons++;}if(p.isAsleep()){sleeping++;}}
        }}
        int[] count=new int[PLANTS.size()];
        for(var packet:packets){int index=PLANTS.indexOf(packet.type());if(index>=0){count[index]++;}}
        // 重型僵尸会连花盆一起破坏，先补盆，避免卡带里有植物却没有任何落脚点。
        if(pots<35 && count[PLANTS.indexOf(PlantType.FLOWER_POT)]==0){return PlantType.FLOWER_POT;}
        // 首轮轮流介绍整个卡池；没有西瓜底座时，先补基础西瓜，避免只能看不能种的紫卡。
        if(introduction<PLANTS.size()){
            PlantType next=PLANTS.get(introduction++);
            return next==PlantType.WINTER_MELON && melons==0?PlantType.MELON_PULT:next;
        }

        int[] weights={3,7,30,5,sleeping>0?14:0,Math.max(1,35-34*Math.min(45,pots)/45),
                6,9,12,6,4,8,6,15,6,2,melons>0?12:0};
        int total=0;
        for(int i=0;i<weights.length;i++){
            // 卡池更大后，要过滤没有合法落点的牌，并为补盆、爆炸和升级留出传送带空间。
            boolean usable=false;
            for(int r=0;r<5 && !usable;r++){for(int c=0;c<9;c++){if(game.canPlantAt(PLANTS.get(i),r,c)){usable=true;break;}}}
            if(!usable || count[i]>=2){weights[i]=0;}else if(count[i]>0){weights[i]/=4;}
            total+=weights[i];
        }
        if(total==0){return pots<45?PlantType.FLOWER_POT:PlantType.CHERRY_BOMB;}
        int ticket=cards.nextInt(total);
        for(int i=0;i<weights.length;i++){ticket-=weights[i];if(ticket<0){return PLANTS.get(i);}}
        throw new IllegalStateException("进阶排山倒海卡池为空");
    }
    void spawn(int wave,Consumer<Zombie> add){
        boolean flag=wave%10==0;
        if(flag){add.accept(new FlagZombie(lane(),entry(false)));}
        int count=8+wave/2+(flag?12:0);
        // 每种新敌人到达登场批次时保证出现，后续混合随机；最后一面旗保证有一只红眼巨人。
        int[] used=new int[Enemy.values().length];
        for(Enemy enemy:Enemy.values()){
            if(enemy.firstWave==wave){add.accept(create(enemy));count--;used[enemy.ordinal()]++;}
        }
        for(int i=0;i<count;i++){
            int total=0;for(Enemy enemy:Enemy.values()){total+=availableWeight(enemy,wave,used);}
            int ticket=spawns.nextInt(total);
            for(Enemy enemy:Enemy.values()){
                ticket-=availableWeight(enemy,wave,used);if(ticket<0){add.accept(create(enemy));used[enemy.ordinal()]++;break;}
            }
        }
    }
    private static int availableWeight(Enemy enemy,int wave,int[] used){
        // 重型车/巨人能拆整层花盆，同批限制这些单位，保留混合进攻而非连续抽到整队投篮车。
        int cap=enemy==Enemy.BUNGEE?2:enemy==Enemy.CATAPULT || enemy==Enemy.GARGANTUAR?(wave%10==0?2:1):Integer.MAX_VALUE;
        return used[enemy.ordinal()]>=cap?0:weight(enemy,wave);
    }
    private static int weight(Enemy enemy,int wave){
        if(wave<enemy.firstWave || enemy==Enemy.RED_GARGANTUAR){return 0;}
        return switch(enemy){
            case NORMAL->Math.max(3,24-wave);case CONE->Math.max(7,19-wave/3);
            case BUCKET->18;case FOOTBALL->wave>=20?16:10;
            case GARGANTUAR->4;case CATAPULT,BUNGEE,JACK->5;default->10;
        };
    }
    private Zombie create(Enemy enemy){return enemy.create(lane(),entry(enemy==Enemy.GARGANTUAR || enemy==Enemy.RED_GARGANTUAR || enemy==Enemy.CATAPULT));}
    private double entry(boolean wide){return PlantPlacement.roofWorldX((wide?905:850)+spawns.nextInt(90));}
    private int lane(){
        // 每五只打乱一次道路，避免同种僵尸总在同一条路重叠，也保留每局的随机阵容。
        if(laneIndex==5){for(int i=4;i>0;i--){int j=spawns.nextInt(i+1),old=lanes[i];lanes[i]=lanes[j];lanes[j]=old;}laneIndex=0;}
        return lanes[laneIndex++];
    }
    static List<Zombie> preview(){
        List<Zombie> result=new ArrayList<>();int i=0;
        for(Enemy enemy:Enemy.values()){
            result.add(enemy.create(i%5,GameConfig.LAWN_WIDTH+145+i/5*68));i++;
        }
        return result;
    }
}