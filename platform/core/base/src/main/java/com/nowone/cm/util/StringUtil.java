package com.nowone.cm.util;

import java.util.Arrays;
import java.util.List;

public class StringUtil {

    public static List<String> toList(String str) {
        return toList(str, ",");
    }

    public static List<String> toList(String str, String delim) {

        if (str == null) {
            return List.of();
        }

        return Arrays.stream(str.split(delim)).map(String::trim).toList();
    }

    public static String toStr(List<String> list) {
        return toStr(list, ",");
    }

    public static String toStr(List<String> list, String delim) {

        if (list == null || list.isEmpty()) {
            return null;
        }

        return String.join(delim, list);
    }
}
