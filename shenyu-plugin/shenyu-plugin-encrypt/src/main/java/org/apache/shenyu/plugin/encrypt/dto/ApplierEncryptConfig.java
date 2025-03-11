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

package org.apache.shenyu.plugin.encrypt.dto;

import java.io.Serializable;

/**
 * application secret info.
 */
public class ApplierEncryptConfig implements Serializable {

    /**
     * application id.
     */
    private String appKey;

    /**
     * param type：des,sm4,rsa,sm2.
     */
    private String paramDecryptType;

    /**
     * Input decryption symmetric encryption key.
     */
    private String decryptSymmetricalKey;

    /**
     * Input decryption asymmetric encryption public key.
     */
    private String decryptPublicKey;

    /**
     * Input decryption asymmetric encryption private key.
     */
    private String decryptSecretKey;

    /**
     * Parameter encryption type：des,sm4,rsa,sm2.
     */
    private String responseDecryptType;

    /**
     * Output parameter encryption symmetric encryption key.
     */
    private String encryptSymmetricalKey;

    /**
     * Asymmetric encryption public key with parameter encryption.
     */
    private String encryptPublicKey;

    /**
     * Asymmetric encryption private key for parameter encryption.
     */
    private String encryptSecretKey;

    /**
     * get app key.
     *
     * @return appKey
     */
    public String getAppKey() {
        return appKey;
    }

    /**
     * set app key.
     *
     * @param appKey app key
     */
    public void setAppKey(final String appKey) {
        this.appKey = appKey;
    }

    public String getParamDecryptType() {
        return paramDecryptType;
    }

    public void setParamDecryptType(final String paramDecryptType) {
        this.paramDecryptType = paramDecryptType;
    }

    public String getDecryptSymmetricalKey() {
        return decryptSymmetricalKey;
    }

    public void setDecryptSymmetricalKey(final String decryptSymmetricalKey) {
        this.decryptSymmetricalKey = decryptSymmetricalKey;
    }

    public String getDecryptPublicKey() {
        return decryptPublicKey;
    }

    public void setDecryptPublicKey(final String decryptPublicKey) {
        this.decryptPublicKey = decryptPublicKey;
    }

    public String getDecryptSecretKey() {
        return decryptSecretKey;
    }

    public void setDecryptSecretKey(final String decryptSecretKey) {
        this.decryptSecretKey = decryptSecretKey;
    }

    public String getResponseDecryptType() {
        return responseDecryptType;
    }

    public void setResponseDecryptType(final String responseDecryptType) {
        this.responseDecryptType = responseDecryptType;
    }

    public String getEncryptSymmetricalKey() {
        return encryptSymmetricalKey;
    }

    public void setEncryptSymmetricalKey(final String encryptSymmetricalKey) {
        this.encryptSymmetricalKey = encryptSymmetricalKey;
    }

    public String getEncryptPublicKey() {
        return encryptPublicKey;
    }

    public void setEncryptPublicKey(final String encryptPublicKey) {
        this.encryptPublicKey = encryptPublicKey;
    }

    public String getEncryptSecretKey() {
        return encryptSecretKey;
    }

    public void setEncryptSecretKey(final String encryptSecretKey) {
        this.encryptSecretKey = encryptSecretKey;
    }
}
