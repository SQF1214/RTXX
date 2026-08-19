package com.goodyear.xiot.base.utils;

import com.goodyear.xiot.base.constant.TimeSpan;
import com.goodyear.xiot.base.constant.TimeSpan;
import org.apache.commons.lang3.StringUtils;
import org.springframework.util.Assert;

import java.time.*;
import java.util.regex.Matcher;
import java.util.regex.Pattern;

/**
 * date: 2020/12/8
 * author: Spike
 * description: 主要用于时间日期字符串与毫秒值的互相转换。
 */
public class DateTimeUtils {
    private static final Pattern pattern = Pattern.compile("[a-zA-Z]");
    private static final int TIME_INDEX = 0;
    private static final int UNIT_INDEX = 1;

    public static void main(String[] args) {
        final Pattern pattern = Pattern.compile("[a-zA-Z]");
        String timespan = "1h";
        Matcher matcher = pattern.matcher(timespan);
        if (!matcher.find()) {
            throw new IllegalArgumentException("时间段参数的格式不正确: " + timespan);
        }
        int start = matcher.start();
        String value = timespan.substring(0, start);
        System.out.println("value = " + value);
        String unit = timespan.substring(start);
        System.out.println("unit = " + unit);

        LocalDateTime now = LocalDateTime.now();
//        LocalDateTime startTime = getStartTimeByTimespan(now, timespan);
//        System.out.println("startTime = " + startTime);


        Instant instant = now.toInstant(ZoneOffset.UTC);
        System.out.println("instant = " + instant);
        ZonedDateTime zonedDateTime = now.atZone(ZoneId.systemDefault());
        System.out.println("zonedDateTime = " + zonedDateTime);
//        Set<String> availableZoneIds = ZoneId.getAvailableZoneIds();
//        System.out.println("availableZoneIds = " + availableZoneIds);
        ZonedDateTime gmt = now.atZone(ZoneId.of("GMT"));
        System.out.println("gmt = " + gmt);
        ZonedDateTime cet = now.atZone(ZoneId.of("CET"));
        System.out.println("cet = " + cet);
        ZonedDateTime etcgmt = now.atZone(ZoneId.of("Etc/GMT"));
        System.out.println("etcgmt = " + etcgmt);
        Instant etcgmtInstant = etcgmt.toInstant();
        System.out.println("etcgmtInstant = " + etcgmtInstant);
        ZoneId gmtId = ZoneId.of("GMT");
 /*       String id = gmtId.getId();
        System.out.println("id = " + id);*/

        OffsetDateTime gmt1 = now.atOffset(ZoneOffset.of("+8"));
        System.out.println("gmt1 = " + gmt1);
    }

    /**
     * 这里以应用部署的本地时区为基准做时间转换
     *
     * @param zone
     * @return
     */
    public static String getZoneOffsetId(ZoneId zone) {
        // 应用本地时间
        LocalDateTime now = LocalDateTime.now();
        ZonedDateTime zdt = ZonedDateTime.of(now, zone);

        return zone.getRules().getStandardOffset(zdt.toInstant()).getId();
    }

    /**
     * 毫秒值转为时间日期字符串
     * 1607393520926 -> 2020-12-08T02:12:00.926Z
     *
     * @param mills unix毫秒时间戳
     * @return
     */
    public static String millisToUtcStr(Long mills) {
        Assert.notNull(mills, "转换失败时间毫秒值不能为空");
        return Instant.ofEpochMilli(mills).atZone(ZoneOffset.UTC).toString();
    }

    /**
     * UTC时间日期字符串转为毫秒值
     * 2020-12-08T02:12:00.926Z -> 1607393520926
     *
     * @param utcStr UTC时间字符串
     * @return
     */
    public static Long utcStrToMillis(String utcStr) {
        if (StringUtils.isBlank(utcStr)) throw new IllegalArgumentException("UTC时间字符串不能为空");
        return Instant.parse(utcStr).toEpochMilli();
    }

    /**
     * LocalDateTime实例对象 -> 1607393520926
     *
     * @param localDateTime
     * @return
     */
    public static Long utcMillisOfLDT(LocalDateTime localDateTime) {
        return localDateTime.atOffset(ZoneOffset.UTC).toInstant().toEpochMilli();
    }

    /**
     * 需要注意  结果没有z
     * 1607393520926 -> 2020-12-08T02:12:00.926
     *
     * @param utcMillis
     * @return
     */
    public static LocalDateTime ldtOfUtcMillis(Long utcMillis) {
        return Instant.ofEpochMilli(utcMillis).atZone(ZoneOffset.UTC).toLocalDateTime();
    }

    public static LocalDateTime getStartTimeByTimespan(final LocalDateTime current, final String timespan) {
        String[] split = splitTimespan(timespan);
        return calculateTime(split[TIME_INDEX], split[UNIT_INDEX], current);
    }

    private static LocalDateTime calculateTime(String time, String unit, LocalDateTime current) {
        TimeSpan tsUnit = TimeSpan.getTimeSpanByUnit(unit);
        if (null == tsUnit) {
            throw new IllegalArgumentException("时间单位不能为空: " + unit);
        }
        long timeL = Long.parseLong(time);
        switch (tsUnit) {
            case SECONDS:
                return current.minusSeconds(timeL);
            case MINS:
                return current.minusMinutes(timeL);
            case HOURS:
                return current.minusHours(timeL);
            case DAYS:
                return current.minusDays(timeL);
            case MONTHS:
                return current.minusMonths(timeL);
            case YEARS:
                return current.minusYears(timeL);
            default:
                throw new IllegalArgumentException("时间单位不支持: " + tsUnit);
        }
    }

    /**
     * // 3H -> {3,H}
     *
     * @param timespan
     * @return
     */
    private static String[] splitTimespan(final String timespan) {
        Matcher matcher = pattern.matcher(timespan);
        if (!matcher.find()) {
            throw new IllegalArgumentException("时间段参数的格式不正确: " + timespan);
        }
        int start = matcher.start();
        String value = timespan.substring(0, start);
        String unit = timespan.substring(start);
        return new String[]{value, unit};
    }

    public static String timeStrCompletion(String dateTimeStr) {
        // 2021-04-01T12:00+08:00
        String dateStr = dateTimeStr.split("T")[0];
        String timeStr = dateTimeStr.split("T")[1];
        // timeStr中":"的数量
        String newStr = timeStr.replace(":", "");
        int num = timeStr.length() - newStr.length();
        if (num > 3) throw new IllegalArgumentException();
        if (num == 3) return dateTimeStr;
        int target = timeStr.indexOf('+');
        String time = timeStr.substring(0, target);
        String timeSuffix = timeStr.substring(target);
        StringBuilder timeBuilder = new StringBuilder(time);
        StringBuilder completeTime = timeBuilder.append(":00").append(timeSuffix);
        String newDateTimeStr = new StringBuilder(dateStr).append("T").append(completeTime).toString();
        return newDateTimeStr;
    }
}
