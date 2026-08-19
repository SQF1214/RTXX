package com.goodyear.xiot.device.srv.web.es;

import com.fasterxml.jackson.databind.ObjectMapper;
import com.fasterxml.jackson.databind.module.SimpleModule;
import com.goodyear.xiot.device.srv.web.es.dto.ElectricityDataDTO;
import com.goodyear.xiot.device.srv.web.es.dto.ElectricityQueryDTO;
import com.goodyear.xiot.base.dto.R;
import org.elasticsearch.action.search.SearchRequest;
import org.elasticsearch.action.search.SearchResponse;
import org.elasticsearch.action.search.ClearScrollRequest;
import org.elasticsearch.action.search.SearchScrollRequest;
import org.elasticsearch.client.RequestOptions;
import org.elasticsearch.client.RestHighLevelClient;
import org.elasticsearch.core.TimeValue;
import org.elasticsearch.index.query.BoolQueryBuilder;
import org.elasticsearch.index.query.QueryBuilders;
import org.elasticsearch.search.SearchHit;
import org.elasticsearch.search.builder.SearchSourceBuilder;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.RequestBody;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RestController;

import java.io.IOException;
import java.math.BigDecimal;
import java.text.ParseException;
import java.text.SimpleDateFormat;
import java.time.Instant;
import java.time.LocalDateTime;
import java.time.ZoneId;
import java.time.format.DateTimeFormatter;
import java.time.temporal.ChronoUnit;
import java.time.temporal.WeekFields;
import java.util.*;
import java.util.stream.Collectors;

@RestController
@RequestMapping("/electricity-analysis")
public class ElectricityAnalysisController {

    private final RestHighLevelClient esClient;
    private final ObjectMapper objectMapper;
    private static final String ES_INDEX_ELECTRICITY = "device_metrics_electricity";

    @Autowired
    public ElectricityAnalysisController(RestHighLevelClient esClient) {
        this.esClient = esClient;
        this.objectMapper = new ObjectMapper();

        SimpleModule module = new SimpleModule();
        module.addDeserializer(Date.class, new com.fasterxml.jackson.databind.JsonDeserializer<Date>() {
            @Override
            public Date deserialize(com.fasterxml.jackson.core.JsonParser jsonParser, com.fasterxml.jackson.databind.DeserializationContext deserializationContext) throws IOException {
                String dateAsString = jsonParser.getText();
                if (dateAsString == null || dateAsString.isEmpty()) {
                    return null;
                }
                try {
                    return new SimpleDateFormat("yyyy-MM-dd'T'HH:mm:ss.SSSZ").parse(dateAsString);
                } catch (ParseException e1) {
                    try {
                        return new SimpleDateFormat("yyyy-MM-dd'T'HH:mm:ss").parse(dateAsString);
                    } catch (ParseException e2) {
                        try {
                            return Date.from(Instant.parse(dateAsString));
                        } catch (Exception e3) {
                            throw new IOException("无法解析日期: " + dateAsString, e3);
                        }
                    }
                }
            }
        });
        this.objectMapper.registerModule(module);
    }

