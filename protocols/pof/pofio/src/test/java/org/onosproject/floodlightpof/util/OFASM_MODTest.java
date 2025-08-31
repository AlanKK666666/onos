
package org.onosproject.floodlightpof.util;


import org.junit.After;
import org.junit.Before;
import org.junit.Test;
import org.onosproject.floodlightpof.protocol.OFAsmMod;
import org.onosproject.floodlightpof.protocol.OFInstructionModCommand;
import org.onosproject.floodlightpof.protocol.OFType;
import org.jboss.netty.buffer.ChannelBuffer;
import org.jboss.netty.buffer.ChannelBuffers;
import org.onosproject.floodlightpof.protocol.factory.BasicFactory;
import org.onosproject.floodlightpof.protocol.factory.OFMessageFactory;
import java.util.Arrays;

import static org.hamcrest.CoreMatchers.is;
import static org.junit.Assert.assertThat;
import org.onosproject.floodlightpof.protocol.factory.BasicFactory;


public class OFASM_MODTest {
    @Before
    public void setUp() throws Exception {

    }

    @After
    public void tearDown() throws Exception {

    }

    // @Test
    // public void testR() throws Exception {
    //     byte [] bytes= {0x04,0x68,0x00,0x30,0x00,0x00,0x1a,0x24,0x00,0x00,0x00,0x00,0x75,(byte)0x82,0x49,0x61,0x00,0x00,0x00,0x00,0x00,0x00,
    //                         0x00,0x00,0x00,0x00,0x00,0x00,0x00,0x01,0x00,0x00,0x00,0x29,0x00,0x10,0x00,0x00,0x00,0x00,0x00,0x00,
    //                         0x00,0x00,0x00,0x00,0x00,0x00};
    // 	OFInstructionBlockMod msg = new OFInstructionBlockMod();
    // 	ChannelBuffer buffer =ChannelBuffers.copiedBuffer(bytes); 
    	
    // 	msg.setInstructionFactory(new BasicFactory());
    //     msg.readFrom(buffer);
    //     long cookie=(long)0x0000000075824961;


        			
    // 	assertThat(msg.getCookie(), is(cookie));	
    	
    // }
    
    @Test
    public void testW() throws Exception {
        byte [] expect= {(byte)0x04, (byte)0x6E, (byte)0x00, (byte)0x21, (byte)0x00, (byte)0x00, (byte)0x00, (byte)0x00, 
            (byte)0x00, (byte)0x00, (byte)0x00, (byte)0x12, (byte)0x34, (byte)0x56, (byte)0x78, (byte)0x90, 
            (byte)0x00, (byte)0x00, (byte)0x00, (byte)0x12, (byte)0x34, (byte)0x56, (byte)0x78, (byte)0x90, 
            (byte)0x01, (byte)0x23, (byte)0x01, (byte)0x00, (byte)0x00, (byte)0x00, (byte)0x00, (byte)0x00, 
            (byte)0x01};
  

        OFMessageFactory factory = new BasicFactory();
        OFAsmMod msg=(OFAsmMod)factory.getOFMessage(OFType.ASM_MOD);
        msg.setCookie(0x1234567890L);
    	msg.setCookieMask(0x1234567890L);
        msg.setRelatedTableId((byte)1);
        msg.setCommand(OFInstructionModCommand.POFFC_ADD);
        msg.setSlotId((short)0x0123);
        byte[] asm = {1};
        msg.setAsmBinary(asm);


    	ChannelBuffer buf = ChannelBuffers.dynamicBuffer();
        msg.writeTo(buf);

        byte [] output=new byte[buf.readableBytes()];
        System.arraycopy(buf.array(), 0, output, 0, buf.readableBytes());
        print(output, 0, buf.readableBytes());

        assertThat(output, is(expect));  	
    }
  

    public static void print(byte[] data,int start,int length) {
		int n = 0;
		for (int i=start;i<length;i++) {
			byte b=data[i];
			System.out.print(String.format("(byte)0x%02X, ", b));
			n++;
			if (n % 8 == 0)
				System.out.print("\n");
		}

		System.out.print("\n n = "+n);
	}
}
