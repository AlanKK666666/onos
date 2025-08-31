
package org.onosproject.store.mongo.primitives.impl;

import com.mongodb.client.MongoClient;
import com.mongodb.client.MongoClients;
import org.junit.After;
import org.junit.Before;
import org.junit.Test;
import org.onlab.util.Tools;
import org.onosproject.store.serializers.KryoNamespaces;
import org.onosproject.store.service.Serializer;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;

/**
 * MongodbConsistentMapTest
 *
 * @author puhaiyang
 */
public class MongodbConsistentMapTest {
    private Logger logger = LoggerFactory.getLogger(MongodbConsistentMapTest.class);
    private MongoClient mongoClient;
    private MongodbConsistentMap<String, String> mongodbConsistentMap;

    @Before
    public void setUp() throws Exception {
        String uri = "mongodb://admin:123456@192.168.140.8:30006/?replicaSet=MongoSet";
        mongoClient = MongoClients.create(uri);
        //new test target
        mongodbConsistentMap = new MongodbConsistentMap<>(Serializer.using(KryoNamespaces.API), mongoClient.getDatabase("crud_test_db"), "mytest_map", true);
    }

    @After
    public void tearDown() throws Exception {
        mongoClient.close();
    }


    @Test
    public void putTest() {
        logger.info("putTest start");
        mongodbConsistentMap.put("aaa", "11111");
        logger.info("putTest end");
        Tools.delay(10 * 60_000);
    }

    @Test
    public void autoResumeTest() {
        for (int i = 0; i < 10; i++) {
            try {
                logger.info("putTest start");
                mongodbConsistentMap.put("aaa" + i, "11111_" + i);
                logger.info("putTest end");
                Tools.delay(1 * 60_000);
            }catch (Exception e){
                e.printStackTrace();
            }
        }
    }

}
