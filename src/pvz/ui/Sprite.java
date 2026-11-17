package pvz.ui;

import java.awt.AlphaComposite;
import java.awt.Graphics2D;
import java.awt.Rectangle;
import java.awt.image.BufferedImage;
import java.io.IOException;
import java.io.InputStream;
import java.lang.ref.WeakReference;
import java.net.URL;
import java.util.ArrayList;
import java.util.Arrays;
import java.util.HashMap;
import java.util.Iterator;
import java.util.List;
import javax.imageio.ImageIO;
import javax.imageio.ImageReader;
import javax.imageio.stream.ImageInputStream;
import javax.imageio.stream.MemoryCacheImageInputStream;
import org.w3c.dom.Node;

/** 将 GIF 预先解码为图片帧，按游戏时间选帧，暂停时动画也能准确停住。 */
final class Sprite {
    private record FrameKey(int width,int height,int signature) { }
    private static final HashMap<FrameKey,WeakReference<BufferedImage>> SHARED_ATLAS_FRAMES=new HashMap<>();
    private final List<BufferedImage> frames;
    private final List<BufferedImage> canvasFrames;
    private List<Piece> atlasPieces;
    private int atlasWidth,atlasHeight;
    // 兼容少量需要完整画布的旧调用；普通角色绘制直接使用裁边帧，不重建画布。
    private final java.util.Map<Integer,BufferedImage> fullAtlasCache=new java.util.LinkedHashMap<>(8,.75f,true);
    private List<Piece> pieces;
    private final java.util.Map<BufferedImage,BufferedImage> coldFrames = new java.util.IdentityHashMap<>();
    BufferedImage cold(BufferedImage frame) {
        return coldFrames.computeIfAbsent(frame,source->{
            BufferedImage result=new BufferedImage(source.getWidth(),source.getHeight(),BufferedImage.TYPE_INT_ARGB_PRE);
            Graphics2D g=result.createGraphics();g.setComposite(AlphaComposite.Src);g.drawImage(source,0,0,null);g.dispose();
            SpriteBlitter.tintPixels(result);SpriteBlitter.registerTint(source,result);return result;
        });
    }
    void drawPhase(Graphics2D g,double phase,boolean chilled){drawIndex(g,phaseIndex(phase),chilled);}
    void drawAt(Graphics2D g,double seconds,boolean once){drawIndex(g,frameIndex(seconds,once),false);}
    void drawIndexAt(Graphics2D g,int index,int x,int y){
        if(atlasPieces==null){SpriteBlitter.drawAt(g,canvasFrames.get(index),x,y);return;}
        Piece part=atlasPieces.get(index);
        SpriteBlitter.draw(g,part.image(),part.left(),part.top(),false,x,y);
    }
    private void drawIndex(Graphics2D g,int index,boolean chilled){
        if(atlasPieces==null){SpriteBlitter.draw(g,canvasFrames.get(index),chilled);return;}
        Piece part=atlasPieces.get(index);SpriteBlitter.draw(g,part.image(),part.left(),part.top(),chilled);
    }
    BufferedImage canvasPhase(double phase,boolean chilled){BufferedImage frame=canvasPhase(phase);return chilled?cold(frame):frame;}
    java.util.List<BufferedImage> preparationFrames(){if(atlasPieces==null){return java.util.List.copyOf(frames);}List<BufferedImage> result=new ArrayList<>();for(int i=0;i<frames.size();i++){result.add(canvasFrame(i));}return result;}
    record Piece(BufferedImage image, int left, int top) {
        double centerX() { return left + image.getWidth() / 2.0; }
        double centerY() { return top + image.getHeight() / 2.0; }
    }
    private final int[] delays;
    private final int totalMillis;

    private Sprite(List<BufferedImage> frames, int[] delays) {
        this(frames, delays, true);
    }

