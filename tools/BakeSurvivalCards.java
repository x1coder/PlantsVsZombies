import java.awt.*;
import java.awt.image.BufferedImage;
import java.nio.file.*;
import javax.imageio.ImageIO;

/** 开发阶段离线合成种子袋；正常游戏只读取生成的PNG。 */
public final class BakeSurvivalCards {
    public static void main(String[] args)throws Exception{
        BufferedImage packets=ImageIO.read(Path.of("tools/survival-reference/seeds.png").toFile());
        if(args.length==1 && args[0].equals("doomshroom")){
            make(packets,0,ImageIO.read(Path.of("resources/graphics/DoomShroom/DoomShroom.gif").toFile()),125,"doomshroom");return;
        }
        if(args.length==1 && args[0].equals("tallnut")){
            make(packets,0,ImageIO.read(Path.of("resources/graphics/PoolDefense/tallnut-portrait.png").toFile()),125,"tallnut");return;
        }
        if(args.length==1 && args[0].equals("roof-threats")){
            make(packets,0,ImageIO.read(Path.of("resources/graphics/RoofThreats/umbrella-portrait.png").toFile()),100,"umbrella");
            make(packets,0,ImageIO.read(Path.of("resources/graphics/RoofThreats/squash-portrait.png").toFile()),50,"squash");return;
        }
        if(args.length==1 && args[0].equals("cattail")){
            make(packets,1,ImageIO.read(Path.of("resources/graphics/Survival30/cattail-portrait.png").toFile()),225,"cattail");return;
        }
        if(args.length==1 && args[0].equals("pumpkin")){
            make(packets,0,ImageIO.read(Path.of("resources/graphics/Pumpkin/portrait.gif").toFile()),125,"pumpkin");return;
        }
        if(args.length==1 && args[0].equals("lily")){
            make(packets,0,ImageIO.read(Path.of("resources/graphics/Pool/lily.gif").toFile()),25,"lily");return;
        }
        make(packets,0,"Torchwood",175,"torchwood");make(packets,1,"GatlingPea",250,"gatlingpea");
        make(packets,0,ImageIO.read(Path.of("resources/graphics/Actors10/corn-portrait.png").toFile()),100,"kernelpult");
        make(packets,0,ImageIO.read(Path.of("resources/graphics/Actors10/melon-portrait.png").toFile()),300,"melonpult");
        make(packets,1,ImageIO.read(Path.of("resources/graphics/Purple/winter-portrait.png").toFile()),200,"wintermelon");
        make(packets,1,ImageIO.read(Path.of("resources/graphics/Purple/cob-portrait.png").toFile()),500,"cobcannon");
        for(String[] data:new String[][]{{"fume","0","75","fumeshroom"},{"gloom","1","150","gloomshroom"},{"coffee","0","75","coffeebean"}}){
            Path portrait=Path.of("resources/graphics/Fumes/"+data[0]+"-portrait.png");
            if(Files.exists(portrait)){make(packets,Integer.parseInt(data[1]),ImageIO.read(portrait.toFile()),Integer.parseInt(data[2]),data[3]);}
        }
        if(Files.exists(Path.of("resources/graphics/Garden/marigold-portrait.png"))){make(packets,0,ImageIO.read(Path.of("resources/graphics/Garden/marigold-portrait.png").toFile()),50,"marigold");}
        Path buster=Path.of("resources/graphics/Graves/buster-portrait.png");
        if(Files.exists(buster)){make(packets,0,ImageIO.read(buster.toFile()),75,"gravebuster");}
    }
    private static void make(BufferedImage packets,int style,String name,int cost,String file)throws Exception{
        make(packets,style,ImageIO.read(Path.of("resources/graphics/Plants/"+name+"/1.gif").toFile()),cost,file);
    }
    private static void make(BufferedImage packets,int style,BufferedImage plant,int cost,String file)throws Exception{
        BufferedImage out=new BufferedImage(64,89,BufferedImage.TYPE_INT_ARGB);Graphics2D g=out.createGraphics();
        g.setRenderingHint(RenderingHints.KEY_INTERPOLATION,RenderingHints.VALUE_INTERPOLATION_BICUBIC);
        g.drawImage(packets,0,0,64,89,style*50,0,style*50+50,70,null);
        g.setPaint(new GradientPaint(5,12,style==1?new Color(209,180,227):new Color(222,236,172),60,69,style==1?new Color(142,103,181):new Color(154,192,127)));g.fillRect(5,12,54,57);
        int left=plant.getWidth(),top=plant.getHeight(),right=0,bottom=0;
        for(int y=0;y<plant.getHeight();y++){for(int x=0;x<plant.getWidth();x++){if((plant.getRGB(x,y)>>>24)>20){left=Math.min(left,x);right=Math.max(right,x);top=Math.min(top,y);bottom=Math.max(bottom,y);}}}
        double scale=Math.min(50.0/(right-left+1),54.0/(bottom-top+1));int w=(int)((right-left+1)*scale),h=(int)((bottom-top+1)*scale);
        g.drawImage(plant,32-w/2,67-h,32+w/2,67,left,top,right+1,bottom+1,null);
        g.setColor(new Color(250,245,200));g.fillRect(4,71,54,15);g.setColor(new Color(32,33,22));g.setFont(new Font("Serif",Font.BOLD,15));g.drawString(""+cost,13,84);g.dispose();
        ImageIO.write(out,"png",Path.of("resources/graphics/Cards/card_"+file+".png").toFile());
    }
}
