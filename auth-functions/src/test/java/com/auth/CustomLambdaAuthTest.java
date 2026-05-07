package com.auth;

import com.amazonaws.services.lambda.runtime.Context;
import com.amazonaws.services.lambda.runtime.LambdaLogger;
import com.amazonaws.services.lambda.runtime.events.APIGatewayV2CustomAuthorizerEvent;
import org.junit.Before;
import org.junit.Test;

import java.util.HashMap;
import java.util.Map;

import static org.junit.Assert.assertEquals;
import static org.mockito.Mockito.mock;
import static org.mockito.Mockito.when;

public class CustomLambdaAuthTest {
    private final CustomLambdaAuth handler = new CustomLambdaAuth();
    private Context ctx;

    @Before
    public void setUp() {
        ctx = mock(Context.class);
        when(ctx.getLogger()).thenReturn(mock(LambdaLogger.class));
    }

    private APIGatewayV2CustomAuthorizerEvent eventWithAuth(String value) {
        APIGatewayV2CustomAuthorizerEvent event = new APIGatewayV2CustomAuthorizerEvent();
        Map<String, String> headers = new HashMap<>();
        if (value != null) {
            headers.put("authorization", value);
        }
        event.setHeaders(headers);
        return event;
    }

    @Test
    public void allowsCorrectToken() {
        Map<?, ?> result = (Map<?, ?>) handler.handleRequest(eventWithAuth("SECRET_TOKEN"), ctx);
        assertEquals("true", result.get("isAuthorized"));
    }

    @Test
    public void deniesBadToken() {
        Map<?, ?> result = (Map<?, ?>) handler.handleRequest(eventWithAuth("wrongtoken"), ctx);
        assertEquals("false", result.get("isAuthorized"));
    }

    @Test
    public void deniesWhenAuthHeaderAbsent() {
        Map<?, ?> result = (Map<?, ?>) handler.handleRequest(eventWithAuth(null), ctx);
        assertEquals("false", result.get("isAuthorized"));
    }
}
