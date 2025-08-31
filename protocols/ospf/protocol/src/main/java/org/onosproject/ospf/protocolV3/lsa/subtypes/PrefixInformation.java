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
import com.google.common.base.Objects;

import org.onlab.packet.Ip6Address;

/**
 * Representation of an OSPF LSA link.
 */
public class PrefixInformation {

    
    private int prefixLength;
    private int prefixOptions;
    private int metric;
    private Ip6Address addressPrefix;

    

    
	public int getPrefixLength() {
		return prefixLength;
	}




	public void setPrefixLength(int prefixLength) {
		this.prefixLength = prefixLength;
	}




	public int getPrefixOptions() {
		return prefixOptions;
	}




	public void setPrefixOptions(int prefixOptions) {
		this.prefixOptions = prefixOptions;
	}




	public int getMetric() {
		return metric;
	}




	public void setMetric(int metric) {
		this.metric = metric;
	}




	public Ip6Address getAddressPrefix() {
		return addressPrefix;
	}




	public void setAddressPrefix(Ip6Address addressPrefix) {
		this.addressPrefix = addressPrefix;
	}


	
    public boolean equals(Object o) {
        if (this == o) {
            return true;
        }
        if (o == null || getClass() != o.getClass()) {
            return false;
        }
        PrefixInformation that = (PrefixInformation) o;
        return Objects.equal(prefixLength, that.prefixLength) &&
               Objects.equal(prefixOptions, that.prefixOptions)&&
               Objects.equal(metric, that.metric)&& 
               Objects.equal(addressPrefix, that.addressPrefix);
    }

    
    public int hashCode() {
        return Objects.hashCode(prefixLength, prefixOptions,metric,addressPrefix);
    }

	
	public String toString() {
    	StringBuffer ts = new StringBuffer();
    	ts.append("PrefixInformation:prefixLength=");
    	ts.append(prefixLength);
    	ts.append(";prefixOptions=");
    	ts.append(prefixOptions);
    	ts.append(";metric=");
    	ts.append(metric);
    	ts.append(";addressPrefix=");
    	ts.append(addressPrefix);
        return ts.toString();
	}
}
