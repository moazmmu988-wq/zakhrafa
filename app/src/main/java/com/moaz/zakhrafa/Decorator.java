package com.moaz.zakhrafa;

import android.content.Context;

import com.chaquo.python.Python;
import com.chaquo.python.android.AndroidPlatform;

/** الواجهة الوحيدة بين جافا وبايثون: كل الزخرفة تحصل في zakhrafa.py على الجهاز. */
public final class Decorator {

    private static final Object LOCK = new Object();

    private Decorator() {
    }

    /** لازم تتنادى من ثريد مش الـUI، عشان تشغيل بايثون أول مرة بياخد جزء من الثانية. */
    public static String decorateJson(Context context, String text) {
        startPythonIfNeeded(context.getApplicationContext());
        return Python.getInstance()
                .getModule("zakhrafa")
                .callAttr("decorate", text)
                .toString();
    }

    private static void startPythonIfNeeded(Context context) {
        if (Python.isStarted()) {
            return;
        }
        synchronized (LOCK) {
            if (!Python.isStarted()) {
                Python.start(new AndroidPlatform(context));
            }
        }
    }
}
