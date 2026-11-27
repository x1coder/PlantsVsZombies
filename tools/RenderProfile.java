import java.nio.file.Path;
import java.util.*;
import jdk.jfr.consumer.*;

/** 仅统计实际战场绘制期间的采样，排除启动时解码素材的开销。 */
public final class RenderProfile {
    public static void main(String[] args)throws Exception {
        Map<String,Long> leaves=new HashMap<>(),gameFrames=new HashMap<>();long samples=0;
        try(var recording=new RecordingFile(Path.of(args[0]))){while(recording.hasMoreEvents()){
            RecordedEvent event=recording.readEvent();String type=event.getEventType().getName();
            if(!type.equals("jdk.ExecutionSample") && !type.equals("jdk.NativeMethodSample")){continue;}
            RecordedStackTrace trace=event.getStackTrace();if(trace==null){continue;}
            boolean rendering=trace.getFrames().stream().anyMatch(f->f.getMethod().getType().getName().startsWith("pvz.ui.") && f.getMethod().getName().equals("paintComponent"));
            if(!rendering){continue;}samples++;
            Set<String> counted=new HashSet<>();boolean leaf=true;
            for(RecordedFrame frame:trace.getFrames()){
                RecordedMethod method=frame.getMethod();String name=method.getType().getName()+"."+method.getName();
                if(leaf){leaves.merge(name,1L,Long::sum);leaf=false;}
                if(name.startsWith("pvz.") && counted.add(name)){gameFrames.merge(name,1L,Long::sum);}
            }
        }}
        System.out.println("Render samples: "+samples);print("Leaf",leaves);print("Game stacks",gameFrames);
    }
    private static void print(String label,Map<String,Long> counts){System.out.println(label);counts.entrySet().stream().sorted(Map.Entry.<String,Long>comparingByValue().reversed()).limit(16).forEach(e->System.out.println(e.getValue()+" "+e.getKey()));}
}
