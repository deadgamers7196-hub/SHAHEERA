package com.shaheera.music;
import android.content.Context;import android.graphics.*;import android.os.SystemClock;import android.view.View;
final class CanvasMotion extends View{
private final Paint p=new Paint(3);private boolean playing;
CanvasMotion(Context c){super(c);setImportantForAccessibility(IMPORTANT_FOR_ACCESSIBILITY_NO);}
void setPlaying(boolean value){if(value!=playing){playing=value;invalidate();}}
@Override protected void onDraw(Canvas c){super.onDraw(c);float w=getWidth(),h=getHeight();if(w<1||h<1)return;double t=playing?SystemClock.uptimeMillis()/8500.0:0;float x=w*(.5f+.30f*(float)Math.sin(t)),y=h*(.28f+.16f*(float)Math.cos(t*.7));p.setShader(new RadialGradient(x,y,Math.max(w,h)*.7f,new int[]{0x886e4dba,0x28384880,0x00101010},null,Shader.TileMode.CLAMP));c.drawRect(0,0,w,h,p);p.setShader(new RadialGradient(w-x,h*.35f,Math.max(w,h)*.6f,new int[]{0x55537f90,0x00101010},null,Shader.TileMode.CLAMP));c.drawRect(0,0,w,h,p);p.setShader(null);if(playing&&isShown())postInvalidateDelayed(50);}
@Override protected void onDetachedFromWindow(){playing=false;super.onDetachedFromWindow();}
}