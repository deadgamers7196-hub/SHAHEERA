package com.shaheera.music;

import java.util.Locale;
import java.text.Normalizer;

final class SearchRank {
    private SearchRank(){}
    static String normalize(String value){
        if(value==null)return "";
        return Normalizer.normalize(value,Normalizer.Form.NFKC).toLowerCase(Locale.ROOT)
            .replaceAll("[^\\p{L}\\p{M}\\p{N}]+"," ").trim().replaceAll("\\s+"," ");
    }
    static int score(Track t,String raw){
        String q=normalize(raw);if(q.isEmpty())return 0;
        String title=normalize(t.title),artist=normalize(t.artist),album=normalize(t.album);
        String[] hay=(title+" "+artist+" "+album).split(" +");
        int points=0;
        for(String word:q.split(" ")){
            boolean exact=false,prefix=false;
            for(String token:hay){if(token.equals(word)){exact=true;break;}if(word.length()>=3&&token.startsWith(word))prefix=true;}
            if(!exact&&!prefix)return 0;
            points+=exact?10:4;
        }
        if(title.equals(q))points+=160;
        else if((" "+title+" ").contains(" "+q+" "))points+=100;
        if(artist.equals(q))points+=135;
        else if((" "+artist+" ").contains(" "+q+" "))points+=80;
        if(album.equals(q))points+=95;
        else if((" "+album+" ").contains(" "+q+" "))points+=55;
        return points+(t.online?0:2);
    }
}
