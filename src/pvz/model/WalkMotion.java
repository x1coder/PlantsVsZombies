package pvz.model;

/** 原版_ground轨道：身体在支撑、换脚时的真实推进曲线，不重画或拆换腿。 */
public final class WalkMotion {
    private static final double SCALE = .92;
    private static final double[] GROUND = {0,1.4,2.8,4.2,5.7,7.1,8.5,9.8,11.2,12.6,14,15.5,
            16.9,17.7,18.6,19.5,20.3,20.4,20.6,20.7,20.8,20.8,20.8,20.8,20.8,23.2,25.6,
            27.9,30.3,32.6,35,37.4,39.7,40.9,42.1,43.3,44.4,45.7,46.8,48,49.2,49.3,49.4,49.5,49.6,49.7,49.8};
    public static final double STRIDE = GROUND[GROUND.length - 1] * SCALE;
    /** 游泳原帧沿用支撑/前送曲线，末段提前回到下一次划水。 */
    public static double swimDistance(double phase) {
        double cycle = Math.floor(phase), frame = (phase - cycle) * 41;
        int left = Math.min(40,(int)frame);
        double right = left == 40 ? GROUND[GROUND.length-1] : GROUND[left+1];
        return cycle*STRIDE+(GROUND[left]+(right-GROUND[left])*(frame-left))*SCALE;
    }
    public static final double EAT_SECONDS = 40 / 36.0;
    private WalkMotion() { }
    private static final java.util.Map<String,double[]> EXTRA=loadExtra();
    private static java.util.Map<String,double[]> loadExtra(){
        var result=new java.util.HashMap<String,double[]>();
        try(var in=WalkMotion.class.getResourceAsStream("/graphics/Actors7/seventh.properties")){
            if(in==null){return result;}var data=new java.util.Properties();data.load(in);
            for(String name:new String[]{"football","paper","paper-mad"}){
                double[] curve=new double[33];double scale=name.equals("football")?1:.92;
                for(int i=0;i<curve.length;i++){curve[i]=Double.parseDouble(data.getProperty(name+".ground."+i))*scale;}
                if(curve[32]>0){result.put(name,curve);}
            }
        }catch(java.io.IOException|RuntimeException error){result.clear();}
        try(var in=WalkMotion.class.getResourceAsStream("/graphics/Actors15/fifteen.properties")){
            if(in!=null){var data=new java.util.Properties();data.load(in);for(String name:new String[]{"garg","jack","imp"}){double[] curve=new double[33];for(int i=0;i<33;i++){curve[i]=Double.parseDouble(data.getProperty(name+".ground."+i));}if(curve[32]>0){result.put(name,curve);}}}
        }catch(java.io.IOException|RuntimeException error){System.err.println("特殊步态不可用，将使用公共地面曲线");}
        try(var in=WalkMotion.class.getResourceAsStream("/graphics/Garden/garden.properties")){if(in!=null){var data=new java.util.Properties();data.load(in);for(String name:new String[]{"dancer","backup"}){double[] curve=new double[33];for(int i=0;i<33;i++){curve[i]=Double.parseDouble(data.getProperty(name+".ground."+i));}if(curve[32]>0){result.put(name,curve);}}}}catch(java.io.IOException|RuntimeException ignored){/* 缺图时仍有公共步态。 */}
        try(var in=WalkMotion.class.getResourceAsStream("/graphics/Night2/night2.properties")){if(in!=null){var data=new java.util.Properties();data.load(in);double[] curve=new double[33];for(int i=0;i<33;i++){curve[i]=Double.parseDouble(data.getProperty("bobsled.ground."+i));}if(curve[32]>0){result.put("bobsled",curve);}}}catch(java.io.IOException|RuntimeException ignored){/* 无素材时采用公共步态。 */}
        try(var in=WalkMotion.class.getResourceAsStream("/graphics/Survival30/survival30.properties")){if(in!=null){var data=new java.util.Properties();data.load(in);for(String name:new String[]{"balloon","digger"}){double[] curve=new double[33];for(int i=0;i<33;i++){curve[i]=Double.parseDouble(data.getProperty(name+".ground."+i));}if(curve[32]>0){result.put(name,curve);}}}}catch(java.io.IOException|RuntimeException ignored){/* 缺少新素材时仍能行走。 */}
        try(var in=WalkMotion.class.getResourceAsStream("/graphics/Ladder/ladder.properties")){if(in!=null){var data=new java.util.Properties();data.load(in);for(String name:new String[]{"ladder-carry","ladder-walk"}){double[] curve=new double[33];for(int i=0;i<33;i++){curve[i]=Double.parseDouble(data.getProperty(name+".ground."+i));}if(curve[32]>0){result.put(name,curve);}}}}catch(java.io.IOException|RuntimeException ignored){/* 无图仍可移动。 */}return result;
    }
    public static double stride(String name){double[] curve=EXTRA.get(name);return curve==null?STRIDE:curve[32];}
    public static double distance(double phase,String name){
        double[] curve=EXTRA.get(name);if(curve==null){return distance(phase);}
        double cycles=Math.floor(phase),p=(phase-cycles)*32;int left=Math.min(31,(int)p);
        return cycles*curve[32]+curve[left]+(curve[left+1]-curve[left])*(p-left);
    }
    public static double phaseAtDistance(double distance,String name){
        if(!EXTRA.containsKey(name)){return phaseAtDistance(distance);}
        double stride=stride(name),cycles=Math.floor(distance/stride),target=distance-cycles*stride,lo=0,hi=1;
        for(int i=0;i<24;i++){double mid=(lo+hi)/2;if(distance(mid,name)<target){lo=mid;}else{hi=mid;}}
        return cycles+(lo+hi)/2;
    }

    public static double distance(double phase) {
        double cycles = Math.floor(phase), p = (phase - cycles) * (GROUND.length - 1);
        int left = Math.min(GROUND.length - 2, (int) p);
        return cycles * STRIDE + (GROUND[left] + (GROUND[left + 1] - GROUND[left]) * (p - left)) * SCALE;
    }

    public static double phaseAtDistance(double distance) {
        double cycles = Math.floor(distance / STRIDE), value = (distance - cycles * STRIDE) / SCALE;
        for (int i = 0; i < GROUND.length - 1; i++) {
            if (GROUND[i + 1] >= value && GROUND[i + 1] > GROUND[i]) {
                return cycles + (i + (value - GROUND[i]) / (GROUND[i + 1] - GROUND[i])) / (GROUND.length - 1);
            }
        }
        return cycles + 1;
    }
}
