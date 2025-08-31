package nnnmc.seanet.mobility3.hashmap;

import nnnmc.seanet.mobility3.utils.HashUtils;
import nnnmc.seanet.mobility3.utils.StringUtils;
import nnnmc.seanet.mobility3.utils.Utils;

import java.util.ArrayList;
import java.util.Iterator;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;

public class HashMap {
    private final Logger log = LoggerFactory.getLogger(getClass());
    private int table_size;//哈希表总容量大小
    private int used_size;//哈希表已使用大小
    private ArrayList<HashMapEntry> entries;//哈希表的存储单元
    private long timeout;//哈希表中元素超时时长
    private int DEBUG = 0;
    private int INFO = 1;
    private int ERR = 2;
    private int MAP_ERR = -1;
    private int MAP_FULL = -2;
    private int MEM_ERR = -3;
    private int CAPACITY_ERR = -4;
    private int MAX_CHAIN_LENGTH = 8; //不同key发生冲突时，最大线性探测次数
    private int MAX_ENTRY_LIST_SIZE = 10000;//一个UE端EID最多对应多少个对端By

    //map初始化
    public HashMap(int tablesize,long timeout){
        this.table_size = tablesize;
        this.timeout = timeout;
        this.used_size = 0;
        entries = new ArrayList<HashMapEntry>();
        if(entries==null) {
            log.debug("Mobility HashMap  malloc size={} failed",tablesize);
        }
        for(int i=0;i<tablesize;i++){
            HashMapEntry entry = new HashMapEntry();
            entries.add(entry);
        }
    }

    public int tablesize(){
        return table_size;
    }

    //给指定key在hash表中找到一个可以存放的位置
    private int hashmap_hash(byte[]key,int key_len) {
        int i;
        /* If full, return immediately */
        if (used_size >= (table_size / 2))
            return MAP_FULL;
        /* Find the best index */
        int curr = HashUtils.hashmap_hash_crc32(this, key,key_len);
        /* Linear probing */
        for(i = 0; i < MAX_CHAIN_LENGTH; i++){
            HashMapEntry entry = entries.get(curr);
            if (entry.in_use == 0)//如果没有被占用，就表示找到这个位置
                return curr;
            //如果被占用，检查key是否相同，如果相同，就还是占用这个位置，只是把数据加在链表后面。
            if (entry.in_use == 1 && (Utils.mob_memcmp(entry.key, key,key_len) == 0))
                return curr;
            //否则向后探测一个新位置，最多探测MAX_CHAIN_LENGTH次。
            curr = (curr + 1) % table_size;
        }

        return MAP_FULL;
    }

    //添加指定key的data到hash表中
    public int put(byte[] key, int key_len,HashMapData data){
        int ret;
        if(data==null){
            log.debug("Mobility HashMap  put data is NULL");
            return MAP_ERR;
        }
        /* Find a place to put our value */
        int index = hashmap_hash(key,key_len);
        if(index == MAP_FULL) { //hash表满了
            log.debug("Mobility HashMap  is full");
            return MAP_FULL;
        }
        HashMapEntry entry = entries.get(index);
        if (entry.in_use == 0) { //第一次使用，先分配内存
            entry.entry_list = new ArrayList<HashMapData>();
            if(entry.entry_list==null){
                log.debug("Mobility HashMap put data malloc is NULL");
                return MEM_ERR;
            }
            boolean res = entry.entry_list.add(data);
            if(!res){
                log.debug("Mobility HashMap put data to entrylist failed");
                return MEM_ERR;
            }
            entry.key = new byte[key_len];
            System.arraycopy(key,0,entry.key,0,key_len);
            entry.key_len = key_len;
            entry.in_use = 1;
            entry.entry_size = 1;
            used_size++;
            log.debug("Mobility HashMap [NEW NODE]  index={},table used_size={},entry_size={}",index,used_size,entries.get(index).entry_size);
        }else if (entry.in_use == 1){
            if(entry.entry_size > MAX_ENTRY_LIST_SIZE){ //超过链表最大长度，不能再添加了            
                log.debug("Mobility HashMap ERR  index={},entry list in_use={} > (MAX_ENTRY_LIST_SIZE {}),ignore this node",index,entries.get(index).in_use,entries.get(index).entry_size,MAX_ENTRY_LIST_SIZE);
                return CAPACITY_ERR;
            }
            if(entry.entry_list!=null)
            {
                int is_exist = 0;
                for(int j=0;j<entry.entry_list.size();j++){
                    HashMapData hmdata = entry.entry_list.get(j);
                    if(Utils.mob_memcmp(hmdata.dsteid,data.dsteid, key_len)==0){ //表项已经存在，更新数据信息
                        is_exist = 1;
                        log.debug("Mobility HashMap this node is is_exist,maybe update info");
                        if(Utils.mob_memcmp(hmdata.dstna,data.dstna, 16)!=0){
                            //update dst na and timestamp
                            System.arraycopy(data.dstna,0,hmdata.dstna,0,16);
                            hmdata.has_expire_time = data.has_expire_time;
                            hmdata.creation_time = data.creation_time;
                            log.debug("Mobility HashMap update this node na and timestamp");
                        }
                        break;
                    }
                }
                if(is_exist == 0){
                    boolean res = entry.entry_list.add(data); //添加到链表结尾
                    if(!res){
                        log.debug("Mobility HashMap ERR 000 put data to entrylist failed");
                        return MEM_ERR;
                    }
                    entry.entry_size++;
                    log.debug("Mobility HashMap [LIST ADD] put data table index:{},table used_size={},entry_size={}",index,used_size,entries.get(index).entry_size);
                }
            }
        }
        return 0;
    }


