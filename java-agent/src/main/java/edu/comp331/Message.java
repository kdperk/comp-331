package edu.comp331;

import org.json.JSONArray;
import org.json.JSONObject;

enum MessageType {
    USER,
    MODEL,
    TOOL
}

public record Message(MessageType type, String content) {
    public static Message user(String content) {
        return new Message(MessageType.USER, content);
    }

    public static Message model(String content) {
        return new Message(MessageType.MODEL, content);
    }

    public static Message tool(String content) {
        // to-do: implement adapter to convert export messages
        return new Message(MessageType.USER, content);
    }

    public JSONObject toJson() {
        JSONObject json = new JSONObject();
        json.put("role", type.toString().toLowerCase());
        json.put("parts", new JSONArray().put(new JSONObject().put("text", content)));
        return json;
    }

}
