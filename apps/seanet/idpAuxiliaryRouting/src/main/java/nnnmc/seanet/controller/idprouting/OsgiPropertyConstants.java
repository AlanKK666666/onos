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

package nnnmc.seanet.controller.idprouting;

/**
 * Name/Value constants for properties.
 */

public final class OsgiPropertyConstants {

	private OsgiPropertyConstants() {

	}
	
    public static final String resolver_ipv6_addr = "resolver_ipv6_addr";
	public static final String RESOLVER_IPV6_ADDR_DEFAULT =  "2400:dd01:1037:2022:1:41::2";
	
	public static final String resolver_udp_dst_port = "resolver_udp_dst_port";
	public static final int RESOLVER_UDP_DST_PORT_DEFAULT = 6666;
	
	
	public static final String local_udp_dst_port = "local_udp_dst_port";
	public static final int LOCAL_UDP_DST_PORT_DEFAULT = 7777;
	
}
