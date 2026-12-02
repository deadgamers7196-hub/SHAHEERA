package com.shaheera.music;

import android.app.*;
import android.os.*;
import android.content.*;
import android.graphics.Color;
import android.graphics.Typeface;
import android.net.Uri;
import android.text.Html;
import android.text.InputType;
import android.view.*;
import android.webkit.*;
import android.widget.*;
import org.json.*;
import java.io.*;
import java.net.*;
import java.util.concurrent.*;

public class UniversalSearchActivity extends Activity {
    private final ExecutorService io=Executors.newSingleThreadExecutor();
    private LinearLayout root, results, playerArea;
    private EditText query;
    private TextView status;
    private WebView player; private Artwork artwork;
    private int generation=0;
    private String currentId="";
    private static final int BG=0xff101014, INK=0xfff8f4ff, MUTED=0xffb5a9c9, PURPLE=0xffc9a3ff;
    private int dp(int n){return Math.round(n*getResources().getDisplayMetrics().density);}
    private TextView label(String s,int size,int color){TextView t=new TextView(this);t.setText(s);t.setTextSize(size);t.setTextColor(color);t.setPadding(dp(4),dp(6),dp(4),dp(6));return t;}
    private Button button(String title,Runnable r){Button b=new Button(this);b.setText(title);b.setAllCaps(false);b.setTextColor(INK);android.graphics.drawable.GradientDrawable shape=new android.graphics.drawable.GradientDrawable();shape.setColor(0xff292333);shape.setCornerRadius(dp(12));b.setBackground(shape);b.setPadding(dp(12),dp(8),dp(12),dp(8));b.setOnClickListener(v->r.run());return b;}
    private LinearLayout column(){LinearLayout l=new LinearLayout(this);l.setOrientation(LinearLayout.VERTICAL);return l;}
    private String key(){return getPreferences(MODE_PRIVATE).getString("youtube_key","");}
    @Override public void onCreate(Bundle state){
        super.onCreate(state);artwork=new Artwork(this);
        root=column();root.setBackground(new android.graphics.drawable.GradientDrawable(android.graphics.drawable.GradientDrawable.Orientation.TOP_BOTTOM,new int[]{0xff2a1c3c,BG,BG}));setContentView(root);
        root.setOnApplyWindowInsetsListener((v,i)->{v.setPadding(dp(12)+i.getSystemWindowInsetLeft(),dp(6)+i.getSystemWindowInsetTop(),dp(12)+i.getSystemWindowInsetRight(),dp(6)+i.getSystemWindowInsetBottom());return i;});
        LinearLayout bar=new LinearLayout(this);
        bar.addView(button("Back",this::finish));
        TextView title=label("SHAHEERA Search",20,INK);title.setTypeface(Typeface.DEFAULT,Typeface.BOLD);
        bar.addView(title,new LinearLayout.LayoutParams(0,-2,1));
        bar.addView(button("API Key",this::configure));root.addView(bar);
        query=new EditText(this);query.setSingleLine();query.setHint("Any song, artist or album");query.setTextColor(INK);query.setHintTextColor(MUTED);query.setImeOptions(android.view.inputmethod.EditorInfo.IME_ACTION_SEARCH);root.addView(query);
        query.setOnEditorActionListener((v,id,event)->{search();return true;});
        LinearLayout actions=new LinearLayout(this);
        actions.addView(button("Search YouTube",this::search),new LinearLayout.LayoutParams(0,-2,1));
        actions.addView(button("Open YouTube Music",this::externalSearch),new LinearLayout.LayoutParams(0,-2,1));root.addView(actions);LinearLayout saved=new LinearLayout(this);saved.addView(button("Saved video playlists",()->videoLists(false)),new LinearLayout.LayoutParams(0,-2,1));saved.addView(button("Recently opened",()->videoLists(true)),new LinearLayout.LayoutParams(0,-2,1));root.addView(saved);
        status=label("Results from YouTube. Play available videos in the official player.",12,MUTED);root.addView(status);
        playerArea=column();root.addView(playerArea);
        ScrollView scroll=new ScrollView(this);results=column();scroll.addView(results);root.addView(scroll,new LinearLayout.LayoutParams(-1,0,1));
        root.addView(button("YouTube Terms & Google Privacy",()->new AlertDialog.Builder(this).setTitle("YouTube services").setMessage("Search text and the API key are sent to Google. The embedded player may collect device and usage information under Google's privacy policy. YouTube ads and restrictions apply. Your key is stored privately on this device.").setPositiveButton("Privacy policy",(d,w)->open("https://policies.google.com/privacy")).setNeutralButton("YouTube Terms",(d,w)->open("https://www.youtube.com/t/terms")).setNegativeButton("Close",null).show()));
        String initial=getIntent().getStringExtra("query");if(initial!=null)query.setText(initial);
        if(key().isEmpty())status.setText("Add your YouTube Data API key for in-app search. External search works without a key.");else if(!query.getText().toString().trim().isEmpty())search();
    }
    private void configure(){
        EditText input=new EditText(this);input.setSingleLine();input.setInputType(InputType.TYPE_CLASS_TEXT|InputType.TYPE_TEXT_VARIATION_PASSWORD);input.setHint("YouTube Data API key");input.setText(key());
        new AlertDialog.Builder(this).setTitle("YouTube Data API v3").setMessage("Use your own API-restricted Google Cloud key. Free quota applies. Do not share the key or publish it in GitHub.").setView(input).setPositiveButton("Save",(d,w)->{generation++;getPreferences(MODE_PRIVATE).edit().putString("youtube_key",input.getText().toString().trim()).apply();if(!query.getText().toString().trim().isEmpty())search();}).setNeutralButton("Google Cloud",(d,w)->open("https://console.cloud.google.com/apis/library/youtube.googleapis.com")).setNegativeButton("Cancel",null).show();
    }
    private void search(){
        String q=query.getText().toString().trim(), k=key();
        if(q.isEmpty()){query.setError("Enter a song or singer");return;}
        if(k.isEmpty()){configure();return;}
        ((android.view.inputmethod.InputMethodManager)getSystemService(INPUT_METHOD_SERVICE)).hideSoftInputFromWindow(query.getWindowToken(),0);
        stopPlayer();results.removeAllViews();status.setText("Searching YouTube…");int token=++generation;
        io.execute(()->{try{
            Uri uri=Uri.parse("https://www.googleapis.com/youtube/v3/search").buildUpon().appendQueryParameter("part","snippet").appendQueryParameter("type","video").appendQueryParameter("videoEmbeddable","true").appendQueryParameter("videoSyndicated","true").appendQueryParameter("maxResults",Artwork.dataSaver(this)?"10":"25").appendQueryParameter("q",q).appendQueryParameter("key",k).build();
            HttpURLConnection conn=(HttpURLConnection)new URL(uri.toString()).openConnection();conn.setConnectTimeout(15000);conn.setReadTimeout(20000);
            JSONArray items;
            try{int code=conn.getResponseCode();if(code!=200)throw new IOException("YouTube API HTTP "+code);ByteArrayOutputStream out=new ByteArrayOutputStream();try(InputStream in=conn.getInputStream()){byte[] buf=new byte[8192];int n;while((n=in.read(buf))!=-1){out.write(buf,0,n);if(out.size()>2000000)throw new IOException("Response too large");}}items=new JSONObject(out.toString("UTF-8")).getJSONArray("items");}finally{conn.disconnect();}
            runOnUiThread(()->{if(isDestroyed()||token!=generation)return;display(items);});
        }catch(Exception e){runOnUiThread(()->{if(isDestroyed()||token!=generation)return;String msg=e.getMessage();status.setText(msg!=null&&msg.startsWith("YouTube API HTTP")?msg+" — check API key, quota or restrictions.":"Search unavailable. Check your internet and try again.");});}});
    }
    private void display(JSONArray items){
        results.removeAllViews();int count=0;
        for(int i=0;i<items.length();i++){JSONObject item=items.optJSONObject(i);if(item==null)continue;JSONObject id=item.optJSONObject("id"), s=item.optJSONObject("snippet");if(id==null||s==null)continue;String video=id.optString("videoId");if(!video.matches("[A-Za-z0-9_-]{11}"))continue;
            String title=Html.fromHtml(s.optString("title"),Html.FROM_HTML_MODE_LEGACY).toString();
            String channel=Html.fromHtml(s.optString("channelTitle"),Html.FROM_HTML_MODE_LEGACY).toString();
            String thumb="";JSONObject thumbs=s.optJSONObject("thumbnails");if(thumbs!=null){JSONObject small=thumbs.optJSONObject("default");if(small!=null)thumb=small.optString("url");}
            LinearLayout row=new LinearLayout(this);row.setGravity(Gravity.CENTER_VERTICAL);row.setPadding(0,dp(5),0,dp(5));ImageView cover=artwork.view();row.addView(cover,new LinearLayout.LayoutParams(dp(80),dp(56)));artwork.remote(cover,thumb);
            LinearLayout details=column();TextView name=label(title,16,INK);name.setMaxLines(2);details.addView(name);details.addView(label("YouTube · "+channel,12,MUTED));row.addView(details,new LinearLayout.LayoutParams(0,-2,1));row.setOnClickListener(v->openVideo(video,title));details.setOnClickListener(v->openVideo(video,title));cover.setOnClickListener(v->openVideo(video,title));row.addView(button("＋",()->saveVideo(video,title)));results.addView(row);count++;}
        status.setText(count+" YouTube results · Tap a song to play");
    }
    @android.annotation.SuppressLint("SetJavaScriptEnabled")
    private void play(String id){
        stopPlayer();currentId=id;player=new WebView(this);player.setBackgroundColor(Color.BLACK);
        WebSettings s=player.getSettings();s.setJavaScriptEnabled(true);s.setDomStorageEnabled(true);s.setMediaPlaybackRequiresUserGesture(false);s.setAllowFileAccess(false);s.setAllowContentAccess(false);
        player.setWebViewClient(new WebViewClient());
        int height=Math.max(dp(200),Math.round((getResources().getDisplayMetrics().widthPixels-dp(24))*9f/16f));
        playerArea.addView(player,new LinearLayout.LayoutParams(-1,height));status.setText("YouTube player · Tap its play button if autoplay is unavailable");
        LinearLayout controls=new LinearLayout(this);controls.addView(button("Close video",this::stopPlayer),new LinearLayout.LayoutParams(0,-2,1));controls.addView(button("Watch on YouTube",()->open("https://www.youtube.com/watch?v="+id)),new LinearLayout.LayoutParams(0,-2,1));playerArea.addView(controls);
        String origin="https://"+getPackageName();
        String html="<!doctype html><html><head><meta name='viewport' content='width=device-width, initial-scale=1'><meta name='referrer' content='strict-origin-when-cross-origin'></head><body style='margin:0;background:black'><iframe title='YouTube video player' style='position:absolute;inset:0;width:100%;height:100%;border:0' src='https://www.youtube.com/embed/"+id+"?autoplay=1&amp;playsinline=1' allow='autoplay; encrypted-media; picture-in-picture' allowfullscreen></iframe></body></html>";
        player.loadDataWithBaseURL(origin,html,"text/html","UTF-8",null);
    }
    private android.content.SharedPreferences videoPrefs(){return getSharedPreferences("video_collections",MODE_PRIVATE);}
    private JSONObject videoData(){try{return new JSONObject(videoPrefs().getString("data","{}"));}catch(Exception e){return new JSONObject();}}
    private void storeVideoData(JSONObject data){videoPrefs().edit().putString("data",data.toString()).apply();}
    private static final String RECENT="__recent__";
    private void putVideo(String listName,String id,String title){
        JSONObject data=videoData();JSONArray old=data.optJSONArray(listName), arr=new JSONArray();
        try{arr.put(new JSONObject().put("id",id).put("title",title).put("time",System.currentTimeMillis()));if(old!=null)for(int i=0;i<old.length()&&arr.length()<100;i++){JSONObject item=old.optJSONObject(i);if(item!=null&&!id.equals(item.optString("id")))arr.put(item);}data.put(listName,arr);storeVideoData(data);}catch(Exception ignored){}
    }
    private void openVideo(String id,String title){putVideo(RECENT,id,title);play(id);TextView playing=label(title,19,INK);playing.setMaxLines(2);playerArea.addView(playing,0);}
    private void saveVideo(String id,String title){
        JSONObject data=videoData();java.util.ArrayList<String> names=new java.util.ArrayList<>();java.util.Iterator<String> keys=data.keys();while(keys.hasNext()){String n=keys.next();if(!n.equals(RECENT))names.add(n);}names.add("＋ New playlist");
        new AlertDialog.Builder(this).setTitle("Save YouTube video").setItems(names.toArray(new String[0]),(d,w)->{if(w==names.size()-1){EditText input=new EditText(this);input.setSingleLine();input.setHint("Playlist name");new AlertDialog.Builder(this).setTitle("New video playlist").setView(input).setPositiveButton("Save",(x,y)->{String n=input.getText().toString().trim();if(n.isEmpty()||n.equals(RECENT)||data.has(n)){Toast.makeText(this,"Choose a unique name",Toast.LENGTH_SHORT).show();return;}putVideo(n,id,title);Toast.makeText(this,"Saved",Toast.LENGTH_SHORT).show();}).setNegativeButton("Cancel",null).show();}else{putVideo(names.get(w),id,title);Toast.makeText(this,"Saved",Toast.LENGTH_SHORT).show();}}).show();
    }
    private void videoLists(boolean history){
        if(history){showVideos(RECENT);return;}
        JSONObject data=videoData();java.util.ArrayList<String> names=new java.util.ArrayList<>();java.util.Iterator<String> keys=data.keys();while(keys.hasNext()){String n=keys.next();if(!n.equals(RECENT))names.add(n);}
        if(names.isEmpty()){new AlertDialog.Builder(this).setTitle("Saved video playlists").setMessage("Tap + beside a search result to create a playlist.").setPositiveButton("OK",null).show();return;}
        new AlertDialog.Builder(this).setTitle("Your YouTube playlists").setItems(names.toArray(new String[0]),(d,w)->showVideos(names.get(w))).show();
    }
    private void showVideos(String listName){
        JSONObject data=videoData();JSONArray arr=data.optJSONArray(listName);java.util.ArrayList<String> ids=new java.util.ArrayList<>(), titles=new java.util.ArrayList<>();
        boolean changed=false;long now=System.currentTimeMillis();if(arr!=null)for(int i=0;i<arr.length();i++){JSONObject item=arr.optJSONObject(i);if(item==null)continue;String id=item.optString("id");if(!id.matches("[A-Za-z0-9_-]{11}"))continue;if(now-item.optLong("time")>=30L*24*60*60*1000){item.remove("title");changed=true;}ids.add(id);titles.add(item.optString("title","Saved YouTube video · "+id));}
        if(changed)storeVideoData(data);
        AlertDialog.Builder b=new AlertDialog.Builder(this).setTitle(listName.equals(RECENT)?"Recently opened videos":listName);
        if(ids.isEmpty())b.setMessage("Nothing saved yet.");else b.setItems(titles.toArray(new String[0]),(d,w)->{String id=ids.get(w);new AlertDialog.Builder(this).setTitle(titles.get(w)).setItems(new String[]{"Open video","Remove from list"},(x,y)->{if(y==0){putVideo(RECENT,id,titles.get(w));play(id);}else{JSONObject fresh=videoData();JSONArray existing=fresh.optJSONArray(listName), kept=new JSONArray();if(existing!=null)for(int i=0;i<existing.length();i++){JSONObject v=existing.optJSONObject(i);if(v!=null&&!id.equals(v.optString("id")))kept.put(v);}try{fresh.put(listName,kept);storeVideoData(fresh);}catch(Exception ignored){}}}).show();});
        b.setPositiveButton("Close",null).setNeutralButton(listName.equals(RECENT)?"Clear history":"Delete playlist",(d,w)->{JSONObject fresh=videoData();fresh.remove(listName);storeVideoData(fresh);}).show();
    }
    private void stopPlayer(){if(player!=null){player.stopLoading();player.loadUrl("about:blank");playerArea.removeView(player);player.destroy();player=null;}if(playerArea!=null)playerArea.removeAllViews();currentId="";}
    private void externalSearch(){String q=query.getText().toString().trim();if(q.isEmpty()){query.setError("Enter a song or singer");return;}open(Uri.parse("https://music.youtube.com/search").buildUpon().appendQueryParameter("q",q).build().toString());}
    private void open(String url){try{startActivity(new Intent(Intent.ACTION_VIEW,Uri.parse(url)));}catch(ActivityNotFoundException e){Toast.makeText(this,"No browser available",Toast.LENGTH_SHORT).show();}}
    @Override protected void onPause(){stopPlayer();super.onPause();}
    @Override protected void onDestroy(){generation++;io.shutdownNow();if(artwork!=null)artwork.close();stopPlayer();super.onDestroy();}
}
