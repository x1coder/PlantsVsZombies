package pvz.ui;

import java.awt.AlphaComposite;
import java.awt.Color;
import java.awt.Font;
import java.awt.Graphics;
import java.awt.Graphics2D;
import java.awt.RadialGradientPaint;
import java.awt.Rectangle;
import java.awt.event.MouseAdapter;
import java.awt.event.MouseEvent;
import java.util.ArrayList;
import java.util.Random;
import java.util.function.Consumer;
import javax.swing.JButton;
import javax.swing.JPanel;
import javax.swing.Timer;
import pvz.audio.AudioManager;
import pvz.model.*;

/** 共用屋顶窗口。生存使用选卡与阳光，小游戏使用传送带；角色和斜屋面绘制复用。 */
@SuppressWarnings("serial")
final class ColumnPanel extends JPanel {
    private static final long serialVersionUID=1L;
    private static final Color GOLD=new Color(255,230,160);
    private static final Color RED=new Color(246,51,33);
    private static final int PRIZE_WIDTH=BowlingRewardArt.CUP_WIDTH/2,PRIZE_HEIGHT=BowlingRewardArt.CUP_HEIGHT/2;
    private static final RadialGradientPaint PRIZE_GLOW=new RadialGradientPaint(0,0,1,
            new float[]{0,.45f,1},new Color[]{new Color(255,219,121,88),new Color(255,191,72,36),new Color(255,191,72,0)});
    private final GameAssets assets;
    private final ColumnArt art;
    private final BowlingArt belt;
    private final GamePanel actors;
    private final AudioManager audio;
    private final Consumer<GameModel> playSounds;
    private final Runnable onCredits;
    private final JButton menu=BattleMenu.button("菜单", false),resume=BattleMenu.button("继续游戏", true);
    private final JButton retry=BattleMenu.button("再玩一次", false),back=BattleMenu.button("返回解谜模式", false);
    private final JButton fullscreen=BattleMenu.button("全屏 F11", false);
    private final JButton speed=BattleMenu.button("×1", false),survivalBossButton=BattleMenu.button("挑战僵王博士", false);
    private final RoofSurvivalHud survivalHud;
    private boolean restartPromptVisible;

    void setRestartPromptVisible(boolean visible) {
        restartPromptVisible = visible;
        controls();
        repaint();
    }
    private Runnable survivalSave=()->{},survivalBoss=()->{},survivalRestart=this::start;
    private double saveAge;
    void setSurvivalActions(Runnable save, Runnable boss, Runnable restart) {
        survivalSave = save;
        survivalBoss = boss;
        survivalRestart = restart;
    }
    private boolean survival(){return game!=null && game.isSurvival() && game.isRoof();}
    void selectBankSlot(int index) {
        if (!survival() || game.getState() != GameState.RUNNING) { return; }
        actors.selectBankSlot(index);
        if (actors.isPlantSelected()) { survivalHud.cancelAim(); }
        repaint();
    }
    void selectShovel() {
        if (game == null || game.getState() != GameState.RUNNING || game.isSurvivalTransition()) { return; }
        if (survival()) {
            survivalHud.cancelAim();
            actors.selectShovel();
        } else {
            shovel = !shovel;
            game.getColumnChallenge().cancel();
            if (shovel) { audio.play(AudioManager.Cue.SHOVEL_PICK); }
        }
        repaint();
    }
    private final Timer animation=new Timer(16,event->tick());
    private final FrameClock clock=new FrameClock();
    private final transient BattleSurface battleSurface=new BattleSurface(ColumnArt.WIDTH,ColumnArt.HEIGHT);
    private final ArrayList<Zombie> visible=new ArrayList<>();
    private final BattleRenderOrder renderOrder=new BattleRenderOrder();
    private GameModel game;
    private boolean shovel,trophyTaken;
    private boolean storySuspended;
    private Runnable onStart=()->{};
    void setStartAction(Runnable action){onStart=java.util.Objects.requireNonNull(action);}
    boolean isBoss(){return game!=null && game.getBossBattle()!=null;}
    void setStorySuspended(boolean suspended){storySuspended=suspended;clock.advance(System.nanoTime(),false);if(suspended){animation.stop();}else{animation.start();audio.setScene(game.getState()==GameState.INTRO?AudioManager.Scene.STOPPED:battleMusic());}}
    private double mouseX=-1,mouseY=-1,claimAge;

