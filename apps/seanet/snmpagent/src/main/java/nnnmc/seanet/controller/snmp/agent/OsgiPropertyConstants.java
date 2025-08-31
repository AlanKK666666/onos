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

package nnnmc.seanet.controller.snmp.agent;

public final class OsgiPropertyConstants {
	
    private OsgiPropertyConstants() {
    	
    }
    
    static final String DEFAULT_NETWORK_MANAGER_SERVER = "networkManagerServer";
    static final String DEFAULT_NETWORK_MANAGER_SERVER_DEFAULT =  "127.0.0.1/162";

    public static final String LITTLE_NODE_FIX_ENTRY_NUM = "littleNodeFixEntryNum";
    public static final int LITTLE_NODE_FIX_ENTRY_NUM_DEFAULT = 20;

    public static final String FLOW_COUNT_INTERVAL = "flowCountInterval";
    public static final int FLOW_COUNT_INTERVAL_DEFAULT = 10;

    // collection info key
    public static final String MASTER_DEVICE_COUNT_KEY = "seanet.ctrl[MasterSWCnt]";
    public static final String MASTER_DEVICE_TABLE_COUNT_KEY = "seanet.ctrl[FlowTableTotal]";
    public static final String MASTER_DEVICE_FLOW_RULE_COUNT_KEY = "seanet.ctrl[FlowEntryTotal]";
    public static final String PACKET_IN_RATE_KEY = "seanet.ctrl[PktinPPS]";
    public static final String PACKET_OUT_RATE_KEY = "seanet.ctrl[PktoutPPS]";
    public static final String FLOW_MOD_RATE_KEY = "seanet.ctrl[FlowmodPPS]";
    
}
