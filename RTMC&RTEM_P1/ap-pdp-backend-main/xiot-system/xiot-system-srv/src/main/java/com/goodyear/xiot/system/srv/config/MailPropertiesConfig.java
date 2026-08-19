package com.goodyear.xiot.system.srv.config;

import java.util.Collections;
import java.util.List;
import java.util.Objects;
import java.util.Optional;
import java.util.stream.Collectors;
import lombok.Data;
import org.springframework.boot.context.properties.ConfigurationProperties;
import org.springframework.stereotype.Component;

/**
 * @author TT
 */
@Data
@Component
@ConfigurationProperties(prefix = "alarm-mail")
public class MailPropertiesConfig {
    private List<Group> groups;

    @Data
    public static class Group {
        private String name;
        private List<String> receivers;
    }

    public List<String> getReceiversByGroup(String groupName) {
        if ("ALL".equalsIgnoreCase(groupName)) {
            return groups.stream()
                .filter(Objects::nonNull)
                .flatMap(g -> Optional.ofNullable(g.getReceivers()).orElse(Collections.emptyList()).stream())
                .distinct()
                .collect(Collectors.toList());
        }

        return groups.stream()
            .filter(g -> g != null && g.getName().equalsIgnoreCase(groupName))
            .findFirst()
            .map(g -> Optional.ofNullable(g.getReceivers()).orElse(Collections.emptyList()))
            .orElse(Collections.emptyList());
    }
}