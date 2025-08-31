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
package org.onosproject.floodlightpof.util;


import org.junit.After;
import org.junit.Before;
import org.junit.Test;
import org.onosproject.floodlightpof.protocol.OFRoleReply;
import org.onosproject.floodlightpof.protocol.OFControllerRole;

import org.jboss.netty.buffer.ChannelBuffer;
import org.jboss.netty.buffer.ChannelBuffers;

import static org.hamcrest.CoreMatchers.is;
import static org.junit.Assert.assertThat;

public class OFRoleReplyTest {
    @Before
    public void setUp() throws Exception {

    }

    @After
    public void tearDown() throws Exception {

    }

    @Test
    public void testR() throws Exception {
    	byte [] bytes= {0x04,0x1a,0x00,0x18,0x00,0x00,0x40,0x4f,0x00,0x00,0x00,0x02,0x00,0x00,0x00,0x00,0x00,0x00,0x00,0x00,0x00,0x00,0x00,0x01};
    	byte[] testmsg;
    	OFRoleReply msg = new OFRoleReply();
    	ChannelBuffer buffer =ChannelBuffers.copiedBuffer(bytes); 
  	
    	msg.readFrom(buffer);
    	
    	long generationId = (long)0x01;    
    	OFControllerRole role = OFControllerRole.ROLE_MASTER;
    			
    	assertThat(msg.getGenerationId(), is(generationId));	
    	assertThat(msg.getOfControllerRole(), is(role));
    	
    }
    
    @Test
    public void testW() throws Exception {
    	byte [] bytes= {0x04,0x1a,0x00,0x18,0x00,0x00,0x40,0x4f,0x00,0x00,0x00,0x02,0x00,0x00,0x00,0x00,0x00,0x00,0x00,0x00,0x00,0x00,0x00,0x00};
    	byte[] testmsg;
    	OFRoleReply msg = new OFRoleReply();
    	ChannelBuffer buffer =ChannelBuffers.copiedBuffer(bytes);       	
    	msg.readFrom(buffer);
    	
    	ChannelBuffer buf = ChannelBuffers.dynamicBuffer();
    	msg.writeTo(buf);
    	int readLen = buf.writerIndex();
    	testmsg = new byte[readLen];
        buf.readBytes(testmsg, 0, readLen);

        assertThat(testmsg, is(bytes));  	
    }
  
}
