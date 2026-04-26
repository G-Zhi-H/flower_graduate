package com.flower.flower_graduate.service;

import com.fasterxml.jackson.core.type.TypeReference;
import com.fasterxml.jackson.databind.ObjectMapper;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.http.*;
import org.springframework.stereotype.Service;
import org.springframework.web.client.RestTemplate;

import java.util.*;

@Service
public class AiService {

    @Value("${ai.enabled:false}")
    private boolean enabled;

    @Value("${ai.base-url:https://burn.hair/v1}")
    private String baseUrl;

    @Value("${ai.model:gpt-4o-mini}")
    private String model;

    @Value("${ai.api-key:}")
    private String apiKey;

    private final RestTemplate restTemplate = new RestTemplate();
    private final ObjectMapper objectMapper = new ObjectMapper();

    public Map<String, Object> merchantAdvice(Map<String, Object> snapshot) {
        String system = "你是花店商家的经营助手。只能基于我提供的JSON数据给建议，不允许编造。输出必须是JSON。";
        String user = ""
                + "请根据以下经营数据，输出可执行的进货/补货/促销/库存优化建议。\n"
                + "输出JSON格式：{summary:string, actions:[{title, reason, priority(高/中/低), targetProducts:[name], steps:[string]}]}\n"
                + "经营数据JSON如下：\n" + toJsonLike(snapshot);
        return callOrFallback(system, user, "merchant", snapshot);
    }

    public Map<String, Object> clientAdvice(Map<String, Object> snapshot) {
        String system = "你是鲜花商城的导购助手。只能基于我提供的JSON数据给建议，不允许编造。输出必须是JSON。";
        String user = ""
                + "请根据用户正在浏览的商品信息与热销信息，给出购买建议与一句简短寄语。\n"
                + "输出JSON格式：{buyAdvice:string, reasons:[string], greeting:string, upsell:[string]}\n"
                + "数据JSON如下：\n" + toJsonLike(snapshot);
        return callOrFallback(system, user, "client", snapshot);
    }

    private Map<String, Object> callOrFallback(String system, String user, String mode, Map<String, Object> snapshot) {
        if (!enabled || apiKey == null || apiKey.trim().isEmpty()) {
            return fallback(mode, snapshot);
        }
        try {
            String url = baseUrl.replaceAll("/+$", "") + "/chat/completions";
            HttpHeaders headers = new HttpHeaders();
            headers.setContentType(MediaType.APPLICATION_JSON);
            headers.setBearerAuth(apiKey.trim());

            Map<String, Object> body = new HashMap<>();
            body.put("model", model);
            body.put("temperature", 0.4);
            List<Map<String, String>> messages = new ArrayList<>();
            messages.add(msg("system", system));
            messages.add(msg("user", user));
            body.put("messages", messages);

            HttpEntity<Map<String, Object>> entity = new HttpEntity<>(body, headers);
            ResponseEntity<Map> resp = restTemplate.exchange(url, HttpMethod.POST, entity, Map.class);
            Map<?, ?> respBody = resp.getBody();
            String content = extractContent(respBody);
            return buildAiResult(content);
        } catch (Exception e) {
            Map<String, Object> fb = fallback(mode, snapshot);
            fb.put("from", "fallback");
            fb.put("error", e.getMessage());
            return fb;
        }
    }

    private Map<String, String> msg(String role, String content) {
        Map<String, String> m = new HashMap<>();
        m.put("role", role);
        m.put("content", content);
        return m;
    }

    private String extractContent(Map<?, ?> respBody) {
        if (respBody == null) return "";
        Object choicesObj = respBody.get("choices");
        if (!(choicesObj instanceof List)) return "";
        List<?> choices = (List<?>) choicesObj;
        if (choices.isEmpty()) return "";
        Object c0 = choices.get(0);
        if (!(c0 instanceof Map)) return "";
        Object msgObj = ((Map<?, ?>) c0).get("message");
        if (!(msgObj instanceof Map)) return "";
        Object content = ((Map<?, ?>) msgObj).get("content");
        return content == null ? "" : String.valueOf(content);
    }