    ColumnPanel(GameAssets assets,BowlingArt belt,GamePanel actors,AudioManager audio,
                Consumer<GameModel> playSounds,Runnable onBack,Runnable onFullscreen,Runnable onCredits){
        this.assets=assets;this.belt=belt;this.actors=actors;this.audio=audio;this.playSounds=playSounds;
        this.onCredits=onCredits;
        survivalHud=new RoofSurvivalHud(assets,actors);
        art=new ColumnArt(assets,belt);
        setBackground(Color.BLACK);setLayout(null);
        getAccessibleContext().setAccessibleName("排山倒海");
        for(JButton button:new JButton[]{menu,resume,retry,back,fullscreen}){
            button.setFont(new Font("Microsoft YaHei",Font.BOLD,18));add(button);
        }
        menu.addActionListener(event->pause());resume.addActionListener(event->pause());
        retry.addActionListener(event -> {
            audio.play(AudioManager.Cue.CLICK);
            if (survival()) { survivalRestart.run(); } else { start(); }
        });
        back.addActionListener(event->onBack.run());
        fullscreen.addActionListener(event->onFullscreen.run());
        speed.setFont(new Font("Microsoft YaHei",Font.BOLD,14));speed.setToolTipText("切换游戏速度（F）：1、2、3倍");
        speed.addActionListener(event->cycleSpeed());add(speed);
        survivalBossButton.addActionListener(event->survivalBoss.run());add(survivalBossButton);
        var input=new MouseAdapter(){
            @Override public void mouseMoved(MouseEvent event){mouse(event);repaint();}
            @Override public void mouseDragged(MouseEvent event){mouseMoved(event);}
            @Override public void mouseExited(MouseEvent event){
                mouseX=-1;mouseY=-1;
                if (survival()) { survivalHud.hover(game, -1, -1); }
                repaint();
            }
            @Override public void mousePressed(MouseEvent event){mouse(event);click(event.getButton());}
        };
        addMouseListener(input);addMouseMotionListener(input);
    }

    void start(){if(survival()){game.reset();startSurvival(game);survivalSave.run();}else{start(game!=null && game.getBossBattle()!=null,game!=null && game.getColumnChallenge().isRoofDefense(),game!=null && game.getColumnChallenge().isAdvanced());}}
    void startSurvival(GameModel model){
        game=model;storySuspended=false;shovel=false;saveAge=0;survivalHud.clear();
        if(game.getState()==GameState.READY){game.startIntro();}else if(game.getState()==GameState.PAUSED){game.togglePause();}
        trophyTaken=game.getState()==GameState.WON && !game.isRewardPacketVisible();claimAge=trophyTaken?1.6:0;
        getAccessibleContext().setAccessibleName("屋顶生存");speed.setText("×"+game.getSpeedMultiplier());
        clock.advance(System.nanoTime(),false);animation.start();audio.setScene(game.isChoosingSeeds()?AudioManager.Scene.CHOOSING:game.getState()==GameState.RUNNING?AudioManager.Scene.ROOF:AudioManager.Scene.STOPPED);controls();repaint();
    }
    void cycleSpeed(){if(survival()){game.cycleSpeed();speed.setText("×"+game.getSpeedMultiplier());survivalSave.run();audio.play(AudioManager.Cue.CLICK);}}
    void setSurvivalReturn(boolean survival){back.setText(survival?"返回生存模式":"返回解谜模式");}
    void start(boolean boss){start(boss,false);}
    void start(boolean boss,boolean roofDefense){start(boss,roofDefense,false);}
    void start(boolean boss,boolean roofDefense,boolean advanced){
        storySuspended=false;
        long seed=new Random().nextLong();
        game=roofDefense?GameModel.roofConveyor(seed):boss?GameModel.bossChallenge(seed):GameModel.columnChallenge(seed,advanced);
        getAccessibleContext().setAccessibleName(game.getColumnChallenge().name());
        game.startIntro();
        shovel=false;trophyTaken=false;claimAge=0;
        audio.setJackLoop(false);audio.setScene(AudioManager.Scene.STOPPED);
        clock.advance(System.nanoTime(),false);animation.start();controls();repaint();
        onStart.run();
    }
    void stop(){animation.stop();audio.setJackLoop(false);}
    GameState battleState() { return game == null ? GameState.READY : game.getState(); }
    void pause(){
        if(game==null || game.getState()==GameState.WON || game.getState()==GameState.LOST){return;}
        game.togglePause();
        GameState state=game.getState();
        audio.setScene(state==GameState.PAUSED?AudioManager.Scene.PAUSED:
                game.isChoosingSeeds()?AudioManager.Scene.CHOOSING:state==GameState.RUNNING?battleMusic():AudioManager.Scene.STOPPED);
        audio.play(AudioManager.Cue.PAUSE);
        if(state==GameState.PAUSED){stop();}else{clock.advance(System.nanoTime(),false);animation.start();}
        if (survival()) { survivalSave.run(); saveAge = 0; }
        controls();repaint();
    }
    private AudioManager.Scene battleMusic(){
        return survival()?AudioManager.Scene.ROOF:game.getBossBattle()==null?AudioManager.Scene.COLUMN:AudioManager.Scene.BOSS;
    }

