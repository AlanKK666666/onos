package nnnmc.seanet.stealth.db;

import nnnmc.seanet.stealth.consts.StealthPropertyConst;
import org.onlab.packet.IpAddress;
import org.onosproject.db.IDatabase;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;

import java.util.HashMap;
import java.util.List;
import java.util.Map;
import nnnmc.seanet.stealth.api.StealthDaoService;

/**
 *
 * 处理设备注册信息的持久化，保证数据库中的数据和当前管理的数据是一致的
 * 存储seaId和ip的解析数据
 *
 * @author liqiang
 * @date 2023/11/22
 * @since SeaCentralCtl 1.4.0
 **/
public class StealthDaoServiceImpl implements StealthDaoService {

    public final Logger log = LoggerFactory.getLogger(getClass());

    private final IDatabase iDataBase;

    public StealthDaoServiceImpl(IDatabase iDataBase){
        this.iDataBase = iDataBase;

    }


    @Override
    public List<StealthDao> queryAll(){
        Map<String, Object> filter = new HashMap<>();
        return StealthDao.listOf(iDataBase.query(StealthPropertyConst.STEALTH_SEAID_IP_INFO,filter));
    }

    @Override
    public StealthDao query(String seaId){
        Map<String, Object> filter = new HashMap<>();
        filter.put(StealthDao.KEY_SEA_ID,seaId);
        List<Map<String, Object>> lists = iDataBase.query(StealthPropertyConst.STEALTH_SEAID_IP_INFO,filter);
        if (lists.isEmpty()){
            return null;
        }
        if (lists.size() != 1){
            log.warn("stealth db error query db:{} by seaId:{} get:{}",
                    StealthPropertyConst.STEALTH_SEAID_IP_INFO,
                    seaId,lists
                    );
            return null;
        }
        return StealthDao.valueOf(lists.get(0));
    }

    @Override
    public void insert(StealthDao obj){
        Map<String, Object> filter = new HashMap<>();
        filter.put(StealthDao.KEY_SEA_ID,obj.getSeaId());
        List<Map<String, Object>> lists = iDataBase.query(StealthPropertyConst.STEALTH_SEAID_IP_INFO,filter);
        if (!lists.isEmpty()){
            log.warn("stealth db error insert db:{} by seaId:{} but query get:{} expect 0 now delete all.",
                    StealthPropertyConst.STEALTH_SEAID_IP_INFO,
                    obj.getSeaId(),lists
            );
            iDataBase.delete(StealthPropertyConst.STEALTH_SEAID_IP_INFO,filter);
        }
        iDataBase.insert(StealthPropertyConst.STEALTH_SEAID_IP_INFO, obj.toMap());
    }

    @Override
    public void delete(String seaId){
        Map<String, Object> filter = new HashMap<>();
        filter.put(StealthDao.KEY_SEA_ID,seaId);
        List<Map<String, Object>> lists = iDataBase.query(StealthPropertyConst.STEALTH_SEAID_IP_INFO,filter);
        if (!lists.isEmpty()){
            log.info("stealth db:{}  delete seaId:{} obj:{} .",
                    StealthPropertyConst.STEALTH_SEAID_IP_INFO,
                    seaId,lists
            );
            iDataBase.delete(StealthPropertyConst.STEALTH_SEAID_IP_INFO,filter);
        }else {
            log.info("stealth db:{}  delete seaId:{}  not exist",
                    StealthPropertyConst.STEALTH_SEAID_IP_INFO,
                    seaId);
        }

    }

    @Override
    public void delete(String seaId,IpAddress ip){
        Map<String, Object> filter = new HashMap<>();
        filter.put(StealthDao.KEY_SEA_ID,seaId);
        List<Map<String, Object>> lists = iDataBase.query(StealthPropertyConst.STEALTH_SEAID_IP_INFO,filter);
        if (!lists.isEmpty()){
            log.info("stealth db:{}  delete seaId:{} ip:{} obj:{} .",
                    StealthPropertyConst.STEALTH_SEAID_IP_INFO,
                    seaId,ip,lists
            );
            StealthDao obj = StealthDao.valueOf(lists.get(0));
            obj.removeIp(ip);
            this.update(obj);
        }else {
            log.info("stealth db:{}  delete seaId:{} ip:{}  not exist",
                    StealthPropertyConst.STEALTH_SEAID_IP_INFO,
                    seaId,ip);
        }

    }

    @Override
    public void update(StealthDao obj){
        Map<String, Object> filter = new HashMap<>();
        filter.put(StealthDao.KEY_SEA_ID,obj.getSeaId());
        List<Map<String, Object>> lists = iDataBase.query(StealthPropertyConst.STEALTH_SEAID_IP_INFO,filter);
        if (lists.isEmpty()) {
            iDataBase.insert(StealthPropertyConst.STEALTH_SEAID_IP_INFO, obj.toMap());
        }else {
            iDataBase.update(StealthPropertyConst.STEALTH_SEAID_IP_INFO, filter, obj.toMap());
        }
    }
}
