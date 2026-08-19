package com.goodyear.xiot.base.utils;

import lombok.extern.slf4j.Slf4j;

import javax.crypto.BadPaddingException;
import javax.crypto.Cipher;
import javax.crypto.IllegalBlockSizeException;
import javax.crypto.NoSuchPaddingException;
import javax.crypto.spec.SecretKeySpec;
import java.security.InvalidKeyException;
import java.security.NoSuchAlgorithmException;

/**
 * User: fredric
 * Date: 2020/3/16
 * Time: 9:09 上午
 * Description:
 */
@Slf4j
public class AesUtil {
    private static final String KEY_ALGORITHM = "AES";
    private static final String DEFAULT_CIPHER_ALGORITHM = "AES/ECB/PKCS5Padding";
    private static final byte[] initkeys = "p1iOAqBWl8AmMKg2".getBytes();


    public static byte[] decode(byte[] key, byte[] content){

        try {
            Cipher cipher = Cipher.getInstance(DEFAULT_CIPHER_ALGORITHM); //NOSONAR

            SecretKeySpec keySpec = new SecretKeySpec(key, KEY_ALGORITHM);

            cipher.init(Cipher.DECRYPT_MODE, keySpec);

            return cipher.doFinal(content);

        } catch (NoSuchAlgorithmException e) {
            log.error(e.toString());
            
        } catch (NoSuchPaddingException e) {
            log.error(e.toString());
            
        } catch (InvalidKeyException e) {
            log.error(e.toString());
            
        } catch (BadPaddingException e) {
            log.error(e.toString());
            
        } catch (IllegalBlockSizeException e) {
            log.error(e.toString());
            
        }

        return null;

    }


    public static byte[] encode(byte[] key, byte[] content){

        Cipher cipher = null;
        try {
            cipher = Cipher.getInstance(DEFAULT_CIPHER_ALGORITHM); //NOSONAR

            SecretKeySpec keySpec = new SecretKeySpec(key, KEY_ALGORITHM);

            cipher.init(Cipher.ENCRYPT_MODE, keySpec);

            return cipher.doFinal(content);
        } catch (NoSuchAlgorithmException e) {
            log.error(e.toString());
            
        } catch (NoSuchPaddingException e) {
            log.error(e.toString());
            
        } catch (BadPaddingException e) {
            log.error(e.toString());
            
        } catch (IllegalBlockSizeException e) {
            log.error(e.toString());
            
        } catch (InvalidKeyException e) {
            log.error(e.toString());
            
        }

        return null;

    }

    public static void main(String[] args) {

        byte[] testdata = {(byte)0xdd,(byte)0xb8, (byte)0x68,(byte)0x48,(byte)0xf2,(byte)0x3e,
                (byte)0xe0,(byte)0x5a,(byte)0xef,(byte)0xfc, (byte)0xea,(byte)0xe2,
                (byte)0x13,(byte)0x1d, (byte)0xb1,(byte)0x67 };

        //0xbf 0x8c 0xa3 0xcf 0x7d 0x4f 0x00 0x81 0xc5 0x64 0x2d 0x65 0x33 0x94 0x84 0xda 0xc5
        //0x21 0xd2 0xd0 0xc3 0x79 0x11 0x9a 0x13 0x6e 0x8b 0xf5 0xfc 0xe8 0x17 0xe8

        byte[] code = {(byte)0x01,(byte)0x61,(byte)0x01,(byte)0x00,(byte)0x01,(byte)0x01,(byte)0x01,
                (byte)0x01,(byte)0x01,(byte)0x01,(byte)0x01,(byte)0x01,(byte)0x01,(byte)0x01,(byte)0x01,
                (byte)0x01,(byte)0x01,(byte)0x01,
                (byte)0x01, (byte)0x8d, (byte)0xff};

        byte[] res = encode(initkeys, code);

        //byte[] res  = decode(initkeys, code);

        for(int i = 0; i < res.length; i++){
            System.out.printf("0x%02x ",res[i]);
        }
    }
}