    private void tick(){
        if(storySuspended){return;}
        GameState before=game.getState();
        boolean lossInteractive=game.isLossInteractive();
        boolean resultInteractive=game.isResultInteractive();
        boolean choosing=game.isChoosingSeeds();int day=game.getSurvivalRound();
        int steps=clock.advance(System.nanoTime(),true);
        for(int i=0;i<steps;i++){if(survival()){game.updateFrame(GameConfig.TICK_SECONDS);}else{game.update(GameConfig.TICK_SECONDS);}}
        if(survival()){
            survivalHud.afterBattleStep(game, day);
            saveAge+=steps*GameConfig.TICK_SECONDS;
            if(saveAge>=3 && !survivalHud.isSelecting() || choosing!=game.isChoosingSeeds() || day!=game.getSurvivalRound() || before!=game.getState()){saveAge=0;survivalSave.run();}
            if(choosing!=game.isChoosingSeeds() || day!=game.getSurvivalRound()){audio.setScene(game.isChoosingSeeds()?AudioManager.Scene.CHOOSING:AudioManager.Scene.STOPPED);}
        }
        if(trophyTaken && survival()){
            double previous=claimAge;claimAge+=steps*GameConfig.TICK_SECONDS;
            if(previous<1.6 && claimAge>=1.6){
                finishAward();
                if(game.getBossBattle()!=null){return;}
            }
        }
        if(trophyTaken && !survival() && game.isPuzzleRewardInteractive() && game.getBossBattle()!=null){stop();onCredits.run();return;}
        GameState now=game.getState();
        if(now!=before){
            if(now==GameState.RUNNING){audio.setScene(battleMusic());}
            if(now==GameState.LOST){audio.setScene(AudioManager.Scene.STOPPED);}
            if(now==GameState.WON){audio.setScene(AudioManager.Scene.STOPPED);}
            controls();
        }
        if(!lossInteractive && game.isLossInteractive() || !resultInteractive && game.isResultInteractive()){controls();}
        if(game.getBossBattle()!=null && game.getBossBattle().phase()==BossBattle.Phase.DEFEATED){
            audio.setScene(AudioManager.Scene.STOPPED);
        }
        audio.setJackLoop(now==GameState.RUNNING && game.getZombies().stream().anyMatch(z->z instanceof JackInTheBoxZombie jack
                && jack.hasBox() && !jack.isOpening() && PlantPlacement.roofX(jack.getX())<ColumnArt.WIDTH));
        playSounds.accept(game);repaint();
        if(game.isLossInteractive() || !survival() && trophyTaken && game.isPuzzleRewardInteractive()){controls();animation.stop();}
    }

    private void finishAward(){
        if(game.getBossBattle()!=null){stop();onCredits.run();}
        else{controls();}
    }

    Rectangle view(){
        double scale=Math.min(getWidth()/800.0,getHeight()/600.0);
        int w=(int)Math.round(ColumnArt.WIDTH*scale),h=(int)Math.round(ColumnArt.HEIGHT*scale);
        return new Rectangle((getWidth()-w)/2,(getHeight()-h)/2,w,h);
    }
    private void mouse(MouseEvent event){
        Rectangle v=view();
        mouseX=(event.getX()-v.x)*800.0/Math.max(1,v.width);mouseY=(event.getY()-v.y)*600.0/Math.max(1,v.height);
        if(survival()){survivalHud.hover(game,mouseX,mouseY);}
    }
    private void click(int button){
        if(game==null){return;}
        if(!survival() && button==MouseEvent.BUTTON1 && game.getState()==GameState.WON && game.getPuzzleReward()!=null){
            var reward=game.getPuzzleReward();
            if(!reward.collected() && actors.puzzleRewardArt().bounds(reward,PuzzleRewardArt.origin(game),800,600).contains(mouseX,mouseY)){
                if(game.collectPuzzleReward()){trophyTaken=true;audio.setScene(AudioManager.Scene.STOPPED);playSounds.accept(game);}
            }
            controls();repaint();return;
        }
        if(button==MouseEvent.BUTTON1 && game.getState()==GameState.WON && !trophyTaken && prize().contains(mouseX,mouseY)){
            if(survival()){game.collectRewardPacket();survivalSave.run();}
            trophyTaken=true;audio.play(AudioManager.Cue.CLICK);repaint();return;
        }
        if(survival()){survivalHud.click(game,mouseX,mouseY,button);playSounds.accept(game);repaint();return;}
        if(game.getState()!=GameState.RUNNING){return;}
        ColumnChallenge column=game.getColumnChallenge();
        if(button==MouseEvent.BUTTON3){shovel=false;column.cancel();repaint();return;}
        if(button!=MouseEvent.BUTTON1){return;}
        if(mouseX>=609 && mouseX<679 && mouseY>=0 && mouseY<72){
            selectShovel();
        }else if(column.pick(mouseX,mouseY)){
            shovel=false;audio.play(AudioManager.Cue.SEED_PICK);
        }else{
            int col=ColumnArt.colAt(mouseX),row=ColumnArt.rowAt(mouseY,col);
            if(shovel && game.shovel(row,col)){shovel=false;}
            else if(!shovel){column.plant(game,row,col);}
        }
        playSounds.accept(game);repaint();
    }
    private void controls(){
        GameState state=game.getState();
        boolean paused = state == GameState.PAUSED && !restartPromptVisible;
        boolean result=game.isLossInteractive() || (survival()?claimAge>=1.6:game.isPuzzleRewardInteractive());
        menu.setVisible(state==GameState.RUNNING || state==GameState.INTRO);
        resume.setVisible(paused);
        retry.setVisible(paused || result);back.setVisible(paused || result);
        fullscreen.setVisible(paused);
        speed.setVisible(survival() && (state==GameState.RUNNING || state==GameState.INTRO));
        survivalBossButton.setVisible(survival() && state==GameState.WON && claimAge>=1.6);survivalBossButton.setEnabled(game.isResultInteractive());
        doLayout();
    }
    void setFullscreen(boolean enabled){fullscreen.setText(enabled?"窗口 F11":"全屏 F11");}
    @Override public void doLayout(){
        Rectangle v=view();
        place(menu,v,681,0,117,31);
        place(resume,v,314,247,172,43);
        if(survival() && game.getState()==GameState.WON){
            // 认证说明位于奖杯下方，结果按钮放在页面底部，不能盖住文字。
            place(retry,v,198,514,192,38);place(back,v,410,514,192,38);
            place(survivalBossButton,v,292,562,216,32);
        }else{
            place(retry,v,314,302,172,43);place(back,v,314,358,172,43);
            place(survivalBossButton,v,292,467,216,36);
        }
        if(game!=null && !survival() && game.getState()==GameState.WON){place(retry,v,230,525,160,41);place(back,v,410,525,160,41);}
        place(fullscreen,v,314,412,172,43);
        place(speed,v,630,0,49,29);
    }
    private static void place(JButton button,Rectangle v,int x,int y,int w,int h){
        button.setBounds(v.x+x*v.width/800,v.y+y*v.height/600,w*v.width/800,h*v.height/600);
    }
    private Rectangle prize(){
        if(!survival() && game.getPuzzleReward()!=null){return actors.puzzleRewardArt().bounds(game.getPuzzleReward(),PuzzleRewardArt.origin(game),800,600);}
        double rawX=PlantPlacement.roofX(game.getRewardX());
        int x=(int)Math.max(76,Math.min(724,rawX));
        int row=(int)(game.getRewardY()/GameConfig.CELL_HEIGHT);
        int y=PlantPlacement.roofGroundY(row,x)-PRIZE_HEIGHT+15;
        int bob=(int)Math.round(3*Math.sin(game.getVictoryAmbientTime()*3));
        return new Rectangle(x-PRIZE_WIDTH/2,Math.max(88,Math.min(475,y))+bob,PRIZE_WIDTH,PRIZE_HEIGHT);
    }

