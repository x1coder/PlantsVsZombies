package pvz.ui;

import java.awt.*;
import java.awt.image.BufferedImage;
import java.util.HashMap;
import java.util.Map;
import java.util.Properties;
import pvz.model.*;

/** 原生小喷菇与雪橇分层。四个乘员是模型对象，整辆车由领队画一次，避免重复叠图。 */
final class NightTwoArt {
    private record Sheet(Sprite sprite,int x,int y){ }
    private final Map<String,Sheet> states=new HashMap<>();
    private final BufferedImage[] fronts=new BufferedImage[4];
    private BufferedImage inside;
    private BufferedImage deadHead;
    private final Map<String,BufferedImage> charred=new HashMap<>();
    NightTwoArt(){
        if(Boolean.getBoolean("pvz.assets.disabled")){return;}
        try(var in=getClass().getResourceAsStream("/graphics/Night2/night2.properties")){
            if(in==null){return;}Properties p=new Properties();p.load(in);
            for(String key:p.stringPropertyNames()){
                if(!key.endsWith(".frames")){continue;}String name=key.substring(0,key.length()-7);
                states.put(name,new Sheet(Sprite.loadAtlas(getClass().getResource("/graphics/Night2/"+name+".png"),Integer.parseInt(p.getProperty(key)),8,Integer.parseInt(p.getProperty(name+".width")),Integer.parseInt(p.getProperty(name+".height"))),Integer.parseInt(p.getProperty(name+".anchorX")),Integer.parseInt(p.getProperty(name+".anchorY"))));
            }
            for(int i=0;i<4;i++){fronts[i]=read("Zombie_bobsled"+(i+1)+".png");}inside=read("Zombie_bobsled_inside.png");deadHead=read("ZombieBobsledHead.png");
            for(String action:new String[]{"push","ride"}){
                BufferedImage image=new BufferedImage(420,240,BufferedImage.TYPE_INT_ARGB_PRE);Graphics2D g=image.createGraphics();team(g,70,215,action,action.equals("ride")?.999:0,0,false);
                g.setComposite(AlphaComposite.SrcIn);g.setColor(new Color(31,29,29));g.fillRect(0,0,420,240);g.dispose();charred.put(action,image);
            }
        }catch(java.io.IOException e){System.err.println("小喷菇与雪橇素材不可用："+e.getMessage());}
    }
    private BufferedImage read(String file)throws java.io.IOException{return javax.imageio.ImageIO.read(getClass().getResource("/graphics/Night2/"+file));}
    boolean puff(Graphics2D g,PuffShroom plant,int x,int y){return puffPose(g,x,y,plant.getAnimationTime(),plant.getActionAge(),plant.isAsleep());}
    boolean puffPose(Graphics2D g,int x,int y,double time,double action,boolean asleep){
        if(paint(g,"puff-"+(asleep?"sleep":action>=0?"shooting":"idle"),x,y+35,action>=0?Math.min(.99999,action/PuffShroom.ACTION_SECONDS):time/1.6,false)){return true;}
        g.setColor(new Color(167,203,154));g.fillOval(x-9,y+17,20,18);g.setColor(new Color(123,74,140));g.fillOval(x-21,y-7,42,28);
        g.setColor(new Color(178,112,191));g.fillOval(x-17,y-5,33,20);g.setColor(new Color(59,49,66));g.fillOval(x+11,y+18,9,9);
        if(asleep){g.drawLine(x-3,y+21,x+2,y+21);}else{g.fillOval(x-4,y+18,3,5);}return true;
    }
    boolean zombie(Graphics2D graphics,Zombie z,double baseline,double time,boolean idle){
        if(!(z instanceof BobsledZombie sled)){return false;}
        if(idle || sled.hasSled()){
            if(sled.getSeat()!=0){return true;}
            String action=idle?"ride":sled.getSledState()==BobsledZombie.State.PUSHING?"push":sled.getSledState()==BobsledZombie.State.BOARDING?"jump":"ride";
            double phase=idle?.999:action.equals("jump")?Math.min(.99999,sled.getSledAge()/BobsledZombie.BOARD_SECONDS):action.equals("ride")?.999:sled.getSledAge()/.8;
            team(graphics,z.getX(),baseline+(idle?Math.sin(time*2)*.4:0),action,phase,sled.getSledDamageStage(),false);return true;
        }
        if(sled.getSeat()==0 && sled.getSledState()==BobsledZombie.State.CRASHING){
            Graphics2D g=(Graphics2D)graphics.create();double t=sled.getSledAge();g.setComposite(AlphaComposite.getInstance(AlphaComposite.SRC_OVER,(float)Math.max(0,1-t/BobsledZombie.CRASH_SECONDS)));car(g,sled.getCrashX()-Math.min(40,t*32),baseline+t*8,3);g.dispose();
        }
        return paint(graphics,"bobsled-"+(z.isEating()?"eat":"walk")+(z.isArmLost()?"-lost":""),z.getX(),baseline,z.getAnimationPhase(),z.isChilled()) || fallbackPerson(graphics,z.getX(),baseline);
    }
    private void team(Graphics2D g,double x,double baseline,String action,double phase,int stage,boolean cold){
        if(inside!=null){g.drawImage(inside,(int)x-55,(int)baseline-51,252,72,null);}
        String pose=action.equals("ride")?"jump":action;
        for(int i=3;i>=0;i--){if(!paint(g,"bobsled-"+pose,x+i*46,baseline+(i%2==0?0:-7),phase,cold)){fallbackPerson(g,x+i*46,baseline);}}
        car(g,x,baseline,stage);
    }
    private void car(Graphics2D g,double x,double baseline,int stage){
        BufferedImage front=fronts[Math.min(3,stage)];
        if(front!=null){g.drawImage(front,(int)x-59,(int)baseline-53,252,73,null);}
        else{g.setColor(new Color(174,38,40));g.fillRoundRect((int)x-40,(int)baseline-30,227,35,30,20);g.setColor(new Color(225,226,220));g.setStroke(new BasicStroke(4));g.drawLine((int)x-47,(int)baseline+8,(int)x+177,(int)baseline+8);}
    }
    private boolean fallbackPerson(Graphics2D g,double x,double baseline){g.setColor(new Color(69,105,153));g.fillRoundRect((int)x-14,(int)baseline-66,30,48,12,12);g.setColor(new Color(152,172,128));g.fillOval((int)x-18,(int)baseline-102,37,41);g.setColor(new Color(222,223,216));g.fillArc((int)x-22,(int)baseline-108,45,35,0,180);g.setColor(new Color(46,52,66));g.fillRect((int)x-17,(int)baseline-86,35,7);g.fillRect((int)x-16,(int)baseline-24,11,24);g.fillRect((int)x+6,(int)baseline-24,11,24);return true;}
    boolean effect(Graphics2D graphics,VisualEffect e,double x,double baseline,boolean death){
        String kind=e.getMonsterKind();if(!"bobsled".equals(kind) && !"sled-team".equals(kind)){return false;}
        if("sled-team".equals(kind)){
            if(e.getKind()==VisualEffect.Kind.CHARRED){
                BufferedImage body=charred.get(e.getMonsterAction());if(body==null){return false;}Graphics2D g=(Graphics2D)graphics.create();double t=e.getProgress();g.setComposite(AlphaComposite.getInstance(AlphaComposite.SRC_OVER,(float)Math.min(1,(1-t)*2)));SpriteBlitter.draw(g,body,(int)x-70,(int)baseline-215,false);g.dispose();return true;
            }
            for(int i=0;i<4;i++){paint(graphics,"bobsled-death",x+i*46,baseline,Math.min(.99999,e.getProgress()),false);}car(graphics,x-e.getProgress()*35,baseline+e.getProgress()*13,3);return true;
        }
        if(e.getKind()==VisualEffect.Kind.CHARRED){return false;}
        boolean shown=paint(graphics,"bobsled-"+(death?"death":e.getMonsterAction())+(e.wasArmLost()?"-lost":""),x,baseline,death?Math.min(.99999,e.getProgress()):e.getPosePhase(),false);
        if(shown && death && deadHead!=null && e.getAge()>.2){
            double t=e.getAge()-.2;ActorGeometry.Offset crown=e.getMonsterHead();double hx=x+crown.x()+10+t*10,hy=Math.min(baseline-15,baseline+crown.y()+14-28*t+95*t*t);Graphics2D head=(Graphics2D)graphics.create();head.rotate(t*1.3,hx,hy);head.drawImage(deadHead,(int)hx-17,(int)hy-18,34,36,null);head.dispose();
        }return shown;
    }
    boolean arm(Graphics2D graphics,VisualEffect e,double baseline){
        if(!"bobsled".equals(e.getMonsterKind())){return false;}double t=e.getAge();Graphics2D g=(Graphics2D)graphics.create();g.translate(-12*t,Math.min(56,-22*t+100*t*t));g.rotate(t*1.2,e.getX()-20,baseline-65);boolean shown=paint(g,"bobsled-"+e.getMonsterAction()+"-arm",e.getX(),baseline,e.getPosePhase(),false);g.dispose();return shown;
    }
    private boolean paint(Graphics2D graphics,String name,double x,double baseline,double phase,boolean cold){
        Sheet s=states.get(name);if(s==null){return false;}Graphics2D g=(Graphics2D)graphics.create();g.translate(x-s.x,baseline-s.y);s.sprite.drawPhase(g,phase,cold);g.dispose();return true;
    }
}
