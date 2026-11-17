package pvz.ui;

import java.awt.Component;
import java.awt.Container;
import java.awt.Graphics2D;
import java.awt.event.MouseEvent;
import java.awt.image.BufferedImage;
import java.nio.file.Path;
import javax.imageio.ImageIO;
import javax.swing.JButton;
import javax.swing.SwingUtilities;
import pvz.model.*;

public final class ColumnWindowTest {
    private ColumnWindowTest(){}
    public static void main(String[] args)throws Exception{
        System.setProperty("pvz.save.disabled","true");System.setProperty("pvz.audio.disabled","true");
        SwingUtilities.invokeAndWait(()->{
            GameFrame frame=new GameFrame();
            try{frame.setVisible(true);verify(frame);}catch(Exception ex){throw new IllegalStateException(ex);}
            finally{frame.dispose();}
        });
        System.out.println("PASS: roof preview, planting, native/shared trophy, basketball flight, pogo arm and boss replay");
    }
    private static void verify(GameFrame frame)throws Exception{
        verifyLobbyCredits(frame);
        button(frame,"解谜模式").doClick(0);
        check(button(frame,"坚果保龄球").isShowing(),"第一个小游戏仍在选择页");
        button(frame,"全屏 F11").doClick(0);
        check(frame.isFullscreen() && button(frame,"僵王博士").isShowing(),"解谜选择页按钮打开全屏");
        button(frame,"窗口 F11").doClick(0);
        check(!frame.isFullscreen(),"解谜选择页可切回窗口");
        capture((PuzzleMenuPanel)find(frame,c->c instanceof PuzzleMenuPanel && c.isShowing()),"puzzle-select");
        button(frame,"排山倒海").doClick(0);
        var panel=(ColumnPanel)find(frame,c->c instanceof ColumnPanel && c.isShowing());
        check(panel!=null,"第二个小游戏进入实际屋顶窗口");
        panel.stop();
        var field=ColumnPanel.class.getDeclaredField("game");field.setAccessible(true);
        var game=(GameModel)field.get(panel);
        check(game.getState()==GameState.INTRO,"开场有镜头预览");
        verifyBasketball(panel,field,game,"column-basketball");
        verifyRoofLineup(panel,game);
        step(game,2.8);capture(panel,"column-preview");
        step(game,24);
        check(game.getState()==GameState.RUNNING,"开场进入游戏");
        pick(panel,game,PlantType.MELON_PULT);
        click(panel,80,204);
        for(int row=0;row<5;row++){check(game.getPlant(row,0) instanceof MelonPult,"坡面种植整列");}
        pick(panel,game,PlantType.MAGNET_SHROOM);click(panel,320,175);
        pick(panel,game,PlantType.TALL_NUT);click(panel,560,141);
        pick(panel,game,PlantType.POTATO_MINE);click(panel,640,131);
        step(game,.3);capture(panel,"column-sleeping");
        pick(panel,game,PlantType.COFFEE_BEAN);click(panel,320,175);
        step(game,.4);capture(panel,"column-coffee");
        game.addZombie(new BucketheadZombie(0,755));game.addZombie(new FootballZombie(1,718));
        game.addZombie(new ConeheadZombie(3,770));game.addZombie(new GargantuarZombie(4,815));
        var jack=new JackInTheBoxZombie(2,510,19);game.addZombie(jack);
        step(game,3);
        check(!jack.hasBox(),"实窗中的磁力菇吸走小丑盒后停止炸弹计时");
        var assetsField=ColumnPanel.class.getDeclaredField("assets");assetsField.setAccessible(true);
        var heavyField=GameAssets.class.getDeclaredField("heavyArt");heavyField.setAccessible(true);
        var heavy=(HeavyZombieArt)heavyField.get(assetsField.get(panel));
        var pose=new BufferedImage(140,170,BufferedImage.TYPE_INT_ARGB);
        Graphics2D g=pose.createGraphics();
        g.translate(70-jack.getX(),0);
        check(heavy.zombie(g,jack,154,game.getElapsed(),false)!=Boolean.getBoolean("pvz.assets.disabled"),"去掉盒子仍使用小丑自己的图集");
        g.dispose();
        step(game,9);
        capture(panel,"column-battle");
        frame.toggleFullscreen();
        click(panel,640,34);click(panel,80,540);
        check(game.getPlant(4,0)==null && game.getFlowerPot(4,0)!=null,"全屏最下排能铲，不误铲花盆");
        frame.toggleFullscreen();
        button(frame,"菜单").doClick(0);check(game.getState()==GameState.PAUSED,"实际按钮暂停");
        button(frame,"继续游戏").doClick(0);check(game.getState()==GameState.RUNNING,"暂停恢复");
        panel.stop();
        for(int i=0;i<14000 && game.getState()==GameState.RUNNING;i++){
            for(Zombie zombie:game.getZombies()){zombie.takeDamage(Double.MAX_VALUE);}
            game.update(GameConfig.TICK_SECONDS);
        }
        check(game.getState()==GameState.WON && game.getZombies().isEmpty(),"最后一批清空后显示奖杯");
        var controls=ColumnPanel.class.getDeclaredMethod("controls");controls.setAccessible(true);controls.invoke(panel);
        var prize=ColumnPanel.class.getDeclaredMethod("prize");prize.setAccessible(true);
        var hit=(java.awt.Rectangle)prize.invoke(panel);
        var view=panel.view();
        panel.dispatchEvent(new MouseEvent(panel,MouseEvent.MOUSE_MOVED,0,0,
                view.x+(int)hit.getCenterX()*view.width/800,view.y+(int)hit.getCenterY()*view.height/600,0,false));
        capture(panel,"column-trophy");
        click(panel,(int)hit.getCenterX(),(int)hit.getCenterY());
        var taken=ColumnPanel.class.getDeclaredField("trophyTaken");taken.setAccessible(true);
        check(taken.getBoolean(panel),"屋顶金杯可以从新画面的位置领取");
        var claimAge=ColumnPanel.class.getDeclaredField("claimAge");claimAge.setAccessible(true);claimAge.setDouble(panel,1.6);
        controls.invoke(panel);
        button(frame,"返回解谜模式").doClick(0);
        check(button(frame,"排山倒海").isShowing(),"退出回到两个小游戏选择页");
        button(frame,"排山倒海").doClick(0);
        panel.stop();
        var defeated=(GameModel)field.get(panel);
        step(defeated,8);
        var giant=new GargantuarZombie(2,7.5*GameConfig.CELL_WIDTH+45);
        defeated.addZombie(giant);
        step(defeated,1.45);
        check(defeated.getFlowerPot(2,7)==null,"实窗中巨人把空花盆压到瓦面");
        capture(panel,"column-crushed-pot");
        defeated.addZombie(new BucketheadZombie(1,GameConfig.HOUSE_ENTRY_X-1));
        step(defeated,4.24);
        controls.invoke(panel);
        check(defeated.getState()==GameState.LOST && !defeated.isLossInteractive(),"钻烟囱期间保留过场");
        var entering=capture(panel,"column-chimney");
        step(defeated,1);
        var empty=capture(panel,"column-chimney-empty");
        var lossView=panel.view();
        int changed=0;
        for(int y=35;y<187;y+=4){for(int x=60;x<140;x+=4){
            int px=lossView.x+x*lossView.width/800,py=lossView.y+y*lossView.height/600;
            if(entering.getRGB(px,py)!=empty.getRGB(px,py)){changed++;}
        }}
        check(changed>20,"过场里僵尸出现在烟囱处，并在随后消失");
        step(defeated,5.9);
        controls.invoke(panel);
        check(button(frame,"再玩一次").isShowing(),"过场完成后开放重试");
        button(frame,"返回解谜模式").doClick(0);
        verifyBoss(frame,panel,field);
        button(frame,"返回主菜单").doClick(0);
        check(button(frame,"冒险模式").isShowing(),"继续返回石碑");
    }
    private static void verifyLobbyCredits(GameFrame frame)throws Exception{
        double time=0;
        for(int i=1;i<=180;i++){
            double frameTime=i*.016;
            double audioReport=Math.floor(frameTime/.064)*.064;
            double next=CreditsPanel.followSong(time+.016,.016,audioReport);
            check(next-time>.012 && next-time<.020,"分段返回的声卡时间也不能令画面反复停顿");
            time=next;
        }
        check(Math.abs(time-180*.016)<.08,"连续帧仍然跟得上原曲时间");
        var lobby=(MenuPanel)find(frame,c->c instanceof MenuPanel && c.isShowing());
        capture(lobby,"lobby-credits");
        var adventure=GameFrame.class.getDeclaredField("adventureModel");adventure.setAccessible(true);
        var campaign=(GameModel)adventure.get(frame);
        check(campaign.getState()==GameState.READY,"首次启动就能从大厅看片尾");
        JButton entry=button(frame,"片尾动画");
        entry.dispatchEvent(new MouseEvent(entry,MouseEvent.MOUSE_PRESSED,0,0,
                entry.getWidth()/2,entry.getHeight()/2,1,false,MouseEvent.BUTTON1));
        var ending=(CreditsPanel)find(frame,c->c instanceof CreditsPanel && c.isShowing());
        check(ending!=null && frame.getRootPane().getDefaultButton()==null,"点大厅石牌直接播放片尾");
        var prep=CreditsPanel.class.getDeclaredField("preparation");prep.setAccessible(true);
        ((java.util.concurrent.CompletableFuture<?>)prep.get(ending)).join();
        var tick=CreditsPanel.class.getDeclaredMethod("tick");tick.setAccessible(true);tick.invoke(ending);
        set(ending,"elapsed",CreditsArt.DURATION+.1);tick.invoke(ending);
        button(frame,"返回大厅").doClick(0);
        check(lobby.isShowing() && frame.getRootPane().getDefaultButton()==lobby.getStartButton(),"片尾放完能返回大厅");
        button(frame,"片尾动画").doClick(0);
        frame.getRootPane().getActionMap().get("menu").actionPerformed(null);
        check(lobby.isShowing() && campaign==adventure.get(frame) && campaign.getState()==GameState.READY,
                "Esc 返回大厅，看片尾不会推进冒险进度");
    }
    private static void verifyBoss(GameFrame frame,ColumnPanel panel,java.lang.reflect.Field field)throws Exception{
        button(frame,"僵王博士").doClick(0);
        panel.stop();
        var game=(GameModel)field.get(panel);
        check(panel.isShowing() && game.getBossBattle()!=null,"第三个小游戏可以从解谜页进入");
        verifyBasketball(panel,field,game,"boss-basketball");
        verifyBossConveyor(panel,field,game);
        verifyBossEffects(panel,field,game);
        step(game,6.7);capture(panel,"boss-enter");
        step(game,10);
        pick(panel,game,PlantType.CABBAGE_PULT);
        var view=panel.view();
        panel.dispatchEvent(new MouseEvent(panel,MouseEvent.MOUSE_MOVED,0,0,
                view.x+240*view.width/800,view.y+162*view.height/600,0,false));
        capture(panel,"boss-pot-preview");
        click(panel,240,162);
        check(game.getPlant(0,2) instanceof CabbagePult && game.getPlant(1,2)==null,"窗口中的博士传送带每张只种一格");
        check(game.plant(PlantType.KERNEL_PULT,1,2) && game.plant(PlantType.MELON_PULT,2,2)
                && game.plant(PlantType.FLOWER_POT,3,5) && game.plant(PlantType.CABBAGE_PULT,3,5)
                && game.plant(PlantType.ICE_SHROOM,4,2),"同屏检查两块屋面和多种盆栽");
        capture(panel,"boss-potted-plants");
        capture(panel,"boss-summon");
        for(int i=0;i<5500 && !game.getBossBattle().headExposed();i++){
            for(Zombie zombie:game.getZombies()){zombie.takeDamage(Double.MAX_VALUE);}
            game.update(GameConfig.TICK_SECONDS);
        }
        check(game.getBossBattle().headExposed(),"窗口中的博士会低头");
        capture(panel,"boss-head-down");
        for(int i=0;i<700 && game.getBossBattle().ball()==null;i++){game.update(GameConfig.TICK_SECONDS);}
        check(game.getBossBattle().ball()!=null,"窗口中出现了博士吐出的球");
        capture(panel,"boss-ball");
        button(frame,"菜单").doClick(0);
        check(game.getState()==GameState.PAUSED,"博士关可以暂停");
        button(frame,"全屏 F11").doClick(0);
        check(frame.isFullscreen() && game.getState()==GameState.PAUSED,"暂停菜单可无缝切换全屏");
        button(frame,"窗口 F11").doClick(0);
        check(!frame.isFullscreen() && field.get(panel)==game,"切回窗口保留原对局");
        button(frame,"再玩一次").doClick(0);panel.stop();
        var replay=(GameModel)field.get(panel);
        check(replay.getBossBattle()!=null,"重开保持博士关");
        step(replay,8);
        set(replay.getBossBattle(),"health",0.0);
        step(replay,6.3);
        check(replay.getState()==GameState.WON,"博士战使用同一个获胜奖杯流程");
        var prize=ColumnPanel.class.getDeclaredMethod("prize");prize.setAccessible(true);
        var hit=(java.awt.Rectangle)prize.invoke(panel);
        capture(panel,"boss-trophy");
        click(panel,(int)hit.getCenterX(),(int)hit.getCenterY());
        var taken=ColumnPanel.class.getDeclaredField("trophyTaken");taken.setAccessible(true);
        check(taken.getBoolean(panel),"博士金杯可点击领取");
        var finish=ColumnPanel.class.getDeclaredMethod("finishAward");finish.setAccessible(true);finish.invoke(panel);
        var ending=(CreditsPanel)find(frame,c->c instanceof CreditsPanel && c.isShowing());
        check(ending!=null,"博士奖杯白光结束后进入独立片尾");
        var prep=CreditsPanel.class.getDeclaredField("preparation");prep.setAccessible(true);
        ((java.util.concurrent.CompletableFuture<?>)prep.get(ending)).join();
        var tick=CreditsPanel.class.getDeclaredMethod("tick");tick.setAccessible(true);tick.invoke(ending);
        var artField=CreditsPanel.class.getDeclaredField("art");artField.setAccessible(true);
        if(!Boolean.getBoolean("pvz.assets.disabled")){
            var credits=(CreditsArt)artField.get(ending);
            var checkFrame=new BufferedImage(800,600,BufferedImage.TYPE_INT_ARGB);
            var cg=checkFrame.createGraphics();
            check(credits.draw(cg,21.5) && credits.draw(cg,65) && credits.draw(cg,142),"初代三段时间轴全部可读取");
            cg.dispose();
            credits.draw(checkFrame,84.02);
            java.awt.Color pool=new java.awt.Color(checkFrame.getRGB(250,200));
            check(pool.getBlue()>pool.getRed()*2,"切到夜间泳池后，旧舞台不盖住泳池");
            credits.draw(checkFrame,92.62);
            check(checkFrame.getRGB(700,200)==java.awt.Color.BLACK.getRGB(),"切到独唱时清掉泳池背景和灯光");
            credits.draw(checkFrame,142.83);
            java.awt.Color roof=new java.awt.Color(checkFrame.getRGB(250,134));
            check(roof.getRed()>roof.getGreen(),"切换前仍绘制屋顶镜头");
            credits.draw(checkFrame,142.90);
            java.awt.Color lawn=new java.awt.Color(checkFrame.getRGB(250,134));
            check(lawn.getGreen()>lawn.getRed()*2,"切到草坪后，屋顶和旧舞者不压在新镜头上");
            check(portraitDelta(credits,57.142+21/12.0,496,109)<6,"橄榄球僵尸循环末尾不能混入跑步动作");
            check(portraitDelta(credits,112+18/16.0,532,102)<6,"矿工僵尸不能混入挖掘动作");
            check(portraitDelta(credits,112+18/12.0,532,102)<6,"矿工僵尸按原版速度循环时首尾连续");
        }
        set(ending,"elapsed",22.0);capture(ending,"credits-sunflower");
        set(ending,"elapsed",66.0);capture(ending,"credits-second");
        set(ending,"elapsed",59.5);capture(ending,"credits-dialogue-football");
        set(ending,"elapsed",63.6);capture(ending,"credits-dialogue-cone");
        set(ending,"elapsed",68.3);capture(ending,"credits-dialogue-door");
        set(ending,"elapsed",74.25);capture(ending,"credits-dialogue-chorus");
        set(ending,"elapsed",114.1);capture(ending,"credits-dialogue-tricycle");
        set(ending,"elapsed",118.4);capture(ending,"credits-dialogue-butter");
        set(ending,"elapsed",123.3);capture(ending,"credits-dialogue-brains");
        set(ending,"elapsed",134.0);capture(ending,"credits-roof");
        set(ending,"elapsed",146.0);capture(ending,"credits-dance");
        set(ending,"elapsed",151.0);capture(ending,"credits-circle-fade");
        set(ending,"elapsed",CreditsArt.DURATION+.1);tick.invoke(ending);
        capture(ending,"credits-end");
        check(button(frame,"重播片尾").isShowing(),"完整歌曲结束后可重播");
        button(frame,"重播片尾").doClick(0);tick.invoke(ending);
        check(button(frame,"跳过片尾").isShowing(),"重播从头开始并可跳过");
        button(frame,"跳过片尾").doClick(0);
    }

