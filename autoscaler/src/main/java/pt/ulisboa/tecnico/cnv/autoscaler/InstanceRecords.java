package pt.ulisboa.tecnico.cnv.autoscaler;

import java.util.Map;
import java.util.concurrent.ConcurrentHashMap;


public class InstanceRecords {
    private static final ConcurrentHashMap<String, InstanceRecord> ips = new ConcurrentHashMap<>();

    public static Map<String, InstanceRecord> getInstanceIpMap() {
        return ips;
    }

    public static void updateCost(String ip, double cost) {
        InstanceRecord record = ips.get(ip);
        if (record != null) {
            record.setCost(cost);
        }
    }

    public static InstanceRecord getInstanceByID(String id) {
        for (Map.Entry<String, InstanceRecord> entry : ips.entrySet()) {
            if (entry.getValue().getID().equals(id)) {
                return entry.getValue();
            }
        }
        return null;
    }

    public static InstanceRecord getInstanceByIP(String ip) {
        return ips.get(ip);
    }

    public static void addRecord(String ip, String id) {
        ips.put(ip, new InstanceRecord(id));
    }

    public static void removeByID(String id) {
        ips.entrySet().removeIf(entry -> entry.getValue().getID().equals(id));
    }

} 
