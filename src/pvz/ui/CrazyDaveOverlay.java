package pvz.ui;

import java.awt.*;
import java.awt.event.*;
import java.awt.image.BufferedImage;
import java.util.function.Consumer;
import javax.swing.*;
import pvz.audio.AudioManager;
import pvz.model.*;

/** 模态教学层：截住输入并冻结背景，不在战斗过程中随机弹出。 */
@SuppressWarnings("serial")
final class CrazyDaveOverlay extends JPanel {
    private final CrazyDaveArt art;
    private final AudioManager audio;
    private final Consumer<GameModel> save;
    private final Timer animation=new Timer(16,event->tick());
    private GameModel owner;
    private Runnable finished;
    private BufferedImage backdrop;
    private long lastTick;
    private int announcedPage=-1;
    CrazyDaveOverlay(CrazyDaveArt art,AudioManager audio,Consumer<GameModel> save){
        this.art=art;this.audio=audio;this.save=save;setOpaque(true);setFocusable(true);setFocusTraversalKeysEnabled(false);setVisible(false);
        getAccessibleContext().setAccessibleName("疯狂戴夫对话");
        addMouseListener(new MouseAdapter(){@Override public void mousePressed(MouseEvent event){if(SwingUtilities.isLeftMouseButton(event)){next();}}});
        for(String key:new String[]{"SPACE","ENTER","ESCAPE"}){
            getInputMap(WHEN_FOCUSED).put(KeyStroke.getKeyStroke(key),key);
            getActionMap().put(key,new AbstractAction(){@Override public void actionPerformed(ActionEvent event){if(key.equals("ESCAPE")){skip();}else{next();}}});
        }
    }
    boolean active(){return owner!=null;}
    GameModel owner(){return owner;}
    boolean open(GameModel game,DaveDialogue.Scene scene,Runnable onFinished){
        if(active() || !game.beginDaveDialogue(scene)){return false;}
        owner=game;finished=onFinished;announcedPage=-1;captureBackdrop();
        audio.setJackLoop(false);audio.setDiggerLoop(false);audio.setScene(scene==DaveDialogue.Scene.STORM?AudioManager.Scene.STORM:AudioManager.Scene.MENU);
        lastTick=System.nanoTime();setVisible(true);requestFocusInWindow();animation.start();save.accept(owner);syncSpeech();repaint();return true;
    }
    private void captureBackdrop(){
        JRootPane root=SwingUtilities.getRootPane(this);if(root==null){return;}
        Container content=root.getContentPane();int w=Math.max(1,content.getWidth()),h=Math.max(1,content.getHeight());
        backdrop=new BufferedImage(w,h,BufferedImage.TYPE_INT_RGB);Graphics2D g=backdrop.createGraphics();content.printAll(g);g.dispose();
    }
    private void tick(){long now=System.nanoTime();double seconds=Math.min(.05,(now-lastTick)/1_000_000_000.0);lastTick=now;advance(seconds);}
    void advance(double seconds){
        if(!active()){return;}owner.updateDaveDialogue(seconds);
        if(owner.getDaveDialogue().done()){close();return;}syncSpeech();repaint();
    }
    void next(){
        if(!active()){return;}owner.nextDaveLine();
        if(owner.getDaveDialogue().state()==DaveDialogue.State.LEAVING){audio.stopDaveSpeech();}
        save.accept(owner);syncSpeech();repaint();
    }
    void skip(){if(!active()){return;}owner.skipDaveDialogue();close();}
    private void syncSpeech(){
        DaveDialogue dialogue=owner.getDaveDialogue();
        if(!dialogue.showsBubble() || dialogue.page()==announcedPage){return;}
        announcedPage=dialogue.page();
        String name=switch(dialogue.line().voice()){case SHORT->"DAVE_SHORT"+dialogue.variant();case LONG->"DAVE_LONG"+dialogue.variant();case EXTRA->"DAVE_EXTRA"+dialogue.variant();case CRAZY->"DAVE_CRAZY";};
        audio.playDaveSpeech(AudioManager.Cue.valueOf(name));save.accept(owner);
    }
    private void close(){
        GameModel previous=owner;Runnable onFinished=finished;owner=null;finished=null;animation.stop();audio.stopDaveSpeech();setVisible(false);backdrop=null;save.accept(previous);
        if(onFinished!=null){onFinished.run();}
    }
    void suspend(){
        animation.stop();audio.stopDaveSpeech();if(owner!=null){save.accept(owner);}owner=null;finished=null;backdrop=null;setVisible(false);
    }
    @Override protected void paintComponent(Graphics graphics){
        Graphics2D g=(Graphics2D)graphics.create();g.setColor(Color.BLACK);g.fillRect(0,0,getWidth(),getHeight());
        if(backdrop!=null){double fit=Math.min(getWidth()/(double)backdrop.getWidth(),getHeight()/(double)backdrop.getHeight());int w=(int)Math.round(backdrop.getWidth()*fit),h=(int)Math.round(backdrop.getHeight()*fit);g.drawImage(backdrop,(getWidth()-w)/2,(getHeight()-h)/2,w,h,null);}
        if(owner!=null){
            double fit=Math.min(getWidth()/1160.0,getHeight()/680.0);g.translate((getWidth()-1160*fit)/2,(getHeight()-680*fit)/2);g.scale(fit,fit);art.draw(g,owner.getDaveDialogue());
            String hint="单击 / 空格继续 · Esc跳过";g.setFont(new Font("Microsoft YaHei",Font.BOLD,16));int x=1130-g.getFontMetrics().stringWidth(hint);
            g.setColor(new Color(28,24,20));g.drawString(hint,x+1,652);g.setColor(new Color(255,242,207));g.drawString(hint,x,651);
        }g.dispose();
    }
}
