package pvz;
import java.util.List;
import pvz.model.*;

/** 检查实际碰撞/啃食产生的声音事件，不只核对音频文件名。 */
public final class CombatFeedbackTest {
    private CombatFeedbackTest(){ }
    public static void main(String[] args){
        check(hit(new NormalZombie(2,600),false).contains(GameEvent.HIT),"普通身体命中");
        for(Zombie z:List.of(new ConeheadZombie(2,600),new FootballZombie(2,600))){List<GameEvent> events=hit(z,false);check(events.contains(GameEvent.PLASTIC_HIT) && events.contains(GameEvent.HIT) && !events.contains(GameEvent.ARMOR_BREAK),"头盔受击不同于掉盔/破甲");}
        for(Zombie z:List.of(new BucketheadZombie(2,600),new ScreenDoorZombie(2,600))){List<GameEvent> events=hit(z,false);check(events.contains(GameEvent.METAL_HIT) && !events.contains(GameEvent.HIT),"金属盾牌命中");}
        check(hit(new NewspaperZombie(2,600),false).contains(GameEvent.PAPER_HIT),"命中报纸");
        NewspaperZombie paper=new NewspaperZombie(2,600);paper.takeDamage(145);check(hit(paper,false).contains(GameEvent.PAPER_HIT),"击破报纸的一发仍使用纸张声音");
        for(Zombie z:List.of(new NormalZombie(2,600),new ConeheadZombie(2,600),new BucketheadZombie(2,600))){List<GameEvent> events=hit(z,true);check(events.contains(GameEvent.FIRE_HIT) && !events.contains(GameEvent.HIT),"燃烧豌豆使用独立燃烧命中");}
        ScreenDoorZombie brokenDoor=new ScreenDoorZombie(2,600);brokenDoor.takeDamage(1090);List<GameEvent> doorImpact=hit(brokenDoor,true);check(doorImpact.contains(GameEvent.METAL_HIT) && !doorImpact.contains(GameEvent.FIRE_HIT),"击碎铁门的一发仍按命中前的金属材质处理");
        List<GameEvent> vehicle=hit(new Zomboni(2,600),true);check(vehicle.contains(GameEvent.VEHICLE_HIT) && !vehicle.contains(GameEvent.FIRE_HIT),"冰车免疫火球溅射且保留车辆金属命中");
        check(bite(PlantType.WALL_NUT,false).contains(GameEvent.BITE_SOFT),"啃坚果用软咬声");
        check(bite(PlantType.SUNFLOWER,false).contains(GameEvent.BITE),"普通植物用普通咬声");
        List<GameEvent> last=bite(PlantType.WALL_NUT,true);check(last.contains(GameEvent.PLANT_EATEN) && !last.contains(GameEvent.BITE_SOFT) && !last.contains(GameEvent.BITE),"最后一口只播放吞咽");
        for(LobbedProjectile.Kind kind:new LobbedProjectile.Kind[]{LobbedProjectile.Kind.KERNEL,LobbedProjectile.Kind.BUTTER}){
            GameModel g=new GameModel(LevelConfig.EIGHTH,42L);g.start();NormalZombie gone=new NormalZombie(2,600);g.addLobbedProjectile(new LobbedProjectile(new KernelPult(2,0),gone,kind));g.drainEvents();for(int i=0;i<75;i++){g.update(.02);}check(g.drainEvents().contains(kind==LobbedProjectile.Kind.KERNEL?GameEvent.KERNEL_HIT:GameEvent.BUTTER_HIT) && gone.getHealth()==100,"投掷落空仍播放落地声，不伤害不存在的目标");
        }
        System.out.println("PASS: real flesh/cone/football/metal/paper/fire/vehicle collisions, broken-paper impact, nut soft bite and one final gulp");
    }
    private static List<GameEvent> hit(Zombie zombie,boolean fire){GameModel g=new GameModel(LevelConfig.EIGHTH,42L);g.start();g.addZombie(zombie);Projectile pea=new Projectile(2,600-zombie.getProjectileRadius()-2);if(fire){pea.passTorch(0);}g.addProjectile(pea);g.drainEvents();g.update(.02);return g.drainEvents();}
    private static List<GameEvent> bite(PlantType type,boolean last){GameModel g=new GameModel(LevelConfig.EIGHTH,42L);g.start();check(g.plant(type,2,2),"种植啃食样本");Plant p=g.getPlant(2,2);if(last){p.takeDamage(p.getHealth()-1);}g.addZombie(new NormalZombie(2,p.getX()+47));g.drainEvents();g.update(.02);return g.drainEvents();}
    private static void check(boolean value,String text){if(!value){throw new AssertionError(text);}}
}
