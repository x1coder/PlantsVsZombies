import java.net.URI;
import java.net.http.*;
import java.nio.file.*;
import java.time.Duration;
/** 开发阶段下载公开参考素材；正常游戏不联网。 */
public class FetchReference {
    public static void main(String[] args) throws Exception {
        for(int index=0;index<args.length;index+=2){fetch(args[index],args[index+1]);}
    }
    private static void fetch(String url,String file)throws Exception{
        var response=HttpClient.newBuilder().connectTimeout(Duration.ofSeconds(15)).followRedirects(HttpClient.Redirect.NORMAL).build()
            .send(HttpRequest.newBuilder(URI.create(url)).timeout(Duration.ofSeconds(30)).GET().build(),HttpResponse.BodyHandlers.ofByteArray());
        if(response.statusCode()!=200){throw new IllegalStateException("HTTP "+response.statusCode());}
        Files.write(Path.of(file),response.body());System.out.println("Downloaded "+Path.of(file).getFileName()+": "+response.body().length+" bytes");
    }
}
