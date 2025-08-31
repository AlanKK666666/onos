package org.onosproject.store.flow.impl;

import com.mongodb.client.MongoClient;
import com.mongodb.client.MongoClients;
import com.mongodb.client.MongoCollection;
import com.mongodb.client.MongoDatabase;
import com.mongodb.client.model.ReplaceOneModel;
import com.mongodb.client.model.ReplaceOptions;
import com.mongodb.client.model.UpdateOneModel;
import com.mongodb.client.model.Updates;
import com.mongodb.client.model.WriteModel;
import org.bson.Document;
import org.bson.conversions.Bson;
import org.junit.After;
import org.junit.Assert;
import org.junit.Before;
import org.junit.Test;
import org.onlab.packet.Ip6Address;
import org.onosproject.codec.impl.CodecManager;
import org.onosproject.core.ApplicationId;
import org.onosproject.core.DefaultApplicationId;
import org.onosproject.net.DeviceId;
import org.onosproject.net.flow.DefaultFlowEntry;
import org.onosproject.net.flow.DefaultFlowRule;
import org.onosproject.net.flow.DefaultTrafficSelector;
import org.onosproject.net.flow.DefaultTrafficTreatment;
import org.onosproject.net.flow.FlowEntry;
import org.onosproject.net.flow.FlowId;
import org.onosproject.net.flow.FlowRule;
import org.onosproject.net.flow.IndexTableId;
import org.onosproject.net.flow.TrafficTreatment;
import org.onosproject.net.flow.criteria.PiCriterion;
import org.onosproject.net.pi.model.PiActionId;
import org.onosproject.net.pi.model.PiActionParamId;
import org.onosproject.net.pi.model.PiMatchFieldId;
import org.onosproject.net.pi.runtime.PiAction;
import org.onosproject.net.pi.runtime.PiActionParam;
import org.onosproject.store.db.impl.MongoDatabaseImplTest;
import org.osgi.framework.Bundle;
import org.osgi.framework.BundleContext;
import org.osgi.framework.ServiceReference;
import org.osgi.service.component.ComponentContext;
import org.osgi.service.component.ComponentInstance;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;

import java.lang.reflect.Field;
import java.util.ArrayList;
import java.util.Date;
import java.util.Dictionary;
import java.util.LinkedList;
import java.util.List;

import static com.mongodb.client.model.Filters.eq;

/**
 * @author puhaiyang
 * for MongodbFlowRuleDatabaseService Test
 */
public class MongodbFlowRuleDatabaseServiceTest {
    private MongoClient mongoClient;
    private MongodbFlowRuleDatabaseService mongodbFlowRuleDatabaseService;
    private Logger logger;
    private final String FIELD_ID_NAME = "_id";

    @Before
    public void setUp() throws Exception {
        logger = LoggerFactory.getLogger(MongoDatabaseImplTest.class);
//        String uri = "mongodb://admin:123456@192.168.1.5:30001,192.168.1.5:30002,192.168.1.5:30003/?replicaSet=MongoSet";
//        String uri = "mongodb://root:seanet666!@192.168.140.9:27017/?replicaSet=seanetReplset";
        String uri = "mongodb://root:seanet666!@192.168.140.211:27017/?replicaSet=seanetReplset";
        mongoClient = MongoClients.create(uri);
        //new test target
        mongodbFlowRuleDatabaseService = new MongodbFlowRuleDatabaseService();
        //field set
        Class<? extends MongodbFlowRuleDatabaseService> aClass = mongodbFlowRuleDatabaseService.getClass();
        Field mongoDatabaseField = aClass.getDeclaredField("mongoDatabase");
        mongoDatabaseField.setAccessible(true);
        //with mongodb database
        mongoDatabaseField.set(mongodbFlowRuleDatabaseService, mongoClient.getDatabase("crud_test_db"));
        logger.info("-----------------------1111111111111123");
    }

    @After
    public void tearDown() throws Exception {
        mongoClient.close();
    }

    @Test
    public void addFlowEntryTest() {
        //39s
        //INIT
        mongodbFlowRuleDatabaseService.modified(new MockComponentContext());
        logger.info("------start------->" + System.currentTimeMillis());
        DeviceId deviceId = DeviceId.deviceId("pof:10000002");
        //ADD
        for (int i = 1; i <= 1000; i++) {
            FlowRule flowRule = genTestFlowRule(deviceId, i);
            mongodbFlowRuleDatabaseService.addFlowEntry(new DefaultFlowEntry(flowRule));
        }
        //DELETE
        for (int i = 1; i <= 1000; i++) {
            FlowRule flowRule = genTestFlowRule(deviceId, i);
            mongodbFlowRuleDatabaseService.removeFlowEntry(new DefaultFlowEntry(flowRule));
            FlowEntry flowEntry = mongodbFlowRuleDatabaseService.getFlowEntry(flowRule.deviceId(), flowRule.table(), flowRule.id());
            Assert.assertNull(flowEntry);
        }
//        //ADD
//        for (int i = 1; i <= 1; i++) {
//            FlowRule flowRule = genTestFlowRule(deviceId, i);
//            mongodbFlowRuleDatabaseService.addFlowEntry(new DefaultFlowEntry(flowRule));
//        }
        logger.info("------end------->" + System.currentTimeMillis());
        try {
            Thread.sleep(10000);
        } catch (Exception e) {
            e.printStackTrace();
        }
    }

