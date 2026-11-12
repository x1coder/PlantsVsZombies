package pvz.ui;

import java.awt.*;
import java.awt.image.BufferedImage;
import java.util.*;
import pvz.model.*;

/** 扶梯的持盾、架设、空手、断臂用完整原生骨骼，避免移除梯子时连身体一起抠掉。 */
final class LadderArt {
    private record Sheet(Sprite sprite,int x,int y){ }
    private final Map<String,Sheet> states=new HashMap<>();
    private final BufferedImage[] held=new BufferedImage[3];
    private BufferedImage head;
    LadderArt(){
        if(Boolean.getBoolean("pvz.assets.disabled")){return;}
        try(var input=getClass().getResourceAsStream("/graphics/Ladder/ladder.properties")){
            if(input==null){return;}Properties data=new Properties();data.load(input);
            for(String key:data.stringPropertyNames()){
                if(!key.endsWith(".frames")){continue;}String name=key.substring(0,key.length()-7);
                var url=getClass().getResource("/graphics/Ladder/"+name+".png");if(url==null){continue;}
                states.put(name,new Sheet(Sprite.loadAtlas(url,Integer.parseInt(data.getProperty(key)),8,Integer.parseInt(data.getProperty(name+".width")),Integer.parseInt(data.getProperty(name+".height"))),Integer.parseInt(data.getProperty(name+".anchorX")),Integer.parseInt(data.getProperty(name+".anchorY"))));
            }
            for(int i=0;i<3;i++){var url=getClass().getResource("/graphics/Ladder/held"+i+".png");if(url!=null){held[i]=javax.imageio.ImageIO.read(url);}}
            var url=getClass().getResource("/graphics/Ladder/head.png");if(url!=null){head=javax.imageio.ImageIO.read(url);}
        }catch(java.io.IOException|RuntimeException error){System.err.println("扶梯素材不可用，改用绘制角色："+error.getMessage());}
    }
    int stateCount(){return states.size();}
    boolean zombie(Graphics2D g,Zombie actor,double baseline,double time,boolean idle){
        if(!(actor instanceof LadderZombie zombie)){return false;}
        String action=idle?(zombie.hasLadder()?"idle":"walk"):zombie.getPoseAction();
        if(paint(g,"ladder-"+action+"-"+zombie.getLadderStage()+(zombie.isArmLost()?"-lost":""),zombie.getX(),baseline,idle?time/2.3:zombie.getPosePhase(),zombie.isChilled())){return true;}
        fallback(g,zombie.getX(),baseline,zombie.hasLadder(),zombie.isArmLost());return true;
    }
    private static void fallback(Graphics2D g,double x,double y,boolean shield,boolean lost){
        g.setColor(new Color(94,117,79));g.fillOval((int)x-17,(int)y-114,33,39);g.setColor(new Color(135,58,43));g.fillRoundRect((int)x-15,(int)y-77,36,51,7,7);
        g.setColor(new Color(52,61,75));g.fillRect((int)x-12,(int)y-29,11,29);g.fillRect((int)x+10,(int)y-29,11,29);
        g.setColor(new Color(91,118,79));g.fillRoundRect((int)x-27,(int)y-72,12,lost?12:36,6,6);if(shield){ladder(g,(int)x-40,(int)y-99,45,98);}
    }
    static void ladder(Graphics2D g,int x,int y,int w,int h){
        g.setColor(new Color(164,177,177));g.setStroke(new BasicStroke(5));g.drawLine(x,y,x+w/2,y+h);g.drawLine(x+w/2,y,x+w,y+h);
        g.setStroke(new BasicStroke(3));for(int i=1;i<7;i++){g.drawLine(x+w*i/14,y+h*i/7,x+w/2+w*i/14,y+h*i/7);}
    }
    boolean effect(Graphics2D g,VisualEffect effect,double x,double baseline,boolean death){
        if(!"ladder".equals(effect.getMonsterKind()) || effect.getKind()==VisualEffect.Kind.CHARRED){return false;}
        String action=death?"death":effect.getMonsterAction();int stage=death?3:effect.getMonsterDamage();
        boolean shown=paint(g,"ladder-"+action+"-"+stage+(effect.wasArmLost()?"-lost":""),x,baseline,death?Math.min(.999999,effect.getProgress()):effect.getPosePhase(),false);
        if(shown && death && head!=null && effect.getAge()>.12 && effect.getKind()==VisualEffect.Kind.ZOMBIE_DEATH){
            double age=effect.getAge()-.12;var point=effect.getMonsterHead();Graphics2D part=(Graphics2D)g.create();part.translate(x+point.x(),Math.min(baseline-18,baseline+point.y()+14-35*age+120*age*age));part.rotate(age*1.5);part.scale(32.0/head.getWidth(),37.0/head.getHeight());SpriteBlitter.draw(part,head,-head.getWidth()/2,-head.getHeight()/2,false);part.dispose();
        }return shown;
    }
    boolean arm(Graphics2D graphics,VisualEffect effect,double baseline){
        if(!"ladder".equals(effect.getMonsterKind())){return false;}
        double age=effect.getAge();Graphics2D g=(Graphics2D)graphics.create();g.translate(-12*age,Math.min(48,-24*age+120*age*age));g.rotate(age*1.4,effect.getX()-15,baseline-60);
        boolean shown=paint(g,"ladder-"+effect.getMonsterAction()+"-"+effect.getMonsterDamage()+"-arm",effect.getX(),baseline,effect.getPosePhase(),false);g.dispose();return shown;
    }
    void drop(Graphics2D graphics,VisualEffect effect,double baseline){
        double age=effect.getAge();int stage=Math.min(2,effect.getMonsterDamage());Graphics2D g=(Graphics2D)graphics.create();g.translate(effect.getX()-30+age*23,Math.min(baseline-36,baseline-68-28*age+125*age*age));g.rotate(age*1.4);BufferedImage image=held[stage];
        if(image!=null){g.scale(.75,.75);SpriteBlitter.draw(g,image,-image.getWidth()/2,-image.getHeight()/2,false);}else{ladder(g,-20,-40,40,80);}g.dispose();
    }
    private boolean paint(Graphics2D graphics,String name,double x,double baseline,double phase,boolean cold){
        Sheet sheet=states.get(name);if(sheet==null){return false;}Graphics2D g=(Graphics2D)graphics.create();g.translate(x-sheet.x,baseline-sheet.y);sheet.sprite.drawPhase(g,phase,cold);g.dispose();return true;
    }
}
