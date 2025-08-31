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
package org.onosproject.ospf.controller;

/**
 * Represents OSPF LSA types.
 */
public enum OspfV3LsaType {
    ROUTER(0x2001),
    NETWORK(0x2002),
    INTER_AREA_PREFIX(0x2003),
    INTER_AREA_ROUTER(0x2004),
    AS_EXTERNAL(0x4005),
    LINK_LSA(0x0008),
    INTRA_AREA_PREFIX(0X2009),
	UNDEFINED(0X0020);
    private int value;

    /**
     * Creates an instance of OSPF LSA type.
     *
     * @param value represents LSA type
     */
    OspfV3LsaType(int value) {
        this.value = value;
    }

    /**
     * Gets the value representing LSA type.
     *
     * @return value represents LSA type
     */
    public int value() {
        return value;
    }
}