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

package org.apache.shenyu.plugin.encrypt.utils;

import cn.hutool.core.codec.Base64Decoder;
import cn.hutool.core.codec.Base64Encoder;
import cn.hutool.crypto.SecureUtil;
import cn.hutool.crypto.SmUtil;
import cn.hutool.crypto.asymmetric.KeyType;
import cn.hutool.crypto.asymmetric.RSA;
import cn.hutool.crypto.asymmetric.SM2;
import cn.hutool.crypto.symmetric.DES;
import cn.hutool.crypto.symmetric.SymmetricAlgorithm;
import cn.hutool.crypto.symmetric.SymmetricCrypto;
import org.apache.commons.lang3.StringUtils;
import org.apache.shenyu.plugin.encrypt.enums.EncryptEnum;
import org.bouncycastle.jce.provider.BouncyCastleProvider;
import org.bouncycastle.util.encoders.Hex;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;

import javax.crypto.KeyGenerator;
import java.nio.charset.StandardCharsets;
import java.security.KeyPair;
import java.security.PublicKey;
import java.security.SecureRandom;
import java.security.Security;
import java.security.PrivateKey;
import java.util.Base64;
import java.util.HashMap;
import java.util.Map;

/**
 * secret manage tool support des,sm4,rsa,sm2.
 *
 * @since : 2022-12-15 09:40
 */
public class EncryptUtils {
    private static final Logger LOG = LoggerFactory.getLogger(EncryptUtils.class);

    static {
        if (null == Security.getProvider(BouncyCastleProvider.PROVIDER_NAME)) {
            Security.addProvider(new BouncyCastleProvider());
        }
    }

    /**
     * des生成密钥，并转为字符串.
     *
     * @return DES加密生成
     * @since : 2022/12/15 11:06 上午
     */
    public static String desGenerateKeyPair() {
        try {
            byte[] key = SecureUtil.generateKey(SymmetricAlgorithm.DES.getValue()).getEncoded();
            return Base64Encoder.encode(key);
        } catch (Exception e) {
            LOG.error("【des生成密钥】失败:{}", e.getMessage());
        }
        return null;
    }

    /**
     * des密钥加密.
     * @param content   要加密的内容
     * @param secretKey 密钥
     * @return des解密后串
     */
    public static String desEncrypt(final String content, final String secretKey) {
        if (StringUtils.isBlank(secretKey)) {
            LOG.info("【des密钥加密,密钥为空】失败:{}", secretKey);
            return null;
        }
        try {
            byte[] key = new byte[0];
            key = Base64Decoder.decode(secretKey);
            DES des = SecureUtil.des(key);
            return des.encryptHex(content);
        } catch (Exception e) {
            LOG.error("【des密钥加密】失败{}", e.getMessage());
        }
        return null;
    }

    /**
     * des密钥解密.
     *
     * @param content   要解密的内容
     * @param secretKey 密钥
     * @return des解密
     */
    public static String desDecrypt(final String content, final String secretKey) {
        if (StringUtils.isBlank(secretKey)) {
            LOG.info("【des密钥解密,密钥为空】失败:{}", secretKey);
            return null;
        }
        try {
            byte[] key = new byte[0];
            key = Base64Decoder.decode(secretKey);
            DES des = SecureUtil.des(key);
            return des.decryptStr(content);
        } catch (Exception e) {
            LOG.error("【des密钥解密】失败:{}", e.getMessage());
        }
        return null;
    }

    /**
     * sm4生成密钥，并转为字符串.
     * @return sm4加密对
     * @since : 2022/12/15 11:06
     */
    public static String sm4GenerateKeyPair() {
        try {
            KeyGenerator kg = KeyGenerator.getInstance("SM4", BouncyCastleProvider.PROVIDER_NAME);
            kg.init(64, new SecureRandom());
            return Hex.toHexString(kg.generateKey().getEncoded());
        } catch (Exception e) {
            LOG.info("【sm4生成密钥】失败:{}", e.getMessage());
        }
        return null;
    }

    /**
     * sm4密钥加密.
     *
     * @param content   要加密的内容
     * @param secretKey 密钥
     * @return sm4加密
     */
    public static String sm4Encrypt(final String content, final String secretKey) {
        if (StringUtils.isBlank(secretKey)) {
            LOG.info("【sm4密钥加密,密钥为空】失败:{}", secretKey);
            return null;
        }
        try {
            SymmetricCrypto sm4 = new SymmetricCrypto("SM4/ECB/PKCS5Padding", secretKey.getBytes());
            return sm4.encryptHex(content);
        } catch (Exception e) {
            LOG.info("【sm4密钥加密】失败:{}", e.getMessage());
        }
        return null;
    }

