package com.nowone.cm.dto;

import com.nowone.cm.util.ClrUtil;

public class CharArrayTime {

    public final char[] data;
    public final char[] timeData;

    public CharArrayTime(char[] data, char[] timeData) {
        this.data = data;
        this.timeData = timeData;
    }

    public long getTime() {
        if (timeData == null || timeData.length < 1) {
            return 0L;
        }

        return Long.parseLong(new String(timeData));
    }

    public void clear() {
        ClrUtil.clear(data);
        ClrUtil.clear(timeData);
    }
}
