/*
 * Copyright 2014-present Open Networking Foundation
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

package nnnmc.seanet.controller.idprouting.impl;

public class Global {

    // type
    public static final byte RESOLVE_REQ = 13;
    public static final byte RESOLVE_RES = 14;

    public static final int RESPONSE_SUCCESS = 1; // 查询成功
    public static final int RESPONSE_ERROR = 0;

    public static final int EID_LEN = 20;
    public static final int CID_LEN = 32;
    public static final int NA_LEN = 16;

    public static final int PROTOCOL_SEADP = 0x92;

    public static final int PKT_MAX = 65536;
}
