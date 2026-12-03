package com.shaheera.music;
import android.net.Uri;
import java.io.*;
import java.net.*;
import java.util.*;
import org.json.*;

final class JamendoCatalog {
    static List<Track> search(String query,int limit,String clientId)throws Exception{
        if(clientId.trim().isEmpty())return Collections.emptyList();
        Uri endpoint=Uri.parse("https://api.jamendo.com/v3.0/tracks/").buildUpon()
            .appendQueryParameter("client_id",clientId)
            .appendQueryParameter("format","json")
            .appendQueryParameter("limit",String.valueOf(Math.max(1,Math.min(30,limit))))
            .appendQueryParameter("search",query)
            .appendQueryParameter("order","relevance")
            .appendQueryParameter("audioformat","mp32").build();
        HttpURLConnection conn=(HttpURLConnection)new URL(endpoint.toString()).openConnection();
        conn.setConnectTimeout(10000);conn.setReadTimeout(15000);conn.setInstanceFollowRedirects(false);
        try{
            if(conn.getResponseCode()!=200)throw new IOException("Jamendo unavailable");
            ByteArrayOutputStream out=new ByteArrayOutputStream();
            try(InputStream in=conn.getInputStream()){byte[] b=new byte[8192];int n;while((n=in.read(b))!=-1){if(out.size()+n>4000000)throw new IOException("Response too large");out.write(b,0,n);}}
            JSONObject data=new JSONObject(out.toString("UTF-8"));
            JSONObject headers=data.optJSONObject("headers");
            if(headers==null||headers.optInt("code",-1)!=0)throw new IOException("Jamendo request failed");
            JSONArray tracks=data.optJSONArray("results");List<Track> results=new ArrayList<>();if(tracks==null)return results;
            for(int i=0;i<tracks.length()&&results.size()<limit;i++){
                JSONObject t=tracks.optJSONObject(i);if(t==null)continue;
                String title=t.optString("name"),artist=t.optString("artist_name"),id=t.optString("id"),audio=t.optString("audio"),license=t.optString("license_ccurl");
                if(title.trim().isEmpty()||artist.trim().isEmpty()||!id.matches("[0-9]+"))continue;
                Uri stream=Uri.parse(audio);String host=stream.getHost();
                if(!"https".equals(stream.getScheme())||host==null||!(host.equals("jamendo.com")||host.endsWith(".jamendo.com")))continue;
                Uri rights=Uri.parse(license);
                if(!"creativecommons.org".equals(rights.getHost())||!("https".equals(rights.getScheme())||"http".equals(rights.getScheme())))continue;
                String path=rights.getPath();if(path==null||!path.matches("/(licenses/(by|by-sa|by-nc|by-nc-sa|by-nd|by-nc-nd)/[0-9.]+|publicdomain/zero/[0-9.]+)/?"))continue;
                String source="https://www.jamendo.com/track/"+id;
                Track track=new Track(title,artist,audio,true,"Creative Commons",source,license.replaceFirst("^http:","https:"),t.optString("album_name"));
                if(SearchRank.score(track,query)>0)results.add(track);
            }return results;
        }finally{conn.disconnect();}
    }
}
