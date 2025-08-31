package nnnmc.seanet.controller.multipath.util;
//
//import com.mongodb.client.MongoClient;
//import com.mongodb.client.MongoClients;
//import com.mongodb.client.MongoDatabase;
//import de.flapdoodle.embed.mongo.commands.ServerAddress;
//import de.flapdoodle.embed.mongo.distribution.Version;
//import de.flapdoodle.embed.mongo.transitions.Mongod;
//import de.flapdoodle.embed.mongo.transitions.RunningMongodProcess;
//import de.flapdoodle.reverse.TransitionWalker;
//import org.apache.commons.lang3.tuple.Pair;
//import org.onosproject.db.IDatabase;
//import org.onosproject.store.db.impl.MongoDatabaseImpl;
//import org.onosproject.store.mongo.impl.MongodbManager;
//
//import java.util.Objects;
//
public class MongoDBUtil {
//
//    public static final String DB_NAME_ONOS = "onos";
//    public static volatile TransitionWalker.ReachedState<RunningMongodProcess> running;
//
//    private MongoDBUtil() {
//    }
//
//    public static Pair<MongoClient, IDatabase> initDataBase(String uri) {
//        MongoClient mongoClient = MongoClients.create(uri);
//        MongoDatabase mongoDatabase = mongoClient.getDatabase(DB_NAME_ONOS);
//
//        MongodbManager mongodbManager = new MongodbManager();
//        BeanUtil.setValue(mongodbManager, "mongoClient", mongoClient);
//        BeanUtil.setValue(mongodbManager, "mongoDatabase", mongoDatabase);
//
//        MongoDatabaseImpl iDatabase = new MongoDatabaseImpl();
//        BeanUtil.setValue(iDatabase, "mongodbManager", mongodbManager);
//
//        iDatabase.activate();
//        return Pair.of(mongoClient, iDatabase);
//    }
//
//    public static Pair<MongoClient, IDatabase> initVirtualDataBase() {
//        TransitionWalker.ReachedState<RunningMongodProcess> running = startMongoInstance();
//        ServerAddress serverAddress = running.current().getServerAddress();
//        System.out.println("serverAddress = " + serverAddress);
//
//        MongoClient mongoClient = MongoClients.create("mongodb://" + serverAddress);
//        MongoDatabase mongoDatabase = mongoClient.getDatabase(DB_NAME_ONOS);
//
//        MongodbManager mongodbManager = new MongodbManager();
//        BeanUtil.setValue(mongodbManager, "mongoClient", mongoClient);
//        BeanUtil.setValue(mongodbManager, "mongoDatabase", mongoDatabase);
//
//        MongoDatabaseImpl iDatabase = new MongoDatabaseImpl();
//        BeanUtil.setValue(iDatabase, "mongodbManager", mongodbManager);
//
//        iDatabase.activate();
//        return Pair.of(mongoClient, iDatabase);
//    }
//
//    public static void clearVirtualDataBase() {
//        if (Objects.nonNull(running)) {
//            running.close();
//        }
//    }
//
//    private static TransitionWalker.ReachedState<RunningMongodProcess> startMongoInstance() {
//        if (running == null) {
//            synchronized (MongoDBUtil.class) {
//                if (running == null) {
//                    running = Mongod.instance().start(Version.Main.V6_0);
//                }
//            }
//        }
//        return running;
//    }
}
