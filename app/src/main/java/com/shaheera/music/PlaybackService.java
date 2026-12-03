package com.shaheera.music;

import androidx.media3.common.AudioAttributes;
import androidx.media3.common.C;
import androidx.media3.exoplayer.ExoPlayer;
import androidx.media3.session.MediaSession;
import androidx.media3.session.MediaSessionService;
import androidx.media3.session.SessionCommand;
import androidx.media3.session.SessionResult;
import android.os.Bundle;
import org.json.JSONArray;
import android.app.PendingIntent;
import android.content.Intent;
import android.net.Uri;
import androidx.media3.common.MediaItem;
import com.google.common.util.concurrent.Futures;
import com.google.common.util.concurrent.ListenableFuture;
import java.util.List;
import java.util.ArrayList;

@androidx.annotation.OptIn(markerClass = androidx.media3.common.util.UnstableApi.class)
public class PlaybackService extends MediaSessionService {
    static final String PLAY_QUEUE="com.shaheera.music.PLAY_QUEUE"; private MediaSession session; private final android.os.Handler clock=new android.os.Handler(android.os.Looper.getMainLooper()); private ExoPlayer engine; private final Runnable tick=new Runnable(){public void run(){if(engine==null)return;android.content.SharedPreferences settings=getSharedPreferences("playback_settings",MODE_PRIVATE);long end=settings.getLong("sleep_until",0);if(end>0&&System.currentTimeMillis()>=end){engine.pause();settings.edit().remove("sleep_until").apply();}clock.postDelayed(this,1000);}};
    @Override public void onCreate() {
        super.onCreate();
        ExoPlayer player = new ExoPlayer.Builder(this).build();engine=player;clock.post(tick);
        player.setAudioAttributes(new AudioAttributes.Builder().setUsage(C.USAGE_MEDIA).setContentType(C.AUDIO_CONTENT_TYPE_MUSIC).build(), true);
        player.setHandleAudioBecomingNoisy(true);
        PendingIntent open = PendingIntent.getActivity(this, 0, new Intent(this, MainActivity.class), PendingIntent.FLAG_IMMUTABLE | PendingIntent.FLAG_UPDATE_CURRENT);
        session = new MediaSession.Builder(this, player).setSessionActivity(open).setCallback(new MediaSession.Callback() {
            @Override public MediaSession.ConnectionResult onConnect(MediaSession session,MediaSession.ControllerInfo controller){
                if(!getPackageName().equals(controller.getPackageName()))return MediaSession.Callback.super.onConnect(session,controller);
                return new MediaSession.ConnectionResult.AcceptedResultBuilder(session).setAvailableSessionCommands(MediaSession.ConnectionResult.DEFAULT_SESSION_COMMANDS.buildUpon().add(new SessionCommand(PLAY_QUEUE,Bundle.EMPTY)).build()).build();
            }
            @Override public ListenableFuture<SessionResult> onCustomCommand(MediaSession session,MediaSession.ControllerInfo controller,SessionCommand command,Bundle args){
                if(!getPackageName().equals(controller.getPackageName())||!PLAY_QUEUE.equals(command.customAction))return Futures.immediateFuture(new SessionResult(SessionResult.RESULT_ERROR_PERMISSION_DENIED));
                try{
                    JSONArray raw=new JSONArray(args.getString("tracks","[]"));int index=args.getInt("index",-1);
                    if(raw.length()==0||raw.length()>2000||index<0||index>=raw.length())throw new IllegalArgumentException("Invalid queue");
                    List<MediaItem> items=new ArrayList<>();
                    for(int i=0;i<raw.length();i++){Track track=Track.from(raw.getJSONObject(i));if(!SourcePolicy.accept(track.uri,track.source,track.licenseUrl))throw new IllegalArgumentException("Unsupported recording");items.add(track.media());}
                    player.setMediaItems(items,index,0);player.prepare();player.play();
                    return Futures.immediateFuture(new SessionResult(SessionResult.RESULT_SUCCESS));
                }catch(Exception e){android.util.Log.w("SHAHEERA","Queue rejected",e);return Futures.immediateFuture(new SessionResult(SessionResult.RESULT_ERROR_BAD_VALUE));}
            }
            @Override public ListenableFuture<List<MediaItem>> onAddMediaItems(MediaSession session, MediaSession.ControllerInfo controller, List<MediaItem> items) {
                if (!getPackageName().equals(controller.getPackageName())) return Futures.immediateFailedFuture(new SecurityException("Only SHAHEERA may add tracks"));
                List<MediaItem> resolved = new ArrayList<>();
                for (MediaItem item : items) {
                    Uri uri = Uri.parse(item.mediaId);
                    if (!SourcePolicy.accept(uri.toString(),item.mediaMetadata.extras==null?"":item.mediaMetadata.extras.getString("source",""),item.mediaMetadata.extras==null?"":item.mediaMetadata.extras.getString("licenseUrl","")))
                        return Futures.immediateFailedFuture(new IllegalArgumentException("Unsupported audio source"));
                    resolved.add(item.buildUpon().setUri(uri).build());
                }
                return Futures.immediateFuture(resolved);
            }
        }).build();
    }
    @Override public MediaSession onGetSession(MediaSession.ControllerInfo info) { return session; }
    @Override public void onDestroy() {
        clock.removeCallbacks(tick);engine=null;if (session != null) { session.getPlayer().release(); session.release(); session = null; }
        super.onDestroy();
    }
}