    @Override protected void paintComponent(Graphics screen){
        super.paintComponent(screen);
        if(game==null){return;}
        Rectangle v=view();if(v.isEmpty()){return;}
        Graphics2D g=(Graphics2D)screen.create();
        GamePanel.renderScene(g,game);
        g.clip(v);g.translate(v.x,v.y);g.scale(v.width/800.0,v.height/600.0);ColumnArt.quality(g);
        GameState state=game.getState();
        double intro=game.getIntroTime();
        BossBattle boss=game.getBossBattle();
        boolean preview=state==GameState.INTRO || state==GameState.PAUSED && intro<GameModel.INTRO_SECONDS;
        boolean lost=state==GameState.LOST;
        double lossTime=game.getLostTime();
        int scroll=lost?-(int)Math.round(220*smooth((lossTime-1.5)/2))
                :preview && boss==null?(int)(246*smooth(Math.min((intro-.35)/1.3,(5.6-intro)/1.35))):0;
        boolean opaqueGiants=BattleSurface.needsOpaqueCompositing(game);
        Graphics2D world=battleSurface.begin(g,opaqueGiants);
        drawWorld(world,scroll,preview,intro,boss,lost);
        double iceAge=1;
        for(VisualEffect effect:game.getEffects()){
            if(effect.getKind()==VisualEffect.Kind.ICE_BURST){iceAge=Math.min(iceAge,effect.getAge());}
        }
        IceShroomArt.flash(world,800,600,iceAge);
        battleSurface.finish(g,world);
        if(battleSurface.isBuffered() && !opaqueGiants && !lost && !game.isChoosingSeeds() && (!preview || intro>=5.6)){
            // 战场可在原尺寸缓存；卡槽窄条按实际屏幕像素重绘，避免全屏时再次放大低清图标。
            Graphics2D sharp=(Graphics2D)g.create();sharp.clipRect(0,0,800,88);
            drawWorld(sharp,scroll,preview,intro,boss,lost);IceShroomArt.flash(sharp,800,600,iceAge);sharp.dispose();
        }
        if(lost){drawChimneyEntry(g,scroll,lossTime);}
        else if(!preview){
            if(survival()){survivalHud.progress(g,mouseX,mouseY);survivalHud.suns(g,game);survivalHud.hand(g,game,mouseX,mouseY);}
            else if(boss==null){progress(g);}
            else{ColumnArt.centered(g,"僵王博士",727,591,18,GOLD);}
            if(!survival()){hand(g);}
        }
        if(survival() && game.isChoosingSeeds()){
            // 选卡时卡槽是前景控件；战斗时仍保留角色盖在卡槽前方的原版层次。
            survivalHud.bank(g);survivalHud.chooser(g);
        }
        if(game.isSurvivalTransition()){WaveNotice.MORE.draw(g,800,600,game.getVictoryAmbientTime());}
        if(preview && intro>=6){ColumnArt.centered(g,intro<6.55?"准备…":intro<7.05?"预备…":"开始！",400,310,52,RED);}
        if(!game.isSurvivalTransition() && (state==GameState.RUNNING || state==GameState.PAUSED)
                && (survival()?game.getWaves().isHugeWaveWarning() || game.getWaves().isFinalBanner():game.getColumnChallenge().warning() || game.getColumnChallenge().finalWarning())){
            WaveNotice notice=(survival()?game.getWaves().isHugeWaveWarning():game.getColumnChallenge().warning())?WaveNotice.HUGE:WaveNotice.FINAL;
            notice.draw(g,ColumnArt.WIDTH,ColumnArt.HEIGHT);
        }
        if(state==GameState.WON){
            if(survival()){drawPrize(g);}
            else if(game.getPuzzleReward()!=null){actors.puzzleRewardArt().draw(g,game.getPuzzleReward(),PuzzleRewardArt.origin(game),800,600);}
        }
        if(!restartPromptVisible && (state==GameState.PAUSED || game.isLossInteractive() || survival() && claimAge>=1.6)){drawResult(g,state);}
        g.dispose();
    }
    /** 战场与顶部清晰重绘共用相同层次，卡槽不会重新挡住僵尸或机甲手臂。 */
    private void drawWorld(Graphics2D world,int scroll,boolean preview,double intro,BossBattle boss,boolean lost){
        if(boss==null || !assets.bossArt.backdrop(world,scroll)){
            art.backdrop(world,scroll);
            if(boss!=null){world.setColor(new Color(18,19,57,133));world.fillRect(0,0,800,600);}
        }
        boolean showBelt=!lost && (!preview || intro>=5.6);
        // 初代在场景角色之前绘制传送带，第一排僵尸和机甲伸出的手都能盖在带面上。
        if(showBelt && !game.isChoosingSeeds()){if(survival()){survivalHud.bank(world);}else{conveyor(world);}}
        Graphics2D field=(Graphics2D)world.create();field.translate(-scroll,0);
        if(boss!=null){assets.bossArt.robot(field,boss,preview?intro:-1,true);}
        crushedPlants(field);
        boolean lineup=preview && scroll>0;
        visible.clear();
        var effects=game.getEffects();
        if(!lineup){
            Zombie breaching=game.getRoofBreachingZombie();
            for(Zombie zombie:game.getZombies()){
                if(zombie!=breaching && PlantPlacement.roofX(zombie.getX())<965){visible.add(zombie);}
            }
        }
        visible.sort(BattleRenderOrder.ZOMBIES);
        renderOrder.collectEffects(effects);
        int first=0;
        for(int row=0;row<GameConfig.ROWS;row++){
            int end=first;
            while(end<visible.size() && visible.get(end).getRow()==row){end++;}
            for(int i=first;i<end;i++){
                if(visible.get(i) instanceof BungeeZombie bungee && bungee.hangsBehindPlants()){
                    zombie(field,bungee,false);
                }
            }
            drawRowPlants(field,row);
            for(int i=first;i<end;i++){
                Zombie zombie=visible.get(i);
                if(!(zombie instanceof BungeeZombie bungee) || !bungee.hangsBehindPlants()){
                    zombie(field,zombie,false);
                }
            }
            if(!lineup){
                for(int i=first;i<end;i++){
                    if(visible.get(i) instanceof BungeeZombie bungee){drawBungeeTarget(field,bungee);}
                }
                for(var effect:renderOrder.effectsInRow(row)){drawRoofEffect(field,effect);}
            }
            first=end;
        }
        if(lineup){
            // 屋顶右侧的候场队列不遮挡最右列花盆。
            int left=(int)Math.ceil(PlantPlacement.roofX(GameConfig.LAWN_WIDTH))+10;
            Graphics2D waiting=(Graphics2D)field.create();
            waiting.clipRect(left,0,ColumnArt.WIDTH,ColumnArt.HEIGHT);
            if(scroll<42){waiting.setComposite(AlphaComposite.SrcOver.derive(scroll/42f));}
            visible.addAll(game.getPreviewZombies());
            visible.sort(BattleRenderOrder.ZOMBIES);
            for(Zombie zombie:visible){zombie(waiting,zombie,true);}
            waiting.dispose();
        }else{
            projectiles(field);
            drawOverlayEffects(field,effects,false);
            drawOverlayEffects(field,effects,true);
        }
        if(boss!=null){
            assets.bossArt.robot(field,boss,preview?intro:-1,false);
            assets.bossArt.ball(field,boss,assets);
        }
        field.dispose();
    }

