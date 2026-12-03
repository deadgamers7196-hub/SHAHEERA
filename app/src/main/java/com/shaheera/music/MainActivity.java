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
    private final int BG=0xff121212, SURFACE=0xff282828, PURPLE=0xffc9a3ff, INK=0xfffafafa, MUTED=0xffb3b3b3;
    private LinearLayout root, tabs, list, playerPanel, expandedPlayer, searchRow; private boolean expanded=false; private ProgressBar miniBar; private TextView heading, sub, status, nowTitle, nowArtist, playButton, favoriteButton, repeatButton, time; private EditText search; private SeekBar seek;
    private final List<Track> recent=new ArrayList<>();
    private final Map<String,List<Track>> playlists=new LinkedHashMap<>();
    private String selectedPlaylist="", lastPlayed="", artworkId="";
    private boolean libraryGrid=false, libraryAZ=false; private TextView screenTitle,fullHeart,fullShuffle,fullRepeat; private LinearLayout headerBar; private ImageView backgroundArt; private CanvasMotion motion; private Artwork artwork; private ImageView miniArt, largeArt; private PulseView pulse; private TextView fullTitle,fullArtist,fullPlay,fullTime; private android.app.Dialog nowDialog; private SeekBar fullSeek; private boolean fullDragging; private String fullArtId=""; private int pendingTrack=-1; private List<Track> pendingQueue;
    private final List<Track> local=new ArrayList<>(), favorites=new ArrayList<>(), online=new ArrayList<>();
    private final ExecutorService io=Executors.newFixedThreadPool(2); private final Handler handler=new Handler(Looper.getMainLooper());
    private MediaController controller; private ListenableFuture<MediaController> controllerFuture; private final int PICK=101;
    private String tab="Home", onlineStatus="Find songs, artists and albums."; private int request=0; private boolean dragging=false; private List<Track> shown=new ArrayList<>();
    private final Player.Listener listener=new Player.Listener(){ @Override public void onEvents(Player p,Player.Events events){ updatePlayer(); } @Override public void onPlayerError(PlaybackException error){ Toast.makeText(MainActivity.this,"Cannot play this track. Check your connection or audio file.",Toast.LENGTH_LONG).show(); }};
    private final Runnable ticker=new Runnable(){public void run(){updatePlayer();handler.postDelayed(this,500);}};
    @Override public void onCreate(Bundle b){super.onCreate(b);load("local",local);load("favorites",favorites);load("recent",recent);loadPlaylists();artwork=new Artwork(this);build();showTab("Home");}
    @Override public void onStart(){super.onStart(); SessionToken token=new SessionToken(this,new ComponentName(this,PlaybackService.class)); controllerFuture=new MediaController.Builder(this,token).buildAsync(); final ListenableFuture<MediaController> pending=controllerFuture; pending.addListener(()->{if(controllerFuture!=pending)return;try{controller=pending.get();controller.addListener(listener);if(pendingQueue!=null){List<Track> queue=pendingQueue;int index=pendingTrack;pendingQueue=null;pendingTrack=-1;startQueue(queue,index);}updatePlayer();}catch(Exception e){Toast.makeText(this,"Player could not connect.",Toast.LENGTH_LONG).show();}},getMainExecutorCompat());handler.post(ticker);}
    private Executor getMainExecutorCompat(){return command->handler.post(command);}
    @Override public void onStop(){handler.removeCallbacks(ticker);if(pulse!=null)pulse.setPlaying(false);if(motion!=null)motion.setPlaying(false);if(controller!=null)controller.removeListener(listener);if(controllerFuture!=null)MediaController.releaseFuture(controllerFuture);controllerFuture=null;controller=null;super.onStop();}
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
        root=col();root.setBackgroundColor(BG);root.setPadding(dp(16),dp(8),dp(16),dp(8));setContentView(root);root.setOnApplyWindowInsetsListener((v,i)->{v.setPadding(dp(16)+i.getSystemWindowInsetLeft(),dp(8)+i.getSystemWindowInsetTop(),dp(16)+i.getSystemWindowInsetRight(),dp(8)+i.getSystemWindowInsetBottom());return i;});
        headerBar=row();TextView logo=text("S",20,0xff171120,true);logo.setGravity(Gravity.CENTER);logo.setBackground(bg(PURPLE,50));headerBar.addView(logo,new LinearLayout.LayoutParams(dp(44),dp(44)));logo.setOnClickListener(v->settings());screenTitle=text("SHAHEERA",24,INK,true);screenTitle.setPadding(dp(14),0,0,0);weight(headerBar,screenTitle);headerBar.addView(iconButton("search","Search",()->{showTab("Online");search.requestFocus();((InputMethodManager)getSystemService(INPUT_METHOD_SERVICE)).showSoftInput(search,InputMethodManager.SHOW_IMPLICIT);}));headerBar.addView(iconButton("plus","Create",this::createMenu));root.addView(headerBar);space(root,12);
        tabs=row();
        heading=text("",25,INK,true);sub=text("",13,MUTED,false);
        searchRow=row();search=new EditText(this);search.setSingleLine(true);search.setTextSize(15);search.setTextColor(0xff171717);search.setHintTextColor(0xff555555);search.setPadding(dp(12),0,dp(12),0);search.setBackground(bg(0xfffafafa,7));search.setImeOptions(android.view.inputmethod.EditorInfo.IME_ACTION_SEARCH);searchRow.addView(search,new LinearLayout.LayoutParams(0,dp(48),1));TextView go=button("Go",this::submitSearch);searchRow.addView(go);root.addView(searchRow);
        search.setOnEditorActionListener((v,a,event)->{submitSearch();return true;});search.addTextChangedListener(new TextWatcher(){public void beforeTextChanged(CharSequence s,int a,int c,int f){}public void onTextChanged(CharSequence s,int a,int b,int c){if(tab.equals("Online")){request++;online.clear();onlineStatus="Search online or choose a matching song below.";}renderList();}public void afterTextChanged(Editable e){}});
        space(root,8);status=text("",12,MUTED,false);root.addView(status);
        ScrollView scroll=new ScrollView(this);scroll.setFillViewport(false);list=col();scroll.addView(list);root.addView(scroll,new LinearLayout.LayoutParams(-1,0,1));
        playerPanel=col();playerPanel.setPadding(dp(12),dp(10),dp(12),dp(8));playerPanel.setBackground(bg(0xff3d304a,9));root.addView(playerPanel);playerPanel.setVisibility(View.GONE);
        LinearLayout now=row();miniArt=artwork.view();LinearLayout.LayoutParams coverSize=new LinearLayout.LayoutParams(dp(48),dp(48));coverSize.setMargins(0,0,dp(10),0);now.addView(miniArt,coverSize);LinearLayout labels=col();nowTitle=text("Nothing playing",16,INK,true);nowTitle.setSingleLine(true);nowTitle.setEllipsize(android.text.TextUtils.TruncateAt.END);labels.addView(nowTitle);nowArtist=text("Choose a track",12,MUTED,false);nowArtist.setMaxLines(1);labels.addView(nowArtist);weight(now,labels);favoriteButton=button("♡",this::favoriteCurrent);favoriteButton.setBackgroundColor(Color.TRANSPARENT);now.addView(favoriteButton);playButton=button("▶",this::togglePlay);playButton.setBackgroundColor(Color.TRANSPARENT);now.addView(playButton);labels.setOnClickListener(v->toggleExpanded());miniArt.setOnClickListener(v->toggleExpanded());playerPanel.addView(now);ProgressBar miniProgress=new ProgressBar(this,null,android.R.attr.progressBarStyleHorizontal);miniProgress.setMax(1000);miniProgress.setProgressTintList(ColorStateList.valueOf(INK));playerPanel.addView(miniProgress,new LinearLayout.LayoutParams(-1,dp(3)));miniBar=miniProgress;expandedPlayer=col();playerPanel.addView(expandedPlayer);expandedPlayer.setVisibility(View.GONE);
        seek=new SeekBar(this);seek.setMax(1000);seek.setProgressTintList(ColorStateList.valueOf(PURPLE));seek.setThumbTintList(ColorStateList.valueOf(PURPLE));expandedPlayer.addView(seek);seek.setOnSeekBarChangeListener(new SeekBar.OnSeekBarChangeListener(){public void onProgressChanged(SeekBar s,int p,boolean user){}public void onStartTrackingTouch(SeekBar s){dragging=true;}public void onStopTrackingTouch(SeekBar s){if(controller!=null&&controller.getDuration()>0)controller.seekTo(controller.getDuration()*s.getProgress()/1000);dragging=false;}});
        time=text("0:00 / 0:00",11,MUTED,false);time.setGravity(Gravity.CENTER);expandedPlayer.addView(time);
        LinearLayout controls=row();repeatButton=button("↻",()->{if(controller!=null)controller.setRepeatMode(controller.getRepeatMode()==Player.REPEAT_MODE_OFF?Player.REPEAT_MODE_ALL:Player.REPEAT_MODE_OFF);});weight(controls,repeatButton);weight(controls,button("|◀",()->{if(controller!=null)controller.seekToPreviousMediaItem();}));weight(controls,button("⋯",this::currentCredits));weight(controls,button("▶|",()->{if(controller!=null)controller.seekToNextMediaItem();}));weight(controls,button("Stop",()->{if(controller!=null){controller.stop();controller.clearMediaItems();}}));expandedPlayer.addView(controls);space(root,6);root.addView(tabs);
    }
    private void toggleExpanded(){openNowPlaying();}
    private void openNowPlaying(){
        if(controller==null||controller.getCurrentMediaItem()==null){Toast.makeText(this,"Choose a song first",Toast.LENGTH_SHORT).show();return;}
        if(nowDialog!=null&&nowDialog.isShowing())return;
        nowDialog=new android.app.Dialog(this,android.R.style.Theme_Material_NoActionBar);
        FrameLayout canvas=new FrameLayout(this);canvas.setBackgroundColor(0xff15111c);
        backgroundArt=artwork.view();backgroundArt.setAlpha(.52f);canvas.addView(backgroundArt,new FrameLayout.LayoutParams(-1,-1));
        motion=new CanvasMotion(this);canvas.addView(motion,new FrameLayout.LayoutParams(-1,-1));
        View shade=new View(this);shade.setBackground(new GradientDrawable(GradientDrawable.Orientation.TOP_BOTTOM,new int[]{0x33101010,0x00101010,0xd9101010,0xff101010}));canvas.addView(shade,new FrameLayout.LayoutParams(-1,-1));
        LinearLayout screen=col();screen.setPadding(dp(22),dp(18),dp(22),dp(20));canvas.addView(screen,new FrameLayout.LayoutParams(-1,-1));
        screen.setOnApplyWindowInsetsListener((v,i)->{v.setPadding(dp(22)+i.getSystemWindowInsetLeft(),dp(12)+i.getSystemWindowInsetTop(),dp(22)+i.getSystemWindowInsetRight(),dp(12)+i.getSystemWindowInsetBottom());return i;});
        LinearLayout header=row();header.addView(iconButton("down","Minimize",()->nowDialog.dismiss()));TextView centered=text("NOW PLAYING · SHAHEERA",11,INK,true);centered.setGravity(Gravity.CENTER);weight(header,centered);header.addView(iconButton("more","Track options",this::currentCredits));screen.addView(header);
        screen.addView(new View(this),new LinearLayout.LayoutParams(1,0,1));
        pulse=new PulseView(this);screen.addView(pulse,new LinearLayout.LayoutParams(-1,dp(45)));
        LinearLayout metadata=row();largeArt=artwork.view();metadata.addView(largeArt,new LinearLayout.LayoutParams(dp(56),dp(56)));LinearLayout labels=col();labels.setPadding(dp(12),0,dp(8),0);fullTitle=text("",22,INK,true);fullTitle.setMaxLines(2);labels.addView(fullTitle);fullArtist=text("",14,MUTED,false);fullArtist.setMaxLines(1);labels.addView(fullArtist);weight(metadata,labels);fullHeart=button("♡",this::favoriteCurrent);fullHeart.setBackgroundColor(Color.TRANSPARENT);fullHeart.setTextSize(25);metadata.addView(fullHeart);screen.addView(metadata);space(screen,8);
        fullSeek=new SeekBar(this);fullSeek.setMax(1000);fullSeek.setProgressTintList(ColorStateList.valueOf(INK));fullSeek.setThumbTintList(ColorStateList.valueOf(INK));screen.addView(fullSeek);
        fullSeek.setOnSeekBarChangeListener(new SeekBar.OnSeekBarChangeListener(){public void onProgressChanged(SeekBar s,int n,boolean user){}public void onStartTrackingTouch(SeekBar s){fullDragging=true;}public void onStopTrackingTouch(SeekBar s){if(controller!=null&&controller.getDuration()>0)controller.seekTo(controller.getDuration()*s.getProgress()/1000);fullDragging=false;}});
        fullTime=text("",12,MUTED,false);screen.addView(fullTime);space(screen,10);
        LinearLayout buttons=row();fullShuffle=plainControl("⇄",()->{if(controller!=null){controller.setShuffleModeEnabled(!controller.getShuffleModeEnabled());updatePlayer();}});weight(buttons,fullShuffle);weight(buttons,plainControl("|◀",()->{if(controller!=null)controller.seekToPreviousMediaItem();}));fullPlay=button("▶",this::togglePlay);fullPlay.setTextSize(28);fullPlay.setTextColor(0xff111111);fullPlay.setBackground(bg(INK,50));buttons.addView(fullPlay,new LinearLayout.LayoutParams(dp(72),dp(72)));weight(buttons,plainControl("▶|",()->{if(controller!=null)controller.seekToNextMediaItem();}));fullRepeat=plainControl("↻",()->{if(controller!=null){controller.setRepeatMode(controller.getRepeatMode()==Player.REPEAT_MODE_OFF?Player.REPEAT_MODE_ALL:Player.REPEAT_MODE_OFF);updatePlayer();}});weight(buttons,fullRepeat);screen.addView(buttons);space(screen,12);
        LinearLayout extra=row();weight(extra,plainControl("＋ Playlist",()->{Track t=currentTrack();if(t!=null)addToPlaylist(t);}));weight(extra,plainControl("☰ Queue",this::showQueue));screen.addView(extra);space(screen,8);
        nowDialog.setContentView(canvas);
        nowDialog.setOnDismissListener(d->{if(pulse!=null)pulse.setPlaying(false);if(motion!=null)motion.setPlaying(false);motion=null;backgroundArt=null;pulse=null;largeArt=null;fullTitle=null;fullArtist=null;fullPlay=null;fullSeek=null;fullTime=null;fullHeart=null;fullShuffle=null;fullRepeat=null;fullArtId="";fullDragging=false;nowDialog=null;});
        nowDialog.show();updatePlayer();
    }
    private TextView plainControl(String title,Runnable action){TextView v=button(title,action);v.setBackgroundColor(Color.TRANSPARENT);v.setTextSize(title.length()>5?13:22);return v;}
    private void showQueue(){if(controller==null)return;String[] names=new String[controller.getMediaItemCount()];for(int i=0;i<names.length;i++){CharSequence n=controller.getMediaItemAt(i).mediaMetadata.title;names[i]=(i==controller.getCurrentMediaItemIndex()?"▶  ":"")+(n==null?"Track":n.toString());}new android.app.AlertDialog.Builder(this).setTitle("Queue").setItems(names,(d,w)->{if(controller!=null){controller.seekToDefaultPosition(w);controller.play();}}).setNegativeButton("Close",null).show();}
    private void refreshFullPlayer(MediaItem item){
        if(fullTitle==null)return;
        if(item==null){if(motion!=null)motion.setPlaying(false);if(pulse!=null)pulse.setPlaying(false);fullTitle.setText("Nothing playing");fullArtist.setText("");fullPlay.setText("▶");return;}
        if(!item.mediaId.equals(fullArtId)){fullArtId=item.mediaId;artwork.reset(largeArt);artwork.reset(backgroundArt);if(fullArtId.startsWith("content:")){artwork.local(largeArt,fullArtId);artwork.local(backgroundArt,fullArtId);}largeArt.setAlpha(0.65f);largeArt.animate().alpha(1f).setDuration(260).start();}
        fullTitle.setText(nowTitle.getText());fullArtist.setText(nowArtist.getText());fullPlay.setText(controller.getPlayWhenReady()?"Ⅱ":"▶");pulse.setPlaying(controller.isPlaying());motion.setPlaying(controller.isPlaying());fullHeart.setText(isFavorite(item.mediaId)?"♥":"♡");fullShuffle.setTextColor(controller.getShuffleModeEnabled()?PURPLE:INK);fullRepeat.setTextColor(controller.getRepeatMode()!=Player.REPEAT_MODE_OFF?PURPLE:INK);long duration=controller.getDuration(),pos=controller.getCurrentPosition();if(!fullDragging)fullSeek.setProgress(duration>0?(int)Math.min(1000,pos*1000/duration):0);fullTime.setText(format(pos)+" / "+format(duration));
    }
    private View iconButton(String icon,String label,Runnable click){NavGlyph glyph=new NavGlyph(this,icon,INK);glyph.setContentDescription(label);glyph.setOnClickListener(v->click.run());glyph.setLayoutParams(new LinearLayout.LayoutParams(dp(46),dp(46)));return glyph;}
    private void createMenu(){new android.app.AlertDialog.Builder(this).setTitle("Create").setItems(new String[]{"New playlist","Import music"},(d,w)->{if(w==0)createPlaylist(null);else pickFiles();}).show();}
    private void showTab(String t){
        tab=t;tabs.removeAllViews();
        String[] names={"Home","Online","Playlists","Create"};String[] labels={"Home","Search","Your Library","Create"};String[] icons={"home","search","library","plus"};
        for(int i=0;i<names.length;i++){final String n=names[i];boolean active=n.equals(t)||(n.equals("Playlists")&&(t.equals("Offline")||t.equals("Liked")||t.equals("Playlist")));
            LinearLayout nav=col();nav.setGravity(Gravity.CENTER);nav.setPadding(0,dp(6),0,dp(5));NavGlyph glyph=new NavGlyph(this,icons[i],active?INK:MUTED);nav.addView(glyph,new LinearLayout.LayoutParams(dp(28),dp(28)));TextView label=text(labels[i],11,active?INK:MUTED,false);label.setGravity(Gravity.CENTER);nav.addView(label);nav.setContentDescription(labels[i]);nav.setOnClickListener(v->{if(n.equals("Create"))createMenu();else showTab(n);});tabs.addView(nav,new LinearLayout.LayoutParams(0,dp(64),1));
        }
        screenTitle.setText(t.equals("Home")?"SHAHEERA":t.equals("Online")?"Search":t.equals("Playlist")?selectedPlaylist:"Your Library");
        search.setText("");searchRow.setVisibility(t.equals("Home")?View.GONE:View.VISIBLE);search.setHint(t.equals("Online")?"What do you want to listen to?":"Find in your library");
        status.setVisibility(t.equals("Online")?View.VISIBLE:View.GONE);
        renderList();
    }
    private void browse(String query){showTab("Online");search.setText(query);submitSearch();}
    private void homeCards(){
        LinearLayout cards=row();quickCard(cards,"♥","Liked songs",favorites,()->showTab("Liked"));quickCard(cards,"♫","On device",local,()->showTab("Offline"));list.addView(cards);space(list,8);
        ArrayList<String> names=new ArrayList<>(playlists.keySet());int slots=Math.min(4,names.size());
        for(int i=0;i<slots;i+=2){LinearLayout pair=row();for(int j=i;j<Math.min(i+2,slots);j++){String name=names.get(j);quickCard(pair,"♫",name,playlists.get(name),()->{selectedPlaylist=name;showTab("Playlist");});}if(i+1>=slots)pair.addView(new View(this),new LinearLayout.LayoutParams(0,dp(58),1));list.addView(pair);space(list,8);}
        LinearLayout more=row();quickCard(more,"⌕","Discover",Collections.emptyList(),()->showTab("Online"));quickCard(more,"＋","Create playlist",Collections.emptyList(),()->createPlaylist(null));list.addView(more);space(list,20);
        list.addView(text("Your playlists",23,INK,true));space(list,12);
        HorizontalScrollView h=new HorizontalScrollView(this);h.setHorizontalScrollBarEnabled(false);LinearLayout items=row();shelfCard(items,"Liked Songs",favorites,"♥",()->showTab("Liked"));for(String name:names)shelfCard(items,name,playlists.get(name),"♫",()->{selectedPlaylist=name;showTab("Playlist");});shelfCard(items,"On device",local,"♫",()->showTab("Offline"));h.addView(items);list.addView(h);space(list,20);
    }
    private View collectionCover(List<Track> tracks,String symbol,int size){
        ArrayList<Track> withArt=new ArrayList<>();for(Track t:tracks){if(!t.online&&t.uri.startsWith("content:"))withArt.add(t);if(withArt.size()==4)break;}
        if(symbol.equals("♥")||withArt.isEmpty()){TextView v=text(symbol,Math.max(18,size/3),INK,true);v.setGravity(Gravity.CENTER);GradientDrawable gr=new GradientDrawable(GradientDrawable.Orientation.TL_BR,new int[]{symbol.equals("♥")?0xff6530de:0xff49345e,0xff98bfb7});gr.setCornerRadius(dp(5));v.setBackground(gr);return v;}
        if(withArt.size()<4){ImageView im=artwork.view();artwork.local(im,withArt.get(0).uri);return im;}
        LinearLayout grid=col();for(int i=0;i<2;i++){LinearLayout r=row();for(int j=0;j<2;j++){ImageView im=artwork.view();artwork.local(im,withArt.get(i*2+j).uri);r.addView(im,new LinearLayout.LayoutParams(0,-1,1));}grid.addView(r,new LinearLayout.LayoutParams(-1,0,1));}return grid;
    }
    private void quickCard(LinearLayout parent,String symbol,String name,List<Track> tracks,Runnable action){LinearLayout tile=row();tile.setBackground(bg(SURFACE,6));tile.addView(collectionCover(tracks,symbol,56),new LinearLayout.LayoutParams(dp(56),dp(56)));TextView label=text(name,13,INK,true);label.setMaxLines(2);label.setEllipsize(android.text.TextUtils.TruncateAt.END);label.setPadding(dp(8),0,dp(4),0);weight(tile,label);LinearLayout.LayoutParams lp=new LinearLayout.LayoutParams(0,dp(58),1);lp.setMargins(0,0,dp(7),0);parent.addView(tile,lp);tile.setOnClickListener(v->action.run());}
    private void shelfCard(LinearLayout parent,String name,List<Track> tracks,String symbol,Runnable action){LinearLayout card=col();card.addView(collectionCover(tracks,symbol,144),new LinearLayout.LayoutParams(dp(144),dp(144)));space(card,7);TextView title=text(name,14,INK,true);title.setMaxLines(1);title.setEllipsize(android.text.TextUtils.TruncateAt.END);card.addView(title);card.addView(text(tracks.size()+" songs",12,MUTED,false));LinearLayout.LayoutParams lp=new LinearLayout.LayoutParams(dp(144),-2);lp.setMargins(0,0,dp(13),0);parent.addView(card,lp);card.setOnClickListener(v->action.run());}
    private void browseCards(){list.addView(text("Browse all",22,INK,true));space(list,10);String[] names={"Hindi","Punjabi","Haryanvi","Marwadi","English","Lo-fi","Indie","Instrumental"};int[] colors={0xffb91874,0xff087a68,0xff244a97,0xff95451e,0xff603a99,0xff43696a,0xff8b405f,0xff4b4275};
        for(int i=0;i<names.length;i+=2){LinearLayout pair=row();for(int j=i;j<i+2;j++){String n=names[j];FrameLayout card=new FrameLayout(this);card.setBackground(bg(colors[j],8));card.setClipToOutline(true);TextView note=text("♫",65,0x55ffffff,true);note.setRotation(-18);FrameLayout.LayoutParams np=new FrameLayout.LayoutParams(dp(78),dp(88),Gravity.BOTTOM|Gravity.RIGHT);card.addView(note,np);TextView label=text(n,19,INK,true);label.setPadding(dp(12),dp(12),0,0);card.addView(label);LinearLayout.LayoutParams lp=new LinearLayout.LayoutParams(0,dp(100),1);lp.setMargins(0,0,dp(10),0);pair.addView(card,lp);card.setOnClickListener(v->browse(n));}list.addView(pair);space(list,10);}}
    private void libraryTabs(){LinearLayout choices=row();weight(choices,button("Playlists",()->showTab("Playlists")));weight(choices,button("On device",()->showTab("Offline")));weight(choices,button("Liked",()->showTab("Liked")));list.addView(choices);space(list,12);}
    private void libraryCollections(String q){libraryTabs();LinearLayout sort=row();weight(sort,button(libraryAZ?"↕  Name":"↕  Recents",()->{libraryAZ=!libraryAZ;renderList();}));sort.addView(iconButton(libraryGrid?"list":"grid","Toggle view",()->{libraryGrid=!libraryGrid;renderList();}));list.addView(sort);space(list,8);
        ArrayList<String> names=new ArrayList<>(playlists.keySet());if(libraryAZ)Collections.sort(names,String.CASE_INSENSITIVE_ORDER);else Collections.reverse(names);
        if(libraryGrid){LinearLayout pair=row();shelfCard(pair,"Liked Songs",favorites,"♥",()->showTab("Liked"));shelfCard(pair,"On device",local,"♫",()->showTab("Offline"));list.addView(pair);space(list,12);for(int i=0;i<names.size();i+=2){LinearLayout r=row();for(int j=i;j<Math.min(i+2,names.size());j++){String n=names.get(j);if(q.isEmpty()||n.toLowerCase(Locale.ROOT).contains(q))shelfCard(r,n,playlists.get(n),"♫",()->{selectedPlaylist=n;showTab("Playlist");});}list.addView(r);space(list,12);}}
        else{collectionRow("Liked Songs",favorites,"♥",()->showTab("Liked"));collectionRow("On device",local,"♫",()->showTab("Offline"));for(String n:names){if(!q.isEmpty()&&!n.toLowerCase(Locale.ROOT).contains(q))continue;collectionRow(n,playlists.get(n),"♫",()->{selectedPlaylist=n;showTab("Playlist");});}}
        list.addView(button("＋ Create playlist",()->createPlaylist(null)));
    }
    private void collectionRow(String name,List<Track> tracks,String symbol,Runnable action){LinearLayout r=row();r.setPadding(0,dp(6),0,dp(6));r.addView(collectionCover(tracks,symbol,68),new LinearLayout.LayoutParams(dp(68),dp(68)));LinearLayout words=col();words.setPadding(dp(12),0,0,0);words.addView(text(name,17,INK,false));words.addView(text((symbol.equals("♥")?"Pinned · ":"")+"Playlist · "+tracks.size()+" songs",13,MUTED,false));weight(r,words);r.setOnClickListener(v->action.run());if(playlists.containsKey(name))r.addView(button("⋯",()->new android.app.AlertDialog.Builder(this).setTitle(name).setItems(new String[]{"Rename","Delete"},(d,w)->{if(w==0)renamePlaylist(name);else new android.app.AlertDialog.Builder(this).setMessage("Delete this playlist?").setPositiveButton("Delete",(x,y)->{playlists.remove(name);savePlaylists();renderList();}).setNegativeButton("Cancel",null).show();}).show()));list.addView(r);}
    private void renderList(){if(list==null)return;list.removeAllViews();shown=new ArrayList<>();String q=search.getText().toString().toLowerCase(Locale.ROOT).trim();
        if(tab.equals("Home")){homeCards();list.addView(text("Recently played",23,INK,true));space(list,8);if(!recent.isEmpty())list.addView(button("Clear history",()->{recent.clear();save("recent",recent);renderList();}));}
        else if(tab.equals("Offline")){libraryTabs();list.addView(button("＋ Import audio files",this::pickFiles));space(list,6);status.setText(local.size()+" imported tracks · no internet needed");}
        else if(tab.equals("Online")){
            status.setText(onlineStatus);
            if(q.isEmpty()){browseCards();}
        }
        else if(tab.equals("Playlists")){libraryCollections(q);return;}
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
    private void updatePlayer(){if(controller==null||nowTitle==null)return;MediaItem item=controller.getCurrentMediaItem();if(item==null){playerPanel.setVisibility(View.GONE);if(miniBar!=null)miniBar.setProgress(0);if(!artworkId.isEmpty()){artworkId="";artwork.reset(miniArt);}lastPlayed="";nowTitle.setText("Nothing playing");nowArtist.setText("Choose a track");playButton.setText("▶");favoriteButton.setText("♡");if(!dragging)seek.setProgress(0);time.setText("0:00 / 0:00");refreshFullPlayer(null);return;}playerPanel.setVisibility(View.VISIBLE);if(!item.mediaId.equals(artworkId)){artworkId=item.mediaId;artwork.reset(miniArt);if(artworkId.startsWith("content:"))artwork.local(miniArt,artworkId);}
        if(controller.isPlaying()&&!item.mediaId.equals(lastPlayed)){lastPlayed=item.mediaId;Track t=currentTrack();if(t!=null){Track existing=find(recent,t.uri);if(existing!=null)recent.remove(existing);recent.add(0,t);while(recent.size()>50)recent.remove(recent.size()-1);save("recent",recent);if(tab.equals("Home"))renderList();}}
        MediaMetadata m=controller.getMediaMetadata();nowTitle.setText(m.title==null?"Unknown track":m.title);nowArtist.setText(m.artist==null?"Unknown artist":m.artist);playButton.setText(controller.getPlayWhenReady()?"Ⅱ":"▶");favoriteButton.setText(isFavorite(item.mediaId)?"♥":"♡");repeatButton.setTextColor(controller.getRepeatMode()!=Player.REPEAT_MODE_OFF?PURPLE:INK);long duration=controller.getDuration(), pos=controller.getCurrentPosition();if(!dragging)seek.setProgress(duration>0?(int)Math.min(1000,pos*1000/duration):0);time.setText(format(pos)+" / "+format(duration));if(miniBar!=null)miniBar.setProgress(duration>0?(int)Math.min(1000,pos*1000/duration):0);refreshFullPlayer(item);}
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
    private void about(){new android.app.AlertDialog.Builder(this).setTitle("SHAHEERA Music · v0.7").setMessage("Personal music player. Native audio has no SHAHEERA ads or account. Available recordings come from Audius and Wikimedia Commons; credits are in Track details. Optional music videos use the official YouTube player, with its branding, ads and restrictions. Your library, history and playlists are stored on your device.").setPositiveButton("Close",null).show();}
    private void load(String key,List<Track> target){try{JSONArray a=new JSONArray(getPreferences(MODE_PRIVATE).getString(key,"[]"));for(int i=0;i<a.length();i++)target.add(Track.from(a.getJSONObject(i)));}catch(Exception ignored){}}
    private void save(String key,List<Track> tracks){JSONArray a=new JSONArray();for(Track t:tracks)try{a.put(t.json());}catch(Exception ignored){}getPreferences(MODE_PRIVATE).edit().putString(key,a.toString()).apply();}
}
