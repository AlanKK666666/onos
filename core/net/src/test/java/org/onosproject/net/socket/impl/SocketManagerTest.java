package org.onosproject.net.socket.impl;

import org.junit.Before;
import org.junit.Test;
import org.onosproject.net.socket.SocketListener;

import java.net.InetAddress;
import java.nio.ByteBuffer;

/**
 * Unit tests for the SocketManager.
 */
public class SocketManagerTest {
    private SocketManager socketManager;

    @Before
    public void setUp() throws Exception {
        socketManager = new SocketManager();
    }

    @Test
    public void testRegister() throws Exception {
        socketManager.registerListener(5589, new SocketListener() {
            @Override
            public void process(int bindPort, InetAddress address, int port, ByteBuffer buffer) {
                System.out.println("new process,bindPort:" + bindPort + " addr:" + address.toString() + " rPort:" + port);
            }
        });
        //send
        socketManager.send(5589, InetAddress.getByName("172.16.20.8"), 9956, ByteBuffer.wrap("hello".getBytes()));
        Thread.sleep(5 * 1000);
    }

    @Test
    public void testUnRegister() throws Exception {
        socketManager.unRegisterListener(5589, new SocketListener() {
            @Override
            public void process(int bindPort, InetAddress address, int port, ByteBuffer buffer) {
                System.out.println("new process,bindPort:" + bindPort + " addr:" + address.toString() + " rPort:" + port);
            }
        });
        //send
        socketManager.send(5589, InetAddress.getByName("172.16.20.8"), 9956, ByteBuffer.wrap("hello".getBytes()));
        Thread.sleep(5 * 1000);
    }
}





