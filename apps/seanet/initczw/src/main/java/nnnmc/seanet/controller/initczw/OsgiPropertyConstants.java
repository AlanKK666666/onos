/*
 * Copyright 2018-present Open Networking Foundation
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

package nnnmc.seanet.controller.initczw;

public final class OsgiPropertyConstants {

    private OsgiPropertyConstants() {

    }

    static final String ETH_TABLE_ID = "ethTableId";
    static final int ETH_TABLE_ID_DEFAULT = 0;

    static final String IPV6_TABLE_ID = "ipv6TableId";
    static final int IPV6_TABLE_ID_DEFAULT = 6;

    static final String IPV4_TABLE_ID = "ipv4TableId";
    static final int IPV4_TABLE_ID_DEFAULT = 4;

    static final String MULTICAST_TABLE_ID = "multicastTableId";
    static final int MULTICAST_TABLE_ID_DEFAULT = 20;

    static final String CACHE_TABLE_ID = "cacheTableId";
    static final int CACHE_TABLE_ID_DEFAULT = 30;

    static final String MOBILITY_TABLE_ID = "mobilityTableId";
    static final int MOBILITY_TABLE_ID_DEFAULT = 40;

    static final String UDP_TABLE_ID = "udpTableId";
    static final int UDP_TABLE_ID_DEFAULT = 11;

    static final String IPV6_FIB_TABLE_ID = "ipv6FibTableId";
    static final int IPV6_FIB_TABLE_ID_DEFAULT = 60;

    static final String IPV4_FIB_TABLE_ID = "ipv4FibTableId";
    static final int IPV4_FIB_TABLE_ID_DEFAULT = 61;

    static final String TABLE_SIZE = "tableSize";
    static final int TABLE_SIZE_DEFAULT = 1024*64;


}

