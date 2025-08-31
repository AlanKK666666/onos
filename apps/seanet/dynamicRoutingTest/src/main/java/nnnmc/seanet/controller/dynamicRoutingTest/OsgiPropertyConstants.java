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

package nnnmc.seanet.controller.dynamicRoutingTest;

/**
 * Name/Value constants for properties.
 */

public final class OsgiPropertyConstants {

    private OsgiPropertyConstants() {
    	
    }

    //VM的数量要小于254
    public static final String dynamicRoutingVMNumber = "dynamicRoutingVMNumber";
    public static final int DYNAMIC_ROUTING_VM_NUMBER_DEFAULT_VALUE = 10;
    
    public static final String dynamicRoutingVMPortNumber = "dynamicRoutingVMPortNumber";
    public static final int DYNAMIC_ROUTING_VM_PORT_NUM_DEFAULT_VALUE = 2;
    
    public static final String dynamicRoutingType = "dynamicRoutingType";
    //ospfv2,ospfv3,isis,isisv6
    public static final String DYNAMIC_ROUTING_TYPE_DEFAULT_VALUE = "ospfv3";
    
    //支持linear
    public static final String topologyType = "topologyType";
    public static final String TOPOLOGY_TYPE_DEFAULT_VALUE = "linear";
    
}
