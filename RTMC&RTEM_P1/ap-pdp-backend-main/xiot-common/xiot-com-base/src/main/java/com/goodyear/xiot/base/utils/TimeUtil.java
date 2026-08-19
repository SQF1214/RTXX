package com.goodyear.xiot.base.utils;

import java.time.Duration;
import java.time.LocalDateTime;
import java.time.format.DateTimeFormatter;
import java.util.concurrent.TimeUnit;

import java.util.Calendar;

/**
 * User: fredric
 * Date: 2020/3/16
 * Time: 9:08 上午
 * Description:
 */
public class TimeUtil {

    public static String getTimeZone(){
        Calendar cal = Calendar.getInstance();
        int offset = cal.get(Calendar.ZONE_OFFSET);
        cal.add(Calendar.MILLISECOND, -offset);
        Long timeStampUTC = cal.getTimeInMillis();
        Long timeStamp = System.currentTimeMillis();
        Long timeZone = (timeStamp - timeStampUTC) / (1000 * 3600);
        return String.valueOf(timeZone);
    }

    private static final DateTimeFormatter FORMATTER = DateTimeFormatter.ofPattern("yyyy-MM-dd HH:mm:ss");

    public static String format(LocalDateTime dateTime,DateTimeFormatter formatter) {
        if (formatter == null) {
            formatter = FORMATTER;
        }
        return dateTime == null ? null : dateTime.format(formatter);
    }

    public static String formatDuration(LocalDateTime startTime, LocalDateTime endTime) {
        long totalSeconds = Duration.between(startTime,endTime).getSeconds();

        if (totalSeconds < 0) {
            return "N/A";
        }
        if (totalSeconds == 0) {
            return "0分钟";
        }

        long days = TimeUnit.SECONDS.toDays(totalSeconds);
        long hours = TimeUnit.SECONDS.toHours(totalSeconds) % 24;
        long minutes = TimeUnit.SECONDS.toMinutes(totalSeconds) % 60;

        StringBuilder sb = new StringBuilder();
        if (days > 0) {
            sb.append(days).append("天");
        }
        if (hours > 0) {
            sb.append(hours).append("小时");
        }
        if (minutes > 0) {
            sb.append(minutes).append("分钟");
        }
        // 小于1分钟,则
        if (sb.length() == 0 && totalSeconds > 0) {
            return "1分钟";
        }

        return sb.toString();
    }
}
