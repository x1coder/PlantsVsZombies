package pvz.ui;

import java.awt.Color;
import java.awt.Cursor;
import java.awt.Dimension;
import java.awt.Font;
import java.awt.Graphics;
import java.awt.Graphics2D;
import java.awt.Rectangle;
import java.awt.RenderingHints;
import java.awt.Shape;
import java.awt.geom.AffineTransform;
import java.awt.image.BufferedImage;
import javax.swing.JButton;
import javax.swing.JPanel;
import javax.swing.Timer;

/** 参考原版布局：木牌标题、四块凸起石牌、底部图鉴书与花盆入口。 */
public final class MenuPanel extends JPanel {
    private static final long serialVersionUID = 1L;
    private static final String CREDITS_TITLE = "片尾动画";
    @SuppressWarnings("serial") private final GameAssets assets;
    @SuppressWarnings("serial") private final Runnable onStoneClick;
    private final MenuButton start;
    private final MenuButton sound;
    private final MenuButton levelSelect;
    private final MenuButton survivalButton;
    private final MenuButton gardenButton;
    private String gardenStatus = "按 G 进入";
    @SuppressWarnings("serial") private Runnable onGarden=()->{};
    void setGardenAction(Runnable action){onGarden=action;}
    void setGardenStatus(String status) {
        if (!gardenStatus.equals(status)) { gardenStatus=status; gardenButton.repaint(); }
    }
    @SuppressWarnings("serial") private Runnable onSurvival=()->{};
    @SuppressWarnings("serial") private Runnable onPuzzle=()->{};
    @SuppressWarnings("serial") private Runnable onCredits=()->{};
    void setSurvivalAction(Runnable action){onSurvival=action;}
    void setPuzzleAction(Runnable action){onPuzzle=action;}
    void setCreditsAction(Runnable action){onCredits=action;}
    void setSurvivalResume(boolean value){
        String title=value?"继续生存":"生存模式";
        if(!title.equals(survivalButton.getText())){
            survivalButton.setText(title);
            survivalButton.setToolTipText(value?"选择地图，继续已有的生存进度":"草坪、泳池和屋顶分别保存进度");
        }
    }
    private boolean levelSelectionUnlocked;
    private boolean resume;
    private String adventureLevel="1-1";
    private String notice = "欢迎回来，准备好守住你的花园！";
    private transient BufferedImage backgroundCache;
    private transient BufferedImage welcomeCache;
    @SuppressWarnings("serial") private transient MenuOpeningArt openingArt;
    private final Timer animation=new Timer(16,event->advanceAnimation());
    @SuppressWarnings("serial") private transient Runnable onLaugh, onAdventureOpened;
    private boolean enteringMenu, enteringAdventure;
    private long animationStarted;
    private double animationTime;
    private String cachedNotice;
    private String audioText;
    private String saveStatus="";
    private boolean campaignCompleted;
    void setAdventureLevel(String name) {
        if(!name.equals(adventureLevel)){adventureLevel=name;start.repaint();}
    }
    void setCampaignCompleted(boolean value) { if(campaignCompleted!=value){campaignCompleted=value;backgroundCache=null;repaint();} }
    void setLevelSelectionUnlocked(boolean value) {
        if(levelSelectionUnlocked==value){return;}levelSelectionUnlocked=value;
        if(value){notice="冒险已通关，可以自由选择关卡重玩";welcomeCache=null;}
        levelSelect.setText(value?"选择关卡":"通关后选关");
        levelSelect.setToolTipText(value?"自由重玩已通关的冒险关卡":"首次冒险需要按顺序通关");repaint();
    }
    void setSaveStatus(String text) { if(!text.equals(saveStatus)){saveStatus=text;repaint();} }

