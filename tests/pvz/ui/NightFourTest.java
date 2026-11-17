package pvz.ui;

import java.awt.Graphics2D;
import java.awt.event.MouseEvent;
import java.awt.image.BufferedImage;
import java.io.*;
import java.nio.file.Path;
import java.util.List;
import javax.imageio.ImageIO;
import pvz.model.*;

public final class NightFourTest {
    public static void main(String[] args)throws Exception{
        for(LevelConfig level:List.of(LevelConfig.NINTH,LevelConfig.TENTH,LevelConfig.ELEVENTH)){
            check(new GameModel(level,42).getGraves().size()==4,"前三关四座");
        }
        GameModel game=new GameModel(LevelConfig.TWELFTH,42);
        var layout=game.getGraves();
        check(layout.size()==7 && layout.stream().filter(g->g.col()==8).count()==3,"第四关七座，末列三座");
        check(!layout.equals(new GameModel(LevelConfig.TWELFTH,43).getGraves()),"不同种子有不同布局");
        game.reset();
        check(layout.equals(game.getGraves()),"同一关重开保留墓位");
        game.start();
        var target=layout.get(0);
        check(!game.plant(PlantType.PEASHOOTER,target.row(),target.col()),"墓碑拦住普通种植");
        check(!game.plant(PlantType.GRAVE_BUSTER,0,0),"吞噬者只接受墓位");

        GameAssets assets=new GameAssets();
        GamePanel panel=new GamePanel(game,assets,()->{});
        panel.setSize(1160,680);
        click(panel,GamePanel.CARD_X+7*GamePanel.CARD_SPACING+25,GamePanel.CARD_Y+30);
        click(panel,GamePanel.lawnViewX((target.col()+.5)*GameConfig.CELL_WIDTH),
                GamePanel.lawnViewY((target.row()+.5)*GameConfig.CELL_HEIGHT));
        check(game.getPlant(target.row(),target.col()) instanceof GraveBuster && game.getSunshine()==225,"实际点卡清墓");
        check(!game.shovel(target.row(),target.col()),"原版铲子不会取消吞墓");
        check(game.drainEvents().contains(GameEvent.GRAVE_CHOMP),"触发啃墓原声");
        int x=GamePanel.lawnViewX((target.col()+.5)*GameConfig.CELL_WIDTH);
        int y=GamePanel.lawnViewY((target.row()+.5)*GameConfig.CELL_HEIGHT);
        BufferedImage stages=new BufferedImage(180*4,220,BufferedImage.TYPE_INT_RGB);
        step(game,.32);
        captureGraveStage(panel,stages,0,x,y);
        step(game,1.08);
        captureGraveStage(panel,stages,1,x,y);
        capture(panel,"grave-buster");
        game=roundTrip(game);
        game.togglePause();
        panel.setModel(game);
        step(game,2.22);
        captureGraveStage(panel,stages,2,x,y);
        step(game,.96);
        captureGraveStage(panel,stages,3,x,y);
        ImageIO.write(stages,"png",output("grave-chew-stages").toFile());
        check(game.getPlant(target.row(),target.col())==null && !game.hasGraveAt(target.row(),target.col()),"读档续啃，墓碑和吞噬者一起移除");
        check(game.canPlantAt(PlantType.PEASHOOTER,target.row(),target.col()),"腾出种植格");

        double flagTime=-1;
        boolean heardRumble=false;
        for(int tick=0;tick<20000 && game.getGraveSpawned()==0;tick++){
            for(Zombie z:game.getZombies()){z.takeDamage(10000);}
            game.update(.02);
            var events=game.drainEvents();
            if(game.getWaves().getCurrentWave()==2 && flagTime<0){
                flagTime=game.getElapsed();
                game=roundTrip(game);
                step(game,3);
                check(game.getGraveSpawned()==0,"暂停读档不提前触发伏兵");
                game.togglePause();
            }
            if(events.contains(GameEvent.GRAVE_RUMBLE)){heardRumble=true;}
        }
        check(flagTime>=0 && Math.abs(game.getElapsed()-flagTime-2.1)<.04,"第一波约2.1秒后出墓");
        int spawned=game.getGraveSpawned();
        check(spawned>=1 && spawned<=2 && heardRumble,"早期大波随机选墓碑，并播放破土声");
        List<Zombie> risen=game.getZombies().stream().filter(Zombie::isRisingFromGrave).toList();
        check(risen.size()==spawned && risen.stream().allMatch(z->z instanceof NormalZombie || z instanceof ConeheadZombie),"只抽普通或路障");
        game=roundTrip(game);
        game.togglePause();
        step(game,1.24);
        check(game.getZombies().stream().filter(Zombie::isRisingFromGrave).count()==spawned,"存档恢复仍在破土");
        panel.setModel(game);
        capture(panel,"grave-rise");
        step(game,.4);
        check(game.getZombies().stream().noneMatch(Zombie::isRisingFromGrave),"破土后接步行");
        captureFumes(assets);
        busterCanBeEaten();
        System.out.println("PASS: night grave layout, actual card placement, saved chewing and rise, early-wave ambush timing, sound cues and fume/gravestone render");
    }
    private static void busterCanBeEaten(){
        GameModel game=new GameModel(LevelConfig.TWELFTH,42);game.start();
        var grave=game.getGraves().get(0);
        check(game.plant(PlantType.GRAVE_BUSTER,grave.row(),grave.col()),"在墓碑上种下吞噬者");
        step(game,.7);
        Plant buster=game.getPlant(grave.row(),grave.col());
        buster.takeDamage(buster.getHealth()-NormalZombie.BITE_DAMAGE);
        game.addZombie(new NormalZombie((grave.row()+1)%5,buster.getX()+18));
        step(game,.1);
        check(buster.isAlive(),"邻行僵尸不能咬到吞噬者");
        Zombie attacker=new NormalZombie(grave.row(),buster.getX()+18);game.addZombie(attacker);
        step(game,.02);
        check(attacker.isEating() && game.getPlant(grave.row(),grave.col())==null && game.hasGraveAt(grave.row(),grave.col()),
                "吞噬者被同格僵尸吃掉时，没清完的墓碑留下");
    }
    private static void captureFumes(GameAssets assets)throws Exception{
        GameModel game=new GameModel(LevelConfig.TWELFTH,42);
        game.start();
        FumeShroom fume=new FumeShroom(1,3);
        GloomShroom gloom=new GloomShroom(3,3);
        game.addZombie(new ScreenDoorZombie(1,540));
        game.addZombie(new ScreenDoorZombie(3,435));
        fume.update(0,game);
        gloom.update(0,game);
        gloom.update(.64,game);
        fume.update(.35,game);
        for(VisualEffect effect:game.getEffects()){effect.update(.10);}
        fume.update(.10,game);
        gloom.update(.10,game);
        gloom.update(.02,game);
        check(game.drainEvents().contains(GameEvent.GLOOM_HIT),"忧郁菇实际命中播放喷气声");
        BufferedImage result=new BufferedImage(650,320,BufferedImage.TYPE_INT_RGB);
        Graphics2D g=result.createGraphics();
        g.setColor(new java.awt.Color(105,152,78));
        g.fillRect(0,0,650,320);
        assets.fumes.plant(g,PlantType.FUME_SHROOM,145,85,0,fume.getActionAge(),fume.getActionDuration(),false);
        assets.fumes.plant(g,PlantType.GLOOM_SHROOM,145,223,0,gloom.getActionAge(),gloom.getActionDuration(),false);
        for(VisualEffect effect:game.getEffects()){
            if(effect.getKind()==VisualEffect.Kind.FUME_CLOUD){assets.fumes.cloud(g,effect,145,85);}
            if(effect.getKind()==VisualEffect.Kind.GLOOM_CLOUD){assets.fumes.cloud(g,effect,145,223);}
        }
        g.dispose();
        ImageIO.write(result,"png",output("fume-nozzles").toFile());
        captureFumeStages(assets);
    }
    private static void captureFumeStages(GameAssets assets)throws IOException{
        GameModel game=new GameModel(LevelConfig.TWELFTH,42);
        game.start();
        check(game.plant(PlantType.FUME_SHROOM,2,3),"实战种植大喷菇");
        FumeShroom fume=(FumeShroom)game.getPlant(2,3);
        game.addZombie(new ScreenDoorZombie(2,680));
        step(game,.38);
        VisualEffect cloud=game.getEffects().stream().filter(effect->effect.getKind()==VisualEffect.Kind.FUME_CLOUD)
                .findFirst().orElseThrow();
        GamePanel panel=new GamePanel(game,assets,()->{});
        panel.setSize(1160,680);
        BufferedImage result=new BufferedImage(540,5*104,BufferedImage.TYPE_INT_RGB);
        BufferedImage frame=new BufferedImage(1160,680,BufferedImage.TYPE_INT_RGB);
        Graphics2D g=result.createGraphics();
        int left=GamePanel.lawnViewX(fume.getX())-51;
        int top=GamePanel.lawnViewY(2.5*GameConfig.CELL_HEIGHT)-52;
        double[] steps={0,.10,.14,.12,.36};
        for(int i=0;i<steps.length;i++){
            step(game,steps[i]);
            if(fume.getActionAge()>=0){
                check(Math.abs(fume.getActionAge()-FumePlant.FORWARD_CLOUD_START-cloud.getAge())<1e-8,
                        "固定步长下喷口和烟雾的计时同步");
            }
            Graphics2D field=frame.createGraphics();
            panel.paint(field);
            field.dispose();
            int y=i*104;
            g.drawImage(frame,0,y,540,y+104,left,top,left+540,top+104,null);
            g.setColor(java.awt.Color.WHITE);
            g.drawString(String.format(java.util.Locale.ROOT,"%.2f s",cloud.getAge()),10,y+14);
        }
        g.dispose();
        ImageIO.write(result,"png",output("fume-stages").toFile());
    }
    private static void captureGraveStage(GamePanel panel,BufferedImage stages,int column,int x,int y){
        BufferedImage frame=new BufferedImage(1160,680,BufferedImage.TYPE_INT_RGB);
        Graphics2D field=frame.createGraphics();
        panel.paint(field);
        field.dispose();
        Graphics2D montage=stages.createGraphics();
        montage.drawImage(frame,column*180,0,column*180+180,220,x-90,y-135,x+90,y+85,null);
        montage.dispose();
    }
    private static void capture(GamePanel panel,String name)throws IOException{
        BufferedImage result=new BufferedImage(1160,680,BufferedImage.TYPE_INT_RGB);
        Graphics2D g=result.createGraphics();
        panel.paint(g);
        g.dispose();
        ImageIO.write(result,"png",output(name).toFile());
    }
    private static Path output(String name){
        String suffix=Boolean.getBoolean("pvz.assets.disabled")?"-fallback":"";
        return Path.of("out","night4-"+name+suffix+".png");
    }
    private static GameModel roundTrip(GameModel game)throws Exception{
        ByteArrayOutputStream bytes=new ByteArrayOutputStream();
        try(var out=new ObjectOutputStream(bytes)){out.writeObject(game);}
        try(var in=new ObjectInputStream(new ByteArrayInputStream(bytes.toByteArray()))){
            GameModel restored=(GameModel)in.readObject();
            restored.prepareToResume();
            return restored;
        }
    }
    private static void click(GamePanel panel,int x,int y){
        panel.dispatchEvent(new MouseEvent(panel,MouseEvent.MOUSE_PRESSED,0,0,x,y,1,false,MouseEvent.BUTTON1));
    }
    private static void step(GameModel game,double seconds){for(int i=0;i<Math.round(seconds/.02);i++){game.update(.02);}}
    private static void check(boolean ok,String message){if(!ok){throw new AssertionError(message);}}
}
