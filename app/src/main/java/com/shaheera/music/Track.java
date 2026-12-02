package com.shaheera.music;

import org.json.JSONObject;
import androidx.media3.common.MediaItem;
import androidx.media3.common.MediaMetadata;
import android.os.Bundle;

final class Track {
    final String title, artist, uri, license, source, licenseUrl;
    final boolean online;
    Track(String title, String artist, String uri, boolean online, String license, String source, String licenseUrl) {
        this.title=title; this.artist=artist; this.uri=uri; this.online=online; this.license=license; this.source=source; this.licenseUrl=licenseUrl;
    }
    JSONObject json() throws Exception { return new JSONObject().put("title",title).put("artist",artist).put("uri",uri).put("online",online).put("license",license).put("source",source).put("licenseUrl",licenseUrl); }
    static Track from(JSONObject j) { return new Track(j.optString("title"),j.optString("artist"),j.optString("uri"),j.optBoolean("online"),j.optString("license"),j.optString("source"),j.optString("licenseUrl")); }
    MediaItem media() {
        Bundle b=new Bundle(); b.putString("source",source); b.putString("license",license); b.putString("licenseUrl",licenseUrl);
        return new MediaItem.Builder().setMediaId(uri).setUri(uri).setMediaMetadata(new MediaMetadata.Builder().setTitle(title).setArtist(artist).setExtras(b).build()).build();
    }
}
