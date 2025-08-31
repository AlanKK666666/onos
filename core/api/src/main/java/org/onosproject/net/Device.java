/*
 * Copyright 2014-present Open Networking Foundation
 *
 * Licensed under the Apache License, Version 2.0 (the "License");
 * you may not use this file except in compliance with the License.
 * You may obtain a copy of the License at
 *
 *     http://www.apache.org/licenses/LICENSE-2.0
 *
 * Unless required by applicable law or agreed to in writing, software
 * distributed under the License is distributed on an "AS IS" BASIS,
 * WITHOUT WARRANTIES OR CONDITIONS OF ANY KIND, either express or implied.
 * See the License for the specific language governing permissions and
 * limitations under the License.
 */
package org.onosproject.net;

import org.onlab.packet.ChassisId;

/**
 * Representation of a network infrastructure device.
 */
public interface Device extends Element {

    /**
     * Coarse classification of the type of the infrastructure device.
     */
    enum Type {
        SWITCH, ROUTER, ROADM, OTN, ROADM_OTN, FIREWALL, BALANCER, IPS, IDS, CONTROLLER,
        VIRTUAL, FIBER_SWITCH, MICROWAVE, OLT, ONU, OPTICAL_AMPLIFIER, OLS, TERMINAL_DEVICE,
        OTHER, SERVER
    }

    /**
     * 运营商类型
     */
    enum ISPType {
        CHINA_DEFAULT(0),    //默认运营商
        CHINA_TELECOM(1),    //中国电信
        CHINA_MOBILE(2),    //中国移动
        CHINA_UNICOM(3),    //中国联通
         UNDEFINED_4(4),
         UNDEFINED_5(5),
         UNDEFINED_6(6),
         UNDEFINED_7(7),
         UNDEFINED_8(8),
         UNDEFINED_9(9),
         UNDEFINED_10(10),
         UNDEFINED_11(11),
         UNDEFINED_12(12),
         UNDEFINED_13(13),
         UNDEFINED_14(14),
         UNDEFINED_15(15),
         UNDEFINED_16(16),
         UNDEFINED_17(17),
         UNDEFINED_18(18),
         UNDEFINED_19(19),
         UNDEFINED_20(20),
         UNDEFINED_21(21),
         UNDEFINED_22(22),
         UNDEFINED_23(23),
         UNDEFINED_24(24),
         UNDEFINED_25(25),
         UNDEFINED_26(26),
         UNDEFINED_27(27),
         UNDEFINED_28(28),
         UNDEFINED_29(29),
         UNDEFINED_30(30),
         UNDEFINED_31(31),
         UNDEFINED_32(32);

        /**
         * 运营商类型
         */
        private int type;

        /**
         * 构造
         * @param type 类型
         */
        private ISPType(int type) {
            this.type = type;
        }

        public Integer typeCode(){
            return type;
        }

        /**
         * 根据数字类型转换成枚举类型
         *
         * @param type  类型
         * @return  枚举类型，如果传入的类型不存在，则返回默认类型CHINA_DEFAULT
         */
        public static ISPType typeOf (int type) {
            for (ISPType t : values()) {
                if (t.type == type) {
                    return t;
                }
            }
            return CHINA_DEFAULT;
        }

        /**
         * 是否包含此type
         *
         * @param type type
         * @return true/false
         */
        public static boolean contains(int type) {
            for (ISPType t : values()) {
                if (t.type == type) {
                    return true;
                }
            }
            return false;
        }

    }

    /**
     * 节点类型
     */
    enum NodeType {
        /**
         * 大节点
         */
        BIG_NODE(0),
        /**
         * 小节点
         */
        LITTLE_NODE(1);

        /**
         * 节点类型数字定义
         */
        private int type;

        private NodeType(int nodeType) {
            this.type = nodeType;
        }

        public Integer typeCode(){
            return type;
        }

        /**
         * 根据节点数据类型获取对应的枚举
         *
         * @param type  节点数字类型
         * @return  返回对应的枚举类型，如果不存在，返回默认BIG_NODE
         */
        public static NodeType typeOf(int type) {
            for (NodeType t : values())  {
                if (t.type == type) {
                    return t;
                }
            }
            return defaultNodeType();
        }

        /**
         * 是否包含此type
         *
         * @param type type
         * @return true/false
         */
        public static boolean contains(int type) {
            for (NodeType t : values()) {
                if (t.type == type) {
                    return true;
                }
            }
            return false;
        }

        /**
         * 默认类型
         */
        public static NodeType defaultNodeType(){
            return BIG_NODE;
        }
    }

    /**
     * 设备状态
     */
    enum DeviceStatus{
        OFFLINE(0),   //下线
        ONLINE(1);   //上线

        /**
         * 状态数值类型
         */
        private int devStatus;

        /**
         * 构造
         * @param status    数值类型
         */
        private DeviceStatus(int status) {
            this.devStatus = status;
        }

        /**
         * 根据数字类型状态获取对应枚举状态
         *
         * @param status    状态值
         * @return  对应枚举，如果不存在，返回默认枚举OFFLINE
         */
        public static DeviceStatus statusOf(int status) {
            for(DeviceStatus ds : values()) {
                if (ds.devStatus == status) {
                    return ds;
                }
            }
            return OFFLINE;
        }
    }

    /**
     * Returns the device identifier.
     *
     * @return device id
     */
    @Override
    DeviceId id();

    /**
     * Returns the type of the infrastructure device.
     *
     * @return type of the device
     */
    Type type();

    /**
     * Returns the device manufacturer name.
     *
     * @return manufacturer name
     */
    String manufacturer();

    /**
     * Returns the device hardware version.
     *
     * @return hardware version
     */
    String hwVersion();

    /**
     * Returns the device software version.
     *
     * @return software version
     */
    String swVersion();

    /**
     * Returns the device serial number.
     *
     * @return serial number
     */
    String serialNumber();

    /**
     * Returns the device chassis id.
     *
     * @return chassis id
     */
    ChassisId chassisId();

    /**
     * 设备状态
     * @return  状态
     */
    DeviceStatus status();

    /**
     * 节点类型
     * @return  节点类型
     */
    NodeType nodeType();

    /**
     * 节点省份
     *
     * @return  省份枚举
     */
    Province province();

    /**
     * 上行带宽（单位kbps）
     * @return 上行带宽
     */
    int upBandwidth();

    /**
     * 下行带宽（单位kbps）
     * @return 下行带宽
     */
    int downBandwidth();

    /**
     * 经度
     * @return
     */
    long longitude();

    /**
     * 纬度
     * @return
     */
    long latitude();

    /**
     * 描述信息
     * @return
     */
    String desc();

    /**
     * 获取设备是否流表初始化就绪的状态
     * @return  true-就绪；false-未就绪
     */
    boolean isTableReady();
}
