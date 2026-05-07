package com.auth;

import com.amazonaws.services.lambda.runtime.Context;
import com.amazonaws.services.lambda.runtime.events.APIGatewayV2HTTPResponse;
import org.junit.Test;

import java.util.HashMap;

import static org.junit.Assert.assertEquals;
import static org.junit.Assert.assertTrue;
import static org.mockito.Mockito.mock;

public class AppTest {
    private final App app = new App();
    private final Context ctx = mock(Context.class);

    @Test
    public void returnsJsonBodyAndOkStatus() {
        HashMap<String, String> input = new HashMap<>();
        input.put("hello", "world");

        APIGatewayV2HTTPResponse resp = app.handleRequest(input, ctx);

        assertEquals(200, (int) resp.getStatusCode());
        assertTrue(resp.getBody().contains("world"));
        assertEquals("application/json", resp.getHeaders().get("Content-Type"));
    }

    @Test
    public void handlesNullInput() {
        APIGatewayV2HTTPResponse resp = app.handleRequest(null, ctx);

        assertEquals(200, (int) resp.getStatusCode());
        assertEquals("null", resp.getBody());
    }
}
