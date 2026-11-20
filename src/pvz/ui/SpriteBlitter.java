package pvz.ui;

import java.awt.*;
import java.awt.geom.AffineTransform;
import java.awt.image.BufferedImage;
import java.util.*;

/** 多只僵尸复用同一动作帧：裁掉透明空白，只缩放一次，之后按屏幕像素直接绘制。 */
final class SpriteBlitter {
    static final RenderingHints.Key IMITATED=new RenderingHints.Key(0x50565a){
        @Override public boolean isCompatibleValue(Object value){return value instanceof Boolean || value instanceof pvz.model.PlantType;}
    };
    static final RenderingHints.Key CHILLED=new RenderingHints.Key(0x50565b){
        @Override public boolean isCompatibleValue(Object value){return value instanceof Boolean;}
    };
    private static final Map<BufferedImage,BufferedImage> WASHED=new WeakHashMap<>();
    private static final Map<BufferedImage,BufferedImage> COLD_PARTS=new WeakHashMap<>();
    static BufferedImage washed(BufferedImage source){return washed(source,false);}
    private static synchronized BufferedImage washed(BufferedImage source,boolean mild){
        var cache=WASHED;
        BufferedImage known=cache.get(source);if(known!=null){return known;}
        BufferedImage copy=new BufferedImage(source.getWidth(),source.getHeight(),BufferedImage.TYPE_INT_ARGB_PRE);
        int w=source.getWidth(),h=source.getHeight();int[] pixels=source.getRGB(0,0,w,h,null,0,w);
        for(int i=0;i<pixels.length;i++){
            int p=pixels[i],r=p>>16&255,g=p>>8&255,b=p&255;
            // 白色模仿者使用中性的白灰色，保留深色轮廓和原透明度。
            int white=Math.min(248,(int)((r*.299+g*.587+b*.114)*1.35));
            pixels[i]=(p&0xff000000)|(white<<16)|(white<<8)|white;
        }
        copy.setRGB(0,0,w,h,pixels,0,w);cache.put(source,copy);registerTint(source,copy);return copy;
    }
    static final RenderingHints.Key HYPNOTIZED=new RenderingHints.Key(0x50565c){
        @Override public boolean isCompatibleValue(Object value){return value instanceof Boolean;}
    };
    private static final Map<BufferedImage,BufferedImage> HYPNO_PARTS=new WeakHashMap<>();
    private static synchronized BufferedImage hypnotized(BufferedImage source){
        BufferedImage known=HYPNO_PARTS.get(source);if(known!=null){return known;}
        int w=source.getWidth(),h=source.getHeight();int[] pixels=source.getRGB(0,0,w,h,null,0,w);
        for(int i=0;i<pixels.length;i++){
            int p=pixels[i],r=p>>16&255,green=p>>8&255,b=p&255;
            pixels[i]=(p&0xff000000)|(Math.min(255,(int)(r*.75+35))<<16)|((int)(green*.32)<<8)|Math.min(255,(int)(b*.85+70));
        }
        BufferedImage copy=new BufferedImage(w,h,BufferedImage.TYPE_INT_ARGB_PRE);copy.setRGB(0,0,w,h,pixels,0,w);
        HYPNO_PARTS.put(source,copy);registerTint(source,copy);return copy;
    }
    static BufferedImage plantColor(Graphics2D g,BufferedImage source){
        if(Boolean.TRUE.equals(g.getRenderingHint(HYPNOTIZED))){return hypnotized(source);}
        Object filter=g.getRenderingHint(IMITATED);
        if(filter instanceof pvz.model.PlantType type){
            return washed(source,type==pvz.model.PlantType.SQUASH || type==pvz.model.PlantType.POTATO_MINE
                    || type==pvz.model.PlantType.LILY_PAD);
        }
        return Boolean.TRUE.equals(filter)?washed(source):source;
    }
    static BufferedImage rigColor(Graphics2D g,BufferedImage source){
        if(Boolean.TRUE.equals(g.getRenderingHint(CHILLED))){
            synchronized(COLD_PARTS){return COLD_PARTS.computeIfAbsent(source,SpriteBlitter::tinted);}
        }
        return plantColor(g,source);
    }
    // 密集战斗要同时容纳步行、啃食和冰冻帧，给原始图集留下堆空间。
    private static final long PIXEL_LIMIT=Math.min(24_000_000,Runtime.getRuntime().maxMemory()/96);
    private static long pixels;
    private static final Map<BufferedImage,Rectangle> BOUNDS=new WeakHashMap<>();
    private record Key(BufferedImage source,int sx,int sy,int offsetX,int offsetY,boolean chilled) { }
    private record Raster(BufferedImage image,double left,double top) { }
    private static final LinkedHashMap<Key,Raster> CACHE=new LinkedHashMap<>(128,.75f,true);
    private static final boolean LEGACY_TINT=Boolean.getBoolean("pvz.tint.legacy");
    private static final int[] COLD_RED=new int[65536],COLD_GREEN=new int[65536],COLD_BLUE=new int[65536];
    static{
        // 颜色的反预乘、染色、再预乘只计算一次；大量寒冰目标不用每帧getRGB/setRGB。
        for(int a=1;a<256;a++){for(int c=0;c<256;c++){int v=Math.min(255,(int)(c*(255f/a)+.5f)),i=(a<<8)|c;
            COLD_RED[i]=((int)(v*.55+16)*a+127)/255;COLD_GREEN[i]=((int)(v*.73+24)*a+127)/255;COLD_BLUE[i]=(Math.min(255,(int)(v*.72+80))*a+127)/255;
        }}
    }
    private SpriteBlitter() { }
    static synchronized void register(BufferedImage frame){
        if(BOUNDS.containsKey(frame)){return;}int w=frame.getWidth(),h=frame.getHeight(),left=w,top=h,right=-1,bottom=-1;
        if(!frame.getColorModel().hasAlpha()){BOUNDS.put(frame,new Rectangle(0,0,w,h));return;}
        var raster=frame.getRaster();
        if(raster.getDataBuffer() instanceof java.awt.image.DataBufferInt buffer && raster.getSampleModel() instanceof java.awt.image.SinglePixelPackedSampleModel model){
            int[] data=buffer.getData();int stride=model.getScanlineStride(),offset=buffer.getOffset()-raster.getSampleModelTranslateY()*stride-raster.getSampleModelTranslateX();
            for(int y=0;y<h;y++){int row=offset+y*stride,x=0;while(x<w && (data[row+x]>>>24)==0){x++;}if(x==w){continue;}int last=w-1;while((data[row+last]>>>24)==0){last--;}left=Math.min(left,x);right=Math.max(right,last);top=Math.min(top,y);bottom=y;}
        }else{
            var alphaRaster=frame.getAlphaRaster();int[] alpha;
            if(alphaRaster!=null && alphaRaster.getDataBuffer() instanceof java.awt.image.DataBufferByte bytes && alphaRaster.getSampleModel() instanceof java.awt.image.ComponentSampleModel components && bytes.getNumBanks()==1){
                // ImageIO解码的PNG通常是ABGR字节图，直接扫描alpha，避免每一帧分配宽×高的int数组。
                byte[] data=bytes.getData();int stride=components.getScanlineStride(),step=components.getPixelStride(),offset=bytes.getOffset()-alphaRaster.getSampleModelTranslateY()*stride-alphaRaster.getSampleModelTranslateX()*step+components.getBandOffsets()[0];
                for(int y=0;y<h;y++){int row=offset+y*stride,x=0;while(x<w && data[row+x*step]==0){x++;}if(x==w){continue;}int last=w-1;while(data[row+last*step]==0){last--;}left=Math.min(left,x);right=Math.max(right,last);top=Math.min(top,y);bottom=y;}
                BOUNDS.put(frame,right<left?new Rectangle(0,0,1,1):new Rectangle(left,top,right-left+1,bottom-top+1));return;
            }
            if(alphaRaster!=null){alpha=alphaRaster.getSamples(0,0,w,h,0,(int[])null);}else{alpha=frame.getRGB(0,0,w,h,null,0,w);for(int i=0;i<alpha.length;i++){alpha[i]>>>=24;}}
            for(int y=0;y<h;y++){for(int x=0;x<w;x++){if(alpha[y*w+x]!=0){left=Math.min(left,x);right=Math.max(right,x);top=Math.min(top,y);bottom=Math.max(bottom,y);}}}
        }
        BOUNDS.put(frame,right<left?new Rectangle(0,0,1,1):new Rectangle(left,top,right-left+1,bottom-top+1));
    }
    static synchronized void registerTint(BufferedImage source,BufferedImage tint){register(source);BOUNDS.put(tint,BOUNDS.get(source));}
    static synchronized Rectangle bounds(BufferedImage image){register(image);return new Rectangle(BOUNDS.get(image));}
    static void drawAt(Graphics2D g,BufferedImage frame,int x,int y){
        draw(g,frame,0,0,false,x,y);
    }
    static void draw(Graphics2D g,BufferedImage frame,AffineTransform pose){Graphics2D part=(Graphics2D)g.create();part.transform(pose);draw(part,frame);part.dispose();}
    static void draw(Graphics2D g,BufferedImage frame){
        draw(g,frame,false);
    }
    static void draw(Graphics2D g,BufferedImage frame,boolean chilled){
        draw(g,frame,0,0,chilled);
    }
    /** 裁掉透明像素，但保留原画布偏移；缩放仍以同一个原点采样，脚底不会跳。 */
    static void draw(Graphics2D g,BufferedImage frame,int offsetX,int offsetY,boolean chilled){
        draw(g,frame,offsetX,offsetY,chilled,0,0);
    }
    static void draw(Graphics2D g,BufferedImage frame,int offsetX,int offsetY,boolean chilled,int worldX,int worldY){
        // 大波中尚在屏幕外的角色无需生成缩放或冰冻帧，进入视口时再正常绘制。
        if(!g.hitClip(offsetX+worldX,offsetY+worldY,frame.getWidth(),frame.getHeight())){return;}
        frame=plantColor(g,frame);
        AffineTransform transform=g.getTransform();double sx=transform.getScaleX(),sy=transform.getScaleY();
        if(Boolean.getBoolean("pvz.render.cache.disabled") || Math.abs(transform.getShearX())>1e-7 || Math.abs(transform.getShearY())>1e-7 || sx<=0 || sy<=0 || sx>4 || sy>4){
            g.drawImage(chilled?tinted(frame):frame,offsetX+worldX,offsetY+worldY,null);return;
        }
        Raster raster=raster(frame,sx,sy,offsetX,offsetY,chilled);
        try{
            // getTransform已包含窗口缩放和DPI；重置后按设备像素画，避免再次双线性缩放。
            g.setTransform(new AffineTransform());
            g.drawImage(raster.image(),(int)Math.round(transform.getTranslateX()+worldX*sx+raster.left()),
                    (int)Math.round(transform.getTranslateY()+worldY*sy+raster.top()),null);
        }finally{g.setTransform(transform);}
    }
    private static synchronized Raster raster(BufferedImage frame,double sx,double sy,int offsetX,int offsetY,boolean chilled){
        Key key=new Key(frame,(int)Math.round(sx*4096),(int)Math.round(sy*4096),offsetX,offsetY,chilled);Raster known=CACHE.get(key);if(known!=null){return known;}
        register(frame);Rectangle b=BOUNDS.get(frame);
        // 在设备像素上裁剪，所有帧共享同一个采样原点；不能让包围框变化改变脚底的亚像素相位。
        int left=(int)Math.floor((b.x+offsetX)*sx)-1,top=(int)Math.floor((b.y+offsetY)*sy)-1;
        int w=Math.max(1,(int)Math.ceil((b.x+offsetX+b.width)*sx)+1-left),h=Math.max(1,(int)Math.ceil((b.y+offsetY+b.height)*sy)+1-top);
        BufferedImage image=new BufferedImage(w,h,BufferedImage.TYPE_INT_ARGB_PRE);Graphics2D paint=image.createGraphics();
        paint.setRenderingHint(RenderingHints.KEY_INTERPOLATION,RenderingHints.VALUE_INTERPOLATION_BILINEAR);
        // 保持精确比例；不能用向上取整的目标宽高反算比例，否则裁边变化会导致身体轻微变形。
        paint.translate(-left,-top);paint.scale(sx,sy);paint.drawImage(frame,offsetX,offsetY,null);paint.dispose();
        if(chilled){tintPixels(image);}
        Raster result=new Raster(image,left,top);CACHE.put(key,result);pixels+=(long)w*h;
        Iterator<Map.Entry<Key,Raster>> entries=CACHE.entrySet().iterator();
        while((pixels>PIXEL_LIMIT || CACHE.size()>4096) && entries.hasNext()){
            BufferedImage old=entries.next().getValue().image();pixels-=(long)old.getWidth()*old.getHeight();entries.remove();
        }return result;
    }
    private static BufferedImage tinted(BufferedImage frame){BufferedImage copy=new BufferedImage(frame.getWidth(),frame.getHeight(),BufferedImage.TYPE_INT_ARGB_PRE);Graphics2D g=copy.createGraphics();g.drawImage(frame,0,0,null);g.dispose();tintPixels(copy);return copy;}
    static void tintPixels(BufferedImage image){
        var raster=image.getRaster();
        if(!LEGACY_TINT && image.isAlphaPremultiplied() && raster.getDataBuffer() instanceof java.awt.image.DataBufferInt buffer && raster.getSampleModel() instanceof java.awt.image.SinglePixelPackedSampleModel model){
            int[] data=buffer.getData();int stride=model.getScanlineStride(),offset=buffer.getOffset()-raster.getSampleModelTranslateY()*stride-raster.getSampleModelTranslateX();
            for(int y=0;y<image.getHeight();y++){int row=offset+y*stride;for(int x=0;x<image.getWidth();x++){int p=data[row+x],a=p>>>24,index=a<<8;data[row+x]=(p&0xff000000)|(COLD_RED[index|(p>>16&255)]<<16)|(COLD_GREEN[index|(p>>8&255)]<<8)|COLD_BLUE[index|(p&255)];}}return;
        }
        int w=image.getWidth(),h=image.getHeight();int[] data=image.getRGB(0,0,w,h,null,0,w);
        for(int i=0;i<data.length;i++){int p=data[i],r=p>>16&255,g=p>>8&255,b=p&255;data[i]=(p&0xff000000)|((int)(r*.55+16)<<16)|((int)(g*.73+24)<<8)|Math.min(255,(int)(b*.72+80));}
        image.setRGB(0,0,w,h,data,0,w);
    }
}