    private Sprite(List<BufferedImage> frames, int[] delays, boolean trim) {
        List<BufferedImage> packed=new ArrayList<>(frames.size());
        for(BufferedImage frame:frames){packed.add(premultiplied(frame));}frames=packed;
        canvasFrames = frames;
        for(BufferedImage frame:frames){SpriteBlitter.register(frame);}
        this.frames = trim ? trimTransparentBorder(frames) : frames;
        this.delays = delays;
        int total = 0;
        for (int delay : delays) { total += delay; }
        totalMillis = total;
    }
    private static BufferedImage premultiplied(BufferedImage image){
        if(image.getType()==BufferedImage.TYPE_INT_ARGB_PRE || image.getType()==BufferedImage.TYPE_INT_RGB){return image;}
        BufferedImage converted=new BufferedImage(image.getWidth(),image.getHeight(),BufferedImage.TYPE_INT_ARGB_PRE);
        Graphics2D g=converted.createGraphics();g.setComposite(AlphaComposite.Src);g.drawImage(image,0,0,null);g.dispose();return converted;
    }
    private Sprite(List<Piece> parts,int width,int height,int[] delays){
        atlasPieces=List.copyOf(parts);atlasWidth=width;atlasHeight=height;
        frames=parts.stream().map(Piece::image).toList();canvasFrames=null;this.delays=delays;
        int total=0;for(int delay:delays){total+=delay;}totalMillis=total;
    }
    private BufferedImage canvasFrame(int index){
        if(atlasPieces==null){return canvasFrames.get(index);}
        BufferedImage known=fullAtlasCache.get(index);if(known!=null){return known;}
        Piece part=atlasPieces.get(index);BufferedImage image=new BufferedImage(atlasWidth,atlasHeight,BufferedImage.TYPE_INT_ARGB_PRE);Graphics2D g=image.createGraphics();g.drawImage(part.image(),part.left(),part.top(),null);g.dispose();
        fullAtlasCache.put(index,image);if(fullAtlasCache.size()>4){fullAtlasCache.remove(fullAtlasCache.keySet().iterator().next());}return image;
    }

    static Sprite loadAtlas(URL url, int count, int columns, int width, int height) throws IOException {
        return loadAtlas(url,count,columns,width,height,!Boolean.getBoolean("pvz.atlas.full"));
    }
    static Sprite loadAtlas(URL url,int count,int columns,int width,int height,boolean compact)throws IOException{
        BufferedImage atlas = readImage(url);
        if (atlas == null || atlas.getWidth() < columns * width
                || atlas.getHeight() < ((count + columns - 1) / columns) * height) {
            throw new IOException("完整状态图集尺寸错误");
        }
        if(compact){
            List<Piece> parts=new ArrayList<>(count);int[] delays=new int[count];java.util.Arrays.fill(delays,100);
            for(int i=0;i<count;i++){
                BufferedImage cell=atlas.getSubimage(i%columns*width,i/columns*height,width,height);java.awt.Rectangle bounds=SpriteBlitter.bounds(cell);bounds.grow(1,1);bounds=bounds.intersection(new java.awt.Rectangle(0,0,width,height));
                // 必须复制到独立小图，getSubimage本身仍然会引用整张大图的内存。
                BufferedImage cropped=new BufferedImage(bounds.width,bounds.height,BufferedImage.TYPE_INT_ARGB_PRE);Graphics2D g=cropped.createGraphics();g.drawImage(cell,-bounds.x,-bounds.y,null);g.dispose();
                parts.add(new Piece(shareAtlasFrame(cropped),bounds.x,bounds.y));
            }return new Sprite(parts,width,height,delays);
        }
        List<BufferedImage> frames = new ArrayList<>();
        for (int i = 0; i < count; i++) { frames.add(atlas.getSubimage(i % columns * width, i / columns * height, width, height)); }
        int[] delays = new int[count]; java.util.Arrays.fill(delays, 100);
        return new Sprite(frames, delays, false);
    }