    private static double smooth(double value){
        double t=Math.max(0,Math.min(1,value));return t*t*(3-2*t);
    }

    private void conveyor(Graphics2D g){
        belt.belt(g,game.getElapsed());
        Graphics2D strip=(Graphics2D)g.create();
        strip.clipRect(BowlingModel.BELT_LEFT,0,BowlingModel.BELT_RIGHT-BowlingModel.BELT_LEFT,80);
        ColumnChallenge column=game.getColumnChallenge();
        for(var packet:column.packets()){
            if(packet.x()>=BowlingModel.BELT_RIGHT){continue;}
            if(packet==column.selected()){strip.setComposite(AlphaComposite.SrcOver.derive(.55f));}
            SeedBankArt.drawCardImage(strip,art.card(packet.type(),actors),(int)Math.round(packet.x()),ColumnChallenge.CARD_Y,ColumnChallenge.CARD_WIDTH,ColumnChallenge.CARD_HEIGHT);
            strip.setComposite(AlphaComposite.SrcOver);
        }
        strip.dispose();art.shovelSlot(g,shovel);
    }
    private void drawRowPlants(Graphics2D g,int row){
        GamePanel.renderScene(g,game);
        var mower=game.getMowers().get(row);
        if(mower.getState()!=LawnMower.State.SPENT){
            int x=mower.isReady()?-2:(int)PlantPlacement.roofX(mower.getX());
            art.cleaner(g,x,PlantPlacement.roofGroundY(row,x)+7,mower.isMoving()?game.getElapsed():0);
        }
        for(int col=0;col<GameConfig.COLS;col++){
            FlowerPot pot=game.getFlowerPot(row,col);if(pot!=null && !pot.isHeldByBungee()){actors.drawSupportPot(g,pot,(int)PlantPlacement.roofX((col+.5)*GameConfig.CELL_WIDTH),PlantPlacement.roofPlantY(row,col),game.getPlant(row,col)==null);}
        }
        for(int col=0;col<GameConfig.COLS;col++){
            Plant plant=game.getPlant(row,col);Pumpkin shell=game.getPumpkin(row,col);
            int x=PlantPlacement.roofPottedPlantX(plant!=null && plant.isTransforming()?PlantType.IMITATER:plant!=null?plant.getType():PlantType.FLOWER_POT,col);
            int potY=PlantPlacement.roofPlantY(row,col);
            if(plant!=null && plant.getCol()!=col){continue;}
            int plantY=plant==null?potY:PlantPlacement.roofPottedPlantY(plant.isTransforming()?PlantType.IMITATER:plant.getType(),row,col);
            int shellY=PlantPlacement.roofPottedPlantY(PlantType.PUMPKIN,row,col);
            int shellX=PlantPlacement.roofPottedPlantX(PlantType.PUMPKIN,col);
            boolean showShell=shell!=null && !shell.isHeldByBungee();
            boolean showPlant=plant!=null && !plant.isHeldByBungee();
            if(showShell){actors.drawPumpkinLayer(g,shell,shellX,shellY,true);}
            if(showPlant && !plant.isTransforming() && plant instanceof Squash squash){
                int sx=(int)PlantPlacement.roofX(squash.getDrawX())+x-(int)PlantPlacement.roofX(squash.getX());
                actors.drawPlantPose(g,squash,sx,plantY+PlantPlacement.roofGroundY(row,sx)
                        -PlantPlacement.roofGroundY(row,x)-(int)squash.getAltitude());
            }else if(showPlant){actors.drawPlantPose(g,plant,x,plantY);}
            if(showPlant && !plant.isTransforming() && plant instanceof MagnetShroom magnet){art.metal(g,magnet,x,plantY);}
            if(showShell){actors.drawPumpkinLayer(g,shell,shellX,shellY,false);}
            if(showPlant && plant.getCoffee()!=null){
                // 咖啡豆在菌盖右侧。共用生存里的动画原点和碎屑阶段。
                actors.drawCoffeeOverlay(g,plant,x+8,plantY+35);
            }
            PlacedLadder ladder=game.getLadderAt(row,col);
            if(ladder!=null){
                LadderArt.placed(g,assets,game,ladder);
            }
        }
    }
    private void zombie(Graphics2D g,Zombie zombie,boolean idle){
        double x=PlantPlacement.roofX(idle?zombie.getX():zombie.drawX(clock.renderFraction()));
        int y=PlantPlacement.roofGroundY(zombie.getRow(),x)+(idle?(int)Math.max(0,(x-762)*.24):0);
        if(!idle && zombie instanceof BungeeZombie bungee){
            if(bungee.getBungeeState()==BungeeZombie.State.WARNING){return;}
            y=PlantPlacement.roofBungeeY(bungee.getRow(),bungee.getTargetCol());
        }else{
            ColumnArt.zombieShadow(g,(int)x,y);
        }
        zombiePose(g,zombie,x,y,idle,idle?game.getIntroTime():game.getElapsed());
    }
    private void zombiePose(Graphics2D g,Zombie zombie,double x,int y,boolean idle,double time){
        Graphics2D actor=(Graphics2D)g.create();
        double s=ActorGeometry.zombieSize(zombie)*ActorGeometry.ROOF_ZOMBIE_SCALE;
        actor.translate(x,y);actor.scale(s,s);actor.translate(-zombie.getX(),-y);
        int baseline=y-(int)zombie.getLadderAltitude();
        if(zombie.isFrozen()){assets.iceShroom.trap(actor,zombie,baseline,false);}
        boolean drawn=idle && assets.drawIdleZombie(actor,zombie,baseline,time,zombie.getRow());
        if(!drawn && !assets.drawZombie(actor,zombie,baseline,time)){
            actors.drawZombieAtBaseline(actor,zombie,baseline,time);
        }
        if(!idle && zombie instanceof BungeeZombie bungee && bungee.getHeldPlant()!=null){
            Plant cargo=bungee.getHeldPlant();
            int plantX=(int)Math.round(x);
            int plantY=PlantPlacement.roofPottedPlantY(cargo.getType(),cargo.getRow(),cargo.getCol())
                    -(int)Math.round(bungee.getAltitude()*s);
            // 初代先画身体，再画植株，最后把前臂和手盖在植株上。
            if(cargo instanceof FlowerPot pot){actors.drawSupportPot(g,pot,plantX,plantY,true);}
            else if(cargo instanceof Pumpkin shell){
                actors.drawPumpkinLayer(g,shell,plantX,plantY,true);
                actors.drawPumpkinLayer(g,shell,plantX,plantY,false);
            }else{
                actors.drawPlantPose(g,cargo,plantX,plantY);
                if(!cargo.isTransforming() && cargo instanceof MagnetShroom magnet){art.metal(g,magnet,plantX,plantY);}
                actors.drawCoffeeOverlay(g,cargo,plantX+8,plantY+35);
            }
            assets.roofArt.bungeeHands(actor,bungee,baseline);
        }
        if(zombie.isFrozen()){assets.iceShroom.trap(actor,zombie,baseline,true);}
        actors.drawButter(actor,zombie,baseline,false);
        actor.dispose();
    }
    private void drawBungeeTarget(Graphics2D g,BungeeZombie zombie){
        int col=zombie.getTargetCol(),row=zombie.getRow();
        if(col<0){return;}
        int y=PlantPlacement.roofPlantY(row,col)+29;
        assets.roofArt.target(g,zombie,PlantPlacement.roofX(zombie.getX()),y);
    }
    private void drawChimneyEntry(Graphics2D g,int scroll,double time){
        Zombie zombie=game.getRoofBreachingZombie();
        if(zombie!=null && time>1.5 && time<5){
            int chimneyX=-220-scroll;
            double drop=Math.max(0,time-4);
            int x=chimneyX+(zombie instanceof FootballZombie?86:100);
            int y=135+(int)(200*drop*drop)+(zombie instanceof GargantuarZombie?5:0);
            // 烟囱前沿遮住身体。僵尸落下后只保留屋顶背景。
            Graphics2D opening=(Graphics2D)g.create();
            opening.clipRect(0,0,ColumnArt.WIDTH,187);
            zombiePose(opening,zombie,x,y,true,time);
            opening.dispose();
            if(game.getBossBattle()==null || !assets.bossArt.chimney(g,chimneyX)){art.chimneyForeground(g,chimneyX);}
        }
        if(time>=6 && !game.isLossInteractive()){
            g.setColor(new Color(17,11,12,150));g.fillRect(0,0,800,600);
            int shake=time>=7 && time<8?(int)Math.round(3*Math.sin(time*55)):0;
            if(!assets.draw(GameAssets.Key.ZOMBIES_WON,g,170+shake,168,460,210,0)){
                ColumnArt.centered(g,"僵尸吃掉了你的脑子！",400+shake,306,37,RED);
            }
        }
    }
    private void crushedPlants(Graphics2D g){
        for(VisualEffect effect:game.getEffects()){
            if(effect.getKind()!=VisualEffect.Kind.CRUSHED_PLANT){continue;}
            int col=(int)(effect.getX()/GameConfig.CELL_WIDTH);
            int x=(int)PlantPlacement.roofX(effect.getX()),y=PlantPlacement.roofPlantY(effect.getRow(),col);
            int bottom=y+56;
            Graphics2D flat=(Graphics2D)g.create();
            flat.translate(0,bottom);flat.scale(1,.25);flat.translate(0,-bottom);
            if(effect.getPlantType()==PlantType.FLOWER_POT){art.pot(flat,x,bottom,true,0);}
            else{actors.drawPlantAtTime(flat,effect.getPlantType(),x,y+21,0);}
            flat.dispose();
        }
    }
    private void projectiles(Graphics2D g){
        if(survival()){survivalHud.shots(g,game);}
        for(var shot:game.getLobbedProjectiles()){
            double x=PlantPlacement.roofX(shot.getDrawX());
            if(x<-60 || x>850){continue;}
            double y=PlantPlacement.roofGroundY(shot.getRow(),x)-40-shot.getHeight();
            if(shot.isBossTarget()){
                double roofEnd=PlantPlacement.roofGroundY(shot.getRow(),x)-40;
                y+=(230-roofEnd)*shot.getProgress();
            }
            actors.drawLobbedShot(g,shot,(int)x,(int)y);
        }
        for(var shot:game.getBasketballs()){
            assets.roofArt.basketball(g,PlantPlacement.roofX(shot.getX()),shot.getY(),shot.getRotation());
        }
    }
    private void drawOverlayEffects(Graphics2D g,java.util.List<VisualEffect> effects,boolean explosions){
        for(VisualEffect effect:effects){
            var kind=effect.getKind();
            if(explosions!=(kind==VisualEffect.Kind.EXPLOSION) || kind==VisualEffect.Kind.CRUSHED_PLANT
                    || BattleRenderOrder.followsRow(kind)){continue;}
            drawRoofEffect(g,effect);
        }
    }
    private void drawRoofEffect(Graphics2D g,VisualEffect effect){
        if(effect.getKind()==VisualEffect.Kind.EXPLOSION && effect.getPlantType()==PlantType.JALAPENO){
            JalapenoArt.fireOnRoof(assets,g,effect.getRow(),effect.getAge());
            return;
        }
        double x=PlantPlacement.roofX(effect.getX());
        if(x<-180 || x>960){return;}
        int row=effect.getRow();
        // 把通用战斗坐标移到斜屋面上。
        double y="bungee".equals(effect.getMonsterKind())
                ?PlantPlacement.roofBungeeY(row,(int)(effect.getX()/GameConfig.CELL_WIDTH))-40
                :PlantPlacement.roofGroundY(row,x)-40;
        Graphics2D fx=(Graphics2D)g.create();
        fx.translate(x-effect.getX(),y-((row+.5)*GameConfig.CELL_HEIGHT));
        actors.drawFieldEffect(fx,effect,game);
        fx.dispose();
    }
    private void progress(Graphics2D g){
        int x=600,y=575,width=158,height=27;
        if(!assets.drawRegion(GameAssets.Key.FLAG_METER,g,x,y,width,height,0,0,width,height)){
            g.setColor(new Color(35,31,45));g.fillRoundRect(x,y,width,height,9,9);
        }
        ColumnChallenge mode=game.getColumnChallenge();
        int filled=(int)(143*mode.progress());
        if(filled>0 && !assets.drawRegion(GameAssets.Key.FLAG_METER,g,x+151-filled,y,filled,height,151-filled,height,filled,height)){
            g.setColor(new Color(110,167,51));g.fillRect(x+151-filled,y+6,filled,11);
        }
        for(int number=10;number<=30;number+=10){
            int flagX=748-142*number/30, flagY=572-mode.flagLift(number);
            assets.drawRegion(GameAssets.Key.FLAG_PARTS,g,flagX,571,25,25,25,0,25,25);
            if(!assets.drawRegion(GameAssets.Key.FLAG_PARTS,g,flagX,flagY,25,25,50,0,25,25)){
                g.setColor(RED);g.fillRect(flagX,flagY,18,12);
            }
        }
        g.setColor(new Color(88,84,108));g.fillRoundRect(638,589,86,12,4,4);
        g.setFont(new Font("Microsoft YaHei",Font.BOLD,9));g.setColor(new Color(229,208,172));
        g.drawString("关 卡 进 度",657,598);
        int head=x+138-(int)(135*mode.progress());
        if(!assets.drawRegion(GameAssets.Key.FLAG_PARTS,g,head,572,25,25,0,0,25,25)){
            g.setColor(new Color(136,152,94));g.fillOval(head+1,574,22,22);
        }
        ColumnArt.centered(g,mode.name(),548,594,18,GOLD);
    }
    private void hand(Graphics2D g){
        if(game.getState()!=GameState.RUNNING || mouseX<0 || mouseY<0){return;}
        if(shovel){actors.drawShovelCursor(g,mouseX,mouseY,800,600);return;}
        var packet=game.getColumnChallenge().selected();if(packet==null){return;}
        int col=ColumnArt.colAt(mouseX), row=ColumnArt.rowAt(mouseY,col);
        if(game.canPlantAt(packet.type(),row,col)){
            Graphics2D ghost=(Graphics2D)g.create();ghost.setComposite(AlphaComposite.SrcOver.derive(100/255f));
            for(int lane=0;lane<5;lane++){
                if(game.getColumnChallenge().singlePlant() && lane!=row){continue;}
                if(!game.canPlantAt(packet.type(),lane,col)){continue;}
                PlantType type=packet.type();
                int x=PlantPlacement.roofPottedPlantX(type,col);
                if(type==PlantType.COFFEE_BEAN){
                    int hostY=PlantPlacement.roofPottedPlantY(game.getPlant(lane,col).getType(),lane,col);
                    actors.drawCoffee(ghost,x+8,hostY+35,.67,false);
                }else{
                    int y=PlantPlacement.roofPottedPlantY(type,lane,col);
                    actors.drawPlantPreviewPose(ghost,type,x,y,game);
                }
            }
            ghost.dispose();
        }
        actors.drawHeldPlant(g,packet.type(),mouseX,mouseY,game);
    }
    private void drawPrize(Graphics2D g){
        if(claimAge>=1.6){return;}
        Rectangle origin=prize();
        double progress=smooth(claimAge/1.35);
        int width=(int)(PRIZE_WIDTH+(BowlingRewardArt.CUP_WIDTH-PRIZE_WIDTH)*progress);
        int height=(int)(PRIZE_HEIGHT+(BowlingRewardArt.CUP_HEIGHT-PRIZE_HEIGHT)*progress);
        double centerX=origin.getCenterX()+(400-origin.getCenterX())*progress;
        double centerY=origin.getCenterY()+(285-origin.getCenterY())*progress;
        int x=(int)Math.round(centerX-width/2.0),y=(int)Math.round(centerY-height/2.0);
        boolean hover=!trophyTaken && origin.contains(mouseX,mouseY);
        Graphics2D glow=(Graphics2D)g.create();
        glow.translate(centerX,centerY-4);glow.scale(width*.79,height*.75);
        glow.setPaint(PRIZE_GLOW);glow.fillOval(-1,-1,2,2);glow.dispose();
        belt.rewards.trophy(g,x,y,width,height,hover);
        if(hover){ColumnArt.centered(g,"点击领取",x+width/2,y+height+14,15,GOLD);}
        if(trophyTaken){g.setColor(new Color(255,255,255,(int)(255*smooth((claimAge-.42)/1.18))));g.fillRect(0,0,800,600);}
    }
    private void drawResult(Graphics2D g,GameState state){
        if(survival() && state==GameState.WON){survivalHud.result(g);return;}
        g.setColor(new Color(17,11,12,150));g.fillRect(0,0,800,600);
        if (state == GameState.PAUSED) {
            BattleMenu.drawRoofPause(g, survival() ? game.getStageName() : game.getColumnChallenge().name());
            return;
        }
        int height=260;
        g.setColor(new Color(94,87,88));g.fillRoundRect(248,163,304,height,18,18);
        g.setColor(new Color(176,158,142));g.drawRoundRect(253,168,294,height-10,16,16);
        String title=state==GameState.LOST?"僵尸吃掉了你的脑子！"
                :game.getBossBattle()!=null?"已击败僵王博士":game.getColumnChallenge().name()+"通关";
        ColumnArt.centered(g,title,400,221,27,GOLD);
    }
}
