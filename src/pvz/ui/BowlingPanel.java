package pvz.ui;

import java.awt.AlphaComposite;
import java.awt.Color;
import java.awt.Cursor;
import java.awt.Dimension;
import java.awt.Font;
import java.awt.GradientPaint;
import java.awt.Graphics;
import java.awt.Graphics2D;
import java.awt.RadialGradientPaint;
import java.awt.Rectangle;
import java.awt.RenderingHints;
import java.awt.event.MouseAdapter;
import java.awt.event.MouseEvent;
import java.util.ArrayList;
import javax.swing.JPanel;
import javax.swing.Timer;
import pvz.audio.AudioManager;
import pvz.model.BowlingModel;
import pvz.model.BowlingModel.MowerState;
import pvz.model.GameState;
import pvz.model.PoleVaultingZombie;
import pvz.model.Zombie;

/** 播放小游戏画面，并把缩放后的鼠标位置转换到原版画布。 */
final class BowlingPanel extends JPanel {
    private static final long serialVersionUID=1L;
    private static final int WIDTH=BowlingArt.WIDTH,HEIGHT=BowlingArt.HEIGHT;
    private static final int MOWER_WIDTH=70,MOWER_HEIGHT=57;
    static final Rectangle TROPHY=new Rectangle((WIDTH-BowlingRewardArt.CUP_WIDTH)/2,223,
            BowlingRewardArt.CUP_WIDTH,BowlingRewardArt.CUP_HEIGHT);
    private static final Color CREAM=new Color(255,234,165),SHADOW=new Color(43,26,20);
    private static final RadialGradientPaint PRIZE_LIGHT=new RadialGradientPaint(400,297,133,
            new float[]{0,.62f,1},new Color[]{new Color(255,211,100,75),new Color(255,211,100,27),new Color(255,211,100,0)});
    @SuppressWarnings("serial") private final GameAssets assets;
    @SuppressWarnings("serial") private final BowlingArt art;
    @SuppressWarnings("serial") private final PuzzleRewardArt rewardArt;
    @SuppressWarnings("serial") private final AudioManager audio;
    @SuppressWarnings("serial") private BowlingModel model;
    private final GameButton menu=new GameButton("菜单");
    private final GameButton resume=new GameButton("继续游戏");
    private final GameButton retry=new GameButton("再玩一次");
    private final GameButton exit=new GameButton("返回解谜模式");
    private final GameButton fullscreen=new GameButton("全屏 F11");
    private final Timer animation=new Timer(16,event->tick());
    @SuppressWarnings("serial") private final FrameClock clock=new FrameClock();
    private final transient BattleSurface battleSurface=new BattleSurface(WIDTH,HEIGHT);
    private final ArrayList<Zombie> visibleZombies=new ArrayList<>();
    private double mouseX,mouseY;
    private boolean trophyTaken;
    private boolean storySuspended;
    @SuppressWarnings("serial") private Runnable onStart=()->{};
    void setStartAction(Runnable action){onStart=java.util.Objects.requireNonNull(action);}
    @SuppressWarnings("serial") private Runnable onWin=()->{};
    void setWinAction(Runnable action){onWin=java.util.Objects.requireNonNull(action);}
    @SuppressWarnings("serial") private java.util.function.IntConsumer onCoins=value->{};
    void setCoinAction(java.util.function.IntConsumer action){onCoins=java.util.Objects.requireNonNull(action);}
    void setStorySuspended(boolean suspended){storySuspended=suspended;clock.advance(System.nanoTime(),false);if(suspended){animation.stop();}else{animation.start();audio.setScene(AudioManager.Scene.BOWLING);}}

