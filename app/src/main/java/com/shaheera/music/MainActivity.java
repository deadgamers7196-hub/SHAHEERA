package com.shaheera.music;

import android.app.Activity;
import android.content.*;
import android.content.res.ColorStateList;
import android.database.Cursor;
import android.graphics.Color;
import android.graphics.Typeface;
import android.graphics.drawable.GradientDrawable;
import android.net.Uri;
import android.os.*;
import android.provider.OpenableColumns;
import android.media.MediaMetadataRetriever;
import android.text.*;
import android.view.*;
import android.view.inputmethod.InputMethodManager;
import android.widget.*;
import androidx.media3.common.*;
import androidx.media3.session.MediaController;
import androidx.media3.session.SessionToken;
import com.google.common.util.concurrent.ListenableFuture;
import org.json.*;
import java.util.*;
import java.util.concurrent.*;

@androidx.annotation.OptIn(markerClass = androidx.media3.common.util.UnstableApi.class)
public class MainActivity extends Activity {
    private final int BG=0xff100d18, SURFACE=0xff201a2b, PURPLE=0xffc9a3ff, INK=0xfff8f4ff, MUTED=0xffb5a9c9;
    private LinearLayout root, tabs, list, playerPanel; private TextView heading, sub, status, nowTitle, nowArtist, playButton, favoriteButton, repeatButton, time; private EditText search; private SeekBar seek;
    private final List<Track> local=new ArrayList<>(), favorites=new ArrayList<>(), online=new ArrayList<>();
    private final ExecutorService io=Executors.newFixedThreadPool(2); private final Handler handler=new Handler(Looper.getMainLooper());
    private MediaController controller; private ListenableFuture<MediaController> controllerFuture; private final int PICK=101;
    private String tab="Home", onlineStatus="Search songs on YouTube Music, or play open-license audio here."; private int request=0; private boolean dragging=false; private List<Track> shown=new ArrayList<>();
    private final Player.Listener listener=new Player.Listener(){ @Override public void onEvents(Player p,Player.Events events){ updatePlayer(); } @Override public void onPlayerError(PlaybackException error){ Toast.makeText(MainActivity.this,"Cannot play this track. Check your connection or audio file.",Toast.LENGTH_LONG).show(); }};
    private final Runnable ticker=new Runnable(){public void run(){updatePlayer();handler.postDelayed(this,500);}};
    @Override public void onCreate(Bundle b){super.onCreate(b);load("local",local);load("favorites",favorites);build();showTab("Home");}
    @Override public void onStart(){super.onStart(); SessionToken token=new SessionToken(this,new ComponentName(this,PlaybackService.class)); controllerFuture=new MediaController.Builder(this,token).buildAsync(); final ListenableFuture<MediaController> pending=controllerFuture; pending.addListener(()->{if(controllerFuture!=pending)return;try{controller=pending.get();controller.addListener(listener);updatePlayer();}catch(Exception e){Toast.makeText(this,"Player could not connect.",Toast.LENGTH_LONG).show();}},getMainExecutorCompat());handler.post(ticker);}
    private Executor getMainExecutorCompat(){return command->handler.post(command);}
    @Override public void onStop(){handler.removeCallbacks(ticker);if(controller!=null)controller.removeListener(listener);if(controllerFuture!=null)MediaController.releaseFuture(controllerFuture);controllerFuture=null;controller=null;super.onStop();}
    @Override public void onDestroy(){io.shutdownNow();super.onDestroy();}
    private int dp(float n){return (int)(n*getResources().getDisplayMetrics().density+.5f);}
    private LinearLayout col(){LinearLayout l=new LinearLayout(this);l.setOrientation(LinearLayout.VERTICAL);return l;}
    private LinearLayout row(){LinearLayout l=new LinearLayout(this);l.setOrientation(LinearLayout.HORIZONTAL);l.setGravity(Gravity.CENTER_VERTICAL);return l;}
    private GradientDrawable bg(int color,int radius){GradientDrawable d=new GradientDrawable();d.setColor(color);d.setCornerRadius(dp(radius));return d;}
    private TextView text(String s,int size,int color,boolean bold){TextView t=new TextView(this);t.setText(s);t.setTextColor(color);t.setTextSize(size);if(bold)t.setTypeface(Typeface.DEFAULT,Typeface.BOLD);return t;}
    private TextView button(String s,Runnable action){TextView t=text(s,14,INK,true);t.setGravity(Gravity.CENTER);t.setPadding(dp(12),dp(10),dp(12),dp(10));t.setMinHeight(dp(44));t.setBackground(bg(SURFACE,14));t.setOnClickListener(v->action.run());return t;}
    private void space(LinearLayout parent,int h){View v=new View(this);parent.addView(v,new LinearLayout.LayoutParams(1,dp(h)));}
    private void weight(LinearLayout parent,View child){parent.addView(child,new LinearLayout.LayoutParams(0,-2,1));}
    private void build(){
        root=col();root.setBackgroundColor(BG);setContentView(root);root.setOnApplyWindowInsetsListener((v,i)->{v.setPadding(dp(16)+i.getSystemWindowInsetLeft(),dp(8)+i.getSystemWindowInsetTop(),dp(16)+i.getSystemWindowInsetRight(),dp(8)+i.getSystemWindowInsetBottom());return i;});
        LinearLayout brand=row();TextView logo=text("▮▮▮",20,PURPLE,true);brand.addView(logo);LinearLayout brandWords=col();brandWords.setPadding(dp(10),0,0,0);brandWords.addView(text("SHAHEERA",24,INK,true));brandWords.addView(text("F E E L  E V E R Y  B E A T",9,MUTED,true));weight(brand,brandWords);brand.addView(button("About",this::about));root.addView(brand);space(root,14);
        tabs=row();root.addView(tabs);space(root,14);
        heading=text("",25,INK,true);root.addView(heading);sub=text("",13,MUTED,false);root.addView(sub);space(root,10);
        LinearLayout searchRow=row();search=new EditText(this);search.setSingleLine(true);search.setTextSize(15);search.setTextColor(INK);search.setHintTextColor(MUTED);search.setPadding(dp(12),0,dp(12),0);search.setBackground(bg(SURFACE,12));search.setImeOptions(android.view.inputmethod.EditorInfo.IME_ACTION_SEARCH);searchRow.addView(search,new LinearLayout.LayoutParams(0,dp(48),1));TextView go=button("Search",this::submitSearch);searchRow.addView(go);root.addView(searchRow);
        search.setOnEditorActionListener((v,a,event)->{submitSearch();return true;});search.addTextChangedListener(new TextWatcher(){public void beforeTextChanged(CharSequence s,int a,int c,int f){}public void onTextChanged(CharSequence s,int a,int b,int c){if(!tab.equals("Online"))renderList();}public void afterTextChanged(Editable e){}});
        space(root,8);status=text("",12,MUTED,false);root.addView(status);
        ScrollView scroll=new ScrollView(this);scroll.setFillViewport(false);list=col();scroll.addView(list);root.addView(scroll,new LinearLayout.LayoutParams(-1,0,1));
        playerPanel=col();playerPanel.setPadding(dp(12),dp(10),dp(12),dp(8));playerPanel.setBackground(bg(0xff2d2140,18));root.addView(playerPanel);
        LinearLayout now=row();TextView note=text("♫",28,PURPLE,true);note.setPadding(0,0,dp(10),0);now.addView(note);LinearLayout labels=col();nowTitle=text("Nothing playing",16,INK,true);nowTitle.setSingleLine(true);nowTitle.setEllipsize(android.text.TextUtils.TruncateAt.END);labels.addView(nowTitle);nowArtist=text("Choose a track",12,MUTED,false);nowArtist.setMaxLines(1);labels.addView(nowArtist);weight(now,labels);favoriteButton=button("♡",this::favoriteCurrent);now.addView(favoriteButton);now.addView(button("⋯",this::currentCredits));playerPanel.addView(now);
        seek=new SeekBar(this);seek.setMax(1000);seek.setProgressTintList(ColorStateList.valueOf(PURPLE));seek.setThumbTintList(ColorStateList.valueOf(PURPLE));playerPanel.addView(seek);seek.setOnSeekBarChangeListener(new SeekBar.OnSeekBarChangeListener(){public void onProgressChanged(SeekBar s,int p,boolean user){}public void onStartTrackingTouch(SeekBar s){dragging=true;}public void onStopTrackingTouch(SeekBar s){if(controller!=null&&controller.getDuration()>0)controller.seekTo(controller.getDuration()*s.getProgress()/1000);dragging=false;}});
        time=text("0:00 / 0:00",11,MUTED,false);time.setGravity(Gravity.CENTER);playerPanel.addView(time);
        LinearLayout controls=row();repeatButton=button("↻",()->{if(controller!=null)controller.setRepeatMode(controller.getRepeatMode()==Player.REPEAT_MODE_OFF?Player.REPEAT_MODE_ALL:Player.REPEAT_MODE_OFF);});weight(controls,repeatButton);weight(controls,button("|◀",()->{if(controller!=null)controller.seekToPreviousMediaItem();}));playButton=button("▶",this::togglePlay);playButton.setBackground(bg(0xff7544b8,16));weight(controls,playButton);weight(controls,button("▶|",()->{if(controller!=null)controller.seekToNextMediaItem();}));weight(controls,button("Stop",()->{if(controller!=null){controller.stop();controller.clearMediaItems();}}));playerPanel.addView(controls);
    }
    private void showTab(String t){tab=t;tabs.removeAllViews();for(String n:new String[]{"Home","Online","Offline","Liked"}){TextView x=button(n,()->showTab(n));x.setBackground(bg(n.equals(t)?0xff624095:SURFACE,12));LinearLayout.LayoutParams lp=new LinearLayout.LayoutParams(0,-2,1);lp.setMargins(dp(2),0,dp(2),0);tabs.addView(x,lp);}search.setText("");search.setHint(t.equals("Online")?"Song, artist or album...":"Filter your songs...");heading.setText(t.equals("Home")?"Your music. Your mood.":t.equals("Online")?"Explore music":t.equals("Offline")?"On your device":"Liked songs");sub.setText(t.equals("Home")?"A little sound for every moment.":t.equals("Online")?"Search opens YouTube Music · Free audio player below":t.equals("Offline")?"Import audio from your phone":"Your personal favourites");renderList();}
    private void renderList(){if(list==null)return;list.removeAllViews();shown=new ArrayList<>();String q=search.getText().toString().toLowerCase(Locale.ROOT).trim();
        if(tab.equals("Home")){LinearLayout hero=col();hero.setPadding(dp(16),dp(16),dp(16),dp(16));GradientDrawable g=new GradientDrawable(GradientDrawable.Orientation.TL_BR,new int[]{0xff533480,0xff2b1f43});g.setCornerRadius(dp(18));hero.setBackground(g);hero.addView(text("DISCOVER • LISTEN • REPEAT",11,PURPLE,true));space(hero,7);hero.addView(text("Music without limits",23,INK,true));space(hero,10);hero.addView(button("Explore online music",()->showTab("Online")));space(hero,6);hero.addView(button("＋ Add music from phone",this::pickFiles));list.addView(hero);space(list,12);list.addView(text("Your collection",18,INK,true));status.setText(local.size()+" local · "+favorites.size()+" liked");}
        else if(tab.equals("Offline")){list.addView(button("＋ Import audio files",this::pickFiles));space(list,6);status.setText(local.size()+" imported tracks · no internet needed");}
        else if(tab.equals("Online")){
            status.setText(onlineStatus);
            list.addView(text("Browse by language",18,INK,true));space(list,6);
            LinearLayout languages=row();
            for(String language:new String[]{"Hindi","English","Marwadi"})weight(languages,button(language,()->browseLanguage(language)));
            list.addView(languages);space(list,5);
            LinearLayout more=row();
            for(String language:new String[]{"Haryanvi","Punjabi","All songs"})weight(more,button(language,()->browseLanguage(language)));
            list.addView(more);space(list,8);
            list.addView(text("Full songs open in YouTube Music or your browser. Availability, ads and background playback depend on that service.",12,MUTED,false));
            space(list,10);
            list.addView(text("Play open-license music in SHAHEERA",16,INK,true));
            list.addView(button("Search open-license audio here",this::searchOpenCatalog));
            space(list,6);
            if(online.isEmpty()){LinearLayout chips=row();for(String genre:new String[]{"Classical","Jazz","Instrumental"})weight(chips,button(genre,()->{search.setText(genre+" music");searchOpenCatalog();}));list.addView(chips);space(list,10);}
        }
        else status.setText(favorites.size()+" liked tracks");
        List<Track> source=tab.equals("Online")?online:tab.equals("Liked")?favorites:local;for(Track t:source)if(tab.equals("Online")||q.isEmpty()||(t.title+" "+t.artist).toLowerCase(Locale.ROOT).contains(q))shown.add(t);
        if(shown.isEmpty()){TextView empty=text(tab.equals("Online")?"Open-license results will appear here.":"No songs here yet.",14,MUTED,false);empty.setPadding(dp(8),dp(20),dp(8),dp(20));list.addView(empty);}
        for(int i=0;i<shown.size();i++){final int index=i;Track t=shown.get(i);LinearLayout item=row();item.setPadding(dp(8),dp(5),dp(2),dp(5));TextView glyph=text(t.online?"◉":"♫",22,PURPLE,true);glyph.setGravity(Gravity.CENTER);glyph.setBackground(bg(SURFACE,10));item.addView(glyph,new LinearLayout.LayoutParams(dp(44),dp(44)));LinearLayout words=col();words.setPadding(dp(10),0,dp(4),0);TextView title=text(t.title,15,INK,true);title.setMaxLines(2);title.setEllipsize(android.text.TextUtils.TruncateAt.END);words.addView(title);TextView detail=text(t.artist+(t.online?" · "+t.license:" · Offline"),11,MUTED,false);detail.setMaxLines(2);words.addView(detail);weight(item,words);words.setOnClickListener(v->playQueue(index));glyph.setOnClickListener(v->playQueue(index));item.addView(button(isFavorite(t.uri)?"♥":"♡",()->{toggleFavorite(t);renderList();updatePlayer();}));item.addView(button("⋯",()->trackOptions(t)));list.addView(item);}
    }
    private void submitSearch(){
        ((InputMethodManager)getSystemService(INPUT_METHOD_SERVICE)).hideSoftInputFromWindow(search.getWindowToken(),0);
        if(!tab.equals("Online")){renderList();return;}
        String q=search.getText().toString().trim();if(q.isEmpty()){search.setError("Enter a song or artist");return;}
        openMusicSearch(q);
    }
    private void browseLanguage(String language){String q=language.equals("All songs")?"popular music":language.equals("Marwadi")?"Marwadi Rajasthani songs":language+" songs";search.setText(q);submitSearch();}
    private void openMusicSearch(String query){
        Uri url=Uri.parse("https://music.youtube.com/search").buildUpon().appendQueryParameter("q",query).build();
        try{if(controller!=null&&controller.isPlaying())controller.pause();startActivity(new Intent(Intent.ACTION_VIEW,url));}catch(ActivityNotFoundException e){Toast.makeText(this,"Install a browser or YouTube Music to open this search.",Toast.LENGTH_LONG).show();}
    }
    private void searchOpenCatalog(){((InputMethodManager)getSystemService(INPUT_METHOD_SERVICE)).hideSoftInputFromWindow(search.getWindowToken(),0);if(!tab.equals("Online")){renderList();return;}String q=search.getText().toString().trim();if(q.isEmpty())return;int id=++request;online.clear();onlineStatus="Searching open music…";renderList();io.execute(()->{try{List<Track> found=CommonsCatalog.search(q);handler.post(()->{if(isDestroyed()||id!=request)return;online.clear();online.addAll(found);onlineStatus=found.size()+" open-license results";if(tab.equals("Online"))renderList();});}catch(Exception e){handler.post(()->{if(isDestroyed()||id!=request)return;onlineStatus="Could not connect. Try again.";if(tab.equals("Online"))renderList();});}});}
    private void pickFiles(){Intent i=new Intent(Intent.ACTION_OPEN_DOCUMENT);i.addCategory(Intent.CATEGORY_OPENABLE);i.setType("audio/*");i.putExtra(Intent.EXTRA_ALLOW_MULTIPLE,true);i.addFlags(Intent.FLAG_GRANT_READ_URI_PERMISSION|Intent.FLAG_GRANT_PERSISTABLE_URI_PERMISSION);try{startActivityForResult(i,PICK);}catch(ActivityNotFoundException e){Toast.makeText(this,"No file picker installed",Toast.LENGTH_SHORT).show();}}
    @Override protected void onActivityResult(int r,int result,Intent data){super.onActivityResult(r,result,data);if(r!=PICK||result!=RESULT_OK||data==null)return;List<Uri> selected=new ArrayList<>();if(data.getClipData()!=null){for(int i=0;i<data.getClipData().getItemCount();i++)selected.add(data.getClipData().getItemAt(i).getUri());}else if(data.getData()!=null)selected.add(data.getData());List<Uri> granted=new ArrayList<>();for(Uri u:selected){try{getContentResolver().takePersistableUriPermission(u,Intent.FLAG_GRANT_READ_URI_PERMISSION);granted.add(u);}catch(SecurityException e){Toast.makeText(this,"Cannot keep access to one selected file",Toast.LENGTH_SHORT).show();}}io.execute(()->{List<Track> imported=new ArrayList<>();for(Uri u:granted)imported.add(readTrack(u));handler.post(()->{if(isDestroyed())return;for(Track t:imported)if(find(local,t.uri)==null)local.add(t);save("local",local);showTab("Offline");});});}
    private Track readTrack(Uri u){String title="Audio file",artist="Unknown artist";try(Cursor c=getContentResolver().query(u,new String[]{OpenableColumns.DISPLAY_NAME},null,null,null)){if(c!=null&&c.moveToFirst())title=c.getString(0);}catch(Exception ignored){}MediaMetadataRetriever m=new MediaMetadataRetriever();try{m.setDataSource(this,u);String t=m.extractMetadata(MediaMetadataRetriever.METADATA_KEY_TITLE),a=m.extractMetadata(MediaMetadataRetriever.METADATA_KEY_ARTIST);if(t!=null&&!t.trim().isEmpty())title=t;if(a!=null&&!a.trim().isEmpty())artist=a;}catch(Exception ignored){}finally{try{m.release();}catch(Exception ignored){}}return new Track(title,artist,u.toString(),false,"","","");}
    private void playQueue(int index){if(controller==null){Toast.makeText(this,"Player is connecting. Tap again.",Toast.LENGTH_SHORT).show();return;}List<MediaItem> items=new ArrayList<>();for(Track t:shown)items.add(t.media());controller.setMediaItems(items,index,0);controller.prepare();controller.play();}
    private void togglePlay(){if(controller==null||controller.getMediaItemCount()==0)return;if(controller.getPlayWhenReady())controller.pause();else{if(controller.getPlaybackState()==Player.STATE_IDLE)controller.prepare();if(controller.getPlaybackState()==Player.STATE_ENDED)controller.seekToDefaultPosition();controller.play();}}
    private void updatePlayer(){if(controller==null||nowTitle==null)return;MediaItem item=controller.getCurrentMediaItem();if(item==null){nowTitle.setText("Nothing playing");nowArtist.setText("Choose a track");playButton.setText("▶");favoriteButton.setText("♡");if(!dragging)seek.setProgress(0);time.setText("0:00 / 0:00");return;}MediaMetadata m=controller.getMediaMetadata();nowTitle.setText(m.title==null?"Unknown track":m.title);nowArtist.setText(m.artist==null?"Unknown artist":m.artist);playButton.setText(controller.getPlayWhenReady()?"Ⅱ":"▶");favoriteButton.setText(isFavorite(item.mediaId)?"♥":"♡");repeatButton.setTextColor(controller.getRepeatMode()!=Player.REPEAT_MODE_OFF?PURPLE:INK);long duration=controller.getDuration(), pos=controller.getCurrentPosition();if(!dragging)seek.setProgress(duration>0?(int)Math.min(1000,pos*1000/duration):0);time.setText(format(pos)+" / "+format(duration));}
    private String format(long ms){long s=Math.max(0,ms)/1000;return String.format(Locale.ROOT,"%d:%02d",s/60,s%60);}
    private Track find(List<Track> tracks,String uri){for(Track t:tracks)if(t.uri.equals(uri))return t;return null;}
    private boolean isFavorite(String uri){return find(favorites,uri)!=null;}
    private void toggleFavorite(Track t){Track old=find(favorites,t.uri);if(old!=null)favorites.remove(old);else favorites.add(t);save("favorites",favorites);}
    private Track currentTrack(){if(controller==null||controller.getCurrentMediaItem()==null)return null;MediaItem item=controller.getCurrentMediaItem();for(List<Track> l:Arrays.asList(local,online,favorites)){Track t=find(l,item.mediaId);if(t!=null)return t;}MediaMetadata m=item.mediaMetadata;Bundle b=m.extras;return new Track(m.title==null?"Audio":m.title.toString(),m.artist==null?"Unknown artist":m.artist.toString(),item.mediaId,item.mediaId.startsWith("https://"),b==null?"":b.getString("license",""),b==null?"":b.getString("source",""),b==null?"":b.getString("licenseUrl",""));}
    private void favoriteCurrent(){Track t=currentTrack();if(t!=null){toggleFavorite(t);renderList();updatePlayer();}}
    private void currentCredits(){Track t=currentTrack();if(t!=null)trackOptions(t);}
    private void trackOptions(Track t){if(t.online){android.app.AlertDialog.Builder b=new android.app.AlertDialog.Builder(this).setTitle(t.title).setMessage(t.artist+"\n\nLicense: "+t.license+"\nSource: Wikimedia Commons\n\n"+t.source).setPositiveButton("Source & credits",(d,w)->open(t.source)).setNegativeButton("Close",null);if(t.licenseUrl.startsWith("https://"))b.setNeutralButton("License",(d,w)->open(t.licenseUrl));b.show();}else new android.app.AlertDialog.Builder(this).setTitle(t.title).setMessage(t.artist+"\nLocal audio file").setPositiveButton("Close",null).setNeutralButton("Remove from library",(d,w)->{Track x=find(local,t.uri);if(x!=null)local.remove(x);Track y=find(favorites,t.uri);if(y!=null)favorites.remove(y);save("local",local);save("favorites",favorites);renderList();updatePlayer();}).show();}
    private void open(String url){if(!url.startsWith("https://"))return;try{startActivity(new Intent(Intent.ACTION_VIEW,Uri.parse(url)));}catch(Exception ignored){}}
    private void about(){new android.app.AlertDialog.Builder(this).setTitle("SHAHEERA Music · v0.1").setMessage("Free SHAHEERA player with no built-in ads or account. Main online search opens YouTube Music, an external service with its own ads, availability and subscription rules. Open-license audio plays inside SHAHEERA from Wikimedia Commons. Local files and liked songs are stored on your device. No online downloads in this version.").setPositiveButton("Close",null).show();}
    private void load(String key,List<Track> target){try{JSONArray a=new JSONArray(getPreferences(MODE_PRIVATE).getString(key,"[]"));for(int i=0;i<a.length();i++)target.add(Track.from(a.getJSONObject(i)));}catch(Exception ignored){}}
    private void save(String key,List<Track> tracks){JSONArray a=new JSONArray();for(Track t:tracks)try{a.put(t.json());}catch(Exception ignored){}getPreferences(MODE_PRIVATE).edit().putString(key,a.toString()).apply();}
}
