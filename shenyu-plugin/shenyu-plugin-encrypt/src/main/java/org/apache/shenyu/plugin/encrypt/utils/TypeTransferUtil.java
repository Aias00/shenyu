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

import com.alibaba.fastjson.JSON;
import com.alibaba.fastjson.JSONArray;
import com.alibaba.fastjson.JSONObject;
import org.apache.commons.lang3.StringUtils;
import org.apache.shenyu.plugin.encrypt.constant.ParameterTypeValueConstant;
import org.apache.shenyu.plugin.encrypt.enums.AbilityReturnResultEnum;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;

import java.util.Collection;
import java.util.List;
import java.util.Map;
import java.util.Objects;
import java.util.ArrayList;

/**
 * 类型转换工具类.
 *
 * @since 2023/1/13 11:09
 */
public class TypeTransferUtil {

    private static final Logger log = LoggerFactory.getLogger(TypeTransferUtil.class);

    /**
     * 校验具体类型,如果不一致则转化，转化不成功则抛异常（入参）.
     *
     * @param type      目标类型
     * @param value     源值
     * @param paramName 参数名称
     * @return object
     */
    public static Object checkParamTypeAndTransfer(final String type, final Object value, final String paramName) {
        if (value == null) {
            return null;
        }
        Object resultValue = null;
        switch (type.toLowerCase()) {
            case ParameterTypeValueConstant.STRING:
            case ParameterTypeValueConstant.TEXT:
                resultValue = checkParamTypeAndTransferToString(value);
                break;
            case ParameterTypeValueConstant.INTEGER:
            case ParameterTypeValueConstant.INT:
                resultValue = checkParamTypeAndTransferToInteger(type, paramName, value);
                break;
            case ParameterTypeValueConstant.NUMBER:
            case ParameterTypeValueConstant.LONG:
                resultValue = checkParamTypeAndTransferToLong(type, paramName, value);
                break;
            case ParameterTypeValueConstant.OBJECT:
                resultValue = checkParamTypeAndTransferToJsonObject(type, paramName, value);
                break;
            case ParameterTypeValueConstant.BOOLEAN:
                resultValue = checkParamTypeAndTransferToBoolean(type, paramName, value);
                break;
            case ParameterTypeValueConstant.ARRAY:
                resultValue = checkParamTypeAndTransferToArray(type, paramName, value);
                break;
            default:
                log.error("类型异常：{}", type);
                return null;
        }
        return resultValue;
    }


    /**
     * 校验具体类型,如果不一致则转化，转化不成功则抛异常（入参）.
     *
     * @param type      目标类型
     * @param value     源值
     * @param paramName 参数名称
     * @param itemType  如果type类型为array，该字段表示array的类型
     * @return object
     */
    public static Object checkParamTypeAndTransfer(final String type, final Object value, final String paramName,
                                                   final String itemType) {
        if (value == null) {
            return null;
        }
        Object resultValue = null;
        switch (type.toLowerCase()) {
            case ParameterTypeValueConstant.STRING:
            case ParameterTypeValueConstant.TEXT:
                resultValue = checkParamTypeAndTransferToString(value);
                break;
            case ParameterTypeValueConstant.INTEGER:
            case ParameterTypeValueConstant.INT:
                resultValue = checkParamTypeAndTransferToInteger(type, paramName, value);
                break;
            case ParameterTypeValueConstant.NUMBER:
            case ParameterTypeValueConstant.LONG:
                resultValue = checkParamTypeAndTransferToLong(type, paramName, value);
                break;
            case ParameterTypeValueConstant.OBJECT:
                resultValue = checkParamTypeAndTransferToJsonObject(type, paramName, value);
                break;
            case ParameterTypeValueConstant.BOOLEAN:
                resultValue = checkParamTypeAndTransferToBoolean(type, paramName, value);
                break;
            case ParameterTypeValueConstant.ARRAY:
                resultValue = checkParamTypeAndTransferToArray(type, paramName, value, itemType);
                break;
            default:
                log.error("类型异常：{}", type);
                return null;
        }
        return resultValue;
    }

