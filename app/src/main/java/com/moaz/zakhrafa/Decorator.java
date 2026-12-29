package com.moaz.zakhrafa;

import com.chaquo.python.Python;

/** الواجهة الوحيدة بين جافا وبايثون: كل الزخرفة تحصل في zakhrafa.py على الجهاز. */
public final class Decorator {

    private Decorator() {
    }

    public static String decorateJson(String text) {
        if (!Python.isStarted()) {
            throw new IllegalStateException("Python is not started");
        }
        return Python.getInstance()
                .getModule("zakhrafa")
                .callAttr("decorate", text)
                .toString();
    }
}
