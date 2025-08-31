/*
 * Copyright 2014-present Open Networking Laboratory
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
package org.onosproject.pof;

import java.util.ArrayList;

import java.util.Arrays;
import java.util.HashMap;
import java.util.List;
import java.util.Map;
import java.util.Objects;

import com.google.common.collect.Maps;
import org.onlab.util.KryoNamespace;
import org.onosproject.floodlightpof.protocol.OFMatchX;
import org.onosproject.net.flow.criteria.ExtensionSelectorType;
import org.onosproject.net.flow.criteria.ExtensionSelector;
import org.onosproject.net.flow.instructions.ExtensionPropertyException;
import static com.google.common.base.Preconditions.checkArgument;
import static com.google.common.base.Preconditions.checkNotNull;
import org.onosproject.floodlightpof.protocol.OFGlobal;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;


/**
 * .extension(new OFMatchXSelector(xxx),deviceId); .extension(new
 * OFMatchXSelector(xxx),deviceId);
 *
 */
public final class OFMatchXSelector implements ExtensionSelector {
	private List<OFMatchX> matchList=new ArrayList<OFMatchX>();
	private static final KryoNamespace appKryo = new KryoNamespace.Builder()
			.register(HashMap.class)
			.register(OFMatchX.class)
			.register(List.class)
			.register(ArrayList.class)
			.register(byte[].class)
			.build();

	public OFMatchXSelector(List<OFMatchX> matchList) {
		this.matchList = matchList;
	}
	public OFMatchXSelector() {
	}

	public List<OFMatchX> getMatchList() {
		return matchList;
	}


	public void addOFMatchX(String fieldName, short fieldId, int offset, int length, String value,
			String mask) {
		checkArgument(offset >= 0 , "offset cannot less than 0");
		checkArgument(length > 0 && (length<OFGlobal.OFP_MATCH_MAX_LENGTH), "length cannot be bigger than 191 and cannot be less than 1");
		
		if(offset >= 0 && (length > 0) && (length<OFGlobal.OFP_MATCH_MAX_LENGTH)) {
			OFMatchX matchX = new OFMatchX(fieldName, fieldId, offset, length, value, mask);
			matchList.add(matchX);
		}
		
	}


	@Override
	public ExtensionSelectorType type() {
		return ExtensionSelectorType.ExtensionSelectorTypes.OF_MATCH_X_SELECTOR.type();
	}

	@Override
	public <T> void setPropertyValue(String key, T value) throws ExtensionPropertyException {
		// TODO Auto-generated method stub

	}

	@Override
	public <T> T getPropertyValue(String key) throws ExtensionPropertyException {
		// TODO Auto-generated method stub
		return null;
	}

	@Override
	public List<String> getProperties() {
		// TODO Auto-generated method stub
		return null;
	}

	@Override
	public byte[] serialize() {
		Map<String, Object> values = Maps.newHashMap();
		values.put("matchList", matchList);
		return appKryo.serialize(values);
	}

	@Override
	public void deserialize(byte[] data) {
		Map<String, Object> values = appKryo.deserialize(data);
		matchList = (List) values.get("matchList");
	}

	@Override
	public String toString() {
		StringBuilder builder = new StringBuilder();
		builder.append("OFMatchXSelector [matchList=");
		builder.append(matchList);
		builder.append("]");
		return builder.toString();
	}

	@Override
	public boolean equals(Object o) {
		if (this == o) return true;
		if (o == null || getClass() != o.getClass()) return false;
		OFMatchXSelector that = (OFMatchXSelector) o;
     
		if((matchList == null) || (that.matchList == null)){
			return false;
		}
		if(matchList.size() != that.matchList.size()){
			return false;
		}

		boolean match = true;
		for (int i=0; i<matchList.size(); i++){
			if(!that.matchList.contains(matchList.get(i))){
				match = false;
			}
		}

		return match;
	}

	@Override
	public int hashCode() {
		return Objects.hash(matchList);
	}
}