    private static synchronized BufferedImage shareAtlasFrame(BufferedImage frame){
        // 像素相同的护甲和动作帧共用图片，绘制原点仍由各自的图块保存。
        int[] pixels=((java.awt.image.DataBufferInt)frame.getRaster().getDataBuffer()).getData();
        FrameKey key=new FrameKey(frame.getWidth(),frame.getHeight(),Arrays.hashCode(pixels));
        var entry=SHARED_ATLAS_FRAMES.get(key);
        BufferedImage known=entry==null?null:entry.get();
        if(known!=null && Arrays.equals(pixels,((java.awt.image.DataBufferInt)known.getRaster().getDataBuffer()).getData())){
            return known;
        }
        if(SHARED_ATLAS_FRAMES.size()>=32_768){SHARED_ATLAS_FRAMES.clear();}
        SHARED_ATLAS_FRAMES.put(key,new WeakReference<>(frame));
        return frame;
    }

    static BufferedImage readImage(URL url)throws IOException{
        // 素材已在类路径中。读取到内存即可，避免 ImageIO 首次创建临时文件时等待系统熵。
        try (InputStream source=url.openStream();
             ImageInputStream stream=new MemoryCacheImageInputStream(source)) {
            Iterator<ImageReader> readers=ImageIO.getImageReaders(stream);
            if(!readers.hasNext()){return null;}
            ImageReader reader=readers.next();
            try {
                reader.setInput(stream,true,true);
                return reader.read(0);
            } finally {
                reader.dispose();
            }
        }
    }

    private int phaseIndex(double phase) {
        double fraction = Math.max(0, phase) % 1;
        return Math.min(frames.size() - 1, (int) (fraction * frames.size()));
    }
    BufferedImage canvasPhase(double phase) { return canvasFrame(phaseIndex(phase)); }
    Piece piecePhase(double phase) { return pieces.get(phaseIndex(phase)); }

    static Sprite load(URL url) throws IOException {
        try (InputStream source = url.openStream();
                ImageInputStream input = new MemoryCacheImageInputStream(source)) {
            Iterator<ImageReader> readers = ImageIO.getImageReaders(input);
            if (!readers.hasNext()) { throw new IOException("JDK 不支持此图片格式"); }
            ImageReader reader = readers.next();
            try {
                reader.setInput(input);
                if (!"gif".equalsIgnoreCase(reader.getFormatName())) {
                    return new Sprite(List.of(reader.read(0)), new int[]{1000});
                }
                Node screen = child(reader.getStreamMetadata().getAsTree("javax_imageio_gif_stream_1.0"),
                        "LogicalScreenDescriptor");
                BufferedImage canvas = new BufferedImage(number(screen, "logicalScreenWidth", reader.getWidth(0)),
                        number(screen, "logicalScreenHeight", reader.getHeight(0)), BufferedImage.TYPE_INT_ARGB);
                int count = reader.getNumImages(true);
                List<BufferedImage> decoded = new ArrayList<>();
                int[] delays = new int[count];
                for (int i = 0; i < count; i++) {
                    Node metadata = reader.getImageMetadata(i).getAsTree("javax_imageio_gif_image_1.0");
                    Node descriptor = child(metadata, "ImageDescriptor");
                    Node control = child(metadata, "GraphicControlExtension");
                    int left = number(descriptor, "imageLeftPosition", 0);
                    int top = number(descriptor, "imageTopPosition", 0);
                    String disposal = attribute(control, "disposalMethod", "none");
                    BufferedImage previous = "restoreToPrevious".equals(disposal) ? copy(canvas) : null;
                    BufferedImage patch = reader.read(i);
                    Graphics2D graphics = canvas.createGraphics();
                    graphics.drawImage(patch, left, top, null);
                    graphics.dispose();
                    decoded.add(copy(canvas));
                    // GIF 延时的单位是 1/100 秒；没有有效延时时用 100ms，避免零周期。
                    int hundredths = number(control, "delayTime", 10);
                    delays[i] = hundredths > 0 ? hundredths * 10 : 100;
                    if ("restoreToBackgroundColor".equals(disposal)) {
                        graphics = canvas.createGraphics();
                        graphics.setComposite(AlphaComposite.Clear);
                        graphics.fillRect(left, top, patch.getWidth(), patch.getHeight());
                        graphics.dispose();
                    } else if (previous != null) {
                        canvas = previous;
                    }
                }
                return new Sprite(decoded, delays);
            } finally {
                reader.dispose();
            }
        }
    }