    @PostMapping("/time")
    public R<Map<String, Object>> getAggregatedElectricityMetrics(@RequestBody ElectricityQueryDTO queryDTO) throws IOException {
        String indexName = queryDTO.getIndex();
        if (indexName == null || indexName.trim().isEmpty()) {
            return new R<>(R.FAIL, "索引名称 (index) 不能为空。", null);
        }
        SearchRequest searchRequest = buildInitialScrollSearchRequest(queryDTO, indexName);
        List<ElectricityDataDTO> processedDataList = parseProcessedData(searchRequest);

        if (processedDataList.isEmpty()) {
            return new R<>(R.SUCCESS, "查询成功，无数据", new HashMap<>());
        }

        Map<String, Object> result = new HashMap<>();
        String aggregationType = queryDTO.getType().toLowerCase();
        switch (aggregationType) {
            case "none":
                result.put("chartData", processedDataList);
                break;
            case "month":
            case "week":
            case "day":
            case "hour":
                Map<String, List<ElectricityDataDTO>> groupedData = processedDataList.stream()
                        .sorted(Comparator.comparing(ElectricityDataDTO::getTimestamp))
                        .collect(Collectors.groupingBy(data -> {
                            LocalDateTime dateTime = LocalDateTime.ofInstant(Instant.ofEpochMilli(data.getTimestamp()), ZoneId.of("Asia/Shanghai"));
                            switch (aggregationType) {
                                case "month":
                                    return dateTime.format(DateTimeFormatter.ofPattern("yyyy-MM"));
                                case "week":
                                    return String.format("%d W%02d",
                                            dateTime.get(WeekFields.ISO.weekBasedYear()),
                                            dateTime.get(WeekFields.ISO.weekOfWeekBasedYear()));
                                case "day":
                                    return dateTime.format(DateTimeFormatter.ofPattern("yyyy-MM-dd"));
                                case "hour":
                                    return dateTime.format(DateTimeFormatter.ofPattern("yyyy-MM-dd HH:00"));
                                default:
                                    return "unknown";
                            }
                        }));

                List<Map<String, Object>> aggregatedResultsList = new ArrayList<>();
                groupedData.entrySet().stream().sorted(Map.Entry.comparingByKey()).forEach(entry -> {
                    // 1. 获取当前组的数据
                    List<ElectricityDataDTO> originalGroup = entry.getValue();
                    // 2. 过滤掉组内值为0的数据
                    List<ElectricityDataDTO> group = originalGroup.stream()
                            .filter(data -> data.getValue().compareTo(BigDecimal.ZERO) != 0)
                            .collect(Collectors.toList());
                    if (group.size() > 1) {
                        ElectricityDataDTO firstData = group.get(0);
                        ElectricityDataDTO lastData = group.get(group.size() - 1);

                        BigDecimal diff = lastData.getValue().subtract(firstData.getValue());

                        if (diff.compareTo(BigDecimal.ZERO) < 0) {
                            diff = BigDecimal.ZERO;
                        }

                        Map<String, Object> dataEntry = new HashMap<>();
                        dataEntry.put("time", entry.getKey());
                        dataEntry.put("value", diff);
                        aggregatedResultsList.add(dataEntry);
                    } else {
                        Map<String, Object> dataEntry = new HashMap<>();
                        dataEntry.put("time", entry.getKey());
                        dataEntry.put("value", BigDecimal.ZERO);
                        aggregatedResultsList.add(dataEntry);
                    }
                });
                result.put("chartData", aggregatedResultsList);
                break;
            case "15min":
                processedDataList.sort(Comparator.comparing(ElectricityDataDTO::getTimestamp));
                List<Map<String, Object>> intervalDataList = new ArrayList<>();
                for (int i = 1; i < processedDataList.size(); i++) {
                    ElectricityDataDTO prevData = processedDataList.get(i - 1);
                    ElectricityDataDTO currData = processedDataList.get(i);

                    // 如果当前读数小于或等于前一个读数，跳过
//                    if (currData.getValue().compareTo(prevData.getValue()) <= 0) {
//                        continue;
//                    }

                    long timeDifference = currData.getTimestamp() - prevData.getTimestamp();

                    // 如果时间差大于0，则进行处理
                    if (timeDifference > 0) {
                        BigDecimal diff;
                        // 增加的判断逻辑：如果时间差大于30分钟，则认为期间没有有效数据，差值为0
                        if (timeDifference > 30 * 60 * 1000) {
                            diff = BigDecimal.ZERO;
                        } else if (prevData.getValue().compareTo(BigDecimal.ZERO) == 0) {
                            diff = BigDecimal.ZERO;
                        } else if (currData.getValue().compareTo(BigDecimal.ZERO) == 0) {
                            diff = BigDecimal.ZERO;
                        } else {
                            diff = currData.getValue().subtract(prevData.getValue());
                            diff = (diff.compareTo(BigDecimal.ZERO) < 0) ? BigDecimal.ZERO : diff;
                        }

                        String timeKey = LocalDateTime.ofInstant(Instant.ofEpochMilli(currData.getTimestamp()), ZoneId.of("Asia/Shanghai"))
                                .format(DateTimeFormatter.ofPattern("yyyy-MM-dd HH:mm:ss"));
                        Map<String, Object> dataEntry = new HashMap<>();
                        dataEntry.put("time", timeKey);
                        dataEntry.put("value", diff);
                        intervalDataList.add(dataEntry);
                    }
                }
                result.put("chartData", intervalDataList);
                break;
            default:
                return new R<>(R.FAIL, "无效的聚合类型 (type)。支持的值为: month, week, day, hour, 15min,none。", null);
        }

        return new R<>(R.SUCCESS, "查询成功", result);
    }

