package com.neura.offline;
import android.app.Activity;
import android.content.Context;
import android.content.ContextWrapper;
import android.util.AttributeSet;
import android.widget.LinearLayout;
public final class RoutineCardView extends LinearLayout {
    public RoutineCardView(Context c){this(c,null);}
    public RoutineCardView(Context c,AttributeSet attrs){this(c,attrs,0);}
    public RoutineCardView(Context c,AttributeSet attrs,int style){
        super(c,attrs,style);
        setOrientation(VERTICAL);
        Context ctx=c;
        while(!(ctx instanceof Activity)&&ctx instanceof ContextWrapper){
            Context next=((ContextWrapper)ctx).getBaseContext();
            if(next==ctx)break;
            ctx=next;
        }
        if(ctx instanceof Activity){
            addView(new RoutinePanel((Activity)ctx).view(),new LayoutParams(-1,-2));
        }
    }
}
