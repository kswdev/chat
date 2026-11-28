package net.study.videocall.adapter.in.websocket.signal.util;

import com.fasterxml.jackson.core.JsonProcessingException;
import com.fasterxml.jackson.databind.JsonNode;
import com.fasterxml.jackson.databind.ObjectMapper;
import lombok.RequiredArgsConstructor;
import net.study.videocall.adapter.in.websocket.signal.message.BroadcastSignalCommand;
import net.study.videocall.adapter.in.websocket.signal.message.DirectSignalCommand;
import net.study.videocall.adapter.in.websocket.signal.message.SignalCommand;
import net.study.videocall.domain.model.SignalType;
import org.springframework.stereotype.Component;

import java.util.Arrays;

@Component
@RequiredArgsConstructor
public class codec {

    private final ObjectMapper mapper = new ObjectMapper();

    public SignalCommand fromJson(String text) {
        JsonNode root = readObject(text);
        WireType wire = WireType.from(requiredText(root, "type"));

        JsonNode payload = requiredObject(root, "payload");
        requiredField(payload, wire.payloadField);
        String payloadJson = payload.toString();

        if (wire.direct) {
            return new DirectSignalCommand(wire.signalType, readTo(root), payloadJson);
        }
        if (root.has("to")) {
            throw new IllegalArgumentException(wire.name + " 에는 to 를 지정할 수 없습니다");
        }
        return new BroadcastSignalCommand(wire.signalType, payloadJson);
    }

    private JsonNode readObject(String text) {
        try {
            JsonNode node = mapper.readTree(text);
            if (node == null || !node.isObject()) {
                throw new IllegalArgumentException("JSON 객체가 아닙니다");
            }
            return node;
        } catch (JsonProcessingException e) {
            throw new IllegalArgumentException("JSON 형식이 아닙니다");
        }
    }

    private String requiredText(JsonNode root, String field) {
        JsonNode node = root.get(field);
        if (node == null || !node.isTextual()) {
            throw new IllegalArgumentException(field + " 가 없습니다");
        }
        return node.asText();
    }

    private JsonNode requiredObject(JsonNode root, String field) {
        JsonNode node = root.get(field);
        if (node == null || !node.isObject()) {
            throw new IllegalArgumentException(field + " 가 없습니다");
        }
        return node;
    }

    private void requiredField(JsonNode payload, String field) {
        JsonNode node = payload.get(field);
        if (node == null || node.isNull()) {
            throw new IllegalArgumentException("payload." + field + " 가 없습니다");
        }
    }

    private Long readTo(JsonNode root) {
        JsonNode to = root.get("to");
        if (to == null || !to.isIntegralNumber()) {
            throw new IllegalArgumentException("to 는 정수여야 합니다");
        }
        return to.asLong();
    }

    private enum WireType {
        OFFER      ("OFFER",       SignalType.OFFER,       "sdp",       true),
        ANSWER     ("ANSWER",      SignalType.ANSWER,      "sdp",       true),
        CANDIDATE  ("CANDIDATE",   SignalType.CANDIDATE,   "candidate", true),
        MEDIA_STATE("MEDIA-STATE", SignalType.MEDIA_STATE, "state",     false);

        final String name;            // JSON 의 "type" 값
        final SignalType signalType;  // 도메인의 시그널 종류
        final String payloadField;    // 내용이 들어 있는 필드 이름
        final boolean direct;         // true 면 to 필수, false 면 to 금지

        WireType(String name, SignalType signalType, String payloadField, boolean direct) {
            this.name = name;
            this.signalType = signalType;
            this.payloadField = payloadField;
            this.direct = direct;
        }

        static WireType from(String name) {
            return Arrays.stream(values())
                    .filter(type -> type.name.equals(name))
                    .findFirst()
                    .orElseThrow(() -> new IllegalArgumentException("알 수 없는 type: " + name));
        }
    }
}
