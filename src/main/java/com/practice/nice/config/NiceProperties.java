package com.practice.nice.config;

import lombok.Getter;
import lombok.Setter;
import org.springframework.boot.context.properties.ConfigurationProperties;

@Getter
@Setter
@ConfigurationProperties(prefix = "nice")
public class NiceProperties {

    private String clientId;
    private String clientSecret;
    private String resultUrl;
    private String apiUrl;
    private boolean mockEnabled;
}