    private class MockComponentContext implements ComponentContext {

        @Override
        public Dictionary<String, Object> getProperties() {
            return null;
        }

        @Override
        public Object locateService(String s) {
            return null;
        }

        @Override
        public Object locateService(String s, ServiceReference serviceReference) {
            return null;
        }

        @Override
        public Object[] locateServices(String s) {
            return new Object[0];
        }

        @Override
        public BundleContext getBundleContext() {
            return null;
        }

        @Override
        public Bundle getUsingBundle() {
            return null;
        }

        @Override
        public ComponentInstance getComponentInstance() {
            return null;
        }


        @Override
        public void enableComponent(String s) {

        }

        @Override
        public void disableComponent(String s) {

        }

        @Override
        public ServiceReference<?> getServiceReference() {
            return null;
        }
    }

    @Test
    public void getByFlowidTest() {
        DeviceId deviceId = DeviceId.deviceId("pof:10000002");
        FlowEntry byFlowid = mongodbFlowRuleDatabaseService.getFlowEntry(deviceId, IndexTableId.of(1), FlowId.valueOf(28628326123719334L));
        System.out.println(byFlowid.id());
    }

    @Test
    public void updateFlowEntryStateTest() {
        DeviceId deviceId = DeviceId.deviceId("pof:10000002");
        FlowRule flowRule = genTestFlowRule(deviceId, 1);
        mongodbFlowRuleDatabaseService.updateFlowEntryState(deviceId, flowRule.table(), flowRule.id(), FlowEntry.FlowEntryState.ADDED);
    }

    @Test
    public void flowEntryJson() throws Exception {
        CodecManager codecService = new CodecManager();
        codecService.activate();
        Class<? extends MongodbFlowRuleDatabaseService> aClass = mongodbFlowRuleDatabaseService.getClass();
        Field mongoDatabaseField = aClass.getDeclaredField("codecService");
        mongoDatabaseField.setAccessible(true);
        //with mongodb database
        mongoDatabaseField.set(mongodbFlowRuleDatabaseService, codecService);

        DeviceId deviceId = DeviceId.deviceId("pof:10000002");
        FlowRule flowRule = genTestFlowRule(deviceId, 1);
        TrafficTreatment treatment = flowRule.treatment();
//        ObjectNode treatmentNode = mongodbFlowRuleDatabaseService.encode(treatment, TrafficTreatment.class);
//        String jsonStr = treatmentNode.toString();
//        System.out.println(jsonStr);

//        TrafficTreatment decodeTreatment = mongodbFlowRuleDatabaseService.decode(mongodbFlowRuleDatabaseService.mapper().readTree(jsonStr), TrafficTreatment.class);
//        System.out.println(decodeTreatment);
    }

    @Test
    public void addMongoDocTest() {
        //2023-04-07T14:51:35.579+00:00
        //2023-04-07T14:52:04.070+00:00
        MongoDatabase mulTestDb = mongoClient.getDatabase("mul_test_db");
        MongoCollection<Document> testDbCollection = mulTestDb.getCollection("abc");
        for (int i = 1; i <= 10000; i++) {
            Document document = new Document();
            document.put("_id", i);
            document.put("state", "PENDING_ADD");
            document.put("type", 0);
            document.put("priority", 3500);
            document.put("tableId", i);
            document.put("appId", i);
//            document.put("selector", new Binary(serializer.encode(rule.selector())));
//            document.put("treatment", new Binary(serializer.encode(rule.treatment())));
            document.put("selector_json", "abcabcabcabcabcabcabcabcabcabcabcabcabcabcabcabcabcabcabcabcabcabcabcabcabcabcabcabcabcabcabcabcabcabcabcabc");
            document.put("treatment_json", "123123123123123123123123123123123123123123123123123123123123123123123123123123123123123123123123123123123123");
            document.put("crt_time", new Date());
            testDbCollection.insertOne(document);
        }
    }


    private Bson filterById(FlowId flowId) {
        return eq(FIELD_ID_NAME, flowId.id());
    }