    private SearchRequest buildInitialScrollSearchRequest(ElectricityQueryDTO queryDTO, String indexName) {
        SearchSourceBuilder sourceBuilder = new SearchSourceBuilder();
        sourceBuilder.size(1000);
        sourceBuilder.sort("timestamp");

        BoolQueryBuilder boolQuery = QueryBuilders.boolQuery();

        if (queryDTO.getStartTime() != null && queryDTO.getEndTime() != null) {
            boolQuery.must(QueryBuilders.rangeQuery("timestamp")
                    .gte(queryDTO.getStartTime().getTime())
                    .lte(queryDTO.getEndTime().getTime()));
        }

        if (queryDTO.getMetric() != null && !queryDTO.getMetric().isEmpty()) {
            String metric = queryDTO.getMetric();
            boolQuery.must(QueryBuilders.matchQuery("metric.keyword", metric));

//            // 根据metric的值添加value的过滤条件
//            switch (metric) {
//                case "P-M-4-CA-RAM":
//                    boolQuery.must(QueryBuilders.rangeQuery("value").gt(1000000));
//                    break;
//                case "P-M-4-STEAM-TCUTotal":
//                    boolQuery.must(QueryBuilders.rangeQuery("value").gt(60));
//                    break;
//                default:
//                    // 如果metric不是以上两种，则不添加额外的value过滤条件
//                    break;
//            }
        }
        boolQuery.must(QueryBuilders.existsQuery("value"));
        //   boolQuery.must(QueryBuilders.rangeQuery("value").gt(0));
        sourceBuilder.query(boolQuery);

        SearchRequest searchRequest = new SearchRequest(indexName);
        searchRequest.source(sourceBuilder);
        searchRequest.scroll(TimeValue.timeValueMinutes(1));

        return searchRequest;
    }

    private List<ElectricityDataDTO> parseProcessedData(SearchRequest initialSearchRequest) throws IOException {
        List<ElectricityDataDTO> documents = new ArrayList<>();
        String scrollId = null;

        try {
            SearchResponse searchResponse = esClient.search(initialSearchRequest, RequestOptions.DEFAULT);
            scrollId = searchResponse.getScrollId();

            do {
                for (SearchHit hit : searchResponse.getHits().getHits()) {
                    documents.add(objectMapper.readValue(hit.getSourceAsString(), ElectricityDataDTO.class));
                }

                if (searchResponse.getHits().getHits().length == 0) {
                    break;
                }

                SearchScrollRequest scrollRequest = new SearchScrollRequest(scrollId);
                scrollRequest.scroll(TimeValue.timeValueMinutes(1));

                searchResponse = esClient.scroll(scrollRequest, RequestOptions.DEFAULT);
                scrollId = searchResponse.getScrollId();
            } while (searchResponse.getHits().getHits().length > 0);

        } finally {
            if (scrollId != null) {
                ClearScrollRequest clearScrollRequest = new ClearScrollRequest();
                clearScrollRequest.addScrollId(scrollId);
                esClient.clearScroll(clearScrollRequest, RequestOptions.DEFAULT);
            }
        }
        return documents;
    }
}