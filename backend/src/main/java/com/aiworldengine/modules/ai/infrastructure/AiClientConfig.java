package com.aiworldengine.modules.ai.infrastructure;

import com.aiworldengine.modules.ai.infrastructure.AiProperties;
import java.net.http.HttpClient;
import java.time.Duration;
import org.springframework.boot.context.properties.EnableConfigurationProperties;
import org.springframework.context.annotation.Bean;
import org.springframework.context.annotation.Configuration;
import org.springframework.http.client.ClientHttpRequestFactory;
import org.springframework.http.client.JdkClientHttpRequestFactory;
import org.springframework.web.client.RestClient;

@Configuration
@EnableConfigurationProperties(value={AiProperties.class})
public class AiClientConfig {
    @Bean(name={"aiRestClient"})
    RestClient aiRestClient(AiProperties aiProperties) {
        return client(aiProperties, 1);
    }

    @Bean(name={"aiLongRestClient"})
    RestClient aiLongRestClient(AiProperties aiProperties) {
        return client(aiProperties, 3);
    }

    private static RestClient client(AiProperties aiProperties, int readTimeoutFactor) {
        long timeout = Math.max(1000, aiProperties.getTimeoutMs());
        HttpClient httpClient = HttpClient.newBuilder().connectTimeout(Duration.ofMillis(timeout)).build();
        JdkClientHttpRequestFactory requestFactory = new JdkClientHttpRequestFactory(httpClient);
        requestFactory.setReadTimeout(Duration.ofMillis(timeout * readTimeoutFactor));
        return RestClient.builder().requestFactory((ClientHttpRequestFactory)requestFactory).build();
    }
}

