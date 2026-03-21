package edu.northeastern.cs3100.sceneitall.adapter.lutron;

import com.google.gson.Gson;
import com.google.gson.JsonArray;
import com.google.gson.JsonObject;
import com.google.gson.JsonParser;

/**
 * Encodes and decodes Lutron LEAP JSON protocol messages.
 *
 * LEAP protocol uses JSON messages with CommuniqueType, Header, and optional Body.
 * ReadRequest: queries device/zone status.
 * CreateRequest: sends commands to devices.
 */
public class LutronLeapMessageCodec {

    private final Gson gson = new Gson();

    /**
     * Create a ReadRequest message for a given URL path.
     *
     * Example output:
     * {"CommuniqueType":"ReadRequest","Header":{"Url":"/zone/1/status"}}
     */
    public String encodeReadRequest(String url) {
        JsonObject msg = new JsonObject();
        msg.addProperty("CommuniqueType", "ReadRequest");

        JsonObject header = new JsonObject();
        header.addProperty("Url", url);
        msg.add("Header", header);

        return gson.toJson(msg);
    }

    /**
     * Create a CreateRequest for GoToLevel command.
     *
     * Example output:
     * {"CommuniqueType":"CreateRequest","Header":{"Url":"/zone/1/commandprocessor"},
     *  "Body":{"Command":{"CommandType":"GoToLevel",
     *  "Parameter":[{"Type":"Level","Value":75}]}}}
     */
    public String encodeGoToLevel(int zoneId, int level) {
        JsonObject msg = new JsonObject();
        msg.addProperty("CommuniqueType", "CreateRequest");

        JsonObject header = new JsonObject();
        header.addProperty("Url", "/zone/" + zoneId + "/commandprocessor");
        msg.add("Header", header);

        JsonObject param = new JsonObject();
        param.addProperty("Type", "Level");
        param.addProperty("Value", level);

        JsonArray params = new JsonArray();
        params.add(param);

        JsonObject command = new JsonObject();
        command.addProperty("CommandType", "GoToLevel");
        command.add("Parameter", params);

        JsonObject body = new JsonObject();
        body.add("Command", command);
        msg.add("Body", body);

        return gson.toJson(msg);
    }

    /**
     * Create a generic CreateRequest message.
     */
    public String encodeCreateRequest(String url, JsonObject body) {
        JsonObject msg = new JsonObject();
        msg.addProperty("CommuniqueType", "CreateRequest");

        JsonObject header = new JsonObject();
        header.addProperty("Url", url);
        msg.add("Header", header);

        if (body != null) {
            msg.add("Body", body);
        }

        return gson.toJson(msg);
    }

    /**
     * Parse a LEAP response JSON message.
     * Returns the parsed JsonObject.
     */
    public JsonObject decode(String json) {
        return JsonParser.parseString(json).getAsJsonObject();
    }

    /**
     * Extract the CommuniqueType from a LEAP message.
     */
    public String getCommuniqueType(JsonObject message) {
        return message.has("CommuniqueType")
                ? message.get("CommuniqueType").getAsString() : null;
    }

    /**
     * Extract the Header URL from a LEAP message.
     */
    public String getHeaderUrl(JsonObject message) {
        if (message.has("Header")) {
            JsonObject header = message.getAsJsonObject("Header");
            return header.has("Url") ? header.get("Url").getAsString() : null;
        }
        return null;
    }

    /**
     * Extract the Body from a LEAP message.
     */
    public JsonObject getBody(JsonObject message) {
        return message.has("Body") ? message.getAsJsonObject("Body") : null;
    }

    /**
     * Extract the status code from a LEAP response header.
     */
    public int getStatusCode(JsonObject message) {
        if (message.has("Header")) {
            JsonObject header = message.getAsJsonObject("Header");
            if (header.has("StatusCode")) {
                return header.get("StatusCode").getAsInt();
            }
        }
        return -1;
    }
}
