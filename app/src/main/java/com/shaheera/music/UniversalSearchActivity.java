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
    private WebView player;
    private int generation=0;
    private String currentId="";
    private static final int BG=0xff100d18, INK=0xfff8f4ff, MUTED=0xffb5a9c9, PURPLE=0xffc9a3ff;
    private int dp(int n){return Math.round(n*getResources().getDisplayMetrics().density);}
    private TextView label(String s,int size,int color){TextView t=new TextView(this);t.setText(s);t.setTextSize(size);t.setTextColor(color);t.setPadding(dp(4),dp(6),dp(4),dp(6));return t;}
    private Button button(String title,Runnable r){Button b=new Button(this);b.setText(title);b.setAllCaps(false);b.setOnClickListener(v->r.run());return b;}
    private LinearLayout column(){LinearLayout l=new LinearLayout(this);l.setOrientation(LinearLayout.VERTICAL);return l;}
    private String key(){return getPreferences(MODE_PRIVATE).getString("youtube_key","");}
    @Override public void onCreate(Bundle state){
        super.onCreate(state);
        root=column();root.setBackgroundColor(BG);setContentView(root);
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
        actions.addView(button("Open YouTube Music",this::externalSearch),new LinearLayout.LayoutParams(0,-2,1));root.addView(actions);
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
            Uri uri=Uri.parse("https://www.googleapis.com/youtube/v3/search").buildUpon().appendQueryParameter("part","snippet").appendQueryParameter("type","video").appendQueryParameter("videoEmbeddable","true").appendQueryParameter("videoSyndicated","true").appendQueryParameter("maxResults","25").appendQueryParameter("q",q).appendQueryParameter("key",k).build();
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
            LinearLayout row=column();row.setPadding(0,dp(4),0,dp(6));TextView name=label(title,16,INK);row.addView(name);row.addView(label("YouTube · "+channel,12,MUTED));row.addView(button("Play available video",()->play(video)));results.addView(row);count++;}
        status.setText(count+" YouTube results · Tap a song to play");
    }
    @android.annotation.SuppressLint("SetJavaScriptEnabled")
    private void play(String id){
        stopPlayer();currentId=id;player=new WebView(this);player.setBackgroundColor(Color.BLACK);
        WebSettings s=player.getSettings();s.setJavaScriptEnabled(true);s.setDomStorageEnabled(true);s.setMediaPlaybackRequiresUserGesture(true);s.setAllowFileAccess(false);s.setAllowContentAccess(false);
        player.setWebViewClient(new WebViewClient());
        int height=Math.max(dp(200),Math.round((getResources().getDisplayMetrics().widthPixels-dp(24))*9f/16f));
        playerArea.addView(player,new LinearLayout.LayoutParams(-1,height));
        LinearLayout controls=new LinearLayout(this);controls.addView(button("Close video",this::stopPlayer),new LinearLayout.LayoutParams(0,-2,1));controls.addView(button("Watch on YouTube",()->open("https://www.youtube.com/watch?v="+id)),new LinearLayout.LayoutParams(0,-2,1));playerArea.addView(controls);
        String origin="https://"+getPackageName();
        String html="<!doctype html><html><head><meta name='viewport' content='width=device-width, initial-scale=1'><meta name='referrer' content='strict-origin-when-cross-origin'></head><body style='margin:0;background:black'><iframe title='YouTube video player' style='position:absolute;inset:0;width:100%;height:100%;border:0' src='https://www.youtube.com/embed/"+id+"' allow='encrypted-media; picture-in-picture' allowfullscreen></iframe></body></html>";
        player.loadDataWithBaseURL(origin,html,"text/html","UTF-8",null);
    }
    private void stopPlayer(){if(player!=null){player.stopLoading();player.loadUrl("about:blank");playerArea.removeView(player);player.destroy();player=null;}if(playerArea!=null)playerArea.removeAllViews();currentId="";}
    private void externalSearch(){String q=query.getText().toString().trim();if(q.isEmpty()){query.setError("Enter a song or singer");return;}open(Uri.parse("https://music.youtube.com/search").buildUpon().appendQueryParameter("q",q).build().toString());}
    private void open(String url){try{startActivity(new Intent(Intent.ACTION_VIEW,Uri.parse(url)));}catch(ActivityNotFoundException e){Toast.makeText(this,"No browser available",Toast.LENGTH_SHORT).show();}}
    @Override protected void onPause(){stopPlayer();super.onPause();}
    @Override protected void onDestroy(){generation++;io.shutdownNow();stopPlayer();super.onDestroy();}
}
