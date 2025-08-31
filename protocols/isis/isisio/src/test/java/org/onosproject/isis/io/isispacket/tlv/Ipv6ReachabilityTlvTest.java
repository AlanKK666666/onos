// /*
//  * Copyright 2016-present Open Networking Foundation
//  *
//  * Licensed under the Apache License, Version 2.0 (the "License");
//  * you may not use this file except in compliance with the License.
//  * You may obtain a copy of the License at
//  *
//  *     http://www.apache.org/licenses/LICENSE-2.0
//  *
//  * Unless required by applicable law or agreed to in writing, software
//  * distributed under the License is distributed on an "AS IS" BASIS,
//  * WITHOUT WARRANTIES OR CONDITIONS OF ANY KIND, either express or implied.
//  * See the License for the specific language governing permissions and
//  * limitations under the License.
//  */
// package org.onosproject.isis.io.isispacket.tlv;

// import org.easymock.EasyMock;
// import org.jboss.netty.buffer.ChannelBuffer;
// import org.jboss.netty.buffer.ChannelBuffers;
// import org.junit.After;
// import org.junit.Before;
// import org.junit.Test;
// import org.onosproject.isis.io.isispacket.tlv.subtlv.AdministrativeGroup;
// import org.onosproject.isis.io.isispacket.tlv.subtlv.TrafficEngineeringSubTlv;

// import static org.hamcrest.CoreMatchers.is;
// import static org.hamcrest.CoreMatchers.notNullValue;
// import static org.junit.Assert.assertThat;

// /**
//  * Unit test class for IP ExtendedReachabilityTlv.
//  */
// public class Ipv6ReachabilityTlvTest {
//     private final String prefix = "00";
//     private final byte[] tlv = {0, 0, 0, 0, 8, 0, 0, 0, 0, 0, 0, 0, 0, 0, 0, 0, 0, 0, 0, 0, 0};
//     private final byte[] tlv1 = {0, 0, 0, 0, 16, 0, 0, 0, 0, 0, 0, 0, 0, 0, 0, 0, 0, 0, 0, 0, 0};
//     private final byte[] tlv2 = {0, 0, 0, 0, 24, 0, 0, 0, 0, 0, 0, 0, 0, 0, 0, 0, 0, 0, 0, 0, 0};
//     private final byte[] tlv3 = {0, 0, 0, 0, 32, 0, 0, 0, 0, 0, 0, 0, 0, 0, 0, 0, 0, 0, 0, 0, 0};
//     private final byte[] tlv4 = {0, 0, 0, 0, 40, 0, 0, 0, 0, 0, 0, 0, 0, 0, 0, 0, 0, 0, 0, 0, 0};
//     private final byte[] tlv5 = {0, 0, 0, 0, 48, 0, 0, 0, 0, 0, 0, 0, 0, 0, 0, 0, 0, 0, 0, 0, 0};
//     private final byte[] tlv6 = {0, 0, 0, 0, 56, 0, 0, 0, 0, 0, 0, 0, 0, 0, 0, 0, 0, 0, 0, 0, 0};
//     private final byte[] tlv7 = {0, 0, 0, 0, 64, 0, 0, 0, 0, 0, 0, 0, 0, 0, 0, 0, 0, 0, 0, 0, 0};
//     private final byte[] tlv8 = {0, 0, 0, 0, 72, 0, 0, 0, 0, 0, 0, 0, 0, 0, 0, 0, 0, 0, 0, 0, 0};
//     private final byte[] tlv9 = {0, 0, 0, 0, 80, 0, 0, 0, 0, 0, 0, 0, 0, 0, 0, 0, 0, 0, 0, 0, 0};
//     private final byte[] tlv10 = {0, 0, 0, 0, 88, 0, 0, 0, 0, 0, 0, 0, 0, 0, 0, 0, 0, 0, 0, 0, 0};
//     private final byte[] tlv11 = {0, 0, 0, 0, 96, 0, 0, 0, 0, 0, 0, 0, 0, 0, 0, 0, 0, 0, 0, 0, 0};
//     private final byte[] tlv12 = {0, 0, 0, 0, 104, 0, 0, 0, 0, 0, 0, 0, 0, 0, 0, 0, 0, 0, 0, 0, 0};
//     private final byte[] tlv13 = {0, 0, 0, 0, 112, 0, 0, 0, 0, 0, 0, 0, 0, 0, 0, 0, 0, 0, 0, 0, 0};
//     private final byte[] tlv14 = {0, 0, 0, 0, 120, 0, 0, 0, 0, 0, 0, 0, 0, 0, 0, 0, 0, 0, 0, 0, 0};
//     private final byte[] tlv15 = {0, 0, 0, 0, 127, 0, 0, 0, 0, 0, 0, 0, 0, 0, 0, 0, 0, 0, 0, 0, 0};


