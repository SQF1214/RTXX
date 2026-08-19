package com.goodyear.xiot.base.utils;

import java.util.regex.Pattern;

/**
 * 密码正则工具类
 */
public class PasswordRegularUtil {
    /**
     * 假定设置密码时，密码规则为： 必须包含 字母+数字+特殊符号
     * 解决思路：
     * 1、遍历字符串的字符数组，查看是否包含目标特殊字符，若包含，则标记字符串
     * 包含特殊字符，并替换当前特殊字符为''。
     * 2、判断剩下的字符组成的字符串，是否包含字母+数字
     *
     * 1、2都通过，则符合规则
     *
     * @return true:符合规则，false:不符合规则
     */
    //特殊字符
    public static final String SPEC_CHARACTERS = " !\"#$%&'()*+,-./:;<=>?@\\]\\[^_`{|}~";
    // 纯字母
    public static final String character = "[a-zA-Z]{1,}$";
    // 纯数字
    public static final String numberic = "[0-9]{1,}$";
    // 字母和数字
    public static final String number_and_character = "((^[a-zA-Z]{1,}[0-9]{1,}[a-zA-Z0-9]*)+)" + // NOSONAR
            "|((^[0-9]{1,}[a-zA-Z]{1,}[a-zA-Z0-9]*)+)$"; // NOSONAR
    // 字母或数字
    public static final String number_or_character = "[a-zA-Z0-9]+$";
    // 字母数字下划线
    public static final String ncw = "\\w+$";

    public static boolean checkString(String targetString) {
        String opStr = targetString;
        boolean isLegal = false;
        boolean hasSpecChar = false;
        char[] charArray = opStr.toCharArray();
        for (char c : charArray) {
            if (SPEC_CHARACTERS.contains(String.valueOf(c))) {
                hasSpecChar = true;
                // 替换此字符串
                opStr = opStr.replace(c, ' ');
            }
        }
        String excSpecCharStr = opStr.replace(" ", "");
//        boolean isPureNum = Pattern.compile(numberic).matcher(excSpecCharStr).matches();
//        boolean isPureChar = Pattern.compile(character).matcher(excSpecCharStr).matches();
        boolean isNumAndChar = Pattern.compile(number_and_character).matcher(excSpecCharStr).matches();// NOSONAR
//        isLegal = ((isPureNum && hasSpecChar)
//                || (isPureChar && hasSpecChar) || isNumAndChar && hasSpecChar) || isNumAndChar;
        isLegal = hasSpecChar && isNumAndChar;
                System.out.println("字符串：" + targetString + ",是否符合规则：" + isLegal);
        System.out.println("---------------");
        return isLegal;
    }

    public static void main(String[] args) {
        checkString("fasdagd");
        checkString("41234123");
        checkString("#$%^&&*(");
        checkString("fasd$$");
        checkString("fa sd");
        checkString("41234%%%");
        checkString("fasd41^(324");
        checkString("fa413%^&*");
        checkString("&%fa413%^&*");
        checkString("password123456!@");
    }

}
