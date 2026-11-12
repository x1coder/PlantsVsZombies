package pvz.ui;
import java.awt.*;
import java.util.*;
import pvz.model.*;
/** 金盏花与舞王/伴舞使用原生骨骼图集，绘图不修改战斗状态。 */
final class GardenArt {
    private record Sheet(Sprite sprite,int x,int y){ }
    private final Map<String,Sheet> states=new HashMap<>();
    private Sprite mound;
    private final Map<String,Sprite> heads=new HashMap<>();
    GardenArt(){
        if(Boolean.getBoolean("pvz.assets.disabled")){return;}
        try(var in=getClass().getResourceAsStream("/graphics/Garden/garden.properties")){
            if(in==null){return;}Properties data=new Properties();data.load(in);for(String key:data.stringPropertyNames()){
                if(!key.endsWith(".frames")){continue;}String name=key.substring(0,key.length()-7);states.put(name,new Sheet(Sprite.loadAtlas(getClass().getResource("/graphics/Garden/"+name+".png"),Integer.parseInt(data.getProperty(key)),8,Integer.parseInt(data.getProperty(name+".width")),Integer.parseInt(data.getProperty(name+".height"))),Integer.parseInt(data.getProperty(name+".anchorX")),Integer.parseInt(data.getProperty(name+".anchorY"))));
            }mound=Sprite.load(getClass().getResource("/graphics/Garden/Mound.gif"));
            for(String type:new String[]{"dancer","backup"}){var url=getClass().getResource("/graphics/Garden/"+type+"-head.gif");if(url!=null){Sprite head=Sprite.load(url);head.preparePieces();heads.put(type,head);}}
        }catch(java.io.IOException error){System.err.println("花园角色素材不可用："+error.getMessage());}
    }
    boolean marigold(Graphics2D g,Marigold plant,int x,int y){return paint(g,"marigold-idle",x,y+35,plant.getAnimationTime()/2.5,false);}
    static String action(Zombie z){
        if(z.isEating()){return "eat";}if(z instanceof DancingZombie d){return switch(d.getDanceState()){case ENTERING->"moonwalk";case POINTING,HOLDING->"point";case DANCING->d.isRaisingArms()?"armraise":"walk";};}return z instanceof BackupDancerZombie b && b.isRaisingArms()?"armraise":"walk";
    }
    static double phase(Zombie z){
        if(z.isEating()){return z.getAnimationPhase();}if(z instanceof DancingZombie d){return d.getDanceState()==DancingZombie.State.ENTERING?d.getActionAge()/(27.0/24):d.getPoseProgress();}
        if(z instanceof BackupDancerZombie b && b.isRaisingArms()){return ((b.getDanceClock()%DancingZombie.CYCLE_SECONDS-2.4)/.6)%1;}return z.getAnimationPhase();
    }
    boolean zombie(Graphics2D graphics,Zombie z,double baseline,double time,boolean idle){
        if(!(z instanceof DancingZombie) && !(z instanceof BackupDancerZombie)){return false;}
        String type=z instanceof DancingZombie?"dancer":"backup",action=idle?"armraise":action(z);Graphics2D g=(Graphics2D)graphics.create();
        if(!idle && z instanceof BackupDancerZombie b && b.isRising()){
            if(mound!=null){g.drawImage(mound.canvasAt(b.getRiseProgress()*1.5,true),(int)z.getX()-46,(int)baseline-22,92,31,null);}else{g.setColor(new Color(113,81,48));g.fillOval((int)z.getX()-35,(int)baseline-8,70,17);}
            g.clipRect((int)z.getX()-100,(int)baseline-160,200,160);baseline+=72*(1-b.getRiseProgress());
        }
        boolean shown=paint(g,type+"-"+action+(z.isArmLost()?"-lost":""),z.getX(),baseline,idle?time/2.2:phase(z),z.isChilled());g.dispose();return shown;
    }
    boolean effect(Graphics2D g,VisualEffect e,double x,double baseline,boolean dying){
        String type=e.getMonsterKind();if(!"dancer".equals(type) && !"backup".equals(type) || e.getKind()==VisualEffect.Kind.CHARRED){return false;}
        boolean shown=paint(g,type+"-"+(dying?"death":e.getMonsterAction())+(e.wasArmLost()?"-lost":""),x,baseline,dying?Math.min(.999999,e.getProgress()):e.getPosePhase(),false);
        if(dying && shown){Sprite head=heads.get(type);if(head!=null){Sprite.Piece first=head.pieceOnce(0);double scale=(type.equals("dancer")?33:30)/(double)first.image().getHeight();ActorGeometry.Offset crown=e.getMonsterHead();Graphics2D piece=(Graphics2D)g.create();piece.translate(x+crown.x()+6-first.centerX()*scale,baseline+crown.y()+16-first.centerY()*scale);piece.scale(scale,scale);head.drawAt(piece,Math.max(0,e.getAge()-.15),true);piece.dispose();}}return shown;
    }
    boolean arm(Graphics2D graphics,VisualEffect e,double baseline){
        String type=e.getMonsterKind();if(!"dancer".equals(type) && !"backup".equals(type)){return false;}double age=e.getAge();Graphics2D g=(Graphics2D)graphics.create();double y=Math.min(baseline-12,baseline-62-24*age+120*age*age);g.translate(-12*age,y-(baseline-62));g.rotate(age*1.4,e.getX()-18,baseline-62);boolean shown=paint(g,type+"-"+e.getMonsterAction()+"-arm",e.getX(),baseline,e.getPosePhase(),false);g.dispose();return shown;
    }
    private boolean paint(Graphics2D graphics,String name,double x,double baseline,double phase,boolean chilled){Sheet sheet=states.get(name);if(sheet==null){return false;}Graphics2D g=(Graphics2D)graphics.create();g.translate(x-sheet.x,baseline-sheet.y);sheet.sprite.drawPhase(g,phase,chilled);g.dispose();return true;}
}
