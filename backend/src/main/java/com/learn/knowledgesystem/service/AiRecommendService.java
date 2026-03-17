package com.learn.knowledgesystem.service;

import com.fasterxml.jackson.databind.ObjectMapper;
import com.learn.knowledgesystem.dto.AiRoadmapDTO;
import io.netty.channel.ChannelOption;
import io.netty.handler.timeout.ReadTimeoutHandler;
import io.netty.handler.timeout.WriteTimeoutHandler;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.http.HttpHeaders;
import org.springframework.http.MediaType;
import org.springframework.http.client.reactive.ReactorClientHttpConnector;
import org.springframework.stereotype.Service;
import org.springframework.web.reactive.function.client.WebClient;
import reactor.netty.http.client.HttpClient;
import reactor.netty.resources.ConnectionProvider;

import jakarta.annotation.PostConstruct;
import java.time.Duration;
import java.util.HashMap;
import java.util.List;
import java.util.Map;
import java.util.concurrent.TimeUnit;

@Service
public class AiRecommendService {
    private static final Logger logger = LoggerFactory.getLogger(AiRecommendService.class);

    @Value("${ai.api-key:}")
    private String apiKey;

    @Value("${ai.model:deepseek-chat}")
    private String model;

    @Value("${ai.url:https://api.deepseek.com/v1/chat/completions}")
    private String apiUrl;

    @Value("${ai.mock-enabled:true}")
    private boolean mockEnabled;

    private WebClient webClient;
    private final ObjectMapper objectMapper = new ObjectMapper();

    @PostConstruct
    public void init() {
        if (!mockEnabled) {
            HttpClient httpClient = HttpClient.create()
                    .option(ChannelOption.CONNECT_TIMEOUT_MILLIS, 15000) // 连接超时15秒
                    .responseTimeout(Duration.ofSeconds(90)) // 响应超时90秒
                    .doOnConnected(conn ->
                            conn.addHandlerLast(new ReadTimeoutHandler(90, TimeUnit.SECONDS))
                                    .addHandlerLast(new WriteTimeoutHandler(90, TimeUnit.SECONDS))
                    );

            this.webClient = WebClient.builder()
                    .baseUrl(apiUrl)
                    .clientConnector(new ReactorClientHttpConnector(httpClient))
                    .defaultHeader(HttpHeaders.CONTENT_TYPE, MediaType.APPLICATION_JSON_VALUE)
                    .build();
            logger.info("WebClient initialized with real API");
        } else {
            logger.info("Running in mock mode");
        }
    }

    public AiRoadmapDTO generateRoadmap(String goal) {
        if (mockEnabled) {
            return getMockRoadmap(goal);
        }
        return callRealApi(goal);
    }

    private AiRoadmapDTO callRealApi(String goal) {
        long start = System.currentTimeMillis();
        try {
            logger.info("开始构建请求体");
            String prompt = buildPrompt(goal);
            Map<String, Object> requestBody = new HashMap<>();
            requestBody.put("model", model);
            requestBody.put("messages", List.of(
                    Map.of("role", "system", "content", "你是一个专业的学习路线规划师。请根据用户的学习目标，生成一个详细的学习路线图，并以 JSON 格式返回。JSON 必须包含 nodes 数组，每个节点包含 title、description 和 resources 数组。resources 中的每个资源包含 type（文章/视频/课程/文档）、title 和 url（如果是真实链接请使用已知的优质学习网站，如官方文档、B站、慕课网等）。确保 URL 是真实可访问的。"),
                    Map.of("role", "user", "content", prompt)
            ));
            requestBody.put("temperature", 0.7);
            requestBody.put("response_format", Map.of("type", "json_object"));
            logger.info("请求体构建完成，耗时：{} ms", System.currentTimeMillis() - start);

            logger.info("开始发送请求...");
            long requestStart = System.currentTimeMillis();
            String response = webClient.post()
                    .header("Authorization", "Bearer " + apiKey)
                    .bodyValue(requestBody)
                    .retrieve()
                    .bodyToMono(String.class)
                    .block();
            long requestEnd = System.currentTimeMillis();
            logger.info("API 请求完成，耗时：{} ms", requestEnd - requestStart);

            logger.info("开始解析响应");
            Map<String, Object> resultMap = objectMapper.readValue(response, Map.class);
            List<Map<String, Object>> choices = (List<Map<String, Object>>) resultMap.get("choices");
            Map<String, Object> message = (Map<String, Object>) choices.get(0).get("message");
            String content = (String) message.get("content");
            AiRoadmapDTO dto = objectMapper.readValue(content, AiRoadmapDTO.class);
            logger.info("解析完成，总耗时：{} ms", System.currentTimeMillis() - start);
            return dto;
        } catch (Exception e) {
            logger.error("调用 DeepSeek API 失败", e);
            // 降级：返回模拟数据
            return getMockRoadmap(goal);
        }
    }

    private AiRoadmapDTO getMockRoadmap(String goal) {
        // 模拟 JSON 数据（你可以根据需要调整内容）
        String mockJson = """
            {
              "nodes": [
                {
                  "title": "第一步：学习基础",
                  "description": "掌握核心概念和基础知识",
                  "resources": [
                    {
                      "type": "文章",
                      "title": "官方文档",
                      "url": "https://example.com/doc"
                    },
                    {
                      "type": "视频",
                      "title": "入门教程",
                      "url": "https://example.com/video"
                    }
                  ]
                },
                {
                  "title": "第二步：实践项目",
                  "description": "动手构建一个简单应用",
                  "resources": [
                    {
                      "type": "课程",
                      "title": "实战课程",
                      "url": "https://example.com/course"
                    }
                  ]
                }
              ]
            }
            """;
        try {
            return objectMapper.readValue(mockJson, AiRoadmapDTO.class);
        } catch (Exception e) {
            throw new RuntimeException("模拟数据解析失败", e);
        }
    }

    private String buildPrompt(String goal) {
        return String.format("我的学习目标是：%s。请为我生成一个详细的学习路线图，包含多个学习节点，每个节点都应该有推荐的优质学习资源（包括文章、视频、课程等），并确保资源链接真实有效。", goal);
    }

}