/**
 * Copyright (c) 2012, 2013, Huawei Technologies Co., Ltd.
 * All rights reserved.
 *
 * Redistribution and use in source and binary forms, with or without
 * modification, are permitted provided that the following conditions are met:
 *
 * 1. Redistributions of source code must retain the above copyright notice, this
 *    list of conditions and the following disclaimer.
 * 2. Redistributions in binary form must reproduce the above copyright notice,
 *    this list of conditions and the following disclaimer in the documentation
 *    and/or other materials provided with the distribution.
 *
 * THIS SOFTWARE IS PROVIDED BY THE COPYRIGHT HOLDERS AND CONTRIBUTORS "AS IS" AND
 * ANY EXPRESS OR IMPLIED WARRANTIES, INCLUDING, BUT NOT LIMITED TO, THE IMPLIED
 * WARRANTIES OF MERCHANTABILITY AND FITNESS FOR A PARTICULAR PURPOSE ARE
 * DISCLAIMED. IN NO EVENT SHALL THE COPYRIGHT OWNER OR CONTRIBUTORS BE LIABLE FOR
 * ANY DIRECT, INDIRECT, INCIDENTAL, SPECIAL, EXEMPLARY, OR CONSEQUENTIAL DAMAGES
 * (INCLUDING, BUT NOT LIMITED TO, PROCUREMENT OF SUBSTITUTE GOODS OR SERVICES;
 * LOSS OF USE, DATA, OR PROFITS; OR BUSINESS INTERRUPTION) HOWEVER CAUSED AND
 * ON ANY THEORY OF LIABILITY, WHETHER IN CONTRACT, STRICT LIABILITY, OR TORT
 * (INCLUDING NEGLIGENCE OR OTHERWISE) ARISING IN ANY WAY OUT OF THE USE OF THIS
 * SOFTWARE, EVEN IF ADVISED OF THE POSSIBILITY OF SUCH DAMAGE.
 */

package org.onosproject.floodlightpof.protocol;

/**
 * Define global constant values.
 *
 */
public final class OFGlobal {
    /**
     * Define the length of device name. {@value}.
     */
    public static final int OFP_NAME_MAX_LENGTH = 64;

    /**
     * Define the max length of error string. {@value}.
     */
    public static final int OFP_ERROR_STRING_MAX_LENGTH = 256;

    /**
     * Define the default metadata length in unit of byte. {@value}.
     */
    public static final int FLOW_METADATA_LENGTH = 64;
    /**
     * Define the max metadata length in unit of byte. {@value}.
     */
    public static final int MAX_FLOW_METADATA_LENGTH = 64;
    /**
     * Define the value from value. {@value}.
     */
    public static final byte FROM_VALUE = 0;
    /**
     * Define the value from field. {@value}.
     */
    public static final byte FROM_FIELD = 1;
    /**
     * Define the value from random. {@value}.
     */
    public static final byte FROM_RANDOM_VALUE = 2;
    /**
     * Define the value from random. {@value}.
     */
    public static final byte FROM_RANDOM_FILED = 3;
    /**
     * Define the value from timestamp. {@value}.
     */
    public static final byte FROM_TIMESTAMP = 4;
    /**
     * Define the JMP direction. {@value}.
     */
    public static final byte JMP_FORWARD = 0;
    /**
     * Define the JMP direction. {@value}.
     */
    public static final byte JMP_BACKWARD = 1;
    
    /**
     * Define the max bucket number in one group. {@value}. add by tsf.
     */
    public static final int OFP_MAX_BUCKET_NUMBER_PER_GROUP = 6;

    /**
     * Define the max action number in on group bucket. {@value}. add by tsf.
     */
    public static final int OFP_MAX_ACTION_NUMBER_PER_BUCKET = 6;

    /**
     * Define the max action length in unit of byte. {@value}.
     */
    public static final int OFP_MAX_ACTION_LENGTH = 44;

    /**
     * Define the max action number in one instruction. {@value}.
     */
    public static final int OFP_MAX_ACTION_NUMBER_PER_INSTRUCTION = 6;
    
    /**
     * Define the length of MATCH LEN. {@value}.
     */
    public static final int OFP_MATCH_MAX_LENGTH = 193;
    
    /**
     * Define the default slotId. {@value}.
     */
    public static final short DEFAULT_SLOTID = -1;
    
    
    /**
     * Define the default pof_version. {@value}.
     */
    public static final byte POF_VERSION = 0X13;

    private OFGlobal() {
        //not called
    }
}
