package com.goodyear.xiot.system.srv.web.frontend.unified;

import com.goodyear.xiot.system.srv.web.frontend.unified.dto.Broker;
import com.goodyear.xiot.system.srv.web.frontend.unified.dto.ConsumerGroup;
import com.goodyear.xiot.system.srv.web.frontend.unified.dto.Topic;
import com.goodyear.xiot.system.srv.web.frontend.unified.dto.TopicOffset;
import com.goodyear.xiot.base.dto.R;
import com.goodyear.xiot.system.srv.web.frontend.unified.dto.Broker;
import com.goodyear.xiot.system.srv.web.frontend.unified.dto.ConsumerGroup;
import com.goodyear.xiot.system.srv.web.frontend.unified.dto.Topic;
import com.goodyear.xiot.system.srv.web.frontend.unified.dto.TopicOffset;
import com.goodyear.xiot.system.srv.web.frontend.unified.dto.server.Server;
import io.swagger.annotations.Api;
import io.swagger.annotations.ApiOperation;
import lombok.extern.slf4j.Slf4j;
import org.apache.kafka.clients.admin.*;
import org.apache.kafka.clients.consumer.ConsumerConfig;
import org.apache.kafka.clients.consumer.KafkaConsumer;
import org.apache.kafka.clients.consumer.OffsetAndMetadata;
import org.apache.kafka.common.Node;
import org.apache.kafka.common.TopicPartition;
import org.apache.kafka.common.TopicPartitionInfo;
import org.apache.kafka.common.serialization.StringDeserializer;
import org.springframework.kafka.core.KafkaAdmin;
import org.springframework.util.CollectionUtils;
import org.springframework.util.StringUtils;
import org.springframework.web.bind.annotation.*;

import javax.annotation.Resource;
import java.util.*;
import java.util.concurrent.ExecutionException;
import java.util.stream.Collectors;

/**
 * @author 余卫青
 * @version 1.0.0
 * @date 2023/12/5 16:29
 **/
@Slf4j
@RestController
@RequestMapping("/system/unified/dataSubscribe")
@Api(tags = "数据订阅控制器")
public class DataSubsController {
    @Resource
    private AdminClient adminClient;
    @Resource
    private KafkaAdmin kafkaAdmin;

    @RequestMapping(value = "/topics", method = RequestMethod.GET)
    @ApiOperation("获取kafka 的所有topic")
    public R<List<Topic>> topics(String name) throws ExecutionException, InterruptedException {
        Set<String> topicNames = topicNames();
        if (StringUtils.hasText(name)) {
            topicNames = topicNames
                    .stream()
                    .filter(topic -> topic.toLowerCase().contains(name.toLowerCase(Locale.ROOT)))
                    .collect(Collectors.toSet());
        }
        return new R<>(topics(topicNames));
    }

    @GetMapping("/{topic}/consumerGroups")
    @ApiOperation("获取指定topic的所有消费者组")
    public R<List<ConsumerGroup>> consumerGroups(@PathVariable String topic) throws ExecutionException, InterruptedException {
        Collection<ConsumerGroupListing> consumerGroupListings = adminClient.listConsumerGroups().all().get();
        List<String> groupIds = consumerGroupListings.stream().map(ConsumerGroupListing::groupId).collect(Collectors.toList());
        Map<String, ConsumerGroupDescription> groups = adminClient.describeConsumerGroups(groupIds).all().get();
        List<ConsumerGroup> consumerGroups = new ArrayList<>();
        for (ConsumerGroupListing consumerGroupListing : consumerGroupListings) {
            String groupId = consumerGroupListing.groupId();
            ConsumerGroupDescription consumerGroupDescription = groups.get(groupId);
            consumerGroupDescription.members()
                    .stream()
                    .map(s -> s.assignment().topicPartitions())
                    .flatMap(Collection::stream)
                    .filter(s -> s.topic().equals(topic))
                    .findAny()
                    .ifPresent(topicPartition -> {
                        ConsumerGroup consumerGroup = new ConsumerGroup();
                        consumerGroup.setGroupId(groupId);
                        consumerGroups.add(consumerGroup);
                    });
        }
        // 统计消费组剩余多少未消费
        try (KafkaConsumer<String, String> kafkaConsumer = createConsumer()) {
            for (ConsumerGroup consumerGroup : consumerGroups) {
                List<TopicOffset> topicOffsetList = getTopicOffsets(topic, consumerGroup.getGroupId(), adminClient, kafkaConsumer);
                long lag = topicOffsetList.stream()
                        .mapToLong(x -> x.getEndOffset() - x.getConsumerOffset())
                        .sum();
                consumerGroup.setLag(lag);
            }
        }

        return new R<>(consumerGroups);
    }

