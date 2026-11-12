package pvz.ui;

import java.util.*;
import pvz.model.PlantType;

/** 原头部曲线的小幅适配：待机帧继续播放，攻击只改变头和嘴，不拖动根部。 */
final class ShooterMotion {
    record Pose(double sx,double sy,double dx,double dy,double lip){ }
    private static final Pose REST=new Pose(0,0,0,0,0);
    private static final EnumMap<PlantType,double[][]> CURVES=new EnumMap<>(PlantType.class);
    static{
        try(var input=ShooterMotion.class.getResourceAsStream("/graphics/Plants/SmoothMotion/shooting.properties")){
            if(input!=null){Properties data=new Properties();data.load(input);
                for(PlantType type:PlantType.values()){
                    String value=data.getProperty(type.name()+".count");if(value==null){continue;}int count=Integer.parseInt(value);double[][] curve=new double[count][5];
                    for(int i=0;i<count;i++){String[] parts=data.getProperty(type.name()+"."+i).split(",");for(int j=0;j<5;j++){curve[i][j]=Double.parseDouble(parts[j]);}}CURVES.put(type,curve);
                }
            }
        }catch(java.io.IOException|RuntimeException error){CURVES.clear();System.err.println("射手动作曲线不可用，将保留待机动作");}
    }
    private ShooterMotion(){ }
    static Pose at(PlantType type,double age){
        if(age<0){return REST;}double[] result=new double[5];
        if(type==PlantType.GATLING_PEA){
            if(age>=1.15){return REST;}double frame=age<.24?12*age/.24:age<.75?12+(age-.24)*6/.17:30+(age-.75)*8/.40;
            sample(type,frame,result,.60*(1-smooth((age-.98)/.17)));
        }else{
            int shots=type==PlantType.REPEATER?2:1;
            for(int i=0;i<shots;i++){
                double t=age-i*.25;if(t<0 || t>=.64){continue;}
                double frame=t<.24?11*t/.24:11+(t-.24)*13/.40;
                sample(type,frame,result,(shots==2?.53:.65)*(1-smooth((t-.51)/.13)));
            }
        }
        // 原骨骼的夸张幅度不能原样叠在已经摆动的GIF上；软限幅保留曲线且不产生折点。
        return new Pose(limit(result[0],.10),limit(result[1],.13),limit(result[2],2.2),limit(result[3],2.2),limit(result[4],2.0));
    }
    private static double limit(double value,double cap){return cap*Math.tanh(value/cap);}
    private static void sample(PlantType type,double frame,double[] out,double strength){
        double[][] curve=CURVES.get(type);if(curve==null){return;}frame=Math.max(0,Math.min(curve.length-1,frame));int a=(int)frame;double t=frame-a;
        // Catmull-Rom使相邻原关键帧之间的速度连续；不是每个关键帧都停一下。
        for(int j=0;j<5;j++){
            double p0=curve[Math.max(0,a-1)][j],p1=curve[a][j],p2=curve[Math.min(curve.length-1,a+1)][j],p3=curve[Math.min(curve.length-1,a+2)][j];
            out[j]+=.5*((2*p1)+(-p0+p2)*t+(2*p0-5*p1+4*p2-p3)*t*t+(-p0+3*p1-3*p2+p3)*t*t*t)*strength;
        }
    }
    private static double smooth(double t){t=Math.max(0,Math.min(1,t));return t*t*t*(10+t*(-15+6*t));}
}
