import java.awt.*;
import java.awt.geom.AffineTransform;
import java.awt.image.BufferedImage;
import java.nio.file.*;
import java.util.*;
import java.util.List;
import javax.imageio.ImageIO;
import javax.xml.parsers.DocumentBuilderFactory;
import org.w3c.dom.*;
import org.xml.sax.InputSource;
import java.io.StringReader;

/** 开发工具：把原版骨骼、左臂断口及三种路障图烘焙为完整PNG帧。正常运行无需执行。 */
public final class BakeZombieSprites {
    private static final int W=166, H=160, COLS=8, WALK=64, EAT=48;
    private static final double OX=62, OY=32;
    private final Path source, output;
    private final List<Track> body, flag;
    private final Map<String,BufferedImage> images=new HashMap<>();
    private final Properties metadata=new Properties();
    private double stageFrame=Double.NaN;
    private List<Track> nutRig;
    private List<Track> tallNutRig;
    private record Pose(double x,double y,double kx,double ky,double sx,double sy,double alpha,int show,String image) {
        AffineTransform matrix() {
            double a=Math.toRadians(kx), b=Math.toRadians(ky);
            return new AffineTransform(Math.cos(a)*sx,Math.sin(a)*sx,-Math.sin(b)*sy,Math.cos(b)*sy,x,y);
        }
    }
    private record Track(String name,List<Pose> poses) { }
    private BakeZombieSprites(Path source,Path output)throws Exception {
        this.source=source;this.output=output;Files.createDirectories(output);
        try(var files=Files.list(source)) {
            for(Path p:files.filter(p->p.toString().toLowerCase(Locale.ROOT).endsWith(".png")).toList()) {
                images.put(p.getFileName().toString().replaceFirst("(?i)\\.png$","").toUpperCase(Locale.ROOT),ImageIO.read(p.toFile()));
            }
        }
        body=read(source.resolve("Zombie.reanim"));flag=read(source.resolve("Zombie_flagpole.reanim"));
    }
    public static void main(String[] args)throws Exception {
        if(args.length==4 && args[0].equals("--survival-plants")){
            new BakeZombieSprites(Path.of(args[1]),Path.of(args[3])).bakeSurvivalPlants(Path.of(args[2]));return;
        }
        if(args.length==4 && args[0].equals("--vehicle-deaths")){
            new BakeZombieSprites(Path.of(args[1]),Path.of(args[3])).bakeVehicleDeaths(Path.of(args[2]));return;
        }
        if(args.length==4 && args[0].equals("--sign-garg")){
            new BakeZombieSprites(Path.of(args[1]),Path.of(args[3])).bakeSignGarg(Path.of(args[2]));return;
        }
        if(args.length==4 && args[0].equals("--red-sign-garg")){
            new BakeZombieSprites(Path.of(args[1]),Path.of(args[3])).bakeSignGarg(Path.of(args[2]),true);return;
        }
        if(args.length==4 && args[0].equals("--crazy-dave")){
            new BakeZombieSprites(Path.of(args[1]),Path.of(args[3])).bakeCrazyDave(Path.of(args[2]));return;
        }
        if(args.length==4 && args[0].equals("--vase-hammer")){
            new BakeZombieSprites(Path.of(args[1]),Path.of(args[3])).bakeVaseHammer(Path.of(args[2]));return;
        }
        if(args.length==4 && args[0].equals("--aquatic")){
            new BakeZombieSprites(Path.of(args[1]),Path.of(args[3])).bakeAquatic(Path.of(args[2]));return;
        }
        if(args.length==4 && args[0].equals("--hypno-blover")){
            new BakeZombieSprites(Path.of(args[1]),Path.of(args[3])).bakeHypnoBlover(Path.of(args[2]));return;
        }
        if(args.length==4 && args[0].equals("--plant-polish")){
            new BakeZombieSprites(Path.of(args[1]),Path.of(args[3])).bakePlantPolish(Path.of(args[2]));return;
        }
        if(args.length==4 && args[0].equals("--ground-traps")){
            new BakeZombieSprites(Path.of(args[1]),Path.of(args[3])).bakeGroundTraps(Path.of(args[2]));return;
        }
        if(args.length==4 && args[0].equals("--cactus")){
            new BakeZombieSprites(Path.of(args[1]),Path.of(args[3])).bakeCactus(Path.of(args[2]));return;
        }
        if(args.length==4 && args[0].equals("--cactus-muzzle")){
            new BakeZombieSprites(Path.of(args[1]),Path.of(args[3])).bakeCactusMuzzle(Path.of(args[2]));return;
        }
        if(args.length==4 && args[0].equals("--column-pot")){
            new BakeZombieSprites(Path.of(args[1]),Path.of(args[3])).bakeFlowerPot(Path.of(args[2]));return;
        }
        if(args.length==4 && args[0].equals("--pot-attachment")){
            new BakeZombieSprites(Path.of(args[1]),Path.of(args[3])).bakePotAttachment(Path.of(args[2]));return;
        }
        if(args.length==4 && args[0].equals("--column-magnet")){
            new BakeZombieSprites(Path.of(args[1]),Path.of(args[3])).bakeMagnet(Path.of(args[2]));return;
        }
        if(args.length==4 && args[0].equals("--column-jack")){
            new BakeZombieSprites(Path.of(args[1]),Path.of(args[3])).bakeEmptyJack(Path.of(args[2]));return;
        }
        if(args.length==4 && args[0].equals("--bowling")){
            new BakeZombieSprites(Path.of(args[1]),Path.of(args[3])).bakeBowling(Path.of(args[2]));return;
        }
        if(args.length==4 && args[0].equals("--menu-opening")){
            new BakeZombieSprites(Path.of(args[1]),Path.of(args[3])).bakeMenuOpening(Path.of(args[2]));return;
        }
        if(args.length==4 && args[0].equals("--title")){
            new BakeZombieSprites(Path.of(args[1]),Path.of(args[3])).bakeTitle(Path.of(args[2]));return;
        }
        if(args.length==4 && args[0].equals("--jalapeno")){
            new BakeZombieSprites(Path.of(args[1]),Path.of(args[3])).bakeJalapeno(Path.of(args[2]));return;
        }
        if(args.length==4 && args[0].equals("--tall-zombie")){
            new BakeZombieSprites(Path.of(args[1]),Path.of(args[3])).bakeTallZombie(Path.of(args[2]));return;
        }
        if(args.length==4 && args[0].equals("--pool-defense")){
            new BakeZombieSprites(Path.of(args[1]),Path.of(args[3])).bakePoolDefense(Path.of(args[2]));return;
        }
        if(args.length==4 && args[0].equals("--roof-threats")){
            new BakeZombieSprites(Path.of(args[1]),Path.of(args[3])).bakeRoofThreats(Path.of(args[2]));return;
        }
        if(args.length==4 && args[0].equals("--imitater")){
            new BakeZombieSprites(Path.of(args[1]),Path.of(args[3])).bakeImitater(Path.of(args[2]));return;
        }
        if(args.length==4 && args[0].equals("--ladder")){
            new BakeZombieSprites(Path.of(args[1]),Path.of(args[3])).bakeLadder(Path.of(args[2]));return;
        }
        if(args.length==4 && args[0].equals("--survival30")){
            new BakeZombieSprites(Path.of(args[1]),Path.of(args[3])).bakeSurvivalThirty(Path.of(args[2]));return;
        }
        if(args.length==4 && args[0].equals("--pool")){
            new BakeZombieSprites(Path.of(args[1]),Path.of(args[3])).bakePool(Path.of(args[2]));return;
        }
        if(args.length==4 && args[0].equals("--night4")){
            new BakeZombieSprites(Path.of(args[1]),Path.of(args[3])).bakeGraves(Path.of(args[2]));return;
        }
        if(args.length==4 && args[0].equals("--night3")){
            new BakeZombieSprites(Path.of(args[1]),Path.of(args[3])).bakeFumes(Path.of(args[2]));return;
        }
        if(args.length==4 && args[0].equals("--night2")){
            new BakeZombieSprites(Path.of(args[1]),Path.of(args[3])).bakeNightTwo(Path.of(args[2]));return;
        }
        if(args.length==4 && args[0].equals("--night")){
            new BakeZombieSprites(Path.of(args[1]),Path.of(args[3])).bakeNight(Path.of(args[2]));return;
        }
        if(args.length==4 && args[0].equals("--garden")){
            new BakeZombieSprites(Path.of(args[1]),Path.of(args[3])).bakeGarden(Path.of(args[2]));return;
        }
        if(args.length==4 && args[0].equals("--fifteen")){
            new BakeZombieSprites(Path.of(args[1]),Path.of(args[3])).bakeFifteen(Path.of(args[2]));return;
        }
        if(args.length==4 && args[0].equals("--red-garg")){
            new BakeZombieSprites(Path.of(args[1]),Path.of(args[3])).bakeRedGarg(Path.of(args[2]));return;
        }
        if(args.length==4 && args[0].equals("--purple")){
            new BakeZombieSprites(Path.of(args[1]),Path.of(args[3])).bakePurple(Path.of(args[2]));return;
        }
        if(args.length==4 && args[0].equals("--survival10")){
            new BakeZombieSprites(Path.of(args[1]),Path.of(args[3])).bakeSurvivalTen(Path.of(args[2]));return;
        }
        if(args.length==4 && args[0].equals("--seventh")) {
            new BakeZombieSprites(Path.of(args[1]),Path.of(args[3])).bakeSeventh(Path.of(args[2]));return;
        }
        if(args.length==4 && args[0].equals("--door")) {
            new BakeZombieSprites(Path.of(args[1]),Path.of(args[3])).bakeDoor(Path.of(args[2]));return;
        }
        if(args.length==4 && args[0].equals("--bucket")) {
            new BakeZombieSprites(Path.of(args[1]),Path.of(args[3])).bakeBucket(Path.of(args[2]));return;
        }
        if(args.length==4 && args[0].equals("--death")) {
            new BakeZombieSprites(Path.of(args[1]),Path.of(args[3])).bakeDeath(Path.of(args[2]));return;
        }
        if(args.length==4 && args[0].equals("--reward")) {
            new BakeZombieSprites(Path.of(args[1]),Path.of(args[3])).bakeReward(Path.of(args[2]));return;
        }
        if(args.length==4 && args[0].equals("--stage")) {
            new BakeZombieSprites(Path.of(args[1]),Path.of(args[3])).bakeStage(Path.of(args[2]));return;
        }
        if(args.length==3 && args[0].equals("--pea")) { bakePea(Path.of(args[1]),Path.of(args[2]));return; }
        if(args.length!=2)throw new IllegalArgumentException("java tools/BakeZombieSprites.java 原版reanim目录 输出目录");
        new BakeZombieSprites(Path.of(args[0]),Path.of(args[1])).bake();
    }
    private void bakeCrazyDave(Path extra)throws Exception{
        loadParts(extra);images.put("CRAZYDAVE_BODY1",readMasked(extra,"CrazyDave_body1"));
        List<Track> rig=read(extra.resolve("CrazyDave.reanim"));Properties data=new Properties();
        for(String action:new String[]{"enter","leave","idle","smalltalk","mediumtalk","blahblah","crazy"}){
            int[] range=markerRange(rig,action);
            double fps=action.equals("enter") || action.equals("leave")?24:12;
            data.setProperty(action+".seconds",""+((range[1]-range[0]+1)/fps));
            System.out.println("Dave "+action+": original "+range[0]+".."+range[1]+", "+fps+" fps");
        }
        Set<String> used=new HashSet<>();
        for(Track tr:rig){for(Pose pose:tr.poses){used.add(pose.image);}}
        for(String name:used){BufferedImage image=images.get(name);if(image!=null){ImageIO.write(image,"png",output.resolve(name.toLowerCase(Locale.ROOT)+".png").toFile());}}
        Files.copy(extra.resolve("CrazyDave.reanim"),output.resolve("CrazyDave.reanim"),StandardCopyOption.REPLACE_EXISTING);
        Files.copy(extra.resolve("Store_SpeechBubble2.png"),output.resolve("speechbubble.png"),StandardCopyOption.REPLACE_EXISTING);
        try(var writer=Files.newBufferedWriter(output.resolve("motion.properties"))){data.store(writer,"Original CrazyDave rig and parts; native coordinates and viewport crop; no full-body atlases");}
    }
    private void bakeVaseHammer(Path extra)throws Exception{
        loadParts(extra);List<Track> rig=read(extra.resolve("Hammer.reanim"));int[] range=markerRange(rig,"open_pot");
        BufferedImage sheet=new BufferedImage(160*8,120,BufferedImage.TYPE_INT_ARGB_PRE);Graphics2D g=sheet.createGraphics();
        for(int i=0;i<8;i++){
            Graphics2D cell=(Graphics2D)g.create();cell.translate(i*160,0);cell.clipRect(0,0,160,120);cell.translate(25,45);
            cell.setRenderingHint(RenderingHints.KEY_INTERPOLATION,RenderingHints.VALUE_INTERPOLATION_BILINEAR);
            for(Track track:rig){draw(cell,at(track,range[0]+(range[1]-range[0])*i/7.0),null);}cell.dispose();
        }
        g.dispose();ImageIO.write(sheet,"png",output.resolve("hammer.png").toFile());
    }
    private void bakeAquatic(Path extra)throws Exception{
        loadParts(extra);Properties data=new Properties();
        for(String type:new String[]{"kelp","sea","splash"}){
            List<Track> rig=read(extra.resolve(type.equals("kelp")?"Tanglekelp.reanim":type.equals("sea")?"SeaShroom.reanim":"splash.reanim"));
            for(String action:type.equals("kelp")?new String[]{"idle","grab-back","grab-front"}:type.equals("sea")?new String[]{"idle","shooting","sleep"}:new String[]{"splash"}){
                boolean grab=action.startsWith("grab");
                int[] range=type.equals("splash")?new int[]{0,rig.get(0).poses.size()-1}:markerRange(rig,grab?"grab":action);
                int count=64,w=180,h=180,ax=90,ay=150;
                BufferedImage atlas=new BufferedImage(w*8,h*8,BufferedImage.TYPE_INT_ARGB_PRE);Graphics2D sheet=atlas.createGraphics();
                for(int i=0;i<count;i++){
                    Graphics2D g=(Graphics2D)sheet.create();g.translate(i%8*w,i/8*h);g.clipRect(0,0,w,h);g.translate(ax,ay);
                    g.setRenderingHint(RenderingHints.KEY_INTERPOLATION,RenderingHints.VALUE_INTERPOLATION_BILINEAR);
                    if(grab){g.translate(-100,-92);}
                    else if(type.equals("splash")){g.scale(1.3,1.3);g.translate(-60,-70);}
                    else{g.translate(-40,-76+(type.equals("kelp")?24:28));}
                    double frame=range[0]+(range[1]-range[0])*i/(action.equals("idle") || action.equals("sleep")?64.0:63.0);
                    for(Track tr:rig){
                        if(grab && !tr.name.equals(action.equals("grab-back")?"Layer 29":"Layer 32")){continue;}
                        draw(g,at(tr,frame),null);
                    }g.dispose();
                }
                sheet.dispose();String key=type+"-"+action;ImageIO.write(atlas,"png",output.resolve(key+".png").toFile());
                double fps=type.equals("splash")?18:grab?24:action.equals("shooting")?35:12.5;
                data.setProperty(key+".seconds",Double.toString((range[1]-range[0]+1)/fps));
                System.out.println(key+": original frames "+range[0]+".."+range[1]);
                if(type.equals("sea") && action.equals("shooting")){
                    Pose mouth=at(track(rig,"SeahShroom_mouth"),range[0]+(range[1]-range[0])*pvzSeaFirePhase());
                    BufferedImage image=images.get(mouth.image);var tip=mouth.matrix().transform(new java.awt.geom.Point2D.Double(image.getWidth(),image.getHeight()/2.0),null);
                    data.setProperty("sea.launch.x",""+((tip.getX()-40)*.9));
                    data.setProperty("sea.launch.y",""+(35+(tip.getY()+28-76)*.9));
                }
            }
        }
        try(var writer=Files.newBufferedWriter(output.resolve("motion.properties"))){data.store(writer,"Original aquatic rigs; 64 samples, 8 columns, 180x180, anchor90,150; height offsets kelp24/sea28");}
    }
    private static double pvzSeaFirePhase(){return .29/(14.0/35);}
    /** 直接采样原骨骼，不裁边、不按动作重新缩放，所有动作共享原版格子坐标。 */
    private void bakeHypnoBlover(Path extra)throws Exception{
        loadParts(extra);
        Properties data=new Properties();
        for(String name:new String[]{"HypnoShroom","Blover"}){
            List<Track> rig=read(extra.resolve(name+".reanim"));
            String prefix=name.equals("Blover")?"blover":"hypno";
            for(String action:name.equals("Blover")?new String[]{"idle","blow","loop"}:new String[]{"idle","sleep"}){
                int[] range=markerRange(rig,action);int count=64,w=144,h=160,ax=72,ay=140;
                String key=prefix+"-"+action;
                BufferedImage atlas=new BufferedImage(w*8,h*8,BufferedImage.TYPE_INT_ARGB_PRE);
                Graphics2D sheet=atlas.createGraphics();
                for(int i=0;i<count;i++){
                    Graphics2D g=(Graphics2D)sheet.create();g.translate(i%8*w,i/8*h);g.clipRect(0,0,w,h);
                    // (40,76) 是原版格内参考点。原部件的偏移和缩放全部保留。
                    g.translate(ax-40,ay-76);
                    g.setRenderingHint(RenderingHints.KEY_INTERPOLATION,RenderingHints.VALUE_INTERPOLATION_BILINEAR);
                    double frame=range[0]+(range[1]-range[0])*i/(action.equals("blow")?63.0:64.0);
                    for(Track tr:rig){draw(g,at(tr,frame),null);}g.dispose();
                }
                sheet.dispose();ImageIO.write(atlas,"png",output.resolve(key+".png").toFile());
                double fps=prefix.equals("hypno")?12.5:action.equals("idle")?10:20;
                data.setProperty(key+".seconds",Double.toString((range[1]-range[0]+1)/fps));
                System.out.println(key+": original frames "+range[0]+".."+range[1]+", "+fps+" fps, fixed (40,76)");
            }
        }
        try(var writer=Files.newBufferedWriter(output.resolve("motion.properties"))){data.store(writer,"Original animation ranges and rates; 64 frames, 8 columns, 144x160; anchor 72,140");}
    }
    /** 最后三种常规植物：固定原格子原点，裂荚射手身体与两头分别烘焙。 */
    private void bakeSurvivalPlants(Path extra)throws Exception{
        loadParts(extra);Properties data=new Properties();int width=180,height=220,ax=90,ay=175;
        for(String name:new String[]{"ScaredyShroom","Plantern","SplitPea"}){
            List<Track> rig=read(extra.resolve(name+".reanim"));boolean split=name.equals("SplitPea"),scared=name.equals("ScaredyShroom");
            String[][] actions=split?new String[][]{{"split-body-idle","idle"},{"split-front-idle","head_idle"},{"split-front-shooting","shooting"},{"split-rear-idle","splitpea_idle"},{"split-rear-shooting","splitpea_shooting"},{"split-rear-burst","splitpea_shooting"}}:
                scared?new String[][]{{"scaredy-idle","idle"},{"scaredy-sleep","sleep"},{"scaredy-scared","scared"},{"scaredy-scaredidle","scaredidle"},{"scaredy-grow","grow"},{"scaredy-shooting","shooting"}}:new String[][]{{"plantern-idle","idle"}};
            int[] idle=markerRange(rig,"idle");
            if(split){
                var inverse=at(track(rig,"anim_idle"),idle[0]).matrix().createInverse();
                for(int i=0;i<64;i++){var matrix=at(track(rig,"anim_idle"),idle[0]+(idle[1]-idle[0])*i/64.0).matrix();matrix.concatenate(inverse);double[] m=new double[6];matrix.getMatrix(m);StringJoiner value=new StringJoiner(",");for(double v:m){value.add(""+v);}data.setProperty("attach."+i,value.toString());}
            }
            for(String[] action:actions){
                String key=action[0];int[] range=markerRange(rig,action[1]);boolean burst=key.endsWith("burst"),shoot=key.contains("shooting") || burst;
                double fps=shoot?35:key.endsWith("scared")?10:key.endsWith("grow")?9.5:split?17.5:12.5;
                double duration=(range[1]-range[0]+1)/fps+(burst?.25:0);data.setProperty(key+".seconds",""+duration);
                BufferedImage atlas=new BufferedImage(width*8,height*8,BufferedImage.TYPE_INT_ARGB_PRE);Graphics2D canvas=atlas.createGraphics();
                for(int i=0;i<64;i++){
                    double time=duration*i/(shoot || key.endsWith("scared") || key.endsWith("grow")?63.0:64.0);
                    double frame=range[0]+Math.min(range[1]-range[0],time*fps);
                    Graphics2D g=(Graphics2D)canvas.create();g.translate(i%8*width+ax,i/8*height+ay);g.clipRect(-ax,-ay,width,height);g.translate(-40,-76);g.setRenderingHint(RenderingHints.KEY_INTERPOLATION,RenderingHints.VALUE_INTERPOLATION_BICUBIC);
                    for(Track tr:rig){Pose p=survivalPlantPose(tr,range,time,fps,burst);draw(g,p,null);}g.dispose();
                    int mouth=scared && shoot?0:split && key.equals("split-front-shooting")?1:split && key.equals("split-rear-shooting")?2:burst?3:-1;
                    if(mouth>=0){Track tr=track(rig,mouth==0?"ScaredyShroom_lips":mouth==1?"idle_mouth":"SplitPea_mouth");Pose p=survivalPlantPose(tr,range,time,fps,burst);BufferedImage image=images.get(p.image);
                        if(image==null){throw new IllegalStateException("Missing native mouth "+key+"/"+frame);}
                        var point=p.matrix().transform(new java.awt.geom.Point2D.Double(image.getWidth()*(mouth==0?.5:.87),image.getHeight()*.5),null);data.setProperty("mouth."+mouth+"."+i,point.getX()+","+point.getY());
                    }
                }
                canvas.dispose();ImageIO.write(atlas,"png",output.resolve(key+".png").toFile());
            }
            BufferedImage portrait=new BufferedImage(width,height,BufferedImage.TYPE_INT_ARGB_PRE);Graphics2D g=portrait.createGraphics();g.translate(ax-40,ay-76);g.setRenderingHint(RenderingHints.KEY_INTERPOLATION,RenderingHints.VALUE_INTERPOLATION_BICUBIC);
            for(Track tr:rig){draw(g,at(tr,idle[0]),null);}
            if(split){for(String layer:new String[]{"head_idle","splitpea_idle"}){int[] range=markerRange(rig,layer);for(Track tr:rig){draw(g,at(tr,range[0]),null);}}}
            g.dispose();String prefix=scared?"scaredy":split?"split":"plantern";ImageIO.write(portrait,"png",output.resolve(prefix+"-portrait.png").toFile());
            // 原种子袋第三幅为常规绿色纸袋；原完整卡片存在时由资源导入步骤优先保留。
            BufferedImage frame=ImageIO.read(Path.of("resources/graphics/Bowling/seeds.png").toFile()),card=new BufferedImage(256,356,BufferedImage.TYPE_INT_ARGB_PRE);g=card.createGraphics();g.scale(4,4);g.setRenderingHint(RenderingHints.KEY_INTERPOLATION,RenderingHints.VALUE_INTERPOLATION_BICUBIC);g.drawImage(frame,0,0,64,89,100,0,150,70,null);
            Rectangle bounds=opaqueBounds(portrait);double scale=Math.min(54.0/bounds.width,55.0/bounds.height);int w=(int)Math.round(bounds.width*scale),h=(int)Math.round(bounds.height*scale);g.drawImage(portrait,32-w/2,67-h,32-w/2+w,67,bounds.x,bounds.y,bounds.x+bounds.width,bounds.y+bounds.height,null);
            String cost=split?"125":"25";g.setFont(new Font("Dialog",Font.BOLD,15));g.setColor(new Color(37,35,24));g.drawString(cost,(64-g.getFontMetrics().stringWidth(cost))/2,83);g.dispose();ImageIO.write(card,"png",output.resolve(prefix+"-card.png").toFile());
        }
        Path glowFile=output.resolve("shine.png");if(Files.isRegularFile(glowFile)){
            BufferedImage texture=ImageIO.read(glowFile.toFile()),atlas=new BufferedImage(width*8,height*8,BufferedImage.TYPE_INT_ARGB_PRE);Graphics2D sheet=atlas.createGraphics();
            for(int i=0;i<64;i++){double t=i/64.0;for(int j=0;j<6;j++){Graphics2D g=(Graphics2D)sheet.create();g.translate(i%8*width+ax,i/8*height+ay-36);g.clipRect(-ax,-ay+36,width,height);g.setComposite(AlphaComposite.SrcOver.derive((float)(.14+.02*Math.sin(t*Math.PI*2))));g.rotate(j*Math.PI/3+(j%2==0?1:-1)*t*Math.PI*2/3);g.setRenderingHint(RenderingHints.KEY_INTERPOLATION,RenderingHints.VALUE_INTERPOLATION_BICUBIC);g.drawImage(texture,-64,-64,128,128,null);g.dispose();}}
            sheet.dispose();ImageIO.write(atlas,"png",output.resolve("plantern-glow.png").toFile());data.setProperty("plantern-glow.seconds","6");
        }
        try(var writer=Files.newBufferedWriter(output.resolve("motion.properties"))){data.store(writer,"Original three plant rigs; fixed 40,76 root; 64 frames/8 columns/180x220, anchor 90,175; native mouth and attachment transforms");}
    }
    private Pose survivalPlantPose(Track tr,int[] range,double time,double fps,boolean burst){
        double frame=range[0]+Math.min(range[1]-range[0],Math.max(0,time-(burst && time>=.25?.25:0))*fps);Pose p=at(tr,frame);
        if(!burst || time<.25 || time>=.45){return p;}
        Pose a=at(tr,Math.min(range[1],range[0]+.25*fps));double t=(time-.25)/.2;
        return new Pose(a.x+(p.x-a.x)*t,a.y+(p.y-a.y)*t,a.kx+(p.kx-a.kx)*t,a.ky+(p.ky-a.ky)*t,a.sx+(p.sx-a.sx)*t,a.sy+(p.sy-a.sy)*t,a.alpha+(p.alpha-a.alpha)*t,p.show,p.image);
    }
    private static Rectangle opaqueBounds(BufferedImage image){int left=image.getWidth(),top=image.getHeight(),right=0,bottom=0;for(int y=0;y<image.getHeight();y++){for(int x=0;x<image.getWidth();x++){if((image.getRGB(x,y)>>>24)>16){left=Math.min(left,x);top=Math.min(top,y);right=Math.max(right,x+1);bottom=Math.max(bottom,y+1);}}}return new Rectangle(left,top,Math.max(1,right-left),Math.max(1,bottom-top));}
    /** 原三线射手是身体加三个独立头部。分别烘焙，发射时身体仍继续待机摆动。 */
    private void bakePlantPolish(Path extra)throws Exception{
        loadParts(extra);loadParts(Path.of("tools/size-reference"));
        List<Track> cherry=read(Path.of("tools/size-reference/CherryBomb.reanim"));
        for(String action:new String[]{"idle","explode"}){
            int[] range=markerRange(cherry,action);
            BufferedImage atlas=new BufferedImage(160*8,160*8,BufferedImage.TYPE_INT_ARGB_PRE);
            Graphics2D sheet=atlas.createGraphics();
            for(int i=0;i<64;i++){
                Graphics2D g=(Graphics2D)sheet.create();g.translate(i%8*160+80,i/8*160+140);
                g.clipRect(-80,-140,160,160);g.translate(-42,-65);
                g.setRenderingHint(RenderingHints.KEY_INTERPOLATION,RenderingHints.VALUE_INTERPOLATION_BILINEAR);
                for(Track tr:cherry){draw(g,at(tr,range[0]+(range[1]-range[0])*i/63.0),null);}g.dispose();
            }
            sheet.dispose();ImageIO.write(atlas,"png",output.resolve("cherry-"+action+".png").toFile());
        }
        List<Track> triple=read(extra.resolve("ThreePeater.reanim"));int[] bodyRange=markerRange(triple,"idle");
        Properties data=new Properties();data.setProperty("count","64");data.setProperty("period","1.5");
        for(int head=0;head<=3;head++){
            for(String action:head==0?new String[]{"idle"}:new String[]{"idle","shooting"}){
                int[] range=head==0?bodyRange:markerRange(triple,action.equals("idle")?"head_idle"+head:"shooting"+head);
                BufferedImage atlas=new BufferedImage(160*8,180*8,BufferedImage.TYPE_INT_ARGB_PRE);
                Graphics2D sheet=atlas.createGraphics();
                for(int i=0;i<64;i++){
                    double frame=range[0]+(range[1]-range[0])*i/(action.equals("idle")?64.0:63.0);
                    Graphics2D g=(Graphics2D)sheet.create();g.translate(i%8*160+80,i/8*180+165);
                    g.clipRect(-80,-165,160,180);g.translate(-40,-76);
                    g.setRenderingHint(RenderingHints.KEY_INTERPOLATION,RenderingHints.VALUE_INTERPOLATION_BILINEAR);
                    for(Track tr:triple){draw(g,at(tr,frame),null);}g.dispose();
                    if(head>0 && action.equals("shooting")){
                        Pose p=at(track(triple,"ThreePeater_mouth"+head),frame);BufferedImage mouth=images.get(p.image);
                        var tip=p.matrix().transform(new java.awt.geom.Point2D.Double(mouth.getWidth()*.88,mouth.getHeight()*.5),null);
                        data.setProperty("mouth."+head+"."+i,tip.getX()+","+tip.getY());
                    }
                }
                sheet.dispose();ImageIO.write(atlas,"png",output.resolve("three-"+head+"-"+action+".png").toFile());
            }
            if(head>0){
                Track attachment=track(triple,"anim_head"+head);
                var inverse=at(attachment,bodyRange[0]).matrix().createInverse();
                for(int i=0;i<64;i++){
                    var delta=at(attachment,bodyRange[0]+(bodyRange[1]-bodyRange[0])*i/64.0).matrix();delta.concatenate(inverse);
                    double[] m=new double[6];delta.getMatrix(m);StringJoiner values=new StringJoiner(",");for(double v:m){values.add(Double.toString(v));}
                    data.setProperty("attach."+head+"."+i,values.toString());
                }
            }
        }
        try(var writer=Files.newBufferedWriter(output.resolve("three.properties"))){data.store(writer,"Original ThreePeater head attachments and mouth locations, original pixel units");}
        System.out.println("Baked original cherry idle/explode and three independent shooter heads.");
    }
    private void bakeGroundTraps(Path extra)throws Exception{
        loadParts(extra);List<Track> rig=read(extra.resolve("SpikeRock.reanim"));
        var bounds=heavyBounds(rig,markerRange(rig,"idle")[0],"spikerock");double scale=Math.min(83/bounds.getWidth(),43/bounds.getHeight());
        for(int stage=0;stage<3;stage++){for(String action:new String[]{"idle","attack"}){
            int[] range=markerRange(rig,action);BufferedImage atlas=new BufferedImage(120*8,100*4,BufferedImage.TYPE_INT_ARGB_PRE);Graphics2D canvas=atlas.createGraphics();
            for(int i=0;i<32;i++){
                Graphics2D g=(Graphics2D)canvas.create();g.translate(i%8*120+60,i/8*100+90);g.scale(scale,scale);g.translate(-bounds.getCenterX(),-bounds.getMaxY());
                for(Track tr:rig){if(tr.name.equals("anim_blink") || stage>=1 && tr.name.equals("bigspike3") || stage>=2 && tr.name.equals("bigspike2")){continue;}draw(g,at(tr,range[0]+(range[1]-range[0])*i/31.0),null);}g.dispose();
            }
            canvas.dispose();ImageIO.write(atlas,"png",output.resolve(stage+"-"+action+".png").toFile());
        }}
    }