    /*
     * Return the key-value pair represented by a key in the map
     */
    //获取指定key的HashMapEntry
    public HashMapEntry get_entry(byte[] key,int key_len) {
        int i;
        /* Find data location */
        int curr = HashUtils.hashmap_hash_crc32(this,key,key_len);

        /* Linear probing, if necessary */
        for(i = 0; i < MAX_CHAIN_LENGTH; i++) {
            HashMapEntry entry = entries.get(curr);
            if (entry.in_use == 1) {
                if (Utils.mob_memcmp(entry.key, key,key_len) == 0)
                    return entry;
            }

            curr = (curr + 1) % table_size;
        }
        /* Not found */
        return null;
    }

    //删除指定key的条目
    public int del(byte[] key, int key_len)
    {
        int delcount = 0;
        HashMapEntry entry = get_entry(key,key_len);
        if(entry!=null&&entry.entry_list!=null){
            Iterator<HashMapData> iterator = entry.entry_list.iterator();
            while (iterator.hasNext()) {
                HashMapData hmdata = iterator.next();
                if(Utils.mob_memcmp(hmdata.srceid,key, key_len)==0) {
                    log.debug("Mobility HashMap [Del NODE] node eid={}",StringUtils.bytesToHexString(hmdata.srceid));
                    //Utils.loginfo(DEBUG,  "[Del NODE] node:"+hmdata+"\n");
                    iterator.remove();//使用迭代器的删除方法删除
                    entry.entry_size--;
                    delcount++;
                    log.debug("Mobility HashMap [Del NODE] update entry_size ={}",entry.entry_size);
                    //Utils.loginfo(DEBUG, "[Del NODE] update entry_size = "+entry.entry_size+"\n");
                    if(entry.entry_size<=0){
                        entry.in_use = 0;
                        used_size--;
                        log.debug("Mobility HashMap [Del NODE] update  table used_size ={}",used_size);
                        //Utils.loginfo(DEBUG, "[Del NODE] update table used_size = "+used_size+"\n");
                    }
                }
            }
        }
        else{
            log.debug("Mobility HashMap [Del NODE] -->hashmap_get_entry is null");
            //Utils.loginfo(DEBUG, "[Del NODE] -->hashmap_get_entry is null\n");
            return -1;
        }
        log.debug("Mobility HashMap [Del NODE] delcount ={}",delcount);
        //Utils.loginfo(DEBUG, "[Del NODE] delcount = "+delcount+"\n");
        if(delcount>0)
            return 0;
        else
            return -1;
    }

    //删除指定key的条目
    public int del(byte[] key, byte[] dsteid,int key_len)
    {
        int delcount = 0;
        HashMapEntry entry = get_entry(key,key_len);
        if(entry!=null&&entry.entry_list!=null){
            Iterator<HashMapData> iterator = entry.entry_list.iterator();
            while (iterator.hasNext()) {
                HashMapData hmdata = iterator.next();
                if(Utils.mob_memcmp(hmdata.srceid,key, key_len)==0 && Utils.mob_memcmp(hmdata.dsteid,dsteid, 20)==0) {
                    log.debug("Mobility HashMap [Del NODE] node srceid={} dsteid={}",StringUtils.bytesToHexString(hmdata.srceid)
                        ,StringUtils.bytesToHexString(hmdata.dsteid));
                    iterator.remove();//使用迭代器的删除方法删除
                    entry.entry_size--;
                    delcount++;
                    log.debug("Mobility HashMap [Del NODE] update entry_size ={}",entry.entry_size);
                    if(entry.entry_size<=0){
                        entry.in_use = 0;
                        used_size--;
                        log.debug("Mobility HashMap [Del NODE] update  table used_size ={}",used_size);
                    }
                }
            }
        }
        else{
            log.debug("Mobility HashMap [Del NODE] -->hashmap_get_entry is null");
            return -1;
        }
        log.debug("Mobility HashMap [Del NODE] delcount ={}",delcount);
        if(delcount>0)
            return 0;
        else
            return -1;
    }

    //计算指定key的条目数
    public int count(byte[] key, int key_len){
        int count = 0;
        HashMapEntry entry = get_entry(key,key_len);
        if(entry!=null){
            count = entry.entry_size;
        }
        return count;
    }

    public HashMapEntry lookup(byte[] key, int key_len){
        HashMapEntry entry = get_entry(key,key_len);
        return entry;
    }

