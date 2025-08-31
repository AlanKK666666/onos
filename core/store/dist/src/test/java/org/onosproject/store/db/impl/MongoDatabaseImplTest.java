package org.onosproject.store.db.impl;

import com.google.common.collect.Lists;
import com.mongodb.client.MongoClient;
import com.mongodb.client.MongoClients;
import org.junit.After;
import org.junit.Before;
import org.junit.Test;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;

import java.lang.reflect.Field;
import java.util.HashMap;
import java.util.List;
import java.util.Map;

/**
 * MongoDatabaseImplTest
 *
 * @author puhaiyang
 */
public class MongoDatabaseImplTest {
    private Logger logger = LoggerFactory.getLogger(MongoDatabaseImplTest.class);
    private MongoDatabaseImpl mongoDatabaseImpl;
    private MongoClient mongoClient;

    private final String TEST_COLL_NAME = "test_coll";
    private final String FIELD_NAME = "name";
    private final String FIELD_AGE = "age";
    private final String FIELD_ISMAN = "isMan";

    @Before
    public void setUp() throws Exception {
        String uri = "mongodb://root:seanet666!@192.168.140.9:27017/?replicaSet=seanetReplset";
        mongoClient = MongoClients.create(uri);
        //new test target
        mongoDatabaseImpl = new MongoDatabaseImpl();
        //field set
        Class<? extends MongoDatabaseImpl> aClass = mongoDatabaseImpl.getClass();
        Field mongoDatabaseField = aClass.getDeclaredField("mongoDatabase");
        mongoDatabaseField.setAccessible(true);
        //with mongodb database
        mongoDatabaseField.set(mongoDatabaseImpl, mongoClient.getDatabase("crud_test_db"));
    }

    @After
    public void tearDown() throws Exception {
        mongoClient.close();
    }


    @Test
    public void insertTest() {
        HashMap<String, Object> document = new HashMap<>();
        document.put(FIELD_NAME, "zhang san");
        document.put(FIELD_AGE, 18);
        document.put(FIELD_ISMAN, true);

        boolean insertCount = mongoDatabaseImpl.insert(TEST_COLL_NAME, document);
        logger.info("insert:{}", insertCount);
    }

    @Test
    public void deleteTest() {
        HashMap<String, Object> document = new HashMap<>();
        document.put(FIELD_NAME, "zhang san");

        long delete = mongoDatabaseImpl.delete(TEST_COLL_NAME, document);
        logger.info("delete:{}", delete);
    }


    @Test
    public void updateTest() {
        HashMap<String, Object> filter = new HashMap<>();
        filter.put(FIELD_NAME, "zhang san");

        HashMap<String, Object> update = new HashMap<>();
        update.put(FIELD_AGE, 20);

        long updateCount = mongoDatabaseImpl.update(TEST_COLL_NAME, filter, update);
        logger.info("update:{}", updateCount);
    }


    @Test
    public void queryTest() {
        HashMap<String, Object> filter = new HashMap<>();
        filter.put(FIELD_NAME, "zhang san");

        List<Map<String, Object>> query = mongoDatabaseImpl.query(TEST_COLL_NAME, filter);
        logger.info("query:{}", query.toString());

        query = mongoDatabaseImpl.query(TEST_COLL_NAME, filter, FIELD_AGE);
        logger.info("query:{}", query.toString());

        query = mongoDatabaseImpl.query(TEST_COLL_NAME, filter, FIELD_AGE, FIELD_NAME);
        logger.info("query:{}", query.toString());

        query = mongoDatabaseImpl.query("unknown_coll", filter);
        logger.info("query:{}", query.toString());

        query = mongoDatabaseImpl.query("unknown_coll", filter, FIELD_AGE, FIELD_NAME);
        logger.info("query:{}", query.toString());
    }


    @Test
    public void batchInsertTest() {
        HashMap<String, Object> document1 = new HashMap<>();
        document1.put(FIELD_NAME, "zhang san");
        document1.put(FIELD_AGE, 18);
        document1.put(FIELD_ISMAN, true);

        HashMap<String, Object> document2 = new HashMap<>();
        document2.put(FIELD_NAME, "wang wu");
        document2.put(FIELD_AGE, 19);
        document2.put(FIELD_ISMAN, true);
        HashMap<String, Object> document3 = new HashMap<>();
        document3.put(FIELD_NAME, "wang wu");
        document3.put(FIELD_AGE, 20);
        document3.put(FIELD_ISMAN, false);

        long batchInsert = mongoDatabaseImpl.batchInsert(TEST_COLL_NAME, Lists.newArrayList(document1, document2, document3));
        logger.info("batchInsert:{}", batchInsert);
    }


    @Test
    public void batchDeleteTest() {
        HashMap<String, Object> filter1 = new HashMap<>();
        filter1.put(FIELD_NAME, "zhang san");

        HashMap<String, Object> filter2 = new HashMap<>();
        filter2.put(FIELD_NAME, "wang wu");

        long batchDelete = mongoDatabaseImpl.batchDelete(TEST_COLL_NAME, Lists.newArrayList(filter1, filter2));
        logger.info("batchDelete:{}", batchDelete);
    }

    @Test
    public void batchDeleteByOrCondition() {
        HashMap<String, List<Object>> filter = new HashMap<>();
        filter.put(FIELD_NAME, Lists.newArrayList("zhang san", "wang wu"));

        long batchDelete = mongoDatabaseImpl.batchDeleteByOrCondition(TEST_COLL_NAME, filter);
        logger.info("batchDelete:{}", batchDelete);
    }
}
