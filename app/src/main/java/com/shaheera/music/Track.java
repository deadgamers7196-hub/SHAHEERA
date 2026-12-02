package com.shaheera.music;

import org.json.JSONObject;
import androidx.media3.common.MediaItem;
import androidx.media3.common.MediaMetadata;
import android.os.Bundle;

final class Track {
    final String title, artist, uri, license, source, licenseUrl, album;
    final boolean online;
    Track(String title, String artist, String uri, boolean online, String license, String source, String licenseUrl) {
        this(title,artist,uri,online,license,source,licenseUrl,"");
    }
    Track(String title,String artist,String uri,boolean online,String license,String source,String licenseUrl,String album){
        this.album=album==null?"":album;this.title=title; this.artist=artist; this.uri=uri; this.online=online; this.license=license; this.source=source; this.licenseUrl=licenseUrl;
    }
    JSONObject json() throws Exception { return new JSONObject().put("title",title).put("artist",artist).put("uri",uri).put("online",online).put("license",license).put("source",source).put("licenseUrl",licenseUrl).put("album",album); }
    static Track from(JSONObject j) { return new Track(j.optString("title"),j.optString("artist"),j.optString("uri"),j.optBoolean("online"),j.optString("license"),j.optString("source"),j.optString("licenseUrl"),j.optString("album")); }
    MediaItem media() {
        Bundle b=new Bundle(); b.putString("source",source); b.putString("license",license); b.putString("licenseUrl",licenseUrl);
        return new MediaItem.Builder().setMediaId(uri).setUri(uri).setMediaMetadata(new MediaMetadata.Builder().setTitle(title).setArtist(artist).setAlbumTitle(album).setExtras(b).build()).build();
    }
}
