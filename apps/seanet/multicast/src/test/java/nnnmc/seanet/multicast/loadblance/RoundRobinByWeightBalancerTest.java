package nnnmc.seanet.multicast.loadblance;

import nnnmc.seanet.multicast.bean.AppConfig;
import nnnmc.seanet.multicast.bean.DeviceNodeInfo;
import nnnmc.seanet.multicast.bean.WeightedNode;
import nnnmc.seanet.multicast.tool.BeanTools;
import org.junit.Test;
import org.onosproject.net.DeviceId;
import org.onosproject.pof.controller.Dpid;

import java.util.ArrayList;
import java.util.HashMap;
import java.util.List;
import java.util.Map;
import java.util.Objects;
import java.util.Random;
import java.util.concurrent.atomic.AtomicInteger;

import static org.junit.Assert.*;

public class RoundRobinByWeightBalancerTest {

    @Test
    public void test_chooseNode() {
        LoadBalancer<WeightedNode> loadBalancer = new RoundRobinByWeightBalancer();

        Map<AppConfig.LoadLevel, List<DeviceId>> levelDeviceIdMap = new HashMap<>();
        List<DeviceId> deviceIds = new ArrayList<>();

        int totalDeviceNum = 4;
        initNode(loadBalancer, totalDeviceNum, levelDeviceIdMap, deviceIds);

        List<DeviceId> resultDeviceIds = getSelectDevices(deviceIds);

        printNodeInfos(loadBalancer);

        Map<DeviceId, AtomicInteger> selectedMap = new HashMap<>();
        AppConfig.LoadLevel needLoadLevel = AppConfig.LoadLevel.INDIRECT;
        int matchNum = getMatchDeviceNUm(levelDeviceIdMap, resultDeviceIds, needLoadLevel);
        int selectNum = 200;
        for (int i = 0; i < selectNum; i++) {
            WeightedNode result = chooseNode(loadBalancer, resultDeviceIds, needLoadLevel);

            printNodeInfos(loadBalancer, Objects.isNull(result) ? null : result.getNode().getDeviceId());

            // printNodeInfos(loadBalancer);
            if (matchNum > 0) {
                assertNotNull(result);
                assertTrue(needLoadLevel.compareTo(result.getNode().getLoadLevel()) >= 0);

                DeviceId deviceId = result.getNode().getDeviceId();
                assertTrue(resultDeviceIds.contains(deviceId));

                selectedMap.computeIfAbsent(deviceId, key -> new AtomicInteger()).incrementAndGet();
            } else {
                assertNull(result);
            }
        }

        if (matchNum > 0) {
            System.out.printf("matchNum:%s, selectNum:%s\r\n", matchNum, selectNum);
            int expectNum = Math.min(selectNum, matchNum);
            assertEquals(expectNum, selectedMap.size());

            selectedMap.forEach((deviceId, num) -> {
                System.out.printf("%s \t %s\r\n", deviceId, num.get());
            });
        }
    }

    @Test
    public void test_chooseNode_and_update_weight() {
        LoadBalancer<WeightedNode> loadBalancer = new RoundRobinByWeightBalancer();

        Map<AppConfig.LoadLevel, List<DeviceId>> levelDeviceIdMap = new HashMap<>();
        List<DeviceId> deviceIds = new ArrayList<>();

        int totalDeviceNum = 4;
        initNode(loadBalancer, totalDeviceNum, levelDeviceIdMap, deviceIds);

        List<DeviceId> resultDeviceIds = getSelectDevices(deviceIds);

        printNodeInfos(loadBalancer);

        Map<DeviceId, AtomicInteger> selectedMap = new HashMap<>();
        AppConfig.LoadLevel needLoadLevel = AppConfig.LoadLevel.INDIRECT;
        int matchNum = getMatchDeviceNUm(levelDeviceIdMap, resultDeviceIds, needLoadLevel);
        int selectNum = 200;
        Random random = new Random();
        for (int i = 0; i < selectNum; i++) {
            WeightedNode result = chooseNode(loadBalancer, resultDeviceIds, needLoadLevel);

            // printNodeInfos(loadBalancer, Objects.isNull(result) ? null : result.getNode().getDeviceId());
            matchNum = getMatchDeviceNUm(levelDeviceIdMap, resultDeviceIds, needLoadLevel);
            // System.out.println("matchNum = " + matchNum);
            // printNodeInfos(loadBalancer);
            if (matchNum > 0) {
                assertNotNull(result);
                assertTrue(needLoadLevel.compareTo(result.getNode().getLoadLevel()) >= 0);

                DeviceId deviceId = result.getNode().getDeviceId();
                assertTrue(resultDeviceIds.contains(deviceId));

                selectedMap.computeIfAbsent(deviceId, key -> new AtomicInteger()).incrementAndGet();
            } else {
                assertNull(result);
            }

            // update loadRate
            if (Objects.nonNull(result) && i % 8 == 0) {
                int i1 = 1 - random.nextInt(3);
                float oriRate = result.getNode().getUpBandwidthLoadRate();
                float addRate = i1 * random.nextFloat();
                float newRate = oriRate + addRate;
                System.out.printf("oriRate:%s, addRate:%s, now:%s \r\n", oriRate, addRate, newRate);
                DeviceNodeInfo newNode = DeviceNodeInfo.infoBuilder()
                        .deviceId(result.getNode().getDeviceId())
                        .ip6Address(result.getNode().getIp6Address())
                        .province(result.getNode().getProvince())
                        .upBandwidthLoadRate(newRate)
                        .build();
                if (!Objects.equals(newNode.getLoadLevel(), result.getNode().getLoadLevel())) {
                    updateLoadLevel(levelDeviceIdMap, result.getNode().getDeviceId(), newNode.getLoadLevel(), result.getNode().getLoadLevel());
                }
                loadBalancer.addNode(new WeightedNode(newNode));
            }
        }

        System.out.printf("matchNum:%s, selectNum:%s\r\n", matchNum, selectNum);
        int expectNum = Math.min(selectNum, matchNum);

        selectedMap.forEach((deviceId, num) -> {
            System.out.printf("%s \t %s\r\n", deviceId, num.get());
        });
    }

