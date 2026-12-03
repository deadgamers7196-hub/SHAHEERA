package com.shaheera.music;
public class CoreSmoke {
    private static void check(boolean b){if(!b)throw new AssertionError();}
    public static void main(String[] args){
        check(SourcePolicy.accept("content://com.android.externalstorage.documents/document/abc","",""));
        check(SourcePolicy.accept("https://api.audius.co/v1/tracks/abc/stream?app_name=SHAHEERA","https://audius.co/artist/song","https://openaudiofoundation.org/open-music-license.pdf"));
        check(SourcePolicy.accept("https://api.jamendo.com/v3.0/tracks/file/?id=1","https://www.jamendo.com/track/1","https://creativecommons.org/licenses/by-nc/4.0/"));
        check(SourcePolicy.accept("https://upload.wikimedia.org/a.ogg","https://commons.wikimedia.org/wiki/File:A.ogg","https://creativecommons.org/licenses/by/4.0/"));
        check(!SourcePolicy.accept("https://api.audius.co.evil.example/v1/tracks/abc/stream","https://audius.co/artist/song","https://openaudiofoundation.org/open-music-license.pdf"));
        check(!SourcePolicy.accept("https://api.jamendo.com/a","https://www.jamendo.com/track/1",""));
        check(!SourcePolicy.accept("http://upload.wikimedia.org/a.ogg","https://commons.wikimedia.org/wiki/File:A.ogg","https://creativecommons.org/licenses/by/4.0/"));
        LyricsSheet l=LyricsSheet.parse("[00:02.50]First\n[00:04.000]Second");
        check(l.lines.size()==2&&l.lines.get(0).ms==2500&&l.indexAt(2499)==-1&&l.indexAt(4000)==1);
        check(LyricsSheet.parse("Plain text").indexAt(10)==-1);
        System.out.println("Core smoke tests passed");
    }
}
