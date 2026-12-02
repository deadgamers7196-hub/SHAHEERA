package com.shaheera.music;

import android.content.*;
import android.graphics.*;
import android.graphics.drawable.GradientDrawable;
import android.media.MediaMetadataRetriever;
import android.net.Uri;
import android.os.Handler;
import android.os.Looper;
import android.util.LruCache;
import android.widget.ImageView;
import java.io.*;
import java.net.*;
import java.util.concurrent.*;

final class Artwork {
    private final Context context;
    private final ExecutorService workers=new ThreadPoolExecutor(2,2,0L,TimeUnit.MILLISECONDS,new LinkedBlockingQueue<>(80),new ThreadPoolExecutor.DiscardPolicy());
    private final Handler main=new Handler(Looper.getMainLooper());
    private final LruCache<String,Bitmap> cache=new LruCache<String,Bitmap>(4*1024*1024){@Override protected int sizeOf(String key,Bitmap b){return b.getByteCount();}};
    private boolean closed=false;
    Artwork(Context c){context=c.getApplicationContext();}
    static boolean dataSaver(Context c){return c.getSharedPreferences("shaheera_settings",Context.MODE_PRIVATE).getBoolean("data_saver",false);}
    static void setDataSaver(Context c,boolean value){c.getSharedPreferences("shaheera_settings",Context.MODE_PRIVATE).edit().putBoolean("data_saver",value).apply();}
    ImageView view(){ImageView v=new ImageView(context);v.setScaleType(ImageView.ScaleType.CENTER_CROP);GradientDrawable bg=new GradientDrawable();bg.setColor(0xff30263f);bg.setCornerRadius(8*context.getResources().getDisplayMetrics().density);v.setBackground(bg);v.setClipToOutline(true);reset(v);return v;}
    void reset(ImageView view){view.setTag(null);view.setImageResource(R.drawable.ic_shaheera);view.setContentDescription("Music artwork");}
    private Bitmap decode(byte[] bytes){if(bytes==null||bytes.length==0)return null;BitmapFactory.Options opt=new BitmapFactory.Options();opt.inJustDecodeBounds=true;BitmapFactory.decodeByteArray(bytes,0,bytes.length,opt);if(opt.outWidth<=0||opt.outHeight<=0)return null;int n=1;while(Math.max(opt.outWidth,opt.outHeight)/n>256)n*=2;opt.inSampleSize=n;opt.inJustDecodeBounds=false;return BitmapFactory.decodeByteArray(bytes,0,bytes.length,opt);}
    void local(ImageView view,String uri){if(uri!=null&&uri.startsWith("content:"))load(view,uri,false);}
    void remote(ImageView view,String url){if(dataSaver(context)||url==null)return;Uri u=Uri.parse(url);if("https".equals(u.getScheme())&&("i.ytimg.com".equals(u.getHost())||"i9.ytimg.com".equals(u.getHost())))load(view,url,true);}
    private void load(ImageView view,String key,boolean remote){if(closed)return;view.setTag(key);Bitmap cached=cache.get(key);if(cached!=null){view.setImageBitmap(cached);return;}workers.execute(()->{Bitmap b=null;try{if(remote){if(dataSaver(context))return;HttpURLConnection c=(HttpURLConnection)new URL(key).openConnection();c.setConnectTimeout(6000);c.setReadTimeout(6000);c.setInstanceFollowRedirects(false);try{if(c.getResponseCode()!=200)return;ByteArrayOutputStream out=new ByteArrayOutputStream();try(InputStream in=c.getInputStream()){byte[] buf=new byte[4096];int n;while((n=in.read(buf))!=-1){if(out.size()+n>512000)return;out.write(buf,0,n);}}b=decode(out.toByteArray());}finally{c.disconnect();}}else{MediaMetadataRetriever r=new MediaMetadataRetriever();try{r.setDataSource(context,Uri.parse(key));b=decode(r.getEmbeddedPicture());}finally{try{r.release();}catch(Exception ignored){}}}}catch(Exception ignored){}if(b==null)return;Bitmap result=b;cache.put(key,result);main.post(()->{if(!closed&&key.equals(view.getTag())&&(!remote||!dataSaver(context)))view.setImageBitmap(result);});});}
    void close(){closed=true;workers.shutdownNow();cache.evictAll();}
}
