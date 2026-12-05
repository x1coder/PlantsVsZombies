package pvz.ui;
import java.awt.*;
import java.awt.geom.Area;
import java.util.*;
import pvz.model.*;
/** 巨人、小丑、小鬼保持完整原骨骼画布；状态和伤害仅决定选哪组图集。 */
final class HeavyZombieArt {
    private record Sheet(Sprite sprite,int x,int y){ }
    private record HeadPatch(Sprite sprite,Rectangle bounds,Shape bodyClip,Shape[] frameClips){
        HeadPatch(Sprite sprite,Rectangle bounds,Shape bodyClip){this(sprite,bounds,bodyClip,null);}
        Shape clip(double phase){return frameClips==null?bodyClip:frameClips[Math.min(frameClips.length-1,(int)((Math.max(0,phase)%1)*frameClips.length))];}
    }
    private final Map<String,Sheet> states=new HashMap<>();
    private final Map<String,Optional<Sheet>> emptyJack=new HashMap<>();
    private final Map<String,HeadPatch> redHeads=new HashMap<>();
    private final Map<String,HeadPatch> signClubs=new HashMap<>();
    HeavyZombieArt(){
        if(Boolean.getBoolean("pvz.assets.disabled")){return;}
        loadSignClubs("sign.properties",false);loadSignClubs("red-sign.properties",true);
        try(var in=getClass().getResourceAsStream("/graphics/Actors15/fifteen.properties")){
            if(in==null){return;}Properties data=new Properties();data.load(in);
            for(String key:data.stringPropertyNames()){
                if(!key.endsWith(".frames")){continue;}String name=key.substring(0,key.length()-7);
                Sprite sprite=Sprite.loadAtlas(getClass().getResource("/graphics/Actors15/"+name+".png"),Integer.parseInt(data.getProperty(key)),8,Integer.parseInt(data.getProperty(name+".width")),Integer.parseInt(data.getProperty(name+".height")));
                states.put(name,new Sheet(sprite,Integer.parseInt(data.getProperty(name+".anchorX")),Integer.parseInt(data.getProperty(name+".anchorY"))));
            }
        }catch(java.io.IOException error){System.err.println("十五天角色图集不可用："+error.getMessage());}
        try(var in=getClass().getResourceAsStream("/graphics/Actors15/redeye.properties")){
            if(in==null){return;}Properties data=new Properties();data.load(in);
            for(String key:data.stringPropertyNames()){
                if(!key.endsWith(".patch")){continue;}
                String redName=key.substring(0,key.length()-6);
                int[] p=Arrays.stream(data.getProperty(key).split(",")).mapToInt(Integer::parseInt).toArray();
                Rectangle bounds=new Rectangle(p[0],p[1],p[2],p[3]);
                Area bodyClip=new Area(new Rectangle(0,0,Integer.parseInt(data.getProperty(redName+".width")),Integer.parseInt(data.getProperty(redName+".height"))));
                bodyClip.subtract(new Area(bounds));
                var url=getClass().getResource("/graphics/Actors15/"+redName+".png");
                if(url==null){continue;}
                Sprite sprite=Sprite.loadAtlas(url,Integer.parseInt(data.getProperty(redName+".frames")),8,p[2],p[3],true);
                redHeads.put(redName.substring(4),new HeadPatch(sprite,bounds,bodyClip));
            }
        }catch(java.io.IOException error){System.err.println("红眼巨人头部图集不可用："+error.getMessage());}
    }
    int stateCount(){return states.size();}
    void prepareDisarmedJack(){
        // 磁力菇吸走盒子时直接换帧，避免在战斗线程解码整张动作图集。
        for(String action:new String[]{"walk","walk-lost","eat","eat-lost","death"}){
            emptyJack.computeIfAbsent("jack-empty-"+action,this::loadEmptyJack);
        }
    }
    boolean zombie(Graphics2D graphics,Zombie zombie,double baseline,double time,boolean idle){
        String name;double phase=idle?time/2.2:zombie.getAnimationPhase();
        if(zombie instanceof GargantuarZombie giant){
            name=idle?"garg-idle":gargName(giant.getDamageStage(),giant.getGargantuarState()==GargantuarZombie.State.SMASHING?"smash":giant.getGargantuarState()==GargantuarZombie.State.THROWING?"throw":"walk",giant.carriesImp());
            if(!idle && giant.getGargantuarState()!=GargantuarZombie.State.WALKING){phase=giant.getActionProgress();}
        }else if(zombie instanceof JackInTheBoxZombie jack){
            name=idle?"jack-idle":(jack.hasBox()?"jack-":"jack-empty-")
                    +(jack.isOpening()?"pop":jack.isEating()?"eat":"walk")+(jack.isArmLost()?"-lost":"");
            if(!idle && jack.isOpening()){phase=jack.getOpeningProgress();}
        }
        else if(zombie instanceof ImpZombie imp){name="imp-"+(!idle && imp.isAirborne()?"thrown":!idle && imp.isLanding()?"land":!idle && imp.isEating()?"eat":"walk")+(imp.isArmLost()?"-lost":"");if(!idle && imp.isAirborne()){phase=imp.getFlightProgress();baseline-=imp.getAltitude();}else if(!idle && imp.isLanding()){phase=imp.getLandProgress();}}
        else{return false;}
        return paint(graphics,name,zombie.getX(),baseline,phase,zombie.isChilled(),zombie instanceof RedEyeGargantuarZombie,zombie instanceof SignGargantuarZombie || zombie instanceof RedEyeSignGargantuarZombie);
    }
    private String gargName(int damage,String action,boolean carry){return "garg"+damage+"-"+action+(action.equals("throw")?"":carry?"-back":"-empty");}
    boolean effect(Graphics2D g,VisualEffect effect,double x,double baseline,boolean dying){
        String type=effect.getMonsterKind();if(type==null){return false;}String name;
        if(effect.getKind()==VisualEffect.Kind.CHARRED){if(!type.equals("garg")){return false;}name="garg-charred-"+(effect.wasImpCarried()?"back":"empty");}
        else if(dying){
            name=type.equals("garg")?"garg-death-"+(effect.wasImpCarried()?"back":"empty")
                    :type+"-death"+(effect.wasArmLost() && !type.equals("jack-empty")?"-lost":"");
        }
        else{name=type.equals("garg")?gargName(effect.getMonsterDamage(),effect.getMonsterAction(),effect.wasImpCarried()):type+"-"+effect.getMonsterAction()+(effect.wasArmLost()?"-lost":"");}
        return paint(g,name,x,baseline,dying?Math.min(.999999,effect.getProgress()):effect.getPosePhase(),false,effect.isRedGargantuar(),effect.isSignGargantuar());
    }
    private boolean paint(Graphics2D graphics,String name,double x,double baseline,double phase,boolean chilled,boolean red,boolean sign){
        Sheet sheet=name.startsWith("jack-empty-")?emptyJack.computeIfAbsent(name,this::loadEmptyJack).orElse(null):states.get(name);
        if(sheet==null){return false;}
        Graphics2D g=(Graphics2D)graphics.create();g.translate(x-sheet.x,baseline-sheet.y);
        // 原帧自带完整透明度；巨人场景由公共战场离屏合成，不再提交动态轮廓裁剪到屏幕。
        HeadPatch patch=sign?signClubs.get((red?"red-":"")+name):red?redHeads.get(name):null;
        if(patch==null){sheet.sprite.drawPhase(g,phase,chilled);}
        else{
            Graphics2D body=(Graphics2D)g.create();body.clip(patch.clip(phase));sheet.sprite.drawPhase(body,phase,chilled);body.dispose();
            g.translate(patch.bounds().x,patch.bounds().y);patch.sprite().drawPhase(g,phase,chilled);
        }
        g.dispose();return true;
    }
    private void loadSignClubs(String properties,boolean red){
        try(var in=getClass().getResourceAsStream("/graphics/Actors15/"+properties)){
            if(in==null){return;}var data=new Properties();data.load(in);
            for(String key:data.stringPropertyNames()){
                if(!key.endsWith(".patch")){continue;}String variant=key.substring(0,key.length()-6);int[] p=Arrays.stream(data.getProperty(key).split(",")).mapToInt(Integer::parseInt).toArray();
                Rectangle bounds=new Rectangle(p[0],p[1],p[2],p[3]);Area clip=new Area(new Rectangle(0,0,Integer.parseInt(data.getProperty(variant+".width")),Integer.parseInt(data.getProperty(variant+".height"))));clip.subtract(new Area(bounds));
                Sprite sprite=Sprite.loadAtlas(getClass().getResource("/graphics/Actors15/"+variant+".png"),Integer.parseInt(data.getProperty(variant+".frames")),8,p[2],p[3],true);
                int count=Integer.parseInt(data.getProperty(variant+".frames"));Shape[] clips=new Shape[count];
                for(int i=0;i<count;i++){
                    int[] r=Arrays.stream(data.getProperty(variant+".clip."+i,data.getProperty(key)).split(",")).mapToInt(Integer::parseInt).toArray();
                    Area frame=new Area(new Rectangle(0,0,Integer.parseInt(data.getProperty(variant+".width")),Integer.parseInt(data.getProperty(variant+".height"))));
                    frame.subtract(new Area(new Rectangle(r[0],r[1],r[2],r[3])));clips[i]=frame;
                }
                signClubs.put((red?"red-":"")+variant.substring(red?9:5),new HeadPatch(sprite,bounds,clip,clips));
            }
        }catch(java.io.IOException|RuntimeException e){System.err.println("告示牌巨人部件不可用");}
    }
    private Optional<Sheet> loadEmptyJack(String name){
        if(Boolean.getBoolean("pvz.assets.disabled")){return Optional.empty();}
        var url=getClass().getResource("/graphics/Column/"+name+".png");
        if(url==null){return Optional.empty();}
        try{
            Sprite sprite=Sprite.loadAtlas(url,name.contains("-eat")?36:48,8,200,190);
            return Optional.of(new Sheet(sprite,100,170));
        }catch(java.io.IOException ex){return Optional.empty();}
    }
}
