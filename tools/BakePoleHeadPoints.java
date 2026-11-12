package pvz.ui;

import java.awt.image.BufferedImage;
import java.nio.file.*;
import java.util.*;

/** 开发工具：老撑杆GIF没有骨骼数据，离线提取每帧头部连接点，运行时只读数字。 */
public final class BakePoleHeadPoints {
    private BakePoleHeadPoints(){ }
    public static void main(String[] args)throws Exception{
        Path file=Path.of("resources/graphics/Actors10/attachments.properties");Properties data=new Properties();try(var in=Files.newInputStream(file)){data.load(in);}
        String[][] actions={{"run","PoleVaultingZombie.gif"},{"walk","PoleVaultingZombieWalk.gif"},{"eat","PoleVaultingZombieAttack.gif"},{"jump","PoleVaultingZombieJump.gif"},{"land","PoleVaultingZombieJump2.gif"}};
        for(String[] action:actions){
            Sprite sprite=Sprite.load(Path.of("resources/graphics/Zombies/PoleVaultingZombie/"+action[1]).toUri().toURL());int count=sprite.preparationFrames().size();String key="pole-"+action[0];data.setProperty(key+".count",""+count);
            for(int i=0;i<count;i++){
                BufferedImage image=sprite.canvasPhase(i/(double)count);double[] head=head(image);double anchor=236;
                if(action[0].equals("jump") || action[0].equals("land")){
                    long sum=0,n=0;for(int y=0;y<image.getHeight();y++){for(int x=0;x<image.getWidth();x++){int p=image.getRGB(x,y),r=p>>16&255,g=p>>8&255,b=p&255;if((p>>>24)>150 && r>95 && r>g*1.5 && r>b*1.4){sum+=x;n++;}}}if(n>0){anchor=sum/(double)n;}
                }
                data.setProperty(key+"."+i,((head[0]-anchor)*.92)+","+((head[1]-200)*.92));
            }
        }
        try(var out=Files.newBufferedWriter(file)){data.store(out,"Original body/basket/head tracks and per-frame pole GIF head anchors");}System.out.println("Baked per-frame pole head anchors.");
    }
    private static double[] head(BufferedImage image){
        int w=image.getWidth(),h=image.getHeight();boolean[] seen=new boolean[w*h];int[] queue=new int[w*h];int best=0,left=0,right=0,top=0;
        for(int y=0;y<h;y++){for(int x=0;x<w;x++){
            int first=y*w+x;if(seen[first] || !skin(image.getRGB(x,y))){continue;}
            int start=0,end=1,l=x,r=x,t=y;queue[0]=first;seen[first]=true;
            while(start<end){int p=queue[start++],px=p%w,py=p/w;l=Math.min(l,px);r=Math.max(r,px);t=Math.min(t,py);
                for(int delta:new int[]{-1,1,-w,w}){int next=p+delta;if(next<0 || next>=w*h || Math.abs(next%w-px)>1 || seen[next] || !skin(image.getRGB(next%w,next/w))){continue;}seen[next]=true;queue[end++]=next;}
            }
            if(end>best){best=end;left=l;right=r;top=t;}
        }}
        if(best<25){throw new IllegalStateException("撑杆头部定位失败");}return new double[]{(left+right)/2.0,top-5};
    }
    private static boolean skin(int p){int r=p>>16&255,g=p>>8&255,b=p&255;return (p>>>24)>150 && r>70 && g>r*.97 && g>b*1.08 && r>b*1.03;}
}