    @Test
    public void mulAddMongoDocTest() {
        MongoDatabase mulTestDb = mongoClient.getDatabase("mul_test_db");
        MongoCollection<Document> testDbCollection = mulTestDb.getCollection("abc");
//        List<Document> documentList = new ArrayList<>();
        LinkedList<WriteModel<Document>> writeModels = new LinkedList<>();
        for (int i = 1; i <= 10; i++) {
            Document document = new Document();
            document.put("_id", i);
            document.put("state", "PENDING_ADD");
            document.put("type", 0);
            document.put("priority", 3500);
            document.put("tableId", i);
            document.put("appId", i);
//            document.put("selector", new Binary(serializer.encode(rule.selector())));
//            document.put("treatment", new Binary(serializer.encode(rule.treatment())));
            document.put("selector_json", "abcabcabcabcabcabcabcabcabcabcabcabcabcabcabcabcabcabcabcabcabcabcabcabcabcabcabcabcabcabcabcabcabcabcabcabc");
            document.put("treatment_json", "123123123123123123123123123123123123123123123123123123123123123123123123123123123123123123123123123123123123");
            document.put("crt_time", new Date());
//            documentList.add(document);
            ReplaceOptions replaceOptions = new ReplaceOptions().upsert(true);
            ReplaceOneModel<Document> replaceOneModel = new ReplaceOneModel<>(filterById(FlowId.valueOf(i)), document, replaceOptions);
            writeModels.add(replaceOneModel);
        }
        for (int i = 1; i <= 10; i++) {
            Document document = new Document();
            document.put("_id", i);
            document.put("state", "PENDING_ADD2");
            document.put("type", 0);
            document.put("priority", 3500);
            document.put("tableId", i);
            document.put("appId", i);
//            document.put("selector", new Binary(serializer.encode(rule.selector())));
//            document.put("treatment", new Binary(serializer.encode(rule.treatment())));
            document.put("selector_json", "abcabcabcabcabcabcabcabcabcabcabcabcabcabcabcabcabcabcabcabcabcabcabcabcabcabcabcabcabcabcabcabcabcabcabcabc");
            document.put("treatment_json", "123123123123123123123123123123123123123123123123123123123123123123123123123123123123123123123123123123123123");
            document.put("crt_time", new Date());
//            documentList.add(document);
            ReplaceOptions replaceOptions = new ReplaceOptions().upsert(true);
            ReplaceOneModel<Document> replaceOneModel = new ReplaceOneModel<>(filterById(FlowId.valueOf(i)), document, replaceOptions);
            writeModels.add(replaceOneModel);
        }
        List<Bson> mongoUpdates = new ArrayList<>();
        mongoUpdates.add(Updates.set("state", "hhhhh"));
        UpdateOneModel<Document> updateOneModel = new UpdateOneModel<Document>(filterById(FlowId.valueOf(60)), mongoUpdates);
        writeModels.add(updateOneModel);

        List<Bson> mongoUpdates2 = new ArrayList<>();
        mongoUpdates2.add(Updates.set("state", "xxxxxxxxxxxxx"));
        UpdateOneModel<Document> updateOneModel2 = new UpdateOneModel<Document>(filterById(FlowId.valueOf(6)), mongoUpdates2);
        writeModels.add(updateOneModel2);

        List<Bson> mongoUpdates1 = new ArrayList<>();
        mongoUpdates1.add(Updates.set("state", "qqqqqqqqqqqqqq"));
        UpdateOneModel<Document> updateOneModel1 = new UpdateOneModel<Document>(filterById(FlowId.valueOf(16)), mongoUpdates1);
        writeModels.add(updateOneModel1);
//        testDbCollection.insertMany(documentList);
        try {
            testDbCollection.bulkWrite(writeModels);
        } catch (Exception e) {
            e.printStackTrace();
        }
    }

    private FlowRule genTestFlowRule(DeviceId deviceId, int tableId) {
        ApplicationId appId = new DefaultApplicationId(101, "test app");

        byte[] test = {(byte) 0xff, (byte) 0xff, (byte) 0xff, (byte) 0xff, (byte) 0x24, (byte) 0x00, (byte) 0xdd,
                (byte) 0x01, (byte) 0x10, (byte) 0x37, (byte) 0x20, (byte) 0x22, (byte) 0x00, (byte) 0x01, (byte) 0x00,
                (byte) 0x41, (byte) 0x00, (byte) 0x00, (byte) 0x00, (byte) 0x02};

        PiCriterion.Builder piCriterionBuilder = PiCriterion.builder()
                .matchExact(PiMatchFieldId.of("idp.dst_eid"), test);
        PiAction.Builder piTableActionBuilder = PiAction.builder().withId(PiActionId.of("SwitchIngress.next.hit_dst_seaid"))
                .withParameter(new PiActionParam(PiActionParamId.of("ipv6_addr"), Ip6Address.valueOf("2400:dd01:1037:2022:1:41::2").toOctets()));


        FlowRule.Builder flowRuleBuilder = DefaultFlowRule.builder();
        flowRuleBuilder.makePermanent();
        flowRuleBuilder.forDevice(deviceId);
        flowRuleBuilder.forTable(tableId);
        flowRuleBuilder.fromApp(appId);
        flowRuleBuilder.withPriority(tableId);
        flowRuleBuilder.withSelector(DefaultTrafficSelector.builder().matchPi(piCriterionBuilder.build()).build());
        flowRuleBuilder.withTreatment(DefaultTrafficTreatment.builder().piTableAction(piTableActionBuilder.build()).build());


        return flowRuleBuilder.build();
    }

}