    private Map<String, Object> fallback(String mode, Map<String, Object> snapshot) {
        Map<String, Object> out = new HashMap<>();
        out.put("from", "fallback");

        if ("merchant".equals(mode)) {
            out.put("summary", "未配置AI密钥，已使用规则引擎生成建议。");
            List<Map<String, Object>> actions = new ArrayList<>();
            List<Map<String, Object>> top = asListMap(snapshot.get("topProducts"));
            List<Map<String, Object>> low = asListMap(snapshot.get("lowStock"));

            if (!low.isEmpty()) {
                Map<String, Object> a = new HashMap<>();
                a.put("title", "优先补货低库存商品");
                a.put("reason", "库存预警列表不为空，建议优先补货以避免支付失败与订单流失。");
                a.put("priority", "高");
                a.put("targetProducts", pickNames(low, 5));
                a.put("steps", Arrays.asList("核对供应周期与安全库存", "优先补货销量高/毛利高的商品", "补货后观察支付失败率变化"));
                actions.add(a);
            }
            if (!top.isEmpty()) {
                Map<String, Object> a = new HashMap<>();
                a.put("title", "热销商品组合促销");
                a.put("reason", "热销TOP5可作为引流品，搭配礼盒/绿植做组合提升客单价。");
                a.put("priority", "中");
                a.put("targetProducts", pickNames(top, 5));
                a.put("steps", Arrays.asList("设置组合套餐价", "首页/详情页优先展示热销", "监控转化率与库存周转"));
                actions.add(a);
            }
            out.put("actions", actions);
            return out;
        }

        // client
        Map<String, Object> product = asMap(snapshot.get("product"));
        String name = String.valueOf(product.getOrDefault("name", "该商品"));
        out.put("buyAdvice", "推荐优先选择「" + name + "」，适合用于表达心意；建议搭配精美包装并选择合适配送时间。");
        out.put("reasons", Arrays.asList("热销/口碑更易被接受", "节日/纪念日场景适配度高", "可通过配送时间提升仪式感"));
        out.put("greeting", "愿这束花替你把想说的话温柔送达。");
        out.put("upsell", Arrays.asList("可加购贺卡/礼盒包装", "搭配满天星/绿植做组合", "选择上午/傍晚送达更有仪式感"));
        return out;
    }

    private Map<String, Object> asMap(Object obj) {
        if (obj instanceof Map) {
            Map<?, ?> m = (Map<?, ?>) obj;
            Map<String, Object> out = new HashMap<>();
            for (Map.Entry<?, ?> e : m.entrySet()) {
                out.put(String.valueOf(e.getKey()), e.getValue());
            }
            return out;
        }
        return new HashMap<>();
    }

    private List<Map<String, Object>> asListMap(Object obj) {
        if (!(obj instanceof List)) return new ArrayList<>();
        List<?> list = (List<?>) obj;
        List<Map<String, Object>> out = new ArrayList<>();
        for (Object o : list) out.add(asMap(o));
        return out;
    }

    private List<String> pickNames(List<Map<String, Object>> list, int limit) {
        List<String> names = new ArrayList<>();
        for (Map<String, Object> m : list) {
            if (names.size() >= limit) break;
            Object name = m.get("name");
            if (name == null) name = m.get("productName");
            if (name != null) names.add(String.valueOf(name));
        }
        return names;
    }

    private String toJsonLike(Object obj) {
        try {
            return objectMapper.writeValueAsString(obj);
        } catch (Exception e) {
            return String.valueOf(obj);
        }
    }

    private Map<String, Object> buildAiResult(String content) {
        Map<String, Object> result = new HashMap<>();
        result.put("from", "ai");
        String text = content == null ? "" : content.trim();
        if (text.isEmpty()) {
            result.put("raw", "");
            return result;
        }

        String jsonText = unwrapCodeFence(text);
        if (looksLikeJson(jsonText)) {
            try {
                Map<String, Object> parsed = objectMapper.readValue(jsonText, new TypeReference<Map<String, Object>>() {});
                parsed.put("from", "ai");
                return parsed;
            } catch (Exception ignored) {
                // 模型偶发返回近似JSON但不严格，回退raw展示避免前端崩溃
            }
        }
        result.put("raw", text);
        return result;
    }

    private String unwrapCodeFence(String text) {
        if (text == null) return "";
        String t = text.trim();
        if (t.startsWith("```")) {
            int firstNewline = t.indexOf('\n');
            int lastFence = t.lastIndexOf("```");
            if (firstNewline >= 0 && lastFence > firstNewline) {
                t = t.substring(firstNewline + 1, lastFence).trim();
            }
        }
        return t;
    }

    private boolean looksLikeJson(String text) {
        if (text == null) return false;
        String t = text.trim();
        return t.startsWith("{") && t.endsWith("}");
    }

    public boolean isAiConfigured() {
        return enabled && apiKey != null && !apiKey.trim().isEmpty();
    }

    public Map<String, Object> aiStatus() {
        Map<String, Object> status = new HashMap<>();
        status.put("enabled", enabled);
        status.put("configured", isAiConfigured());
        status.put("baseUrl", baseUrl);
        status.put("model", model);
        status.put("apiKeySet", apiKey != null && !apiKey.trim().isEmpty());
        return status;
    }
}

