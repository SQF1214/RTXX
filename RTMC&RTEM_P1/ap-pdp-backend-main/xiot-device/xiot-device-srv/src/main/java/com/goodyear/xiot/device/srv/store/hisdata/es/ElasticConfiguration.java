package com.goodyear.xiot.device.srv.store.hisdata.es;

import org.apache.http.HttpHost;
import org.apache.http.auth.AuthScope;
import org.apache.http.auth.Credentials;
import org.apache.http.auth.UsernamePasswordCredentials;
import org.apache.http.client.config.RequestConfig;
import org.apache.http.impl.client.BasicCredentialsProvider;
import org.apache.http.impl.nio.client.HttpAsyncClientBuilder;
import org.elasticsearch.client.RestClient;
import org.elasticsearch.client.RestClientBuilder;
import org.springframework.beans.factory.ObjectProvider;
import org.springframework.boot.autoconfigure.elasticsearch.ElasticsearchRestClientProperties;
import org.springframework.boot.autoconfigure.elasticsearch.RestClientBuilderCustomizer;
import org.springframework.boot.context.properties.PropertyMapper;
import org.springframework.context.annotation.Bean;
import org.springframework.context.annotation.Configuration;
import org.springframework.util.StringUtils;

import java.net.URI;
import java.net.URISyntaxException;
import java.time.Duration;
import java.util.concurrent.TimeUnit;

/**
 * @author 余卫青
 * @version 1.0.0
 * @date 2023/3/17 10:17
 **/
@Configuration
public class ElasticConfiguration {
    @Bean
    RestClientBuilderCustomizer defaultRestClientBuilderCustomizer(ElasticsearchRestClientProperties properties) {
        return new MyRestClientBuilderCustomizer(properties);
    }

    @Bean
    RestClientBuilder elasticsearchRestClientBuilder(ElasticsearchRestClientProperties properties,
                                                     ObjectProvider<RestClientBuilderCustomizer> builderCustomizers) {
        HttpHost[] hosts = properties.getUris().stream().map(this::createHttpHost).toArray(HttpHost[]::new);
        RestClientBuilder builder = RestClient.builder(hosts);
        builder.setHttpClientConfigCallback((httpClientBuilder) -> {
            builderCustomizers.orderedStream().forEach((customizer) -> customizer.customize(httpClientBuilder));
            return httpClientBuilder;
        });
        builder.setRequestConfigCallback((requestConfigBuilder) -> {
            builderCustomizers.orderedStream().forEach((customizer) -> customizer.customize(requestConfigBuilder));
            return requestConfigBuilder;
        });
        builderCustomizers.orderedStream().forEach((customizer) -> customizer.customize(builder));
        return builder;
    }

    private HttpHost createHttpHost(String uri) {
        try {
            return createHttpHost(URI.create(uri));
        } catch (IllegalArgumentException ex) {
            return HttpHost.create(uri);
        }
    }

    private HttpHost createHttpHost(URI uri) {
        if (!StringUtils.hasLength(uri.getUserInfo())) {
            return HttpHost.create(uri.toString());
        }
        try {
            return HttpHost.create(new URI(uri.getScheme(), null, uri.getHost(), uri.getPort(), uri.getPath(),
                    uri.getQuery(), uri.getFragment()).toString());
        } catch (URISyntaxException ex) {
            throw new IllegalStateException(ex);
        }
    }

    static class MyRestClientBuilderCustomizer implements RestClientBuilderCustomizer {

        private static final PropertyMapper PROPERTY_MAPPER = PropertyMapper.get();

        private final ElasticsearchRestClientProperties properties;

        public MyRestClientBuilderCustomizer(ElasticsearchRestClientProperties properties) {
            this.properties = properties;
        }

        @Override
        public void customize(RestClientBuilder builder) {
        }

        @Override
        public void customize(HttpAsyncClientBuilder builder) {
            builder.setDefaultCredentialsProvider(new PropertiesCredentialsProvider(this.properties));
            //设置keepalive策略
            builder.setKeepAliveStrategy((response, context) -> TimeUnit.MINUTES.toMillis(3));
        }

        @Override
        public void customize(RequestConfig.Builder builder) {
            PROPERTY_MAPPER.from(this.properties::getConnectionTimeout).whenNonNull().asInt(Duration::toMillis)
                    .to(builder::setConnectTimeout);
            PROPERTY_MAPPER.from(this.properties::getReadTimeout).whenNonNull().asInt(Duration::toMillis)
                    .to(builder::setSocketTimeout);
            //设置socket超时时间
            builder.setSocketTimeout(60 * 1000);

        }

        private static class PropertiesCredentialsProvider extends BasicCredentialsProvider {

            PropertiesCredentialsProvider(ElasticsearchRestClientProperties properties) {
                if (StringUtils.hasText(properties.getUsername())) {
                    Credentials credentials = new UsernamePasswordCredentials(properties.getUsername(),
                            properties.getPassword());
                    setCredentials(AuthScope.ANY, credentials);
                }
                properties.getUris().stream().map(this::toUri).filter(this::hasUserInfo)
                        .forEach(this::addUserInfoCredentials);
            }

            private URI toUri(String uri) {
                try {
                    return URI.create(uri);
                } catch (IllegalArgumentException ex) {
                    return null;
                }
            }

            private boolean hasUserInfo(URI uri) {
                return uri != null && StringUtils.hasLength(uri.getUserInfo());
            }

            private void addUserInfoCredentials(URI uri) {
                AuthScope authScope = new AuthScope(uri.getHost(), uri.getPort());
                Credentials credentials = createUserInfoCredentials(uri.getUserInfo());
                setCredentials(authScope, credentials);
            }

            private Credentials createUserInfoCredentials(String userInfo) {
                int delimiter = userInfo.indexOf(":");
                if (delimiter == -1) {
                    return new UsernamePasswordCredentials(userInfo, null);
                }
                String username = userInfo.substring(0, delimiter);
                String password = userInfo.substring(delimiter + 1);
                return new UsernamePasswordCredentials(username, password);
            }

        }
    }
}
