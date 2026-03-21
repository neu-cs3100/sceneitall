package edu.northeastern.cs3100.sceneitall.adapter.lutron;

import com.google.gson.JsonObject;
import com.google.gson.JsonParser;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;

import static org.assertj.core.api.Assertions.assertThat;

class LutronLeapMessageCodecTest {

    private LutronLeapMessageCodec codec;

    @BeforeEach
    void setUp() {
        codec = new LutronLeapMessageCodec();
    }

    // --- Encoding Tests ---

    @Test
    void encodeReadRequest_producesCorrectJson() {
        String json = codec.encodeReadRequest("/zone/1/status");

        JsonObject parsed = JsonParser.parseString(json).getAsJsonObject();
        assertThat(parsed.get("CommuniqueType").getAsString()).isEqualTo("ReadRequest");
        assertThat(parsed.getAsJsonObject("Header").get("Url").getAsString())
                .isEqualTo("/zone/1/status");
        assertThat(parsed.has("Body")).isFalse();
    }

    @Test
    void encodeReadRequest_deviceEndpoint() {
        String json = codec.encodeReadRequest("/device");

        JsonObject parsed = JsonParser.parseString(json).getAsJsonObject();
        assertThat(parsed.get("CommuniqueType").getAsString()).isEqualTo("ReadRequest");
        assertThat(parsed.getAsJsonObject("Header").get("Url").getAsString()).isEqualTo("/device");
    }

    @Test
    void encodeGoToLevel_producesCorrectJson() {
        String json = codec.encodeGoToLevel(1, 75);

        JsonObject parsed = JsonParser.parseString(json).getAsJsonObject();
        assertThat(parsed.get("CommuniqueType").getAsString()).isEqualTo("CreateRequest");
        assertThat(parsed.getAsJsonObject("Header").get("Url").getAsString())
                .isEqualTo("/zone/1/commandprocessor");

        JsonObject body = parsed.getAsJsonObject("Body");
        assertThat(body).isNotNull();
        JsonObject command = body.getAsJsonObject("Command");
        assertThat(command.get("CommandType").getAsString()).isEqualTo("GoToLevel");

        var params = command.getAsJsonArray("Parameter");
        assertThat(params).hasSize(1);
        JsonObject param = params.get(0).getAsJsonObject();
        assertThat(param.get("Type").getAsString()).isEqualTo("Level");
        assertThat(param.get("Value").getAsInt()).isEqualTo(75);
    }

    @Test
    void encodeGoToLevel_zeroLevel() {
        String json = codec.encodeGoToLevel(3, 0);

        JsonObject parsed = JsonParser.parseString(json).getAsJsonObject();
        var params = parsed.getAsJsonObject("Body")
                .getAsJsonObject("Command")
                .getAsJsonArray("Parameter");
        assertThat(params.get(0).getAsJsonObject().get("Value").getAsInt()).isEqualTo(0);
    }

    @Test
    void encodeGoToLevel_fullLevel() {
        String json = codec.encodeGoToLevel(5, 100);

        JsonObject parsed = JsonParser.parseString(json).getAsJsonObject();
        assertThat(parsed.getAsJsonObject("Header").get("Url").getAsString())
                .isEqualTo("/zone/5/commandprocessor");
        var params = parsed.getAsJsonObject("Body")
                .getAsJsonObject("Command")
                .getAsJsonArray("Parameter");
        assertThat(params.get(0).getAsJsonObject().get("Value").getAsInt()).isEqualTo(100);
    }

    @Test
    void encodeCreateRequest_withBody() {
        JsonObject body = new JsonObject();
        body.addProperty("TestKey", "TestValue");

        String json = codec.encodeCreateRequest("/test/url", body);

        JsonObject parsed = JsonParser.parseString(json).getAsJsonObject();
        assertThat(parsed.get("CommuniqueType").getAsString()).isEqualTo("CreateRequest");
        assertThat(parsed.getAsJsonObject("Header").get("Url").getAsString())
                .isEqualTo("/test/url");
        assertThat(parsed.getAsJsonObject("Body").get("TestKey").getAsString())
                .isEqualTo("TestValue");
    }

    @Test
    void encodeCreateRequest_withNullBody() {
        String json = codec.encodeCreateRequest("/test/url", null);

        JsonObject parsed = JsonParser.parseString(json).getAsJsonObject();
        assertThat(parsed.get("CommuniqueType").getAsString()).isEqualTo("CreateRequest");
        assertThat(parsed.has("Body")).isFalse();
    }

    // --- Decoding Tests ---

