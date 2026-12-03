package com.shaheera.music;
import java.util.*;
import java.util.regex.*;
final class LyricsSheet {
    static final class Line{final long ms;final String text;Line(long ms,String text){this.ms=ms;this.text=text;}}
    final List<Line> lines;
    LyricsSheet(List<Line> l){lines=l;}
    static LyricsSheet parse(String raw){List<Line> timed=new ArrayList<>(),plain=new ArrayList<>();Pattern p=Pattern.compile("\\[(\\d{1,3}):(\\d{2})(?:[.:](\\d{1,3}))?\\]");for(String line:raw.split("\\r?\\n")){Matcher m=p.matcher(line);List<Long> times=new ArrayList<>();int end=0;while(m.find()){String f=m.group(3);long fraction=f==null?0:Long.parseLong((f+"00").substring(0,3));times.add(Long.parseLong(m.group(1))*60000L+Long.parseLong(m.group(2))*1000L+fraction);end=m.end();}String text=line.substring(end).trim();if(text.isEmpty())continue;if(times.isEmpty()){if(!text.startsWith("["))plain.add(new Line(-1,text));}else for(long t:times)timed.add(new Line(t,text));}timed.sort(Comparator.comparingLong(x->x.ms));return new LyricsSheet(timed.isEmpty()?plain:timed);}
    int indexAt(long ms){int index=-1;for(int i=0;i<lines.size();i++){long t=lines.get(i).ms;if(t<0||t>ms)break;index=i;}return index;}
}
