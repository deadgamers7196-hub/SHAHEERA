package com.shaheera.music;
import java.net.URI;
final class SourcePolicy {
    private static URI parse(String value){try{return URI.create(value);}catch(Exception e){return URI.create("");}}
    static boolean accept(String audio,String source,String license){
        URI u=parse(audio),s=parse(source),l=parse(license);
        if("content".equals(u.getScheme()))return u.getAuthority()!=null;
        if(!"https".equals(u.getScheme())||u.getUserInfo()!=null||u.getPort()!=-1||!"https".equals(s.getScheme())||!"https".equals(l.getScheme()))return false;
        String host=u.getHost(),sh=s.getHost(),lh=l.getHost();if(host==null||sh==null||lh==null)return false;
        if(host.equals("upload.wikimedia.org"))return sh.equals("commons.wikimedia.org")&&(lh.equals("creativecommons.org")||lh.equals("commons.wikimedia.org"));
        if(host.equals("api.audius.co"))return u.getPath()!=null&&u.getPath().matches("/v1/tracks/[A-Za-z0-9_-]{1,64}/stream")&&sh.equals("audius.co")&&lh.equals("openaudiofoundation.org")&&"/open-music-license.pdf".equals(l.getPath());
        if(host.equals("jamendo.com")||host.endsWith(".jamendo.com"))return sh.equals("www.jamendo.com")&&lh.equals("creativecommons.org")&&l.getPath()!=null&&l.getPath().matches("/(licenses/(by|by-sa|by-nc|by-nc-sa|by-nd|by-nc-nd)/[0-9.]+|publicdomain/zero/[0-9.]+)/?");
        return false;
    }
}
