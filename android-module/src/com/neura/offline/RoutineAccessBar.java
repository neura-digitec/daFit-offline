package com.neura.offline;
import android.app.Activity;
import android.content.*;
import android.graphics.Color;
import android.util.AttributeSet;
import android.widget.*;
public final class RoutineAccessBar extends LinearLayout {
    public RoutineAccessBar(Context c){this(c,null);}
    public RoutineAccessBar(Context c,AttributeSet a){super(c,a);setOrientation(HORIZONTAL);setBackgroundColor(Color.WHITE);
        add("Daily tasks",false);add("Medicines",true);
    }
    private void add(String text,boolean medicine){
        Button b=new Button(getContext());b.setText(text);b.setAllCaps(false);
        b.setOnClickListener(v->{Context c=getContext();Intent i=new Intent().setClassName(c,"com.neura.offline.RoutineActivity").putExtra("medicine",medicine);
            Context x=c;while(x instanceof ContextWrapper&&!(x instanceof Activity)){Context next=((ContextWrapper)x).getBaseContext();if(next==x)break;x=next;}
            if(!(x instanceof Activity))i.addFlags(Intent.FLAG_ACTIVITY_NEW_TASK);
            try{c.startActivity(i);}catch(Exception e){Toast.makeText(c,"Unable to open "+text,Toast.LENGTH_SHORT).show();}
        });addView(b,new LayoutParams(0,-2,1));
    }
}