//     private TlvHeader tlvHeader;
//     private Ipv6ReachabilityTlv ipv6ReachabilityTlv;
//     private String result;
//     private boolean result1;
//     private int result2;
//     private TrafficEngineeringSubTlv trafficEngineeringSubTlv;
//     private byte result4;
//     private ChannelBuffer channelBuffer;
//     private byte[] result3;

//     @Before
//     public void setUp() throws Exception {
//         tlvHeader = new TlvHeader();
//         ipv6ReachabilityTlv = new Ipv6ReachabilityTlv(tlvHeader);
//         trafficEngineeringSubTlv = new AdministrativeGroup(tlvHeader);
//         channelBuffer = EasyMock.createMock(ChannelBuffer.class);
//     }

//     @After
//     public void tearDown() throws Exception {
//         tlvHeader = null;
//         ipv6ReachabilityTlv = null;

//     }

//     /**
//      * Tests prefix() getter method.
//      */
//     @Test
//     public void testPrefix() throws Exception {
//         ipv6ReachabilityTlv.setPrefix(prefix);
//         result = ipv6ReachabilityTlv.prefix();
//         assertThat(result, is("00"));
//     }

//     /**
//      * Tests prefix() setter method.
//      */
//     @Test
//     public void testSetPrefix() throws Exception {
//         ipv6ReachabilityTlv.setPrefix(prefix);
//         result = ipv6ReachabilityTlv.prefix();
//         assertThat(result, is("00"));
//     }

//     /**
//      * Tests isDown() getter method.
//      */

//     @Test
//     public void testIsDown() throws Exception {
//         ipv6ReachabilityTlv.setDown(true);
//         result1 = ipv6ReachabilityTlv.isDown();
//         assertThat(result1, is(true));
//     }

//     /**
//      * Tests isDown() setter method.
//      */
//     @Test
//     public void testSetDown() throws Exception {
//         ipv6ReachabilityTlv.setDown(true);
//         result1 = ipv6ReachabilityTlv.isDown();
//         assertThat(result1, is(true));
//     }

//     /**
//      * Tests isSubTlvPresence() getter method.
//      */
//     @Test
//     public void testIsSubTlvPresence() throws Exception {
//         ipv6ReachabilityTlv.setSubTlvPresence(true);
//         result1 = ipv6ReachabilityTlv.isSubTlvPresence();
//         assertThat(result1, is(true));
//     }

//     /**
//      * Tests isSubTlvPresence() setter method.
//      */
//     @Test
//     public void testSetSubTlvPresence() throws Exception {
//         ipv6ReachabilityTlv.setSubTlvPresence(true);
//         result1 = ipv6ReachabilityTlv.isSubTlvPresence();
//         assertThat(result1, is(true));
//     }

//     /**
//      * Tests prefixLength() getter method.
//      */
//     @Test
//     public void testPrefixLength() throws Exception {
//         ipv6ReachabilityTlv.setPrefixLength(10);
//         result2 = ipv6ReachabilityTlv.prefixLength();
//         assertThat(result2, is(10));

//     }

//     /**
//      * Tests prefixLength() setter method.
//      */
//     @Test
//     public void testSetPrefixLength() throws Exception {
//         ipv6ReachabilityTlv.setPrefixLength(10);
//         result2 = ipv6ReachabilityTlv.prefixLength();
//         assertThat(result2, is(10));
//     }

//     /**
//      * Tests addNeighbor() method.
//      */
//     @Test
//     public void testAddSubTlv() throws Exception {
//         ipv6ReachabilityTlv.addSubTlv(trafficEngineeringSubTlv);
//         assertThat(ipv6ReachabilityTlv, is(notNullValue()));

//     }

//     /**
//      * Tests subTlvLength() getter method.
//      */
//     @Test
//     public void testSubTlvLength() throws Exception {
//         ipv6ReachabilityTlv.setSubTlvLength((byte) 10);
//         result4 = ipv6ReachabilityTlv.subTlvLength();
//         assertThat(result4, is((byte) 10));
//     }

//     /**
//      * Tests subTlvLength() setter method.
//      */
//     @Test
//     public void testSetSubTlvLength() throws Exception {
//         ipv6ReachabilityTlv.setSubTlvLength((byte) 10);
//         result4 = ipv6ReachabilityTlv.subTlvLength();
//         assertThat(result4, is((byte) 10));
//     }

//     /**
//      * Tests metric() getter method.
//      */
//     @Test
//     public void testMetric() throws Exception {
//         ipv6ReachabilityTlv.setMetric(10);
//         result2 = ipv6ReachabilityTlv.metric();
//         assertThat(result2, is(10));
//     }

