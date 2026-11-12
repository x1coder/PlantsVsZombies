import java.net.URI;
import java.net.http.*;
import java.nio.file.*;
import java.time.Duration;
import java.util.*;
import java.util.concurrent.*;
/** 开发期下载清单；正常游戏不联网。共享HTTP连接并限制并发，失败直接报告。 */
public final class FetchSurvivalReference {
 public static void main(String[] args)throws Exception{
  HttpClient client=HttpClient.newBuilder().followRedirects(HttpClient.Redirect.NORMAL).connectTimeout(Duration.ofSeconds(20)).build();
  ExecutorService pool=Executors.newFixedThreadPool(6);List<Future<?>> work=new ArrayList<>();
  try{
   for(String line:Files.readAllLines(Path.of(args[0]))){if(line.isBlank()){continue;}String[] fields=line.split("\\|",2);
    work.add(pool.submit(()->{try{Path target=Path.of(fields[1]);Files.createDirectories(target.getParent());
     var response=client.send(HttpRequest.newBuilder(URI.create(fields[0])).timeout(Duration.ofSeconds(60)).GET().build(),HttpResponse.BodyHandlers.ofByteArray());
     if(response.statusCode()!=200){throw new IllegalStateException("HTTP "+response.statusCode()+" "+fields[0]);}Files.write(target,response.body());
    }catch(Exception error){throw new IllegalStateException(error);}}));
   }for(Future<?> task:work){task.get();}System.out.println("Fetched "+work.size()+" reference files.");
  }finally{pool.shutdownNow();}
 }
}
