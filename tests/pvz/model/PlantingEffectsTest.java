package pvz.model;

import java.io.*;
import java.util.*;

/** 所有植物真正经过合法种植入口；只新增短暂土屑/水花，不改战斗和资源规则。 */
public final class PlantingEffectsTest {
    private PlantingEffectsTest(){ }
    public static void main(String[] args)throws Exception{
        Set<PlantType> covered=EnumSet.noneOf(PlantType.class);int cases=0;
        for(int map=0;map<6;map++){for(PlantType type:PlantType.values()){
            GameModel game=board(map);int row=2,col=3;
            boolean aquatic=type.isAquatic() || type==PlantType.CATTAIL;
            if(aquatic && !game.isPool()){continue;}
            if(type==PlantType.FLOWER_POT && !game.isSurvival() && !game.isConveyor()){continue;}
            if(game.isRoof() && (type==PlantType.SPIKEWEED || type==PlantType.SPIKEROCK)){continue;}
            if(game.isPool() && (type==PlantType.POTATO_MINE || type==PlantType.FLOWER_POT || type==PlantType.SPIKEWEED || type==PlantType.SPIKEROCK)){row=1;}
            if(type==PlantType.GRAVE_BUSTER){if(game.getGraves().isEmpty()){continue;}var grave=game.getGraves().get(0);row=grave.row();col=grave.col();}
            if(type==PlantType.COFFEE_BEAN && game.isNight()){continue;}
            if(type!=PlantType.GRAVE_BUSTER && game.hasGraveAt(row,col)){col=1;}
            prepare(game,type,row,col);((List<?>)get(game,"effects")).clear();game.drainEvents();int sun=game.getSunshine(),cost=game.getPlantCost(type);
            check(game.plant(type,row,col),"合法种植：map="+map+" type="+type+" message="+game.getMessage());covered.add(type);cases++;
            boolean coffee=type==PlantType.COFFEE_BEAN;
            check(game.getEffects().size()==(coffee?0:1),"一株只发一组粒子，咖啡豆不发地面粒子");
            if(!coffee){
                VisualEffect effect=game.getEffects().get(0);boolean water=game.isWaterRow(row);
                check(effect.getKind()==(water?VisualEffect.Kind.PLANTING_WATER:VisualEffect.Kind.PLANTING_DIRT),"地表决定土屑或水花");
                check(effect.getRow()==row && effect.getDuration()==(water?.4:.3) && !effect.isZombieDeath(),"原30/40帧粒子，不作为死亡或占格");
                check(Double.isFinite(effect.getX()) && Double.isFinite(effect.getWorldY()),"花盆/水面/两格升级位置有效");
                game.togglePause();game.update(.1);check(effect.getAge()==0,"暂停冻结粒子");game.togglePause();
                for(int i=0;i<21;i++){game.update(.02);}check(!game.getEffects().contains(effect),"种植粒子按时清理");
            }else if(game.isWaterRow(row)){
                var events=game.drainEvents();check(events.contains(GameEvent.PLANT) && !events.contains(GameEvent.PLANT_WATER),"水上咖啡仍是原版飞行种植声");
            }
            if(!game.isConveyor()){check(game.getSunshine()==sun-cost,"公共费用未变化："+type);}
            int effects=game.getEffects().size();check(!game.plant(type,-1,col) && game.getEffects().size()==effects,"无效种植不冒粒子");
        }}
        check(covered.equals(EnumSet.allOf(PlantType.class)),"覆盖全部48种植物");snapshot();
        System.out.println("PASS: "+cases+" legal planting cases/all 48 plants/six scene paths; shared dirt/water/coffee exclusions, native duration, pause/cleanup, invalid input, costs and saved particle age");
    }
    public static GameModel board(int map)throws Exception{
        GameModel game=switch(map){case 1->new GameModel(LevelConfig.NINTH,42);case 2->GameModel.poolSurvival(42);
            case 3->GameModel.roofSurvival(42);case 4->GameModel.columnChallenge(42);case 5->GameModel.bossChallenge(42);default->GameModel.survival(42);};
        game.start();set(game,"seedDeck",new ArrayList<>(List.of(PlantType.values())));set(game,"sunshine",100000);set(game.getWaves(),"timer",100000.0);return game;
    }
    private static void prepare(GameModel g,PlantType type,int row,int col)throws Exception{
        if(type==PlantType.FLOWER_POT && g.getFlowerPot(row,col)!=null){check(g.shovel(row,col),"铲除初始空盆后检查实际种盆");}
        if(g.isRoof() && type!=PlantType.FLOWER_POT){
            if(g.getFlowerPot(row,col)==null){check(g.plant(PlantType.FLOWER_POT,row,col),"屋顶底座");}
            if(type==PlantType.COB_CANNON && g.getFlowerPot(row,col+1)==null){((Map<?,?>)get(g,"plantCooldowns")).clear();check(g.plant(PlantType.FLOWER_POT,row,col+1),"屋顶右底座");}
        }
        if(g.isWaterRow(row) && type!=PlantType.LILY_PAD && type!=PlantType.SEA_SHROOM && type!=PlantType.TANGLE_KELP){
            check(g.plant(PlantType.LILY_PAD,row,col),"水中底座");
            if(type==PlantType.COB_CANNON){((Map<?,?>)get(g,"plantCooldowns")).clear();check(g.plant(PlantType.LILY_PAD,row,col+1),"双格右底座");}
        }
        if(type==PlantType.COB_CANNON){((Plant[][])get(g,"plants"))[row][col]=new KernelPult(row,col);((Plant[][])get(g,"plants"))[row][col+1]=new KernelPult(row,col+1);}
        else if(type.upgradeBase()!=null && type!=PlantType.CATTAIL){((Plant[][])get(g,"plants"))[row][col]=type.upgradeBase().create(row,col);}
        if(type==PlantType.COFFEE_BEAN){PuffShroom shroom=new PuffShroom(row,col);shroom.update(0,g);((Plant[][])get(g,"plants"))[row][col]=shroom;}
        if(type==PlantType.IMITATER){set(g,"imitaterTarget",PlantType.PEASHOOTER);}
    }
    private static void snapshot()throws Exception{
        GameModel game=board(0);game.plantPeashooter(2,2);game.update(.1);VisualEffect source=game.getEffects().get(0);
        ByteArrayOutputStream bytes=new ByteArrayOutputStream();try(var out=new ObjectOutputStream(bytes)){out.writeObject(game);}
        try(var in=new ObjectInputStream(new ByteArrayInputStream(bytes.toByteArray()))){GameModel copy=(GameModel)in.readObject();var saved=copy.getEffects().get(0);
            check(saved.getAge()==source.getAge() && saved.getPlantingVariant()==source.getPlantingVariant() && saved.getWorldY()==source.getWorldY(),"存档保留粒子位置、时间和变化组");}
    }
    private static Object get(Object o,String name)throws Exception{var f=o.getClass().getDeclaredField(name);f.setAccessible(true);return f.get(o);}
    private static void set(Object o,String name,Object value)throws Exception{var f=o.getClass().getDeclaredField(name);f.setAccessible(true);f.set(o,value);}
    private static void check(boolean ok,String message){if(!ok){throw new AssertionError(message);}}
}