    BowlingPanel(GameAssets assets,BowlingArt art,AudioManager audio,Runnable onExit,Runnable onFullscreen){
        this.assets=assets;this.art=art;this.audio=audio;
        rewardArt=new PuzzleRewardArt(assets);
        setLayout(null);setBackground(Color.BLACK);setPreferredSize(new Dimension(WIDTH,HEIGHT));
        getAccessibleContext().setAccessibleName("坚果保龄球");
        menu.putClientProperty("stoneMenu",true);
        for(var button:new GameButton[]{menu,resume,retry,exit,fullscreen}){
            button.setFont(new Font("Microsoft YaHei",Font.BOLD,17));add(button);
        }
        menu.addActionListener(event->togglePause());
        resume.addActionListener(event->togglePause());
        retry.addActionListener(event->{audio.play(AudioManager.Cue.CLICK);start();});
        exit.addActionListener(event->onExit.run());
        fullscreen.addActionListener(event->onFullscreen.run());
        MouseAdapter mouse=new MouseAdapter(){
            @Override public void mouseMoved(MouseEvent event){
                point(event);
                boolean prize=model!=null && model.state()==GameState.WON && model.reward()!=null && !trophyTaken
                        && rewardArt.bounds(model.reward(),rewardOrigin(),800,600).contains(mouseX,mouseY);
                setCursor(Cursor.getPredefinedCursor(prize?Cursor.HAND_CURSOR:Cursor.DEFAULT_CURSOR));
                repaint();
            }
            @Override public void mouseDragged(MouseEvent event){mouseMoved(event);}
            @Override public void mousePressed(MouseEvent event){
                point(event);
                if(model==null){return;}
                if(event.getButton()==MouseEvent.BUTTON3){model.cancelSelection();repaint();return;}
                if(event.getButton()!=MouseEvent.BUTTON1){return;}
                if(model.state()==GameState.WON && !trophyTaken && rewardArt.bounds(model.reward(),rewardOrigin(),800,600).contains(mouseX,mouseY)){
                    trophyTaken=model.reward().collect();setCursor(Cursor.getDefaultCursor());audio.setScene(AudioManager.Scene.STOPPED);
                    audio.play(AudioManager.Cue.AWARD_GEM);audio.play(AudioManager.Cue.WIN);updateButtons();
                }else if(!model.select(mouseX,mouseY)){
                    int before = model.coinsCollected();
                    if (model.collect(mouseX,mouseY)) { onCoins.accept(model.coinsCollected()-before); }
                    else { model.launch(mouseX,mouseY); }
                }
                playSounds();repaint();
            }
            private void point(MouseEvent event){
                Rectangle view=view();
                mouseX=(event.getX()-view.x)*WIDTH/(double)Math.max(1,view.width);
                mouseY=(event.getY()-view.y)*HEIGHT/(double)Math.max(1,view.height);
            }
        };
        addMouseListener(mouse);addMouseMotionListener(mouse);
    }

    void start(){
        storySuspended=false;
        model=new BowlingModel();
        trophyTaken=false;
        setCursor(Cursor.getDefaultCursor());
        clock.advance(System.nanoTime(),false);
        audio.setScene(AudioManager.Scene.BOWLING);
        animation.start();
        updateButtons();repaint();
        onStart.run();
    }

    void stop(){animation.stop();}

    GameState battleState() { return model == null ? GameState.READY : model.state(); }
    void togglePause(){
        if(model==null){return;}
        if(model.state()==GameState.LOST || model.state()==GameState.WON){return;}
        model.togglePause();
        boolean paused=model.state()==GameState.PAUSED;
        audio.setScene(paused?AudioManager.Scene.PAUSED:AudioManager.Scene.BOWLING);
        audio.play(AudioManager.Cue.PAUSE);
        clock.advance(System.nanoTime(),false);
        if(paused){animation.stop();}else{animation.start();}
        updateButtons();repaint();
    }

    private void tick(){
        if(storySuspended){return;}
        int steps=clock.advance(System.nanoTime(),true);
        GameState before=model.state();
        for(int i=0;i<steps;i++){model.update();}
        if(model.state()!=before){
            if(model.state()==GameState.WON){onWin.run();}
            if(model.state()==GameState.LOST){animation.stop();audio.setScene(AudioManager.Scene.STOPPED);}
            updateButtons();
        }
        if(trophyTaken){updateButtons();}
        playSounds();repaint();
    }