    /**
     * sm4密钥解密.
     *
     * @param content   要解密的内容
     * @param secretKey 密钥
     * @return sm4解密
     */
    public static String sm4Decrypt(final String content, final String secretKey) {
        if (StringUtils.isBlank(secretKey)) {
            LOG.info("【sm4密钥解密,密钥为空】失败:{}", secretKey);
            return null;
        }
        try {
            SymmetricCrypto sm4 = new SymmetricCrypto("SM4/ECB/PKCS5Padding", secretKey.getBytes());
            return sm4.decryptStr(content);
        } catch (Exception e) {
            LOG.info("【sm4密钥解密】失败:{}", e.getMessage());
        }
        return null;
    }

    /**
     * rsa生成公钥私钥对，并转为字符串.
     * @return map
     * @since : 2022/12/15 11:06
     */
    public static Map<String, String> rsaGenerateKeyPair() {
        try {
            //生成公私钥对
            KeyPair pair = SecureUtil.generateKeyPair("RSA");
            PrivateKey privateKey = pair.getPrivate();
            PublicKey publicKey = pair.getPublic();
            // 获得公钥
            String publicKeyStr = bytesToBase64(publicKey.getEncoded());
            // 获得私钥
            String privateKeyStr = bytesToBase64(privateKey.getEncoded());
            Map<String, String> map = new HashMap<>(2);
            map.put("RSAPublicKey", publicKeyStr);
            map.put("RSAPrivateKey", privateKeyStr);
            return map;
        } catch (Exception e) {
            LOG.info("【rsa生成公钥私钥对】失败:{}", e.getMessage());
        }
        return new HashMap<>();
    }

    /**
     * 字节数组转Base64编码.
     *
     * @param bytes 字节数组
     * @return Base64编码
     */
    private static String bytesToBase64(final byte[] bytes) {
        byte[] encodedBytes = Base64.getEncoder().encode(bytes);
        return new String(encodedBytes, StandardCharsets.UTF_8);
    }

    /**
     * rsa公钥加密.
     *
     * @param content   要加密的内容
     * @param publicKey 公钥
     * @return rsa加密
     */
    public static String rsaEncrypt(final String content, final String publicKey) {
        if (StringUtils.isBlank(publicKey)) {
            LOG.info("【rsa公钥加密,密钥为空】失败:{}", publicKey);
            return null;
        }
        try {
            RSA rsa = new RSA(null, publicKey);
            return rsa.encryptBase64(content, KeyType.PublicKey);
        } catch (Exception e) {
            LOG.info("【rsa公钥加密】失败:{}", e.getMessage());
        }
        return null;
    }

    /**
     * rsa私钥解密.
     *
     * @param content    要解密的内容
     * @param privateKey 私钥
     * @return rsa解密
     */
    public static String rsaDecrypt(final String content, final String privateKey) {
        if (StringUtils.isBlank(privateKey)) {
            LOG.info("【rsa私钥解密,密钥为空】失败：{}", privateKey);
            return null;
        }
        try {
            RSA rsa = new RSA(privateKey, null);
            return rsa.decryptStr(content, KeyType.PrivateKey);
        } catch (Exception e) {
            LOG.info("【rsa私钥解密】失败:{}", e.getMessage());
        }
        return null;
    }


    /**
     * sm2生成公钥私钥对，并转为字符串.
     * @return map
     * @since : 2022/12/15 11:06 上午
     */
    public static Map<String, String> sm2GenerateKeyPair() {
        try {
            //生成公私钥对
            KeyPair sm2Pair = SecureUtil.generateKeyPair("SM2");
            PrivateKey privateKey = sm2Pair.getPrivate();
            PublicKey publicKey = sm2Pair.getPublic();
            // 获得公钥
            String publicKeyStr = bytesToBase64(publicKey.getEncoded());
            // 获得私钥
            String privateKeyStr = bytesToBase64(privateKey.getEncoded());
            Map<String, String> map = new HashMap<>(2);
            map.put("SM2PublicKey", publicKeyStr);
            map.put("SM2PrivateKey", privateKeyStr);
            return map;
        } catch (Exception e) {
            LOG.info("【sm2生成公钥私钥对】失败:{}", e.getMessage());
        }
        return new HashMap<>();
    }

