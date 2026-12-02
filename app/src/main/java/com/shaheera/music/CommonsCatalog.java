package com.shaheera.music;

import android.text.Html;
import java.net.*;
import java.io.*;
import java.nio.charset.StandardCharsets;
import java.util.*;
import org.json.*;

final class CommonsCatalog {
    private static String meta(JSONObject m,String key) { JSONObject v=m.optJSONObject(key); return v==null?"":Html.fromHtml(v.optString("value"),Html.FROM_HTML_MODE_LEGACY).toString().trim(); }
    static List<Track> search(String query,int limit) throws Exception {
        String term=URLEncoder.encode(query+" filetype:audio","UTF-8");
        URL url=new URL("https://commons.wikimedia.org/w/api.php?action=query&format=json&formatversion=2&generator=search&gsrnamespace=6&gsrlimit="+Math.max(1,Math.min(limit,30))+"&gsrsearch="+term+"&prop=imageinfo&iiprop=url%7Cmime%7Cextmetadata&iiextmetadatafilter=Artist%7CLicenseShortName%7CLicenseUrl%7CObjectName");
        HttpURLConnection c=(HttpURLConnection)url.openConnection(); c.setConnectTimeout(15000); c.setReadTimeout(20000); c.setRequestProperty("User-Agent","SHAHEERA/0.4 (Android open audio player)");
        try {
            if(c.getResponseCode()!=200) throw new IOException("Catalog HTTP "+c.getResponseCode());
            ByteArrayOutputStream out=new ByteArrayOutputStream(); try(InputStream in=c.getInputStream()){byte[] buf=new byte[8192]; int n; while((n=in.read(buf))!=-1){out.write(buf,0,n); if(out.size()>8_000_000)throw new IOException("Response too large");}}
            JSONObject root=new JSONObject(out.toString("UTF-8")); if(root.has("error"))throw new IOException("Catalog API error");
            JSONObject q=root.optJSONObject("query"); JSONArray pages=q==null?null:q.optJSONArray("pages"); List<Track> result=new ArrayList<>(); if(pages==null)return result;
            for(int i=0;i<pages.length();i++) {
                JSONObject page=pages.getJSONObject(i); JSONArray infos=page.optJSONArray("imageinfo"); if(infos==null||infos.length()==0)continue;
                JSONObject info=infos.getJSONObject(0), m=info.optJSONObject("extmetadata"); if(m==null)continue;
                String lic=meta(m,"LicenseShortName"), licUrl=meta(m,"LicenseUrl"), lower=lic.toLowerCase(Locale.ROOT), artist=meta(m,"Artist");
                boolean pd=lower.equals("public domain")||lower.equals("cc0")||lower.startsWith("cc0 ")||lower.equals("pdm");
                boolean cc=lower.matches("cc by(-sa)? [0-9.]+"); if(!pd&&!cc)continue; if(cc&&(artist.isEmpty()||!licUrl.startsWith("https://")))continue;
                String u=info.optString("url"), mime=info.optString("mime"); if(!u.startsWith("https://upload.wikimedia.org/")||!(mime.startsWith("audio/")||mime.equals("application/ogg")))continue;
                String source=info.optString("descriptionurl"); if(!source.startsWith("https://commons.wikimedia.org/"))continue;
                String name=meta(m,"ObjectName"); if(name.isEmpty())name=page.optString("title").replaceFirst("^File:","").replaceFirst("\\.[^.]+$","").replace('_',' ');
                if(artist.isEmpty())artist="Wikimedia Commons";
                result.add(new Track(name,artist,u,true,lic,source,licUrl));
            }
            return result;
        } finally {c.disconnect();}
    }
}
