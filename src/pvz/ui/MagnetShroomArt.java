package pvz.ui;

import java.awt.Color;
import java.awt.Font;
import java.awt.Graphics2D;
import java.io.IOException;
import java.util.HashMap;
import java.util.Map;
import java.util.Properties;

/** 初代磁力菇的完整骨骼成图，吸附和充能使用各自的原版动作。 */
final class MagnetShroomArt {
    private record Pose(Sprite sprite,int count){ }
    private final Map<String,Pose> poses=new HashMap<>();

    MagnetShroomArt(){
        if(Boolean.getBoolean("pvz.assets.disabled")){return;}
        try(var input=getClass().getResourceAsStream("/graphics/Column/magnet.properties")){
            if(input==null){return;}
            Properties data=new Properties();data.load(input);
            for(String action:new String[]{"idle","sleep","shooting","nonactive_idle2"}){
                String key="magnet-"+action;
                int count=Integer.parseInt(data.getProperty(key+".frames"));
                var url=getClass().getResource("/graphics/Column/"+key+".png");
                if(url!=null){poses.put(action,new Pose(Sprite.loadAtlas(url,count,8,112,112),count));}
            }
        }catch(IOException ex){System.err.println("磁力菇图集无法读取："+ex.getMessage());}
    }

    void draw(Graphics2D g,int x,int y,double time,boolean asleep,double pullAge){
        Pose shoot=poses.get("shooting");
        double shootingSeconds=shoot==null?2:shoot.count()/12.0;
        boolean sucking=!asleep && pullAge>=0 && pullAge<shootingSeconds;
        String action=asleep?"sleep":sucking?"shooting":pullAge>=0?"nonactive_idle2":"idle";
        Pose pose=poses.get(action);
        if(pose!=null){
            double phase=sucking?pullAge/shootingSeconds:pullAge>=0 && !asleep?(pullAge-shootingSeconds)*2/pose.count()
                    :time*(asleep?8:12)/pose.count();
            Graphics2D body=(Graphics2D)g.create();
            body.translate(x-56,y+35-96);pose.sprite().drawPhase(body,phase,false);body.dispose();
        }else{
            int bob=(int)(Math.sin(time*3)*(asleep?1:2));
            g.setColor(new Color(134,98,153));g.fillRoundRect(x-11,y+3,22,32,11,11);
            g.setColor(new Color(150,45,57));g.fillArc(x-28,y-36+bob,56,57,180,180);
            g.fillRoundRect(x-28,y-19+bob,15,14,6,6);g.fillRoundRect(x+13,y-19+bob,15,14,6,6);
            g.setColor(new Color(186,192,197));g.fillRect(x-28,y-23+bob,15,9);g.fillRect(x+13,y-23+bob,15,9);
        }
        if(asleep){
            double rise=time%2.4;
            g.setFont(new Font("Dialog",Font.BOLD,10+(int)(rise*2)));
            g.setColor(new Color(235,221,246,(int)(180*Math.sin(Math.PI*rise/2.4))));
            g.drawString("z",x+19+(int)(rise*5),y-6-(int)(rise*13));
        }
    }
}
