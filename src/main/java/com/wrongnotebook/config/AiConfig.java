package com.wrongnotebook.config;

import org.springframework.context.annotation.Bean;
import org.springframework.context.annotation.Configuration;
import org.springframework.web.client.RestClient;
import org.springframework.boot.web.client.RestClientCustomizer;
import org.springframework.http.client.SimpleClientHttpRequestFactory;

import javax.net.ssl.*;
import java.security.cert.X509Certificate;

@Configuration
public class AiConfig {

    /**
     * 全局自定义 RestClient 行为
     * 解决某些 AI 代理服务器（如 x666.me）对默认 Java User-Agent 的屏蔽
     */
    @Bean
    public RestClientCustomizer restClientCustomizer() {
        return restClientBuilder -> restClientBuilder
                .defaultHeader("User-Agent", "Mozilla/5.0 (Windows NT 10.0; Win64; x64) AppleWebKit/537.36 (KHTML, like Gecko) Chrome/122.0.0.0 Safari/537.36")
                .requestFactory(requestFactory());
    }

    private SimpleClientHttpRequestFactory requestFactory() {
        SimpleClientHttpRequestFactory factory = new SimpleClientHttpRequestFactory();
        // 设置超时，防止 Socket Hang Up
        factory.setConnectTimeout(60000);
        factory.setReadTimeout(120000);
        
        // 某些环境可能需要禁用 SSL 校验或处理特定的握手问题
        // 这里采用标准配置，如果依然 handshake fail，再考虑注入自定义 SSLContext
        return factory;
    }

    /**
     * 如果上述配置依然失败（Remote host terminated the handshake），
     * 通常是因为极端的 SNI 或 TLS 版本限制。
     * 这种情况下，可能需要使用 Apache HttpClient 或 OkHttp 代替默认的 JDK 封装。
     */
}