    /**
     * 将value转为String.
     *
     * @param value 值
     * @return String
     */
    public static String checkParamTypeAndTransferToString(final Object value) {
        // 如果需要的类型为String,入参类型为String
        if (value instanceof String) {
            return StringUtils.isBlank((String) value) ? null : (String) value;
        }
        // 如果需要的类型为String，入参为一个实体（json反序列化后是json类型），或者是map, 转为jsonStr
        if (value instanceof Map) {
            return JSON.toJSONString(value);
        }
        // 如果需要的类型为String，入参为一个集合，转为jsonStr
        if (value instanceof Collection) {
            return JSON.toJSONString(value);
        }
        // 基本类型，转为string
        String resultValue = String.valueOf(value);
        return StringUtils.isBlank(resultValue) ? null : resultValue;
    }

    /**
     * 将value转为Integer.
     *
     * @param type      类型
     * @param paramName 参数名称
     * @param value     参数值
     * @return Integer
     */
    public static Integer checkParamTypeAndTransferToInteger(final String type, final String paramName,
                                                             final Object value) {
        // 如果需要的类型为integer，入参为一个integer
        if (value instanceof Integer) {
            return (Integer) value;
        }
        // 如果需要的类型为integer，入参不是integer，那么则强转为integer
        // String类型的转为int
        String intStr = null;
        if (value instanceof String) {
            try {
                intStr = (String) value;
                return StringUtils.isBlank(intStr) ? null : Integer.valueOf(intStr);
            } catch (Exception e) {
                log.error("{}:{}转化为{}异常", paramName, intStr, type, e);
                throwExposExceptionAfterFormat(paramName, type);
            }
        }
        // 其他类型的先转成string
        try {
            intStr = String.valueOf(value);
            return StringUtils.isBlank(intStr) ? null : Integer.valueOf(intStr);
        } catch (Exception e) {
            log.error("{}:{}转化为{}异常", paramName, intStr, type, e);
            throwExposExceptionAfterFormat(paramName, type);
        }
        return null;
    }

    /**
     * 将value转为Long.
     *
     * @param type      类型
     * @param paramName 参数名称
     * @param value     参数值
     * @return long
     */
    public static Long checkParamTypeAndTransferToLong(final String type, final String paramName, final Object value) {
        // 如果需要的类型为long，入参为一个long
        if (value instanceof Long) {
            return (Long) value;
        }
        // String类型的转为long
        String longStr = null;
        if (value instanceof String) {
            try {
                longStr = (String) value;
                return StringUtils.isBlank(longStr) ? null : Long.valueOf(longStr);
            } catch (Exception e) {
                log.error("{}:{}转化为{}异常", paramName, longStr, type, e);
                throwExposExceptionAfterFormat(paramName, type);
            }
        }
        try {
            // 如果需要的类型为long，入参不是long，那么则强转为long
            longStr = String.valueOf(value);
            return StringUtils.isBlank(longStr) ? null : Long.valueOf(longStr);
        } catch (Exception e) {
            log.error("{}:{}转化为{}异常", paramName, longStr, type, e);
            throwExposExceptionAfterFormat(paramName, type);
        }
        return null;
    }

    /**
     * 将value转为jsonObject.
     *
     * @param type      类型
     * @param paramName 参数名称
     * @param value     参数值
     * @return JSONObject
     */
    public static JSONObject checkParamTypeAndTransferToJsonObject(final String type, final String paramName,
                                                                   final Object value) {
        // 如果需要的类型为object，入参为一个object
        if (value instanceof Map) {
            return (JSONObject) value;
        }

        String jsonStr = null;
        if (value instanceof String) {
            jsonStr = (String) value;
        } else {
            jsonStr = JSON.toJSONString(value);
        }

        try {
            return StringUtils.isBlank(jsonStr) ? null : JSON.parseObject(jsonStr);
        } catch (Exception e) {
            log.error("{}:{}转化为{}异常", paramName, jsonStr, type, e);
            throwExposExceptionAfterFormat(paramName, type);
        }
        return null;
    }

