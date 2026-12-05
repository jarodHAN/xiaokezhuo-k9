package com.k6.desk.kiosk;

import android.content.BroadcastReceiver;
import android.content.Context;
import android.content.Intent;
import android.util.Log;

import com.k6.desk.MainActivity;

/** 开机 / 更新后自动回到应用（Device Owner 或默认桌面时生效） */
public class BootReceiver extends BroadcastReceiver {

    @Override
    public void onReceive(Context context, Intent intent) {
        String a = intent == null ? "" : intent.getAction();
        Log.i("K6Boot", "received " + a);
        try {
            Intent i = new Intent(context, MainActivity.class);
            i.addFlags(Intent.FLAG_ACTIVITY_NEW_TASK | Intent.FLAG_ACTIVITY_CLEAR_TOP);
            i.putExtra("from_boot", true);
            context.startActivity(i);
        } catch (Throwable t) {
            Log.w("K6Boot", "start failed", t);
        }
    }
}
