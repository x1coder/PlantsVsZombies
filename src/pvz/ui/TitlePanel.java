package pvz.ui;

import java.awt.Color;
import java.awt.Cursor;
import java.awt.Font;
import java.awt.Graphics;
import java.awt.Graphics2D;
import java.awt.Rectangle;
import java.awt.RenderingHints;
import java.awt.event.ActionEvent;
import java.awt.event.MouseAdapter;
import java.awt.event.MouseEvent;
import java.awt.image.BufferedImage;
import java.util.Arrays;
import java.util.function.Consumer;
import javax.swing.AbstractAction;
import javax.swing.JButton;
import javax.swing.JPanel;
import javax.swing.KeyStroke;
import javax.swing.Timer;

/** 保持初代标题画面的比例，用真实加载进度驱动草皮和出土动画。 */
final class TitlePanel extends JPanel {
    private static final long serialVersionUID = 1L;
    private static final int WIDTH=800, HEIGHT=600;
    private static final int BAR_X=239, BAR_Y=512, GRASS_WIDTH=314;
    private static final double[] CUES={.11,.32,.54,.72,.91};
    private static final double EMERGENCE_SECONDS=1;
    private static final double LOGO_SECONDS=.55;
    static final String START_TEXT="点击开始！";
    private static final Font START_FONT=new Font("Microsoft YaHei",Font.BOLD,26);
    private transient TitleArt art;
    private transient BufferedImage backdrop;
    private final Timer animation=new Timer(16,event->advance());
    private final JButton startButton;
    @SuppressWarnings("serial") private final Runnable onStart;
    @SuppressWarnings("serial") private final Consumer<Boolean> onSprout;
    private final double[] sproutedAt=new double[CUES.length];
    private long startedAt;
    private double elapsed,shownProgress,targetProgress;
    private boolean menuPrepared,entered;

    TitlePanel(Runnable onStart,Consumer<Boolean> onSprout) {
        this.onStart=onStart;
        this.onSprout=onSprout;
        Arrays.fill(sproutedAt,-1);
        setLayout(null);
        setBackground(Color.BLACK);
        getAccessibleContext().setAccessibleName("植物大战僵尸开场界面");

        startButton=new ImmediateButton(START_TEXT) {
            private static final long serialVersionUID=1L;
            @Override protected void paintComponent(Graphics graphics) {
                Graphics2D g=(Graphics2D)graphics.create();
                g.scale(getWidth()/321.0,getHeight()/52.0);
                g.setRenderingHint(RenderingHints.KEY_TEXT_ANTIALIASING,RenderingHints.VALUE_TEXT_ANTIALIAS_ON);
                g.setFont(START_FONT);
                int x=(321-g.getFontMetrics().stringWidth(getText()))/2;
                g.setColor(new Color(38,22,12));
                g.drawString(getText(),x+1,40);
                g.setColor(getModel().isRollover()?new Color(250,98,25):new Color(231,195,50));
                g.drawString(getText(),x,38);
                g.dispose();
            }
        };
        startButton.setBorderPainted(false);
        startButton.setContentAreaFilled(false);
        startButton.setOpaque(false);
        startButton.setRolloverEnabled(true);
        startButton.setCursor(Cursor.getPredefinedCursor(Cursor.HAND_CURSOR));
        startButton.setEnabled(false);
        startButton.setVisible(false);
        startButton.addActionListener(event->start());
        add(startButton);
        addMouseListener(new MouseAdapter() {
            @Override public void mousePressed(MouseEvent event) {
                if(event.getButton()==MouseEvent.BUTTON1 && pictureBounds().contains(event.getPoint())){start();}
            }
        });
        getInputMap(WHEN_IN_FOCUSED_WINDOW).put(KeyStroke.getKeyStroke("released ENTER"),"start");
        getInputMap(WHEN_IN_FOCUSED_WINDOW).put(KeyStroke.getKeyStroke("released SPACE"),"start");
        getActionMap().put("start",new AbstractAction() {
            @Override public void actionPerformed(ActionEvent event){start();}
        });
    }

    void animate(TitleArt prepared) {
        art=prepared;
        startedAt=System.nanoTime();
        animation.start();
        repaint();
    }
    void stop(){animation.stop();}

    void setLoadingProgress(double progress){targetProgress=Math.max(targetProgress,progress);}
    void showReady(){
        menuPrepared=true;
        setLoadingProgress(1);
    }

