package ru.fujitsu.cafeteria.util;

import lombok.experimental.UtilityClass;

@UtilityClass
public class QueryUtils {

    public static String formPattern(String query) {
        return String.join("", "%", query, "%");
    }

    public static boolean isCountQuery(Class<?> resultType) {
        return resultType == Long.class || resultType == long.class;
    }
}
