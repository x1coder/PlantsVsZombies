package pvz.ui;

import java.awt.Color;
import java.awt.Font;
import java.awt.GradientPaint;
import java.awt.Graphics;
import java.awt.Graphics2D;
import java.awt.Rectangle;
import java.awt.image.BufferedImage;
import java.util.concurrent.CompletableFuture;
import java.util.concurrent.CompletionException;
import javax.swing.JPanel;
import javax.swing.Timer;
import pvz.audio.AudioManager;
import pvz.model.PlantType;

/** 片尾是独立画面，沿用同一个窗口、全屏状态和音频管理器。 */
@SuppressWarnings("serial")
final class CreditsPanel extends JPanel {
    private static final long serialVersionUID=1L;
    private final AudioManager audio;
    private final GamePanel actors;
    private final GameButton back=new GameButton("跳过片尾"),replay=new GameButton("重播片尾");
    private final Timer timer=new Timer(16,event->tick());
    private CompletableFuture<CreditsArt> preparation;
    private CreditsArt art;
    private BufferedImage film;
    private long lastNanos;
    private double elapsed;
    private boolean started,finished,assetFailure,wasMuted;
    private String returnLabel;

    CreditsPanel(AudioManager audio,GamePanel actors,Runnable onBack){
        this.audio=audio;this.actors=actors;
        setLayout(null);setBackground(Color.BLACK);
        getAccessibleContext().setAccessibleName("片尾动画");
        for(var button:new GameButton[]{back,replay}){
            button.setFont(new Font("Microsoft YaHei",Font.BOLD,16));add(button);
        }
        back.addActionListener(event->onBack.run());
        replay.addActionListener(event->{audio.play(AudioManager.Cue.CLICK);restart();});
    }

    void prepare(){
        if(preparation==null){preparation=CompletableFuture.supplyAsync(CreditsArt::new);}
        audio.prepareCredits();
    }

    void start(String returnLabel){
        this.returnLabel=returnLabel;
        restart();
    }

    private void restart(){
        prepare();
        elapsed=0;started=false;finished=false;wasMuted=audio.isMuted();lastNanos=System.nanoTime();
        back.setText("跳过片尾");replay.setVisible(false);
        doLayout();timer.start();repaint();
    }
    void stop(){timer.stop();}

    private void tick(){
        long now=System.nanoTime();
        if(!started){
            if(!preparation.isDone()){return;}
            try{art=preparation.join();}catch(CompletionException error){assetFailure=true;}
            started=true;
            audio.restartCredits();
        }else{
            boolean muted=audio.isMuted();
            double delta=(now-lastNanos)/1_000_000_000.0;
            double next=elapsed+delta;
            if(wasMuted && !muted){
                // 静音不暂停动画，恢复声音时要从当前镜头的时间继续唱。
                audio.seekCredits(next);
                elapsed=next;
            }else{
                elapsed=followSong(next,delta,audio.creditsSeconds());
            }
            wasMuted=muted;
        }
        lastNanos=now;
        if(elapsed>=CreditsArt.DURATION){
            finished=true;replay.setVisible(true);back.setText(returnLabel);
            doLayout();stop();
        }
        repaint();
    }

    static double followSong(double next,double delta,double played){
        // 声卡按缓冲块上报进度，用它校准速度，画面仍逐帧向前走。
        if(played<0){return next;}
        double correction=delta*.18;
        return next+Math.max(-correction,Math.min(correction,(played-next)*.08));
    }

    private Rectangle view(){
        double scale=Math.min(getWidth()/800.0,getHeight()/600.0);
        int w=(int)Math.round(800*scale),h=(int)Math.round(600*scale);
        return new Rectangle((getWidth()-w)/2,(getHeight()-h)/2,w,h);
    }
    @Override public void doLayout(){
        Rectangle v=view();
        place(back,v,finished?425:649,finished?504:538,finished?154:129);
        place(replay,v,221,504,154);
    }
    private static void place(GameButton button,Rectangle v,int x,int y,int w){
        button.setBounds(v.x+x*v.width/800,v.y+y*v.height/600,w*v.width/800,43*v.height/600);
    }

    @Override protected void paintComponent(Graphics graphics){
        super.paintComponent(graphics);
        Rectangle v=view();
        if(v.isEmpty()){return;}
        var g=(Graphics2D)graphics.create();
        g.clip(v);g.translate(v.x,v.y);g.scale(v.width/800.0,v.height/600.0);
        ColumnArt.quality(g);
        Color ivory=new Color(255,235,165);
        if(finished){
            ColumnArt.centered(g,"植物大战僵尸",400,157,54,ivory);
            ColumnArt.centered(g,"原作 · PopCap Games",400,234,24,Color.WHITE);
            ColumnArt.centered(g,"游戏设计 · George Fan",400,296,22,Color.WHITE);
            ColumnArt.centered(g,"程序 · Tod Semple    美术 · Rich Werner",400,338,22,Color.WHITE);
            ColumnArt.centered(g,"片尾曲与演唱 · Laura Shigihara",400,380,22,Color.WHITE);
        }else if(!started){
            ColumnArt.centered(g,"正在载入片尾…",400,309,25,ivory);
        }else if(!drawFilm(g)){
            g.setPaint(new GradientPaint(0,0,new Color(25,37,67),0,600,new Color(21,47,28)));
            g.fillRect(0,0,800,600);
            g.fillOval(275,380,250,46);
            g.translate(400,333);g.scale(3,3);
            actors.drawPlantAtTime(g,PlantType.SUNFLOWER,0,0,elapsed);
            g.scale(1.0/3,1.0/3);g.translate(-400,-333);
            ColumnArt.centered(g,"Zombies on Your Lawn",400,128,35,ivory);
        }
        g.dispose();
    }

    private boolean drawFilm(Graphics2D screen){
        if(assetFailure || art==null){return false;}
        if(film==null){film=new BufferedImage(ColumnArt.WIDTH,ColumnArt.HEIGHT,BufferedImage.TYPE_INT_RGB);}
        // 动画先在素材的原始分辨率合成。大窗口只放大一次整张画面。
        boolean drawn=art.draw(film,elapsed);
        if(drawn){screen.drawImage(film,0,0,null);}
        return drawn;
    }
}