    private void playSounds(){
        for(BowlingModel.Event event:model.drainEvents()){
            if(event==BowlingModel.Event.WON){continue;}
            AudioManager.Cue cue=switch(event){
                case PICK->AudioManager.Cue.SEED_PICK;
                case ROLL->AudioManager.Cue.BOWLING_ROLL;
                case IMPACT->AudioManager.Cue.BOWLING_IMPACT;
                case EXPLODE->AudioManager.Cue.BOWLING_EXPLODE;
                case VAULT->AudioManager.Cue.POLE_VAULT;
                case PAPER_RIP->AudioManager.Cue.PAPER_RIP;
                case PAPER_RAGE->AudioManager.Cue.PAPER_RAGE;
                case MOWER->AudioManager.Cue.MOWER;
                case COIN_DROP->AudioManager.Cue.BOWLING_COIN_DROP;
                case COIN_PICK->AudioManager.Cue.BOWLING_COIN;
                case HUGE->AudioManager.Cue.HUGE_WAVE;
                case FINAL->AudioManager.Cue.FINAL_WAVE;
                case LOST->AudioManager.Cue.DEFEAT;
                case WON->AudioManager.Cue.WIN;
                case REWARD_LIGHT->AudioManager.Cue.AWARD_LIGHT;
            };
            if(event==BowlingModel.Event.EXPLODE){audio.play(AudioManager.Cue.EXPLOSION);}
            audio.play(cue);
        }
    }

    private void updateButtons(){
        GameState state=model.state();
        menu.setVisible(state==GameState.RUNNING);
        resume.setVisible(state==GameState.PAUSED);
        boolean awarded=state==GameState.WON && model.reward()!=null && model.reward().interactive();
        retry.setVisible(state==GameState.PAUSED || state==GameState.LOST || awarded);
        exit.setVisible(state==GameState.PAUSED || state==GameState.LOST || awarded);
        fullscreen.setVisible(state==GameState.PAUSED);
        doLayout();
    }
    void setFullscreen(boolean enabled){fullscreen.setText(enabled?"窗口 F11":"全屏 F11");}

    Rectangle view(){
        double scale=Math.min(getWidth()/(double)WIDTH,getHeight()/(double)HEIGHT);
        int w=(int)Math.round(WIDTH*scale),h=(int)Math.round(HEIGHT*scale);
        return new Rectangle((getWidth()-w)/2,(getHeight()-h)/2,w,h);
    }

    @Override public void doLayout(){
        Rectangle v=view();
        place(menu,v,669,0,125,35);
        place(resume,v,318,268,164,42);
        place(retry,v,318,319,164,42);
        int exitY=model!=null && model.state()==GameState.WON && !trophyTaken?432:371;
        place(exit,v,318,exitY,164,42);
        place(fullscreen,v,318,423,164,42);
        if(model!=null && model.state()==GameState.WON){place(retry,v,230,525,160,41);place(exit,v,410,525,160,41);}
    }

    private static void place(GameButton button,Rectangle v,int x,int y,int w,int h){
        button.setBounds(v.x+x*v.width/WIDTH,v.y+y*v.height/HEIGHT,w*v.width/WIDTH,h*v.height/HEIGHT);
    }

