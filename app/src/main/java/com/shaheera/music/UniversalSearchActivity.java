package com.shaheera.music;

import android.app.Activity;
import android.app.AlertDialog;
import android.content.*;
import android.graphics.*;
import android.graphics.drawable.GradientDrawable;
import android.net.Uri;
import android.os.Bundle;
import android.text.Html;
import android.text.InputType;
import android.view.*;
import android.webkit.*;
import android.widget.*;
import org.json.*;
import java.io.*;
import java.net.*;
import java.util.*;
import java.util.concurrent.*;

public class UniversalSearchActivity extends Activity {
    private static final int BG=0xff101014, INK=0xfff8f4ff, MUTED=0xffb5a9c9, PURPLE=0xffc9a3ff;
    private final ExecutorService io=Executors.newFixedThreadPool(2);
    private LinearLayout root, results, content, playerArea, header;
    private EditText query;
    private TextView status;
    private ScrollView scroll;
    private WebView player;
    private int generation;
    private String key(){return getPreferences(MODE_PRIVATE).getString("youtube_key","");}
    private int dp(int n){return Math.round(n*getResources().getDisplayMetrics().density);}
    private LinearLayout col(){LinearLayout l=new LinearLayout(this);l.setOrientation(LinearLayout.VERTICAL);return l;}
    private LinearLayout row(){LinearLayout l=new LinearLayout(this);l.setGravity(Gravity.CENTER_VERTICAL);return l;}
    private GradientDrawable bg(int color,int radius){GradientDrawable d=new GradientDrawable();d.setColor(color);d.setCornerRadius(dp(radius));return d;}
    private TextView text(String s,int size,int color,boolean bold){TextView t=new TextView(this);t.setText(s);t.setTextSize(size);t.setTextColor(color);if(bold)t.setTypeface(Typeface.DEFAULT,Typeface.BOLD);return t;}
    private TextView button(String s,Runnable r){TextView t=text(s,14,INK,true);t.setGravity(Gravity.CENTER);t.setMinHeight(dp(48));t.setPadding(dp(12),dp(8),dp(12),dp(8));t.setBackground(bg(0xff30263f,14));t.setOnClickListener(v->r.run());return t;}
    private void space(LinearLayout l,int n){l.addView(new View(this),new LinearLayout.LayoutParams(1,dp(n)));}
    @Override public void onCreate(Bundle state){
        super.onCreate(state);
        root=col();root.setBackground(new GradientDrawable(GradientDrawable.Orientation.TOP_BOTTOM,new int[]{0xff302042,BG,BG}));setContentView(root);
        root.setOnApplyWindowInsetsListener((v,i)->{v.setPadding(dp(16)+i.getSystemWindowInsetLeft(),dp(8)+i.getSystemWindowInsetTop(),dp(16)+i.getSystemWindowInsetRight(),dp(8)+i.getSystemWindowInsetBottom());return i;});
        header=row();header.addView(button("‹",this::finish));TextView brand=text("SHAHEERA",24,INK,true);brand.setGravity(Gravity.CENTER);header.addView(brand,new LinearLayout.LayoutParams(0,-2,1));header.addView(button("⚙",this::configure));root.addView(header);space(root,14);
        content=col();root.addView(content,new LinearLayout.LayoutParams(-1,0,1));
        TextView title=text("Music videos",25,INK,true);content.addView(title);space(content,8);
        LinearLayout attribution=row();TextView source=text("Source: YouTube",14,INK,true);source.setOnClickListener(v->open("https://www.youtube.com/"));attribution.addView(source);
        ImageView logo=new ImageView(this);logo.setScaleType(ImageView.ScaleType.FIT_CENTER);logo.setBackgroundColor(Color.WHITE);logo.setContentDescription("YouTube");logo.setOnClickListener(v->open("https://www.youtube.com/"));logo.setVisibility(View.GONE);attribution.addView(logo,new LinearLayout.LayoutParams(dp(132),dp(40)));content.addView(attribution);loadLogo(logo);space(content,8);
        LinearLayout searchRow=row();query=new EditText(this);query.setSingleLine(true);query.setHint("Song, singer or album");query.setTextColor(INK);query.setHintTextColor(MUTED);query.setPadding(dp(14),0,dp(14),0);query.setBackground(bg(0xff24212d,14));query.setImeOptions(android.view.inputmethod.EditorInfo.IME_ACTION_SEARCH);searchRow.addView(query,new LinearLayout.LayoutParams(0,dp(50),1));searchRow.addView(button("Search",this::search));content.addView(searchRow);
        query.setOnEditorActionListener((v,id,event)->{search();return true;});
        status=text("Search for available music videos.",13,MUTED,false);content.addView(status);space(content,8);
        scroll=new ScrollView(this);results=col();scroll.addView(results);content.addView(scroll,new LinearLayout.LayoutParams(-1,0,1));
        content.addView(button("Privacy & terms",this::privacy));
        playerArea=col();playerArea.setVisibility(View.GONE);root.addView(playerArea,new LinearLayout.LayoutParams(-1,0,1));
        String initial=getIntent().getStringExtra("query");if(initial!=null)query.setText(initial);
        if(!getPreferences(MODE_PRIVATE).getBoolean("video_consent",false))status.setText("Tap Search to enable optional video search.");
        else if(key().isEmpty())status.setText("Set your API key using the gear icon.");
        else if(!query.getText().toString().trim().isEmpty())search();
    }
    private void loadLogo(ImageView image){
        io.execute(()->{HttpURLConnection c=null;try{c=(HttpURLConnection)new URL("https://developers.google.com/static/youtube/images/youtube-logos-2x.png").openConnection();c.setConnectTimeout(5000);c.setReadTimeout(5000);Bitmap full;try(InputStream in=c.getInputStream()){full=BitmapFactory.decodeStream(in);}if(full==null)return;Bitmap first=Bitmap.createBitmap(full,0,0,full.getWidth(),Math.min(full.getHeight(),Math.round(full.getHeight()*0.30f)));runOnUiThread(()->{if(!isDestroyed()){image.setImageBitmap(first);image.setVisibility(View.VISIBLE);}});}catch(Exception ignored){}finally{if(c!=null)c.disconnect();}});
    }
    private void privacy(){new AlertDialog.Builder(this).setTitle("Video service privacy").setMessage("Optional video search uses YouTube API Services. Your search, API key and playback information may be sent to Google. Videos retain provider branding, controls, ads and restrictions. Audio-only and background video playback are not supported.").setPositiveButton("Google privacy",(d,w)->open("https://policies.google.com/privacy")).setNeutralButton("YouTube terms",(d,w)->open("https://www.youtube.com/t/terms")).setNegativeButton("Close",null).show();}
    private void configure(){EditText input=new EditText(this);input.setSingleLine(true);input.setInputType(InputType.TYPE_CLASS_TEXT|InputType.TYPE_TEXT_VARIATION_PASSWORD);input.setHint("YouTube Data API key");input.setText(key());new AlertDialog.Builder(this).setTitle("Optional video search").setMessage("Enter your own API-restricted key. It stays in private app preferences and is sent to Google for search.").setView(input).setPositiveButton("Save",(d,w)->{generation++;getPreferences(MODE_PRIVATE).edit().putString("youtube_key",input.getText().toString().trim()).apply();if(!query.getText().toString().trim().isEmpty())search();}).setNeutralButton("Get key",(d,w)->open("https://console.cloud.google.com/apis/credentials")).setNegativeButton("Cancel",null).show();}
    private void search(){
        String q=query.getText().toString().trim(),k=key();if(q.isEmpty()){query.setError("Enter a song or singer");return;}
        if(!getPreferences(MODE_PRIVATE).getBoolean("video_consent",false)){new AlertDialog.Builder(this).setTitle("Enable music videos?").setMessage("YouTube API Services will receive search and playback information. The player can show ads and provider branding.").setPositiveButton("Enable",(d,w)->{getPreferences(MODE_PRIVATE).edit().putBoolean("video_consent",true).apply();search();}).setNeutralButton("Privacy & terms",(d,w)->privacy()).setNegativeButton("Cancel",null).show();return;}
        if(k.isEmpty()){configure();return;}
        ((android.view.inputmethod.InputMethodManager)getSystemService(INPUT_METHOD_SERVICE)).hideSoftInputFromWindow(query.getWindowToken(),0);
        stopPlayer();results.removeAllViews();status.setText("Finding music…");int token=++generation;int limit=Artwork.dataSaver(this)?10:25;
        io.execute(()->{HttpURLConnection c=null;try{
            Uri uri=Uri.parse("https://www.googleapis.com/youtube/v3/search").buildUpon().appendQueryParameter("part","snippet").appendQueryParameter("type","video").appendQueryParameter("videoCategoryId","10").appendQueryParameter("videoEmbeddable","true").appendQueryParameter("videoSyndicated","true").appendQueryParameter("order","relevance").appendQueryParameter("maxResults",String.valueOf(limit)).appendQueryParameter("q",q).appendQueryParameter("key",k).build();
            c=(HttpURLConnection)new URL(uri.toString()).openConnection();c.setConnectTimeout(10000);c.setReadTimeout(15000);int http=c.getResponseCode();if(http!=200)throw new IOException("Search HTTP "+http);
            ByteArrayOutputStream out=new ByteArrayOutputStream();try(InputStream in=c.getInputStream()){byte[] b=new byte[8192];int n;while((n=in.read(b))!=-1){if(out.size()+n>2000000)throw new IOException("Response too large");out.write(b,0,n);}}
            JSONArray items=new JSONObject(out.toString("UTF-8")).getJSONArray("items");runOnUiThread(()->{if(!isDestroyed()&&token==generation)display(items);});
        }catch(Exception e){runOnUiThread(()->{if(!isDestroyed()&&token==generation)status.setText("Video search unavailable. Check internet, API key and quota.");});}finally{if(c!=null)c.disconnect();}});
    }
    private void display(JSONArray items){
        results.removeAllViews();int count=0;
        for(int i=0;i<items.length();i++){JSONObject item=items.optJSONObject(i);if(item==null)continue;JSONObject id=item.optJSONObject("id"),s=item.optJSONObject("snippet");if(id==null||s==null)continue;String video=id.optString("videoId");if(!video.matches("[A-Za-z0-9_-]{11}"))continue;String title=Html.fromHtml(s.optString("title"),Html.FROM_HTML_MODE_LEGACY).toString(),channel=Html.fromHtml(s.optString("channelTitle"),Html.FROM_HTML_MODE_LEGACY).toString();
            LinearLayout card=row();card.setPadding(dp(10),dp(12),dp(10),dp(12));card.setBackground(bg(0xff24212d,12));LinearLayout words=col();TextView name=text(title,16,INK,true);name.setMaxLines(3);words.addView(name);words.addView(text(channel,12,MUTED,false));card.addView(words,new LinearLayout.LayoutParams(0,-2,1));card.addView(button("▶",()->play(video,title,channel)));card.setOnClickListener(v->play(video,title,channel));results.addView(card);space(results,6);count++;
        }status.setText(count==0?"No available music videos found.":count+" results · Tap to play");
    }
    @android.annotation.SuppressLint("SetJavaScriptEnabled")
    private void play(String id,String title,String channel){
        if(!id.matches("[A-Za-z0-9_-]{11}"))return;
        stopPlayer();content.setVisibility(View.GONE);playerArea.setVisibility(View.VISIBLE);
        playerArea.addView(button("‹  Back to results",this::stopPlayer));space(playerArea,16);playerArea.addView(text("NOW PLAYING · YouTube video",12,MUTED,true));space(playerArea,8);playerArea.addView(text(title,24,INK,true));playerArea.addView(text(channel,14,MUTED,false));space(playerArea,18);
        player=new WebView(this);player.setBackgroundColor(Color.BLACK);WebSettings s=player.getSettings();s.setJavaScriptEnabled(true);s.setDomStorageEnabled(true);s.setMediaPlaybackRequiresUserGesture(false);s.setAllowFileAccess(false);s.setAllowContentAccess(false);s.setMixedContentMode(WebSettings.MIXED_CONTENT_NEVER_ALLOW);
        player.setWebViewClient(new WebViewClient());
        int width=getResources().getDisplayMetrics().widthPixels-dp(32),height=Math.max(dp(200),Math.round(width*9f/16f));
        playerArea.addView(player,new LinearLayout.LayoutParams(-1,height));space(playerArea,14);
        playerArea.addView(text("Use the video player controls. Ads and availability are determined by YouTube.",13,MUTED,false));
        space(playerArea,10);playerArea.addView(button("Watch on YouTube",()->open("https://www.youtube.com/watch?v="+id)));space(playerArea,8);playerArea.addView(button("Privacy & terms",this::privacy));
        WebView current=player;current.post(()->{if(player!=current||!current.isShown())return;String origin="https://"+getPackageName();String html="<!doctype html><html><head><meta name='viewport' content='width=device-width,initial-scale=1'><meta name='referrer' content='strict-origin-when-cross-origin'></head><body style='margin:0;background:black'><iframe title='YouTube video player' style='position:absolute;inset:0;width:100%;height:100%;border:0' src='https://www.youtube.com/embed/"+id+"?autoplay=1&amp;playsinline=1' allow='autoplay; encrypted-media; picture-in-picture' allowfullscreen></iframe></body></html>";current.loadDataWithBaseURL(origin,html,"text/html","UTF-8",null);});
    }
    private void stopPlayer(){if(player!=null){player.stopLoading();player.loadUrl("about:blank");playerArea.removeView(player);player.destroy();player=null;}if(playerArea!=null){playerArea.removeAllViews();playerArea.setVisibility(View.GONE);}if(content!=null)content.setVisibility(View.VISIBLE);}
    private void open(String url){try{startActivity(new Intent(Intent.ACTION_VIEW,Uri.parse(url)));}catch(ActivityNotFoundException e){Toast.makeText(this,"No browser available",Toast.LENGTH_SHORT).show();}}
    @Override public void onBackPressed(){if(player!=null)stopPlayer();else super.onBackPressed();}
    @Override protected void onPause(){stopPlayer();super.onPause();}
    @Override protected void onDestroy(){generation++;io.shutdownNow();stopPlayer();super.onDestroy();}
}
