/*
 * Licensed to the Apache Software Foundation (ASF) under one or more
 * contributor license agreements.  See the NOTICE file distributed with
 * this work for additional information regarding copyright ownership.
 * The ASF licenses this file to You under the Apache License, Version 2.0
 * (the "License"); you may not use this file except in compliance with
 * the License.  You may obtain a copy of the License at
 *
 *     http://www.apache.org/licenses/LICENSE-2.0
 *
 * Unless required by applicable law or agreed to in writing, software
 * distributed under the License is distributed on an "AS IS" BASIS,
 * WITHOUT WARRANTIES OR CONDITIONS OF ANY KIND, either express or implied.
 * See the License for the specific language governing permissions and
 * limitations under the License.
 */

package org.apache.shenyu.plugin.license;

import org.slf4j.Logger;
import org.slf4j.LoggerFactory;

import javax.crypto.Cipher;
import javax.crypto.KeyGenerator;
import javax.crypto.SecretKey;
import javax.crypto.spec.IvParameterSpec;
import javax.crypto.spec.SecretKeySpec;
import java.nio.charset.StandardCharsets;
import java.security.NoSuchAlgorithmException;
import java.security.SecureRandom;
import java.util.Base64;

public class AES {
    private static final Logger LOG = LoggerFactory.getLogger(AES.class);

    private static final String KEY_ALGORITHM = "AES";

    /**
     * 参数按"加密算法/模式/填充模式".
     *
     * <p>
     * (1) 加密算法有：AES.
     * (2) 模式有CBC(有向量模式)和ECB(无向量模式)等，使用CBC模式需要定义一个IvParameterSpec对象，使用CBC模式更加安全，一般建议使用CBC模式.
     * (3) 填充模式:NoPadding、PKCS5Padding、PKCS7Padding等.
     * </p>
     */

    private static final String CIPHER_ALGORITHM = "AES/CBC/PKCS5Padding";

    /**
     * 生成AES密钥.
     *
     * @param keySize 密钥长度
     * @return 密钥
     * @throws NoSuchAlgorithmException 异常
     */
    public static String generateKey(final int keySize) throws NoSuchAlgorithmException {
        KeyGenerator keyGenerator = KeyGenerator.getInstance(KEY_ALGORITHM);
        keyGenerator.init(keySize, new SecureRandom());
        SecretKey secretKey = keyGenerator.generateKey();
        return new String(Base64.getEncoder().encode(secretKey.getEncoded()), StandardCharsets.UTF_8);
    }

    /**
     * 生成AES IV.
     *
     * @return IV
     */
    public static String generateIv() {
        byte[] ivBytes = new byte[16];
        SecureRandom secureRandom = new SecureRandom();
        secureRandom.nextBytes(ivBytes);
        return new String(Base64.getEncoder().encode(ivBytes), StandardCharsets.UTF_8);
    }

    /**
     * 使用AES加密数据.
     *
     * @param data 加密数据
     * @param key  密钥
     * @param iv   初始化随机向量
     * @return 加密后的密文
     * @throws Exception 异常
     */
    public static String encrypt(final String data, final String key, final String iv) throws Exception {
        //密钥base64解码
        byte[] decode = Base64.getDecoder().decode(key);
        SecretKeySpec secretKeySpec = new SecretKeySpec(decode, KEY_ALGORITHM);
        byte[] ivBytes = Base64.getDecoder().decode(iv);
        IvParameterSpec ivSpec = new IvParameterSpec(ivBytes);
        //根据参数获取加密实例
        Cipher cipher = Cipher.getInstance(CIPHER_ALGORITHM);
        //初始化对象为加密模式
        cipher.init(Cipher.ENCRYPT_MODE, secretKeySpec, ivSpec);
        //加密后的密文进行base64编码
        return Base64.getEncoder().encodeToString(cipher.doFinal(data.getBytes()));
    }

    /**
     * 使用AES解密密文.
     *
     * @param encrypt 加密后的密文
     * @param key     密钥
     * @param iv      初始化随机向量
     * @return 解密后的数据
     * @throws Exception 异常
     */
    public static String decrypt(final String encrypt, final String key, final String iv) throws Exception {
        //密钥base64解码
        byte[] decode = Base64.getDecoder().decode(key);
        SecretKeySpec secretKeySpec = new SecretKeySpec(decode, KEY_ALGORITHM);
        Cipher cipher = Cipher.getInstance(CIPHER_ALGORITHM);
        byte[] ivBytes = Base64.getDecoder().decode(iv);
        IvParameterSpec ivSpec = new IvParameterSpec(ivBytes);
        //初始化对象为解密模式
        cipher.init(Cipher.DECRYPT_MODE, secretKeySpec, ivSpec);
        byte[] dateBytes = Base64.getDecoder().decode(encrypt);
        //解密并转换为字符串
        return new String(cipher.doFinal(dateBytes));
    }

    public static void main(final String[] args) throws Exception {
        String iv = "U8TA8pMUq7Sz1VYsut+95w==";
        LOG.info("iv:" + iv);
        String key = "DQyA2XoJ3vORH4Wb3ckMVpjFPh2tVYV3ibkRgWzmhQc=";
        LOG.info("key:" + key);
        String plainText = "Hello,world!";
        LOG.info("加密前的数据：" + plainText);
        String encrypt = AES.encrypt(plainText, key, iv);
        LOG.info("加密后的密文：" + encrypt);
        String decryptedText = AES.decrypt("encrypt", key, iv);
        LOG.info("解密后的数据：" + decryptedText);
    }
}