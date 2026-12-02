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
    private final int BG=0xff101014, SURFACE=0xff22212a, PURPLE=0xffc9a3ff, INK=0xfff8f4ff, MUTED=0xffb5a9c9;
    private LinearLayout root, tabs, list, playerPanel, expandedPlayer, searchRow; private boolean expanded=false; private TextView heading, sub, status, nowTitle, nowArtist, playButton, favoriteButton, repeatButton, time; private EditText search; private SeekBar seek;
    private final List<Track> recent=new ArrayList<>();
    private final Map<String,List<Track>> playlists=new LinkedHashMap<>();
    private String selectedPlaylist="", lastPlayed="", artworkId="";
    private Artwork artwork; private ImageView miniArt, largeArt; private PulseView pulse; private TextView fullTitle,fullArtist,fullPlay,fullTime; private android.app.Dialog nowDialog; private SeekBar fullSeek; private boolean fullDragging; private String fullArtId=""; private int pendingTrack=-1; private List<Track> pendingQueue;
    private final List<Track> local=new ArrayList<>(), favorites=new ArrayList<>(), online=new ArrayList<>();
    private final ExecutorService io=Executors.newFixedThreadPool(2); private final Handler handler=new Handler(Looper.getMainLooper());
    private MediaController controller; private ListenableFuture<MediaController> controllerFuture; private final int PICK=101;
    private String tab="Home", onlineStatus="Find songs, artists and albums."; private int request=0; private boolean dragging=false; private List<Track> shown=new ArrayList<>();
    private final Player.Listener listener=new Player.Listener(){ @Override public void onEvents(Player p,Player.Events events){ updatePlayer(); } @Override public void onPlayerError(PlaybackException error){ Toast.makeText(MainActivity.this,"Cannot play this track. Check your connection or audio file.",Toast.LENGTH_LONG).show(); }};
    private final Runnable ticker=new Runnable(){public void run(){updatePlayer();handler.postDelayed(this,500);}};
    @Override public void onCreate(Bundle b){super.onCreate(b);load("local",local);load("favorites",favorites);load("recent",recent);loadPlaylists();artwork=new Artwork(this);build();showTab("Home");}
    @Override public void onStart(){super.onStart(); SessionToken token=new SessionToken(this,new ComponentName(this,PlaybackService.class)); controllerFuture=new MediaController.Builder(this,token).buildAsync(); final ListenableFuture<MediaController> pending=controllerFuture; pending.addListener(()->{if(controllerFuture!=pending)return;try{controller=pending.get();controller.addListener(listener);if(pendingQueue!=null){List<Track> queue=pendingQueue;int index=pendingTrack;pendingQueue=null;pendingTrack=-1;startQueue(queue,index);}updatePlayer();}catch(Exception e){Toast.makeText(this,"Player could not connect.",Toast.LENGTH_LONG).show();}},getMainExecutorCompat());handler.post(ticker);}
    private Executor getMainExecutorCompat(){return command->handler.post(command);}
    @Override public void onStop(){handler.removeCallbacks(ticker);if(pulse!=null)pulse.setPlaying(false);if(controller!=null)controller.removeListener(listener);if(controllerFuture!=null)MediaController.releaseFuture(controllerFuture);controllerFuture=null;controller=null;super.onStop();}
    @Override public void onDestroy(){io.shutdownNow();if(artwork!=null)artwork.close();super.onDestroy();}
    private int dp(float n){return (int)(n*getResources().getDisplayMetrics().density+.5f);}
    private LinearLayout col(){LinearLayout l=new LinearLayout(this);l.setOrientation(LinearLayout.VERTICAL);return l;}
    private LinearLayout row(){LinearLayout l=new LinearLayout(this);l.setOrientation(LinearLayout.HORIZONTAL);l.setGravity(Gravity.CENTER_VERTICAL);return l;}
    private GradientDrawable bg(int color,int radius){GradientDrawable d=new GradientDrawable();d.setColor(color);d.setCornerRadius(dp(radius));return d;}
    private TextView text(String s,int size,int color,boolean bold){TextView t=new TextView(this);t.setText(s);t.setTextColor(color);t.setTextSize(size);if(bold)t.setTypeface(Typeface.DEFAULT,Typeface.BOLD);return t;}
    private TextView button(String s,Runnable action){TextView t=text(s,14,INK,true);t.setGravity(Gravity.CENTER);t.setPadding(dp(12),dp(10),dp(12),dp(10));t.setMinHeight(dp(44));t.setBackground(bg(SURFACE,14));t.setOnClickListener(v->action.run());return t;}
    private void space(LinearLayout parent,int h){View v=new View(this);parent.addView(v,new LinearLayout.LayoutParams(1,dp(h)));}
    private void weight(LinearLayout parent,View child){parent.addView(child,new LinearLayout.LayoutParams(0,-2,1));}
    private void build(){
        root=col();root.setBackground(new GradientDrawable(GradientDrawable.Orientation.TOP_BOTTOM,new int[]{0xff241934,BG,BG}));root.setPadding(dp(16),dp(8),dp(16),dp(8));setContentView(root);root.setOnApplyWindowInsetsListener((v,i)->{v.setPadding(dp(16)+i.getSystemWindowInsetLeft(),dp(8)+i.getSystemWindowInsetTop(),dp(16)+i.getSystemWindowInsetRight(),dp(8)+i.getSystemWindowInsetBottom());return i;});
        LinearLayout brand=row();TextView logo=text("▮▮▮",20,PURPLE,true);brand.addView(logo);LinearLayout brandWords=col();brandWords.setPadding(dp(10),0,0,0);brandWords.addView(text("SHAHEERA",24,INK,true));brandWords.addView(text("F E E L  E V E R Y  B E A T",9,MUTED,true));weight(brand,brandWords);brand.addView(button("⚙",this::settings));root.addView(brand);space(root,16);
        tabs=row();
        heading=text("",25,INK,true);root.addView(heading);sub=text("",13,MUTED,false);root.addView(sub);space(root,10);
        searchRow=row();search=new EditText(this);search.setSingleLine(true);search.setTextSize(15);search.setTextColor(INK);search.setHintTextColor(MUTED);search.setPadding(dp(12),0,dp(12),0);search.setBackground(bg(SURFACE,12));search.setImeOptions(android.view.inputmethod.EditorInfo.IME_ACTION_SEARCH);searchRow.addView(search,new LinearLayout.LayoutParams(0,dp(48),1));TextView go=button("Search",this::submitSearch);searchRow.addView(go);root.addView(searchRow);
        search.setOnEditorActionListener((v,a,event)->{submitSearch();return true;});search.addTextChangedListener(new TextWatcher(){public void beforeTextChanged(CharSequence s,int a,int c,int f){}public void onTextChanged(CharSequence s,int a,int b,int c){if(tab.equals("Online")){request++;online.clear();onlineStatus="Search online or choose a matching song below.";}renderList();}public void afterTextChanged(Editable e){}});
        space(root,8);status=text("",12,MUTED,false);root.addView(status);
        ScrollView scroll=new ScrollView(this);scroll.setFillViewport(false);list=col();scroll.addView(list);root.addView(scroll,new LinearLayout.LayoutParams(-1,0,1));
        playerPanel=col();playerPanel.setPadding(dp(12),dp(10),dp(12),dp(8));playerPanel.setBackground(bg(0xff30263f,14));root.addView(playerPanel);
        LinearLayout now=row();miniArt=artwork.view();LinearLayout.LayoutParams coverSize=new LinearLayout.LayoutParams(dp(48),dp(48));coverSize.setMargins(0,0,dp(10),0);now.addView(miniArt,coverSize);LinearLayout labels=col();nowTitle=text("Nothing playing",16,INK,true);nowTitle.setSingleLine(true);nowTitle.setEllipsize(android.text.TextUtils.TruncateAt.END);labels.addView(nowTitle);nowArtist=text("Choose a track",12,MUTED,false);nowArtist.setMaxLines(1);labels.addView(nowArtist);weight(now,labels);favoriteButton=button("♡",this::favoriteCurrent);now.addView(favoriteButton);playButton=button("▶",this::togglePlay);now.addView(playButton);labels.setOnClickListener(v->toggleExpanded());miniArt.setOnClickListener(v->toggleExpanded());playerPanel.addView(now);expandedPlayer=col();playerPanel.addView(expandedPlayer);expandedPlayer.setVisibility(View.GONE);
        seek=new SeekBar(this);seek.setMax(1000);seek.setProgressTintList(ColorStateList.valueOf(PURPLE));seek.setThumbTintList(ColorStateList.valueOf(PURPLE));expandedPlayer.addView(seek);seek.setOnSeekBarChangeListener(new SeekBar.OnSeekBarChangeListener(){public void onProgressChanged(SeekBar s,int p,boolean user){}public void onStartTrackingTouch(SeekBar s){dragging=true;}public void onStopTrackingTouch(SeekBar s){if(controller!=null&&controller.getDuration()>0)controller.seekTo(controller.getDuration()*s.getProgress()/1000);dragging=false;}});
        time=text("0:00 / 0:00",11,MUTED,false);time.setGravity(Gravity.CENTER);expandedPlayer.addView(time);
        LinearLayout controls=row();repeatButton=button("↻",()->{if(controller!=null)controller.setRepeatMode(controller.getRepeatMode()==Player.REPEAT_MODE_OFF?Player.REPEAT_MODE_ALL:Player.REPEAT_MODE_OFF);});weight(controls,repeatButton);weight(controls,button("|◀",()->{if(controller!=null)controller.seekToPreviousMediaItem();}));weight(controls,button("⋯",this::currentCredits));weight(controls,button("▶|",()->{if(controller!=null)controller.seekToNextMediaItem();}));weight(controls,button("Stop",()->{if(controller!=null){controller.stop();controller.clearMediaItems();}}));expandedPlayer.addView(controls);space(root,6);root.addView(tabs);
    }
    private void toggleExpanded(){openNowPlaying();}
    private void openNowPlaying(){
        if(controller==null||controller.getCurrentMediaItem()==null){Toast.makeText(this,"Choose a song first",Toast.LENGTH_SHORT).show();return;}
        if(nowDialog!=null&&nowDialog.isShowing())return;
        nowDialog=new android.app.Dialog(this,android.R.style.Theme_Material_NoActionBar);
        ScrollView scroll=new ScrollView(this);scroll.setFillViewport(true);
        LinearLayout screen=col();screen.setPadding(dp(22),dp(18),dp(22),dp(20));screen.setBackground(new GradientDrawable(GradientDrawable.Orientation.TOP_BOTTOM,new int[]{0xff4b3265,0xff21182f,0xff101014}));
        screen.setOnApplyWindowInsetsListener((v,i)->{v.setPadding(dp(22)+i.getSystemWindowInsetLeft(),dp(12)+i.getSystemWindowInsetTop(),dp(22)+i.getSystemWindowInsetRight(),dp(12)+i.getSystemWindowInsetBottom());return i;});
        LinearLayout header=row();header.addView(button("⌄",()->nowDialog.dismiss()));TextView centered=text("NOW PLAYING",12,INK,true);centered.setGravity(Gravity.CENTER);weight(header,centered);header.addView(button("⋯",this::currentCredits));screen.addView(header);space(screen,20);
        largeArt=artwork.view();int side=Math.max(dp(120),Math.min(dp(320),getResources().getDisplayMetrics().widthPixels-dp(64)));LinearLayout.LayoutParams artSize=new LinearLayout.LayoutParams(side,side);artSize.gravity=Gravity.CENTER;screen.addView(largeArt,artSize);space(screen,18);
        fullTitle=text("",26,INK,true);fullTitle.setMaxLines(2);screen.addView(fullTitle);fullArtist=text("",15,MUTED,false);screen.addView(fullArtist);
        pulse=new PulseView(this);screen.addView(pulse,new LinearLayout.LayoutParams(-1,dp(62)));
        fullSeek=new SeekBar(this);fullSeek.setMax(1000);fullSeek.setProgressTintList(ColorStateList.valueOf(PURPLE));fullSeek.setThumbTintList(ColorStateList.valueOf(PURPLE));screen.addView(fullSeek);
        fullSeek.setOnSeekBarChangeListener(new SeekBar.OnSeekBarChangeListener(){public void onProgressChanged(SeekBar s,int n,boolean user){}public void onStartTrackingTouch(SeekBar s){fullDragging=true;}public void onStopTrackingTouch(SeekBar s){if(controller!=null&&controller.getDuration()>0)controller.seekTo(controller.getDuration()*s.getProgress()/1000);fullDragging=false;}});
        fullTime=text("",12,MUTED,false);fullTime.setGravity(Gravity.CENTER);screen.addView(fullTime);space(screen,12);
        LinearLayout buttons=row();weight(buttons,button("♡",this::favoriteCurrent));weight(buttons,button("|◀",()->{if(controller!=null)controller.seekToPreviousMediaItem();}));fullPlay=button("▶",this::togglePlay);fullPlay.setTextSize(26);fullPlay.setTextColor(0xff171120);fullPlay.setBackground(bg(PURPLE,40));buttons.addView(fullPlay,new LinearLayout.LayoutParams(dp(68),dp(68)));weight(buttons,button("▶|",()->{if(controller!=null)controller.seekToNextMediaItem();}));weight(buttons,button("↻",()->{if(controller!=null)controller.setRepeatMode(controller.getRepeatMode()==Player.REPEAT_MODE_OFF?Player.REPEAT_MODE_ALL:Player.REPEAT_MODE_OFF);}));screen.addView(buttons);space(screen,12);
        screen.addView(button("Back to library",()->nowDialog.dismiss()));scroll.addView(screen);nowDialog.setContentView(scroll);
        nowDialog.setOnDismissListener(d->{if(pulse!=null)pulse.setPlaying(false);pulse=null;largeArt=null;fullTitle=null;fullArtist=null;fullPlay=null;fullSeek=null;fullTime=null;fullArtId="";fullDragging=false;nowDialog=null;});
        nowDialog.show();updatePlayer();
    }
    private void refreshFullPlayer(MediaItem item){
        if(fullTitle==null)return;
        if(item==null){if(pulse!=null)pulse.setPlaying(false);fullTitle.setText("Nothing playing");fullArtist.setText("");fullPlay.setText("▶");return;}
        if(!item.mediaId.equals(fullArtId)){fullArtId=item.mediaId;artwork.reset(largeArt);if(fullArtId.startsWith("content:"))artwork.local(largeArt,fullArtId);largeArt.setAlpha(0.65f);largeArt.animate().alpha(1f).setDuration(260).start();}
        fullTitle.setText(nowTitle.getText());fullArtist.setText(nowArtist.getText());fullPlay.setText(controller.getPlayWhenReady()?"Ⅱ":"▶");pulse.setPlaying(controller.isPlaying());long duration=controller.getDuration(),pos=controller.getCurrentPosition();if(!fullDragging)fullSeek.setProgress(duration>0?(int)Math.min(1000,pos*1000/duration):0);fullTime.setText(format(pos)+" / "+format(duration));
    }
    private void showTab(String t){
        tab=t;tabs.removeAllViews();
        for(String n:new String[]{"Home","Online","Offline"}){
            boolean active=n.equals(t)||(n.equals("Offline")&&(t.equals("Liked")||t.equals("Playlists")||t.equals("Playlist")));
            String label=n.equals("Home")?"⌂  Home":n.equals("Online")?"⌕  Search":"▤  Library";
            TextView x=button(label,()->showTab(n));x.setTextColor(active?PURPLE:MUTED);x.setBackground(bg(active?0xff30263f:BG,10));
            LinearLayout.LayoutParams lp=new LinearLayout.LayoutParams(0,-2,1);lp.setMargins(dp(2),0,dp(2),0);tabs.addView(x,lp);
        }
        search.setText("");searchRow.setVisibility(t.equals("Home")?View.GONE:View.VISIBLE);
        search.setHint(t.equals("Online")?"Song, singer or album":"Find in your library");
        heading.setText(t.equals("Home")?"Good to hear you":t.equals("Online")?"Search":t.equals("Offline")?"Your Library":t.equals("Playlists")?"Playlists":t.equals("Playlist")?selectedPlaylist:"Liked songs");
        sub.setText(t.equals("Home")?"Your music. Your mood.":t.equals("Online")?"Search your library and open music":t.equals("Offline")?"Music saved on your device":t.equals("Playlist")?"Your saved audio tracks":t.equals("Playlists")?"Make your own collections":"Your favourites");
        renderList();
    }
    private void homeCards(){
        LinearLayout cards=row();homeCard(cards,"♥","Liked songs",favorites.size()+" tracks",0xff59377f,()->showTab("Liked"));homeCard(cards,"♫","On device",local.size()+" tracks",0xff263f4c,()->showTab("Offline"));list.addView(cards);space(list,8);
        LinearLayout more=row();homeCard(more,"▤","Playlists",playlists.size()+" collections",0xff343050,()->showTab("Playlists"));homeCard(more,"▶","Discover","Open music",0xff483044,()->showTab("Online"));list.addView(more);
        if(recent.isEmpty()&&!local.isEmpty()){space(list,12);list.addView(text("From your library",18,INK,true));for(int i=0;i<Math.min(3,local.size());i++){final int index=i;Track t=local.get(i);list.addView(button("▶  "+t.title,()->{shown=new ArrayList<>(local);playQueue(index);}));}}
    }
    private void homeCard(LinearLayout row,String icon,String title,String caption,int color,Runnable action){
        LinearLayout card=col();card.setPadding(dp(12),dp(12),dp(10),dp(12));card.setBackground(bg(color,16));card.addView(text(icon,24,PURPLE,true));space(card,5);card.addView(text(title,16,INK,true));card.addView(text(caption,11,MUTED,false));LinearLayout.LayoutParams lp=new LinearLayout.LayoutParams(0,-2,1);lp.setMargins(dp(3),0,dp(3),0);row.addView(card,lp);card.setOnClickListener(v->action.run());
    }
    private void libraryTabs(){
        LinearLayout choices=row();weight(choices,button("On device",()->showTab("Offline")));weight(choices,button("Liked",()->showTab("Liked")));weight(choices,button("Playlists",()->showTab("Playlists")));list.addView(choices);space(list,8);
    }
    private void renderList(){if(list==null)return;list.removeAllViews();shown=new ArrayList<>();String q=search.getText().toString().toLowerCase(Locale.ROOT).trim();
        if(tab.equals("Home")){LinearLayout hero=col();hero.setPadding(dp(16),dp(16),dp(16),dp(16));GradientDrawable g=new GradientDrawable(GradientDrawable.Orientation.TL_BR,new int[]{0xff533480,0xff2b1f43});g.setCornerRadius(dp(18));hero.setBackground(g);hero.addView(text("YOUR SOUND • YOUR SPACE",11,PURPLE,true));space(hero,8);hero.addView(text("Find your next favourite",28,INK,true));space(hero,12);hero.addView(button("⌕ Search any song",()->showTab("Online")));list.addView(hero);space(list,12);homeCards();space(list,16);list.addView(text("Recently played",18,INK,true));if(!recent.isEmpty())list.addView(button("Clear history",()->{recent.clear();save("recent",recent);renderList();}));status.setText(local.size()+" local · "+favorites.size()+" liked");}
        else if(tab.equals("Offline")){libraryTabs();list.addView(button("＋ Import audio files",this::pickFiles));space(list,6);status.setText(local.size()+" imported tracks · no internet needed");}
        else if(tab.equals("Online")){
            status.setText(onlineStatus);
            if(q.isEmpty()){
                list.addView(text("Find your music",20,INK,true));
                list.addView(text("Search by song, singer or album. Imported tracks and available open-license recordings play directly in SHAHEERA.",13,MUTED,false));
                space(list,10);list.addView(button("＋ Add songs from phone",this::pickFiles));
            }
        }
        else if(tab.equals("Playlists")){
            libraryTabs();status.setText(playlists.size()+" playlists");
            list.addView(button("＋ New playlist",()->createPlaylist(null)));
            for(String name:playlists.keySet()){
                LinearLayout p=row();weight(p,button(name+"  ·  "+playlists.get(name).size(),()->{selectedPlaylist=name;showTab("Playlist");}));
                p.addView(button("⋯",()->new android.app.AlertDialog.Builder(this).setTitle(name).setItems(new String[]{"Rename","Delete"},(d,w)->{if(w==0)renamePlaylist(name);else new android.app.AlertDialog.Builder(this).setMessage("Delete this playlist? Your audio files stay on the device.").setPositiveButton("Delete",(x,y)->{playlists.remove(name);savePlaylists();renderList();}).setNegativeButton("Cancel",null).show();}).show()));list.addView(p);
            }
            return;
        }
        else if(tab.equals("Playlist")){libraryTabs();status.setText("Your saved tracks");}
        else {libraryTabs();status.setText(favorites.size()+" liked tracks");}
        if(tab.equals("Online")){
            if(!q.isEmpty()){Map<String,Track> unique=new LinkedHashMap<>();for(List<Track> pool:Arrays.asList(local,favorites,recent,online)){for(Track track:pool)if(SearchRank.score(track,q)>0)unique.putIfAbsent(track.uri,track);}
                shown.addAll(unique.values());shown.sort((x,y)->Integer.compare(SearchRank.score(y,q),SearchRank.score(x,q)));}
        }else{List<Track> source=tab.equals("Liked")?favorites:tab.equals("Home")?recent:tab.equals("Playlist")?playlists.getOrDefault(selectedPlaylist,Collections.emptyList()):local;for(Track track:source)if(q.isEmpty()||SearchRank.score(track,q)>0)shown.add(track);}
        if(tab.equals("Online")&&!q.isEmpty()&&!shown.isEmpty())list.addView(text("Top matches",18,INK,true));
        if(shown.isEmpty()&&(!tab.equals("Online")||!q.isEmpty())){TextView empty=text(tab.equals("Online")?"No matching tracks in the available library or catalog yet.":"No songs here yet.",14,MUTED,false);empty.setPadding(dp(8),dp(20),dp(8),dp(20));list.addView(empty);}
        for(int i=0;i<shown.size();i++){final int index=i;Track t=shown.get(i);LinearLayout item=row();item.setPadding(dp(8),dp(9),dp(2),dp(9));item.setOnClickListener(v->playQueue(index));ImageView glyph=artwork.view();item.addView(glyph,new LinearLayout.LayoutParams(dp(48),dp(48)));if(!t.online)artwork.local(glyph,t.uri);LinearLayout words=col();words.setPadding(dp(10),0,dp(4),0);TextView title=text(t.title,15,INK,true);title.setMaxLines(2);title.setEllipsize(android.text.TextUtils.TruncateAt.END);words.addView(title);TextView detail=text(t.artist+(t.album.isEmpty()?"":" · "+t.album),11,MUTED,false);detail.setMaxLines(2);words.addView(detail);weight(item,words);words.setOnClickListener(v->playQueue(index));glyph.setOnClickListener(v->playQueue(index));item.addView(button(isFavorite(t.uri)?"♥":"♡",()->{toggleFavorite(t);renderList();updatePlayer();}));item.addView(button("⋯",()->trackOptions(t)));list.addView(item);}
        if(tab.equals("Online")&&!q.isEmpty()){space(list,14);list.addView(button("More music videos  ›",()->openVideoSearch(search.getText().toString().trim())));list.addView(text("Optional video catalog · provider controls and ads may appear.",12,MUTED,false));}
    }
    private void openVideoSearch(String q){if(controller!=null)controller.pause();pendingQueue=null;pendingTrack=-1;Intent i=new Intent(this,UniversalSearchActivity.class);i.putExtra("query",q);startActivity(i);}
    private void submitSearch(){
        ((InputMethodManager)getSystemService(INPUT_METHOD_SERVICE)).hideSoftInputFromWindow(search.getWindowToken(),0);
        if(!tab.equals("Online")){renderList();return;}
        String q=search.getText().toString().trim();if(SearchRank.normalize(q).isEmpty()){search.setError("Enter a song, singer or album");return;}
        int id=++request;online.clear();onlineStatus="Searching available open music…";renderList();
        final int limit=Artwork.dataSaver(this)?12:30;
        final int[] complete={0},failed={0};
        for(int provider=0;provider<2;provider++){final int source=provider;io.execute(()->{
            List<Track> found;boolean success=true;
            try{found=source==0?AudiusCatalog.search(q,limit):CommonsCatalog.search(q,limit);}catch(Exception e){found=Collections.emptyList();success=false;}
            final List<Track> results=found;final boolean ok=success;
            handler.post(()->{if(isDestroyed()||id!=request||!tab.equals("Online"))return;
                complete[0]++;if(!ok)failed[0]++;for(Track track:results)if(SearchRank.score(track,q)>0&&find(online,track.uri)==null)online.add(track);
                onlineStatus=complete[0]<2?"Searching more music…":failed[0]==2?"Online sources unavailable. Your library still works.":online.isEmpty()?"No matching free recordings found. Your local matches are still available.":failed[0]>0?"Matching recordings · one source unavailable":"Available free recordings and your library";
                renderList();
            });
        });}
    }
    private void pickFiles(){Intent i=new Intent(Intent.ACTION_OPEN_DOCUMENT);i.addCategory(Intent.CATEGORY_OPENABLE);i.setType("audio/*");i.putExtra(Intent.EXTRA_ALLOW_MULTIPLE,true);i.addFlags(Intent.FLAG_GRANT_READ_URI_PERMISSION|Intent.FLAG_GRANT_PERSISTABLE_URI_PERMISSION);try{startActivityForResult(i,PICK);}catch(ActivityNotFoundException e){Toast.makeText(this,"No file picker installed",Toast.LENGTH_SHORT).show();}}
    @Override protected void onActivityResult(int r,int result,Intent data){super.onActivityResult(r,result,data);if(r!=PICK||result!=RESULT_OK||data==null)return;List<Uri> selected=new ArrayList<>();if(data.getClipData()!=null){for(int i=0;i<data.getClipData().getItemCount();i++)selected.add(data.getClipData().getItemAt(i).getUri());}else if(data.getData()!=null)selected.add(data.getData());List<Uri> granted=new ArrayList<>();for(Uri u:selected){try{getContentResolver().takePersistableUriPermission(u,Intent.FLAG_GRANT_READ_URI_PERMISSION);granted.add(u);}catch(SecurityException e){Toast.makeText(this,"Cannot keep access to one selected file",Toast.LENGTH_SHORT).show();}}io.execute(()->{List<Track> imported=new ArrayList<>();for(Uri u:granted)imported.add(readTrack(u));handler.post(()->{if(isDestroyed())return;for(Track t:imported)if(find(local,t.uri)==null)local.add(t);save("local",local);showTab("Offline");});});}
    private Track readTrack(Uri u){String title="Audio file",artist="Unknown artist",album="";try(Cursor c=getContentResolver().query(u,new String[]{OpenableColumns.DISPLAY_NAME},null,null,null)){if(c!=null&&c.moveToFirst())title=c.getString(0);}catch(Exception ignored){}MediaMetadataRetriever m=new MediaMetadataRetriever();try{m.setDataSource(this,u);String t=m.extractMetadata(MediaMetadataRetriever.METADATA_KEY_TITLE),a=m.extractMetadata(MediaMetadataRetriever.METADATA_KEY_ARTIST);if(t!=null&&!t.trim().isEmpty())title=t;if(a!=null&&!a.trim().isEmpty())artist=a;String al=m.extractMetadata(MediaMetadataRetriever.METADATA_KEY_ALBUM);if(al!=null)album=al.trim();}catch(Exception ignored){}finally{try{m.release();}catch(Exception ignored){}}return new Track(title,artist,u.toString(),false,"","","",album);}
    private void playQueue(int index){List<Track> queue=new ArrayList<>(shown);if(index<0||index>=queue.size())return;if(controller==null){pendingQueue=queue;pendingTrack=index;Toast.makeText(this,"Connecting player…",Toast.LENGTH_SHORT).show();return;}startQueue(queue,index);}
    private void startQueue(List<Track> queue,int index){if(controller==null||index<0||index>=queue.size())return;List<MediaItem> items=new ArrayList<>();for(Track t:queue)items.add(t.media());controller.setMediaItems(items,index,0);controller.prepare();controller.play();updatePlayer();openNowPlaying();}
    private void togglePlay(){if(controller==null||controller.getMediaItemCount()==0)return;if(controller.getPlayWhenReady())controller.pause();else{if(controller.getPlaybackState()==Player.STATE_IDLE)controller.prepare();if(controller.getPlaybackState()==Player.STATE_ENDED)controller.seekToDefaultPosition();controller.play();}}
    private void updatePlayer(){if(controller==null||nowTitle==null)return;MediaItem item=controller.getCurrentMediaItem();if(item==null){if(!artworkId.isEmpty()){artworkId="";artwork.reset(miniArt);}lastPlayed="";nowTitle.setText("Nothing playing");nowArtist.setText("Choose a track");playButton.setText("▶");favoriteButton.setText("♡");if(!dragging)seek.setProgress(0);time.setText("0:00 / 0:00");refreshFullPlayer(null);return;}if(!item.mediaId.equals(artworkId)){artworkId=item.mediaId;artwork.reset(miniArt);if(artworkId.startsWith("content:"))artwork.local(miniArt,artworkId);}
        if(controller.isPlaying()&&!item.mediaId.equals(lastPlayed)){lastPlayed=item.mediaId;Track t=currentTrack();if(t!=null){Track existing=find(recent,t.uri);if(existing!=null)recent.remove(existing);recent.add(0,t);while(recent.size()>50)recent.remove(recent.size()-1);save("recent",recent);if(tab.equals("Home"))renderList();}}
        MediaMetadata m=controller.getMediaMetadata();nowTitle.setText(m.title==null?"Unknown track":m.title);nowArtist.setText(m.artist==null?"Unknown artist":m.artist);playButton.setText(controller.getPlayWhenReady()?"Ⅱ":"▶");favoriteButton.setText(isFavorite(item.mediaId)?"♥":"♡");repeatButton.setTextColor(controller.getRepeatMode()!=Player.REPEAT_MODE_OFF?PURPLE:INK);long duration=controller.getDuration(), pos=controller.getCurrentPosition();if(!dragging)seek.setProgress(duration>0?(int)Math.min(1000,pos*1000/duration):0);time.setText(format(pos)+" / "+format(duration));refreshFullPlayer(item);}
    private String format(long ms){long s=Math.max(0,ms)/1000;return String.format(Locale.ROOT,"%d:%02d",s/60,s%60);}
    private Track find(List<Track> tracks,String uri){for(Track t:tracks)if(t.uri.equals(uri))return t;return null;}
    private boolean isFavorite(String uri){return find(favorites,uri)!=null;}
    private void toggleFavorite(Track t){Track old=find(favorites,t.uri);if(old!=null)favorites.remove(old);else favorites.add(t);save("favorites",favorites);}
    private Track currentTrack(){if(controller==null||controller.getCurrentMediaItem()==null)return null;MediaItem item=controller.getCurrentMediaItem();for(List<Track> l:Arrays.asList(local,online,favorites,recent)){Track t=find(l,item.mediaId);if(t!=null)return t;}MediaMetadata m=item.mediaMetadata;Bundle b=m.extras;return new Track(m.title==null?"Audio":m.title.toString(),m.artist==null?"Unknown artist":m.artist.toString(),item.mediaId,item.mediaId.startsWith("https://"),b==null?"":b.getString("license",""),b==null?"":b.getString("source",""),b==null?"":b.getString("licenseUrl",""));}
    private void favoriteCurrent(){Track t=currentTrack();if(t!=null){toggleFavorite(t);renderList();updatePlayer();}}
    private void currentCredits(){Track t=currentTrack();if(t!=null)trackOptions(t);}
    private void trackOptions(Track t){
        ArrayList<String> actions=new ArrayList<>(Arrays.asList("Add to playlist","Track details"));
        if(tab.equals("Playlist"))actions.add("Remove from this playlist");
        new android.app.AlertDialog.Builder(this).setTitle(t.title).setItems(actions.toArray(new String[0]),(d,w)->{
            if(w==0)addToPlaylist(t);else if(w==1)trackDetails(t);else{List<Track> p=playlists.get(selectedPlaylist);if(p!=null){Track old=find(p,t.uri);if(old!=null)p.remove(old);savePlaylists();renderList();}}
        }).show();
    }
    private void trackDetails(Track t){if(t.online){android.app.AlertDialog.Builder b=new android.app.AlertDialog.Builder(this).setTitle(t.title).setMessage(t.artist+"\n\nLicense: "+t.license+"\nSource: "+(t.uri.startsWith("https://api.audius.co/")?"Audius":"Wikimedia Commons")+"\n\n"+t.source).setPositiveButton("Source & credits",(d,w)->open(t.source)).setNegativeButton("Close",null);if(t.licenseUrl.startsWith("https://"))b.setNeutralButton("License",(d,w)->open(t.licenseUrl));b.show();}else new android.app.AlertDialog.Builder(this).setTitle(t.title).setMessage(t.artist+"\nLocal audio file").setPositiveButton("Close",null).setNeutralButton("Remove from library",(d,w)->{Track x=find(local,t.uri);if(x!=null)local.remove(x);Track y=find(favorites,t.uri);if(y!=null)favorites.remove(y);save("local",local);save("favorites",favorites);recent.removeIf(z->z.uri.equals(t.uri));for(List<Track> p:playlists.values())p.removeIf(z->z.uri.equals(t.uri));save("recent",recent);savePlaylists();renderList();updatePlayer();}).show();}
    private void open(String url){if(!url.startsWith("https://"))return;try{startActivity(new Intent(Intent.ACTION_VIEW,Uri.parse(url)));}catch(Exception ignored){}}
    private void settings(){
        boolean enabled=Artwork.dataSaver(this);
        new android.app.AlertDialog.Builder(this).setTitle("Settings").setMultiChoiceItems(new String[]{"Data Saver — smaller online searches"},new boolean[]{enabled},(d,w,checked)->Artwork.setDataSaver(this,checked)).setPositiveButton("Done",null).setNeutralButton("About", (d,w)->about()).show();
    }
    private void loadPlaylists(){
        try{JSONObject data=new JSONObject(getPreferences(MODE_PRIVATE).getString("playlists","{}"));Iterator<String> names=data.keys();while(names.hasNext()){String name=names.next();JSONArray arr=data.getJSONArray(name);List<Track> tracks=new ArrayList<>();for(int i=0;i<arr.length();i++)tracks.add(Track.from(arr.getJSONObject(i)));playlists.put(name,tracks);}}catch(Exception ignored){}
    }
    private void savePlaylists(){JSONObject data=new JSONObject();for(Map.Entry<String,List<Track>> e:playlists.entrySet()){JSONArray arr=new JSONArray();for(Track t:e.getValue())try{arr.put(t.json());}catch(Exception ignored){}try{data.put(e.getKey(),arr);}catch(Exception ignored){}}getPreferences(MODE_PRIVATE).edit().putString("playlists",data.toString()).apply();}
    private void createPlaylist(Track track){EditText input=new EditText(this);input.setSingleLine();input.setHint("Playlist name");new android.app.AlertDialog.Builder(this).setTitle("New playlist").setView(input).setPositiveButton("Create",(d,w)->{String name=input.getText().toString().trim();if(name.isEmpty()||playlists.containsKey(name)){Toast.makeText(this,"Choose a unique playlist name",Toast.LENGTH_SHORT).show();return;}List<Track> p=new ArrayList<>();if(track!=null)p.add(track);playlists.put(name,p);savePlaylists();renderList();Toast.makeText(this,"Playlist saved",Toast.LENGTH_SHORT).show();}).setNegativeButton("Cancel",null).show();}
    private void renamePlaylist(String old){EditText input=new EditText(this);input.setSingleLine();input.setText(old);new android.app.AlertDialog.Builder(this).setTitle("Rename playlist").setView(input).setPositiveButton("Save",(d,w)->{String name=input.getText().toString().trim();if(name.equals(old))return;if(name.isEmpty()||playlists.containsKey(name)){Toast.makeText(this,"Choose a unique playlist name",Toast.LENGTH_SHORT).show();return;}List<Track> p=playlists.remove(old);if(p!=null)playlists.put(name,p);savePlaylists();renderList();}).setNegativeButton("Cancel",null).show();}
    private void addToPlaylist(Track track){ArrayList<String> names=new ArrayList<>(playlists.keySet());names.add("＋ New playlist");new android.app.AlertDialog.Builder(this).setTitle("Add to playlist").setItems(names.toArray(new String[0]),(d,w)->{if(w==names.size()-1){createPlaylist(track);return;}List<Track> p=playlists.get(names.get(w));if(p!=null&&find(p,track.uri)==null){p.add(track);savePlaylists();renderList();}Toast.makeText(this,"Saved to playlist",Toast.LENGTH_SHORT).show();}).show();}
    private void about(){new android.app.AlertDialog.Builder(this).setTitle("SHAHEERA Music · v0.6").setMessage("Personal music player. Native audio has no SHAHEERA ads or account. Available recordings come from Audius and Wikimedia Commons; credits are in Track details. Optional music videos use the official YouTube player, with its branding, ads and restrictions. Your library, history and playlists are stored on your device.").setPositiveButton("Close",null).show();}
    private void load(String key,List<Track> target){try{JSONArray a=new JSONArray(getPreferences(MODE_PRIVATE).getString(key,"[]"));for(int i=0;i<a.length();i++)target.add(Track.from(a.getJSONObject(i)));}catch(Exception ignored){}}
    private void save(String key,List<Track> tracks){JSONArray a=new JSONArray();for(Track t:tracks)try{a.put(t.json());}catch(Exception ignored){}getPreferences(MODE_PRIVATE).edit().putString(key,a.toString()).apply();}
}