    MenuPanel(GameAssets assets, Runnable onStart, Runnable onAlmanac, Runnable onHelp,
              Runnable onSound, Runnable onExit, Runnable onStoneClick) {
        this(assets,onStart,onAlmanac,onHelp,onSound,onExit,onStoneClick,()->{});
    }
    MenuPanel(GameAssets assets, Runnable onStart, Runnable onAlmanac, Runnable onHelp,
              Runnable onSound, Runnable onExit, Runnable onStoneClick, Runnable onSelectLevel) {
        this.assets = assets;
        this.onStoneClick=onStoneClick;
        setLayout(null);
        setBackground(Color.BLACK);
        setPreferredSize(new Dimension(1160, 740));
        start = entry("冒险模式", MenuSelectorArt.Entry.ADVENTURE, () -> {
            onStart.run();
        });
        levelSelect=entry("通关后选关", MenuSelectorArt.Entry.LEVELS, () -> {
            if(levelSelectionUnlocked){onSelectLevel.run();}
            else{notice="首次冒险请依次通关，通关后开放选关";repaint();}
        });
        levelSelect.setToolTipText("首次冒险需要按顺序通关");
        entry("解谜模式", MenuSelectorArt.Entry.PUZZLE, () -> {
            onPuzzle.run();
        }).setToolTipText("传送带、保龄球、砸罐子、我是僵尸和僵王战");
        survivalButton=entry("生存模式", MenuSelectorArt.Entry.SURVIVAL, () -> {
            onSurvival.run();
        });
        survivalButton.setToolTipText("草坪、泳池和屋顶分别保存进度");
        entry("图鉴", MenuSelectorArt.Entry.ALMANAC, onAlmanac);
        entry(CREDITS_TITLE, MenuSelectorArt.Entry.CREDITS, () -> {
            onCredits.run();
        }).setToolTipText("播放向日葵演唱的片尾动画");
        gardenButton=entry("四季花房",MenuSelectorArt.Entry.GARDEN,()->onGarden.run());
        gardenButton.setToolTipText("种植、集市、引水渠和成就簿（G）");
        sound=entry("选项",MenuSelectorArt.Entry.OPTIONS,onSound);
        entry("帮助",MenuSelectorArt.Entry.HELP,onHelp);
        entry("退出",MenuSelectorArt.Entry.EXIT,onExit);
    }

    private MenuButton entry(String title,MenuSelectorArt.Entry entry,Runnable action) {
        MenuButton button=new MenuButton(title,entry);
        if(entry.stone()){button.putClientProperty("stoneEntry",Boolean.TRUE);}
        button.addActionListener(event -> {if(entry.stone()){onStoneClick.run();}action.run();});
        add(button);
        return button;
    }

    JButton getStartButton() { return start; }
    void setResume(boolean value) {
        if (resume == value) { return; }
        resume = value;
        start.setText(value ? "继续游戏" : "冒险模式");
    }
    void setAudioText(String text) {
        if (text.equals(audioText)) { return; }
        audioText = text;
        sound.setToolTipText(text + "，点击切换；快捷键 M");
        repaint();
    }

    void playOpening(MenuOpeningArt art) {
        openingArt=art;
        enteringMenu=true;
        startAnimation();
    }

    boolean opening(){return enteringMenu || enteringAdventure;}
    boolean adventureOpening(){return enteringAdventure;}

    void playAdventureOpening(MenuOpeningArt art,Runnable laugh,Runnable finished){
        openingArt=art;
        enteringAdventure=true;
        onLaugh=laugh;
        onAdventureOpened=finished;
        startAnimation();
    }

    private void startAnimation(){
        animationTime=0;
        animationStarted=0;
        for(java.awt.Component button:getComponents()){
            button.setEnabled(false);
            // 鼠标按住入口时也不要把动画期间的按下态留在按钮上。
            ((JButton)button).getModel().setRollover(false);
        }
        animation.start();
        repaint();
    }

