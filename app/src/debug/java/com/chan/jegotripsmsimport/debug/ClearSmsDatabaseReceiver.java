package com.chan.jegotripsmsimport.debug;

import android.app.Activity;
import android.content.BroadcastReceiver;
import android.content.Context;
import android.content.Intent;
import android.util.Log;
import com.chan.jegotripsmsimport.sms.DefaultSmsAppHelper;
import com.chan.jegotripsmsimport.sms.SmsDatabaseCleaner;

public final class ClearSmsDatabaseReceiver extends BroadcastReceiver {
    public static final String ACTION_CLEAR_SMS_DATABASE =
            "com.chan.jegotripsmsimport.DEBUG_CLEAR_SMS_DATABASE";
    public static final String EXTRA_CONFIRM = "confirm";
    private static final String TAG = "ClearSmsDatabase";

    @Override
    public void onReceive(Context context, Intent intent) {
        if (intent == null || !ACTION_CLEAR_SMS_DATABASE.equals(intent.getAction())) {
            setResult(Activity.RESULT_CANCELED, "不支持的清空命令", null);
            return;
        }
        if (!intent.getBooleanExtra(EXTRA_CONFIRM, false)) {
            setResult(Activity.RESULT_CANCELED, "缺少确认参数：--ez confirm true", null);
            return;
        }
        if (!DefaultSmsAppHelper.isDefaultSmsApp(context)) {
            setResult(Activity.RESULT_CANCELED, "当前应用不是默认短信应用，无法清空短信库", null);
            return;
        }

        int deleted = new SmsDatabaseCleaner().clear(context.getContentResolver());
        String message = "已清空短信数据库，删除 " + deleted + " 条短信";
        Log.i(TAG, message);
        setResult(Activity.RESULT_OK, message, null);
    }
}