    /**
     * 将value转为boolean.
     *
     * @param type      类型
     * @param paramName 参数名称
     * @param value     参数值
     * @return Boolean
     */
    public static Boolean checkParamTypeAndTransferToBoolean(final String type, final String paramName,
                                                             final Object value) {
        // 如果需要的类型为boolean，入参为一个boolean
        if (value instanceof Boolean) {
            return (Boolean) value;
        }
        // 如果需要的类型为boolean，入参为一个字符串的"true"和"false"
        if (value instanceof String) {
            if ("true".equals(value)) {
                return true;
            }

            if ("false".equals(value)) {
                return false;
            }
            return null;
        }
        if (value instanceof Integer) {
            if (1 == (Integer) value) {
                return true;
            }
            if (0 == (Integer) value) {
                return true;
            }
            return null;
        }
        throwExposExceptionAfterFormat(paramName, type);
        return null;
    }

    /**
     * 将value转为array.
     *
     * @param type      类型
     * @param paramName 参数名称
     * @param value     参数值
     * @param itemType  array字段类型
     * @return Object
     */
    public static Object checkParamTypeAndTransferToArray(final String type, final String paramName,
                                                          final Object value, final String itemType) {
        if (StringUtils.isBlank(itemType)) {
            // 字段类型为空，不需要校验array内部类型
            return checkParamTypeAndTransferToArray(type, paramName, value);
        }

        Collection collection = null;

        if (value instanceof Collection) {
            collection = (Collection) value;
        }

        String jsonStr = null;
        if (value instanceof String) {
            if (StringUtils.isBlank((String) value)) {
                return null;
            }
            jsonStr = (String) value;
        } else {
            jsonStr = JSON.toJSONString(value);
        }

        try {
            collection = JSON.parseArray(jsonStr);
        } catch (Exception e) {
            log.error("{}:{}转化为{}异常", paramName, jsonStr, type, e);
            throwExposExceptionAfterFormat(paramName, type);
        }

        if (collection == null) {
            return null;
        }

        List<Object> valueList = new ArrayList<>();
        // 遍历，取出value中的每一项，进行转换
        collection.forEach(e -> {
            Object item = checkParamTypeAndTransfer(itemType, e, paramName);
            valueList.add(item);
        });

        return valueList;
    }

    /**
     * 将value转为array.
     *
     * @param type      类型
     * @param paramName 参数名称
     * @param value     参数值
     * @return Object
     */
    public static Object checkParamTypeAndTransferToArray(final String type, final String paramName,
                                                          final Object value) {
        if (value instanceof Collection) {
            return value;
        }
        String jsonStr = null;
        if (value instanceof String) {
            if (StringUtils.isBlank((String) value)) {
                return null;
            }
            jsonStr = (String) value;
        } else {
            jsonStr = JSON.toJSONString(value);
        }

        try {
            return JSON.parseArray(jsonStr);
        } catch (Exception e) {
            log.error("{}:{}转化为{}异常", paramName, jsonStr, type, e);
            throwExposExceptionAfterFormat(paramName, type);
        }
        return null;
    }

    /**
     * 判断array类型是否为空.
     *
     * @param value 参数值
     * @return Boolean
     */
    public static Boolean arrayIsEmpty(final Object value) {
        if (value == null) {
            return true;
        }
        if (value instanceof JSONArray) {
            return ((JSONArray) value).isEmpty();
        }
        if (value instanceof Collection) {
            return ((Collection) value).isEmpty();
        }

        return true;
    }

    /**
     * 通过类型校验value是否为null或者空对象、空列表或者空集合.
     *
     * @param value 值
     * @return Boolean
     */
    public static Boolean valueIsEmpty(final Object value) {
        if (value instanceof JSONArray) {
            return ((JSONArray) value).isEmpty();
        }
        if (value instanceof Collection) {
            return ((Collection) value).isEmpty();
        }
        if (value instanceof JSONObject) {
            return ((JSONObject) value).isEmpty();
        }
        if (value instanceof Map) {
            return ((Map) value).isEmpty();
        }
        return Objects.isNull(value);
    }

    /**
     * 抛异常，异常信息格式化.
     *
     * @param params 参数
     */
    private static void throwExposExceptionAfterFormat(final String... params) {
        throw new RuntimeException(String.format(AbilityReturnResultEnum.PARAM_TYPE_ERROR_FORMATTER.getMsg(),
                (Object) params));
    }
}