    private static double portraitDelta(CreditsArt credits,double time,int x,int y){
        var frame=new BufferedImage(800,600,BufferedImage.TYPE_INT_RGB);
        int width=128,height=131;
        credits.draw(frame,time-.026);
        int[] before=frame.getRGB(x,y,width,height,null,0,width);
        credits.draw(frame,time);
        int[] after=frame.getRGB(x,y,width,height,null,0,width);
        long total=0;
        for(int i=0;i<before.length;i++){
            for(int shift=0;shift<24;shift+=8){
                total+=Math.abs((before[i]>>shift&255)-(after[i]>>shift&255));
            }
        }
        return total/(3.0*before.length);
    }

    private static void verifyRoofLineup(ColumnPanel panel,GameModel game)throws Exception{
        var preview=GameModel.class.getDeclaredField("previewZombies");
        preview.setAccessible(true);
        @SuppressWarnings("unchecked")
        var lineup=(java.util.List<Zombie>)preview.get(game);
        var normal=java.util.List.copyOf(lineup);
        double time=game.getIntroTime();
        // 用宽身形检查最右列边界，确保靠近屋顶的候场角色也不能穿进去。
        lineup.add(new GargantuarZombie(2,GameConfig.LAWN_WIDTH+25));
        set(game,"introTime",2.8);
        var withLineup=paint(panel);
        lineup.clear();
        var empty=paint(panel);
        int edge=(int)PlantPlacement.roofX(GameConfig.LAWN_WIDTH)-246;
        check(changedPixels(panel,withLineup,empty,0,0,edge,600)==0,"屋顶预览不伸进花盆区");
        check(changedPixels(panel,withLineup,empty,edge,0,800,600)>100,"转向右侧仍能看到屋顶候场阵容");
        lineup.addAll(normal);
        set(game,"introTime",6.1);
        withLineup=paint(panel);
        lineup.clear();
        empty=paint(panel);
        check(changedPixels(panel,withLineup,empty,0,0,800,600)==0,"屋顶镜头回正后候场僵尸已离开画面");
        lineup.addAll(normal);
        set(game,"introTime",time);
    }

