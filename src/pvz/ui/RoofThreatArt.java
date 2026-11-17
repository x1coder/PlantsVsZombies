package pvz.ui;
import java.awt.*;
import java.awt.image.BufferedImage;
import java.util.*;
import pvz.model.*;
/** 原生骨骼预烘焙动作。绳索、落点和篮球分别画，角色不借用普通僵尸图片。 */
final class RoofThreatArt {
    static final int LAWN_HANG_LIFT=20;
    private record Sheet(Sprite sprite,int x,int y){}
    private final Map<String,Sheet> states=new HashMap<>();
    private BufferedImage cord,target,ball;
    private final CatapultExplosionArt explosion=new CatapultExplosionArt();
    RoofThreatArt(){
        if(Boolean.getBoolean("pvz.assets.disabled")){return;}
        try(var in=getClass().getResourceAsStream("/graphics/RoofThreats/roof-threats.properties")){
            if(in==null){return;}Properties data=new Properties();data.load(in);
            for(String key:data.stringPropertyNames()){
                if(!key.endsWith(".frames")){continue;}String name=key.substring(0,key.length()-7);var url=getClass().getResource("/graphics/RoofThreats/"+name+".png");if(url==null){continue;}
                states.put(name,new Sheet(Sprite.loadAtlas(url,Integer.parseInt(data.getProperty(key)),8,Integer.parseInt(data.getProperty(name+".width")),Integer.parseInt(data.getProperty(name+".height"))),Integer.parseInt(data.getProperty(name+".anchorX")),Integer.parseInt(data.getProperty(name+".anchorY"))));
            }
            cord=load("cord.png");target=load("target.png");ball=load("basketball.png");
        }catch(java.io.IOException|RuntimeException error){System.err.println("空中攻防素材不可用："+error.getMessage());}
    }
    private BufferedImage load(String name)throws java.io.IOException{return javax.imageio.ImageIO.read(getClass().getResource("/graphics/RoofThreats/"+name));}
    int stateCount(){return states.size();}
    void plant(Graphics2D g,Plant plant,int x,int y){
        if(plant instanceof UmbrellaLeaf){g.setColor(new Color(29,67,23,40));g.fillOval(x-21,y+30,42,8);}
        if(plant instanceof Squash squash){String action=squash.getPoseAction();if(paint(g,"squash-"+action,x,y+35,squash.getPosePhase(),false)){return;}}
        else if(plant instanceof UmbrellaLeaf leaf && paint(g,"umbrella-"+(leaf.getBlockAge()<0?"idle":"block"),x,y+35,leaf.getBlockAge()<0?plant.getAnimationTime()/2:Math.min(.999999,leaf.getBlockAge()/UmbrellaLeaf.BLOCK_SECONDS),false)){return;}
        preview(g,plant.getType(),x,y,plant.getAnimationTime());
    }
    void preview(Graphics2D g,PlantType type,int x,int y,double time){
        if(paint(g,(type==PlantType.SQUASH?"squash":"umbrella")+"-idle",x,y+35,time/2,false)){return;}
        if(type==PlantType.SQUASH){g.setColor(new Color(113,159,52));g.fillRoundRect(x-24,y-26,48,60,22,22);g.setColor(new Color(41,57,28));g.setStroke(new BasicStroke(3));g.drawLine(x-13,y-9,x-3,y-6);g.drawLine(x+3,y-6,x+14,y-10);g.drawArc(x-11,y+1,24,14,5,170);}
        else{g.setColor(new Color(65,137,38));g.fillRect(x-3,y-5,6,40);g.fillOval(x-32,y-23,64,34);g.setColor(new Color(224,170,225));g.fillOval(x-7,y-31,14,14);}
    }
    boolean zombie(Graphics2D g,Zombie zombie,double baseline,double time,boolean idle){
        if(zombie instanceof CatapultZombie car){
            if(paint(g,"catapult-"+(idle?"idle":car.getPoseAction())+"-"+car.getDamageStage(),car.getX(),baseline,idle?time/2:car.getPosePhase(),car.isChilled())){return true;}
            g.setColor(new Color(111,113,114));g.fillRect((int)car.getX()-58,(int)baseline-64,116,49);g.setColor(new Color(39,35,33));g.fillOval((int)car.getX()-58,(int)baseline-23,27,27);g.fillOval((int)car.getX()+27,(int)baseline-23,27,27);g.setStroke(new BasicStroke(8));g.drawLine((int)car.getX()+15,(int)baseline-50,(int)car.getX()-20,(int)baseline-110);return true;
        }
        if(!(zombie instanceof BungeeZombie bungee)){return false;}
        if(!idle && bungee.getBungeeState()==BungeeZombie.State.WARNING){return true;}
        double altitude=idle?18:bungee.getAltitude(),foot=baseline-altitude,x=bungee.getX();
        Graphics2D rope=(Graphics2D)g.create();rope.setColor(new Color(100,84,64));rope.setStroke(new BasicStroke(2));rope.drawLine((int)x+4,-650,(int)x+4,(int)foot-53);rope.setColor(new Color(212,206,175));rope.setStroke(new BasicStroke(1));rope.drawLine((int)x+5,-650,(int)x+5,(int)foot-53);rope.dispose();
        String action="bungee-"+(idle?"idle":bungee.getPoseAction());
        double phase=idle?time/1.4:bungee.getPosePhase();
        if(!idle && bungee.getHeldPlant()!=null && paint(g,action+"-body",x,foot,phase,bungee.isChilled())){return true;}
        if(!paint(g,action,x,foot,phase,bungee.isChilled())){
            g.setColor(new Color(113,143,102));g.fillOval((int)x-20,(int)foot-47,38,36);g.setColor(new Color(106,57,47));g.fillRect((int)x-24,(int)foot-78,45,35);g.setColor(new Color(64,69,94));g.fillRect((int)x-16,(int)foot-98,12,25);g.fillRect((int)x+7,(int)foot-98,12,25);
        }return true;
    }
    void bungeeHands(Graphics2D g,BungeeZombie bungee,int baseline){
        paint(g,"bungee-"+bungee.getPoseAction()+"-hands",bungee.getX(),baseline-bungee.getAltitude(),
                bungee.getPosePhase(),bungee.isChilled());
    }
    void target(Graphics2D g,BungeeZombie bungee,double centerX,int centerY){
        if(bungee.getTargetCol()<0 || !bungee.isAlive() || bungee.getBungeeState()==BungeeZombie.State.RISING){return;}
        int x=(int)Math.round(centerX),y=centerY;
        if(bungee.getBungeeState()==BungeeZombie.State.WARNING){
            double t=Math.min(1,bungee.getActionAge()/.34);
            x+=(int)Math.round(30*(1-t));
            y-=(int)Math.round((centerY+25)*(1-t));
        }
        // 以原图红圈中心为对位点，箭从上方扎在同一个目标格。
        if(target!=null){int w=62,h=(int)Math.round(w*target.getHeight()/(double)target.getWidth());g.drawImage(target,x-w/2,y-(int)(h*.72),w,h,null);}
        else{g.setColor(new Color(215,35,35));g.setStroke(new BasicStroke(3));g.drawOval(x-20,y-13,40,26);g.drawLine(x-24,y,x+24,y);g.drawLine(x+13,y-28,x,y);}
    }
    void basketball(Graphics2D graphics,double x,double y,double rotation){
        Graphics2D g=(Graphics2D)graphics.create();g.translate(x,y);g.rotate(rotation);
        if(ball!=null){g.drawImage(ball,-15,-15,30,30,null);}else{g.setColor(new Color(221,123,33));g.fillOval(-14,-14,28,28);g.setColor(new Color(72,42,23));g.drawOval(-14,-14,28,28);g.drawLine(-14,0,14,0);g.drawArc(-7,-14,14,28,-90,180);}g.dispose();
    }
    boolean effect(Graphics2D graphics,VisualEffect effect,double x,double baseline,boolean death){
        String kind=effect.getMonsterKind();if(!"catapult".equals(kind) && !"bungee".equals(kind)){return false;}
        if(!death){return paint(graphics,kind+"-"+effect.getMonsterAction()+(kind.equals("catapult")?"-"+effect.getMonsterDamage():""),x,baseline-effect.getMonsterAltitude(),effect.getPosePhase(),false);}
        if(kind.equals("catapult")){
            if(effect.getKind()==VisualEffect.Kind.CHARRED){return paint(graphics,"catapult-death",x,baseline,Math.min(.999999,effect.getProgress()),false);}
            explosion.draw(graphics,effect,x,baseline);return true;
        }
        if(effect.getKind()==VisualEffect.Kind.CHARRED){return paint(graphics,"bungee-"+effect.getMonsterAction()+"-charred",x,baseline-effect.getMonsterAltitude(),effect.getPosePhase(),false);}
        // 一代蹦极没有普通倒地动画，消灭时不旋转抛下一个完整身体。
        return true;
    }
    void squashDust(Graphics2D g,VisualEffect effect,int y){
        double t=Math.min(1,effect.getAge()/.5);if(t>=1){return;}
        Graphics2D dust=(Graphics2D)g.create();dust.setComposite(AlphaComposite.SrcOver.derive((float)(1-t)));
        for(int i=0;i<10;i++){int x=(int)(effect.getX()+(i-4.5)*(3+t*11)),py=y+30-(int)(Math.sin(i*1.8)*8+t*12),size=8+(int)(t*11);dust.setColor(i%2==0?new Color(174,157,110):new Color(199,183,137));dust.fillOval(x-size/2,py-size/3,size,size*2/3);}dust.dispose();
    }
    private boolean paint(Graphics2D graphics,String name,double x,double baseline,double phase,boolean chilled){
        Sheet sheet=states.get(name);if(sheet==null){return false;}Graphics2D g=(Graphics2D)graphics.create();g.translate(x-sheet.x(),baseline-sheet.y());sheet.sprite().drawPhase(g,phase,chilled);g.dispose();return true;
    }
}
