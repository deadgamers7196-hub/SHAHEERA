package com.shaheera.music;
import android.content.Context;
import android.graphics.*;
import android.view.View;
final class NavGlyph extends View{
private final String type;private final Paint p=new Paint(3);private final int color;
NavGlyph(Context c,String t,int color){super(c);type=t;this.color=color;}
@Override protected void onDraw(Canvas c){super.onDraw(c);float s=Math.min(getWidth(),getHeight())/32f;c.save();c.translate((getWidth()-32*s)/2,(getHeight()-32*s)/2);c.scale(s,s);p.setColor(color);p.setStyle(Paint.Style.STROKE);p.setStrokeWidth(2.5f);p.setStrokeCap(Paint.Cap.ROUND);p.setStrokeJoin(Paint.Join.ROUND);Path path=new Path();switch(type){
case "home":path.moveTo(5,15);path.lineTo(16,5);path.lineTo(27,15);path.lineTo(27,27);path.lineTo(20,27);path.lineTo(20,19);path.lineTo(12,19);path.lineTo(12,27);path.lineTo(5,27);path.close();c.drawPath(path,p);break;
case "search":c.drawCircle(13,13,8,p);c.drawLine(19,19,27,27,p);break;
case "library":c.drawLine(7,5,7,27,p);c.drawLine(14,5,14,27,p);c.drawLine(20,5,27,27,p);break;
case "plus":c.drawLine(16,5,16,27,p);c.drawLine(5,16,27,16,p);break;
case "down":c.drawLine(7,12,16,21,p);c.drawLine(16,21,25,12,p);break;
case "grid":for(int i=0;i<2;i++)for(int j=0;j<2;j++)c.drawRect(5+i*12,5+j*12,13+i*12,13+j*12,p);break;
case "list":for(int i=0;i<3;i++)c.drawLine(7,7+i*9,25,7+i*9,p);break;
default:p.setStyle(Paint.Style.FILL);for(int i=0;i<3;i++)c.drawCircle(16,8+i*8,1.7f,p);
}c.restore();}
}