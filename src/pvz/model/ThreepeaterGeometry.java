package pvz.model;

import java.util.Properties;

/** 原三线射手的头部连接点。画面和子弹读取同一份离线数据，避免各算各的嘴部位置。 */
public final class ThreepeaterGeometry {
    public static final double IDLE_SECONDS=1.5, SHOOT_SECONDS=.64;
    private static final int COUNT=64;
    private static final double[][][] ATTACH=new double[3][COUNT][6], MOUTH=new double[3][COUNT][2];
    static {
        Properties data=new Properties();
        try(var input=ThreepeaterGeometry.class.getResourceAsStream("/graphics/PlantPolish/three.properties")){
            if(input!=null){data.load(input);}
        }catch(java.io.IOException error){System.err.println("三线射手连接点不可用，将保留基础连接点");}
        for(int h=0;h<3;h++){for(int i=0;i<COUNT;i++){
            read(data,"attach."+(h+1)+"."+i,ATTACH[h][i],new double[]{1,0,0,1,0,0});
            read(data,"mouth."+(h+1)+"."+i,MOUTH[h][i],new double[]{68,38-h*17});
        }}
    }
    private ThreepeaterGeometry(){ }
    private static void read(Properties data,String key,double[] result,double[] fallback){
        String value=data.getProperty(key);if(value==null){System.arraycopy(fallback,0,result,0,result.length);return;}
        String[] numbers=value.split(",");for(int j=0;j<result.length;j++){result[j]=Double.parseDouble(numbers[j]);}
    }
    /** 返回原像素坐标下的仿射矩阵；待机相位不会被发射动作重置。 */
    public static double[] attachment(int head,double time){
        double frame=(Math.max(0,time)/IDLE_SECONDS%1)*COUNT;int first=(int)frame,last=(first+1)%COUNT;
        double[] matrix=new double[6];for(int j=0;j<6;j++){matrix[j]=ATTACH[head-1][first][j]+(ATTACH[head-1][last][j]-ATTACH[head-1][first][j])*(frame-first);}return matrix;
    }
    public static ActorGeometry.Offset muzzle(int rowDirection,double time,double age){
        int head=rowDirection<0?3:rowDirection>0?1:2;
        double frame=Math.max(0,Math.min(1,age/SHOOT_SECONDS))*(COUNT-1);int a=(int)frame,b=Math.min(COUNT-1,a+1);
        double px=MOUTH[head-1][a][0]+(MOUTH[head-1][b][0]-MOUTH[head-1][a][0])*(frame-a);
        double py=MOUTH[head-1][a][1]+(MOUTH[head-1][b][1]-MOUTH[head-1][a][1])*(frame-a);
        double[] m=attachment(head,time);double scale=ActorGeometry.PLANT_SCALE*ActorGeometry.plantSize(PlantType.THREEPEATER);
        return new ActorGeometry.Offset((m[0]*px+m[2]*py+m[4]-40)*scale,
                35+(m[1]*px+m[3]*py+m[5]-76)*scale);
    }
}
