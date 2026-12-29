package com.dianshang.service.ai;

import com.dianshang.common.BusinessException;
import com.fasterxml.jackson.databind.JsonNode;
import com.fasterxml.jackson.databind.ObjectMapper;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.stereotype.Component;

import java.net.URI;
import java.net.http.HttpClient;
import java.net.http.HttpRequest;
import java.net.http.HttpResponse;
import java.nio.charset.StandardCharsets;
import java.time.Duration;
import java.util.ArrayList;
import java.util.Base64;
import java.util.List;
import java.util.Map;

/**
 * 智谱 AI 客户端：视觉模型看图生成商品描述 + 文本向量化
 */
@Component
public class ZhipuClient {

    private final String baseUrl;
    private final String apiKey;
    private final String visionModel;
    private final String embeddingModel;
    private final ObjectMapper objectMapper = new ObjectMapper();
    private final HttpClient http = HttpClient.newBuilder()
            .connectTimeout(Duration.ofSeconds(10))
            .build();

    public ZhipuClient(@Value("${zhipu.base-url}") String baseUrl,
                       @Value("${zhipu.api-key}") String apiKey,
                       @Value("${zhipu.vision-model}") String visionModel,
                       @Value("${zhipu.embedding-model}") String embeddingModel) {
        this.baseUrl = baseUrl.endsWith("/") ? baseUrl.substring(0, baseUrl.length() - 1) : baseUrl;
        this.apiKey = apiKey;
        this.visionModel = visionModel;
        this.embeddingModel = embeddingModel;
    }

    /** 图片识别结果 */
    public static class ImageDesc {
        private String name;
        private String description;
        private List<String> attributes = new ArrayList<>();
        private List<String> keywords = new ArrayList<>();

        public String getName() {
            return name;
        }

        public String getDescription() {
            return description;
        }

        public List<String> getAttributes() {
            return attributes;
        }

        public List<String> getKeywords() {
            return keywords;
        }
    }

    /** 视觉模型描述商品图片 */
    public ImageDesc describeImage(byte[] imageBytes, String mime) {
        checkKey();
        String b64 = Base64.getEncoder().encodeToString(imageBytes);
        // 要求写出可区分的具体特征（颜色/形状/印字/图案/杯盖等），描述太泛会导致不同商品向量区分度不足
        String prompt = "你是商品识别助手。请仔细观察图片，只返回JSON（不要markdown）："
                + "{\"name\":\"简短商品名\",\"description\":\"120字以内，必须写出：主要颜色(具体)、形状(直筒/广口/带手柄/吸管/挂绳)、"
                + "图案或印字(图上文字/logo照写)、材质/内胆、杯盖类型、容量线索、其他显著特征\","
                + "\"attributes\":[\"按上面要求逐项写具体特征\"],\"keywords\":[\"8到12个检索关键词\"]}";
        Map<String, Object> imagePart = Map.of(
                "type", "image_url",
                "image_url", Map.of("url", "data:" + mime + ";base64," + b64));
        Map<String, Object> textPart = Map.of("type", "text", "text", prompt);
        Map<String, Object> body = Map.of(
                "model", visionModel,
                "messages", List.of(Map.of("role", "user", "content", List.of(imagePart, textPart))),
                "temperature", 0.1);
        JsonNode resp = post("/chat/completions", body);
        String content = resp.path("choices").path(0).path("message").path("content").asText("");
        return parseDesc(content);
    }

    /** 文本转向量 */
    public float[] embed(String text) {
        checkKey();
        Map<String, Object> body = Map.of("model", embeddingModel, "input", text);
        JsonNode resp = post("/embeddings", body);
        JsonNode arr = resp.path("data").path(0).path("embedding");
        if (!arr.isArray() || arr.size() == 0) {
            throw new BusinessException("向量接口返回为空");
        }
        float[] vec = new float[arr.size()];
        for (int i = 0; i < arr.size(); i++) {
            vec[i] = (float) arr.get(i).asDouble();
        }
        return vec;
    }

    private void checkKey() {
        if (apiKey == null || apiKey.isBlank()) {
            throw new BusinessException("未配置智谱 API Key：请把 Key 写入 dianshang-web/src/main/resources/application-local.yml 的 zhipu.api-key");
        }
    }

    private JsonNode post(String path, Map<String, Object> body) {
        try {
            HttpRequest req = HttpRequest.newBuilder(URI.create(baseUrl + path))
                    .timeout(Duration.ofSeconds(90))
                    .header("Authorization", "Bearer " + apiKey)
                    .header("Content-Type", "application/json")
                    .POST(HttpRequest.BodyPublishers.ofString(objectMapper.writeValueAsString(body), StandardCharsets.UTF_8))
                    .build();
            HttpResponse<String> resp = http.send(req, HttpResponse.BodyHandlers.ofString(StandardCharsets.UTF_8));
            if (resp.statusCode() != 200) {
                String msg = resp.body();
                try {
                    JsonNode err = objectMapper.readTree(msg).path("error").path("message");
                    if (!err.asText("").isBlank()) {
                        msg = err.asText();
                    }
                } catch (Exception ignored) {
                    // 保留原始响应片段
                }
                throw new BusinessException("智谱接口调用失败(" + resp.statusCode() + ")：" + truncate(msg, 200));
            }
            return objectMapper.readTree(resp.body());
        } catch (BusinessException e) {
            throw e;
        } catch (Exception e) {
            throw new BusinessException("智谱接口网络异常：" + e.getMessage());
        }
    }

    private ImageDesc parseDesc(String content) {
        String s = content == null ? "" : content.trim();
        int start = s.indexOf('{');
        int end = s.lastIndexOf('}');
        if (start < 0 || end <= start) {
            throw new BusinessException("视觉模型返回内容无法解析：" + truncate(s, 120));
        }
        try {
            JsonNode node = objectMapper.readTree(s.substring(start, end + 1));
            ImageDesc desc = new ImageDesc();
            desc.name = node.path("name").asText("");
            desc.description = node.path("description").asText("");
            JsonNode attrs = node.path("attributes");
            if (attrs.isArray()) {
                for (JsonNode a : attrs) {
                    if (!a.asText("").isBlank()) {
                        desc.attributes.add(a.asText());
                    }
                }
            }
            JsonNode kws = node.path("keywords");
            if (kws.isArray()) {
                for (JsonNode k : kws) {
                    if (!k.asText("").isBlank()) {
                        desc.keywords.add(k.asText());
                    }
                }
            }
            if (desc.description.isBlank()) {
                desc.description = desc.name;
            }
            return desc;
        } catch (Exception e) {
            throw new BusinessException("视觉模型返回 JSON 解析失败：" + truncate(s, 120));
        }
    }

    private String truncate(String s, int max) {
        if (s == null) {
            return "";
        }
        return s.length() <= max ? s : s.substring(0, max) + "...";
    }
}
