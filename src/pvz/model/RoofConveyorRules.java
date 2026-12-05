package pvz.model;

import java.io.Serializable;
import java.util.List;
import java.util.Random;
import java.util.function.Consumer;

/** 白天屋顶防守的卡组与阵容。按用户选择改编，区别于原5-10夜间僵王战。 */
final class RoofConveyorRules implements Serializable {
    private static final long serialVersionUID=1L;
    static final List<PlantType> PLANTS=List.of(PlantType.FLOWER_POT,PlantType.CABBAGE_PULT,PlantType.KERNEL_PULT,
            PlantType.MELON_PULT,PlantType.JALAPENO,PlantType.SQUASH,PlantType.TALL_NUT,PlantType.UMBRELLA_LEAF);
    static final List<PlantType> OPENING=List.of(PlantType.CABBAGE_PULT,PlantType.KERNEL_PULT,
            PlantType.CABBAGE_PULT,PlantType.MELON_PULT);
    private final Random cards,spawns;
    private final int[] lanes={0,1,2,3,4};
    private int laneIndex=5;
    private PlantType lastCard;
    private enum Enemy {
        NORMAL(1,4000,1),CONE(2,4000,3),POLE(2,2000,4),BUCKET(4,3000,5),
        FOOTBALL(7,2000,10),JACK(3,1000,10),POGO(4,1000,10),BUNGEE(3,1000,10),
        LADDER(4,1000,10),CATAPULT(5,1500,15),GARGANTUAR(10,1500,20);
        final int cost,weight,firstWave;
        Enemy(int cost,int weight,int firstWave){this.cost=cost;this.weight=weight;this.firstWave=firstWave;}
        Zombie create(int row,double x){return switch(this){
            case NORMAL->new NormalZombie(row,x);case CONE->new ConeheadZombie(row,x);
            case POLE->new PoleVaultingZombie(row,x);case BUCKET->new BucketheadZombie(row,x);
            case FOOTBALL->new FootballZombie(row,x);case JACK->new JackInTheBoxZombie(row,x);
            case POGO->new PogoZombie(row,x);case BUNGEE->new BungeeZombie(row,x);
            case LADDER->new LadderZombie(row,x);case CATAPULT->new CatapultZombie(row,x);
            case GARGANTUAR->new GargantuarZombie(row,x);
        };}
    }
    RoofConveyorRules(long seed){cards=new Random(seed^0x524f4f46L);spawns=new Random(~seed);}
    PlantType draw(GameModel game,List<ColumnChallenge.Packet> packets){
        int pots=0;for(int r=0;r<5;r++){for(int c=0;c<9;c++){if(game.getFlowerPot(r,c)!=null){pots++;}}}
        int[] count=new int[PLANTS.size()];
        for(var packet:packets){count[PLANTS.indexOf(packet.type())]++;if(packet.type()==PlantType.FLOWER_POT){pots++;}}
        int[] weights={Math.max(1,35-34*Math.min(45,pots)/45),25,15,20,10,8,8,5};int total=0;
        for(int i=0;i<weights.length;i++){
            weights[i]=count[i]>=4?1:count[i]>=3?5:PLANTS.get(i)==lastCard?Math.max(1,weights[i]/2):weights[i];total+=weights[i];
        }
        int ticket=cards.nextInt(total);
        for(int i=0;i<weights.length;i++){ticket-=weights[i];if(ticket<0){return lastCard=PLANTS.get(i);}}
        throw new IllegalStateException("屋顶传送带卡组为空");
    }
    void spawn(int wave,Consumer<Zombie> add){
        int points=(wave-1)/3+1;
        if(wave%10==0){
            add.accept(new FlagZombie(lane(),entry(false)));
            int normal=Math.min(8,points);for(int i=0;i<normal;i++){add.accept(new NormalZombie(lane(),entry(false)));}
            points=(int)(points*2.5)-normal-1;
        }
        points*=3;
        // 最后一批补齐原屋顶场景允许的类型；小鬼由巨人受伤后抛出，不独立空降。
        if(wave==ColumnChallenge.WAVES){for(Enemy e:Enemy.values()){add.accept(create(e));points-=e.cost;}}
        while(points>0){
            int total=0;for(Enemy e:Enemy.values()){if(e.firstWave<=wave && e.cost<=points){total+=e.weight;}}
            int ticket=spawns.nextInt(total);
            for(Enemy e:Enemy.values()){
                if(e.firstWave>wave || e.cost>points){continue;}ticket-=e.weight;
                if(ticket<0){add.accept(create(e));points-=e.cost;break;}
            }
        }
    }
    private Zombie create(Enemy e){return e.create(lane(),entry(e==Enemy.GARGANTUAR || e==Enemy.CATAPULT));}
    private double entry(boolean wide){return PlantPlacement.roofWorldX((wide?895:850)+spawns.nextInt(45));}
    private int lane(){
        if(laneIndex==5){for(int i=4;i>0;i--){int j=spawns.nextInt(i+1),old=lanes[i];lanes[i]=lanes[j];lanes[j]=old;}laneIndex=0;}
        return lanes[laneIndex++];
    }
    static List<Zombie> preview(){
        java.util.ArrayList<Zombie> result=new java.util.ArrayList<>();int i=0;
        for(Enemy e:Enemy.values()){
            double x=GameConfig.LAWN_WIDTH+135+(i/5)*55;
            int row=e==Enemy.GARGANTUAR?2:e==Enemy.CATAPULT?4:i%5;
            result.add(e.create(row,x));i++;
        }
        return result;
    }
}