    private void advanceAnimation(){
        long now=System.nanoTime();
        if(animationStarted==0){animationStarted=now;}
        double previous=animationTime;
        animationTime=(now-animationStarted)/1e9;
        if(enteringAdventure && onLaugh!=null && animationTime>=MenuOpeningArt.LAUGH_SECONDS){
            onLaugh.run();
            onLaugh=null;
        }
        double duration=enteringMenu?MenuOpeningArt.OPEN_SECONDS:MenuOpeningArt.ADVENTURE_SECONDS;
        if(animationTime>=duration){
            finishAnimation();
            Runnable finished=onAdventureOpened;
            onAdventureOpened=null;
            if(finished!=null){finished.run();}
            repaint();
        }else if(enteringMenu && previous>=MenuOpeningArt.LANDING_SECONDS){
            // 石碑已经落位，接下来只需重绘左上角仍在晃动的木牌。
            Rectangle view=canvas();
            repaint(view.x,view.y,(int)Math.ceil(view.width*314.0/MenuSelectorArt.WIDTH),
                    (int)Math.ceil(view.height*224.0/MenuSelectorArt.HEIGHT));
        }else if(enteringMenu || MenuOpeningArt.handFrame(previous)!=MenuOpeningArt.handFrame(animationTime)
                || (int)(previous*5)!=(int)(animationTime*5)){
            repaint();
        }
    }

    private void finishAnimation(){
        if(enteringMenu){openingArt.releaseEntrance();}
        stopAnimation();
        for(java.awt.Component button:getComponents()){button.setEnabled(true);}
    }

    void stopAnimation(){
        animation.stop();
        enteringMenu=false;
        enteringAdventure=false;
        onLaugh=null;
    }

    private static Rectangle canvas(int panelWidth,int panelHeight) {
        double scale=Math.min(panelWidth/(double)MenuSelectorArt.WIDTH,panelHeight/(double)MenuSelectorArt.HEIGHT);
        int width=(int)Math.round(MenuSelectorArt.WIDTH*scale),height=(int)Math.round(MenuSelectorArt.HEIGHT*scale);
        return new Rectangle((panelWidth-width)/2,(panelHeight-height)/2,width,height);
    }

    private Rectangle canvas(){return canvas(getWidth(),getHeight());}

    static Dimension canvasPixels(Dimension content,AffineTransform display){
        Rectangle view=canvas(content.width,content.height);
        var pixels=new RasterSize(view.width,view.height,display);
        return new Dimension(pixels.width(),pixels.height());
    }

    @Override public void doLayout() {
        Rectangle view=canvas();
        if(view.isEmpty()){return;}
        for(java.awt.Component button:getComponents()){((MenuButton)button).place(view);}
    }

    @Override protected void paintComponent(Graphics graphics) {
        super.paintComponent(graphics);
        Rectangle view=canvas();
        if(view.isEmpty()){return;}
        AffineTransform display=((Graphics2D)graphics).getTransform();
        var pixels=new RasterSize(view.width,view.height,display);
        Graphics2D scene=(Graphics2D)graphics.create(view.x,view.y,view.width,view.height);
        if(enteringMenu && animationTime<MenuOpeningArt.LANDING_SECONDS){
            BufferedImage frame=openingArt.entranceFrame(pixels.width(),pixels.height(),animationTime);
            if(frame!=null){scene.drawImage(frame,0,0,view.width,view.height,null);}
            else{
                scene.scale(view.width/(double)MenuSelectorArt.WIDTH,view.height/(double)MenuSelectorArt.HEIGHT);
                assets.menuSelector.backdrop(scene,assets,MenuOpeningArt.graveOffset(animationTime));
            }
            scene.dispose();
            return;
        }
        prepareBackground(pixels);
        scene.drawImage(backgroundCache,0,0,view.width,view.height,null);
        scene.dispose();
        paintWelcome(graphics,view,display);
        paintStatus(graphics,view);
    }

    private void prepareBackground(RasterSize pixels){
        if(pixels.matches(backgroundCache)){return;}
        BufferedImage backdrop=assets.menuSelector.backdropAt(pixels.width(),pixels.height());
        if(backdrop!=null && !campaignCompleted){
            backgroundCache=backdrop;
            return;
        }
        backgroundCache=pixels.image(BufferedImage.TYPE_INT_RGB);
        Graphics2D g=renderTo(backgroundCache,MenuSelectorArt.WIDTH,MenuSelectorArt.HEIGHT);
        if(backdrop!=null){g.drawImage(backdrop,0,0,MenuSelectorArt.WIDTH,MenuSelectorArt.HEIGHT,null);}
        else{assets.menuSelector.backdrop(g,assets,0);}
        if(campaignCompleted){assets.drawSilverTrophy(g,249,416,65,116);}
        g.dispose();
    }