    private void updateLoadLevel(Map<AppConfig.LoadLevel, List<DeviceId>> levelDeviceIdMap, DeviceId deviceId, AppConfig.LoadLevel newLoadLevel, AppConfig.LoadLevel oldLoadLevel) {
        levelDeviceIdMap.getOrDefault(oldLoadLevel, new ArrayList<>()).remove(deviceId);
        levelDeviceIdMap.computeIfAbsent(newLoadLevel, key -> new ArrayList<>()).add(deviceId);
    }

    private WeightedNode chooseNode(LoadBalancer<WeightedNode> loadBalancer, List<DeviceId> resultDeviceIds, AppConfig.LoadLevel needLoadLevel) {
        return loadBalancer.chooseNode(weightedNode -> {
            DeviceNodeInfo node = weightedNode.getNode();
            return resultDeviceIds.contains(node.getDeviceId()) && node.getLoadLevel().isLighterThan(needLoadLevel);
        }).orElse(null);
    }

    private void initNode(LoadBalancer<WeightedNode> loadBalancer, int num, Map<AppConfig.LoadLevel, List<DeviceId>> levelDeviceIdMap, List<DeviceId> deviceIds) {
        Random random = new Random();
        for (int i = 30; i < 30 + num; i++) {
            DeviceId deviceId = DeviceId.deviceId(Dpid.uri(i));

            Float directMaxLoad = BeanTools.getValue(AppConfig.class, "directMaxLoad", Float.class);
            Float indirectMaxLoad = BeanTools.getValue(AppConfig.class, "indirectMaxLoad", Float.class);

            float loadRate = random.nextFloat();
            AppConfig.LoadLevel loadLevel = AppConfig.getLoadLevel(loadRate);

            DeviceNodeInfo newNode = DeviceNodeInfo.infoBuilder()
                    .deviceId(deviceId)
                    .upBandwidthLoadRate(loadRate)
                    .build();
            loadBalancer.addNode(new WeightedNode(newNode));

            deviceIds.add(deviceId);
            levelDeviceIdMap.computeIfAbsent(loadLevel, key -> new ArrayList<>())
                    .add(deviceId);
        }
    }

    private static int getMatchDeviceNUm(Map<AppConfig.LoadLevel, List<DeviceId>> levelDeviceIdMap, List<DeviceId> resultDeviceIds, AppConfig.LoadLevel needLoadLevel) {
        AtomicInteger levelNum = new AtomicInteger();
        levelDeviceIdMap.forEach((level, devices) -> {
            if (needLoadLevel.compareTo(level) < 0) {
                return;
            }
            for (DeviceId deviceId : devices) {
                if (resultDeviceIds.contains(deviceId)) {
                    levelNum.incrementAndGet();
                }
            }
        });
        return levelNum.get();
    }

    private static List<DeviceId> getSelectDevices(List<DeviceId> deviceIds) {
        List<DeviceId> resultDeviceIds = new ArrayList<>();
        for (int i = 0; i < deviceIds.size(); i++) {
            if (i % 1 == 0) {
                resultDeviceIds.add(deviceIds.get(i));
            }
        }
        return resultDeviceIds;
    }

    private void printNodeInfos(LoadBalancer<WeightedNode> loadBalancer) {
        for (WeightedNode weightedNode : loadBalancer.getAllNodes()) {
            DeviceNodeInfo node = weightedNode.getNode();
            DeviceId deviceId = node.getDeviceId();
            float loadRate = node.getUpBandwidthLoadRate();
            AppConfig.LoadLevel loadLevel = node.getLoadLevel();

            int currentWeight = weightedNode.getCurrentWeight();

            System.out.printf("%s loadRate:%s \t %s \t weight:%s \r\n", deviceId, loadRate, loadLevel, currentWeight);
        }
        System.out.println("==========================");
    }

    private void printNodeInfos(LoadBalancer<WeightedNode> loadBalancer, DeviceId deviceId) {
        if (Objects.isNull(deviceId)) {
            return;
        }
        System.out.println("choose::::::::::::::::::::::::::::::::");
        for (WeightedNode weightedNode : loadBalancer.getAllNodes()) {
            if (!Objects.equals(deviceId, weightedNode.getNode().getDeviceId())) {
                continue;
            }
            DeviceNodeInfo node = weightedNode.getNode();
            float loadRate = node.getUpBandwidthLoadRate();
            AppConfig.LoadLevel loadLevel = node.getLoadLevel();

            int effectiveWeight = weightedNode.getEffectiveWeight();
            int currentWeight = weightedNode.getCurrentWeight();

            System.out.printf("%s loadRate:%s %s weight:%s currentWeight:%s\r\n", deviceId, loadRate, loadLevel, effectiveWeight, currentWeight);
        }
        System.out.println("==========================");
    }
}