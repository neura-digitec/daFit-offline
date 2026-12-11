package com.neura.offline;
import android.app.Activity;
import android.os.Bundle;
import android.widget.*;
public final class HealthPermissionRationale extends Activity {
    @Override public void onCreate(Bundle state){
        super.onCreate(state);
        LinearLayout layout=new LinearLayout(this);layout.setOrientation(LinearLayout.VERTICAL);layout.setPadding(24,24,24,24);
        TextView title=new TextView(this);title.setText("Health Connect access");title.setTextSize(24);layout.addView(title);
        TextView info=new TextView(this);info.setText("The added Arogya health reader requests read-only access to your selected health categories for local viewing and reports. It does not write health records or add a remote service. The original Da Fit and Fastrack applications retain their own network behavior. Exported reports contain private health information. You can revoke access in Android Health Connect settings.");info.setTextSize(16);layout.addView(info);
        Button close=new Button(this);close.setText("Close");close.setOnClickListener(v->finish());layout.addView(close);setContentView(layout);
    }
}