    private void paintStatus(Graphics graphics,Rectangle view){
        if(saveStatus.isEmpty()){return;}
        Graphics2D label=(Graphics2D)graphics.create(view.x,view.y,view.width,view.height);
        quality(label);label.scale(view.width/(double)MenuSelectorArt.WIDTH,view.height/(double)MenuSelectorArt.HEIGHT);
        MenuSelectorArt.center(label,saveStatus,142,578,new Font("Microsoft YaHei",Font.PLAIN,11),new Color(238,237,205),242,true);
        label.dispose();
    }

    private void paintWelcome(Graphics graphics,Rectangle view,AffineTransform display){
        int height=prepareWelcome(view,display);
        int y=enteringMenu?(int)Math.round(MenuOpeningArt.signOffset(animationTime)*view.height/MenuSelectorArt.HEIGHT):0;
        graphics.drawImage(welcomeCache,view.x,view.y+y,view.width,height,null);
    }

    private int prepareWelcome(Rectangle view,AffineTransform display){
        int height=(int)Math.ceil(view.height*218.0/MenuSelectorArt.HEIGHT);
        var pixels=new RasterSize(view.width,height,display);
        if(!pixels.matches(welcomeCache) || !notice.equals(cachedNotice)){
            welcomeCache=pixels.image(BufferedImage.TYPE_INT_ARGB_PRE);
            Graphics2D sign=renderTo(welcomeCache,MenuSelectorArt.WIDTH,height*(double)MenuSelectorArt.HEIGHT/view.height);
            assets.menuSelector.sign(sign,notice);
            sign.dispose();cachedNotice=notice;
        }
        return height;
    }

    @Override protected void paintChildren(Graphics graphics){
        Rectangle view=canvas();
        if(enteringMenu && animationTime<MenuOpeningArt.LANDING_SECONDS){
            int offset=(int)Math.round(MenuOpeningArt.graveOffset(animationTime)*view.height/MenuSelectorArt.HEIGHT);
            Graphics translated=graphics.create(0,offset,getWidth(),getHeight());
            super.paintChildren(translated);
            translated.dispose();
        }else{
            super.paintChildren(graphics);
        }
        if(enteringAdventure){
            Graphics2D effect=(Graphics2D)graphics.create(view.x,view.y,view.width,view.height);
            effect.setRenderingHint(RenderingHints.KEY_ANTIALIASING,RenderingHints.VALUE_ANTIALIAS_ON);
            effect.setRenderingHint(RenderingHints.KEY_INTERPOLATION,RenderingHints.VALUE_INTERPOLATION_BILINEAR);
            effect.scale(view.width/(double)MenuSelectorArt.WIDTH,view.height/(double)MenuSelectorArt.HEIGHT);
            openingArt.drawHand(effect,animationTime);
            effect.dispose();
        }
    }

    /** 先画待机画面，悬停首次出现时再生成对应的小块缓存。 */
    void prepareCaches() {
        doLayout();
        Rectangle view=canvas();
        if(view.isEmpty()){return;}
        var configuration=getGraphicsConfiguration();
        var display=configuration==null?new AffineTransform():configuration.getDefaultTransform();
        prepareBackground(new RasterSize(view.width,view.height,display));
        prepareWelcome(view,display);
        for(java.awt.Component button:getComponents()){((MenuButton)button).prepareCache(display,0);}
    }

    private static void quality(Graphics2D g) {
        g.setRenderingHint(RenderingHints.KEY_ANTIALIASING,RenderingHints.VALUE_ANTIALIAS_ON);
        g.setRenderingHint(RenderingHints.KEY_TEXT_ANTIALIASING,RenderingHints.VALUE_TEXT_ANTIALIAS_ON);
        g.setRenderingHint(RenderingHints.KEY_INTERPOLATION,RenderingHints.VALUE_INTERPOLATION_BICUBIC);
    }

