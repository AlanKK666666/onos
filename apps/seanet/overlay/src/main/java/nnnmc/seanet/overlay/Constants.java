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

package nnnmc.seanet.overlay;

/**
 * Name/Value constants for properties.
 */
public final class Constants {

    private Constants() {
    }

    public static int intTableId = 51;
    public static int oFibTableId = 45;
    public static int oFib2TableId = 46;
    public static int oFib3TableId = 47;
    public static int srcTableId = 48;
    public static int SEA_NAT_TableId = 52;
    public static int ipv6HostTableId = 53;
    public static int priority = 3000;
    public static int MAX_TOPOLOGY_NUM = 64;

    public static int DEFAULT_LINK_COST = 1000;
    public static int DEFAULT_PREFERENCE = 1000;
    public static int INDEX_OFFSET_IN_PACKETMETADATA = 64*8;
    public static int EXT_ADDR_OFFSET_IN_PACKETMETADATA = 44*8;
    public static int LOCAL_OFFSET_IN_PACKETMETADATA = 0;
    public static int GATEWAY_FLAG_OFFSET_IN_PACKETMETADATA = 3;
    public static int SRCINDEX_OFFSET_IN_PACKETMETADATA = 16*8+4;
    public static int SRCINDEX_LEN_IN_PACKETMETADATA = 4;
    public static final int INT_FLAG_IN_PACKETMETADATA = 2;

    public static int INDEX_LEN = 4*8;
    public static int OFIB2_FLOWMETADATA_LEN = 5*8;
    public static int SRCINDEX_LEN_FLOWMETADATA = 8;
    public static int SRCINDEX_OFFSET_FLOWMETADATA = OFIB2_FLOWMETADATA_LEN-SRCINDEX_LEN_IN_PACKETMETADATA;

    public static int SRCv6_DEFAULT_INDEX = 0;

    public static int FLOWRULE_TIMEOUT = 30*1000;//ms
    public static int FLOWRULE_SEND_CYCLE = 2*1000;//ms

    /**
     * cfg
     */

    public static final String CFG_FILE = "/opt/ctl_config/public/config.json";
    public static final String BUSINESS_KEY = "business";
    public static final String OVERLAY_KEY = "overlay";

    public static final String NODE_CFG_KEY = "overlayNodes";
    public static final String LINK_CFG_KEY = "overlayLinks";
    public static final String ROUTE_CFG_KEY = "overlayRoutes";

    /**
     *  other
     */

    public static final String CLI_FAILED_PREFIX = "[Failed]";
    public static final String CLI_SUCCESS_PREFIX = "[Success]";
    public static final String CLI_TIMEOUT = "";

}
