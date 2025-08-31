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

package org.onosproject.provider.pof.flow.impl;

/**
 * Name/Value constants for properties.
 */

public final class OsgiPropertyConstants {

    private OsgiPropertyConstants() {
    }

    public static final String flowPollFrequency = "flowPollFrequency";
   
    public static final String adaptiveFlowSampling = "adaptiveFlowSampling";

    public static final String enableFlowPoll = "enableFlowPoll";
    
    public static final int DEFAULT_POLL_FREQUENCY = 60;
    
    public static final boolean DEFAULT_ADAPTIVE_FLOW_SAMPLING = false;

    public static final boolean DEFAULT_ENABLE_FLOW_POLL = false;
   
}
