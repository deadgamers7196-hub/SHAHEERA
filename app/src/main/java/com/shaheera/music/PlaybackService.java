package com.shaheera.music;

import androidx.media3.common.AudioAttributes;
import androidx.media3.common.C;
import androidx.media3.exoplayer.ExoPlayer;
import androidx.media3.session.MediaSession;
import androidx.media3.session.MediaSessionService;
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
    private MediaSession session;
    @Override public void onCreate() {
        super.onCreate();
        ExoPlayer player = new ExoPlayer.Builder(this).build();
        player.setAudioAttributes(new AudioAttributes.Builder().setUsage(C.USAGE_MEDIA).setContentType(C.AUDIO_CONTENT_TYPE_MUSIC).build(), true);
        player.setHandleAudioBecomingNoisy(true);
        PendingIntent open = PendingIntent.getActivity(this, 0, new Intent(this, MainActivity.class), PendingIntent.FLAG_IMMUTABLE | PendingIntent.FLAG_UPDATE_CURRENT);
        session = new MediaSession.Builder(this, player).setSessionActivity(open).setCallback(new MediaSession.Callback() {
            @Override public ListenableFuture<List<MediaItem>> onAddMediaItems(MediaSession session, MediaSession.ControllerInfo controller, List<MediaItem> items) {
                if (!getPackageName().equals(controller.getPackageName())) return Futures.immediateFailedFuture(new SecurityException("Only SHAHEERA may add tracks"));
                List<MediaItem> resolved = new ArrayList<>();
                for (MediaItem item : items) {
                    Uri uri = Uri.parse(item.mediaId);
                    if (!("content".equals(uri.getScheme()) || ("https".equals(uri.getScheme()) && "upload.wikimedia.org".equals(uri.getHost()))))
                        return Futures.immediateFailedFuture(new IllegalArgumentException("Unsupported audio source"));
                    resolved.add(item.buildUpon().setUri(uri).build());
                }
                return Futures.immediateFuture(resolved);
            }
        }).build();
    }
    @Override public MediaSession onGetSession(MediaSession.ControllerInfo info) { return session; }
    @Override public void onDestroy() {
        if (session != null) { session.getPlayer().release(); session.release(); session = null; }
        super.onDestroy();
    }
}