    private void advance(){
        double now=(System.nanoTime()-startedAt)/1e9;
        double previousTime=elapsed;
        double previousProgress=shownProgress;
        double seconds=Math.min(.05,now-previousTime);
        elapsed=now;
        // 后台进度按任务上报，画面以有限速度跟上，切换任务时草皮也不会跳格。
        shownProgress=Math.min(targetProgress,shownProgress+seconds*.97);
        for(int i=0;i<CUES.length;i++){
            if(sproutedAt[i]<0 && shownProgress>=CUES[i]){
                sproutedAt[i]=elapsed;
                onSprout.accept(i==CUES.length-1);
            }
        }
        double lastSprout=-1;
        for(double time:sproutedAt){lastSprout=Math.max(time,lastSprout);}
        if(menuPrepared && shownProgress>=1 && elapsed-lastSprout>=.42 && !startButton.isVisible()){
            startButton.setEnabled(true);startButton.setVisible(true);
        }
        if(previousTime<LOGO_SECONDS){repaint();}
        else if(shownProgress!=previousProgress || lastSprout>=0 && previousTime-lastSprout<EMERGENCE_SECONDS){
            Rectangle picture=pictureBounds();
            int dirtyTop=picture.y+(int)(picture.height*445.0/HEIGHT);
            repaint(picture.x,dirtyTop,picture.width,picture.y+picture.height-dirtyTop);
        }
        if(startButton.isVisible() && elapsed-lastSprout>=EMERGENCE_SECONDS && elapsed>=LOGO_SECONDS){stop();}
    }

    private void start(){
        if(!startButton.isEnabled() || entered){return;}
        entered=true;
        stop();
        onStart.run();
    }

    private Rectangle pictureBounds(){
        double scale=Math.min(getWidth()/(double)WIDTH,getHeight()/(double)HEIGHT);
        int width=(int)Math.round(WIDTH*scale),height=(int)Math.round(HEIGHT*scale);
        return new Rectangle((getWidth()-width)/2,(getHeight()-height)/2,width,height);
    }

    @Override public void doLayout(){
        Rectangle area=pictureBounds();
        double scale=area.width/(double)WIDTH;
        startButton.setBounds(area.x+(int)Math.round(BAR_X*scale),area.y+(int)Math.round(529*scale),
                (int)Math.round(321*scale),(int)Math.round(52*scale));
    }

    @Override protected void paintComponent(Graphics graphics){
        super.paintComponent(graphics);
        Rectangle area=pictureBounds();
        if(art==null || area.isEmpty()){return;}
        Graphics2D g=(Graphics2D)graphics.create();
        g.clip(area);
        g.drawImage(titleBackdrop(area),area.x,area.y,null);
        g.translate(area.x,area.y);
        g.scale(area.width/(double)WIDTH,area.height/(double)HEIGHT);
        g.setRenderingHint(RenderingHints.KEY_ANTIALIASING,RenderingHints.VALUE_ANTIALIAS_ON);
        g.setRenderingHint(RenderingHints.KEY_INTERPOLATION,RenderingHints.VALUE_INTERPOLATION_BILINEAR);
        double drop=Math.min(1,elapsed/LOGO_SECONDS);
        art.drawLogo(g,15-(int)Math.round(150*Math.pow(1-drop,2)));
        art.drawBar(g,BAR_X,BAR_Y,(int)Math.round(GRASS_WIDTH*shownProgress),GRASS_WIDTH);
        for(int i=0;i<CUES.length;i++){
            if(sproutedAt[i]<0){break;}
            boolean zombie=i==CUES.length-1;
            double x=225+GRASS_WIDTH*CUES[i]-(zombie?20:0);
            drawEmergence(g,i,zombie,x);
        }
        g.dispose();
    }

    private BufferedImage titleBackdrop(Rectangle area){
        if(backdrop==null || backdrop.getWidth()!=area.width || backdrop.getHeight()!=area.height){
            backdrop=new BufferedImage(area.width,area.height,BufferedImage.TYPE_INT_RGB);
            Graphics2D background=backdrop.createGraphics();
            background.setRenderingHint(RenderingHints.KEY_INTERPOLATION,RenderingHints.VALUE_INTERPOLATION_BILINEAR);
            background.scale(area.width/(double)WIDTH,area.height/(double)HEIGHT);
            art.drawBackground(background);
            background.dispose();
        }
        return backdrop;
    }

    private void drawEmergence(Graphics2D g,int index,boolean zombie,double x){
        Graphics2D actor=(Graphics2D)g.create();
        actor.translate(x,index==2?506:511);
        if(index==2){actor.scale(1.1,1.3);}
        else if(index==1 || index==3){actor.scale(-1,1);}
        double phase=Math.min(1,(elapsed-sproutedAt[index])/EMERGENCE_SECONDS);
        art.drawEmergence(actor,zombie,phase);
        actor.dispose();
    }
}
