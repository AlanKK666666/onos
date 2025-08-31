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

import org.jboss.netty.buffer.ChannelBuffer;
import org.onosproject.floodlightpof.protocol.OFGlobal;
import org.onosproject.floodlightpof.util.HexString;

/**
 * The base class for OFInstruction. All OFInstructions must extend from this.
 *
 */
public final class String2Bytes {
    public static byte[] hexStringToBytes(String hexString){
        
        if(hexString.length()%2>0) {
        	hexString+="0";
        }
        byte[] input=hexString.getBytes();
        byte[] output=new byte[input.length/2];
        for(int i=0;i<input.length;i+=2) {
        	output[i/2]=hexToByte(input[i],input[i+1]);;
        }
        
        return output;
    }

    private static byte hexToByte(byte h,byte l){
    	byte result=0;    	
    	if(h>='0' && h<='9') {
    		result+=(h-'0')<<4;
    	}else if(h>='a' && h<='f') {
    		result+=(h+10-'a')<<4;
    	}else if(h>='A' && h<='F') {
    		result+=(h+10-'A')<<4;
    	}
    	
    	if(l>='0' && l<='9') {
    		result+=(l-'0');
    	}else if(l>='a' && l<='f') {
    		result+=(l+10-'a');
    	}else if(l>='A' && l<='F') {
    		result+=(l+10-'A');
    	}
    	
    	return result;
    }
    
}