    @Test
    void decode_parsesJsonString() {
        String json = """
                {"CommuniqueType":"ReadResponse","Header":{"Url":"/zone/1/status","StatusCode":200}}
                """;

        JsonObject result = codec.decode(json);

        assertThat(result.get("CommuniqueType").getAsString()).isEqualTo("ReadResponse");
    }

    @Test
    void getCommuniqueType_extractsCorrectly() {
        JsonObject msg = JsonParser.parseString(
                "{\"CommuniqueType\":\"ReadResponse\"}").getAsJsonObject();

        assertThat(codec.getCommuniqueType(msg)).isEqualTo("ReadResponse");
    }

    @Test
    void getCommuniqueType_missingField_returnsNull() {
        JsonObject msg = new JsonObject();
        assertThat(codec.getCommuniqueType(msg)).isNull();
    }

    @Test
    void getHeaderUrl_extractsCorrectly() {
        JsonObject msg = JsonParser.parseString(
                "{\"Header\":{\"Url\":\"/zone/1/status\"}}").getAsJsonObject();

        assertThat(codec.getHeaderUrl(msg)).isEqualTo("/zone/1/status");
    }

    @Test
    void getHeaderUrl_noHeader_returnsNull() {
        JsonObject msg = new JsonObject();
        assertThat(codec.getHeaderUrl(msg)).isNull();
    }

    @Test
    void getBody_extractsCorrectly() {
        JsonObject msg = JsonParser.parseString(
                "{\"Body\":{\"ZoneStatus\":{\"Level\":75}}}").getAsJsonObject();

        JsonObject body = codec.getBody(msg);
        assertThat(body).isNotNull();
        assertThat(body.getAsJsonObject("ZoneStatus").get("Level").getAsInt()).isEqualTo(75);
    }

    @Test
    void getBody_noBody_returnsNull() {
        JsonObject msg = new JsonObject();
        assertThat(codec.getBody(msg)).isNull();
    }

    @Test
    void getStatusCode_extractsCorrectly() {
        JsonObject msg = JsonParser.parseString(
                "{\"Header\":{\"StatusCode\":200}}").getAsJsonObject();

        assertThat(codec.getStatusCode(msg)).isEqualTo(200);
    }

    @Test
    void getStatusCode_noStatusCode_returnsNegativeOne() {
        JsonObject msg = JsonParser.parseString("{\"Header\":{}}").getAsJsonObject();

        assertThat(codec.getStatusCode(msg)).isEqualTo(-1);
    }

    @Test
    void getStatusCode_noHeader_returnsNegativeOne() {
        JsonObject msg = new JsonObject();
        assertThat(codec.getStatusCode(msg)).isEqualTo(-1);
    }

    // --- Round-trip Tests ---

    @Test
    void readRequest_roundTrip() {
        String encoded = codec.encodeReadRequest("/zone/2/status");
        JsonObject decoded = codec.decode(encoded);

        assertThat(codec.getCommuniqueType(decoded)).isEqualTo("ReadRequest");
        assertThat(codec.getHeaderUrl(decoded)).isEqualTo("/zone/2/status");
        assertThat(codec.getBody(decoded)).isNull();
    }

    @Test
    void goToLevel_roundTrip() {
        String encoded = codec.encodeGoToLevel(3, 50);
        JsonObject decoded = codec.decode(encoded);

        assertThat(codec.getCommuniqueType(decoded)).isEqualTo("CreateRequest");
        assertThat(codec.getHeaderUrl(decoded)).isEqualTo("/zone/3/commandprocessor");

        JsonObject body = codec.getBody(decoded);
        assertThat(body).isNotNull();
        JsonObject command = body.getAsJsonObject("Command");
        assertThat(command.get("CommandType").getAsString()).isEqualTo("GoToLevel");

        int level = command.getAsJsonArray("Parameter")
                .get(0).getAsJsonObject()
                .get("Value").getAsInt();
        assertThat(level).isEqualTo(50);
    }

    @Test
    void decode_zoneStatusResponse() {
        String responseJson = """
                {
                    "CommuniqueType": "ReadResponse",
                    "Header": {
                        "Url": "/zone/1/status",
                        "StatusCode": 200
                    },
                    "Body": {
                        "ZoneStatus": {
                            "Zone": {"href": "/zone/1"},
                            "Level": 75
                        }
                    }
                }
                """;

        JsonObject decoded = codec.decode(responseJson);

        assertThat(codec.getCommuniqueType(decoded)).isEqualTo("ReadResponse");
        assertThat(codec.getStatusCode(decoded)).isEqualTo(200);

        JsonObject body = codec.getBody(decoded);
        assertThat(body).isNotNull();
        assertThat(body.getAsJsonObject("ZoneStatus").get("Level").getAsInt()).isEqualTo(75);
    }
}