    @Override protected void paintComponent(Graphics screen){
        super.paintComponent(screen);
        if(model==null){return;}
        Rectangle v=view();
        if(v.isEmpty()){return;}
        Graphics2D g=(Graphics2D)screen.create();
        g.clip(v);g.translate(v.x,v.y);g.scale(v.width/(double)WIDTH,v.height/(double)HEIGHT);
        g.setRenderingHint(RenderingHints.KEY_ANTIALIASING,RenderingHints.VALUE_ANTIALIAS_ON);
        g.setRenderingHint(RenderingHints.KEY_INTERPOLATION,RenderingHints.VALUE_INTERPOLATION_BILINEAR);
        Graphics2D world=battleSurface.begin(g);
        art.field(world);
        // 初代 PC 版把传送带画在僵尸后面，第一排的头和道具可以越过带子的下沿。
        drawConveyor(world);
        drawMowers(world);
        drawRowActors(world);
        for(var burst:model.bursts()){art.explosion.draw(world,(int)burst.x(),(int)burst.y(),model.elapsed()-burst.start());}
        for(var coin:model.coins()){art.rewards.coin(world,coin);}
        battleSurface.finish(g,world);
        if(battleSurface.isBuffered()){
            Graphics2D sharp=(Graphics2D)g.create();sharp.clipRect(0,0,WIDTH,BowlingArt.BELT_HEIGHT);
            art.field(sharp);drawConveyor(sharp);drawMowers(sharp);drawRowActors(sharp);
            for(var burst:model.bursts()){art.explosion.draw(sharp,(int)burst.x(),(int)burst.y(),model.elapsed()-burst.start());}
            for(var coin:model.coins()){art.rewards.coin(sharp,coin);}sharp.dispose();
        }
        drawPlacement(g);
        drawProgress(g);
        if(model.warning()){WaveNotice.HUGE.draw(g,800,600);}
        else if(model.finalWarning()){WaveNotice.FINAL.draw(g,800,600);}
        if(model.state()==GameState.RUNNING && model.wave()==0){
            center(g,"从传送带取坚果，在红线左边投球",400,560,18,CREAM);
        }
        if(model.state()==GameState.PAUSED || model.state()==GameState.LOST){
            drawResult(g);
        }else if(model.state()==GameState.WON){
            rewardArt.draw(g,model.reward(),rewardOrigin(),800,600);
        }
        g.dispose();
    }
    private java.awt.geom.Point2D.Double rewardOrigin(){return new java.awt.geom.Point2D.Double(model.rewardX(),model.rewardY());}

    private void drawRowActors(Graphics2D g){
        visibleZombies.clear();
        visibleZombies.addAll(model.zombies());
        visibleZombies.sort(BattleRenderOrder.ZOMBIES);
        var deaths=model.deaths();
        var balls=model.balls();
        int index=0;
        for(int row=0;row<BowlingModel.ROWS;row++){
            while(index<visibleZombies.size() && visibleZombies.get(index).getRow()==row){
                drawZombie(g,visibleZombies.get(index++),BowlingModel.laneY(row)+31);
            }
            for(var death:deaths){
                if(death.zombie().getRow()==row){drawDeath(g,death);}
            }
            for(var ball:balls){
                // 反弹中的坚果跨排滚动，按当前画面位置遮挡，而不是按发射排遮挡。
                int ballRow=(int)((ball.y()-BowlingModel.START_Y)/BowlingModel.CELL_HEIGHT);
                if(ballRow==row){art.rollingNut(g,ball);}
            }
        }
    }

    private void drawConveyor(Graphics2D g){
        art.belt(g,model.elapsed());
        Graphics2D belt=(Graphics2D)g.create();
        belt.clipRect(BowlingModel.BELT_LEFT,7,BowlingModel.BELT_RIGHT-BowlingModel.BELT_LEFT,72);
        for(var packet:model.packets()){
            int x=(int)Math.round(packet.x());
            if(packet==model.selected()){belt.setComposite(AlphaComposite.SrcOver.derive(.55f));}
            art.packet(belt,packet.nut(),x);
            belt.setComposite(AlphaComposite.SrcOver);
        }
        belt.dispose();
    }

    private void drawPlacement(Graphics2D g){
        if(model.selected()!=null && BowlingModel.launchArea(mouseX,mouseY)){
            int col=(int)((mouseX-BowlingModel.START_X)/BowlingModel.CELL_WIDTH);
            int row=(int)((mouseY-BowlingModel.START_Y)/BowlingModel.CELL_HEIGHT);
            Graphics2D ghost=(Graphics2D)g.create();
            ghost.setComposite(AlphaComposite.SrcOver.derive(.7f));
            art.nut(ghost,model.selected().nut(),40+80*(col+.5),BowlingModel.laneY(row),0,64);
            ghost.dispose();
        }
    }

