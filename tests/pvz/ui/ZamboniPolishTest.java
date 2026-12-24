package pvz.ui;

import java.awt.*;
import java.awt.image.BufferedImage;
import java.nio.file.*;
import java.util.List;
import javax.imageio.ImageIO;
import pvz.model.*;

/** 原版行为的回归：驱车碾压、投篮连接点、黄油、三行溅射与车辆专属事件。 */
public final class ZamboniPolishTest {
    private ZamboniPolishTest(){ }
    public static void main(String[] args)throws Exception{
        crush();instantPlants();projectiles();vehicleSounds();
        GameAssets assets=new GameAssets();assets.prepareGameplay();ice(assets);flatRender(assets);gallery(assets);
        System.out.println("PASS: crush overlap/quarter-height ground layer/5s expiry, cherry immunity/armed mine, body-centred larger pults/basket release, butter head tracks, multi-target 3-row melon splash, stable tiled ice, vehicle impact/explosion events and render gallery");
    }
    private static GameModel game(){GameModel g=new GameModel(LevelConfig.EIGHTH,42L);g.start();return g;}
    private static void crush()throws Exception{
        GameModel g=game();check(g.plantSunflower(2,5),"种植向日葵");double front = VehicleGeometry.front(new Zomboni(2,0),g);
        double contact = g.getPlant(2,5).getContactX() + 25;
        Zomboni car=new Zomboni(2,contact-18-front);g.addZombie(car);step(g,.02);
        check(g.getPlant(2,5)!=null,"尚未重叠20像素不能提前压扁");step(g,.6);
        check(g.getPlant(2,5)==null && !car.isEating(),"重叠后直接碾压，不啃食");
        VisualEffect flat=g.getEffects().stream().filter(e->e.getKind()==VisualEffect.Kind.CRUSHED_PLANT).findFirst().orElseThrow();
        check(flat.getDuration()==5 && flat.getX()==517,"原地压扁保留5秒");
        check(!g.drainEvents().contains(GameEvent.PLANT_EATEN),"压扁不能伴随吞咽");
        car.takeDamage(10000);step(g,4);check(g.getEffects().contains(flat),"不会在半秒内消失");step(g,1.1);check(!g.getEffects().contains(flat),"五秒到期清理");
        GameModel two=game();Plant[][] plants=plants(two);plants[2][4]=new Sunflower(2,4);plants[2][5]=new Sunflower(2,5);
        two.crushPlants(new Zomboni(2,510),600);check(two.getPlant(2,5)==null && two.getPlant(2,4)!=null,"同次碾压仅处理一个格子");
    }
    private static void instantPlants()throws Exception{
        GameModel cherry=game();CherryBomb bomb=new CherryBomb(2,5);plants(cherry)[2][5]=bomb;Zomboni car=new Zomboni(2,570);cherry.addZombie(car);step(cherry,.1);
        check(cherry.getPlant(2,5)==bomb && bomb.isAlive() && !bomb.hasExploded(),"樱桃免疫碾压且不被强制提前引爆");step(cherry,.94);
        check(!car.isAlive() && cherry.getPlant(2,5)==null,"正常引信结束炸毁冰车");
        check(cherry.getEffects().stream().noneMatch(e->e.getKind()==VisualEffect.Kind.CRUSHED_PLANT),"樱桃不能留下压扁残骸");
        GameModel armed=game();PotatoMine mine=new PotatoMine(2,5);mine.update(14,armed);plants(armed)[2][5]=mine;Zomboni driver=new Zomboni(2,570);armed.addZombie(driver);step(armed,.02);
        check(mine.hasExploded() && !driver.isAlive(),"已武装地雷接触驱车碾压会引爆");
        GameModel unarmed=game();plants(unarmed)[2][5]=new PotatoMine(2,5);unarmed.addZombie(new Zomboni(2,570));step(unarmed,.02);
        check(unarmed.getPlant(2,5)==null && unarmed.getZombies().get(0).isAlive(),"未武装地雷可被碾压");
    }
    private static void projectiles()throws Exception{
        for(LobbedProjectile.Kind kind:LobbedProjectile.Kind.values()){
            PultPlant plant=kind==LobbedProjectile.Kind.MELON?new MelonPult(2,2):new KernelPult(2,2);Zombie zombie=new NormalZombie(2,650);
            LobbedProjectile shot=new LobbedProjectile(plant,zombie,kind);ActorGeometry.Offset basket=ActorGeometry.launch(kind);
            near(shot.getX(),plant.getX()+basket.x(),"弹丸从原生篮子连接点释放");near(shot.getHeight(),-basket.y(),"弹丸高度与持有物一致");
            shot.update(10);near(shot.getHeight(),-(40+ActorGeometry.head(zombie).y()*.92),"弹道落在头部而非脚边");
            check(shot.getWidth()>=(kind==LobbedProjectile.Kind.MELON?48:kind==LobbedProjectile.Kind.BUTTER?40:18),"弹丸显示尺寸");
        }
        check(ActorGeometry.pultScale(PlantType.KERNEL_PULT)>.9 && ActorGeometry.pultScale(PlantType.MELON_PULT)>.9,"两投手按本体放大");
        for(Zombie z:List.of(new NormalZombie(2,600),new ConeheadZombie(2,600),new FootballZombie(2,600),new NewspaperZombie(2,600),new PoleVaultingZombie(2,600))){
            ActorGeometry.Offset head=ActorGeometry.head(z);check(head.y()<-85 && head.y()>-155,"黄油连接实际头轨道，不固定行高");
        }
        GameModel splash=game();NormalZombie target=new NormalZombie(2,600),same=new NormalZombie(2,640),up=new NormalZombie(1,590),down=new NormalZombie(3,620),far=new NormalZombie(0,600),away=new NormalZombie(3,810);
        for(Zombie z:List.of(target,same,up,down,far,away)){splash.addZombie(z);}splash.addLobbedProjectile(new LobbedProjectile(new MelonPult(2,1),target,LobbedProjectile.Kind.MELON));step(splash,1.45);
        check(target.getHealth()==20 && same.getHealth()==74 && up.getHealth()==74 && down.getHealth()==74,"西瓜直接80、同排及上下排范围内各26");
        check(far.getHealth()==100 && away.getHealth()==100,"不溅射两排外或横向范围外");
        GameModel butter=game();NormalZombie z=new NormalZombie(2,600);butter.addZombie(z);butter.addLobbedProjectile(new LobbedProjectile(new KernelPult(2,1),z,LobbedProjectile.Kind.BUTTER));step(butter,1.4);
        check(z.isButtered() && z.getHealth()==60,"真实黄油落地造成40伤害并定身");
    }
    private static void vehicleSounds(){
        GameModel g=game();Zomboni car=new Zomboni(2,600);g.addZombie(car);g.drainEvents();g.addProjectile(new Projectile(2,526));step(g,.04);
        List<GameEvent> events=g.drainEvents();check(events.contains(GameEvent.VEHICLE_HIT) && !events.contains(GameEvent.HIT) && !events.contains(GameEvent.METAL_HIT),"豌豆命中冰车只选车辆专属受击事件");
        g.addLobbedProjectile(new LobbedProjectile(new KernelPult(2,1),car,LobbedProjectile.Kind.KERNEL));step(g,1.4);check(g.drainEvents().contains(GameEvent.VEHICLE_HIT),"玉米越顶命中车辆也必须触发shieldhit");
        car.takeDamage(10000);step(g,.02);check(g.drainEvents().stream().filter(e->e==GameEvent.VEHICLE_EXPLOSION).count()==1,"冰车销毁只爆炸一次");
        check(g.getEffects().stream().anyMatch(e->e.getKind()==VisualEffect.Kind.ZAMBONI_DEATH) && !g.getZombies().contains(car),"立刻移除整车，交给碎片爆炸");
        step(g,.02);check(!g.drainEvents().contains(GameEvent.VEHICLE_EXPLOSION),"下一帧不重复爆炸");
    }
    private static void ice(GameAssets assets){
        BufferedImage a=new BufferedImage(846,410,BufferedImage.TYPE_INT_ARGB),b=new BufferedImage(846,410,BufferedImage.TYPE_INT_ARGB);
        Graphics2D ga=a.createGraphics(),gb=b.createGraphics();assets.drawIceTrail(ga,370,2,30);assets.drawIceTrail(gb,260,2,30);ga.dispose();gb.dispose();
        int opaque=0;for(int y=180;y<240;y++){for(int x=410;x<840;x++){check(a.getRGB(x,y)==b.getRGB(x,y),"车前进后远端冰纹仍固定，不能拉伸或跳变");if((a.getRGB(x,y)>>>24)>100){opaque++;}}}
        check(opaque>5000,"原生冰面与端帽均有内容");
    }
    private static void flatRender(GameAssets assets)throws Exception{
        GameModel game=game();
        // 单独测量植株轮廓，不把刚种下的泥土粒子计入压扁后的高度。
        plants(game)[2][5]=new Sunflower(2,5);
        GamePanel panel=new GamePanel(game,assets,()->{});
        var draw=GamePanel.class.getDeclaredMethod("drawEntities",Graphics2D.class);draw.setAccessible(true);Rectangle[] bounds=new Rectangle[2];
        for(int i=0;i<2;i++){
            BufferedImage image=new BufferedImage(846,410,BufferedImage.TYPE_INT_ARGB);Graphics2D g=image.createGraphics();draw.invoke(panel,g);g.dispose();
            int left=600,right=0,top=410,bottom=0;for(int y=90;y<290;y++){for(int x=440;x<590;x++){if((image.getRGB(x,y)>>>24)>100){left=Math.min(left,x);right=Math.max(right,x);top=Math.min(top,y);bottom=Math.max(bottom,y);}}}
            bounds[i]=new Rectangle(left,top,right-left+1,bottom-top+1);if(i==0){game.crushPlants(new Zomboni(2,570),570);}
        }
        check(bounds[1].height<=bounds[0].height*.35 && bounds[1].height>=bounds[0].height*.18,"实际残骸图约四分之一高度 "+java.util.Arrays.toString(bounds));
        check(Math.abs(bounds[1].width-bounds[0].width)<=3,"压扁不能横向膨胀");check(Math.abs(bounds[1].getMaxY()-bounds[0].getMaxY())<=5,"压扁脚底仍在原地面（GIF透明边与统一脚底锚点至多5像素）");
    }
    private static void gallery(GameAssets assets)throws Exception{
        BufferedImage sheet=new BufferedImage(1200,750,BufferedImage.TYPE_INT_RGB);Graphics2D g=sheet.createGraphics();g.setColor(new Color(133,178,75));g.fillRect(0,0,1200,750);g.setColor(new Color(35,55,27));g.setFont(new Font("Microsoft YaHei",Font.PLAIN,17));
        for(int i=0;i<5;i++){
            int x=110+i*235;double action=i==0?-1:(i-1)*.16;g.setColor(new Color(62,111,46));g.drawLine(x,15,x,300);
            Graphics2D p=(Graphics2D)g.create();p.translate(x,150);p.scale(.9,.9);p.translate(-x,-150);assets.drawPult(p,PlantType.KERNEL_PULT,x,115,0,action,true);p.dispose();
            p=(Graphics2D)g.create();p.translate(x,290);p.scale(.9,.9);p.translate(-x,-290);assets.drawPult(p,PlantType.MELON_PULT,x,255,0,action,false);p.dispose();
            g.setColor(Color.BLACK);g.drawString(i==0?"待机（本体居中）":"抛投 "+String.format(java.util.Locale.ROOT,"%.2fs",action),x-70,325);
        }
        GameModel butter=game();for(int i=0;i<5;i++){Zombie z=switch(i){case 0->new NormalZombie(2,120+i*220);case 1->new ConeheadZombie(2,120+i*220);case 2->new FootballZombie(2,120+i*220);case 3->new NewspaperZombie(2,120+i*220);default->new PoleVaultingZombie(2,120+i*220);};z.applyButter();butter.addZombie(z);}
        GamePanel panel=new GamePanel(butter,assets,()->{});var draw=GamePanel.class.getDeclaredMethod("drawZombie",Graphics2D.class,Zombie.class);draw.setAccessible(true);
        Graphics2D actors=(Graphics2D)g.create();actors.translate(0,215);for(Zombie z:butter.getZombies()){draw.invoke(panel,actors,z);}actors.dispose();g.setColor(Color.BLACK);g.drawString("黄油附着头顶，保留完整的方块和滴边",45,530);
        for(int i=0;i<5;i++){VisualEffect e=new VisualEffect(VisualEffect.Kind.ZAMBONI_DEATH,120+i*235,2,null);e.update(i*.16);assets.drawCarDeath(g,e,730);g.setColor(Color.BLACK);g.drawString("车辆爆炸 "+(i*.16)+"s",50+i*235,747);}
        g.dispose();ImageIO.write(sheet,"png",Path.of("out/zamboni-polish-gallery.png").toFile());
        GameModel board=game();Plant[][] plants=plants(board);plants[1][1]=new KernelPult(1,1);plants[2][1]=new MelonPult(2,1);plants[3][5]=new Sunflower(3,5);board.addZombie(new NormalZombie(1,680));board.addZombie(new BucketheadZombie(2,700));board.addZombie(new Zomboni(3,575));step(board,.7);
        GamePanel field=new GamePanel(board,assets,()->{});field.setSize(1160,680);BufferedImage scene=new BufferedImage(1160,680,BufferedImage.TYPE_INT_RGB);Graphics2D paint=scene.createGraphics();field.paint(paint);paint.dispose();ImageIO.write(scene,"png",Path.of("out/zamboni-polish-board.png").toFile());
    }
    private static Plant[][] plants(GameModel game)throws Exception{var field=GameModel.class.getDeclaredField("plants");field.setAccessible(true);return (Plant[][])field.get(game);}
    private static void step(GameModel game,double seconds){for(int i=0;i<(int)Math.round(seconds/.02);i++){game.update(.02);}}
    private static void near(double a,double b,String text){check(Math.abs(a-b)<.00001,text);}
    private static void check(boolean value,String text){if(!value){throw new AssertionError(text);}}
}
