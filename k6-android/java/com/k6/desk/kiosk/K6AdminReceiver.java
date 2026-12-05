package com.k6.desk.kiosk;

import android.app.admin.DeviceAdminReceiver;
import android.content.Context;
import android.content.Intent;
import android.util.Log;

public class K6AdminReceiver extends DeviceAdminReceiver {

    private static final String TAG = "K6Admin";

    @Override
    public void onEnabled(Context context, Intent intent) {
        Log.i(TAG, "device admin enabled");
    }

    @Override
    public void onDisabled(Context context, Intent intent) {
        Log.w(TAG, "device admin disabled");
    }
}