    private void bakeCactus(Path extra)throws Exception{
        bakeCactusMuzzle(extra);
        loadParts(extra);List<Track> rig=read(extra.resolve("Cactus.reanim"));
        var bounds=heavyBounds(rig,markerRange(rig,"idle")[0],"cactus");double scale=78/bounds.getHeight();
        for(String action:new String[]{"idle","shooting","rise","idlehigh","shootinghigh","lower"}){
            int[] range=markerRange(rig,action);int count=48,w=160,h=220;
            BufferedImage atlas=new BufferedImage(w*8,h*6,BufferedImage.TYPE_INT_ARGB_PRE);Graphics2D canvas=atlas.createGraphics();
            for(int i=0;i<count;i++){
                Graphics2D g=(Graphics2D)canvas.create();g.translate(i%8*w+80,i/8*h+205);g.scale(scale,scale);g.translate(-bounds.getCenterX(),-bounds.getMaxY());
                for(Track tr:rig){if(tr.name.equals("anim_blink")){continue;}draw(g,at(tr,range[0]+(range[1]-range[0])*i/(count-1.0)),null);}
                g.dispose();
            }
            canvas.dispose();ImageIO.write(atlas,"png",output.resolve(action+".png").toFile());System.out.println("Cactus "+action+" "+range[0]+".."+range[1]);
        }
    }

    private void bakeCactusMuzzle(Path extra)throws Exception{
        loadParts(extra);List<Track> rig=read(extra.resolve("Cactus.reanim"));
        var bounds=heavyBounds(rig,markerRange(rig,"idle")[0],"cactus");double scale=78/bounds.getHeight();
        var data=new Properties();
        for(boolean high:new boolean[]{false,true}){
            int[] range=markerRange(rig,high?"shootinghigh":"shooting");
            Pose mouth=at(track(rig,"Cactus_lips"),range[0]+(range[1]-range[0])*.4);BufferedImage part=images.get(mouth.image);
            var point=mouth.matrix().transform(new java.awt.geom.Point2D.Double(part.getWidth()/2.0,part.getHeight()/2.0),null);
            String key=high?"cactus.high":"cactus.low";
            data.setProperty(key+".x",""+(.9*scale*(point.getX()-bounds.getCenterX())));
            data.setProperty(key+".y",""+(35+.9*scale*(point.getY()-bounds.getMaxY())));
        }
        try(var out=Files.newOutputStream(output.resolve("cactus.properties"))){data.store(out,"Original Cactus.reanim lips at the shared .16s release frame, no replacement artwork");}
        System.out.println("Original cactus mouths: "+data);
    }
    private void loadParts(Path directory)throws Exception{
        try(var files=Files.list(directory)){for(Path file:files.filter(p->p.toString().endsWith(".png")).toList()){
            images.put(file.getFileName().toString().replace(".png","").toUpperCase(Locale.ROOT),ImageIO.read(file.toFile()));
        }}
    }
    private void bakeRoofThreats(Path extra)throws Exception{
        loadParts(extra);
        for(String type:new String[]{"squash","umbrella","catapult","bungee"}){
            String file=type.equals("squash")?"Squash":type.equals("umbrella")?"Umbrellaleaf":type.equals("catapult")?"Zombie_catapult":"Zombie_bungi";
            List<Track> rig=read(extra.resolve(file+".reanim"));var bounds=heavyBounds(rig,markerRange(rig,"idle")[0],type);
            boolean plant=type.equals("squash") || type.equals("umbrella");double scale=plant?.82:.76;
            int w=type.equals("umbrella")?320:plant?192:type.equals("catapult")?320:208,h=type.equals("umbrella")?256:plant?192:256,ax=w/2,ay=h-16;
            System.out.println(type+" native "+bounds+", scale "+scale);
            String[] actions=switch(type){case "squash"->new String[]{"idle","lookleft","lookright","jumpup","jumpdown"};case "umbrella"->new String[]{"idle","block"};case "catapult"->new String[]{"walk","idle","shoot","bounce"};default->new String[]{"idle","drop","grab","hold","raise"};};
            if(type.equals("umbrella")){
                // 张开后叶片会越过待机根部。按所有动作的包围盒留白，不能在根部截平叶子。
                java.awt.geom.Rectangle2D all=null;
                for(String action:actions){int[] range=markerRange(rig,action);for(int i=0;i<32;i++){var frameBounds=heavyBounds(rig,range[0]+(range[1]-range[0])*i/31.0,type);all=all==null?frameBounds:all.createUnion(frameBounds);}}
                int left=(int)Math.floor((all.getMinX()-bounds.getCenterX())*scale)-4,top=(int)Math.floor((all.getMinY()-bounds.getMaxY())*scale)-4;
                w=(int)Math.ceil((all.getMaxX()-bounds.getCenterX())*scale)-left+4;h=(int)Math.ceil((all.getMaxY()-bounds.getMaxY())*scale)-top+4;ax=-left;ay=-top;
                System.out.println("Umbrella complete block canvas "+w+"x"+h+" anchor "+ax+","+ay);
            }
            for(String action:actions){int[] range=markerRange(rig,action);int variants=type.equals("catapult")?3:1;
                for(int damage=0;damage<variants;damage++){
                    String name=type+"-"+action+(type.equals("catapult")?"-"+damage:"");
                    BufferedImage atlas=new BufferedImage(w*8,h*4,BufferedImage.TYPE_INT_ARGB_PRE);Graphics2D canvas=atlas.createGraphics();
                    for(int i=0;i<32;i++){
                        double frame=range[0]+(range[1]-range[0])*i/31.0;Graphics2D g=(Graphics2D)canvas.create();g.translate(i%8*w,i/8*h);g.clipRect(0,0,w,h);g.translate(ax,ay);g.scale(scale,scale);g.translate(-bounds.getCenterX(),-bounds.getMaxY());g.setRenderingHint(RenderingHints.KEY_INTERPOLATION,RenderingHints.VALUE_INTERPOLATION_BILINEAR);
                        for(Track tr:rig){String n=tr.name.toLowerCase(Locale.ROOT),override=null;Pose p=at(tr,frame);
                            if(type.equals("catapult")){
                                if(n.startsWith("zombie_catapult_body_overlays")){
                                    if(damage==0 || n.endsWith("2")!=(damage==2)){continue;}
                                    p=new Pose(p.x,p.y,p.kx,p.ky,p.sx,p.sy,p.alpha,0,p.image);
                                }
                                if(damage>0 && n.contains("siding")){override="ZOMBIE_CATAPULT_SIDING_DAMAGE";}
                            }
                            draw(g,p,override);
                            if(!plant && ((type.equals("catapult") && n.equals("zombie_catapult_driver_head")) || type.equals("bungee") && n.equals("anim_head1"))){
                                BufferedImage image=images.get(p.image);if(image!=null){var point=p.matrix().transform(new java.awt.geom.Point2D.Double(image.getWidth()*.4,4),null);metadata.setProperty("head."+type+"-"+action+".count","32");metadata.setProperty("head."+type+"-"+action+"."+i,((point.getX()-bounds.getCenterX())*scale)+","+((point.getY()-bounds.getMaxY())*scale));}
                            }
                        }
                        if(type.equals("catapult") && action.equals("shoot") && i==17 && damage==0){
                            for(Track tr:rig){
                                if(!tr.name.equalsIgnoreCase("Zombie_catapult_pole")){continue;}
                                Pose p=at(tr,frame);
                                BufferedImage image=images.get(p.image);
                                if(image!=null){
                                    // 投掷瞬间，球心在篮筐上沿，使用同一帧的部件变换计算。
                                    var rim=new java.awt.geom.Point2D.Double(image.getWidth()*.84,image.getHeight()*.31);
                                    var point=p.matrix().transform(rim,null);
                                    metadata.setProperty("catapult.launch.x",""+((point.getX()-bounds.getCenterX())*scale));
                                    metadata.setProperty("catapult.launch.y",""+((point.getY()-bounds.getMaxY())*scale));
                                }
                            }
                        }g.dispose();
                    }canvas.dispose();ImageIO.write(atlas,"png",output.resolve(name+".png").toFile());
                    metadata.setProperty(name+".frames","32");metadata.setProperty(name+".width",""+w);metadata.setProperty(name+".height",""+h);metadata.setProperty(name+".anchorX",""+ax);metadata.setProperty(name+".anchorY",""+ay);
                    if(type.equals("bungee")){
                        if(action.equals("grab") || action.equals("raise")){
                            bakeBungeeGrabLayers(name,rig,range,bounds,w,h,ax,ay,scale);
                        }
                        // 原版蹦极烧焦时冻结自己的姿态，不替换成普通僵尸的灰烬骨架。
                        BufferedImage charred=new BufferedImage(atlas.getWidth(),atlas.getHeight(),BufferedImage.TYPE_INT_ARGB_PRE);int[] pixels=atlas.getRGB(0,0,atlas.getWidth(),atlas.getHeight(),null,0,atlas.getWidth());
                        for(int pixel=0;pixel<pixels.length;pixel++){int p=pixels[pixel],gray=4+(int)(((p>>16&255)*.3+(p>>8&255)*.6+(p&255)*.1)*.12);pixels[pixel]=(p&0xff000000)|gray<<16|gray<<8|gray;}
                        charred.setRGB(0,0,atlas.getWidth(),atlas.getHeight(),pixels,0,atlas.getWidth());String burntName=name+"-charred";ImageIO.write(charred,"png",output.resolve(burntName+".png").toFile());
                        for(String property:new String[]{"frames","width","height","anchorX","anchorY"}){metadata.setProperty(burntName+"."+property,metadata.getProperty(name+"."+property));}
                    }
                    if(action.equals("idle") && damage==0){ImageIO.write(atlas.getSubimage(0,0,w,h),"png",output.resolve(type+"-portrait.png").toFile());}
                }
            }
        }
        List<Track> burnt=read(extra.resolve("Zombie_charred_catapult.reanim"));var bounds=heavyBounds(burnt,0,"catapult");int count=burnt.stream().mapToInt(t->t.poses.size()).max().orElse(1),w=320,h=256,ax=160,ay=240;double scale=.76;
        BufferedImage atlas=new BufferedImage(w*8,h*4,BufferedImage.TYPE_INT_ARGB_PRE);Graphics2D canvas=atlas.createGraphics();for(int i=0;i<32;i++){Graphics2D g=(Graphics2D)canvas.create();g.translate(i%8*w,i/8*h);g.clipRect(0,0,w,h);g.translate(ax,ay);g.scale(scale,scale);g.translate(-bounds.getCenterX(),-bounds.getMaxY());for(Track tr:burnt){draw(g,at(tr,(count-1)*i/31.0),null);}g.dispose();}canvas.dispose();ImageIO.write(atlas,"png",output.resolve("catapult-death.png").toFile());
        for(String property:new String[]{"frames","width","height","anchorX","anchorY"}){metadata.setProperty("catapult-death."+property,""+switch(property){case "frames"->32;case "width"->w;case "height"->h;case "anchorX"->ax;default->ay;});}
        for(String[] copy:new String[][]{{"BungeeTarget.png","target.png"},{"BungeeCord.png","cord.png"},{"Zombie_catapult_basketball.png","basketball.png"}}){Files.copy(extra.resolve(copy[0]),output.resolve(copy[1]),StandardCopyOption.REPLACE_EXISTING);}
        try(var out=Files.newOutputStream(output.resolve("roof-threats.properties"))){metadata.store(out,"Original native roof actors, at fixed world scale");}
    }
    private void bakeBungeeGrabLayers(String name,List<Track> rig,int[] range,java.awt.geom.Rectangle2D bounds,
                                      int width,int height,int anchorX,int anchorY,double scale)throws Exception{
        for(boolean front:new boolean[]{false,true}){
            String layer=name+(front?"-hands":"-body");
            var atlas=new BufferedImage(width*8,height*4,BufferedImage.TYPE_INT_ARGB_PRE);
            var g=atlas.createGraphics();
            g.setRenderingHint(RenderingHints.KEY_INTERPOLATION,RenderingHints.VALUE_INTERPOLATION_BILINEAR);
            var frameArtwork=rig.stream().filter(track->isBungeeFrontArm(track.name())==front).toList();
            for(int i=0;i<32;i++){
                var tile=(Graphics2D)g.create(i%8*width,i/8*height,width,height);
                tile.translate(anchorX,anchorY);
                tile.scale(scale,scale);
                tile.translate(-bounds.getCenterX(),-bounds.getMaxY());
                double frame=range[0]+(range[1]-range[0])*i/31.0;
                for(Track track:frameArtwork){draw(tile,at(track,frame),null);}
                tile.dispose();
            }
            g.dispose();
            ImageIO.write(atlas,"png",output.resolve(layer+".png").toFile());
            for(String key:new String[]{"frames","width","height","anchorX","anchorY"}){
                metadata.setProperty(layer+"."+key,metadata.getProperty(name+"."+key));
            }
        }
    }
    private static boolean isBungeeFrontArm(String track){
        String name=track.toLowerCase(Locale.ROOT);
        return (name.startsWith("zombie_bungi_rightarm_") || name.startsWith("zombie_bungi_leftarm_"))
                && (name.endsWith("lower2") || name.endsWith("hand2"));
    }
    private void bakePoolDefense(Path extra)throws Exception{
        loadParts(extra);
        List<Track> tall=read(extra.resolve("Tallnut.reanim"));
        var tallBounds=heavyBounds(tall,markerRange(tall,"idle")[0],"tallnut");
        int[] idle=markerRange(tall,"idle");
        for(int damage=0;damage<3;damage++){
            String name="tallnut-"+damage;int w=160,h=192;BufferedImage atlas=new BufferedImage(w*8,h*4,BufferedImage.TYPE_INT_ARGB_PRE);
            Graphics2D canvas=atlas.createGraphics();
            for(int i=0;i<32;i++){
                Graphics2D g=(Graphics2D)canvas.create();g.translate(i%8*w,i/8*h);g.clipRect(0,0,w,h);g.translate(w/2,h-16);g.scale(.84,.84);g.translate(-tallBounds.getCenterX(),-tallBounds.getMaxY());
                g.setRenderingHint(RenderingHints.KEY_INTERPOLATION,RenderingHints.VALUE_INTERPOLATION_BICUBIC);
                for(Track tr:tall){Pose p=at(tr,idle[0]+(idle[1]-idle[0])*i/31.0);draw(g,p,damage>0 && p.image.equals("TALLNUT_BODY")?"TALLNUT_CRACKED"+damage:null);}g.dispose();
            }canvas.dispose();ImageIO.write(atlas,"png",output.resolve(name+".png").toFile());nightMeta(name,32,w,h,w/2,h-16);
            if(damage==0){ImageIO.write(atlas.getSubimage(0,0,w,h),"png",output.resolve("tallnut-portrait.png").toFile());}
        }
        List<Track> rig=read(extra.resolve("Zombie_dolphinrider.reanim"));
        int[] walk=markerRange(rig,"walk");var bounds=heavyBounds(rig,walk[0],"dolphin");
        Track head=track(rig,"anim_head1");double baseHeadX=at(head,walk[0]).x;
        System.out.println("Tall-nut "+tallBounds+"; Dolphin "+bounds);
        for(String action:new String[]{"idle","walkdolphin","walk","jumpinpool","ride","dolphinjump","eat","swim","death"}){
            int[] range=markerRange(rig,action);double startHeadX=at(head,range[0]).x,endHeadX=at(head,range[1]).x;
            System.out.println(action+" "+Arrays.toString(range)+" headX "+startHeadX+".."+endHeadX+" bounds "+heavyBounds(rig,range[0],"dolphin"));
            for(int lost=0;lost<2;lost++){
                String name="dolphin-"+action+"-"+lost;int w=320,h=300;double scale=.76;
                BufferedImage atlas=new BufferedImage(w*8,h*4,BufferedImage.TYPE_INT_ARGB_PRE);Graphics2D canvas=atlas.createGraphics();
                for(int i=0;i<32;i++){
                    double phase=i/31.0,frame=range[0]+(range[1]-range[0])*phase;
                    double rootX=bounds.getCenterX()+(action.equals("death")?0:startHeadX+(endHeadX-startHeadX)*phase-baseHeadX);
                    Graphics2D g=(Graphics2D)canvas.create();g.translate(i%8*w,i/8*h);g.clipRect(0,0,w,h);g.translate(w/2,h-16);g.scale(scale,scale);g.translate(-rootX,-bounds.getMaxY());
                    g.setRenderingHint(RenderingHints.KEY_INTERPOLATION,RenderingHints.VALUE_INTERPOLATION_BICUBIC);
                    for(Track tr:rig){String n=tr.name.toLowerCase(Locale.ROOT);Pose p=at(tr,frame);String override=null;
                        if(lost==1 && (n.equals("zombie_outerarm_lower") || n.equals("zombie_outerarm_hand"))){continue;}
                        if(lost==1 && n.equals("zombie_dolphinrider_outerarm_upper")){override="ZOMBIE_DOLPHINRIDER_OUTERARM_UPPER2";}
                        draw(g,p,override);
                        if(lost==0 && n.equals("anim_head1")){
                            BufferedImage image=images.get(p.image);if(image!=null){var point=p.matrix().transform(new java.awt.geom.Point2D.Double(image.getWidth()*.35,4),null);metadata.setProperty("head.dolphin-"+action+".count","32");metadata.setProperty("head.dolphin-"+action+"."+i,((point.getX()-rootX)*scale)+","+((point.getY()-bounds.getMaxY())*scale));}
                        }
                    }g.dispose();
                }canvas.dispose();ImageIO.write(atlas,"png",output.resolve(name+".png").toFile());nightMeta(name,32,w,h,w/2,h-16);
                if(action.equals("idle") && lost==0){ImageIO.write(atlas.getSubimage(0,0,w,h),"png",output.resolve("dolphin-portrait.png").toFile());}
            }
        }
        for(String[] copy:new String[][]{{"Zombie_dolphinrider_outerarm_lower.png","dolphin-arm.png"},{"Zombie_dolphinrider_outerarm_hand.png","dolphin-hand.png"}}){Files.copy(extra.resolve(copy[0]),output.resolve(copy[1]),StandardCopyOption.REPLACE_EXISTING);}
        for(String[] copy:new String[][]{{"ExplosionCloud.png","catapult-cloud.png"},{"Zombie_catapult_manhole.png","catapult-manhole.png"},{"Zombie_catapult_pole_damage.png","catapult-pole.png"},{"Zomboss_particles.png","catapult-parts.png"}}){Files.copy(extra.resolve(copy[0]),Path.of("resources/graphics/RoofThreats").resolve(copy[1]),StandardCopyOption.REPLACE_EXISTING);}
        try(var out=Files.newOutputStream(output.resolve("pool-defense.properties"))){metadata.store(out,"Original Tall-nut, Dolphin Rider, fixed roots and head attachments");}
    }
    private void bakeTallZombie(Path extra)throws Exception{
        loadParts(extra);tallNutRig=read(extra.resolve("Tallnut.reanim"));
        for(int stage=0;stage<3;stage++){
            for(boolean eat:new boolean[]{false,true}){String name="tallnut"+stage+(eat?"-eat":"-walk");sheet(name,6,false,stage,eat,"");nightMeta(name,eat?EAT:WALK,W,H+56,107,211);}
            nutIdle("tallnut"+stage+"-idle",6,stage);
        }
        bakeNutShells("tallnut",6);
        stageFrame=markerRange(body,"idle")[0];
        ImageIO.write(render(6,false,0,false,.2,""),"png",output.resolve("portrait.png").toFile());
        stageFrame=Double.NaN;
        try(var out=Files.newOutputStream(output.resolve("tall-zombie.properties"))){metadata.store(out,"Tall-nut head attached to intact native zombie torso, 3 damage stages");}
    }