    BufferedImage frameAt(double seconds) { int index=frameIndex(seconds,false);return atlasPieces==null?frames.get(index):canvasFrame(index); }

    BufferedImage canvasAt(double seconds, boolean once) { return canvasFrame(frameIndex(seconds, once)); }

    private int frameIndex(double seconds, boolean once) {
        double millis = Math.max(0, seconds) * 1000;
        int position = (int) (once ? Math.min(millis, totalMillis - 1) : millis % totalMillis);
        for (int i = 0; i < delays.length; i++) {
            if (position < delays[i]) { return i; }
            position -= delays[i];
        }
        return frames.size() - 1;
    }

    // 只给掉落头部缓存单帧图块与原位置；保留GIF的真实轨迹，避免再叠加一条飞行轨迹。
    void preparePieces() {
        if(atlasPieces!=null){List<Piece> result=new ArrayList<>();for(Piece part:atlasPieces){java.awt.Rectangle b=SpriteBlitter.bounds(part.image());result.add(new Piece(part.image().getSubimage(b.x,b.y,b.width,b.height),part.left()+b.x,part.top()+b.y));}pieces=List.copyOf(result);return;}
        List<Piece> result = new ArrayList<>();
        for (BufferedImage image : canvasFrames) {
            int left = image.getWidth(), top = image.getHeight(), right = -1, bottom = -1;
            for (int y = 0; y < image.getHeight(); y++) {
                for (int x = 0; x < image.getWidth(); x++) {
                    if ((image.getRGB(x, y) >>> 24) != 0) {
                        left = Math.min(left, x); top = Math.min(top, y);
                        right = Math.max(right, x); bottom = Math.max(bottom, y);
                    }
                }
            }
            if (right < left) { result.add(new Piece(image, 0, 0)); }
            else { result.add(new Piece(image.getSubimage(left, top, right - left + 1, bottom - top + 1), left, top)); }
        }
        pieces = List.copyOf(result);
    }

    Piece pieceOnce(double seconds) { return pieces.get(frameIndex(seconds, true)); }

    int frameCount() { return frames.size(); }
    double cycleSeconds() { return totalMillis / 1000.0; }

    BufferedImage frameOnce(double seconds) {
        return frameAt(Math.min(Math.max(0, seconds), (totalMillis - 1) / 1000.0));
    }

    private static BufferedImage copy(BufferedImage image) {
        BufferedImage result = new BufferedImage(image.getWidth(), image.getHeight(), BufferedImage.TYPE_INT_ARGB);
        Graphics2D graphics = result.createGraphics();
        graphics.drawImage(image, 0, 0, null);
        graphics.dispose();
        return result;
    }

    private static List<BufferedImage> trimTransparentBorder(List<BufferedImage> images) {
        if (!images.get(0).getColorModel().hasAlpha()) { return images; }
        Rectangle bounds=null;
        for (BufferedImage image : images) {
            Rectangle frame=SpriteBlitter.bounds(image);
            if(frame.width==1 && frame.height==1 && (image.getRGB(frame.x,frame.y)>>>24)==0){continue;}
            bounds=bounds==null?frame:bounds.union(frame);
        }
        if(bounds==null){return images;}
        // 完整画布已经保留。各帧用同一范围裁边，裁边视图直接共享画布像素。
        List<BufferedImage> trimmed = new ArrayList<>();
        for (BufferedImage image : images) {
            trimmed.add(image.getSubimage(bounds.x, bounds.y, bounds.width, bounds.height));
        }
        return trimmed;
    }

    private static Node child(Node parent, String name) {
        if (parent == null) { return null; }
        for (Node node = parent.getFirstChild(); node != null; node = node.getNextSibling()) {
            if (name.equals(node.getNodeName())) { return node; }
        }
        return null;
    }

    private static String attribute(Node node, String name, String fallback) {
        if (node == null || node.getAttributes() == null) { return fallback; }
        Node value = node.getAttributes().getNamedItem(name);
        return value == null ? fallback : value.getNodeValue();
    }

    private static int number(Node node, String name, int fallback) {
        return Integer.parseInt(attribute(node, name, Integer.toString(fallback)));
    }
}