//     /**
//      * Tests metric() setter method.
//      */
//     @Test
//     public void testSetMetric() throws Exception {
//         ipv6ReachabilityTlv.setMetric(10);
//         result2 = ipv6ReachabilityTlv.metric();
//         assertThat(result2, is(10));
//     }

//     /**
//      * Tests readFrom() method.
//      */
//     @Test
//     public void testReadFrom() throws Exception {
//         channelBuffer = ChannelBuffers.copiedBuffer(tlv);
//         ipv6ReachabilityTlv.readFrom(channelBuffer);
//         assertThat(ipv6ReachabilityTlv.metric(), is(0));
//         channelBuffer = ChannelBuffers.copiedBuffer(tlv1);
//         ipv6ReachabilityTlv.readFrom(channelBuffer);
//         assertThat(ipv6ReachabilityTlv.metric(), is(0));
//         channelBuffer = ChannelBuffers.copiedBuffer(tlv2);
//         ipv6ReachabilityTlv.readFrom(channelBuffer);
//         assertThat(ipv6ReachabilityTlv.metric(), is(0));
//         channelBuffer = ChannelBuffers.copiedBuffer(tlv3);
//         ipv6ReachabilityTlv.readFrom(channelBuffer);
//         assertThat(ipv6ReachabilityTlv.metric(), is(0));

//         channelBuffer = ChannelBuffers.copiedBuffer(tlv4);
//         ipv6ReachabilityTlv.readFrom(channelBuffer);
//         assertThat(ipv6ReachabilityTlv.metric(), is(0));
//         channelBuffer = ChannelBuffers.copiedBuffer(tlv5);
//         ipv6ReachabilityTlv.readFrom(channelBuffer);
//         assertThat(ipv6ReachabilityTlv.metric(), is(0));
//         channelBuffer = ChannelBuffers.copiedBuffer(tlv6);
//         ipv6ReachabilityTlv.readFrom(channelBuffer);
//         assertThat(ipv6ReachabilityTlv.metric(), is(0));
//         channelBuffer = ChannelBuffers.copiedBuffer(tlv7);
//         ipv6ReachabilityTlv.readFrom(channelBuffer);
//         assertThat(ipv6ReachabilityTlv.metric(), is(0));

//         channelBuffer = ChannelBuffers.copiedBuffer(tlv8);
//         ipv6ReachabilityTlv.readFrom(channelBuffer);
//         assertThat(ipv6ReachabilityTlv.metric(), is(0));
//         channelBuffer = ChannelBuffers.copiedBuffer(tlv9);
//         ipv6ReachabilityTlv.readFrom(channelBuffer);
//         assertThat(ipv6ReachabilityTlv.metric(), is(0));
//         channelBuffer = ChannelBuffers.copiedBuffer(tlv10);
//         ipv6ReachabilityTlv.readFrom(channelBuffer);
//         assertThat(ipv6ReachabilityTlv.metric(), is(0));
//         channelBuffer = ChannelBuffers.copiedBuffer(tlv11);
//         ipv6ReachabilityTlv.readFrom(channelBuffer);
//         assertThat(ipv6ReachabilityTlv.metric(), is(0));

//         channelBuffer = ChannelBuffers.copiedBuffer(tlv12);
//         ipv6ReachabilityTlv.readFrom(channelBuffer);
//         assertThat(ipv6ReachabilityTlv.metric(), is(0));
//         channelBuffer = ChannelBuffers.copiedBuffer(tlv13);
//         ipv6ReachabilityTlv.readFrom(channelBuffer);
//         assertThat(ipv6ReachabilityTlv.metric(), is(0));
//         channelBuffer = ChannelBuffers.copiedBuffer(tlv14);
//         ipv6ReachabilityTlv.readFrom(channelBuffer);
//         assertThat(ipv6ReachabilityTlv.metric(), is(0));
//         channelBuffer = ChannelBuffers.copiedBuffer(tlv15);
//         ipv6ReachabilityTlv.readFrom(channelBuffer);
//         assertThat(ipv6ReachabilityTlv.metric(), is(0));


//     }

//     /**
//      * Tests asBytes() method.
//      */
//     @Test
//     public void testAsBytes() throws Exception {
//         channelBuffer = ChannelBuffers.copiedBuffer(tlv);
//         ipv6ReachabilityTlv.readFrom(channelBuffer);
//         ipv6ReachabilityTlv.setPrefix(prefix);
//         result3 = ipv6ReachabilityTlv.asBytes();
//         assertThat(result3, is(notNullValue()));
//     }

//     /**
//      * Tests toString() method.
//      */
//     @Test
//     public void testToString() throws Exception {
//         assertThat(ipv6ReachabilityTlv.toString(), is(notNullValue()));
//     }

// }