    public KafkaConsumer<String, String> createConsumer() {
        Properties properties = new Properties();
        properties.put(ConsumerConfig.BOOTSTRAP_SERVERS_CONFIG, kafkaAdmin.getConfigurationProperties().get(ConsumerConfig.BOOTSTRAP_SERVERS_CONFIG));
        properties.put(ConsumerConfig.MAX_POLL_RECORDS_CONFIG, "100");
        properties.put(ConsumerConfig.GROUP_ID_CONFIG, "xiot-kafka-map");
        properties.put(ConsumerConfig.AUTO_OFFSET_RESET_CONFIG, "earliest");
        properties.put(ConsumerConfig.ENABLE_AUTO_COMMIT_CONFIG, "true");
        properties.put(ConsumerConfig.ISOLATION_LEVEL_CONFIG, "read_committed");
        return new KafkaConsumer<>(properties, new StringDeserializer(), new StringDeserializer());
    }

    private List<TopicOffset> getTopicOffsets(String topicName, String groupId, AdminClient adminClient, KafkaConsumer<String, String> kafkaConsumer) throws InterruptedException, ExecutionException {
        Map<TopicPartition, OffsetAndMetadata> topicPartitionOffsetAndMetadataMap = adminClient.listConsumerGroupOffsets(groupId)
                .partitionsToOffsetAndMetadata()
                .get();
        Set<TopicPartition> topicPartitions = topicPartitionOffsetAndMetadataMap.keySet();
        Map<TopicPartition, Long> endOffsets = kafkaConsumer.endOffsets(topicPartitions);
        Map<TopicPartition, Long> beginningOffsets = kafkaConsumer.beginningOffsets(topicPartitions);
        List<TopicOffset> topicOffsets = new ArrayList<>();

        topicPartitions.stream()
                .filter(topicPartition -> Objects.equals(topicPartition.topic(), topicName))
                .forEachOrdered(topicPartition -> {
                    int partition = topicPartition.partition();
                    OffsetAndMetadata offsetAndMetadata = topicPartitionOffsetAndMetadataMap.get(topicPartition);
                    Long beginningOffset = beginningOffsets.get(topicPartition);
                    Long endOffset = endOffsets.get(topicPartition);
                    long offset = offsetAndMetadata.offset();

                    TopicOffset topicOffset = new TopicOffset();
                    topicOffset.setGroupId(groupId);
                    topicOffset.setTopic(topicName);
                    topicOffset.setPartition(partition);
                    topicOffset.setConsumerOffset(offset);
                    topicOffset.setBeginningOffset(beginningOffset);
                    topicOffset.setEndOffset(endOffset);
                    topicOffsets.add(topicOffset);
                });
        return topicOffsets;
    }


    public Set<String> topicNames() throws ExecutionException, InterruptedException {
        ListTopicsOptions listTopicsOptions = new ListTopicsOptions();
        listTopicsOptions.timeoutMs(5000);
        listTopicsOptions.listInternal(false);
        ListTopicsResult topics = adminClient.listTopics(listTopicsOptions);
        return topics.names().get();
    }

