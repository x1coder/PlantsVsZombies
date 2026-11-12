package pvz.ui;

import java.awt.*;
import java.util.*;
import pvz.model.*;

/** 新角色复用原骨骼图集；预载裁边帧，战斗中只查表，不解码图片。 */
final class SurvivalThirtyArt {
    private record Sheet(Sprite sprite,int x,int y){ }
    private final Map<String,Sheet> states=new HashMap<>();
    private final Map<String,java.awt.image.BufferedImage> heads=new HashMap<>();
    SurvivalThirtyArt(){
        if(Boolean.getBoolean("pvz.assets.disabled")){return;}
        try(var in=getClass().getResourceAsStream("/graphics/Survival30/survival30.properties")){
            if(in==null){return;}Properties data=new Properties();data.load(in);
            for(String key:data.stringPropertyNames()){
                if(!key.endsWith(".frames")){continue;}String name=key.substring(0,key.length()-7);
                var resource=getClass().getResource("/graphics/Survival30/"+name+".png");if(resource==null){continue;}
                states.put(name,new Sheet(Sprite.loadAtlas(resource,Integer.parseInt(data.getProperty(key)),8,Integer.parseInt(data.getProperty(name+".width")),Integer.parseInt(data.getProperty(name+".height"))),Integer.parseInt(data.getProperty(name+".anchorX")),Integer.parseInt(data.getProperty(name+".anchorY"))));
            }
            for(String type:new String[]{"balloon","digger"}){var url=getClass().getResource("/graphics/Survival30/"+type+"-head.png");if(url!=null){heads.put(type,javax.imageio.ImageIO.read(url));}}
        }catch(java.io.IOException|RuntimeException error){System.err.println("新增生存素材不可用："+error.getMessage());}
    }
    int stateCount(){return states.size();}
    boolean cattail(Graphics2D g,int x,int y,double time,double action){
        if(paint(g,"cattail-"+(action>=0?"shooting":"idle"),x,y+35,action>=0?Math.min(.999999,action/.5):time/2.1,false,false)){return true;}
        g.setColor(new Color(73,133,35));g.fillOval(x-30,y+17,60,18);g.setColor(new Color(222,207,218));g.fillOval(x-24,y-15,44,38);
        g.fillPolygon(new int[]{x-24,x-20,x-8},new int[]{y-5,y-25,y-11},3);g.setColor(new Color(64,39,45));g.fillOval(x-14,y,4,6);g.fillOval(x+3,y,4,6);
        g.setStroke(new BasicStroke(4));g.drawArc(x-39,y-30,30,47,10,150);return true;
    }
    static String type(Zombie z){return z instanceof BalloonZombie?"balloon":z instanceof DiggerZombie?"digger":null;}
    static String action(Zombie z){
        if(z instanceof BalloonZombie balloon){return balloon.getPoseAction();}
        if(z instanceof DiggerZombie digger){return digger.getPoseAction();}
        return "walk";
    }
    static double phase(Zombie z,double time){
        if(z instanceof BalloonZombie balloon){return balloon.getPosePhase();}
        if(z instanceof DiggerZombie digger){return digger.getPosePhase();}
        return z.getAnimationPhase();
    }
    boolean zombie(Graphics2D g,Zombie z,double baseline,double time,boolean idle){
        String type=type(z);if(type==null){return false;}
        String action=idle?"idle":action(z);double altitude=!idle && z instanceof BalloonZombie balloon?balloon.getAltitude():0;
        boolean right=!idle && z.isFacingRight();int helmet=z instanceof DiggerZombie miner?miner.getHelmetStage():0;
        String name=type+"-"+action+(type.equals("digger")?"-"+helmet:"")+(z.isArmLost()?"-lost":"");
        if(paint(g,name,z.getX(),baseline-altitude,idle?time/2.2:phase(z,time),z.isChilled(),right)){return true;}
        // 无素材时仍清楚区分飞行、挖地和反向行走。
        Graphics2D fallback=(Graphics2D)g.create();fallback.translate(z.getX(),baseline-altitude);if(right){fallback.scale(-1,1);}
        fallback.setColor(new Color(93,122,82));fallback.fillOval(-18,-112,34,40);fallback.setColor(new Color(96,62,49));fallback.fillRect(-12,-76,27,47);
        fallback.setColor(new Color(57,66,78));fallback.fillRect(-12,-31,10,31);fallback.fillRect(7,-31,10,31);
        if(z instanceof BalloonZombie balloon && (idle || balloon.hasBalloon())){fallback.setColor(new Color(197,40,53));fallback.fillOval(-15,-175,37,48);fallback.setColor(Color.DARK_GRAY);fallback.drawLine(3,-128,10,-54);}
        if(z instanceof DiggerZombie miner){fallback.setColor(new Color(244,214,58));fallback.fillArc(-21,-119,43,25,0,180);if(!idle && miner.isUnderground()){fallback.setColor(new Color(105,77,44));fallback.fillOval(-38,-32,77,30);}}
        fallback.dispose();return true;
    }
    boolean effect(Graphics2D g,VisualEffect effect,double x,double baseline,boolean death){
        String type=effect.getMonsterKind();if(!"balloon".equals(type) && !"digger".equals(type)){return false;}
        if(effect.getKind()==VisualEffect.Kind.CHARRED){return type.equals("digger") && paint(g,"digger-charred",x,baseline,Math.min(.999999,effect.getProgress()),false,effect.wasFacingRight());}
        String name=type+"-"+(death?"death":effect.getMonsterAction())+(type.equals("digger")?"-"+effect.getMonsterDamage():"")+(effect.wasArmLost()?"-lost":"");
        boolean shown=paint(g,name,x,baseline-effect.getMonsterAltitude(),death?Math.min(.999999,effect.getProgress()):effect.getPosePhase(),false,effect.wasFacingRight());
        if(shown && death && effect.getAge()>.12 && effect.getKind()==VisualEffect.Kind.ZOMBIE_DEATH){
            var head=heads.get(type);if(head!=null){
                double age=effect.getAge()-.12;var crown=effect.getMonsterHead();double hx=x+crown.x(),hy=Math.min(baseline-19,baseline+crown.y()+14-38*age+120*age*age);
                Graphics2D part=(Graphics2D)g.create();part.translate(hx,hy);part.rotate((effect.wasFacingRight()?-1:1)*age*1.7);if(effect.wasFacingRight()){part.scale(-1,1);}part.scale(31.0/head.getWidth(),36.0/head.getHeight());SpriteBlitter.draw(part,head,-head.getWidth()/2,-head.getHeight()/2,false);part.dispose();
            }
        }return shown;
    }
    boolean arm(Graphics2D graphics,VisualEffect effect,double baseline){
        String type=effect.getMonsterKind();if(!"balloon".equals(type) && !"digger".equals(type)){return false;}
        Graphics2D g=(Graphics2D)graphics.create();double age=effect.getAge();
        g.translate(effect.getX(),baseline-effect.getMonsterAltitude());if(effect.wasFacingRight()){g.scale(-1,1);}
        g.translate(-12*age,Math.min(48,-24*age+120*age*age));g.rotate(age*1.4,-15,-60);
        boolean result=paint(g,type+"-"+effect.getMonsterAction()+(type.equals("digger")?"-"+effect.getMonsterDamage():"")+"-arm",0,0,effect.getPosePhase(),false,false);g.dispose();return result;
    }
    private boolean paint(Graphics2D graphics,String name,double x,double baseline,double phase,boolean chilled,boolean right){
        Sheet sheet=states.get(name);if(sheet==null){return false;}Graphics2D g=(Graphics2D)graphics.create();g.translate(x,baseline);if(right){g.scale(-1,1);}g.translate(-sheet.x,-sheet.y);sheet.sprite.drawPhase(g,phase,chilled);g.dispose();return true;
    }
}
