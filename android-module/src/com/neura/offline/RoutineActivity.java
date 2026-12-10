package com.neura.offline;
import android.app.Activity;
import android.os.Bundle;
import android.graphics.Color;
import android.widget.*;
public final class RoutineActivity extends Activity {
    @Override public void onCreate(Bundle saved){
        super.onCreate(saved);
        boolean medicine=getIntent().getBooleanExtra("medicine",false);
        setTitle(medicine?"Medicines":"Daily tasks");
        LinearLayout root=new LinearLayout(this);root.setOrientation(1);root.setBackgroundColor(Color.WHITE);
        Button back=new Button(this);back.setText("Back to Da Fit");back.setOnClickListener(v->finish());root.addView(back);
        ScrollView sc=new ScrollView(this);sc.setFillViewport(true);sc.addView(new RoutinePanel(this,medicine).view());
        root.addView(sc,new LinearLayout.LayoutParams(-1,0,1));setContentView(root);
    }
}
