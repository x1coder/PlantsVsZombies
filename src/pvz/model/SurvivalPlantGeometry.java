package pvz.model;

import java.util.Properties;

/** 原骨骼导出的周期、头部连接矩阵与吐射点；逻辑和绘制读同一份连接点。 */
public final class SurvivalPlantGeometry {
    private static final int COUNT=64;
    private static final Properties DATA=new Properties();
    private static final double[][] ATTACH=new double[COUNT][6];
    private static final double[][][] MOUTHS=new double[4][COUNT][2];
    static{
        try(var in=SurvivalPlantGeometry.class.getResourceAsStream("/graphics/SurvivalPlants/motion.properties")){if(in!=null){DATA.load(in);}}catch(java.io.IOException e){System.err.println("生存植物连接点不可用");}
        for(int i=0;i<COUNT;i++){
            ATTACH[i]=values("attach."+i,"1,0,0,1,0,0");
            for(int kind=0;kind<4;kind++){MOUTHS[kind][i]=values("mouth."+kind+"."+i,kind==0?"65,40":kind==1?"75,25":"5,28");}
        }
    }
    private SurvivalPlantGeometry(){ }
    private static double[] values(String key,String fallback){String[] fields=DATA.getProperty(key,fallback).split(",");double[] result=new double[fields.length];for(int i=0;i<fields.length;i++){result[i]=Double.parseDouble(fields[i]);}return result;}
    public static double seconds(String key,double fallback){return Double.parseDouble(DATA.getProperty(key+".seconds",""+fallback));}
    public static double[] attachment(double time){double frame=(Math.max(0,time)/seconds("split-body-idle",1.5)%1)*COUNT;int a=(int)frame,b=(a+1)%COUNT;double[] matrix=new double[6];for(int i=0;i<6;i++){matrix[i]=ATTACH[a][i]+(ATTACH[b][i]-ATTACH[a][i])*(frame-a);}return matrix;}
    public static ActorGeometry.Offset muzzle(PlantType type,boolean rear,boolean burst,double time,double age){
        int kind=type==PlantType.SCAREDY_SHROOM?0:!rear?1:burst?3:2;
        String key=kind==0?"scaredy-shooting":kind==1?"split-front-shooting":kind==2?"split-rear-shooting":"split-rear-burst";
        double frame=Math.max(0,Math.min(1,age/seconds(key,.8)))*(COUNT-1);int a=(int)frame,b=Math.min(COUNT-1,a+1);
        double x=MOUTHS[kind][a][0]+(MOUTHS[kind][b][0]-MOUTHS[kind][a][0])*(frame-a),y=MOUTHS[kind][a][1]+(MOUTHS[kind][b][1]-MOUTHS[kind][a][1])*(frame-a);
        if(kind>0){double[] m=attachment(time);double dx=m[0]*x+m[2]*y+m[4];y=m[1]*x+m[3]*y+m[5];x=dx;}
        double scale=ActorGeometry.PLANT_SCALE*ActorGeometry.plantSize(type);return new ActorGeometry.Offset((x-40)*scale,35+(y-76)*scale);
    }
}
