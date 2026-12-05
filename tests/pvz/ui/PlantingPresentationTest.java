package pvz.ui;

import java.awt.*;
import java.awt.event.MouseEvent;
import java.awt.image.BufferedImage;
import java.nio.file.*;
import javax.imageio.ImageIO;
import pvz.model.*;

/** 原版式光标与土屑/水花检查：检查实际像素和鼠标输入，不依赖格框。 */
public final class PlantingPresentationTest {
    private PlantingPresentationTest(){ }
    public static void main(String[] args)throws Exception{
        Files.createDirectories(Path.of("out/planting-review"));GameAssets assets=new GameAssets();assets.prepareGameplay();GamePanel.Art art=new GamePanel.Art(assets);
        for(int map:new int[]{0,2,3}){held(assets,art,map);}
        for(double scale:new double[]{.75,1,1.5}){for(int map:new int[]{0,1,2}){mouse(assets,art,map,scale);}}
        particles(assets,art,false);particles(assets,art,true);roof(assets,art);
        System.out.println("PASS: all 48 held plant poses on lawn/pool/roof; native mouse following, legal 100/255 previews without grid tint/corners, invalid targets/right-click/shovel/bottom row at 75/100/150%; original soil/water sprites, bounded repeatable particle images and roof preview");
    }
    private static void held(GameAssets assets,GamePanel.Art art,int map)throws Exception{
        GameModel game=pvz.model.PlantingEffectsTest.board(map);GamePanel panel=new GamePanel(game,assets,()->{},art);
        BufferedImage atlas=new BufferedImage(1440,1200,BufferedImage.TYPE_INT_RGB);Graphics2D sheet=atlas.createGraphics();sheet.setColor(new Color(62,93,65));sheet.fillRect(0,0,1440,1200);
        int index=0;for(PlantType type:PlantType.values()){
            BufferedImage tile=new BufferedImage(300,230,BufferedImage.TYPE_INT_ARGB_PRE);Graphics2D g=tile.createGraphics();panel.drawHeldPlant(g,type,110,80,game);g.dispose();
            check(visible(tile)>30,"原尺寸手持姿态可见：map="+map+" type="+type);
            int x=index%8*180,y=index/8*200;sheet.drawImage(tile,x,y,180,165,null);sheet.setFont(new Font("Microsoft YaHei",Font.PLAIN,14));sheet.setColor(Color.WHITE);sheet.drawString(type.getName(),x+12,y+185);index++;
        }sheet.dispose();save(atlas,"held-all-"+map);
    }
    private static void mouse(GameAssets assets,GamePanel.Art art,int map,double scale)throws Exception{
        GameModel game=pvz.model.PlantingEffectsTest.board(map);int row=map==2?5:2,col=1;
        GamePanel panel=new GamePanel(game,assets,()->{},art);panel.setSize((int)(1160*scale),(int)(680*scale));panel.selectPlant(PlantType.PEASHOOTER);
        move(panel,0,0,MouseEvent.MOUSE_EXITED);BufferedImage before=paint(panel);
        int x=panel.fieldViewX((col+.5)*94),y=panel.fieldViewY((row+.5)*82);move(panel,x,y,MouseEvent.MOUSE_MOVED);BufferedImage after=paint(panel);
        Rectangle corner=new Rectangle((int)(panel.fieldViewX(col*94+4)*scale),(int)(panel.fieldViewY(row*82+4)*scale),Math.max(2,(int)(3*scale)),Math.max(2,(int)(3*scale)));
        check(diff(before,after,corner)==0,"不再染色或描绘格角");check(diff(before,after,null)>100,"合法目标有植物落点与手持原图");
        save(after,"hover-"+map+"-"+scale);
        move(panel,x+15,y+8,MouseEvent.MOUSE_MOVED);check(diff(after,paint(panel),null)>80,"鼠标在同格内移动，手持植物连续跟随");
        click(panel,x,y,MouseEvent.BUTTON1);check(game.getPlant(row,col) instanceof Peashooter && !panel.isPlantSelected(),"种一次消耗选择");
        check(game.getEffects().stream().anyMatch(e->e.getKind()==VisualEffect.Kind.PLANTING_DIRT),"真实落地触发土屑");
        panel.selectPlant(PlantType.WALL_NUT);move(panel,0,0,MouseEvent.MOUSE_EXITED);BufferedImage occupied=paint(panel);move(panel,x,y,MouseEvent.MOUSE_MOVED);
        check(diff(occupied,paint(panel),corner)==0,"已有植物的禁种格不画红块");click(panel,x,y,MouseEvent.BUTTON3);check(!panel.isPlantSelected(),"右键取消手持植物");
        panel.selectShovel();move(panel,0,0,MouseEvent.MOUSE_EXITED);BufferedImage noCursor=paint(panel);move(panel,x,y,MouseEvent.MOUSE_MOVED);
        check(diff(noCursor,paint(panel),corner)==0 && diff(noCursor,paint(panel),null)>100,"铲子保留，格框移除");save(paint(panel),"shovel-"+map+"-"+scale);
    }
    private static void particles(GameAssets assets,GamePanel.Art art,boolean water)throws Exception{
        GameModel game=pvz.model.PlantingEffectsTest.board(water?2:0);game.plant(water?PlantType.LILY_PAD:PlantType.PEASHOOTER,2,3);
        VisualEffect effect=game.getEffects().get(0);GamePanel panel=new GamePanel(game,assets,()->{},art);panel.setSize(1160,680);
        BufferedImage strip=new BufferedImage(1200,260,BufferedImage.TYPE_INT_ARGB_PRE);Graphics2D page=strip.createGraphics();
        for(int i=0;i<4;i++){
            BufferedImage first=particle(panel,game,effect),second=particle(panel,game,effect);check(diff(first,second,null)==0,"绘制不重抽随机数或推进粒子");
            if(!Boolean.getBoolean("pvz.assets.disabled")){check(visible(first)>5,"原土屑/水花图集确实显示");}
            page.drawImage(first,i*300,0,null);for(int t=0;t<4;t++){game.update(.02);}
        }page.dispose();save(strip,water?"water-particles":"soil-particles");save(paint(panel),water?"water-planted":"soil-planted");
    }
    private static BufferedImage particle(GamePanel panel,GameModel game,VisualEffect effect){
        BufferedImage image=new BufferedImage(300,260,BufferedImage.TYPE_INT_ARGB_PRE);Graphics2D g=image.createGraphics();g.translate(150-effect.getX(),170-effect.getWorldY());panel.drawFieldEffect(g,effect,game);g.dispose();return image;
    }
    private static void roof(GameAssets assets,GamePanel.Art art)throws Exception{
        GameModel game=GameModel.roofConveyor(42);GamePanel actors=new GamePanel(game,assets,()->{},art);
        try(pvz.audio.AudioManager audio=new pvz.audio.AudioManager()){
            ColumnPanel panel=new ColumnPanel(assets,new BowlingArt(assets),actors,audio,g->{},()->{},()->{},()->{});
            var f=ColumnPanel.class.getDeclaredField("game");f.setAccessible(true);f.set(panel,game);panel.setSize(1160,680);game.start();
            for(int i=0;i<80;i++){game.update(.02);}var p=game.getColumnChallenge().packets().get(0);Rectangle v=panel.view();
            panel.dispatchEvent(new MouseEvent(panel,MouseEvent.MOUSE_PRESSED,0,0,v.x+(int)((p.x()+3)*v.width/800),v.y+22*v.height/600,1,false,MouseEvent.BUTTON1));
            panel.dispatchEvent(new MouseEvent(panel,MouseEvent.MOUSE_MOVED,0,0,v.x+80*v.width/800,v.y+204*v.height/600,0,false));
            check(game.getColumnChallenge().selected()==p,"屋顶实际取卡");save(paint(panel),"roof-held-preview");panel.stop();
        }
    }
    private static BufferedImage paint(javax.swing.JComponent panel){BufferedImage image=new BufferedImage(panel.getWidth(),panel.getHeight(),BufferedImage.TYPE_INT_RGB);Graphics2D g=image.createGraphics();panel.paint(g);g.dispose();return image;}
    private static void click(GamePanel p,int x,int y,int button){p.dispatchEvent(new MouseEvent(p,MouseEvent.MOUSE_PRESSED,0,0,(int)Math.round(x*p.getWidth()/1160.0),(int)Math.round(y*p.getHeight()/680.0),1,false,button));}
    private static void move(GamePanel p,int x,int y,int type){p.dispatchEvent(new MouseEvent(p,type,0,0,(int)Math.round(x*p.getWidth()/1160.0),(int)Math.round(y*p.getHeight()/680.0),0,false));}
    private static int visible(BufferedImage image){int n=0;for(int y=0;y<image.getHeight();y++)for(int x=0;x<image.getWidth();x++){if((image.getRGB(x,y)>>>24)>10){n++;}}return n;}
    private static int diff(BufferedImage a,BufferedImage b,Rectangle area){Rectangle r=area==null?new Rectangle(0,0,a.getWidth(),a.getHeight()):area;int n=0;for(int y=r.y;y<r.y+r.height;y++)for(int x=r.x;x<r.x+r.width;x++){if(a.getRGB(x,y)!=b.getRGB(x,y)){n++;}}return n;}
    private static void save(BufferedImage image,String name)throws Exception{ImageIO.write(image,"png",Path.of("out/planting-review/"+(Boolean.getBoolean("pvz.assets.disabled")?"fallback-":"")+name+".png").toFile());}
    private static void check(boolean ok,String message){if(!ok){throw new AssertionError(message);}}
}
