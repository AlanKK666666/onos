/*
 * Copyright 2016-present Open Networking Foundation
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
package org.onosproject.ospf.protocolV3.lsa.subtypes;

import com.google.common.base.MoreObjects;
import org.onlab.packet.Ip4Address;

/**
 * Representation of an OSPF LSA link.
 */
public class OspfLsaLinkV3 {

    
    private int linkType;
    private int metric;
    private int InterfaceId;
    private int NeighborInterfaceId;
    private Ip4Address NeighborRouterId;

    

	public int getLinkType() {
		return linkType;
	}



	public void setLinkType(int linkType) {
		this.linkType = linkType;
	}



	public int getMetric() {
		return metric;
	}



	public void setMetric(int metric) {
		this.metric = metric;
	}



	public int getInterfaceId() {
		return InterfaceId;
	}



	public void setInterfaceId(int interfaceId) {
		InterfaceId = interfaceId;
	}

	public int getNeighborInterfaceId() {
		return NeighborInterfaceId;
	}



	public void setNeighborInterfaceId(int neighborInterfaceId) {
		NeighborInterfaceId = neighborInterfaceId;
	}



	public Ip4Address getNeighborRouterId() {
		return NeighborRouterId;
	}



	public void setNeighborRouterId(Ip4Address neighborRouterId) {
		NeighborRouterId = neighborRouterId;
	}



	@Override
	public String toString() {
    	StringBuffer ts = new StringBuffer();
    	ts.append("OspfLsaLink:linkType=");
    	ts.append(linkType);
    	ts.append(";metric=");
    	ts.append(metric);
    	ts.append(";InterfaceId=");
    	ts.append(InterfaceId);
    	ts.append(";NeighborInterfaceId=");
    	ts.append(NeighborInterfaceId);
    	ts.append(";NeighborRouterId=");
    	ts.append(NeighborRouterId);
        return ts.toString();
	}
}
