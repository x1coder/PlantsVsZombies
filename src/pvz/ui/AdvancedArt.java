package pvz.ui;
import java.awt.*;
import java.util.*;
import pvz.model.*;

/** 第七关使用完整原版骨骼帧；衣服、头盔、报纸、左臂与身体保持在同一画布。 */
final class AdvancedArt {
    private final Map<String,Sprite> states=new HashMap<>();
    private final Map<String,Sprite> blackStates=new HashMap<>();
    private final Map<String,Sprite> redStates=new HashMap<>();
    private final Map<String,java.awt.image.BufferedImage> arms=new HashMap<>();
    AdvancedArt(){
        if(Boolean.getBoolean("pvz.assets.disabled")){return;}
        try(var input=getClass().getResourceAsStream("/graphics/Actors7/seventh.properties")){
            if(input==null){return;}Properties data=new Properties();data.load(input);
            for(String key:data.stringPropertyNames()){
                if(!key.endsWith(".frames")){continue;}String name=key.substring(0,key.length()-7);
                var url=getClass().getResource("/graphics/Actors7/"+name+".png");if(url==null){throw new java.io.IOException("缺少"+name);}
                states.put(name,Sprite.loadAtlas(url,Integer.parseInt(data.getProperty(key)),8,Integer.parseInt(data.getProperty(name+".width")),Integer.parseInt(data.getProperty(name+".height"))));
            }
            for(String name:new String[]{"football-arm","football-hand","paper-arm","football-head","paper-head"}){
                var url=getClass().getResource("/graphics/Actors7/"+name+".png");if(url!=null){arms.put(name,javax.imageio.ImageIO.read(url));}
            }
        }catch(java.io.IOException error){System.err.println("第七关动作加载失败："+error.getMessage());}
        try(var input=getClass().getResourceAsStream("/graphics/Actors10/blackfootball.properties")){
            if(input!=null){Properties data=new Properties();data.load(input);
                for(String key:data.stringPropertyNames()){if(!key.endsWith(".frames")){continue;}String name=key.substring(0,key.length()-7);
                    blackStates.put(name,Sprite.loadAtlas(getClass().getResource("/graphics/Actors10/"+name+".png"),Integer.parseInt(data.getProperty(key)),8,Integer.parseInt(data.getProperty(name+".width")),Integer.parseInt(data.getProperty(name+".height"))));
                }
                for(String name:new String[]{"blackfootball-arm","blackfootball-hand","blackfootball-head"}){arms.put(name,javax.imageio.ImageIO.read(getClass().getResource("/graphics/Actors10/"+name+".png")));}
            }
        }catch(java.io.IOException error){System.err.println("黑橄榄球图集不可用："+error.getMessage());}
        try(var input=getClass().getResourceAsStream("/graphics/Purple/purple.properties")){
            if(input!=null){Properties data=new Properties();data.load(input);
                for(String key:data.stringPropertyNames()){if(!key.startsWith("redpaper") || !key.endsWith(".frames")){continue;}String name=key.substring(0,key.length()-7);redStates.put(name,Sprite.loadAtlas(getClass().getResource("/graphics/Purple/"+name+".png"),Integer.parseInt(data.getProperty(key)),8,Integer.parseInt(data.getProperty(name+".width")),Integer.parseInt(data.getProperty(name+".height"))));}
                arms.put("redpaper-head",javax.imageio.ImageIO.read(getClass().getResource("/graphics/Purple/redpaper-head.png")));
            }
        }catch(java.io.IOException error){System.err.println("红眼读报图集不可用："+error.getMessage());}
    }
    int stateCount(){return states.size();}
    int blackStateCount(){return blackStates.size();}
    java.awt.image.BufferedImage head(VisualEffect effect){return arms.get((effect.isBlackFootball()?"blackfootball":effect.isRedPaper()?"redpaper":effect.getAdvancedKind())+"-head");}
    boolean drawArm(Graphics2D graphics,VisualEffect effect,double baseline){
        String kind=effect.isBlackFootball()?"blackfootball":effect.getAdvancedKind();var arm=arms.get(kind+"-arm");if(arm==null){return false;}
        double t=effect.getAge(),x=effect.getX()-14-22*t,y=Math.min(baseline-7,baseline-64-35*t+180*t*t);
        Graphics2D g=(Graphics2D)graphics.create();g.translate(x,y);g.rotate(-.7+t*1.5);g.scale(.78,.78);g.drawImage(arm,-8,-15,null);
        var hand=arms.get(kind+"-hand");if(hand!=null){g.drawImage(hand,-7,1,null);}g.dispose();return true;
    }
    boolean drawZombie(Graphics2D g,Zombie zombie,double baseline,double time,boolean idle){
        String type=kind(zombie);if(type==null){return false;}
        String name=type+(idle?"-idle":state(zombie)+(zombie.isEating()?"-eat":"-walk"));
        double phase=idle?time/2.2:zombie.getAnimationPhase();
        if(!idle && zombie instanceof NewspaperZombie paper && paper.isRaging()){name=type+"-gasp"+(paper.isArmLost()?"-lost":"");phase=Math.min(.999999,paper.getRageProgress());}
        return paint(g,name,zombie.getX(),baseline,phase,zombie.isChilled());
    }
    private String kind(Zombie zombie){return zombie instanceof BlackFootballZombie?"blackfootball":zombie instanceof FootballZombie?"football":zombie instanceof RedEyeNewspaperZombie?"redpaper":zombie instanceof NewspaperZombie?"paper":null;}
    private int state(Zombie zombie){
        int armor=zombie instanceof FootballZombie football?football.getHelmetStage():((NewspaperZombie)zombie).getPaperStage();
        return armor<3?armor:zombie.getHealth()<=zombie.getMaxHealth()/3?5:zombie.isArmLost()?4:3;
    }
    boolean drawEffect(Graphics2D g,VisualEffect effect,double x,double baseline,boolean death){
        String type=effect.isBlackFootball()?"blackfootball":effect.isRedPaper()?"redpaper":effect.getAdvancedKind();if(type==null){return false;}
        String name=death?type+"-death"+(effect.wasArmLost()?"-lost":""):type+effect.getAdvancedState()+(effect.wasEating()?"-eat":"-walk");
        boolean drawn=paint(g,name,x,baseline,death?Math.min(.999999,Math.max(0,(effect.getAge()-.14)/1.6)):effect.getPosePhase(),false);
        // 原版死亡轨道隐藏头部，由独立掉头粒子接手；不能直接把头一帧删除。
        var head=head(effect);
        if(drawn && death && head!=null){
            // 起点按原版头部轨道的中心与缩放计算，避免从脖子突然跳到空中。
            boolean football=type.endsWith("football");
            double t=Math.max(0,effect.getAge()-.14),px=x-(football?1:15)-25*Math.min(t,1),py=Math.min(baseline-8,baseline-(football?85:83)-65*t+210*t*t);
            Graphics2D part=(Graphics2D)g.create();part.translate(px,py);part.rotate(-.145+Math.min(t,1.2)*1.4);double scale=football?.799:.735;
            part.scale(scale,scale);part.drawImage(head,-head.getWidth()/2,-head.getHeight()/2,null);part.dispose();
        }
        return drawn;
    }
    private boolean paint(Graphics2D graphics,String name,double x,double baseline,double phase,boolean chilled){
        Sprite sprite=name.startsWith("redpaper")?redStates.get(name):name.startsWith("blackfootball")?blackStates.get(name):states.get(name);if(sprite==null){return false;}
        double scale=name.startsWith("football") || name.startsWith("blackfootball")?1.0:.92;
        Graphics2D g=(Graphics2D)graphics.create();g.translate(x-110*scale,baseline-155*scale);g.scale(scale,scale);
        sprite.drawPhase(g,phase,chilled);g.dispose();return true;
    }
    boolean drawChomper(Graphics2D graphics,Chomper plant,int x,int y){
        String action=switch(plant.getState()){case READY->"idle";case BITING->"bite";case DIGESTING->"chew";case SWALLOWING->"swallow";};
        Sprite sprite=states.get("chomper-"+action);if(sprite==null){return false;}
        double phase=switch(plant.getState()){case READY->plant.getAnimationTime()/2;case BITING->Math.min(.99999,plant.getActionAge()/Chomper.BITE_SECONDS);case DIGESTING->plant.getActionAge()/(16.0/15);case SWALLOWING->Math.min(.99999,plant.getActionAge()/Chomper.SWALLOW_SECONDS);};
        Graphics2D g=(Graphics2D)graphics.create();g.translate(x-55*.86,y+35-115*.86);g.scale(.86,.86);sprite.drawPhase(g,phase,false);g.dispose();return true;
    }
}
