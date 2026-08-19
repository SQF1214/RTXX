package com.goodyear.xiot.base.utils;



import org.apache.commons.codec.binary.Base64;

import javax.crypto.Cipher;
import javax.crypto.KeyGenerator;
import javax.crypto.spec.SecretKeySpec;
import java.nio.charset.StandardCharsets;

/**
 * <p>
 * TODO
 * </p>
 *
 * @author 15382
 * @since 2022/6/30
 */
public class AESUtils {
// /*   public static final String DEFAULT_CODING = "utf-8";
//
//    *//**
//     * 解密
//     *//*
//    public static String decrypt(String encrypted, String key) throws Exception {
//        byte[] keyb = key.getBytes(DEFAULT_CODING);
////        MessageDigest md = MessageDigest.getInstance("MD5");
////        byte[] thedigest = md.digest(keyb);
//        SecretKeySpec skey = new SecretKeySpec(keyb, "AES");
//        Cipher dcipher = Cipher.getInstance("AES");
//        dcipher.init(Cipher.DECRYPT_MODE, skey);
//
//        byte[] clearbyte = dcipher.doFinal(toBytes(encrypted));
//
//        return new String(clearbyte);
//    }
//
//    *//**
//     * 加密
//     *//*
//    public static String encrypt(String content, String key) throws Exception {
//        byte[] input = content.getBytes(DEFAULT_CODING);
//
//        //MessageDigest md = MessageDigest.getInstance("MD5");
//        //byte[] thedigest = md.digest(key.getBytes(DEFAULT_CODING));
//        SecretKeySpec skc = new SecretKeySpec(key.getBytes(DEFAULT_CODING), "AES");
//        Cipher cipher = Cipher.getInstance("AES/ECB/PKCS5Padding");
//        cipher.init(Cipher.ENCRYPT_MODE, skc);
//
//        byte[] cipherText = new byte[cipher.getOutputSize(input.length)];
//        int ctLength = cipher.update(input, 0, input.length, cipherText, 0);
//        ctLength += cipher.doFinal(cipherText, ctLength);
//
//        return new String(org.apache.commons.codec.binary.Base64.encodeBase64(cipherText));
//    }
//
//    *//**
//     * 字符串转字节数组
//     *//*
//    private static byte[] toBytes(String hexString) {
//        int len = hexString.length() / 2;
//        byte[] result = new byte[len];
//        for (int i = 0; i < len; i++) {
//            result[i] = Integer.valueOf(hexString.substring(2 * i, 2 * i + 2), 16).byteValue();
//        }
//        return result;
//    }
//
//    *//**
//     * 字节转16进制数组
//     *//*
//    private static String byte2HexStr(byte buf[]) {
//        StringBuffer sb = new StringBuffer();
//        for (int i = 0; i < buf.length; i++) {
//            String hex = Integer.toHexString(buf[i] & 0xFF);
//            if (hex.length() == 1) {
//                hex = '0' + hex;
//            }
//            sb.append(hex);
//        }
//        return sb.toString();
//    }
//
//    public static void main(String[] args) throws Exception {
//        System.out.println("key = " + "qwertyuiopasdfgh");
//        System.out.println("text = " + "{\"code\":200,\"message\":\"操作成功\",\"data\":{\"token\":\"eyJhbGciOiJSUzI1NiIsInR5cCI6");
//        System.out.println("加密为： "+AESUtils.encrypt("{\"code\":200,\"message\":\"操作成功\",\"data\":{\"token\":\"eyJhbGciOiJSUzI1NiIsInR5cCI6", "qwertyuiopasdfgh"));
//        System.out.println("解密后： "+AESUtils.decrypt("169DE4F54ABA4719AACCF578A01045CFE14865B6DC71D48596221E9F8CF663B7EA1948861404CA1FE1ABD6ADA53F51A5E36F4966409AB9FCFA5616782C1DE9F35B01162D5C3A2BA3F20117D7616BAAF16AB8491F356EE1B34900A122E179B403", "qwertyuiopasdfgh"));
//    }
//*/


    //--------------AES---------------
    private static final String KEY = "qwertyuiopasdfgh";  // 密匙，必须16位
    private static final String ENCODING = "UTF-8"; // 编码
    private static final String ALGORITHM = "AES"; //算法
    private static final String CIPHER_ALGORITHM = "AES/ECB/PKCS5Padding"; // 默认的加密算法，ECB模式 // NOSONAR

    /**
     *  AES加密
     * @param data
     * @return String
     */
    public static String AESencrypt(String data,String key) throws Exception
    {
        KeyGenerator kgen = KeyGenerator.getInstance("AES");
        kgen.init(128);
        Cipher cipher = Cipher.getInstance(CIPHER_ALGORITHM);// NOSONAR
        cipher.init(Cipher.ENCRYPT_MODE,new SecretKeySpec(key.getBytes(),"AES"));
        byte[] b = cipher.doFinal(data.getBytes("utf-8"));
        //采用base64算法进行转码,避免出现中文乱码
        return Base64.encodeBase64String(b);
    }

    /**
     * AES解密
     * @param data
     * @return String
     */
    public static String AESdecrypt(String data,String key) throws Exception {
        KeyGenerator kgen = KeyGenerator.getInstance("AES");
        kgen.init(128);
        Cipher cipher = Cipher.getInstance(CIPHER_ALGORITHM);// NOSONAR
        cipher.init(Cipher.DECRYPT_MODE, new SecretKeySpec(key.getBytes(), "AES"));
        byte[] b = cipher.doFinal(Base64.decodeBase64(data.getBytes(StandardCharsets.UTF_8)));
        //采用base64算法进行转码,避免出现中文乱码
        return new String(b);
    }

}
