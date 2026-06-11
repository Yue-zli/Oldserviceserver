package studio.ilocation.edu.oldserviceserver.service;

import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.stereotype.Service;
import studio.ilocation.edu.oldserviceserver.dao.ElderlyDao;
import studio.ilocation.edu.oldserviceserver.dao.ServiceOrderDao;
import studio.ilocation.edu.oldserviceserver.entity.ServiceOrder;
import studio.ilocation.edu.oldserviceserver.entity.StatResultObject;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import java.util.ArrayList;
import java.util.HashMap;
import java.util.List;
import java.util.Map;

@Service
public class StatServiceImpl implements StatService {

    private static final Logger logger = LoggerFactory.getLogger(StatServiceImpl.class);

    @Autowired
    private ElderlyDao elderlyDao;

    @Autowired
    private ServiceOrderDao serviceOrderDao;

    @Override
    public List<StatResultObject> statByAge(String breaks) {
        List<StatResultObject> resultList = new ArrayList<>();
        if (breaks == null || breaks.isEmpty()) return resultList;
        String[] breakArray = breaks.split(",");
        int[] ageBreaks = new int[breakArray.length];
        for (int i = 0; i < breakArray.length; i++) {
            ageBreaks[i] = Integer.parseInt(breakArray[i].trim());
        }
        for (int i = 0; i <= ageBreaks.length; i++) {
            int minAge, maxAge;
            String ageRangeName;
            if (i == 0) {
                minAge = 0; maxAge = ageBreaks[i];
                ageRangeName = "0-" + (maxAge - 1) + "岁";
            } else if (i == ageBreaks.length) {
                minAge = ageBreaks[i - 1]; maxAge = 200;
                ageRangeName = minAge + "岁及以上";
            } else {
                minAge = ageBreaks[i - 1]; maxAge = ageBreaks[i];
                ageRangeName = minAge + "-" + (maxAge - 1) + "岁";
            }
            int count = elderlyDao.queryByAgeRange(minAge, maxAge);
            resultList.add(new StatResultObject(ageRangeName, count));
        }
        return resultList;
    }

    @Override
    public List<StatResultObject> statByGender() {
        List<StatResultObject> resultList = new ArrayList<>();
        resultList.add(new StatResultObject("男性", elderlyDao.queryByGender("男")));
        resultList.add(new StatResultObject("女性", elderlyDao.queryByGender("女")));
        return resultList;
    }

    /**
     * 核心修复：后端服务类型名称映射
     */
@Override
    public List<StatResultObject> statByServiceType() {
        List<StatResultObject> resultList = new ArrayList<>();
        List<Map<String, Object>> daoResult = serviceOrderDao.queryByServiceType();

        if (daoResult == null) return resultList;

        for (Map<String, Object> map : daoResult) {
            // 1. 从 SQL 别名 "name" 获取 service_type 值
            Object typeObj = map.get("name");
            if (typeObj == null) typeObj = "0";

            // 2. 将 Object 安全转为 int（处理数据库的 varchar 格式）
            int serviceType = 0;
            try {
                serviceType = Integer.parseInt(typeObj.toString().trim());
            } catch (Exception e) {
                logger.error("解析 serviceType 出错: " + typeObj);
            }

            // 3. 从 SQL 别名 "value" 获取 count
            Object countObj = map.getOrDefault("value", 0);
            int count = (countObj instanceof Number) ? ((Number) countObj).intValue() : 0;

            // 4. 精准映射中文名称
            String serviceTypeName;
            switch (serviceType) {
                case 1: serviceTypeName = "陪护服务"; break;
                case 2: serviceTypeName = "送餐服务"; break;
                case 3: serviceTypeName = "清洁服务"; break;
                case 4: serviceTypeName = "心理疏导"; break;
                default: serviceTypeName = "基础照护"; break;
            }
            resultList.add(new StatResultObject(serviceTypeName, count));
        }
        return resultList;
    }
    @Override
    public List<StatResultObject> statByPublishTime(String timeType, String startTime, String endTime) {
        List<StatResultObject> resultList = new ArrayList<>();
        
        // 1. 确保 timeType 为小写，防止匹配失败
        String cleanType = (timeType == null) ? "day" : timeType.toLowerCase().trim();

        // 2. 将参数放入 Map 传给 DAO
        // 注意：MyBatis 的 XML 会根据这个 Map 里的 key 进行判断
        Map<String, Object> queryMap = new HashMap<>();
        queryMap.put("timeType", cleanType);
        queryMap.put("startTime", startTime);
        queryMap.put("endTime", endTime);

        // 调用 DAO (确保你的 Dao 接口定义的参数类型是 Map<String, Object>)
        List<Map<String, Object>> daoResult = serviceOrderDao.queryByPublishTime(queryMap);
        
        if (daoResult != null) {
            for (Map<String, Object> map : daoResult) {
                // PostgreSQL 别名处理：我们在 XML 中指定了 AS "publishTime"
                Object timeObj = map.get("publishTime"); 
                if (timeObj == null) timeObj = map.get("publishtime"); // 兜底兼容小写
                
                String publishTimeLabel = (timeObj == null) ? "未填写" : timeObj.toString();
                
                // PostgreSQL 统计结果一般是 Long，通过 Number 安全转为 int
                Object countObj = map.getOrDefault("count", 0);
                int countNum = (countObj instanceof Number) ? ((Number) countObj).intValue() : 0;
                
                resultList.add(new StatResultObject(publishTimeLabel, countNum));
            }
        }
        return resultList;
    }

    @Override
    public ServiceOrder getServiceOrderById(Integer id) {
        return id == null || id <= 0 ? null : serviceOrderDao.getServiceOrderById(id);
    }

    @Override
    public List<ServiceOrder> listOrderByElderlyId(Integer elderlyId) {
        return elderlyId == null || elderlyId <= 0 ? new ArrayList<>() : serviceOrderDao.listOrderByElderlyId(elderlyId);
    }

    @Override
    public List<ServiceOrder> listAllOrders() {
        try {
            return serviceOrderDao.listAll();
        } catch (Exception e) {
            logger.error("listAllOrders failed", e);
            return new ArrayList<>();
        }
    }
}