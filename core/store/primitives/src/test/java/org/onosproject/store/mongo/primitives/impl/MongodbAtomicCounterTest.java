package org.onosproject.store.mongo.primitives.impl;

import com.mongodb.client.MongoClient;
import com.mongodb.client.MongoClients;
import org.junit.After;
import org.junit.Before;
import org.junit.Test;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;

/**
 * MongodbAtomicCounterTest
 *
 * @author puhaiyang
 */
public class MongodbAtomicCounterTest {
    private Logger logger = LoggerFactory.getLogger(MongodbAtomicCounterTest.class);
    private MongoClient mongoClient;
    private MongodbAtomicCounter mongodbAtomicCounter;

    @Before
    public void setUp() throws Exception {
        String uri = "mongodb://root:seanet666!@192.168.140.9:27017/?replicaSet=seanetReplset";
        mongoClient = MongoClients.create(uri);
        //new test target
        mongodbAtomicCounter = new MongodbAtomicCounter("my_test_counter", mongoClient.getDatabase("crud_test_db"));
    }

    @After
    public void tearDown() throws Exception {
        mongoClient.close();
    }


    @Test
    public void incrementAndGetTest() {
        long l = mongodbAtomicCounter.incrementAndGet();
        logger.info("incrementAndGet:{}", l);
    }


    @Test
    public void getAndIncrementTest() {
        long l = mongodbAtomicCounter.getAndIncrement();
        logger.info("getAndIncrement:{}", l);
    }


    @Test
    public void getAndAddTest() {
        long l = mongodbAtomicCounter.getAndAdd(3);
        logger.info("getAndAdd:{}", l);
    }


    @Test
    public void addAndGetTest() {
        long l = mongodbAtomicCounter.addAndGet(6);
        logger.info("addAndGet:{}", l);
    }

    @Test
    public void setTest() {
        mongodbAtomicCounter.set(9);
        long l = mongodbAtomicCounter.get();
        logger.info("set after get.{}", l);
    }

    @Test
    public void compareAndSetTest() {
        boolean b = mongodbAtomicCounter.compareAndSet(9, 11);
        logger.info("compareAndSet1.{}", b);
        b = mongodbAtomicCounter.compareAndSet(13, 9);
        logger.info("compareAndSet2.{}", b);
    }

    @Test
    public void get() {
        long l = mongodbAtomicCounter.get();
        logger.info("get.{}", l);
    }


    @Test
    public void nameTest() {
        String name = mongodbAtomicCounter.name();
        logger.info("name.{}", name);
    }
}