    //打印HashMapData
    private void print_hashmap_node(HashMapData data)
    {
        //Utils.loginfo(DEBUG, "srceid:"+ StringUtils.bytesToHexString(data.srceid)+"\n");
        //Utils.loginfo(DEBUG,  "dsteid:"+ StringUtils.bytesToHexString(data.dsteid)+"\n");
        //Utils.loginfo(DEBUG, "dstna :"+StringUtils.bytesToHexString(data.dstna)+"\n");
       // Utils.loginfo(DEBUG, "creation_time:"+data.creation_time+"\n");
        //Utils.loginfo(DEBUG, "has_expire_time:"+data.has_expire_time+"\n");
    }

    //打印HashMapEntry
    private void print_entry_list(int index,HashMapEntry entry)
    {
        int j = 0;
        //Utils.loginfo(DEBUG, "print start, entry["+index+"] ,entry_size = "+entry.entry_size+"\n");
        if(entry!=null&&entry.entry_list!=null){
            for(int i=0;i<entry.entry_list.size();i++) {
                HashMapData data = entry.entry_list.get(i);
                //Utils.loginfo(DEBUG, "entry["+index+"]->list["+i+"]:node="+data+"\n");
                print_hashmap_node(data);
                j++;
            }
        }
        //Utils.loginfo(DEBUG, "print entry["+index+"]  end\n");
    }

    //释放HashMapEntry的资源
    private void free_hashmap_entry(HashMapEntry entry)
    {
        if(entry!= null&&entry.entry_list!=null){
            Iterator<HashMapData> iterator = entry.entry_list.iterator();
            while (iterator.hasNext()) {
                HashMapData data = iterator.next();
                iterator.remove();
            }
            log.debug("Mobility HashMap remove entry eid={}",StringUtils.bytesToHexString(entry.key));
            //Utils.loginfo(DEBUG, " remove entry = "+entry+"\n");
        }
    }

    //释放hash表的所有资源
    public void release(){
        int i;
        if (entries!=null) {
            Iterator<HashMapEntry> iterator = entries.iterator();
            while (iterator.hasNext()) {
                HashMapEntry entry = iterator.next();
                if (entry.in_use == 1)
                    free_hashmap_entry(entry);
                else
                    iterator.remove();
            }
        }
    }

    //打印hash表
    public void print_hashmap_table(){
        int i;
        if (used_size <= 0) {
            log.debug("Mobility HashMap table is null");
            //Utils.loginfo(DEBUG, "hashmap table is null\n");
            return;
        }
        log.debug("Mobility HashMap table_size={},used_size ={}",table_size,used_size);
        //Utils.loginfo(DEBUG, "print_hashmap_table begin\n");
        //Utils.loginfo(DEBUG, "table_size = "+table_size+",used_size = "+used_size+"\n");
        /* Linear probing */
        for(i = 0; i < table_size; i++) {
            HashMapEntry entry = entries.get(i);
            if (entry.in_use == 1) {
                print_entry_list(i,entry);
            }
        }
        log.debug("Mobility HashMap print_hashmap_table end");
        //Utils.loginfo(DEBUG, "print_hashmap_table end\n\n");
    }

    //这个接口应该在线程中被循环调用
    public void checktimeout()
    {
        if (used_size <= 0) {
            return;
        }
        Iterator<HashMapEntry> iterator = entries.iterator();
        while (iterator.hasNext()) {
            HashMapEntry entry = iterator.next();
            if (entry.in_use == 1&&entry.entry_list!=null){
                Iterator<HashMapData> iter2 = entry.entry_list.iterator();
                while (iter2.hasNext()) {
                    HashMapData hmdata = iter2.next();
                    long currenttime = System.currentTimeMillis();
                    if(currenttime-hmdata.creation_time>timeout){ //超时表项，把HashMapData数据清掉，但是entry的内存不释放。
                        hmdata.has_expire_time = 1;
                        log.debug("Mobility HashMap [TIMEOUT Del NODE] currenttime ={}",currenttime);
                        //Utils.loginfo(DEBUG,"[TIMEOUT Del NODE] currenttime = "+currenttime/*+",delete node:"+hmdata*/+"\n");
                        print_hashmap_node(hmdata);
                        iter2.remove();//使用迭代器的删除方法删除，这样删除才正确
                        entry.entry_size--;
                        log.debug("Mobility HashMap [TIMEOUT Del NODE] entry_size ={}",entry.entry_size);
                        //Utils.loginfo(DEBUG, "[TIMEOUT Del NODE] entry_size = "+entry.entry_size+"\n");
                        if(entry.entry_size<=0){
                            entry.in_use = 0;
                            used_size--;
                            log.debug("Mobility HashMap ------->update table used_size ={},entry.in_use ={}",used_size,entry.in_use);
                            //Utils.loginfo(DEBUG,"------->update table used_size = "+used_size+",entry.in_use = "+entry.in_use+"\n");
                        }
                    }
                }
            }
        }
    }

}