    private void drawMowers(Graphics2D g){
        for(int row=0;row<BowlingModel.ROWS;row++){
            var mower=model.mowers().get(row);
            if(mower.state()==MowerState.SPENT){continue;}
            int x=Math.max(2,(int)mower.x()-MOWER_WIDTH/2),bottom=(int)BowlingModel.laneY(row)+41;
            g.setColor(new Color(28,39,20,90));g.fillOval(x+13,bottom-6,52,9);
            if(!assets.draw(GameAssets.Key.MOWER,g,x,bottom-MOWER_HEIGHT,MOWER_WIDTH,MOWER_HEIGHT,0)){
                g.setColor(new Color(49,38,34));g.drawLine(x+3,bottom-54,x+28,bottom-24);
                g.drawLine(x+3,bottom-54,x+15,bottom-54);g.drawLine(x+15,bottom-54,x+33,bottom-26);
                g.setPaint(new GradientPaint(0,bottom-34,new Color(196,63,44),0,bottom,new Color(97,24,29)));
                g.fillRoundRect(x+15,bottom-33,53,26,12,12);
                g.setColor(new Color(147,65,48));g.fillOval(x+30,bottom-36,26,12);
                g.setColor(new Color(35,29,36));g.fillOval(x+14,bottom-19,18,18);g.fillOval(x+49,bottom-19,18,18);
                g.setColor(new Color(160,155,144));g.fillOval(x+20,bottom-13,6,6);g.fillOval(x+55,bottom-13,6,6);
            }
        }
    }

    private void drawZombie(Graphics2D g,Zombie zombie,double baseline){
        if(assets.drawZombie(g,zombie,baseline,model.elapsed())){return;}
        int x=(int)zombie.getX(),y=(int)baseline;
        double step=Math.sin(zombie.getWalkPhase()*Math.PI*2);
        g.setColor(new Color(50,62,87));
        g.fillRoundRect(x-14+(int)(step*7),y-32,12,32,7,7);
        g.fillRoundRect(x+2-(int)(step*7),y-32,12,32,7,7);
        g.setColor(new Color(102,65,43));g.fillRoundRect(x-19,y-67,42,40,10,10);
        g.setColor(new Color(142,160,98));g.fillRoundRect(x-34,y-62,25,9,8,8);g.fillOval(x-22,y-95,41,39);
        g.setColor(CREAM);g.fillOval(x-18,y-84,13,14);g.fillOval(x-3,y-83,12,13);
        g.setColor(SHADOW);g.fillOval(x-16,y-80,6,7);g.fillOval(x-1,y-80,6,7);
        if(zombie instanceof pvz.model.BucketheadZombie bucket && bucket.getArmor()>0){
            g.setColor(Color.LIGHT_GRAY);g.fillRoundRect(x-18,y-107,37,22,5,5);
        }else if(zombie instanceof pvz.model.ConeheadZombie cone && cone.hasCone()){
            g.setColor(new Color(236,118,35));g.fillPolygon(new int[]{x-19,x+21,x+1},new int[]{y-83,y-83,y-115},3);
        }else if(zombie instanceof pvz.model.NewspaperZombie paper && paper.getPaper()>0){
            g.setColor(new Color(223,209,178));g.fillRect(x-31,y-69,33,28);
        }else if(zombie instanceof PoleVaultingZombie pole && pole.hasPole()){
            g.setColor(Color.YELLOW);g.drawLine(x-52,y-57,x+47,y-70);
        }else if(zombie instanceof pvz.model.FlagZombie){
            g.setColor(new Color(176,33,34));g.fillRect(x+10,y-112,33,20);g.drawLine(x+10,y-112,x+10,y-28);
        }
    }

