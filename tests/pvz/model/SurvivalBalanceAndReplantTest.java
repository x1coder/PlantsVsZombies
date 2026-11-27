package pvz.model;

import java.io.*;
import java.util.*;

/** 验证真实补种、分层占位、炮弹落地伤害，以及生存波间计时和存档。 */
public final class SurvivalBalanceAndReplantTest {
    private SurvivalBalanceAndReplantTest(){ }
    public static void main(String[] args)throws Exception{
        replantTypes();layers();guards();graveAndCoffee();cannonFootprint();damage();
        for(int map=0;map<3;map++){for(boolean crowded:new boolean[]{false,true}){pacing(map,crowded);}}
        System.out.println("PASS: damaged same-type replant/cost/cooldown/imitater, support-shell layers and coffee, cannon right-half footprint, all-mode2700 blast, survival12-18s rests/slower batches/two-second leaders and saved timing");
    }
    private static GameModel board(int map)throws Exception{
        GameModel g=switch(map){case 1->GameModel.poolSurvival(42);case 2->GameModel.roofSurvival(42);case 3->GameModel.columnChallenge(42);case 4->GameModel.bossChallenge(42);default->GameModel.survival(42);};
        g.start();set(g,"seedDeck",new ArrayList<>(Arrays.asList(PlantType.values())));set(g,"sunshine",100000);set(g.getWaves(),"timer",100000.0);return g;
    }
    private static Plant[][] plants(GameModel g)throws Exception{return (Plant[][])get(g,"plants");}
    private static void clearCooldown(GameModel g)throws Exception{((Map<?,?>)get(g,"plantCooldowns")).clear();}
    private static void replantTypes()throws Exception{
        for(PlantType type:PlantType.values()){
            if(type==PlantType.IMITATER || type==PlantType.COFFEE_BEAN || type==PlantType.GRAVE_BUSTER){continue;}
            boolean water=type.isAquatic() || type==PlantType.CATTAIL;GameModel g=board(water?1:0);int row=2,col=3;Plant old=type.create(row,col);
            if(type==PlantType.LILY_PAD){((LilyPad[][])get(g,"lilyPads"))[row][col]=(LilyPad)old;}
            else if(type==PlantType.PUMPKIN){Pumpkin[][] shells=new Pumpkin[5][9];shells[row][col]=(Pumpkin)old;set(g,"pumpkins",shells);}
            else if(type==PlantType.FLOWER_POT){FlowerPot[][] pots=new FlowerPot[5][9];pots[row][col]=(FlowerPot)old;set(g,"flowerPots",pots);}
            else{plants(g)[row][col]=old;}
            check(!g.canPlantAt(type,row,col),"满血同种不覆盖："+type);old.takeDamage(old.getMaxHealth()*.8);
            check(g.canPlantAt(type,row,col),"受伤同种可补种："+type);int sun=g.getSunshine();check(g.plant(type,row,col),"实际补种成功："+type);
            Plant fresh=switch(type){case PUMPKIN->g.getPumpkin(row,col);case FLOWER_POT->g.getFlowerPot(row,col);case LILY_PAD->g.getLilyPad(row,col);default->g.getPlant(row,col);};
            check(fresh!=old && fresh.getHealth()==fresh.getMaxHealth(),"换成同种满血植物："+type);
            check(g.getSunshine()==sun-type.getCost() && g.getPlantCooldown(type)==type.getCooldown(),"正常收费与冷却："+type);
            fresh.takeDamage(1);check(!g.plant(type,row,col),"受伤也不能跳过卡片冷却："+type);
        }
    }
    private static void layers()throws Exception{
        for(int map=0;map<3;map++){
            GameModel g=board(map);int row=2,col=3;Plant support;
            if(map==1){support=PlantType.LILY_PAD.create(row,col);((LilyPad[][])get(g,"lilyPads"))[row][col]=(LilyPad)support;}
            else{support=PlantType.FLOWER_POT.create(row,col);if(get(g,"flowerPots")==null){set(g,"flowerPots",new FlowerPot[5][9]);}((FlowerPot[][])get(g,"flowerPots"))[row][col]=(FlowerPot)support;}
            Peashooter pea=new Peashooter(row,col);pea.takeDamage(pea.getMaxHealth()*.7);plants(g)[row][col]=pea;
            Pumpkin shell=new Pumpkin(row,col);Pumpkin[][] shells=new Pumpkin[g.getBoardRows()][9];shells[row][col]=shell;set(g,"pumpkins",shells);
            check(g.plant(PlantType.PEASHOOTER,row,col) && g.getPumpkin(row,col)==shell,"上层补种保留外壳");Plant main=g.getPlant(row,col);
            check((map==1?g.getLilyPad(row,col):g.getFlowerPot(row,col))==support,"上层补种保留支撑");
            support.takeDamage(1);check(g.plant(support.getType(),row,col),"支撑受伤可在植物下方补种");
            check(g.getPlant(row,col)==main && g.getPumpkin(row,col)==shell,"支撑补种保留上层与外壳");
            shell.takeDamage(1);check(shell.getDamageStage()==0,"可换壳不等于提前显示裂纹");check(g.plant(PlantType.PUMPKIN,row,col),"轻微受伤外壳也可换新");
            check(g.getPlant(row,col)==main && g.getPumpkin(row,col).getHealth()==Pumpkin.HEALTH,"换壳保留上层植物");
        }
    }
    private static void guards()throws Exception{
        GameModel g=board(0);Peashooter pea=new Peashooter(2,3);plants(g)[2][3]=pea;pea.takeDamage(pea.getMaxHealth()*.7);
        int sun=g.getSunshine();check(!g.plant(PlantType.SUNFLOWER,2,3) && g.getSunshine()==sun,"不能用异种覆盖受伤植物");
        set(g,"sunshine",0);check(!g.plant(PlantType.PEASHOOTER,2,3) && g.getPlant(2,3)==pea,"阳光不足不替换");set(g,"sunshine",1000);
        pea.setGrabbedByBungee(true);check(!g.canPlantAt(PlantType.PEASHOOTER,2,3),"蹦极抓住时不能替换目标");pea.setGrabbedByBungee(false);
        pea.imitate();pea.takeDamage(100);check(!g.canPlantAt(PlantType.PEASHOOTER,2,3),"变身中的本体不按残血目标替换");
        GameModel copy=board(0);Peashooter original=new Peashooter(2,3);original.takeDamage(original.getMaxHealth()*.5);plants(copy)[2][3]=original;set(copy,"imitaterTarget",PlantType.PEASHOOTER);
        check(copy.plant(PlantType.IMITATER,2,3) && copy.getPlant(2,3).isTransforming(),"复制卡补种仍执行变身");
        check(copy.getPlantCooldown(PlantType.IMITATER)>0 && copy.getPlantCooldown(PlantType.PEASHOOTER)==0,"复制卡独立冷却");
        GameModel water=board(1);TangleKelp kelp=new TangleKelp(2,3);plants(water)[2][3]=kelp;NormalZombie swimmer=new NormalZombie(2,kelp.getX()+10);water.addZombie(swimmer);kelp.update(0,water);kelp.takeDamage(100);
        check(swimmer.isEntangled() && water.plant(PlantType.TANGLE_KELP,2,3) && !swimmer.isEntangled(),"补种活动海草不残留永久绑定");
    }
    private static void graveAndCoffee()throws Exception{
        GameModel g=board(0);set(g,"graveyard",Graveyard.survival(2,3,42));GraveBuster buster=new GraveBuster(2,3);buster.takeDamage(100);plants(g)[2][3]=buster;
        check(g.plant(PlantType.GRAVE_BUSTER,2,3) && g.hasGraveAt(2,3),"墓碑上的受伤吞噬者可换新，墓碑仍由新植物吞噬");
        GameModel coffee=board(0);FumeShroom fume=new FumeShroom(2,3);fume.addCoffee();fume.updateCoffee(CoffeeBean.WAKE_AT+.01,coffee);check(!fume.sleepsIn(coffee),"蘑菇已唤醒");fume.takeDamage(100);plants(coffee)[2][3]=fume;
        check(coffee.plant(PlantType.FUME_SHROOM,2,3) && !coffee.getPlant(2,3).sleepsIn(coffee),"同种补种保留咖啡唤醒状态");
    }
    private static void cannonFootprint()throws Exception{
        for(int map=0;map<3;map++){
            GameModel g=board(map);int row=2,col=3;CobCannon old=new CobCannon(row,col);old.takeDamage(200);plants(g)[row][col]=old;
            if(map==1){LilyPad[][] pads=(LilyPad[][])get(g,"lilyPads");pads[row][col]=new LilyPad(row,col);pads[row][col+1]=new LilyPad(row,col+1);}
            check(g.plant(PlantType.COB_CANNON,row,col+1),"从右半格补种受伤玉米炮");Plant fresh=g.getPlant(row,col);
            check(fresh instanceof CobCannon && fresh!=old && fresh==g.getPlant(row,col+1) && plants(g)[row][col+1]==null,"仍然只保存左格的一门炮");
            check(((CobCannon)fresh).getCannonState()==CobCannon.State.ARMING,"换新炮身重新准备");
            clearCooldown(g);fresh.takeDamage(100);
            if(map==1){((LilyPad[][])get(g,"lilyPads"))[row][col+1]=null;check(!g.canPlantAt(PlantType.COB_CANNON,row,col),"缺少右半格莲叶不能补种炮身");}
            else{g.layIce(row,(col+1)*GameConfig.CELL_WIDTH);check(!g.canPlantAt(PlantType.COB_CANNON,row,col),"右半格冰道不能绕过双格检查");}
        }
    }
    private static void damage()throws Exception{
        for(int map=0;map<5;map++){
            GameModel g=board(map);int row=map==1?0:2;GargantuarZombie giant=new GargantuarZombie(row,650);NormalZombie far=new NormalZombie(row,300);g.addZombie(giant);g.addZombie(far);
            CobProjectile shot=new CobProjectile(new CobCannon(row,0),650,(row+.5)*GameConfig.CELL_HEIGHT);g.addCobProjectile(shot);
            for(int i=0;i<102;i++){g.update(.02);}check(giant.getHealth()==300,"实际落地对巨人造成2700伤害："+map);check(far.getHealth()==100,"不扩大炮弹作用范围："+map);
            check(g.drainEvents().contains(GameEvent.COB_EXPLOSION),"仍有独立落地声音");
        }
    }
    private static void pacing(int map,boolean crowded)throws Exception{
        GameModel g=board(map);set(g,"survivalRound",map==2?20:70);WaveManager waves=new WaveManager(LevelConfig.EIGHTH,42,new int[]{2,60,60});set(g,"waves",waves);
        if(crowded){for(int i=0;i<20;i++){g.addZombie(new NormalZombie(i%5,650+i));}}
        double boundary=-1,warning=-1,leader=-1,lastBatch=-1;int warnings=0,batches=0;boolean saved=false;
        for(int tick=1;tick<30000 && !waves.isFinished();tick++){
            int before=waves.getSpawned();waves.update(.02,g);double time=tick*.02;int added=waves.getSpawned()-before;
            if(boundary<0 && (int)get(waves,"wave")==1 && (int)get(waves,"inWave")==0){boundary=time;set(waves,"timer",1.25);}
            if(!saved && boundary>0 && time-boundary>=3){
                GameModel clone=copy(g);for(int i=0;i<200;i++){waves.update(.02,g);clone.getWaves().update(.02,clone);}
                check(waves.getSpawned()==clone.getWaves().getSpawned() && (double)get(waves,"timer")== (double)get(clone.getWaves(),"timer"),"休整读档按相同剩余时间继续");
                // 直接推进的四秒计入本次测量，不影响后续模拟时钟。
                tick+=200;time=tick*.02;saved=true;
            }
            for(GameEvent e:g.drainEvents()){if(e==GameEvent.HUGE_WAVE){warnings++;if(warning<0){warning=time;}}}
            if(added>0 && waves.getCurrentWave()==2){
                if(leader<0){leader=time;check(added==1,"旗帜单独先行");}
                else{if(lastBatch<0){check(time-leader>=1.98 && time-leader<=2.04,"旗帜领先仍为两秒");}else{check(time-lastBatch>=(map==2?3.7:5.3),"后续群发批次不再急促跳过装填时间："+map+","+crowded+","+(time-lastBatch));}lastBatch=time;batches++;}
            }
            if(!crowded){for(Zombie z:g.getZombies()){z.takeDamage(Double.MAX_VALUE);}}
        }
        check(waves.isFinished() && waves.getSpawned()==122 && warnings==2 && batches>=2,"延长时间但完整生成原预算和两次预警");
        double gap=warning-boundary;check(Math.abs(gap-(crowded?18:12))<.08,"旧短计时也使用新的波间休整："+gap);
    }
    private static Object get(Object object,String name)throws Exception{var field=object.getClass().getDeclaredField(name);field.setAccessible(true);return field.get(object);}
    private static void set(Object object,String name,Object value)throws Exception{var field=object.getClass().getDeclaredField(name);field.setAccessible(true);field.set(object,value);}
    private static GameModel copy(GameModel object)throws Exception{var bytes=new ByteArrayOutputStream();try(var out=new ObjectOutputStream(bytes)){out.writeObject(object);}try(var in=new ObjectInputStream(new ByteArrayInputStream(bytes.toByteArray()))){return (GameModel)in.readObject();}}
    private static void check(boolean condition,String message){if(!condition){throw new AssertionError(message);}}
}