    private static Graphics2D renderTo(BufferedImage image,double width,double height){
        Graphics2D g=image.createGraphics();
        quality(g);
        g.scale(image.getWidth()/width,image.getHeight()/height);
        return g;
    }

    /** 缓存按显示器的实际像素数绘制，避免高 DPI 下把已栅格化的字再拉伸一遍。 */
    private record RasterSize(int width,int height){
        RasterSize(int width,int height,AffineTransform display){
            this(Math.max(1,(int)Math.ceil(width*display.getScaleX())),
                    Math.max(1,(int)Math.ceil(height*display.getScaleY())));
        }
        boolean matches(BufferedImage image){
            return image!=null && image.getWidth()==width && image.getHeight()==height;
        }
        BufferedImage image(int type){return new BufferedImage(width,height,type);}
    }

    private final class MenuButton extends ImmediateButton {
        private static final long serialVersionUID = 1L;
        private final MenuSelectorArt.Entry entry;
        private transient Shape hit;
        private Rectangle placedView=new Rectangle();
        private transient BufferedImage[] appearance;
        private String cachedLabel;

        MenuButton(String title,MenuSelectorArt.Entry entry){
            super(title);
            this.entry=entry;
            setContentAreaFilled(false);
            setBorderPainted(false);
            setFocusPainted(false);
            setFocusable(false);
            setRolloverEnabled(true);
            setCursor(Cursor.getPredefinedCursor(Cursor.HAND_CURSOR));
        }

        private void place(Rectangle view){
            if(placedView.equals(view)){return;}
            placedView=view;
            var transform=AffineTransform.getTranslateInstance(view.x,view.y);
            transform.scale(view.width/(double)MenuSelectorArt.WIDTH,view.height/(double)MenuSelectorArt.HEIGHT);
            Rectangle bounds=transform.createTransformedShape(entry.bounds).getBounds();
            bounds.grow(2,2);
            setBounds(bounds);
            transform.preConcatenate(AffineTransform.getTranslateInstance(-bounds.x,-bounds.y));
            hit=transform.createTransformedShape(entry.hit);
            appearance=null;
        }

        @Override public boolean contains(int x,int y){return hit!=null && hit.contains(x,y);}

        @Override protected void paintComponent(Graphics graphics){
            boolean pulse=entry==MenuSelectorArt.Entry.ADVENTURE && enteringAdventure && ((int)(animationTime*5)%2==0);
            boolean pressed=getModel().isPressed();
            int state=pressed || getModel().isRollover() || pulse?1:0;
            prepareCache(((Graphics2D)graphics).getTransform(),state);
            int offset=pressed && entry.stone()?1:0;
            graphics.drawImage(appearance[state],0,offset,getWidth(),getHeight(),null);
        }

        private void prepareCache(AffineTransform display,int state){
            String detail=entry==MenuSelectorArt.Entry.GARDEN?gardenStatus:adventureLevel;
            String label=entry==MenuSelectorArt.Entry.ADVENTURE || entry==MenuSelectorArt.Entry.GARDEN
                    ? getText()+detail : getText();
            var pixels=new RasterSize(getWidth(),getHeight(),display);
            if(appearance!=null && !label.equals(cachedLabel)){appearance=null;}
            if(appearance==null){
                appearance=new BufferedImage[2];
                cachedLabel=label;
            }
            if(pixels.matches(appearance[state])){return;}
            appearance[state]=pixels.image(BufferedImage.TYPE_INT_ARGB_PRE);
            Graphics2D g=renderTo(appearance[state],getWidth(),getHeight());
            g.translate(placedView.x-getX(),placedView.y-getY());
            g.scale(placedView.width/(double)MenuSelectorArt.WIDTH,placedView.height/(double)MenuSelectorArt.HEIGHT);
            assets.menuSelector.control(g,entry,getText(),detail,state!=0);
            g.dispose();
        }
    }
}