    private void drawDeath(Graphics2D g,BowlingModel.Death death){
        var z=death.zombie();
        double y=BowlingModel.laneY(z.getRow())+31,age=model.elapsed()-death.start();
        double x=z.getX();
        if(z.isBurned() && assets.drawCharred(g,x,y,age)){return;}
        if(z instanceof PoleVaultingZombie && assets.drawPoleDeath(g,x,y,age)){return;}
        if(assets.drawDeathBody(g,x,y,age)){assets.drawDeathHead(g,x,y,age);return;}
        Graphics2D fallen=(Graphics2D)g.create();
        fallen.setComposite(AlphaComposite.SrcOver.derive((float)Math.max(0,1-age/1.65)));
        fallen.rotate(-Math.min(1,age/.65)*Math.PI/2,x,y);
        drawZombie(fallen,z,y);fallen.dispose();
    }

    private void drawProgress(Graphics2D g){
        int x=600,y=575,width=158;
        if(!assets.drawRegion(GameAssets.Key.FLAG_METER,g,x,y,width,24,0,0,158,24)){
            g.setColor(new Color(29,29,36));g.fillRoundRect(x,y,width,24,8,8);
        }
        int filled=model.wave()*143/BowlingModel.WAVES;
        if(filled>0){
            Graphics2D fill=(Graphics2D)g.create();
            fill.clipRect(x+width-7-filled,y+3,filled,17);
            if(!assets.drawRegion(GameAssets.Key.FLAG_METER,fill,x,y,width,24,0,24,158,22)){
                fill.setColor(new Color(113,166,44));fill.fillRect(x+6,y+3,width-12,17);
            }
            fill.dispose();
        }
        for(int i=0;i<2;i++){
            int flagX=607+i*72,flagY=model.flags()>=2-i?558:570;
            g.setColor(new Color(70,61,64));g.drawLine(flagX+2,flagY,flagX+2,y+18);
            if(!assets.drawRegion(GameAssets.Key.FLAG_PARTS,g,flagX,flagY,20,23,52,0,22,24)){
                g.setColor(new Color(166,52,32));g.fillRect(flagX+2,flagY,16,11);
            }
        }
        int head=x+width-21-filled;
        if(!assets.drawRegion(GameAssets.Key.FLAG_PARTS,g,head,572,24,24,0,0,24,24)){
            g.setColor(new Color(143,158,91));g.fillOval(head,573,22,22);
        }
        center(g,"坚果保龄球",539,592,16,CREAM);
        if(model.coinsCollected()>0){center(g,"$"+model.coinsCollected(),44,580,17,CREAM);}
    }

    private void drawResult(Graphics2D g){
        g.setColor(new Color(9,18,10,160));g.fillRect(0,0,WIDTH,HEIGHT);
        g.setPaint(new GradientPaint(0,179,new Color(125,113,76),0,432,new Color(57,58,43)));
        int height=model.state()==GameState.PAUSED?301:249;
        g.fillRoundRect(254,181,292,height,20,20);
        g.setColor(new Color(160,149,107));g.drawRoundRect(259,186,282,height-10,17,17);
        String text=model.state()==GameState.PAUSED?"游戏暂停":model.state()==GameState.LOST?"僵尸进入了房子！":"坚果保龄球通关";
        center(g,text,400,238,29,CREAM);
    }

    private void drawPrize(Graphics2D g){
        g.setColor(new Color(12,25,12,117));g.fillRect(0,0,WIDTH,HEIGHT);
        g.setPaint(PRIZE_LIGHT);g.fillOval(267,164,266,266);
        art.rewards.trophy(g,TROPHY.x,TROPHY.y,TROPHY.width,TROPHY.height,TROPHY.contains(mouseX,mouseY));
        center(g,"点击领取奖杯",400,TROPHY.y+TROPHY.height+28,20,CREAM);
    }

    private static void center(Graphics2D g,String text,int x,int y,int size,Color color){
        g.setFont(new Font("Microsoft YaHei",Font.BOLD,size));
        int left=x-g.getFontMetrics().stringWidth(text)/2;
        g.setColor(SHADOW);g.drawString(text,left+2,y+2);g.setColor(color);g.drawString(text,left,y);
    }
}
