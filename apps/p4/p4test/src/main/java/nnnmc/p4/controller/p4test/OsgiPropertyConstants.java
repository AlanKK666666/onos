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

package org.onosproject.p4.p4test;

/**
 * Name/Value constants for properties.
 */

public final class OsgiPropertyConstants {

    private OsgiPropertyConstants() {
    }

    public static final String recordFlowRulesEnabled = "recordFlowRulesEnabled";
    public static final boolean RECORD_FLOWRULES_ENABLED_DEFAULT_VALUE = false;
    
    public static final String numberOfFlowRules = "numberOfFlowRules";
    public static final int NUMBER_OF_FLOWRULES_DEFAULT_VALUE = 0;

    public static final String recordPkoutEnabled = "recordPkoutEnabled";
    public static final boolean RECORD_PKOUT_ENABLED_DEFAULT_VALUE = false;
    
    public static final String numberOfPkout = "numberOfPkout";
    public static final int NUMBER_OF_PKOUT_DEFAULT_VALUE = 0;

    public static final String testMulticastEnabled = "testMulticastEnabled";
    public static final boolean TEST_MULTICAST_ENABLED_DEFAULT_VALUE = false;
}