    public List<Topic> topics(Set<String> topicNames) throws InterruptedException, ExecutionException {
        Map<String, TopicDescription> stringTopicDescriptionMap = adminClient.describeTopics(topicNames).all().get();
        List<Topic> topics = stringTopicDescriptionMap
                .entrySet()
                .stream().map(e -> {
                    Topic topic = new Topic();
                    topic.setName(e.getKey());
                    topic.setPartitionsCount(e.getValue().partitions().size());
                    topic.setTotalLogSize(0L);
                    topic.setReplicaCount(0);
                    List<TopicPartitionInfo> partitions = e.getValue().partitions();
                    if (!CollectionUtils.isEmpty(partitions)) {
                        topic.setReplicaCount(partitions.get(0).replicas().size());
                    }
                    return topic;
                })
                .collect(Collectors.toList());

        List<Integer> brokerIds = brokers(null).stream().map(Broker::getId).collect(Collectors.toList());
        Map<Integer, Map<String, LogDirDescription>> integerMapMap = null;
        try {
            integerMapMap = adminClient.describeLogDirs(brokerIds).allDescriptions().get();
        } catch (InterruptedException | ExecutionException ignored) { // NOSONAR
            for (Topic topic : topics) {
                topic.setTotalLogSize(-1L);
            }
        }

        if (integerMapMap != null) {
            for (Topic topic : topics) {
                for (Map<String, LogDirDescription> descriptionMap : integerMapMap.values()) {
                    for (LogDirDescription logDirDescription : descriptionMap.values()) {
                        Map<TopicPartition, ReplicaInfo> topicPartitionReplicaInfoMap = logDirDescription.replicaInfos();
                        for (Map.Entry<TopicPartition, ReplicaInfo> replicaInfoEntry : topicPartitionReplicaInfoMap.entrySet()) {
                            TopicPartition topicPartition = replicaInfoEntry.getKey();
                            if (!Objects.equals(topic.getName(), topicPartition.topic())) {
                                continue;
                            }
                            ReplicaInfo replicaInfo = replicaInfoEntry.getValue();
                            long size = replicaInfo.size();
                            topic.setTotalLogSize(topic.getTotalLogSize() + size);
                        }
                    }
                }
            }
        }

        return topics;
    }

    public List<Broker> brokers(Set<String> topicNames) throws ExecutionException, InterruptedException {

        DescribeClusterResult describeClusterResult = adminClient.describeCluster();
        Collection<Node> clusterDetails = describeClusterResult.nodes().get();
        List<Broker> brokers = new ArrayList<>(clusterDetails.size());
        for (Node node : clusterDetails) {
            Broker broker = new Broker();
            broker.setId(node.id());
            broker.setHost(node.host());
            broker.setPort(node.port());
            brokers.add(broker);
        }
        if (CollectionUtils.isEmpty(topicNames)) {
            topicNames = adminClient.listTopics().names().get();
        }
        Map<String, TopicDescription> stringTopicDescriptionMap = adminClient.describeTopics(topicNames).all().get();
        for (TopicDescription topicDescription : stringTopicDescriptionMap.values()) {
            List<TopicPartitionInfo> partitions = topicDescription.partitions();
            for (TopicPartitionInfo partitionInfo : partitions) {
                Node leader = partitionInfo.leader();
                for (Broker broker : brokers) {
                    if (leader != null && broker.getId() == leader.id()) {
                        broker.getLeaderPartitions().add(partitionInfo.partition());
                        break;
                    }
                }

                List<Node> replicas = partitionInfo.replicas();
                for (Broker broker : brokers) {
                    for (Node replica : replicas) {
                        if (broker.getId() == replica.id()) {
                            broker.getFollowerPartitions().add(partitionInfo.partition());
                            break;
                        }
                    }
                }
            }
        }

        if (!CollectionUtils.isEmpty(topicNames)) {
            // 使用topic过滤时只展示相关的broker
            brokers = brokers.stream()
                    .filter(broker -> broker.getFollowerPartitions().size() > 0 || broker.getLeaderPartitions().size() > 0)
                    .collect(Collectors.toList());
        }
        return brokers;
    }

}