    /**
     * sm2公钥加密.
     *
     * @param content   要加密的内容
     * @param publicKey 公钥
     * @return sm2加密
     */
    public static String sm2Encrypt(final String content, final String publicKey) {
        if (StringUtils.isBlank(publicKey)) {
            LOG.info("========【sm2公钥加密,密钥为空】失败========:{}", publicKey);
            return null;
        }
        try {
            SM2 sm2 = SmUtil.sm2(null, publicKey);
            return sm2.encryptBase64(content, KeyType.PublicKey);
        } catch (Exception e) {
            LOG.info("========【sm2公钥加密】失败========:{}", e.getMessage());
        }
        return null;
    }

    /**
     * sm2私钥解密.
     *
     * @param content    要解密的内容
     * @param privateKey 私钥
     * @return sm2解密
     */
    public static String sm2Decrypt(final String content, final String privateKey) {
        if (StringUtils.isBlank(privateKey)) {
            LOG.info("========【sm2私钥解密,密钥为空】失败========:{}", privateKey);
            return null;
        }
        try {
            SM2 sm2 = SmUtil.sm2(privateKey, null);
            return sm2.decryptStr(content, KeyType.PrivateKey);
        } catch (Exception e) {
            LOG.info("========【sm2私钥解密】失败========:{}", e.getMessage());
        }
        return null;
    }

    /**
     * 解密
     * 通过加密类型,加密内容,加密密钥获取解密信息.
     *
     * @param encryptType 解密方式 des,sm4,rsa,sm2
     * @param content     解密内容
     * @param secretKey   密钥
     * @return string
     * @since : 2022/12/29 9:57
     */
    public static String decryptContentByEncryptType(final String encryptType, final String content,
                                                     final String secretKey) {
        if (StringUtils.isBlank(encryptType)) {
            LOG.info("========【shenyu网关解密,解密方式为空】解密失败========:{}", encryptType);
            return null;
        }
        // 加密内容为空,不进行加密
        if (StringUtils.isBlank(content) || "null".equals(content)) {
            LOG.info("========【shenyu网关解密,解密内容为空】解密失败========:{}", "为null");
            return null;
        }
        try {
            if (encryptType.equals(EncryptEnum.DES.getCode())) {
                return desDecrypt(content, secretKey);
            } else if (encryptType.equals(EncryptEnum.SM4.getCode())) {
                return sm4Decrypt(content, secretKey);
            } else if (encryptType.equals(EncryptEnum.RSA.getCode())) {
                return rsaDecrypt(content, secretKey);
            } else if (encryptType.equals(EncryptEnum.SM2.getCode())) {
                return sm2Decrypt(content, secretKey);
            } else {
                LOG.info("========【shenyu网关解密,解密方式{}未知】解密失败========", encryptType);
                return null;
            }
        } catch (Exception e) {
            LOG.info("========【shenyu网关解密,私钥解密】解密失败========:{}", e.getMessage());
        }
        return null;
    }

    /**
     * 加密
     * 通过加密类型,原始内容进行加密.
     *
     * @param encryptType 加密方式 des,sm4,rsa,sm2
     * @param content     原始内容
     * @param secretKey   密钥
     * @return string
     * @since : 2022/12/29 9:57 上午
     */
    public static String encryptContentByEncryptType(final String encryptType, final String content,
                                                     final String secretKey) {
        // 加密密钥为空,不进行加密
        if (StringUtils.isBlank(encryptType)) {
            LOG.info("========【shenyu网关加密,加密方式为空】加密失败========:{}", "null");
            return null;
        }
        // 加密内容为空,不进行加密
        if (StringUtils.isBlank(content) || "null".equals(content)) {
            LOG.info("========【shenyu网关加密,加密内容为空】加密失败========:{}", "null");
            return null;
        }
        try {
            if (encryptType.equals(EncryptEnum.DES.getCode())) {
                return desEncrypt(content, secretKey);
            } else if (encryptType.equals(EncryptEnum.SM4.getCode())) {
                return sm4Encrypt(content, secretKey);
            } else if (encryptType.equals(EncryptEnum.RSA.getCode())) {
                return rsaEncrypt(content, secretKey);
            } else if (encryptType.equals(EncryptEnum.SM2.getCode())) {
                return sm2Encrypt(content, secretKey);
            } else {
                LOG.info("========【shenyu网关加密,加密方式{}未知】加密失败========", encryptType);
                return null;
            }
        } catch (Exception e) {
            LOG.info("========【shenyu网关加密,私钥加密】加密失败========:{}", e.getMessage());
        }
        return null;
    }

}
