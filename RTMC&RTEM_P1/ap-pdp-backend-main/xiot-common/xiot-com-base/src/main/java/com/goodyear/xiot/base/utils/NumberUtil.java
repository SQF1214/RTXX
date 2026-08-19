package com.goodyear.xiot.base.utils;

import java.text.SimpleDateFormat;
import java.time.LocalDateTime;
import java.time.ZoneOffset;
import java.util.Date;
import java.util.Random;
import java.util.UUID;

/**
 * Created by hutliu on 2015/3/17.
 */
public class NumberUtil {

    //生成32位数字
    public static String makeNo() {
        Date date = new Date();
        SimpleDateFormat DateFormat = new SimpleDateFormat("yyyyMMddHHmmssSSS");
        String DateStr = DateFormat.format(date);          //17位时间
        return DateStr + RandomUtil(15);
    }

    //生成随机数 CodeNum---随机数长度
    public static String RandomUtil(int CodeNum) {
        int rnd = Math.abs(UUID.randomUUID().hashCode()); // NOSONAR
        int random = (int) (rnd % Math.pow(10, CodeNum));
        return String.format("%0" + CodeNum + "d", random);
    }

    //获取当前时间时间戳
    public static String getTimeStamp(){
//        return Long.toString(LocalDateTime.now().toInstant(ZoneOffset.of("+8")).toEpochMilli());
        return Long.toString(LocalDateTime.now().toEpochSecond(ZoneOffset.of("+8")));
    }

    public static boolean notEmpty(Number number) {
        if (number!=null){
            return  true;
        }

        return false;
    }

    public static String getUUID(){
        return UUID.randomUUID().toString().replace("-", "");
    }

    /**
     * 生成字母+数字的随机字符串
     * @param length 长度
     * @return
     */
    public static String createCharAndNumr(int length) {
        String val = "";

        Random random = new Random();// NOSONAR
        for(int i = 0; i < length; i++)
        {
            String charOrNum = random.nextInt(2) % 2 == 0 ? "char" : "num"; // 输出字母还是数字

            if("char".equalsIgnoreCase(charOrNum)) // 字符串
            {
                int choice = random.nextInt(2) % 2 == 0 ? 65 : 97; //取得大写字母还是小写字母
                val += (char) (choice + random.nextInt(26));
            }
            else if("num".equalsIgnoreCase(charOrNum)) // 数字
            {
                val += String.valueOf(random.nextInt(10));
            }
        }

        return val;
    }

    public static void main(String[] args) {
        System.out.println(createCharAndNumr(14));
    }
}
