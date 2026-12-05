package pvz.model;

import java.util.*;

/** 进阶入口隔离、整列种植/紫卡/咖啡、自然推进的完整批次、预警和领奖。 */
public final class AdvancedColumnTest {
    private AdvancedColumnTest(){ }
    public static void main(String[] args){
        placement();waves();natural(42);
        System.out.println("PASS: advanced column 17 shared plants, column placement/upgrade/coffee, 30 batches and three flags, mixed late roster, randomized replay, shared trophy and original-mode isolation");
    }
    private static void placement(){
        GameModel game=GameModel.columnChallenge(42,true);ColumnChallenge c=game.getColumnChallenge();
        check(c.isAdvanced() && !c.singlePlant() && c.wave()==0 && c.name().equals("排山倒海2.0"),"独立进阶整列模式");
        check(c.plants().size()==17 && c.packets().size()==8,"17种卡池、八张开局牌");
        check(c.plants().containsAll(ColumnChallenge.PLANTS) && c.plants().stream().filter(p->!ColumnChallenge.PLANTS.contains(p)).count()==7,"保留原十种，新增七种公共植物");
        check(game.getPreviewZombies().stream().anyMatch(z->z instanceof CatapultZombie)
                && game.getPreviewZombies().stream().anyMatch(z->z instanceof BungeeZombie),"预览包括新敌人");
        game.start();step(game,30);
        pick(c,PlantType.MELON_PULT);game.drainEvents();check(c.plant(game,2,1),"传送带整列种植");
        for(int r=0;r<5;r++){check(game.getPlant(r,1) instanceof MelonPult && game.getFlowerPot(r,1)!=null,"每行的投手在原花盆上");}
        check(game.drainEvents().stream().filter(e->e==GameEvent.PLANT).count()==1,"整列只播放一次种植音效");
        pick(c,PlantType.MAGNET_SHROOM);check(c.plant(game,2,4),"整列磁力菇");step(game,.02);
        check(game.getPlant(2,4).isAsleep(),"白天睡眠使用公共规则");
        pick(c,PlantType.COFFEE_BEAN);check(c.plant(game,2,4),"整列咖啡豆");step(game,2.7);
        check(!game.getPlant(2,4).isAsleep(),"咖啡唤醒公共蘑菇");
        AdvancedColumnRules draws=new AdvancedColumnRules(72);Set<PlantType> dealt=EnumSet.noneOf(PlantType.class);
        for(int i=0;i<100;i++){
            PlantType p=draws.draw(game,List.of());dealt.add(p);
            if(p==PlantType.WINTER_MELON && game.getPlant(3,1).getType()==PlantType.MELON_PULT){check(game.plant(p,3,1) && game.getPlant(3,1) instanceof WinterMelon,"紫卡升级原西瓜，不另造能力");}
        }
        check(dealt.size()==17,"所有新增卡实际可以发出");
        game.reset();check(game.getColumnChallenge().isAdvanced() && game.getColumnChallenge().wave()==0,"reset保持进阶版本");
        GameModel basic=GameModel.columnChallenge(42);check(!basic.getColumnChallenge().isAdvanced() && basic.getColumnChallenge().wave()==9 && basic.getColumnChallenge().plants().size()==10,"原版开局及卡池保持");
        check(GameModel.bossChallenge(42).getBossBattle()!=null && GameModel.roofConveyor(42).getColumnChallenge().singlePlant(),"其他屋顶玩法保持原规则");
    }
    private static void waves(){
        GameModel game=GameModel.columnChallenge(71,true);game.start();ColumnChallenge c=game.getColumnChallenge();
        Set<Class<?>> types=new HashSet<>();Set<Zombie> seen=Collections.newSetFromMap(new IdentityHashMap<>());
        int previous=0,batches=0,flags=0,huge=0,finals=0,total=0,early=0,late=0;double progress=0;
        for(int frame=0;frame<40000 && game.getState()==GameState.RUNNING;frame++){
            game.update(.02);check(c.progress()+1e-8>=progress,"进度只向前");progress=c.progress();
            if(c.wave()!=previous){
                check(c.wave()==previous+1,"逐批推进，不跳批");previous=c.wave();batches++;
                int count=0;
                for(Zombie z:game.getZombies()){
                    if(!seen.add(z)){continue;}count++;total++;types.add(z.getClass());if(z instanceof FlagZombie){flags++;}
                }
                if(previous<=5){early+=count;}if(previous>=26){late+=count;}
            }
            for(GameEvent e:game.drainEvents()){if(e==GameEvent.HUGE_WAVE){huge++;}if(e==GameEvent.FINAL_WAVE){finals++;}}
            // 这里只隔离测试出怪/清场/领奖流程，不把清怪模拟称为玩家自然通关。
            for(Zombie z:game.getZombies()){if(z.isAlive()){z.takeDamage(Double.MAX_VALUE);}}
        }
        check(game.getState()==GameState.WON && batches==30 && flags==3 && huge==3 && finals==1,"30批、三面旗、三次大波及独立最终波提示");
        check(total>450 && late>early*2,"后期数量明显提升");
        for(Class<?> type:List.of(NewspaperZombie.class,PogoZombie.class,CatapultZombie.class,BungeeZombie.class,RedEyeGargantuarZombie.class)){
            check(types.contains(type),"实际登场的新敌人："+type.getSimpleName());
        }
        check(game.getPuzzleReward()!=null && game.getPuzzleReward().kind()==PuzzleReward.Kind.TROPHY,"最后一只死亡后生成公共奖杯");
        game.getPuzzleReward().collect();step(game,8);check(game.isPuzzleRewardInteractive(),"领取、移动和白场后可操作");
    }
    private static void natural(long seed){
        GameModel g=GameModel.columnChallenge(seed,true);g.start();int planted=0;
        for(int tick=0;tick<60000 && g.getState()==GameState.RUNNING;tick++){
            if(tick%5==0){for(var packet:List.copyOf(g.getColumnChallenge().packets())){
                if(packet.x()>BowlingModel.BELT_RIGHT-ColumnChallenge.CARD_WIDTH){continue;}
                int[] cell=defense(g,packet.type());
                if(cell!=null && g.getColumnChallenge().pick(packet.x()+2,20) && g.getColumnChallenge().plant(g,cell[0],cell[1])){planted++;}
            }}g.update(.02);g.drainEvents();
        }
        if(g.getState()!=GameState.WON){
            System.out.println("Defense seed="+seed+" time="+g.getElapsed()+" planted="+planted+" belt="+g.getColumnChallenge().packets().stream().map(p->p.type().name()).toList());
            for(Zombie z:g.getZombies()){if(z.isAlive()){System.out.println("Enemy "+z.getClass().getSimpleName()+" row="+z.getRow()+" x="+z.getX()+" hp="+z.getHealth());}}
            for(int r=0;r<5;r++){String row="Plants "+r;for(int c=0;c<9;c++){Plant p=g.getPlant(r,c);row+=" "+(p==null?"-":p.getType().name());}System.out.println(row);}
        }
        check(g.getState()==GameState.WON,"真实发卡防守 seed="+seed+" state="+g.getState()+" wave="+g.getColumnChallenge().wave());
        System.out.println("Natural advanced column seed="+seed+" seconds="+g.getElapsed()+" cards="+planted);
    }
    /** 不加钱、不强制发卡、不清怪；仅按固定阵型选择合法列，供规则和实际鼠标测试共用。 */
    public static int[] defense(GameModel g,PlantType type){
        boolean danger=g.getZombies().stream().anyMatch(z->z.isAlive() && z.isEnemy() && !(z instanceof BungeeZombie) && z.getX()<700);
        if((type==PlantType.CHERRY_BOMB || type==PlantType.JALAPENO || type==PlantType.SQUASH || type==PlantType.ICE_SHROOM) && !danger){return null;}
        if(type==PlantType.COFFEE_BEAN){
            for(int c=8;c>=0;c--){for(int r=0;r<5;r++){if(g.canPlantAt(type,r,c)){return new int[]{r,c};}}}return null;
        }
        if(type==PlantType.PUMPKIN){
            for(int c:new int[]{6,5,2,3,0,7}){for(int r=0;r<5;r++){if(g.getPlant(r,c)!=null && g.canPlantAt(type,r,c)){return new int[]{r,c};}}}return null;
        }
        int[] columns=switch(type){
            case FLOWER_POT->new int[]{0,1,2,3,4,5,6,7,8};
            case CABBAGE_PULT->new int[]{0,3,2};case KERNEL_PULT->new int[]{3,0,2};
            case MELON_PULT,WINTER_MELON->new int[]{2,3,0};
            case UMBRELLA_LEAF->new int[]{1,4};case MAGNET_SHROOM->new int[]{5,4};
            case TALL_NUT,WALL_NUT->new int[]{6};case CHOMPER,POTATO_MINE->new int[]{7,8};
            case CHERRY_BOMB,JALAPENO,SQUASH,ICE_SHROOM->new int[]{7,8,5,4,1};
            default->new int[]{7,8};
        };
        for(int c:columns){for(int r=0;r<5;r++){if(g.canPlantAt(type,r,c)){return new int[]{r,c};}}}
        // 阵型外有可用花盆时也利用它，不能把所有暂时无首选位置的卡永久留在传送带上。
        if(type==PlantType.WALL_NUT || type==PlantType.TALL_NUT || type==PlantType.CHOMPER || type==PlantType.POTATO_MINE){
            for(int c:new int[]{8,7,6,5}){for(int r=0;r<5;r++){if(g.canPlantAt(type,r,c)){return new int[]{r,c};}}}
        }
        return null;
    }
    private static void pick(ColumnChallenge c,PlantType type){
        var p=c.packets().stream().filter(k->k.type()==type).findFirst().orElseThrow();
        check(c.pick(p.x()+2,30),"可以拿起"+type.getName());
    }
    private static void step(GameModel g,double seconds){for(int i=0;i<Math.round(seconds/.02);i++){g.update(.02);}}
    private static void check(boolean yes,String message){if(!yes){throw new AssertionError(message);}}
}