    private static void verifyBasketball(ColumnPanel panel,java.lang.reflect.Field field,GameModel original,String name)throws Exception{
        var game=original.getBossBattle()==null?GameModel.columnChallenge(71):GameModel.bossChallenge(71);
        game.start();field.set(panel,game);
        try{
            check(game.plant(PlantType.MELON_PULT,2,0),"在斜屋面布置投篮目标");
            game.addZombie(new CatapultZombie(2,CatapultZombie.STOP_X));
            for(int i=0;i<65 && game.getBasketballs().isEmpty();i++){game.update(GameConfig.TICK_SECONDS);}
            check(!game.getBasketballs().isEmpty(),"投石车从攻击动作释放篮球");
            var shot=game.getBasketballs().get(0);
            double start=shot.getY();
            double muzzle=PlantPlacement.roofX(shot.getX());
            check(muzzle>PlantPlacement.roofX(CatapultZombie.STOP_X)+28
                    && start<PlantPlacement.roofGroundY(2,muzzle)-120,"篮球首帧从投篮筐上沿出现");
            capture(panel,name+"-release");
            step(game,.42);
            int x=(int)PlantPlacement.roofX(shot.getX()),y=(int)shot.getY();
            check(shot.getY()<start-60,"篮球在屋顶上方抛出明显弧线");
            var active=capture(panel,name);
            set(game,"basketballs",new java.util.ArrayList<BasketballProjectile>());
            var blank=capture(panel,name+"-clear");
            check(changedPixels(panel,active,blank,x-17,y-17,x+17,y+17)>80,"篮球在实窗的落点坐标被画出");
            set(game,"basketballs",new java.util.ArrayList<>(java.util.List.of(shot)));
            var target=game.getPlant(2,0);
            double before=target.getHealth();
            step(game,1);
            check(shot.isFinished() && target.getHealth()==before-BasketballProjectile.DAMAGE,"篮球落回预定的盆栽并正常扣血");
        }finally{
            field.set(panel,original);
        }
    }
    private static void verifyBossEffects(ColumnPanel panel,java.lang.reflect.Field field,GameModel original)throws Exception{
        var game=GameModel.bossChallenge(47);game.start();
        field.set(panel,game);
        try{
            var boss=game.getBossBattle();
            set(boss,"phase",BossBattle.Phase.VULNERABLE);
            var target=new NormalZombie(1,PlantPlacement.roofWorldX(430));
            game.addZombie(target);
            var before=capture(panel,"boss-before-ice");
            target.applyButter();
            var butter=capture(panel,"boss-butter");
            check(changedPixels(panel,before,butter,378,85,465,170)>30,"屋顶僵尸额头实际绘制黄油");
            var pogo=new PogoZombie(3,PlantPlacement.roofWorldX(400));game.addZombie(pogo);
            step(game,.4);
            capture(panel,"boss-pogo");
            pogo.takeDamage(251);
            step(game,.08);
            check(pogo.hasPogo() && game.getEffects().stream().anyMatch(effect->effect.getKind()==VisualEffect.Kind.ARM_DROP
                    && "pogo".equals(effect.getMonsterKind()) && effect.getMonsterAltitude()>20),"断臂时保存空中骨骼姿势，仍持杆弹跳");
            step(game,.20);
            capture(panel,"boss-pogo-arm");
            set(boss,"ball",BossBattle.Ball.FIRE);set(boss,"ballX",490.0);
            set(boss,"ballRow",2);set(boss,"ballAge",2.0);
            check(game.plant(PlantType.ICE_SHROOM,0,0),"通过寒冰菇释放冰冻");
            step(game,1.04);
            check(target.isFrozen() && boss.frozen() && boss.burst()==BossBattle.Ball.FIRE,"寒冰菇冻住角色并炸开火球");
            capture(panel,"boss-freeze-and-fire");
            step(game,.6);
            capture(panel,"boss-frozen");
            set(boss,"ball",BossBattle.Ball.ICE);set(boss,"ballX",480.0);
            set(boss,"ballRow",3);set(boss,"ballAge",2.0);
            check(game.plant(PlantType.JALAPENO,3,0),"同路种辣椒对付冰球");
            for(int i=0;i<70 && boss.burst()==null;i++){game.update(GameConfig.TICK_SECONDS);}
            check(boss.burst()==BossBattle.Ball.ICE,"已经滚动的冰球命中反制后变为碎裂效果");
            step(game,.1);
            capture(panel,"boss-iceball-shatter");
        }finally{
            field.set(panel,original);
        }
    }
    private static void set(Object owner,String name,Object value)throws Exception{
        var field=owner.getClass().getDeclaredField(name);field.setAccessible(true);field.set(owner,value);
    }
    private static void verifyBossConveyor(ColumnPanel panel,java.lang.reflect.Field field,GameModel original)throws Exception{
        var game=GameModel.bossChallenge(29);
        game.start();step(game,3);
        field.set(panel,game);
        try{
            var empty=capture(panel,"boss-belt-clear");
            game.addZombie(new BucketheadZombie(0,PlantPlacement.roofWorldX(535)));
            var zombie=capture(panel,"boss-belt-zombie");
            var boss=game.getBossBattle();
            var phase=BossBattle.class.getDeclaredField("phase");phase.setAccessible(true);
            var age=BossBattle.class.getDeclaredField("phaseAge");age.setAccessible(true);
            var col=BossBattle.class.getDeclaredField("rvCol");col.setAccessible(true);
            phase.set(boss,BossBattle.Phase.BUNGEE_IN);age.setDouble(boss,1.15);col.setInt(boss,2);
            var arm=capture(panel,"boss-belt-hand");
            check(changedPixels(panel,empty,zombie,490,8,565,80)>80,"第一排僵尸伸进传送带区域时仍然可见");
            if(!Boolean.getBoolean("pvz.assets.disabled")){
                check(changedPixels(panel,zombie,arm,260,8,450,80)>80,"机甲伸手时传送带不会盖住手指");
            }
            check(game.plant(PlantType.CABBAGE_PULT,2,2),"给蹦极中间列放一株目标");
            age.setDouble(boss,.79);set(boss,"contact",false);
            step(game,.02);
            var thief=game.getZombies().stream().filter(BungeeZombie.class::isInstance).map(BungeeZombie.class::cast)
                    .filter(bungee->bungee.getTargetCol()==2).findFirst().orElseThrow();
            check(thief.getRow()==2,"博士优先在花盆里有植株的格子上方放出蹦极");
            step(game,.38);capture(panel,"boss-bungee-target");
            for(int i=0;i<90 && thief.getBungeeState()!=BungeeZombie.State.HOVERING;i++){
                game.update(GameConfig.TICK_SECONDS);
            }
            check(thief.getBungeeState()==BungeeZombie.State.HOVERING,"在目标植株后方悬停");
            capture(panel,"boss-bungee-hover");
            step(game,3.5);
            check(thief.getHeldPlant()==game.getPlant(2,2) && thief.getBungeeState()==BungeeZombie.State.GRABBING,
                    "悬停后才抓住箭靶所在格的卷心菜");
            capture(panel,"boss-bungee-grab");
            step(game,.5);
            check(thief.getHeldPlant().isCarried(),"抬手后植株随身体上移");
            capture(panel,"boss-bungee-raise");
        }finally{
            field.set(panel,original);
        }
    }
    private static int changedPixels(ColumnPanel panel,BufferedImage before,BufferedImage after,
                                     int left,int top,int right,int bottom){
        var view=panel.view();
        int changed=0;
        for(int y=view.y+top*view.height/600;y<view.y+bottom*view.height/600;y++){
            for(int x=view.x+left*view.width/800;x<view.x+right*view.width/800;x++){
                if(before.getRGB(x,y)!=after.getRGB(x,y)){changed++;}
            }
        }
        return changed;
    }
    private static void step(GameModel game,double seconds){
        for(int i=0;i<Math.round(seconds/GameConfig.TICK_SECONDS);i++){game.update(GameConfig.TICK_SECONDS);}
    }
    private static void pick(ColumnPanel panel,GameModel game,PlantType type){
        var packet=game.getColumnChallenge().packets().stream().filter(p->p.type()==type).findFirst().orElseThrow();
        click(panel,(int)packet.x()+8,32);
        check(game.getColumnChallenge().selected()==packet,"鼠标选中传送带上的"+type.getName());
    }
    private static void click(ColumnPanel panel,int x,int y){
        var view=panel.view();
        panel.dispatchEvent(new MouseEvent(panel,MouseEvent.MOUSE_PRESSED,0,0,
                view.x+x*view.width/800,view.y+y*view.height/600,1,false,MouseEvent.BUTTON1));
    }
    private static BufferedImage capture(Component panel,String name)throws Exception{
        BufferedImage shot=paint(panel);
        String suffix=Boolean.getBoolean("pvz.assets.disabled")?"-fallback":"";
        ImageIO.write(shot,"png",Path.of("out",name+suffix+".png").toFile());
        return shot;
    }
    private static BufferedImage paint(Component panel){
        BufferedImage shot=new BufferedImage(panel.getWidth(),panel.getHeight(),BufferedImage.TYPE_INT_RGB);
        Graphics2D g=shot.createGraphics();panel.paint(g);g.dispose();
        return shot;
    }
    private static JButton button(Container root,String title){
        var result=(JButton)find(root,c->c instanceof JButton b && b.isShowing() && title.equals(b.getText()));
        check(result!=null,"缺少按钮 "+title);return result;
    }
    private static Component find(Container root,java.util.function.Predicate<Component> predicate){
        for(Component child:root.getComponents()){
            if(predicate.test(child)){return child;}
            if(child instanceof Container nested){Component result=find(nested,predicate);if(result!=null){return result;}}
        }
        return null;
    }
    private static void check(boolean value,String message){if(!value){throw new AssertionError(message);}}
}
