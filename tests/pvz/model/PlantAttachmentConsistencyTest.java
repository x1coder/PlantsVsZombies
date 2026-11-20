package pvz.model;

import java.util.*;

/** 从真正的植物更新取得尖刺，检查坡面发射和两格炮口，并遍历全部复制目标。 */
public final class PlantAttachmentConsistencyTest {
    private PlantAttachmentConsistencyTest(){ }
    public static void main(String[] args)throws Exception{
        for(int map=0;map<5;map++){for(boolean high:new boolean[]{false,true}){cactus(map,high);}}
        for(PlantType type:PlantType.values()){
            if(type==PlantType.IMITATER){continue;}Plant p=type.create(2,2);double targetHealth=p.getMaxHealth();p.imitate();p.takeDamage(50);
            check(p.getHealth()==250 && p.isTransforming(),"变身前使用模仿者本体生命");
            if(p instanceof Pumpkin shell){check(shell.getDamageStage()==0 && !shell.canReplace(),"300生命模仿者不误判为残血外壳");}
            p.updateImitation(Imitater.TRANSFORM_SECONDS+.01,GameModel.roofSurvival(42));
            check(!p.isTransforming() && p.isImitated() && p.getHealth()==targetHealth && p.getMaxHealth()==targetHealth,"目标恢复自己的完整属性："+type);
        }
        copiedPot();cob();
        System.out.println("PASS: shared low/high cactus mouths on lawn/night/pool/roof/column, all44 imitater targets and full target health, copied-pot readiness, slope/flat two-tile cannon launch projection");
    }
    static GameModel board(int map)throws Exception{
        GameModel g=switch(map){case 1->new GameModel(LevelConfig.NINTH,42);case 2->GameModel.poolSurvival(42);case 3->GameModel.roofSurvival(42);case 4->GameModel.columnChallenge(42);default->GameModel.survival(42);};
        g.start();set(g,"seedDeck",new ArrayList<>(Arrays.asList(PlantType.values())));set(g,"sunshine",100000);set(g.getWaves(),"timer",100000.0);return g;
    }
    private static void cactus(int map,boolean high)throws Exception{
        GameModel g=board(map);int row=1,col=4;check(g.plant(PlantType.CACTUS,row,col),"仙人掌可种在本地图陆地花盆中");
        g.addZombie(high?new BalloonZombie(row,730):new NormalZombie(row,730));
        for(int i=0;i<150 && g.getProjectiles().isEmpty();i++){g.update(.02);}check(!g.getProjectiles().isEmpty(),"真实攻击发出尖刺");
        Projectile shot=g.getProjectiles().get(0);var mouth=ActorGeometry.cactusLaunch(high);
        check(shot.isCactus() && shot.isHighSpike()==high && shot.getDamage()==40,"保持既有强化穿透尖刺规则");
        double x=shot.drawX(0),y=shot.visualLaunchY(Double.NaN),plantX=g.plantVisualX(PlantType.CACTUS,row,col);
        if(g.isRoof()){
            check(Math.abs(PlantPlacement.roofX(x)-PlantPlacement.roofX(plantX)-mouth.x())<.01,"屋顶水平嘴部连接点");
            check(Math.abs(shot.getRoofY()-PlantPlacement.roofPottedPlantY(PlantType.CACTUS,row,col)-mouth.y())<.01,"坡面高度来自种植列，不使用第零列");
        }else{
            check(Math.abs(x-plantX-mouth.x()*g.actorWidthScale())<.01,"草坪和泳池共用嘴部连接点");
            double expected=(row+.5)*GameConfig.CELL_HEIGHT+g.plantVisualOffset(PlantType.CACTUS,row,col)+mouth.y();check(Math.abs(y-expected)<.01,"平射高度固定在发射时嘴部");
        }
    }
    private static void copiedPot()throws Exception{
        GameModel g=board(3);set(g,"imitaterTarget",PlantType.FLOWER_POT);check(g.plant(PlantType.IMITATER,2,7),"复制花盆可种在裸屋面");
        check(!g.plant(PlantType.PEASHOOTER,2,7),"未变成花盆之前不能作为支撑");for(int i=0;i<165;i++){g.update(.02);}check(g.plant(PlantType.PEASHOOTER,2,7),"完成变身后可种植物");
    }
    private static void cob()throws Exception{
        for(int col:new int[]{0,3,5}){
            GameModel g=board(3);CobCannon cannon=new CobCannon(2,col);var mouth=ActorGeometry.cobLaunch();
            CobProjectile shot=new CobProjectile(cannon,650,205,g.plantVisualX(PlantType.COB_CANNON,col),g.plantVisualOffset(PlantType.COB_CANNON,2,col),g.actorWidthScale(),true);
            double center=PlantPlacement.roofX(g.plantVisualX(PlantType.COB_CANNON,2,col))+PlantPlacement.ROOF_CELL_WIDTH/2.0;
            check(Math.abs(PlantPlacement.roofX(shot.getX())-center-mouth.x())<.01,"两格炮口使用屋顶80像素格宽");
            check(Math.abs(PlantPlacement.roofY(shot.getX(),shot.getY())-PlantPlacement.roofPottedPlantY(PlantType.COB_CANNON,2,col)-mouth.y())<.01,"炮口高度随坡面变换一致");
        }
    }
    static void set(Object o,String name,Object value)throws Exception{var f=o.getClass().getDeclaredField(name);f.setAccessible(true);f.set(o,value);}
    private static void check(boolean value,String message){if(!value){throw new AssertionError(message);}}
}
