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
package org.onosproject.net.device;

import org.onosproject.net.Description;
import org.onosproject.net.Device;
import org.onlab.packet.ChassisId;
import org.onosproject.net.Province;

import java.net.URI;

/**
 * Carrier of immutable information about a device.
 */
public interface DeviceDescription extends Description {

    /**
     * Protocol/provider specific URI that can be used to encode the identity
     * information required to communicate with the device externally, e.g.
     * datapath ID.
     *
     * @return provider specific URI for the device
     */
    URI deviceUri();

    /**
     * Returns the type of the infrastructure device.
     *
     * @return type of the device
     */
    Device.Type type();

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
     * Returns a device chassis id.
     *
     * @return chassis id
     */
    ChassisId chassisId();

    /**
     * Return whether device should be made available by default.
     *
     * @return default availability
     */
    boolean isDefaultAvailable();

    /**
     * 设备状态
     * @return  状态
     */
    Device.DeviceStatus status();

    /**
     * 节点类型
     * @return  节点类型
     */
    Device.NodeType nodeType();

    /**
     * 省份信息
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
     * @return  经度
     */
    long longitude();

    /**
     * 纬度
     * @return  纬度
     */
    long latitude();

    /**
     * 描述信息
     * @return  描述信息
     */
    String desc();

    /**
     * 初始化流表是否就绪
     * @return  true-就绪；false-未就绪
     */
    boolean isTableReady();

}
