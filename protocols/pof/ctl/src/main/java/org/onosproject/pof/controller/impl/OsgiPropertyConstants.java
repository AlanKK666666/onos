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

package org.onosproject.pof.controller.impl;

/**
 * Name/Value constants for properties.
 */

public final class OsgiPropertyConstants {

    private OsgiPropertyConstants() {
    }

    public static final String POF_PORTS = "pofPorts";
    public static final String WORKER_THREADS = "workerThreads";
    public static final String DEFAULT_POF_PORTS = "6643";
    public static final int DEFAULT_WORKER_THREADS = 4;
    
    public static final String ENABLE_PROXY = "enableProxy";    
    public static final String PROXY_WORKER_THREADS = "proxyWorkerThreads";
    public static final String PROXY_IO_THREADS = "proxyIoThreads";
    public static final String PROXY_QUEUE_START = "proxyQueueStart";
    public static final String PROXY_MAX_SEGMENT_SIZE = "proxyMaxSegmentSize";
    
    
    
    public static final boolean DEFAULT_ENABLE_PROXY = true;
    public static final int DEFAULT_PROXY_WORKER_THREADS = 8;
    public static final int DEFAULT_PROXY_IO_THREADS = 2;
    public static final String DEFAULT_PROXY_QUEUE_START = "tcp://127.0.0.1:5001,tcp://127.0.0.1:5101";
    public static final int DEFAULT_PROXY_MAX_SEGMENT_SIZE = 4096;    
}
