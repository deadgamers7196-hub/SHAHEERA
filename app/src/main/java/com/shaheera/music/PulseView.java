package com.shaheera.music;
import android.content.Context;
import android.graphics.Canvas;
import android.graphics.Paint;
import android.graphics.Color;
import android.os.SystemClock;
import android.view.View;
final class PulseView extends View {
    private final Paint paint=new Paint(Paint.ANTI_ALIAS_FLAG);
    private boolean playing;
    PulseView(Context c){super(c);setContentDescription("Decorative playback animation");}
    void setPlaying(boolean value){if(playing!=value){playing=value;invalidate();}}
    @Override protected void onDraw(Canvas canvas){super.onDraw(canvas);float w=getWidth(),h=getHeight();if(w<=0||h<=0)return;double t=SystemClock.uptimeMillis()/230.0;int n=36;float step=w/(n+2),bw=step*0.54f;for(int i=0;i<n;i++){float envelope=(float)(0.28+0.72*Math.sin(Math.PI*(i+1)/(n+1)));float amplitude=playing?(float)(0.18+0.75*Math.abs(Math.sin(t+i*.49)*Math.cos(t*.63-i*.31))):0.12f;float height=Math.max(3,h*.8f*amplitude*envelope);float x=step*(i+1);paint.setColor(Color.rgb(187+(i%3)*14,139+(i%4)*10,247));canvas.drawRoundRect(x,h/2-height/2,x+bw,h/2+height/2,bw/2,bw/2,paint);}if(playing&&isShown())postInvalidateDelayed(45);}
    @Override protected void onDetachedFromWindow(){playing=false;super.onDetachedFromWindow();}
}
