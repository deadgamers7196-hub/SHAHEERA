package com.shaheera.music;

import org.json.*;
import java.net.*;
import java.io.*;
import java.util.*;

final class AudiusCatalog {
    private static final String BASE="https://api.audius.co/v1";
    private static final String LICENSE="https://openaudiofoundation.org/open-music-license.pdf";
    static List<Track> search(String query,int limit) throws Exception{
        URL url=new URL(BASE+"/tracks/search?query="+URLEncoder.encode(query,"UTF-8")+"&app_name=SHAHEERA&limit="+Math.max(1,Math.min(limit,30)));
        HttpURLConnection conn=(HttpURLConnection)url.openConnection();
        conn.setConnectTimeout(10000);conn.setReadTimeout(15000);conn.setRequestProperty("Accept","application/json");conn.setRequestProperty("User-Agent","SHAHEERA/0.5");
        try{
            if(conn.getResponseCode()!=200)throw new IOException("Audius HTTP "+conn.getResponseCode());
            ByteArrayOutputStream bytes=new ByteArrayOutputStream();try(InputStream in=conn.getInputStream()){byte[] b=new byte[8192];int n;while((n=in.read(b))!=-1){if(bytes.size()+n>4000000)throw new IOException("Response too large");bytes.write(b,0,n);}}
            JSONArray data=new JSONObject(bytes.toString("UTF-8")).optJSONArray("data");
            if(data==null)throw new IOException("Missing catalog data");
            List<Track> result=new ArrayList<>();
            for(int i=0;i<data.length()&&result.size()<limit;i++){
                JSONObject t=data.optJSONObject(i);if(t==null)continue;
                String id=t.optString("id"),title=t.optString("title");
                if(!id.matches("[A-Za-z0-9_-]{1,64}")||title.trim().isEmpty())continue;
                if(!t.optBoolean("is_streamable",false)||t.optBoolean("is_stream_gated",false)||t.optBoolean("is_unlisted",false)||t.optBoolean("is_delete",false))continue;
                Object gate=t.opt("stream_conditions");if(gate instanceof JSONObject&&((JSONObject)gate).length()>0)continue;
                Object access=t.opt("access");if(access instanceof JSONObject&&((JSONObject)access).has("stream")&&!((JSONObject)access).optBoolean("stream",false))continue;
                JSONObject u=t.optJSONObject("user");if(u==null)continue;
                String artist=u.optString("name"),permalink=t.optString("permalink");if(artist.trim().isEmpty())continue;
                String source=permalink.startsWith("/")&&!permalink.startsWith("//")?"https://audius.co"+permalink:"https://audius.co/";
                String license=t.optString("license","").trim();if(!license.isEmpty()&&!license.equalsIgnoreCase("Audius Open Music License"))continue;license="Audius Open Music License";
                String album=t.optString("album","");
                Track track=new Track(title,artist,BASE+"/tracks/"+id+"/stream?app_name=SHAHEERA",true,license,source,LICENSE,album);
                if(SearchRank.score(track,query)>0)result.add(track);
            }
            return result;
        }finally{conn.disconnect();}
    }
}
