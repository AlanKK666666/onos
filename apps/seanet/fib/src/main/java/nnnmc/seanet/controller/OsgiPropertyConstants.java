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

package nnnmc.seanet.controller;

/**
 * Name/Value constants for properties.
 */

public final class OsgiPropertyConstants {

    private OsgiPropertyConstants() {
    }

    public static final String ipv6TableBaseId = "ipv6TableBaseId";
   
    public static final String ipv4TableBaseId = "ipv4TableBaseId";
    
    public static final int IPV6_DEFAULT_TABLE_BASE_ID = 60;
    
    public static final int IPV4_DEFAULT_TABLE_BASE_ID = 61;



    public static final String ENABLE_PING = "enablePing";   
    public static final boolean DEFAULT_ENABLE_PING = true;
    
    public static final String ENABLE_ARPPROXY = "enableArpproxy";   
    public static final boolean DEFAULT_ENABLE_ARPPROXY = false;

}