    private void bakeTitle(Path extra)throws Exception {
        loadParts(extra);
        loadParts(Path.of("tools/reward-reference"));
        Files.copy(extra.resolve("titlescreen.png"),output.resolve("background.png"),StandardCopyOption.REPLACE_EXISTING);
        for(String part:List.of("LoadBar_dirt.png","LoadBar_grass.png","SodRollCap.png")){
            Files.copy(extra.resolve(part),output.resolve(part),StandardCopyOption.REPLACE_EXISTING);
        }
        ImageIO.write(readMasked(extra,"PvZ_Logo"),"png",output.resolve("logo.png").toFile());
        for(String kind:List.of("sprout","zombie")){
            String file=kind.equals("sprout")?"LoadBar_sprout.reanim":"LoadBar_Zombiehead.reanim";
            List<Track> rig=read(extra.resolve(file));
            int[] range=markerRange(rig,kind);
            BufferedImage atlas=new BufferedImage(120*6,104*3,BufferedImage.TYPE_INT_ARGB_PRE);
            Graphics2D g=atlas.createGraphics();
            g.setRenderingHint(RenderingHints.KEY_INTERPOLATION,RenderingHints.VALUE_INTERPOLATION_BILINEAR);
            for(int i=0;i<18;i++){
                Graphics2D frame=(Graphics2D)g.create();
                frame.translate(i%6*120+60,i/6*104+48);
                double pose=range[0]+(range[1]-range[0])*i/17.0;
                for(Track track:rig){draw(frame,at(track,pose),null);}
                frame.dispose();
            }
            g.dispose();
            ImageIO.write(atlas,"png",output.resolve(kind+".png").toFile());
        }
    }
    private static BufferedImage readMasked(Path source,String name)throws Exception {
        BufferedImage rgb=ImageIO.read(source.resolve(name+".jpg").toFile());
        BufferedImage mask=ImageIO.read(source.resolve(name+"_.png").toFile());
        BufferedImage result=new BufferedImage(rgb.getWidth(),rgb.getHeight(),BufferedImage.TYPE_INT_ARGB);
        for(int y=0;y<result.getHeight();y++){
            for(int x=0;x<result.getWidth();x++){
                int alpha=mask.getRaster().getSample(x,y,0);
                result.setRGB(x,y,(alpha<<24)|(rgb.getRGB(x,y)&0xffffff));
            }
        }
        return result;
    }
    private void bakeBowling(Path extra)throws Exception {
        loadParts(extra);
        List<Track> rig=read(extra.resolve("Wallnut.reanim"));
        Track ground=track(rig,"_ground"), face=track(rig,"anim_face");
        int first=0;
        while(ground.poses.get(first).show<0){first++;}
        int last=ground.poses.size()-1,count=48,columns=8,width=108,height=108;
        for(boolean red:new boolean[]{false,true}){
            BufferedImage atlas=new BufferedImage(width*columns,height*((count+columns-1)/columns),BufferedImage.TYPE_INT_ARGB_PRE);
            Graphics2D canvas=atlas.createGraphics();
            canvas.setRenderingHint(RenderingHints.KEY_INTERPOLATION,RenderingHints.VALUE_INTERPOLATION_BILINEAR);
            for(int i=0;i<count;i++){
                Graphics2D g=(Graphics2D)canvas.create();
                g.translate(i%columns*width,i/columns*height);
                g.clipRect(0,0,width,height);
                g.translate(12,14);
                draw(g,at(face,first+(last-first)*i/(double)count),null);
                g.dispose();
            }
            canvas.dispose();
            if(red){
                int w=atlas.getWidth(),h=atlas.getHeight();
                int[] data=atlas.getRGB(0,0,w,h,null,0,w);
                for(int i=0;i<data.length;i++){
                    int p=data[i];data[i]=(p&0xffff0000)|((p>>>8&255)*64/255<<8)|(p&255)*64/255;
                }
                atlas.setRGB(0,0,w,h,data,0,w);
            }
            ImageIO.write(atlas,"png",output.resolve(red?"roll-red.png":"roll.png").toFile());
        }
    }
    private void bakeMenuOpening(Path extra)throws Exception {
        loadParts(extra);
        for(String name:List.of("Center","Left","Right")){
            ImageIO.write(readMasked(extra,"SelectorScreen_BG_"+name),"png",output.resolve(name.toLowerCase(Locale.ROOT)+".png").toFile());
        }
        Files.copy(extra.resolve("SelectorScreen_BG.jpg"),output.resolve("sky.jpg"),StandardCopyOption.REPLACE_EXISTING);
        Files.copy(extra.resolve("SelectorScreen_Cloud2.png"),output.resolve("cloud.png"),StandardCopyOption.REPLACE_EXISTING);
        List<Track> rig=read(extra.resolve("Zombie_hand.reanim"));
        int frames=rig.get(0).poses.size(),width=340,height=375,columns=6;
        BufferedImage atlas=new BufferedImage(width*columns,height*((frames+columns-1)/columns),BufferedImage.TYPE_INT_ARGB_PRE);
        Graphics2D canvas=atlas.createGraphics();
        canvas.setRenderingHint(RenderingHints.KEY_INTERPOLATION,RenderingHints.VALUE_INTERPOLATION_BILINEAR);
        for(int i=0;i<frames;i++){
            Graphics2D g=(Graphics2D)canvas.create();
            g.translate(i%columns*width,i/columns*height);
            g.clipRect(0,0,width,height);
            // 原版用 (-70,10) 放置手臂，在 y=560 处由前景泥土遮挡。小石块可越过地表。
            g.translate(-235,-225);
            for(Track track:rig){
                Graphics2D part=(Graphics2D)g.create();
                if(!track.name.toLowerCase(Locale.ROOT).startsWith("rock")){part.clipRect(235,225,width,325);}
                draw(part,at(track,i),null);
                part.dispose();
            }
            g.dispose();
        }
        canvas.dispose();
        System.out.println("Menu hand frames: "+frames);
        ImageIO.write(atlas,"png",output.resolve("hand.png").toFile());
    }
    private void bakeJalapeno(Path extra)throws Exception {
        loadParts(extra);
        List<Track> pepper=read(extra.resolve("Jalapeno.reanim"));
        for(String action:List.of("idle","explode")){
            int[] range=markerRange(pepper,action);
            int frames=range[1]-range[0]+1;
            BufferedImage atlas=new BufferedImage(112*frames,116,BufferedImage.TYPE_INT_ARGB_PRE);
            Graphics2D g=atlas.createGraphics();
            for(int i=0;i<frames;i++){
                Graphics2D cell=(Graphics2D)g.create();
                cell.translate(i*112,0);
                cell.clipRect(0,0,112,116);
                // 保留原动画的落地基准，避免蓄力膨胀时整株漂移。
                for(Track part:pepper){draw(cell,at(part,range[0]+i),null);}
                cell.dispose();
            }
            g.dispose();
            ImageIO.write(atlas,"png",output.resolve(action+".png").toFile());
            if(action.equals("idle")){
                ImageIO.write(atlas.getSubimage(0,0,112,116),"png",output.resolve("portrait.png").toFile());
            }
        }
        Track fire=track(read(extra.resolve("fire.reanim")),"Layer 1");
        BufferedImage atlas=new BufferedImage(104*12,152,BufferedImage.TYPE_INT_ARGB_PRE);
        Graphics2D g=atlas.createGraphics();
        for(int i=0;i<12;i++){
            Graphics2D cell=(Graphics2D)g.create();
            cell.translate(i*104+52,48);
            cell.clipRect(-52,-48,104,152);
            draw(cell,at(fire,i),null);
            cell.dispose();
        }
        g.dispose();
        ImageIO.write(atlas,"png",output.resolve("fire.png").toFile());
    }
    private void bakeImitater(Path extra)throws Exception{
        loadParts(extra);List<Track> rig=read(extra.resolve("Imitater.reanim"));
        var bounds=heavyBounds(rig,markerRange(rig,"idle")[0],"imitater");double scale=.82;
        System.out.println("Imitater native bounds "+bounds);
        for(String action:new String[]{"idle","explode"}){
            int[] range=markerRange(rig,action);int w=144,h=144,ax=72,ay=128;
            BufferedImage atlas=new BufferedImage(w*8,h*4,BufferedImage.TYPE_INT_ARGB_PRE);Graphics2D canvas=atlas.createGraphics();
            for(int i=0;i<32;i++){
                Graphics2D g=(Graphics2D)canvas.create();g.translate(i%8*w,i/8*h);g.clipRect(0,0,w,h);g.translate(ax,ay);g.scale(scale,scale);g.translate(-bounds.getCenterX(),-bounds.getMaxY());
                g.setRenderingHint(RenderingHints.KEY_INTERPOLATION,RenderingHints.VALUE_INTERPOLATION_BILINEAR);
                for(Track track:rig){draw(g,at(track,range[0]+(range[1]-range[0])*i/31.0),null);}g.dispose();
            }canvas.dispose();ImageIO.write(atlas,"png",output.resolve(action+".png").toFile());
            if(action.equals("idle")){ImageIO.write(atlas.getSubimage(0,0,w,h),"png",output.resolve("portrait.png").toFile());}
        }
        Files.copy(extra.resolve("ImitaterClouds.png"),output.resolve("clouds.png"),StandardCopyOption.REPLACE_EXISTING);
        Files.copy(extra.resolve("ImitaterSeed.png"),output.resolve("seed.png"),StandardCopyOption.REPLACE_EXISTING);
    }
    private void bakeSurvivalThirty(Path extra)throws Exception{
        loadParts(Path.of("tools/stage-reference"));
        loadParts(extra);
        for(String type:new String[]{"cattail","balloon","digger"}){
            List<Track> rig=read(extra.resolve(type.equals("cattail")?"Cattail.reanim":"Zombie_"+type+".reanim"));
            boolean plant=type.equals("cattail");var bounds=heavyBounds(rig,markerRange(rig,plant?"idle":"walk")[0],type);
            double scale=(plant?66:116)/bounds.getHeight();
            if(!plant){
                int[] walk=markerRange(rig,"walk");Track ground=track(rig,"_ground");double start=at(ground,walk[0]).x;
                for(int i=0;i<=32;i++){metadata.setProperty(type+".ground."+i,""+(Math.abs(at(ground,walk[0]+(walk[1]-walk[0])*i/32.0).x-start)*scale));}
            }
            String[] actions=plant?new String[]{"idle","shooting"}:type.equals("balloon")?new String[]{"idle","pop","walk","eat","death"}:new String[]{"idle","dig","drill","landing","dizzy","walk","eat","death"};
            for(String action:actions){
                int[] range=markerRange(rig,action);int frames=32,w=plant?144:220,h=plant?144:260,ax=w/2,ay=h-16;
                int helmets=type.equals("digger")?4:1;
                for(int helmet=0;helmet<helmets;helmet++){for(int variant=0;variant<(plant?1:3);variant++){
                    boolean lost=variant==1,arm=variant==2;
                    String name=type+"-"+action+(type.equals("digger")?"-"+helmet:"")+(lost?"-lost":arm?"-arm":"");
                    BufferedImage atlas=new BufferedImage(w*8,h*4,BufferedImage.TYPE_INT_ARGB_PRE);Graphics2D a=atlas.createGraphics();
                    for(int i=0;i<frames;i++){
                        double frame=range[0]+(range[1]-range[0])*i/(frames-1.0);Graphics2D g=(Graphics2D)a.create();
                        g.translate(i%8*w,i/8*h);g.clipRect(0,0,w,h);g.translate(ax,ay);g.scale(scale,scale);g.translate(-bounds.getCenterX(),-bounds.getMaxY());
                        g.setRenderingHint(RenderingHints.KEY_INTERPOLATION,RenderingHints.VALUE_INTERPOLATION_BILINEAR);
                        for(Track tr:rig){
                            String n=tr.name.toLowerCase(Locale.ROOT);boolean lower=n.contains("outerarm_lower") || n.contains("outerarm_hand");
                            if(arm && !lower || !arm && lost && lower || n.contains("hardhat") && helmet==3){continue;}
                            String override=lost && n.contains("outerarm_upper")?type.equals("balloon")?"ZOMBIE_BALLOON_OUTERARM_UPPER2":"ZOMBIE_DIGGER_OUTERARM_UPPER2"
                                    :n.contains("hardhat")?"ZOMBIE_DIGGER_HARDHAT"+(helmet==0?"":helmet+1):null;
                            draw(g,at(tr,frame),override);
                        }
                        if(!plant && variant==0 && helmet==0){
                            Track head=track(rig,"anim_head1");Pose pose=at(head,frame);if(pose.show<0){pose=at(track(rig,"anim_head2"),frame);}
                            BufferedImage image=images.get(pose.image);
                            if(image!=null){var point=pose.matrix().transform(new java.awt.geom.Point2D.Double(image.getWidth()*.38,3),null);
                                metadata.setProperty("head."+type+"-"+action+".count",""+frames);
                                metadata.setProperty("head."+type+"-"+action+"."+i,((point.getX()-bounds.getCenterX())*scale)+","+((point.getY()-bounds.getMaxY())*scale));}
                        }
                        if(plant && action.equals("shooting") && i==20){
                            Pose tip=at(track(rig,"Cattail_spike"),frame);BufferedImage image=images.get(tip.image);
                            if(image!=null){var point=tip.matrix().transform(new java.awt.geom.Point2D.Double(image.getWidth()/2.0,image.getHeight()/2.0),null);
                                metadata.setProperty("cattail.launch.x",""+((point.getX()-bounds.getCenterX())*scale));metadata.setProperty("cattail.launch.y",""+((point.getY()-bounds.getMaxY())*scale));}
                        }g.dispose();
                    }a.dispose();ImageIO.write(atlas,"png",output.resolve(name+".png").toFile());
                    metadata.setProperty(name+".frames",""+frames);metadata.setProperty(name+".width",""+w);metadata.setProperty(name+".height",""+h);metadata.setProperty(name+".anchorX",""+ax);metadata.setProperty(name+".anchorY",""+ay);
                    if(variant==0 && helmet==0 && action.equals("idle")){ImageIO.write(atlas.getSubimage(0,0,w,h),"png",output.resolve(type+"-portrait.png").toFile());}
                }}
                System.out.println(type+" "+action+" "+range[0]+".."+range[1]);
            }
        }
        // 尾巴上的弯刺是骨骼零件，飞行物使用原版独立的水平红色针弹。
        Files.copy(extra.resolve("ProjectileCactus.png"),output.resolve("spike.png"),StandardCopyOption.REPLACE_EXISTING);
        for(String type:new String[]{"balloon","digger"}){Files.copy(extra.resolve("Zombie_"+type+"_head.png"),output.resolve(type+"-head.png"),StandardCopyOption.REPLACE_EXISTING);}
        List<Track> burnt=read(extra.resolve("Zombie_charred_digger.reanim"));int[] range=markerRange(burnt,"crumble");
        var bounds=heavyBounds(burnt,range[0],"digger");double scale=116/bounds.getHeight();int w=220,h=260,ax=110,ay=244;
        BufferedImage atlas=new BufferedImage(w*8,h*4,BufferedImage.TYPE_INT_ARGB_PRE);Graphics2D canvas=atlas.createGraphics();
        for(int i=0;i<32;i++){
            Graphics2D g=(Graphics2D)canvas.create();g.translate(i%8*w,i/8*h);g.clipRect(0,0,w,h);g.translate(ax,ay);g.scale(scale,scale);g.translate(-bounds.getCenterX(),-bounds.getMaxY());
            g.setRenderingHint(RenderingHints.KEY_INTERPOLATION,RenderingHints.VALUE_INTERPOLATION_BILINEAR);double frame=range[0]+(range[1]-range[0])*i/31.0;
            for(Track part:burnt){draw(g,at(part,frame),null);}g.dispose();
        }canvas.dispose();ImageIO.write(atlas,"png",output.resolve("digger-charred.png").toFile());
        metadata.setProperty("digger-charred.frames","32");metadata.setProperty("digger-charred.width",""+w);metadata.setProperty("digger-charred.height",""+h);metadata.setProperty("digger-charred.anchorX",""+ax);metadata.setProperty("digger-charred.anchorY",""+ay);
        try(var file=Files.newOutputStream(output.resolve("survival30.properties"))){metadata.store(file,"Original native animation sheets");}
    }
    private void bakeLadder(Path extra)throws Exception{
        loadParts(extra);List<Track> rig=read(extra.resolve("Zombie_ladder.reanim"));
        var bounds=heavyBounds(rig,markerRange(rig,"walk")[0],"ladder");double scale=116/bounds.getHeight();
        for(String action:new String[]{"idle","ladderwalk","laddereat","placeladder","walk","eat","death"}){
            boolean carrying=action.equals("idle") || action.startsWith("ladder") || action.equals("placeladder");
            int[] range=markerRange(rig,action);int count=32,w=260,h=240,ax=140,ay=224;
            if(action.equals("placeladder")){metadata.setProperty("ladder.place.seconds",""+((range[1]-range[0]+1)/24.0));}
            for(int stage=carrying?0:3;stage<(carrying?3:4);stage++){for(int part=0;part<3;part++){
                String name="ladder-"+action+"-"+stage+(part==1?"-lost":part==2?"-arm":"");
                BufferedImage atlas=new BufferedImage(w*8,h*4,BufferedImage.TYPE_INT_ARGB_PRE);Graphics2D canvas=atlas.createGraphics();
                for(int i=0;i<count;i++){
                    double frame=range[0]+(range[1]-range[0])*i/(count-1.0);Graphics2D g=(Graphics2D)canvas.create();
                    g.translate(i%8*w,i/8*h);g.clipRect(0,0,w,h);g.translate(ax,ay);g.scale(scale,scale);g.translate(-bounds.getCenterX(),-bounds.getMaxY());
                    g.setRenderingHint(RenderingHints.KEY_INTERPOLATION,RenderingHints.VALUE_INTERPOLATION_BILINEAR);
                    for(Track tr:rig){String n=tr.name.toLowerCase(Locale.ROOT);boolean lower=n.contains("outerarm_lower") || n.contains("outerarm_hand");
                        if(part==2 && !lower || part==1 && lower || !carrying && n.equals("zombie_ladder_1")){continue;}
                        Pose pose=at(tr,frame);String override=part==1 && n.contains("outerarm_upper")?"ZOMBIE_LADDER_OUTERARM_UPPER2"
                                :stage>0 && stage<3 && pose.image.equals("ZOMBIE_LADDER_1")?"ZOMBIE_LADDER_1_DAMAGE"+stage:null;
                        draw(g,pose,override);
                    }
                    if(part==0 && stage==(carrying?0:3)){
                        Pose head=at(track(rig,"anim_head1"),frame);if(head.show<0){head=at(track(rig,"anim_head2"),frame);}
                        BufferedImage image=images.get(head.image);if(image!=null){var point=head.matrix().transform(new java.awt.geom.Point2D.Double(image.getWidth()*.38,3),null);
                            metadata.setProperty("head.ladder-"+action+".count",""+count);metadata.setProperty("head.ladder-"+action+"."+i,((point.getX()-bounds.getCenterX())*scale)+","+((point.getY()-bounds.getMaxY())*scale));}
                    }g.dispose();
                }canvas.dispose();ImageIO.write(atlas,"png",output.resolve(name+".png").toFile());
                metadata.setProperty(name+".frames",""+count);metadata.setProperty(name+".width",""+w);metadata.setProperty(name+".height",""+h);metadata.setProperty(name+".anchorX",""+ax);metadata.setProperty(name+".anchorY",""+ay);
                if(action.equals("idle") && stage==0 && part==0){ImageIO.write(atlas.getSubimage(0,0,w,h),"png",output.resolve("portrait.png").toFile());}
            }}
            System.out.println("ladder "+action+" "+range[0]+".."+range[1]);
        }
        for(String action:new String[]{"ladderwalk","walk"}){
            int[] range=markerRange(rig,action);Track ground=track(rig,"_ground");double origin=at(ground,range[0]).x;
            for(int i=0;i<=32;i++){metadata.setProperty((action.equals("walk")?"ladder-walk":"ladder-carry")+".ground."+i,""+(Math.abs(at(ground,range[0]+(range[1]-range[0])*i/32.0).x-origin)*scale));}
        }
        for(int stage=0;stage<3;stage++){Files.copy(extra.resolve("Zombie_ladder_1"+(stage==0?"":"_damage"+stage)+".png"),output.resolve("held"+stage+".png"),StandardCopyOption.REPLACE_EXISTING);}
        Files.copy(extra.resolve("Zombie_ladder_5.png"),output.resolve("placed.png"),StandardCopyOption.REPLACE_EXISTING);
        Files.copy(extra.resolve("ZombieLadderHead.png"),output.resolve("head.png"),StandardCopyOption.REPLACE_EXISTING);
        try(var file=Files.newOutputStream(output.resolve("ladder.properties"))){metadata.store(file,"Original ladder rig, shield stages, grounded gait and attachments");}
    }
    private void bakePool(Path extra)throws Exception {
        loadParts(extra);
        loadParts(Path.of("tools/fifth-reference"));
        int width=144,height=146,columns=8;
        for(String action:new String[]{"walk","swim","eat","waterdeath"}){
            int[] range=markerRange(body,action);
            int count=action.equals("swim")?32:16, rows=count/columns;
            int states=action.equals("waterdeath")?4:10;
            BufferedImage sheet=new BufferedImage(width*columns,height*states*rows,BufferedImage.TYPE_INT_ARGB);
            Graphics2D atlas=sheet.createGraphics();
            for(int index=0;index<states;index++){
                int state=action.equals("waterdeath") && index>=2?index+6:index;
                boolean isFlag=state>=8, lost=state==1 || state==9;
                for(int i=0;i<count;i++){
                    Graphics2D cell=(Graphics2D)atlas.create();
                    cell.translate(i%columns*width,(index*rows+i/columns)*height);cell.clipRect(0,0,width,height);
                    cell.setRenderingHint(RenderingHints.KEY_INTERPOLATION,RenderingHints.VALUE_INTERPOLATION_BILINEAR);
                    cell.translate(50,24);
                    double frame=range[0]+(range[1]-range[0])*i/(double)(action.equals("waterdeath")?count-1:count);
                    for(Track tr:body){
                        String n=tr.name;
                        if(n.equals("anim_cone") && (state<2 || state>4) || n.equals("anim_bucket") && (state<5 || isFlag)){continue;}
                        if((n.equals("Zombie_flaghand") || n.equals("Zombie_innerarm_screendoor")) && !isFlag
                                || n.equals("anim_hair") && state>=2 && !isFlag || isFlag && n.startsWith("anim_innerarm")){continue;}
                        if(isOptional(n) && !n.equals("Zombie_duckytube") && !n.equals("Zombie_whitewater") && !n.equals("anim_bucket")){continue;}
                        if(action.equals("walk") && n.equals("Zombie_whitewater")){continue;}
                        if(action.equals("eat") && (n.startsWith("Zombie_innerleg") || n.startsWith("Zombie_outerleg"))){continue;}
                        if(lost && (n.equals("Zombie_outerarm_lower") || n.equals("Zombie_outerarm_hand"))){continue;}
                        String image=n.equals("anim_cone")?"ZOMBIE_CONE"+(state-1):n.equals("anim_bucket")?"ZOMBIE_BUCKET"+(state-4)
                                :lost && n.equals("Zombie_outerarm_upper")?"ZOMBIE_OUTERARM_UPPER2"
                                :n.equals("Zombie_duckytube") && action.equals("eat")?"ZOMBIE_DUCKYTUBE_INWATER":null;
                        draw(cell,at(tr,frame),image);
                        if(isFlag && n.equals("Zombie_flaghand")){
                            Graphics2D attachment=(Graphics2D)cell.create();
                            AffineTransform transform=at(tr,frame).matrix();
                            transform.concatenate(tr.poses.get(0).matrix().createInverse());
                            attachment.transform(transform);
                            for(Track part:flag){draw(attachment,at(part,i/(double)count*(part.poses.size()-1)),null);}
                            attachment.dispose();
                        }
                    }
                    cell.dispose();
                }
            }
            atlas.dispose();
            ImageIO.write(sheet,"png",output.resolve("duck-"+action+".png").toFile());
        }
        var lily=read(extra.resolve("LilyPad.reanim"));
        var cleaner=read(extra.resolve("PoolCleaner.reanim"));
        bakePoolProp(lily,"idle","lily-idle",12);
        bakePoolProp(cleaner,"land","cleaner-idle",1);
        bakePoolProp(cleaner,"water","cleaner-water",12);
    }
    private void bakePoolProp(List<Track> rig,String action,String name,int frames)throws Exception{
        int[] range=markerRange(rig,action);
        int cell=112,columns=Math.min(6,frames);
        BufferedImage sheet=new BufferedImage(cell*columns,cell*((frames+columns-1)/columns),BufferedImage.TYPE_INT_ARGB);
        Graphics2D atlas=sheet.createGraphics();
        for(int i=0;i<frames;i++){
            Graphics2D g=(Graphics2D)atlas.create();
            g.translate(i%columns*cell,i/columns*cell);g.clipRect(0,0,cell,cell);
            if(name.startsWith("cleaner")){g.translate(0,14);}
            g.setRenderingHint(RenderingHints.KEY_INTERPOLATION,RenderingHints.VALUE_INTERPOLATION_BILINEAR);
            double frame=range[0]+(range[1]-range[0])*i/(double)frames;
            for(Track tr:rig){draw(g,at(tr,frame),null);}
            g.dispose();
        }
        atlas.dispose();
        ImageIO.write(sheet,"png",output.resolve(name+".png").toFile());
    }
    private void bakeFumes(Path extra)throws Exception{
        loadParts(extra);
        String[] rigs={"FumeShroom","GloomShroom","Coffeebean"};
        String[] names={"fume","gloom","coffee"};
        for(int plant=0;plant<rigs.length;plant++){
            List<Track> rig=read(extra.resolve(rigs[plant]+".reanim"));
            var bounds=heavyBounds(rig,markerRange(rig,"idle")[0],names[plant]);
            double scale=(plant==0?70:plant==1?75:34)/bounds.getHeight();
            for(String action:plant==2?new String[]{"idle","crumble"}:new String[]{"idle","shooting","sleep"}){
                int[] range=markerRange(rig,action);
                int count=action.equals("idle") && plant==2?8:48,w=128,h=128,ax=64,ay=112;
                if(plant==0 && action.equals("shooting")){
                    Track tipTrack=track(rig,"DoomShroom_tip");
                    for(int i=0;i<count;i++){
                        double frame=range[0]+(range[1]-range[0])*i/(count-1.0);
                        Pose tip=at(tipTrack,frame);
                        Rectangle pixels=visibleBounds(images.get(tip.image));
                        var mouth=tip.matrix().transform(new java.awt.geom.Point2D.Double(pixels.getCenterX(),pixels.getCenterY()),null);
                        double x=(mouth.getX()-bounds.getCenterX())*scale;
                        double y=(mouth.getY()-bounds.getMaxY())*scale;
                        metadata.setProperty("fume.muzzle."+i,x+","+y);
                    }
                }
                BufferedImage atlas=new BufferedImage(w*8,h*((count+7)/8),BufferedImage.TYPE_INT_ARGB_PRE);
                Graphics2D g=atlas.createGraphics();
                for(int i=0;i<count;i++){
                    Graphics2D cell=(Graphics2D)g.create();
                    if(plant==2){cell.clipRect(i%8*w,i/8*h,w,h);}
                    cell.translate(i%8*w+ax,i/8*h+ay);
                    cell.scale(scale,scale);cell.translate(-bounds.getCenterX(),-bounds.getMaxY());
                    cell.setRenderingHint(RenderingHints.KEY_INTERPOLATION,RenderingHints.VALUE_INTERPOLATION_BILINEAR);
                    for(Track tr:rig){draw(cell,at(tr,range[0]+(range[1]-range[0])*i/(count-1.0)),null);}
                    cell.dispose();
                }
                g.dispose();String name=names[plant]+"-"+action;
                ImageIO.write(atlas,"png",output.resolve(name+".png").toFile());nightMeta(name,count,w,h,ax,ay);
                if(action.equals("idle")){
                    BufferedImage portrait=atlas.getSubimage(0,0,w,h);
                    if(plant==2){
                        // 卡面直接从原始骨骼生成较大的头像，避免放大低分辨率的战斗帧。
                        portrait=new BufferedImage(w,h,BufferedImage.TYPE_INT_ARGB_PRE);
                        Graphics2D card=portrait.createGraphics();
                        card.setRenderingHint(RenderingHints.KEY_INTERPOLATION,RenderingHints.VALUE_INTERPOLATION_BICUBIC);
                        card.translate(w/2.0,h-20);
                        double portraitScale=68/bounds.getHeight();
                        card.scale(portraitScale,portraitScale);
                        card.translate(-bounds.getCenterX(),-bounds.getMaxY());
                        for(Track track:rig){draw(card,at(track,range[0]),null);}
                        card.dispose();
                    }
                    ImageIO.write(portrait,"png",output.resolve(names[plant]+"-portrait.png").toFile());
                }
                System.out.println(name+" "+range[0]+".."+range[1]);
            }
        }
        try(var out=Files.newBufferedWriter(output.resolve("fumes.properties"))){metadata.store(out,"Native fume-shroom, gloom-shroom and coffee bean");}
    }
    private void bakeGraves(Path extra)throws Exception{
        loadParts(extra);
        List<Track> rig=read(extra.resolve("Gravebuster.reanim"));
        int idleStart=markerRange(rig,"idle")[0];
        var bounds=heavyBounds(rig,idleStart,"grave-buster");
        double scale=76/bounds.getWidth();
        for(String action:new String[]{"land","idle"}){
            int[] range=markerRange(rig,action);
            int count=32,w=128,h=144;
            BufferedImage atlas=new BufferedImage(w*8,h*4,BufferedImage.TYPE_INT_ARGB_PRE);
            Graphics2D g=atlas.createGraphics();
            for(int i=0;i<count;i++){
                Graphics2D cell=(Graphics2D)g.create();
                cell.clipRect(i%8*w,i/8*h,w,h);
                cell.translate(i%8*w+64,i/8*h+116);
                cell.scale(scale,scale);
                cell.translate(-bounds.getCenterX(),-bounds.getMaxY());
                cell.setRenderingHint(RenderingHints.KEY_INTERPOLATION,RenderingHints.VALUE_INTERPOLATION_BILINEAR);
                double frame=range[0]+(range[1]-range[0])*i/(count-1.0);
                for(Track track:rig){draw(cell,at(track,frame),null);}
                cell.dispose();
            }
            g.dispose();
            ImageIO.write(atlas,"png",output.resolve("buster-"+action+".png").toFile());
            if(action.equals("idle")){ImageIO.write(atlas.getSubimage(0,0,w,h),"png",output.resolve("buster-portrait.png").toFile());}
            System.out.println("Grave Buster "+action+" "+range[0]+".."+range[1]);
        }
        BufferedImage color=ImageIO.read(extra.resolve("Tombstones.jpg").toFile());
        BufferedImage alpha=ImageIO.read(extra.resolve("Tombstones_.png").toFile());
        BufferedImage stones=new BufferedImage(color.getWidth(),color.getHeight(),BufferedImage.TYPE_INT_ARGB);
        for(int y=0;y<color.getHeight();y++){
            for(int x=0;x<color.getWidth();x++){
                stones.setRGB(x,y,((alpha.getRGB(x,y)&255)<<24)|(color.getRGB(x,y)&0xffffff));
            }
        }
        ImageIO.write(stones,"png",output.resolve("stones.png").toFile());
        Files.copy(extra.resolve("Tombstone_mounds.png"),output.resolve("mounds.png"),StandardCopyOption.REPLACE_EXISTING);
        for(String name:new String[]{"RockSmall.png","dirtsmall.png"}){
            Path image=extra.resolve(name);
            if(Files.exists(image)){Files.copy(image,output.resolve(name),StandardCopyOption.REPLACE_EXISTING);}
        }
    }
    private void bakeNightTwo(Path extra)throws Exception{
        loadParts(extra);List<Track> puff=read(extra.resolve("PuffShroom.reanim"));var plantBounds=heavyBounds(puff,markerRange(puff,"idle")[0],"puff");double ps=43/plantBounds.getHeight();
        for(String action:new String[]{"idle","shooting","sleep"}){
            int[] range=markerRange(puff,action);int count=48,w=120,h=125;BufferedImage atlas=new BufferedImage(w*8,h*6,BufferedImage.TYPE_INT_ARGB_PRE);Graphics2D g=atlas.createGraphics();
            for(int i=0;i<count;i++){Graphics2D cell=(Graphics2D)g.create();cell.translate(i%8*w+60,i/8*h+110);cell.scale(ps,ps);cell.translate(-plantBounds.getCenterX(),-plantBounds.getMaxY());cell.setRenderingHint(RenderingHints.KEY_INTERPOLATION,RenderingHints.VALUE_INTERPOLATION_BILINEAR);for(Track tr:puff){if(tr.name.equals("anim_blink")){continue;}draw(cell,at(tr,range[0]+(range[1]-range[0])*i/(count-1.0)),null);}cell.dispose();}
            g.dispose();String name="puff-"+action;ImageIO.write(atlas,"png",output.resolve(name+".png").toFile());nightMeta(name,count,w,h,60,110);if(action.equals("idle")){ImageIO.write(atlas.getSubimage(0,0,w,h),"png",output.resolve("puff-portrait.png").toFile());}System.out.println(name+" "+range[0]+".."+range[1]);
        }
        int[] shoot=markerRange(puff,"shooting");Pose tip=at(track(puff,"PuffShroom_tip"),shoot[0]+(shoot[1]-shoot[0])*.29/(13.0/35));BufferedImage tipImage=images.get(tip.image);var muzzle=tip.matrix().transform(new java.awt.geom.Point2D.Double(tipImage.getWidth(),tipImage.getHeight()/2.0),null);
        metadata.setProperty("puff.launch.x",""+(.9*(muzzle.getX()-plantBounds.getCenterX())*ps));metadata.setProperty("puff.launch.y",""+(35+.9*(muzzle.getY()-plantBounds.getMaxY())*ps));
        List<Track> rig=read(extra.resolve("Zombie_bobsled.reanim"));var bounds=heavyBounds(rig,markerRange(rig,"idle")[0],"bobsled");double scale=116/bounds.getHeight();
        for(String action:new String[]{"idle","walk","push","jump","eat","death"}){
            gardenSheet(rig,"bobsled",action,false,false,scale,bounds);gardenSheet(rig,"bobsled",action,true,false,scale,bounds);gardenSheet(rig,"bobsled",action,false,true,scale,bounds);
        }
        int[] range=markerRange(rig,"walk");Track ground=track(rig,"_ground");double start=at(ground,range[0]).x;
        for(int i=0;i<=32;i++){metadata.setProperty("bobsled.ground."+i,""+(Math.abs(at(ground,range[0]+(range[1]-range[0])*i/32.0).x-start)*scale));}
        for(String file:new String[]{"Zombie_bobsled1.png","Zombie_bobsled2.png","Zombie_bobsled3.png","Zombie_bobsled4.png","Zombie_bobsled_inside.png","ZombieBobsledHead.png","PuffShroom_puff1.png","PuffShroom_puff2.png"}){Files.copy(extra.resolve(file),output.resolve(file),StandardCopyOption.REPLACE_EXISTING);}
        try(var out=Files.newBufferedWriter(output.resolve("night2.properties"))){metadata.store(out,"Native puff-shroom and four-member bobsled actors");}
    }
    private void bakeNight(Path extra)throws Exception{
        loadParts(extra);List<Track> mushroom=read(extra.resolve("SunShroom.reanim"));
        var adult=heavyBounds(mushroom,markerRange(mushroom,"bigidle")[0],"shroom");
        double scale=64/adult.getHeight();int w=120,h=125,ax=60,ay=110;
        for(String action:new String[]{"idle","sleep","grow","bigidle","bigsleep"}){
            int[] range=markerRange(mushroom,action);int count=action.equals("grow")?48:64;
            BufferedImage atlas=new BufferedImage(w*8,h*((count+7)/8),BufferedImage.TYPE_INT_ARGB_PRE);Graphics2D g=atlas.createGraphics();
            for(int i=0;i<count;i++){Graphics2D cell=(Graphics2D)g.create();cell.translate(i%8*w+ax,i/8*h+ay);cell.scale(scale,scale);cell.translate(-adult.getCenterX(),-adult.getMaxY());cell.setRenderingHint(RenderingHints.KEY_INTERPOLATION,RenderingHints.VALUE_INTERPOLATION_BILINEAR);
                for(Track tr:mushroom){if(tr.name.equals("anim_blink")){continue;}draw(cell,at(tr,range[0]+(range[1]-range[0])*i/(count-1.0)),null);}cell.dispose();
            }g.dispose();String name="shroom-"+action;ImageIO.write(atlas,"png",output.resolve(name+".png").toFile());nightMeta(name,count,w,h,ax,ay);
            if(action.equals("bigidle")){ImageIO.write(atlas.getSubimage(0,0,w,h),"png",output.resolve("shroom-portrait.png").toFile());}
            System.out.println(name+" "+range[0]+".."+range[1]);
        }
        nutRig=read(extra.resolve("Wallnut.reanim"));
        for(int stage=0;stage<3;stage++){for(boolean eat:new boolean[]{false,true}){
            String name="nut"+stage+(eat?"-eat":"-walk");sheet(name,5,false,stage,eat,"");nightMeta(name,eat?EAT:WALK,W,H,107,155);
        }
            nutIdle("nut"+stage+"-idle",5,stage);
        }
        bakeNutShells("nut",5);
        stageFrame=markerRange(body,"idle")[0];
        ImageIO.write(render(5,false,0,false,.2,""),"png",output.resolve("nut-portrait.png").toFile());
        stageFrame=Double.NaN;
        try(var out=Files.newBufferedWriter(output.resolve("night.properties"))){metadata.store(out,"Native sun-shroom and wall-nut-head plant zombie");}
    }
    private void nutIdle(String name,int kind,int stage)throws Exception{
        int height=kind==6?H+56:H;
        BufferedImage atlas=new BufferedImage(W*COLS,height*(WALK/COLS),BufferedImage.TYPE_INT_ARGB_PRE);
        Graphics2D g=atlas.createGraphics();
        int[] range=markerRange(body,"idle");
        for(int i=0;i<WALK;i++){
            double phase=i/(double)WALK;
            stageFrame=range[0]+(range[1]-range[0])*phase;
            g.drawImage(render(kind,false,stage,false,phase,""),i%COLS*W,i/COLS*height,null);
        }
        stageFrame=Double.NaN;
        g.dispose();
        ImageIO.write(atlas,"png",output.resolve(name+".png").toFile());
        nightMeta(name,WALK,W,height,107,height-5);
    }
    private void bakeNutShells(String name,int kind)throws Exception{
        for(boolean eating:new boolean[]{false,true}){
            String key=name+"-drop-"+(eating?"eat":"walk");
            sheet(key,kind,false,2,eating,"nut-head");
            int height=kind==6?H+56:H;
            nightMeta(key,eating?EAT:WALK,W,height,107,height-5);
        }
    }
    private void nightMeta(String name,int frames,int w,int h,int ax,int ay){metadata.setProperty(name+".frames",""+frames);metadata.setProperty(name+".width",""+w);metadata.setProperty(name+".height",""+h);metadata.setProperty(name+".anchorX",""+ax);metadata.setProperty(name+".anchorY",""+ay);}
    private void bakeGarden(Path extra)throws Exception{
        loadParts(Path.of("tools/plant-reference"));loadParts(Path.of("tools/stage-reference"));loadParts(extra);
        // 原花瓣是可染色的白底；金盏花显示金橙色，五官、叶子和黑色轮廓保持原图。
        BufferedImage petals=images.get("MARIGOLD_PETALS");int[] petalPixels=petals.getRGB(0,0,petals.getWidth(),petals.getHeight(),null,0,petals.getWidth());for(int i=0;i<petalPixels.length;i++){int p=petalPixels[i],r=p>>16&255,g=p>>8&255,b=p&255;if((p>>>24)>0 && r>55 && Math.abs(r-g)<35 && Math.abs(g-b)<35){petalPixels[i]=(p&0xff000000)|(r<<16)|((int)(g*.63+15)<<8)|(int)(b*.11+8);}}petals.setRGB(0,0,petals.getWidth(),petals.getHeight(),petalPixels,0,petals.getWidth());
        for(String type:new String[]{"dancer","backup","marigold"}){
            List<Track> rig=read(extra.resolve(type.equals("dancer")?"Zombie_Jackson.reanim":type.equals("backup")?"Zombie_dancer.reanim":"Marigold.reanim"));
            boolean plant=type.equals("marigold");String idle=plant?"idle":"walk";var bounds=heavyBounds(rig,markerRange(rig,idle)[0],type);double scale=(plant?79:116)/bounds.getHeight();
            String[] actions=plant?new String[]{"idle"}:type.equals("dancer")?new String[]{"moonwalk","point","walk","armraise","eat","death"}:new String[]{"walk","armraise","eat","death"};
            for(String action:actions){gardenSheet(rig,type,action,false,false,scale,bounds);if(!plant){gardenSheet(rig,type,action,true,false,scale,bounds);gardenSheet(rig,type,action,false,true,scale,bounds);}}
            if(!plant){int[] range=markerRange(rig,"walk");Track ground=track(rig,"_ground");double start=at(ground,range[0]).x;for(int i=0;i<=32;i++){metadata.setProperty(type+".ground."+i,""+(Math.abs(at(ground,range[0]+(range[1]-range[0])*i/32.0).x-start)*scale));}}
            System.out.println("Garden "+type+" bounds "+bounds);
        }
        try(var out=Files.newBufferedWriter(output.resolve("garden.properties"))){metadata.store(out,"Native marigold/Jackson/backup, independent feet and left-arm states");}
    }
    private void gardenSheet(List<Track> rig,String type,String action,boolean lost,boolean arm,double scale,java.awt.geom.Rectangle2D bounds)throws Exception{
        boolean plant=type.equals("marigold");int w=plant?120:200,h=plant?130:220,ax=w/2,ay=h-15,count=plant?72:48;int[] range=markerRange(rig,action);String name=type+"-"+action+(arm?"-arm":lost?"-lost":"");
        BufferedImage atlas=new BufferedImage(w*8,h*((count+7)/8),BufferedImage.TYPE_INT_ARGB_PRE);Graphics2D g=atlas.createGraphics();
        if(!lost && !arm && !plant){metadata.setProperty("head."+type+"-"+action+".count",""+count);}
        for(int i=0;i<count;i++){
            double frame=range[0]+(range[1]-range[0])*i/(count-1.0);Graphics2D cell=(Graphics2D)g.create();cell.translate(i%8*w,i/8*h);cell.clipRect(0,0,w,h);cell.translate(ax,ay);cell.scale(scale,scale);cell.translate(-bounds.getCenterX(),-bounds.getMaxY());
            cell.setRenderingHint(RenderingHints.KEY_INTERPOLATION,RenderingHints.VALUE_INTERPOLATION_BILINEAR);
            for(Track tr:rig){String n=tr.name.toLowerCase(Locale.ROOT);boolean lower=n.contains("outerarm_lower") || n.contains("outerarm_hand");if(arm && !lower || !arm && lost && lower){continue;}String override=null;
                if(lost && n.contains("outerarm_upper")){override=type.equals("bobsled")?"ZOMBIE_BOBSLED_OUTERARM_UPPER2":type.equals("dancer")?"ZOMBIE_JACKSON_OUTERARM_UPPER2":"ZOMBIE_OUTERARM_UPPER2";}
                draw(cell,at(tr,frame),override);
            }
            if(!lost && !arm && !plant){Pose head=at(track(rig,"anim_head1"),frame);BufferedImage image=images.get(head.image);var point=head.matrix().transform(new java.awt.geom.Point2D.Double(image.getWidth()*.38,3),null);metadata.setProperty("head."+type+"-"+action+"."+i,((point.getX()-bounds.getCenterX())*scale)+","+((point.getY()-bounds.getMaxY())*scale));}
            cell.dispose();
        }g.dispose();ImageIO.write(atlas,"png",output.resolve(name+".png").toFile());metadata.setProperty(name+".frames",""+count);metadata.setProperty(name+".width",""+w);metadata.setProperty(name+".height",""+h);metadata.setProperty(name+".anchorX",""+ax);metadata.setProperty(name+".anchorY",""+ay);
        if(!lost && !arm && action.equals(plant?"idle":"walk")){ImageIO.write(atlas.getSubimage(0,0,w,h),"png",output.resolve(type+"-portrait.png").toFile());}
        System.out.println(name+" native range "+range[0]+".."+range[1]);
    }
    private void bakeFlowerPot(Path extra)throws Exception{
        loadParts(extra);
        List<Track> rig=read(extra.resolve("Pot.reanim"));
        int[] range=markerRange(rig,"idle");
        List<Track> bowl=rig.stream().filter(tr->tr.name.equals("Pot_top") || tr.name.equals("Pot_bottom")).toList();
        var bounds=heavyBounds(bowl,range[0],"flower pot");
        int count=range[1]-range[0]+1,size=96,anchorX=48,anchorY=80;
        double scale=68/bounds.getWidth();
        var atlas=new BufferedImage(size*8,size*((count+7)/8),BufferedImage.TYPE_INT_ARGB_PRE);
        Graphics2D graphics=atlas.createGraphics();
        for(int i=0;i<count;i++){
            Graphics2D frame=(Graphics2D)graphics.create();
            frame.translate(i%8*size,i/8*size);frame.clipRect(0,0,size,size);
            frame.setRenderingHint(RenderingHints.KEY_INTERPOLATION,RenderingHints.VALUE_INTERPOLATION_BILINEAR);
            frame.translate(anchorX,anchorY);frame.scale(scale,scale);
            frame.translate(-bounds.getCenterX(),-bounds.getMaxY());
            for(Track part:rig){draw(frame,at(part,range[0]+i),null);}
            frame.dispose();
        }
        graphics.dispose();
        ImageIO.write(atlas,"png",output.resolve("pot-idle.png").toFile());
        nightMeta("pot-idle",count,size,size,anchorX,anchorY);
        try(var writer=Files.newBufferedWriter(output.resolve("pot.properties"))){metadata.store(writer,"Original flower pot idle track, fixed roof anchor");}
    }
    private void bakePotAttachment(Path extra)throws Exception{
        loadParts(Path.of("resources/graphics/Column"));List<Track> rig=read(extra.resolve("Pot.reanim"));int[] range=markerRange(rig,"idle");
        var bowl=rig.stream().filter(t->t.name.equals("Pot_top") || t.name.equals("Pot_bottom")).toList();var bounds=heavyBounds(bowl,range[0],"pot");
        Pose top=at(track(rig,"Pot_top"),range[0]);BufferedImage part=images.get(top.image);
        var soil=top.matrix().transform(new java.awt.geom.Point2D.Double(part.getWidth()/2.0,part.getHeight()*.48),null);double scale=68/bounds.getWidth();
        var data=new Properties();data.setProperty("pot.soil.native.x",""+soil.getX());data.setProperty("pot.soil.native.y",""+(soil.getY()+26));data.setProperty("pot.scale",""+scale);
        data.setProperty("pot.soil.x",""+((soil.getX()-bounds.getCenterX())*scale));data.setProperty("pot.soil.y",""+(56+(soil.getY()-bounds.getMaxY())*scale));
        try(var out=Files.newOutputStream(output.resolve("pot-attachment.properties"))){data.store(out,"Original Pot.reanim soil attachment, native flower-pot26 offset, existing68px bowl");}System.out.println(data);
    }
    private void bakeMagnet(Path extra)throws Exception{
        loadParts(extra);
        List<Track> rig=read(extra.resolve("Magnetshroom.reanim"));
        var bounds=heavyBounds(rig,markerRange(rig,"idle")[0],"magnet");
        double scale=68/bounds.getHeight();
        int size=112,anchorX=56,anchorY=96;
        for(String action:new String[]{"idle","sleep","shooting","nonactive_idle2"}){
            int[] range=markerRange(rig,action);
            int count=range[1]-range[0]+1;
            var atlas=new BufferedImage(size*8,size*((count+7)/8),BufferedImage.TYPE_INT_ARGB_PRE);
            Graphics2D g=atlas.createGraphics();
            for(int i=0;i<count;i++){
                Graphics2D cell=(Graphics2D)g.create();
                cell.translate(i%8*size,i/8*size);cell.clipRect(0,0,size,size);
                cell.setRenderingHint(RenderingHints.KEY_INTERPOLATION,RenderingHints.VALUE_INTERPOLATION_BILINEAR);
                cell.translate(anchorX,anchorY);cell.scale(scale,scale);
                cell.translate(-bounds.getCenterX(),-bounds.getMaxY());
                for(Track component:rig){draw(cell,at(component,range[0]+i),null);}
                cell.dispose();
            }
            g.dispose();
            String name="magnet-"+action;
            ImageIO.write(atlas,"png",output.resolve(name+".png").toFile());
            if(action.equals("idle")){
                ImageIO.write(atlas.getSubimage(0,0,size,size),"png",output.resolve("magnet-portrait.png").toFile());
            }
            nightMeta(name,count,size,size,anchorX,anchorY);
        }
        try(var writer=Files.newBufferedWriter(output.resolve("magnet.properties"))){metadata.store(writer,"Native Magnet-shroom body and action tracks");}
    }
    private void bakeEmptyJack(Path extra)throws Exception{
        loadParts(Path.of("tools/stage-reference"));loadParts(extra);
        List<Track> rig=read(extra.resolve("Zombie_jackbox.reanim"));
        var bounds=heavyBounds(rig,markerRange(rig,"idle")[0],"jack");
        var empty=rig.stream().filter(t->{
            String name=t.name.toLowerCase(Locale.ROOT);
            return !name.startsWith("zombie_jackbox_box") && !name.startsWith("zombie_jackbox_handle");
        }).toList();
        double scale=118/bounds.getHeight();
        for(String action:new String[]{"walk","eat","death"}){
            for(boolean lost:new boolean[]{false,true}){
                if(lost && action.equals("death")){continue;}
                heavySheet(empty,"jack-empty-"+action+(lost?"-lost":""),action,"jack",
                        0,false,lost,scale,bounds.getCenterX(),bounds.getMaxY());
            }
        }
    }
    private void bakeFifteen(Path extra)throws Exception{
        loadParts(Path.of("tools/stage-reference"));loadParts(extra);
        for(String type:new String[]{"garg","jack","imp"}){
            List<Track> rig=read(extra.resolve(type.equals("garg")?"Zombie_gargantuar.reanim":type.equals("jack")?"Zombie_jackbox.reanim":"Zombie_imp.reanim"));
            int[] idle=markerRange(rig,type.equals("imp")?"walk":"idle");var bounds=heavyBounds(rig,idle[0],type);
            double scale=(type.equals("garg")?160:type.equals("jack")?118:65)/bounds.getHeight(),cx=bounds.getCenterX(),floor=bounds.getMaxY();metadata.setProperty(type+".scale",""+scale);
            String[] actions=type.equals("garg")?new String[]{"idle","walk","smash","throw","death"}:type.equals("jack")?new String[]{"idle","walk","eat","pop","death"}:new String[]{"walk","eat","thrown","land","death"};
            for(String action:actions){
                if(type.equals("garg")){
                    if(action.equals("idle")){heavySheet(rig,"garg-idle",action,type,0,true,false,scale,cx,floor);}
                    else if(action.equals("death")){for(boolean carry:new boolean[]{true,false}){heavySheet(rig,"garg-death-"+(carry?"back":"empty"),action,type,0,carry,false,scale,cx,floor);}}
                    else{for(int damage=0;damage<3;damage++){if(action.equals("throw")){heavySheet(rig,"garg"+damage+"-throw",action,type,damage,true,false,scale,cx,floor);}else{for(boolean carry:new boolean[]{true,false}){heavySheet(rig,"garg"+damage+"-"+action+"-"+(carry?"back":"empty"),action,type,damage,carry,false,scale,cx,floor);}}}}
                }else{
                    heavySheet(rig,type+"-"+action,action,type,0,false,false,scale,cx,floor);
                    if(!action.equals("idle")){heavySheet(rig,type+"-"+action+"-lost",action,type,0,false,true,scale,cx,floor);}
                }
            }
            int[] walk=markerRange(rig,"walk");Track ground=track(rig,"_ground");double start=at(ground,walk[0]).x;
            for(int i=0;i<=32;i++){metadata.setProperty(type+".ground."+i,""+(Math.abs(at(ground,walk[0]+(walk[1]-walk[0])*i/32.0).x-start)*scale));}
            System.out.println("Baked "+type+" resting bounds "+bounds+", scale "+scale);
        }
        List<Track> giant=read(extra.resolve("Zombie_gargantuar.reanim")),imp=read(extra.resolve("Zombie_imp.reanim"));
        var giantBounds=heavyBounds(giant,markerRange(giant,"idle")[0],"garg");var impBounds=heavyBounds(imp,markerRange(imp,"walk")[0],"imp");
        int[] throwRange=markerRange(giant,"throw");Pose parent=at(track(giant,"Zombie_imp_body1"),throwRange[0]+(throwRange[1]-throwRange[0])*.74),child=at(track(imp,"Zombie_imp_body1"),markerRange(imp,"thrown")[0]);
        BufferedImage impBody=images.get(parent.image);var localCenter=new java.awt.geom.Point2D.Double(impBody.getWidth()/2.0,impBody.getHeight()/2.0);var parentCenter=parent.matrix().transform(localCenter,null);var childCenter=child.matrix().transform(localCenter,null);
        double gs=Double.parseDouble(metadata.getProperty("garg.scale")),is=Double.parseDouble(metadata.getProperty("imp.scale"));
        metadata.setProperty("imp.release.x",""+((parentCenter.getX()-giantBounds.getCenterX())*gs-(childCenter.getX()-impBounds.getCenterX())*is));
        metadata.setProperty("imp.release.altitude",""+((childCenter.getY()-impBounds.getMaxY())*is-(parentCenter.getY()-giantBounds.getMaxY())*gs));
        List<Track> charred=read(extra.resolve("Zombie_charred_gargantuar.reanim"));var bounds=heavyBounds(charred,0,"garg");double scale=160/bounds.getHeight();
        for(boolean carry:new boolean[]{true,false}){heavySheet(charred,"garg-charred-"+(carry?"back":"empty"),"charred","garg",0,carry,false,scale,bounds.getCenterX(),bounds.getMaxY());}
        try(var writer=Files.newBufferedWriter(output.resolve("fifteen.properties"))){metadata.store(writer,"Native giant/jack/imp rigs, fixed feet, original ground/head tracks");}
        Files.copy(extra.resolve("Sproing.png"),output.resolve("Sproing.png"),StandardCopyOption.REPLACE_EXISTING);
    }
    private java.awt.geom.Rectangle2D heavyBounds(List<Track> rig,double frame,String type){
        java.awt.geom.Rectangle2D bounds=null;
        for(Track tr:rig){String n=tr.name.toLowerCase(Locale.ROOT);if(type.equals("garg") && (n.contains("trashcan") || n.contains("telephonepole") || n.contains("duckxing") || n.startsWith("zombie_imp") || n.endsWith("_zombie"))){continue;}
            Pose p=at(tr,frame);
            BufferedImage image=images.get(p.image);
            if(p.show<0 || p.alpha<=0 || image==null){continue;}
            // 咖啡豆的头部贴图下方有大块透明留白，按可见像素计算尺寸和落点。
            Rectangle pixels=type.equals("coffee")?visibleBounds(image):new Rectangle(0,0,image.getWidth(),image.getHeight());
            if(pixels.isEmpty()){continue;}
            var rectangle=p.matrix().createTransformedShape(pixels).getBounds2D();
            bounds=bounds==null?rectangle:bounds.createUnion(rectangle);
        }if(bounds==null){throw new IllegalStateException("Empty monster bounds "+type);}return bounds;
    }
    private static Rectangle visibleBounds(BufferedImage image){
        int left=image.getWidth(),top=image.getHeight(),right=-1,bottom=-1;
        for(int y=0;y<image.getHeight();y++){
            for(int x=0;x<image.getWidth();x++){
                if((image.getRGB(x,y)>>>24)>16){
                    left=Math.min(left,x);
                    top=Math.min(top,y);
                    right=Math.max(right,x);
                    bottom=Math.max(bottom,y);
                }
            }
        }
        return new Rectangle(left,top,right-left+1,bottom-top+1);
    }
    private void bakeRedGarg(Path extra)throws Exception{
        loadParts(Path.of("tools/stage-reference"));loadParts(extra);
        List<Track> rig=read(extra.resolve("Zombie_gargantuar.reanim"));
        var bounds=heavyBounds(rig,markerRange(rig,"idle")[0],"garg");
        double scale=160/bounds.getHeight(),cx=bounds.getCenterX(),floor=bounds.getMaxY();
        heavySheet(rig,"red-garg-idle","idle","garg",0,true,false,scale,cx,floor);
        for(boolean carry:new boolean[]{true,false}){
            String suffix=carry?"-back":"-empty";
            heavySheet(rig,"red-garg-death"+suffix,"death","garg",0,carry,false,scale,cx,floor);
            for(int damage=0;damage<3;damage++){
                for(String action:new String[]{"walk","smash"}){
                    heavySheet(rig,"red-garg"+damage+"-"+action+suffix,action,"garg",damage,carry,false,scale,cx,floor);
                }
            }
        }
        for(int damage=0;damage<3;damage++){heavySheet(rig,"red-garg"+damage+"-throw","throw","garg",damage,true,false,scale,cx,floor);}
        try(var writer=Files.newBufferedWriter(output.resolve("redeye.properties"))){metadata.store(writer,"Original red Gargantuar head, per-frame color overlays");}
    }
    private void bakeVehicleDeaths(Path extra)throws Exception{
        for(boolean ice:new boolean[]{true,false}){
            Path parts=ice?extra:Path.of("tools/roof-threat-reference");loadParts(parts);String type=ice?"zamboni":"catapult";List<Track> rig=read(parts.resolve(ice?"Zombie_zamboni.reanim":"Zombie_catapult.reanim"));
            int[] idle=markerRange(rig,ice?"drive":"idle");java.awt.geom.Rectangle2D bounds=null;
            if(ice){for(int i=0;i<24;i++){double frame=idle[0]+(idle[1]-idle[0])*i/23.0;for(Track tr:rig){Pose p=at(tr,frame);BufferedImage part=images.get(p.image);if(p.show<0 || p.alpha<=0 || part==null){continue;}var box=p.matrix().createTransformedShape(new Rectangle(0,0,part.getWidth(),part.getHeight())).getBounds2D();bounds=bounds==null?box:bounds.createUnion(box);}}}
            else{bounds=heavyBounds(rig,idle[0],type);}
            double scale=ice?.9:.76,cx=bounds.getCenterX(),floor=bounds.getMaxY();
            metadata.setProperty(type+".front.x",""+((bounds.getMinX()+10-cx)*scale));metadata.setProperty(type+".tire.x",""+((bounds.getMinX()+29-cx)*scale));metadata.setProperty(type+".crush.width",""+(40*scale));
            metadata.setProperty(type+".explosion.x",""+((80-cx)*scale));metadata.setProperty(type+".explosion.y",""+((60-floor)*scale));
            for(String action:ice?new String[]{"wheelie1","wheelie2"}:new String[]{"bounce"}){
                int[] range=markerRange(rig,action);int count=40,w=420,h=320,ax=210,ay=290;BufferedImage atlas=new BufferedImage(w*8,h*5,BufferedImage.TYPE_INT_ARGB_PRE);
                for(int i=0;i<count;i++){Graphics2D g=atlas.createGraphics();g.translate(i%8*w,i/8*h);g.clipRect(0,0,w,h);g.translate(ax,ay);g.scale(scale,scale);g.translate(-cx,-floor);g.setRenderingHint(RenderingHints.KEY_INTERPOLATION,RenderingHints.VALUE_INTERPOLATION_BILINEAR);
                    double frame=range[0]+(range[1]-range[0])*i/(count-1.0);
                    for(Track tr:rig){String n=tr.name.toLowerCase(Locale.ROOT),override=null;Pose p=at(tr,frame);
                        if(ice && (n.equals("zombie_zamboni_1") || n.equals("zombie_zamboni_2"))){override=n.toUpperCase(Locale.ROOT)+"_DAMAGE2";}
                        if(!ice){if(n.startsWith("zombie_catapult_body_overlays")){if(!n.endsWith("2")){continue;}p=new Pose(p.x,p.y,p.kx,p.ky,p.sx,p.sy,p.alpha,0,p.image);}if(n.contains("siding")){override="ZOMBIE_CATAPULT_SIDING_DAMAGE";}}
                        draw(g,p,override);
                    }g.dispose();
                }
                String name=type+"-"+action;ImageIO.write(atlas,"png",output.resolve(name+".png").toFile());nightMeta(name,count,w,h,ax,ay);metadata.setProperty(name+".duration",""+((range[1]-range[0]+1)/(action.equals("wheelie2")?10.0:12.0)));
            }
        }
        try(var writer=Files.newBufferedWriter(output.resolve("vehicles.properties"))){metadata.store(writer,"Original wheelie1/wheelie2/bounce and original attack rectangle x10, front tire x29; same living-car anchors");}
    }
    private void bakeSignGarg(Path extra)throws Exception{
        bakeSignGarg(extra,false);
    }
    private void bakeSignGarg(Path extra,boolean red)throws Exception{
        loadParts(Path.of("tools/stage-reference"));loadParts(extra);
        List<Track> rig=read(extra.resolve("Zombie_gargantuar.reanim"));var bounds=heavyBounds(rig,markerRange(rig,"idle")[0],"garg");
        double scale=160/bounds.getHeight(),cx=bounds.getCenterX(),floor=bounds.getMaxY();
        String prefix=red?"red-sign-garg":"sign-garg";
        heavySheet(rig,prefix+"-idle","idle","garg",0,true,false,scale,cx,floor);
        for(boolean carry:new boolean[]{true,false}){
            String suffix=carry?"-back":"-empty";heavySheet(rig,prefix+"-death"+suffix,"death","garg",0,carry,false,scale,cx,floor);
            for(int damage=0;damage<3;damage++){for(String action:new String[]{"walk","smash"}){heavySheet(rig,prefix+damage+"-"+action+suffix,action,"garg",damage,carry,false,scale,cx,floor);}}
        }
        for(int damage=0;damage<3;damage++){heavySheet(rig,prefix+damage+"-throw","throw","garg",damage,true,false,scale,cx,floor);}
        try(var writer=Files.newBufferedWriter(output.resolve(red?"red-sign.properties":"sign.properties"))){metadata.store(writer,"Original duck-crossing sign image override on Gargantuar telephone-pole track; cropped difference patches");}
    }
    private void heavySheet(List<Track> rig,String name,String action,String type,int damage,boolean carry,boolean lost,double scale,double cx,double floor)throws Exception{
        int[] range=action.equals("charred")?new int[]{0,rig.stream().mapToInt(t->t.poses.size()).max().orElseThrow()-1}:markerRange(rig,action);
        int count=action.equals("walk") || action.equals("idle")?48:action.equals("death") || action.equals("charred")?48:36;
        int width=type.equals("garg")?action.equals("death")?320:260:type.equals("jack")?200:140,height=type.equals("garg")?260:type.equals("jack")?190:150,ax=width/2,ay=height-20;
        BufferedImage atlas=new BufferedImage(width*8,height*((count+7)/8),BufferedImage.TYPE_INT_ARGB_PRE);Graphics2D g=atlas.createGraphics();
        boolean red=name.startsWith("red-");
        boolean headExport=!red && !lost && (type.equals("garg")?damage==0 && carry: true) && !action.equals("death") && !action.equals("charred");String headKey="head."+type+"-"+action;
        if(headExport){metadata.setProperty(headKey+".count",""+count);}
        for(int i=0;i<count;i++){
            double phase=i/(double)(count-1),frame=range[0]+(range[1]-range[0])*phase;Graphics2D cell=(Graphics2D)g.create();cell.translate(i%8*width,i/8*height);cell.clipRect(0,0,width,height);cell.translate(ax,ay);cell.scale(scale,scale);cell.translate(-cx,-floor);cell.setRenderingHint(RenderingHints.KEY_INTERPOLATION,RenderingHints.VALUE_INTERPOLATION_BILINEAR);
            for(Track tr:rig){String n=tr.name,lower=n.toLowerCase(Locale.ROOT);String override=null;
                if(type.equals("garg")){
                    if(lower.contains("trashcan") || lower.contains("duckxing") || lower.endsWith("_zombie")){continue;}
                    if((!carry || action.equals("throw") && phase>=.74) && (lower.startsWith("zombie_imp") || lower.endsWith("whiterope") || lower.contains("imphead") || lower.contains("impblink"))){continue;}
                    if(damage>0){if(lower.equals("zombie_gargantua_body1")){override="ZOMBIE_GARGANTUAR_BODY1_"+(damage+1);}if(lower.equals("zombie_gargantuar_outerarm_lower")){override="ZOMBIE_GARGANTUAR_OUTERARM_LOWER2";}}
                    if(damage==2){if(lower.equals("zombie_gargantuar_outerleg_foot")){override="ZOMBIE_GARGANTUAR_FOOT2";}if(n.equals("anim_head1")){override="ZOMBIE_GARGANTUAR_HEAD2";}}
                    if(red && n.equals("anim_head1")){override=damage==2?"ZOMBIE_GARGANTUAR_HEAD2_REDEYE":"ZOMBIE_GARGANTUAR_HEAD_REDEYE";}
                    if(name.contains("sign-") && lower.equals("zombie_gargantuar_telephonepole")){override="ZOMBIE_GARGANTUAR_DUCKXING";}
                }else if(lost){
                    if(type.equals("jack") && lower.equals("zombie_jackbox_outerarm_lower")){override="ZOMBIE_JACKBOX_OUTERARM_LOWER2";}
                    if(type.equals("imp") && lower.equals("zombie_imp_outerarm_lower")){continue;}
                    if(type.equals("imp") && lower.equals("zombie_imp_outerarm_upper")){override="ZOMBIE_IMP_ARM1_BONE";}
                }
                draw(cell,at(tr,frame),override);
            }
            if(headExport){Track head=track(rig,"anim_head1");Pose p=at(head,frame);BufferedImage image=images.get(p.image);if(image==null){image=images.get("ZOMBIE_HEAD");}var point=p.matrix().transform(new java.awt.geom.Point2D.Double(image.getWidth()*.38,3),null);metadata.setProperty(headKey+"."+i,((point.getX()-cx)*scale)+","+((point.getY()-floor)*scale));}
            cell.dispose();
        }g.dispose();
        if(name.equals("red-garg-idle")){ImageIO.write(atlas.getSubimage(0,0,width,height),"png",output.resolve("red-garg-portrait.png").toFile());}
        if(name.equals("sign-garg-idle")){ImageIO.write(atlas.getSubimage(0,0,width,height),"png",output.resolve("sign-garg-portrait.png").toFile());}
        if(name.equals("red-sign-garg-idle")){ImageIO.write(atlas.getSubimage(0,0,width,height),"png",output.resolve("red-sign-garg-portrait.png").toFile());}
        if(red || name.startsWith("sign-")){atlas=redHeadPatch(atlas,name,count,width,height);}
        ImageIO.write(atlas,"png",output.resolve(name+".png").toFile());metadata.setProperty(name+".frames",""+count);metadata.setProperty(name+".width",""+width);metadata.setProperty(name+".height",""+height);metadata.setProperty(name+".anchorX",""+ax);metadata.setProperty(name+".anchorY",""+ay);
        if(name.equals("garg-idle") || name.equals("jack-idle") || name.equals("imp-walk")){ImageIO.write(atlas.getSubimage(0,0,width,height),"png",output.resolve(type+"-portrait.png").toFile());}
    }
    // 只保存原头部与红眼头部有差异的区域，保留原图的半透明边缘。
    private BufferedImage redHeadPatch(BufferedImage red,String name,int count,int cellW,int cellH)throws Exception{
        BufferedImage base=ImageIO.read(output.resolve(name.substring(name.startsWith("red-sign-")?9:name.startsWith("sign-")?5:4)+".png").toFile());
        // 两组先做同样的PNG色彩转换，避免预乘透明边缘的舍入误差被误判为部件变化。
        var encoded=new java.io.ByteArrayOutputStream();
        ImageIO.write(red,"png",encoded);
        red=ImageIO.read(new java.io.ByteArrayInputStream(encoded.toByteArray()));
        int left=cellW,top=cellH,right=0,bottom=0;
        boolean sign=name.contains("sign-");
        Rectangle[] clips=new Rectangle[count];
        for(int i=0;i<count;i++){
            int x=i%8*cellW,y=i/8*cellH;
            int[] original=base.getRGB(x,y,cellW,cellH,null,0,cellW),pixels=red.getRGB(x,y,cellW,cellH,null,0,cellW);
            int frameLeft=cellW,frameTop=cellH,frameRight=0,frameBottom=0;
            for(int p=0;p<pixels.length;p++){
                if(original[p]==pixels[p]){continue;}
                left=Math.min(left,p%cellW);right=Math.max(right,p%cellW+1);
                top=Math.min(top,p/cellW);bottom=Math.max(bottom,p/cellW+1);
                frameLeft=Math.min(frameLeft,p%cellW);frameRight=Math.max(frameRight,p%cellW+1);
                frameTop=Math.min(frameTop,p/cellW);frameBottom=Math.max(frameBottom,p/cellW+1);
            }
            clips[i]=frameRight>frameLeft?new Rectangle(frameLeft,frameTop,frameRight-frameLeft,frameBottom-frameTop):new Rectangle();
            if(sign){Rectangle c=clips[i];metadata.setProperty(name+".clip."+i,c.x+","+c.y+","+c.width+","+c.height);}
        }
        int w=right-left,h=bottom-top;
        metadata.setProperty(name+".patch",left+","+top+","+w+","+h);
        BufferedImage overlay=new BufferedImage(w*8,h*((count+7)/8),BufferedImage.TYPE_INT_ARGB);
        for(int i=0;i<count;i++){
            if(sign){
                // 武器在每帧所占范围不同，只保存该帧发生变化的局部，避免重复存储整个巨人身体。
                Rectangle c=clips[i];if(c.isEmpty()){continue;}
                int[] pixels=red.getRGB(i%8*cellW+c.x,i/8*cellH+c.y,c.width,c.height,null,0,c.width);
                overlay.setRGB(i%8*w+c.x-left,i/8*h+c.y-top,c.width,c.height,pixels,0,c.width);
                continue;
            }
            int[] pixels=red.getRGB(i%8*cellW+left,i/8*cellH+top,w,h,null,0,w);
            overlay.setRGB(i%8*w,i/8*h,w,h,pixels,0,w);
        }
        return overlay;
    }
    private void bakePurple(Path extra)throws Exception{
        for(Path directory:List.of(Path.of("tools/plant-reference"),Path.of("tools/survival10-reference"),Path.of("tools/seventh-reference"),extra)){loadParts(directory);}
        for(String type:new String[]{"winter","cob"}){
            List<Track> rig=read(extra.resolve(type.equals("winter")?"WinterMelon.reanim":"CobCannon.reanim"));boolean cob=type.equals("cob");
            String[] actions=cob?new String[]{"unarmed_idle","charge","idle","shooting"}:new String[]{"idle","shooting"};
            int width=cob?280:220,height=cob?350:180,anchorX=width/2,anchorY=height-15;int[] rest=markerRange(rig,cob?"unarmed_idle":"idle");
            java.awt.geom.Rectangle2D bounds=null;
            for(Track track:rig){Pose p=at(track,rest[0]);BufferedImage image=images.get(p.image);if(p.show<0 || image==null || track.name.toLowerCase(Locale.ROOT).contains("blink")){continue;}
                var rectangle=p.matrix().createTransformedShape(new Rectangle(0,0,image.getWidth(),image.getHeight())).getBounds2D();bounds=bounds==null?rectangle:bounds.createUnion(rectangle);
            }
            if(bounds==null){throw new IllegalStateException("空升级骨骼 "+type);}
            double ox=anchorX-bounds.getCenterX(),oy=anchorY-bounds.getMaxY();
            if(!cob){Track face=track(rig,"anim_face");Pose p=at(face,rest[0]);BufferedImage image=images.get(p.image);if(image!=null){var center=p.matrix().transform(new java.awt.geom.Point2D.Double(image.getWidth()/2.0,image.getHeight()/2.0),null);ox=anchorX-center.getX();}}
            if(!cob){int[] range=markerRange(rig,"shooting");Pose p=at(track(rig,"Melonpult_mellon"),range[0]+(range[1]-range[0])/3.0);BufferedImage part=images.get(p.image);var center=p.matrix().transform(new java.awt.geom.Point2D.Double(part.getWidth()/2.0,part.getHeight()/2.0),null);
                metadata.setProperty("winter.scale","1");metadata.setProperty("winter.launch.x",""+(.9*(ox+center.getX()-anchorX)));metadata.setProperty("winter.launch.y",""+(35+.9*(oy+center.getY()-anchorY)));metadata.setProperty("winter.launch.angle",""+p.kx);
            }
            if(cob){int[] range=markerRange(rig,"shooting");Pose p=at(track(rig,"CobCannon_cob"),range[0]+(range[1]-range[0])*2.06/3.5);BufferedImage part=images.get(p.image);var transform=p.matrix();var center=transform.transform(new java.awt.geom.Point2D.Double(part.getWidth()/2.0,part.getHeight()/2.0),null);
                metadata.setProperty("cob.launch.x",""+(.9*(ox+center.getX()-anchorX)));metadata.setProperty("cob.launch.y",""+(35+.9*(oy+center.getY()-anchorY)));
                metadata.setProperty("cob.launch.width",""+(part.getWidth()*Math.hypot(transform.getScaleX(),transform.getShearY())*.9));metadata.setProperty("cob.launch.height",""+(part.getHeight()*Math.hypot(transform.getScaleY(),transform.getShearX())*.9));metadata.setProperty("cob.launch.angle",""+Math.atan2(transform.getShearY(),transform.getScaleX()));
            }
            for(String action:actions){int[] range=markerRange(rig,action);int count=action.contains("idle")?96:72;
                BufferedImage atlas=new BufferedImage(width*8,height*((count+7)/8),BufferedImage.TYPE_INT_ARGB_PRE);Graphics2D g=atlas.createGraphics();
                for(int i=0;i<count;i++){Graphics2D cell=(Graphics2D)g.create();cell.translate(i%8*width,i/8*height);cell.clipRect(0,0,width,height);cell.translate(ox,oy);cell.setRenderingHint(RenderingHints.KEY_INTERPOLATION,RenderingHints.VALUE_INTERPOLATION_BILINEAR);
                    double f=range[0]+(range[1]-range[0])*i/(count-1.0);
                    for(Track tr:rig){if(tr.name.toLowerCase(Locale.ROOT).contains("blink") || !cob && action.equals("shooting") && i>=count/3 && tr.name.equals("Melonpult_mellon") || cob && action.equals("shooting") && tr.name.equals("CobCannon_cob") && i>=(int)(count*2.06/3.5)){continue;}draw(cell,at(tr,f),null);}
                    cell.dispose();
                }g.dispose();String name=type+"-"+action;ImageIO.write(atlas,"png",output.resolve(name+".png").toFile());metadata.setProperty(name+".frames",""+count);metadata.setProperty(name+".width",""+width);metadata.setProperty(name+".height",""+height);
                if(action.equals("idle")){ImageIO.write(atlas.getSubimage(0,0,width,height),"png",output.resolve(type+"-portrait.png").toFile());}
            }System.out.println("Baked "+type+" native resting bounds "+bounds);
        }
        for(String key:new String[]{"ZOMBIE_HEAD","ZOMBIE_PAPER_HEAD_LOOK","ZOMBIE_PAPER_MADHEAD"}){BufferedImage image=images.get(key);if(image!=null){images.put("RED_"+key,redEyes(image));}}
        List<Track> paper=read(Path.of("tools/seventh-reference/Zombie_paper.reanim"));
        for(int state=0;state<6;state++){for(String action:new String[]{"walk","eat"}){specialSheet(paper,"redpaper"+state+"-"+action,state>=3?action+"_nopaper":action,state,"redpaper");}}
        for(String action:new String[]{"idle","death","gasp"}){specialSheet(paper,"redpaper-"+action,action,action.equals("idle")?0:3,"redpaper");if(!action.equals("idle")){specialSheet(paper,"redpaper-"+action+"-lost",action,4,"redpaper");}}
        ImageIO.write(redEyes(ImageIO.read(Path.of("resources/graphics/Actors7/paper-head.png").toFile())),"png",output.resolve("redpaper-head.png").toFile());
        try(var writer=Files.newBufferedWriter(output.resolve("purple.properties"))){metadata.store(writer,"Original purple upgrade rigs and user-defined red-eyed enlarged newspaper variant");}
        for(String name:new String[]{"WinterMelon_projectile","WinterMelon_particles","CobCannon_cob","CobCannon_popcorn","CobCannon_target","CobCannon_target_shadow","SeedChooser_Button_Glow","SeedChooser_Button_Disabled","BlastMark"}){Files.copy(extra.resolve(name+".png"),output.resolve(name+".png"),StandardCopyOption.REPLACE_EXISTING);}
    }
    private static BufferedImage redEyes(BufferedImage source){
        BufferedImage image=new BufferedImage(source.getWidth(),source.getHeight(),BufferedImage.TYPE_INT_ARGB);int w=image.getWidth(),h=image.getHeight();Graphics2D g=image.createGraphics();g.drawImage(source,0,0,null);g.setRenderingHint(RenderingHints.KEY_ANTIALIASING,RenderingHints.VALUE_ANTIALIAS_ON);
        int alreadyRed=0;for(int y=(int)(h*.18);y<h*.67;y++){for(int x=0;x<w;x++){int p=source.getRGB(x,y);if((p>>>24)>100 && (p>>16&255)>180 && (p>>8&255)<110 && (p&255)<140){alreadyRed++;}}}
        // 保留白色眼球和原生愤怒眼睛，只让普通头部的瞳孔发红，不涂红整只眼球。
        if(alreadyRed<3){for(double[] eye:new double[][]{{.14,.56,.036},{.62,.52,.045}}){double cx=w*eye[0],cy=h*eye[1],radius=w*eye[2];g.setColor(new Color(222,45,38));g.fill(new java.awt.geom.Ellipse2D.Double(cx-radius,cy-radius,radius*2,radius*2));g.setColor(new Color(93,13,16));g.fill(new java.awt.geom.Ellipse2D.Double(cx-.6,cy-.6,1.2,1.2));}}
        g.dispose();return image;
    }
    private void bakeSurvivalTen(Path extra)throws Exception{
        Properties attachments=new Properties();
        for(Path directory:List.of(extra,Path.of("tools/plant-reference"))){
            try(var files=Files.list(directory)){for(Path p:files.filter(p->p.toString().endsWith(".png")).toList()){
                images.put(p.getFileName().toString().replace(".png","").toUpperCase(Locale.ROOT),ImageIO.read(p.toFile()));
            }}
        }
        for(String type:new String[]{"corn","melon","zamboni"}){
            List<Track> rig=read(extra.resolve(type.equals("corn")?"Cornpult.reanim":type.equals("melon")?"Melonpult.reanim":"Zombie_zamboni.reanim"));
            String[] actions=type.equals("zamboni")?new String[]{"drive"}:new String[]{"idle","shooting"};
            java.awt.geom.Rectangle2D bounds=null;
            for(String action:actions){int[] range=markerRange(rig,action);
                for(int i=0;i<24;i++){double f=range[0]+(range[1]-range[0])*i/23.0;
                    for(Track tr:rig){Pose p=at(tr,f);BufferedImage image=images.get(p.image);if(p.show<0 || p.alpha<=0 || image==null){continue;}
                        var r=p.matrix().createTransformedShape(new Rectangle(0,0,image.getWidth(),image.getHeight())).getBounds2D();
                        if(bounds==null){bounds=r;}else{bounds= bounds.createUnion(r);}
                    }
                }
            }
            if(bounds==null){throw new IllegalStateException("空骨骼 "+type);}
            int width=type.equals("zamboni")?300:220,height=type.equals("zamboni")?200:180,anchorX=width/2,anchorY=height-15;
            double originX=anchorX-bounds.getCenterX(),originY=anchorY-bounds.getMaxY();
            if(!type.equals("zamboni")){
                String imageName=type.equals("corn")?"CORNPULT_BODY":"MELONPULT_BODY";
                Pose face=rig.stream().flatMap(t->t.poses.stream()).filter(p->p.image.equals(imageName) && p.show>=0).findFirst().orElseThrow();
                BufferedImage faceImage=images.get(imageName);
                var torso=face.matrix().createTransformedShape(new Rectangle(0,0,faceImage.getWidth(),faceImage.getHeight())).getBounds2D();
                // 以植株本体居中，不能把向左伸出的篮子/抛投范围也算进中心。
                originX=anchorX-torso.getCenterX();
                double scale=type.equals("corn")?.92:.96;attachments.setProperty(type+".scale",""+scale);
                int[] shoot=markerRange(rig,"shooting");double releaseFrame=shoot[0]+(shoot[1]-shoot[0])/3.0;
                for(String item:type.equals("corn")?new String[]{"kernel","butter"}:new String[]{"melon"}){
                    String trackName=item.equals("melon")?"Melonpult_mellon":item.equals("butter")?"Cornpult_butter":"Cornpult_kernal";
                    Track weapon=track(rig,trackName);Pose p=at(weapon,releaseFrame);
                    if(p.image.isEmpty()){p=weapon.poses.stream().filter(v->!v.image.isEmpty()).findFirst().orElseThrow();}
                    BufferedImage part=images.get(p.image);var center=p.matrix().transform(new java.awt.geom.Point2D.Double(part.getWidth()/2.0,part.getHeight()/2.0),null);
                    attachments.setProperty(item+".launch.x",""+(.9*scale*(originX+center.getX()-anchorX)));
                    attachments.setProperty(item+".launch.y",""+(35+.9*scale*(originY+center.getY()-anchorY)));
                    attachments.setProperty(item+".launch.angle",""+p.kx);
                }
            }
            for(String action:actions){for(int variant=0;variant<(type.equals("zamboni")?3:type.equals("corn") && action.equals("shooting")?2:1);variant++){
                String name=type+"-"+action+(type.equals("zamboni")?variant:variant==1?"-butter":"");int[] range=markerRange(rig,action);int count=type.equals("zamboni")?24:action.equals("idle")?96:60;
                BufferedImage atlas=new BufferedImage(width*8,height*((count+7)/8),BufferedImage.TYPE_INT_ARGB);Graphics2D g=atlas.createGraphics();
                for(int i=0;i<count;i++){
                    Graphics2D cell=(Graphics2D)g.create();cell.translate(i%8*width,i/8*height);cell.clipRect(0,0,width,height);cell.translate(originX,originY);
                    cell.setRenderingHint(RenderingHints.KEY_INTERPOLATION,RenderingHints.VALUE_INTERPOLATION_BILINEAR);double f=range[0]+(range[1]-range[0])*i/(count-1.0);boolean released=action.equals("shooting") && i>=count/3;
                    for(Track tr:rig){String n=tr.name.toLowerCase(Locale.ROOT),override=null;
                        Pose pose=at(tr,f);
                        if(type.equals("corn")){
                            if(n.contains("kernal") && (variant==1 || released)){continue;}
                            if(n.contains("butter")){
                                if(variant!=1 || released){continue;}
                                if(pose.image.isEmpty()){pose=tr.poses.stream().filter(p->!p.image.isEmpty()).findFirst().orElseThrow();}
                                pose=new Pose(pose.x,pose.y,pose.kx,pose.ky,pose.sx,pose.sy,1,0,pose.image);
                            }
                        }
                        if(type.equals("melon") && n.contains("mellon") && released){continue;}
                        if(type.equals("zamboni") && variant>0 && (n.equals("zombie_zamboni_1") || n.equals("zombie_zamboni_2"))){override=n.toUpperCase(Locale.ROOT)+"_DAMAGE"+variant;}
                        draw(cell,pose,override);
                    }cell.dispose();
                }g.dispose();ImageIO.write(atlas,"png",output.resolve(name+".png").toFile());
                metadata.setProperty(name+".frames",""+count);metadata.setProperty(name+".width",""+width);metadata.setProperty(name+".height",""+height);
                if(action.equals("idle")){ImageIO.write(atlas.getSubimage(0,0,width,height),"png",output.resolve(type+"-portrait.png").toFile());}
            }}
            System.out.println("Baked "+type+" original bounds "+bounds);
        }
        try(var writer=Files.newBufferedWriter(output.resolve("survival10.properties"))){metadata.store(writer,"Corn, melon and Zomboni original rigs");}
        exportHead(attachments,body,"normal-walk","anim_head1",44,90,64,62,32,107,155,.92);
        exportHead(attachments,body,"normal-eat","anim_head1",138,177,48,62,32,107,155,.92);
        for(String type:new String[]{"football","paper"}){
            List<Track> rig=read(Path.of("tools/seventh-reference/Zombie_"+type+".reanim"));
            for(String action:type.equals("football")?new String[]{"walk","eat"}:new String[]{"walk","eat","walk_nopaper","eat_nopaper","gasp"}){
                int[] range=markerRange(rig,action);exportHead(attachments,rig,type+"-"+action,action.equals("gasp")?"anim_head_look":"anim_head1",range[0],range[1],action.startsWith("walk")?32:24,65,32,110,155,type.equals("football")?1:.92);
            }
        }
        try(var writer=Files.newBufferedWriter(output.resolve("attachments.properties"))){attachments.store(writer,"Body-centred pults, basket release and original head tracks");}
        Properties football=new Properties();try(var input=Files.newInputStream(Path.of("resources/graphics/Actors7/seventh.properties"))){football.load(input);}
        Properties black=new Properties();
        for(String key:football.stringPropertyNames()){
            if(!key.startsWith("football")){continue;}black.setProperty("black"+key,football.getProperty(key));
            if(key.endsWith(".frames")){String name=key.substring(0,key.length()-7);ImageIO.write(blackKit(ImageIO.read(Path.of("resources/graphics/Actors7/"+name+".png").toFile())),"png",output.resolve("black"+name+".png").toFile());}
        }
        for(String name:new String[]{"football-arm","football-hand","football-head"}){ImageIO.write(blackKit(ImageIO.read(Path.of("resources/graphics/Actors7/"+name+".png").toFile())),"png",output.resolve("black"+name+".png").toFile());}
        ImageIO.write(blackKit(ImageIO.read(Path.of("resources/graphics/Actors7/football-helmet.png").toFile())),"png",output.resolve("blackfootball-helmet.png").toFile());
        try(var writer=Files.newBufferedWriter(output.resolve("blackfootball.properties"))){black.store(writer,"Four-times-health black football, full torso retained");}
    }
    private void exportHead(Properties data,List<Track> rig,String key,String headName,double first,double last,int count,double rootX,double rootY,double anchorX,double anchorY,double scale){
        Track head=track(rig,headName);data.setProperty(key+".count",""+count);
        for(int i=0;i<count;i++){
            Pose p=at(head,first+(last-first)*i/(key.startsWith("normal")?(double)count:count-1.0));if(p.image.isEmpty()){p=head.poses.stream().filter(v->!v.image.isEmpty()).findFirst().orElseThrow();}
            BufferedImage image=images.get(p.image);if(image==null){try{image=ImageIO.read(Path.of("tools/seventh-reference/"+p.image.toLowerCase(Locale.ROOT)+".png").toFile());}catch(Exception ignored){image=images.get("ZOMBIE_HEAD");}}
            var point=p.matrix().transform(new java.awt.geom.Point2D.Double(image.getWidth()*.48,3),null);
            data.setProperty(key+"."+i,(rootX+point.getX()-anchorX)*scale+","+(rootY+point.getY()-anchorY)*scale);
        }
    }
    private static int[] markerRange(List<Track> rig,String action){
        Track marker=track(rig,"anim_"+action);int first=0;while(first<marker.poses.size()-1 && at(marker,first).show<0){first++;}int last=first;
        while(last+1<marker.poses.size() && at(marker,last+1).show>=0){last++;}return new int[]{first,last};
    }
    private static BufferedImage blackKit(BufferedImage image){
        int w=image.getWidth(),h=image.getHeight();int[] data=image.getRGB(0,0,w,h,null,0,w);
        for(int i=0;i<data.length;i++){int p=data[i],r=p>>16&255,g=p>>8&255,b=p&255;
            if((p>>>24)>0 && r>65 && r>g*1.28 && r>b*1.25){int value=(r+g+b)/9;data[i]=(p&0xff000000)|(value<<16)|((value+3)<<8)|(value+9);}
        }BufferedImage result=new BufferedImage(w,h,BufferedImage.TYPE_INT_ARGB);result.setRGB(0,0,w,h,data,0,w);return result;
    }
    private void bakeDeath(Path extra)throws Exception {
        try(var files=Files.list(extra)) {
            for(Path p:files.filter(p->p.toString().endsWith(".png")).toList())
                images.put(p.getFileName().toString().replace(".png","").toUpperCase(Locale.ROOT),ImageIO.read(p.toFile()));
        }
        List<Track> curve=read(extra.resolve("LawnMoweredZombie.reanim"));Track locator=track(curve,"locator");
        Properties motion=new Properties();motion.setProperty("fps","8");
        for(int i=0;i<locator.poses.size();i++) {
            Pose p=at(locator,i);motion.setProperty("frame."+i,p.x+","+p.y+","+p.kx+","+p.ky+","+p.sx+","+p.sy);
        }
        try(var writer=Files.newBufferedWriter(output.resolve("mowed.properties"))){motion.store(writer,"Original LawnMoweredZombie locator");}
        List<Track> puff=read(extra.resolve("Puff.reanim"));Track marker=track(puff,"anim_puff");
        int first=0,last=marker.poses.size()-1;while(first<last && at(marker,first).show<0){first++;}last=first;while(last+1<marker.poses.size() && at(marker,last+1).show>=0){last++;}
        int count=32,width=192,height=192;BufferedImage sheet=new BufferedImage(width*8,height*4,BufferedImage.TYPE_INT_ARGB);Graphics2D atlas=sheet.createGraphics();
        for(int i=0;i<count;i++) {
            Graphics2D g=(Graphics2D)atlas.create();g.translate(i%8*width,i/8*height);g.clipRect(0,0,width,height);
            g.setRenderingHint(RenderingHints.KEY_INTERPOLATION,RenderingHints.VALUE_INTERPOLATION_BILINEAR);
            for(Track tr:puff){if(!tr.name.startsWith("anim_")){draw(g,at(tr,first+(last-first)*i/(double)(count-1)),null);}}g.dispose();
        }
        atlas.dispose();ImageIO.write(sheet,"png",output.resolve("mower-puff.png").toFile());
        BufferedImage droppedFlag=new BufferedImage(W,H,BufferedImage.TYPE_INT_ARGB);Graphics2D fg=droppedFlag.createGraphics();fg.translate(OX,OY);
        for(Track tr:flag){draw(fg,at(tr,0),null);}fg.dispose();ImageIO.write(droppedFlag,"png",output.resolve("flag.png").toFile());
        System.out.println("Baked original 8-frame mower locator and puff frames "+first+".."+last);
    }
    /** 原版地雷的完整地下/出土/待命状态和撑杆街道待机，离线烘焙，不在游戏中解析XML。 */
    private void bakeReward(Path extra)throws Exception {
        try(var files=Files.list(extra)) {
            for(Path p:files.filter(p->p.toString().endsWith(".png")).toList())
                images.put(p.getFileName().toString().replace(".png","").toUpperCase(Locale.ROOT),ImageIO.read(p.toFile()));
        }
        List<Track> mine=read(extra.resolve("PotatoMine.reanim")),pole=read(extra.resolve("Zombie_polevaulter.reanim"));
        for(String name:new String[]{"mine-buried","mine-rise","mine-armed","mine-flash","pole-idle"}) {
            boolean vaulter=name.equals("pole-idle");int width=vaulter?348:96,height=vaulter?218:96,count=name.equals("mine-buried")?1:48;
            BufferedImage atlas=new BufferedImage(width*8,height*((count+7)/8),BufferedImage.TYPE_INT_ARGB);Graphics2D sheet=atlas.createGraphics();
            for(int i=0;i<count;i++) {
                double p=i/(double)Math.max(1,count-1),frame=vaulter?p*14:name.equals("mine-buried")?0:name.equals("mine-rise")?1+p*18:20+p*9;
                Graphics2D g=(Graphics2D)sheet.create();g.translate(i%8*width,i/8*height);g.clipRect(0,0,width,height);g.translate(vaulter?180:12,vaulter?30:8);
                g.setRenderingHint(RenderingHints.KEY_INTERPOLATION,RenderingHints.VALUE_INTERPOLATION_BILINEAR);
                for(Track tr:vaulter?pole:mine) {
                    String n=tr.name;
                    if(!vaulter && (n.equals("anim_blink") || n.equals("anim_mashed")))continue;
                    if(n.equals("anim_glow")) {
                        if(!name.equals("mine-flash"))continue;
                        // 灯的发光单独附在正在摆动的灯泡上，不把整株地雷染红。
                        Pose light=at(track(mine,"anim_light"),frame), glow=at(tr,20);
                        draw(g,new Pose(light.x-7,light.y-7,light.kx,light.ky,glow.sx,glow.sy,1,0,glow.image),null);continue;
                    }
                    draw(g,at(tr,frame),null);
                }
                g.dispose();
            }
            sheet.dispose();ImageIO.write(atlas,"png",output.resolve(name+".png").toFile());
        }
        System.out.println("Baked original potato buried/rise/armed/flash and pole idle atlases.");
    }
    /** 共用骨骼解析器，额外烘焙射手完整待机/发射动作；正常游戏不解析骨骼。 */
    private static void bakePea(Path source,Path output)throws Exception {
        Files.createDirectories(output);
        List<Track> rig=read(source.resolve("PeaShooter.reanim"));
        Map<String,BufferedImage> parts=new HashMap<>();
        try(var files=Files.list(source)) {
            for(Path p:files.filter(p->p.toString().endsWith(".png")).toList())
                parts.put(p.getFileName().toString().replace(".png","").toUpperCase(Locale.ROOT),ImageIO.read(p.toFile()));
        }
        for(boolean shoot:new boolean[]{false,true}) {
            BufferedImage sheet=new BufferedImage(8*96,4*88,BufferedImage.TYPE_INT_ARGB);
            Graphics2D atlas=sheet.createGraphics();
            for(int i=0;i<32;i++) {
                Graphics2D g=(Graphics2D)atlas.create();g.translate(i%8*96,i/8*88);
                g.clipRect(0,0,96,88);g.translate(4,5);
                g.setRenderingHint(RenderingHints.KEY_INTERPOLATION,RenderingHints.VALUE_INTERPOLATION_BILINEAR);
                boolean head=false;
                for(Track tr:rig) {
                    if(tr.name.equals("anim_stem")) { head=true;continue; }
                    if(tr.name.equals("anim_blink") || tr.name.equals("PeaShooter_eyebrow"))continue;
                    Pose pose=at(tr,(head?(shoot?54:29):4)+i/32.0*24);
                    if(pose.show<0 || pose.alpha<=0 || pose.image.isEmpty())continue;
                    BufferedImage part=parts.get(pose.image);
                    if(part==null)throw new IllegalStateException("缺少射手部件: "+pose.image);
                    Graphics2D layer=(Graphics2D)g.create();layer.transform(pose.matrix());
                    layer.setComposite(AlphaComposite.getInstance(AlphaComposite.SRC_OVER,(float)Math.min(1,pose.alpha)));
                    layer.drawImage(part,0,0,null);layer.dispose();
                }
                g.dispose();
            }
            atlas.dispose();ImageIO.write(sheet,"png",output.resolve(shoot?"pea-shoot.png":"pea-idle.png").toFile());
        }
        System.out.println("Baked 2 original peashooter atlases, 32 frames each, 96x88.");
    }
    private static List<Track> read(Path file)throws Exception {
        var factory=DocumentBuilderFactory.newInstance();
        factory.setFeature("http://apache.org/xml/features/disallow-doctype-decl",true);
        var doc=factory.newDocumentBuilder().parse(new InputSource(new StringReader("<root>"+Files.readString(file)+"</root>")));
        List<Track> tracks=new ArrayList<>();
        for(Node node=doc.getDocumentElement().getFirstChild();node!=null;node=node.getNextSibling()) {
            if(!(node instanceof Element track)||!track.getTagName().equals("track"))continue;
            String name=track.getElementsByTagName("name").item(0).getTextContent();
            var poses=new ArrayList<Pose>();
            double x=0,y=0,kx=0,ky=0,sx=1,sy=1,a=1;int f=0;String image="";
            for(Node child=track.getFirstChild();child!=null;child=child.getNextSibling()) {
                if(!(child instanceof Element t)||!t.getTagName().equals("t"))continue;
                for(Node value=t.getFirstChild();value!=null;value=value.getNextSibling()) {
                    if(!(value instanceof Element e))continue;
                    String text=e.getTextContent();
                    switch(e.getTagName()) {
                        case "x"->x=Double.parseDouble(text);case "y"->y=Double.parseDouble(text);
                        case "kx"->kx=Double.parseDouble(text);case "ky"->ky=Double.parseDouble(text);
                        case "sx"->sx=Double.parseDouble(text);case "sy"->sy=Double.parseDouble(text);
                        case "a"->a=Double.parseDouble(text);case "f"->f=Integer.parseInt(text);
                        case "i"->image=text.replace("IMAGE_REANIM_","");default->{ }
                    }
                }
                poses.add(new Pose(x,y,kx,ky,sx,sy,a,f,image));
            }
            tracks.add(new Track(name,poses));
        }
        return tracks;
    }
    private static double lerp(double a,double b,double p){return a+(b-a)*p;}
    private static double angle(double a,double b,double p){double d=(b-a+540)%360-180;return a+d*p;}
    private static Pose at(Track track,double frame) {
        int i=Math.max(0,Math.min(track.poses.size()-1,(int)frame)),j=Math.min(i+1,track.poses.size()-1);
        Pose a=track.poses.get(i),b=track.poses.get(j);double p=frame-i;
        return new Pose(lerp(a.x,b.x,p),lerp(a.y,b.y,p),angle(a.kx,b.kx,p),angle(a.ky,b.ky,p),
                lerp(a.sx,b.sx,p),lerp(a.sy,b.sy,p),lerp(a.alpha,b.alpha,p),a.show,a.image);
    }
    private static Track track(List<Track> tracks,String name){return tracks.stream().filter(t->t.name.equals(name)).findFirst().orElseThrow();}
    private void draw(Graphics2D graphics,Pose pose,String override) {
        if(pose.show<0||pose.alpha<=0)return;
        BufferedImage image=images.get(override==null?pose.image:override);
        if(image==null) { if(!pose.image.isEmpty())throw new IllegalStateException("缺少图片: "+pose.image);return; }
        Graphics2D g=(Graphics2D)graphics.create();
        g.setComposite(AlphaComposite.getInstance(AlphaComposite.SRC_OVER,(float)Math.min(1,pose.alpha)));
        g.transform(pose.matrix());g.drawImage(image,0,0,null);g.dispose();
    }
    private static boolean isOptional(String n) {
        return n.equals("anim_bucket")||n.equals("anim_screendoor")||n.equals("Zombie_duckytube")
                ||n.equals("Zombie_whitewater")||n.equals("anim_tongue")||n.equals("Zombie_mustache")
                ||n.equals("Zombie_innerarm_screendoor_hand")||n.equals("Zombie_outerarm_screendoor");
    }
    /** 新角色继续使用完整原版骨骼，避免GIF独立裁边造成变身和死亡跳位。 */
    private void bakeSeventh(Path extra)throws Exception {
        try(var files=Files.list(extra)){for(Path p:files.filter(p->p.toString().endsWith(".png")).toList()){
            images.put(p.getFileName().toString().replace(".png","").toUpperCase(Locale.ROOT),ImageIO.read(p.toFile()));
        }}
        for(String type:new String[]{"football","paper","chomper"}){
            List<Track> rig=read(extra.resolve(type.equals("football")?"Zombie_football.reanim":type.equals("paper")?"Zombie_paper.reanim":"Chomper.reanim"));
            if(type.equals("chomper")){
                for(String action:new String[]{"idle","bite","chew","swallow"}){specialSheet(rig,type+"-"+action,action,0,type);}
                continue;
            }
            for(int state=0;state<6;state++){
                specialSheet(rig,type+state+"-walk",type.equals("paper")&&state>=3?"walk_nopaper":"walk",state,type);
                specialSheet(rig,type+state+"-eat",type.equals("paper")&&state>=3?"eat_nopaper":"eat",state,type);
            }
            specialSheet(rig,type+"-idle","idle",0,type);
            specialSheet(rig,type+"-death","death",3,type);
            specialSheet(rig,type+"-death-lost","death",4,type);
            if(type.equals("paper")){
                specialSheet(rig,"paper-gasp","gasp",3,type);
                specialSheet(rig,"paper-gasp-lost","gasp",4,type);
            }
        }
        try(var writer=Files.newBufferedWriter(output.resolve("seventh.properties"))){metadata.store(writer,"Native seven-level actors");}
        System.out.println("Baked "+metadata.stringPropertyNames().stream().filter(k->k.endsWith(".frames")).count()+" seventh actor atlases");
    }
    private void specialSheet(List<Track> rig,String name,String action,int state,String type)throws Exception{
        boolean plant=type.equals("chomper"),death=action.equals("death"),paperType=type.endsWith("paper"),red=type.equals("redpaper");
        int first=0,last=type.equals("football")?20:24;
        if(!action.equals("idle")){
            Track marker=track(rig,"anim_"+action);first=0;
            while(first<marker.poses.size()-1 && at(marker,first).show<0){first++;}last=first;
            while(last+1<marker.poses.size() && at(marker,last+1).show>=0){last++;}
        }
        int count=plant?72:death?36:action.startsWith("walk")?32:24,width=plant?160:death?256:200,height=plant?145:death?190:180;
        if(!plant && state==0 && action.equals("walk") || type.equals("paper") && state==3 && action.equals("walk_nopaper")){
            Track ground=track(rig,"_ground");String prefix=type+(action.equals("walk_nopaper")?"-mad":"");double origin=at(ground,first).x;
            for(int i=0;i<=32;i++){metadata.setProperty(prefix+".ground."+i,Double.toString(Math.abs(at(ground,first+(last-first)*i/32.0).x-origin)));}
        }
        BufferedImage atlas=new BufferedImage(width*8,height*((count+7)/8),BufferedImage.TYPE_INT_ARGB);Graphics2D g=atlas.createGraphics();
        for(int i=0;i<count;i++){
            Graphics2D cell=(Graphics2D)g.create();cell.translate(i%8*width,i/8*height);cell.clipRect(0,0,width,height);
            cell.translate(plant?20:65,plant?30:32);cell.setRenderingHint(RenderingHints.KEY_INTERPOLATION,RenderingHints.VALUE_INTERPOLATION_BILINEAR);
            double f=first+(last-first)*i/(double)(count-1);
            for(Track tr:rig){String n=tr.name;String override=null;
                if(n.equals("anim_hair") && type.equals("football") && state<3){continue;}
                if(n.equalsIgnoreCase("zombie_football_helmet")){
                    if(state>=3){continue;}override="ZOMBIE_FOOTBALL_HELMET"+(state==0?"":state+1);
                }
                if(n.equals("Zombie_paper_paper") && state<3){override="ZOMBIE_PAPER_PAPER"+(state+1);}
                if(paperType && action.endsWith("nopaper") && n.equals("anim_head1")){override="ZOMBIE_PAPER_MADHEAD";}
                Pose pose=at(tr,f);
                if(red && (n.equals("anim_head1") || n.equals("anim_head_look"))){String imageKey=override==null?pose.image:override;if(images.containsKey("RED_"+imageKey)){override="RED_"+imageKey;}}
                if(state>=4){
                    // 原版SetupReanimForLostArm同时隐藏前臂和这个手掌轨道；hands2是另一只手，必须保留。
                    if(paperType && n.equals("Zombie_paper_hands")){continue;}
                    if(n.equalsIgnoreCase("zombie_football_leftarm_lower") || n.equalsIgnoreCase("zombie_football_leftarm_hand")
                            || n.equalsIgnoreCase("zombie_football_leftarm_eatinglower") || n.equalsIgnoreCase("zombie_football_leftarm_eatinghand") || n.equals("Zombie_paper_leftarm_lower")){continue;}
                    if(n.equalsIgnoreCase("zombie_football_leftarm_upper")){override="ZOMBIE_FOOTBALL_LEFTARM_UPPER2";}
                    if(n.equals("Zombie_paper_leftarm_upper")){override="ZOMBIE_PAPER_LEFTARM_UPPER2";}
                    // upperbody2/3是原骨骼单独绘制的肩甲部件，不能替换upperbody整件球衣。
                    // 断臂只换断袖并隐藏前臂/手掌；完整躯干、肩甲仍按原轨道绘制。
                }
                if(red && n.equals("Zombie_paper_paper") && state<3 && pose.show>=0){
                    BufferedImage sheet=images.get(override);Graphics2D larger=(Graphics2D)cell.create();larger.transform(pose.matrix());larger.translate(-sheet.getWidth()*.09,-sheet.getHeight()*.06);larger.scale(1.18,1.12);
                    larger.drawImage(sheet,2,3,null);larger.drawImage(sheet,0,0,null);larger.dispose();
                }else{draw(cell,pose,override);}
            }
            cell.dispose();
        }
        g.dispose();ImageIO.write(atlas,"png",output.resolve(name+".png").toFile());
        metadata.setProperty(name+".frames",Integer.toString(count));metadata.setProperty(name+".width",Integer.toString(width));metadata.setProperty(name+".height",Integer.toString(height));
    }
    private BufferedImage render(int kind,boolean lost,int stage,boolean eating,double phase,String part)throws Exception {
        BufferedImage result=new BufferedImage(W,kind==6?H+56:H,BufferedImage.TYPE_INT_ARGB);
        Graphics2D g=result.createGraphics();g.setRenderingHint(RenderingHints.KEY_INTERPOLATION,RenderingHints.VALUE_INTERPOLATION_BILINEAR);
        g.setRenderingHint(RenderingHints.KEY_ANTIALIASING,RenderingHints.VALUE_ANTIALIAS_ON);g.translate(OX,OY+(kind==6?56:0));
        double frame=Double.isNaN(stageFrame)?(eating?138:44)+phase*(eating?39:46):stageFrame;
        for(Track tr:body) {
            String n=tr.name;
            if(part.equals("nut-head") && !n.equals("Zombie_body")){continue;}
            if((kind==5 || kind==6) && (n.startsWith("anim_head") || n.equals("anim_hair") || n.contains("tongue") || n.contains("jaw") || n.contains("tie"))){continue;}
            if(part.equals("arm")&&!n.equals("Zombie_outerarm_lower")&&!n.equals("Zombie_outerarm_hand"))continue;
            if(part.equals("cone")&&!n.equals("anim_cone"))continue;
            if(part.isEmpty()) {
                if(isOptional(n) && !(kind==3 && n.equals("anim_bucket"))
                        && !(kind==4 && (n.equals("anim_screendoor") || n.equals("Zombie_innerarm_screendoor_hand") || n.equals("Zombie_outerarm_screendoor"))))continue;
                if(n.equals("anim_cone")&&kind!=1)continue;
                if(n.equals("anim_hair")&&(kind==1 || kind==3))continue;
                if(n.equals("Zombie_flaghand")&&kind!=2)continue;
                if(n.equals("Zombie_innerarm_screendoor")&&kind!=2 && kind!=4)continue;
                if(kind==2&&n.startsWith("anim_innerarm"))continue;
                if(kind==4 && (n.startsWith("anim_innerarm") || n.equals("Zombie_outerarm_upper") || n.equals("Zombie_outerarm_lower") || n.equals("Zombie_outerarm_hand")))continue;
                if(lost&&(n.equals("Zombie_outerarm_lower")||n.equals("Zombie_outerarm_hand")))continue;
            }
            String override=n.equals("Zombie_outerarm_upper")&&lost?"ZOMBIE_OUTERARM_UPPER2"
                    :n.equals("anim_cone")?"ZOMBIE_CONE"+(stage+1):n.equals("anim_bucket")&&kind==3?"ZOMBIE_BUCKET"+(stage+1)
                    :n.equals("anim_screendoor")&&kind==4?"ZOMBIE_SCREENDOOR"+(stage+1):null;
            if(!part.equals("nut-head")){draw(g,at(tr,frame),override);}
            if((kind==5 || kind==6) && n.equals("Zombie_body")){
                // 附件坐标相对于身体第 0 帧。消去基准矩阵后，头部随每帧的肩颈一起转动。
                Graphics2D head=(Graphics2D)g.create();
                head.transform(at(tr,frame).matrix());
                head.transform(at(tr,0).matrix().createInverse());
                // 原版附件基准，另将头的底沿向肩膀收拢以贴合本图集的身体原点。
                head.translate(kind==6?42:54,kind==6?-3:-5);
                head.rotate(-.2);
                head.scale(-.8,.8);
                List<Track> headRig=kind==6?tallNutRig:nutRig;
                int[] idle=markerRange(headRig,"idle");double f=idle[0]+(idle[1]-idle[0])*phase;
                for(Track nt:headRig){if(nt.name.contains("blink")){continue;}Pose p=at(nt,f);String damaged=stage<=0?null:kind==6 && p.image.equals("TALLNUT_BODY")?"TALLNUT_CRACKED"+stage:kind==5 && nt.name.equals("anim_face")?"WALLNUT_CRACKED"+stage:null;draw(head,p,damaged);}head.dispose();
            }
            if(part.isEmpty()&&kind==2&&n.equals("Zombie_flaghand")) {
                Graphics2D attachment=(Graphics2D)g.create();
                AffineTransform attach=at(tr,frame).matrix();attach.concatenate(tr.poses.get(0).matrix().createInverse());
                attachment.transform(attach);
                for(Track ft:flag) {draw(attachment,at(ft,phase*(ft.poses.size()-1)),lost&&ft.name.equals("Zombie_flag")?"ZOMBIE_FLAG3":null);}
                attachment.dispose();
            }
        }
        g.dispose();return result;
    }
    private void sheet(String name,int kind,boolean lost,int stage,boolean eating,String part)throws Exception {
        int count=eating?EAT:WALK;
        int height=kind==6?H+56:H;
        BufferedImage atlas=new BufferedImage(COLS*W,((count+COLS-1)/COLS)*height,BufferedImage.TYPE_INT_ARGB);
        Graphics2D g=atlas.createGraphics();
        for(int i=0;i<count;i++)g.drawImage(render(kind,lost,stage,eating,i/(double)count,part),i%COLS*W,i/COLS*height,null);
        g.dispose();ImageIO.write(atlas,"png",output.resolve(name+".png").toFile());
        metadata.setProperty(name+".frames",Integer.toString(count));
    }
    private void bakeBucket(Path extra)throws Exception {
        for(int i=1;i<=3;i++){images.put("ZOMBIE_BUCKET"+i,ImageIO.read(extra.resolve("Zombie_bucket"+i+".png").toFile()));}
        for(boolean eating:new boolean[]{false,true}) {
            for(int stage=0;stage<3;stage++){sheet("bucket"+stage+(eating?"-eat":"-walk"),3,false,stage,eating,"");}
            int count=eating?EAT:WALK;BufferedImage atlas=new BufferedImage(W*8,H*((count+7)/8),BufferedImage.TYPE_INT_ARGB);Graphics2D g=atlas.createGraphics();
            for(int i=0;i<count;i++) {
                Graphics2D cell=(Graphics2D)g.create();cell.translate(i%8*W,i/8*H);cell.clipRect(0,0,W,H);cell.translate(OX,OY);
                draw(cell,at(track(body,"anim_bucket"),(eating?138:44)+i/(double)count*(eating?39:46)),"ZOMBIE_BUCKET3");cell.dispose();
            }
            g.dispose();ImageIO.write(atlas,"png",output.resolve(eating?"bucket-drop-eat.png":"bucket-drop-walk.png").toFile());
        }
        BufferedImage idle=new BufferedImage(W*8,H*6,BufferedImage.TYPE_INT_ARGB);Graphics2D g=idle.createGraphics();
        for(int i=0;i<48;i++){stageFrame=i/47.0*28;g.drawImage(render(3,false,0,false,0,""),i%8*W,i/8*H,null);}g.dispose();
        ImageIO.write(idle,"png",output.resolve("bucket-idle.png").toFile());System.out.println("Baked 9 original bucket states.");
    }
    private void bakeDoor(Path extra)throws Exception {
        for(int i=1;i<=3;i++){images.put("ZOMBIE_SCREENDOOR"+i,ImageIO.read(extra.resolve("Zombie_screendoor"+i+".png").toFile()));}
        for(boolean eating:new boolean[]{false,true}){
            for(int stage=0;stage<3;stage++){sheet("door"+stage+(eating?"-eat":"-walk"),4,false,stage,eating,"");}
            int count=eating?EAT:WALK;BufferedImage atlas=new BufferedImage(W*8,H*((count+7)/8),BufferedImage.TYPE_INT_ARGB);Graphics2D g=atlas.createGraphics();
            for(int i=0;i<count;i++){
                Graphics2D cell=(Graphics2D)g.create();cell.translate(i%8*W,i/8*H);cell.clipRect(0,0,W,H);cell.translate(OX,OY);
                draw(cell,at(track(body,"anim_screendoor"),(eating?138:44)+i/(double)count*(eating?39:46)),"ZOMBIE_SCREENDOOR3");cell.dispose();
            }
            g.dispose();ImageIO.write(atlas,"png",output.resolve(eating?"door-drop-eat.png":"door-drop-walk.png").toFile());
        }
        BufferedImage idle=new BufferedImage(W*8,H*6,BufferedImage.TYPE_INT_ARGB);Graphics2D g=idle.createGraphics();
        for(int i=0;i<48;i++){stageFrame=i/47.0*28;g.drawImage(render(4,false,0,false,0,""),i%8*W,i/8*H,null);}g.dispose();
        ImageIO.write(idle,"png",output.resolve("door-idle.png").toFile());System.out.println("Baked 9 original screen door states.");
    }
    /** 仅新增街道待机和烧焦动画，不改已经调好的战斗步态。 */
    private void bakeStage(Path extra)throws Exception {
        int count=48;
        for(String name:new String[]{"normal-idle","normal-idle2","cone-idle","flag-idle"}) {
            BufferedImage atlas=new BufferedImage(COLS*W,6*H,BufferedImage.TYPE_INT_ARGB);Graphics2D g=atlas.createGraphics();
            int kind=name.startsWith("cone")?1:name.startsWith("flag")?2:0;
            for(int i=0;i<count;i++) {
                double phase=i/(double)(count-1);stageFrame=name.endsWith("idle2")?29+phase*14:phase*28;
                g.drawImage(render(kind,false,0,false,phase,""),i%COLS*W,i/COLS*H,null);
            }
            g.dispose();ImageIO.write(atlas,"png",output.resolve(name+".png").toFile());
        }
        try(var files=Files.list(extra)) {
            for(Path p:files.filter(p->p.toString().endsWith(".png")).toList())
                images.put(p.getFileName().toString().replace(".png","").toUpperCase(Locale.ROOT),ImageIO.read(p.toFile()));
        }
        List<Track> charred=read(extra.resolve("Zombie_charred.reanim"));
        BufferedImage atlas=new BufferedImage(COLS*W,6*H,BufferedImage.TYPE_INT_ARGB);Graphics2D sheet=atlas.createGraphics();
        for(int i=0;i<43;i++) {
            Graphics2D g=(Graphics2D)sheet.create();g.translate(i%COLS*W,i/COLS*H);g.clipRect(0,0,W,H);
            g.translate(OX+22,OY-10);
            g.setRenderingHint(RenderingHints.KEY_INTERPOLATION,RenderingHints.VALUE_INTERPOLATION_BILINEAR);
            for(Track tr:charred) { if(!tr.name.startsWith("anim_")) { draw(g,at(tr,i),null); } }
            g.dispose();
        }
        sheet.dispose();ImageIO.write(atlas,"png",output.resolve("charred.png").toFile());
        System.out.println("Baked 4 native idle atlases (48 frames) + native blink/crumble (43 frames at 15 fps).");
    }
    /** 旗帜死亡：持旗手、手臂和旗杆作为同一附件跟随躯干倒下，始终保持握持。 */
    private void flagDeath(boolean lost)throws Exception {
        int width=320,height=220,count=48;
        BufferedImage sheet=new BufferedImage(width*8,height*6,BufferedImage.TYPE_INT_ARGB);
        Graphics2D atlas=sheet.createGraphics();
        Track torso=track(body,"Zombie_body");
        for(int i=0;i<count;i++) {
            double frame=178+i/(double)(count-1)*38;
            Graphics2D g=(Graphics2D)atlas.create();g.translate(i%8*width,i/8*height);g.clipRect(0,0,width,height);
            g.translate(155,52);g.setRenderingHint(RenderingHints.KEY_INTERPOLATION,RenderingHints.VALUE_INTERPOLATION_BILINEAR);
            AffineTransform fall=at(torso,frame).matrix();fall.concatenate(at(torso,44).matrix().createInverse());
            for(Track tr:body) {
                String n=tr.name;
                if(n.equals("Zombie_innerarm_screendoor") || n.equals("Zombie_flaghand")) {
                    Graphics2D arm=(Graphics2D)g.create();arm.transform(fall);draw(arm,at(tr,44),null);
                    if(n.equals("Zombie_flaghand")) {
                        AffineTransform attach=at(tr,44).matrix();attach.concatenate(tr.poses.get(0).matrix().createInverse());
                        arm.transform(attach);
                        for(Track ft:flag)draw(arm,at(ft,i/(double)count*(ft.poses.size()-1)),lost&&ft.name.equals("Zombie_flag")?"ZOMBIE_FLAG3":null);
                    }
                    arm.dispose();continue;
                }
                if(isOptional(n) || n.startsWith("anim_innerarm") || n.equals("anim_cone"))continue;
                if(lost&&(n.equals("Zombie_outerarm_lower")||n.equals("Zombie_outerarm_hand")))continue;
                draw(g,at(tr,frame),lost&&n.equals("Zombie_outerarm_upper")?"ZOMBIE_OUTERARM_UPPER2":null);
            }
            g.dispose();
        }
        atlas.dispose();String name="flag-death"+(lost?"-left-arm-lost":"");
        ImageIO.write(sheet,"png",output.resolve(name+".png").toFile());metadata.setProperty(name+".frames",Integer.toString(count));
    }
    private void bake()throws Exception {
        metadata.setProperty("width","166");metadata.setProperty("height","160");metadata.setProperty("columns","8");
        metadata.setProperty("anchor.x","107");metadata.setProperty("anchor.y","155");
        metadata.setProperty("walk.frames",Integer.toString(WALK));metadata.setProperty("eat.frames",Integer.toString(EAT));
        metadata.setProperty("eat.seconds",Double.toString(40/36.0));
        for(boolean eating:new boolean[]{false,true}) {
            String action=eating?"eat":"walk";
            for(int kind:new int[]{0,2})for(boolean lost:new boolean[]{false,true})
                sheet((kind==0?"normal":"flag")+"-"+action+(lost?"-left-arm-lost":""),kind,lost,0,eating,"");
            for(int stage=0;stage<3;stage++)sheet("cone"+(stage+1)+"-"+action,1,false,stage,eating,"");
            sheet("left-arm-"+action,0,false,0,eating,"arm");
            sheet("dropped-cone-"+action,1,false,2,eating,"cone");
        }
        flagDeath(false);flagDeath(true);
        Track ground=track(body,"_ground");double first=ground.poses.get(44).x;
        StringJoiner values=new StringJoiner(",");
        for(int i=44;i<=90;i++)values.add(String.format(Locale.ROOT,"%.4f",ground.poses.get(i).x-first));
        metadata.setProperty("ground",values.toString());metadata.setProperty("stride",Double.toString((ground.poses.get(90).x-first)*.92));
        try(var writer=Files.newBufferedWriter(output.resolve("motion.properties"))){metadata.store(writer,"Original zombie tracks. Source links: docs/native-zombie-sources.md");}
        BufferedImage preview=new BufferedImage(1000,400,BufferedImage.TYPE_INT_RGB);Graphics2D g=preview.createGraphics();
        g.setColor(new Color(235,238,215));g.fillRect(0,0,1000,400);
        for(int i=0;i<6;i++)g.drawImage(render(i<3?0:2,i%3==1,0,false,.2,""),i*166,0,null);
        for(int i=0;i<3;i++)g.drawImage(render(1,false,i,false,.2,""),i*220,180,null);
        g.dispose();Files.createDirectories(Path.of("out"));
        ImageIO.write(preview,"png",Path.of("out","native-zombie-preview.png").toFile());
        System.out.println("Baked 20 atlases including held-flag deaths; walk="+WALK+", eat="+EAT+", stride="+metadata.getProperty("stride"));
    }
}
