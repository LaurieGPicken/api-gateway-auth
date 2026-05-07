package com.auth;

import com.amazonaws.services.lambda.runtime.Context;
import com.amazonaws.services.lambda.runtime.LambdaLogger;
import com.amazonaws.services.lambda.runtime.events.CloudFormationCustomResourceEvent;
import org.junit.Before;
import org.junit.Test;
import software.amazon.awssdk.core.sync.RequestBody;
import software.amazon.awssdk.services.s3.S3Client;
import software.amazon.awssdk.services.s3.model.PutObjectRequest;
import software.amazon.awssdk.services.s3.model.PutObjectResponse;

import java.util.Arrays;
import java.util.Collections;
import java.util.HashMap;
import java.util.Map;

import static org.junit.Assert.assertNull;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.Mockito.*;

public class TrustedStoreCustomResourceHandlerTest {
    private S3Client mockS3;
    private TrustedStoreCustomResourceHandler handler;
    private Context ctx;

    @Before
    public void setUp() {
        mockS3 = mock(S3Client.class);
        handler = new TrustedStoreCustomResourceHandler(mockS3);
        ctx = mock(Context.class);
        LambdaLogger mockLogger = mock(LambdaLogger.class);
        when(ctx.getLogger()).thenReturn(mockLogger);
        when(ctx.getRemainingTimeInMillis()).thenReturn(11_000);
        when(ctx.getLogStreamName()).thenReturn("test-stream");
    }

    private CloudFormationCustomResourceEvent buildEvent(String requestType) {
        CloudFormationCustomResourceEvent event = new CloudFormationCustomResourceEvent();
        event.setRequestType(requestType);
        event.setResponseUrl("not-a-valid-url");
        Map<String, Object> props = new HashMap<>();
        props.put("TrustStoreBucket", "test-bucket");
        props.put("TrustStoreKey", "test.pem");
        props.put("Certs", Arrays.asList("CERT1", "CERT2"));
        event.setResourceProperties(props);
        event.setStackId("stack-id");
        event.setRequestId("req-id");
        event.setLogicalResourceId("logical-id");
        return event;
    }

    private void stubPutObject() {
        PutObjectResponse resp = PutObjectResponse.builder().versionId("v1").build();
        when(mockS3.putObject(any(PutObjectRequest.class), any(RequestBody.class))).thenReturn(resp);
    }

    @Test
    public void createCallsPutObject() throws Exception {
        stubPutObject();
        Object result = handler.handleRequest(buildEvent("Create"), ctx);
        assertNull(result);
        verify(mockS3, times(1)).putObject(any(PutObjectRequest.class), any(RequestBody.class));
    }

    @Test
    public void updateCallsPutObject() throws Exception {
        stubPutObject();
        Object result = handler.handleRequest(buildEvent("Update"), ctx);
        assertNull(result);
        verify(mockS3, times(1)).putObject(any(PutObjectRequest.class), any(RequestBody.class));
    }

    @Test
    public void deleteDoesNotCallPutObject() {
        Object result = handler.handleRequest(buildEvent("Delete"), ctx);
        assertNull(result);
        verify(mockS3, never()).putObject(any(PutObjectRequest.class), any(RequestBody.class));
    }

    @Test
    public void nullRequestTypeReturnsGracefully() {
        CloudFormationCustomResourceEvent event = new CloudFormationCustomResourceEvent();
        event.setRequestType(null);
        event.setResponseUrl("not-a-valid-url");
        event.setResourceProperties(Collections.emptyMap());
        event.setStackId("stack-id");
        event.setRequestId("req-id");
        event.setLogicalResourceId("logical-id");
        Object result = handler.handleRequest(event, ctx);
        assertNull(result);
        verify(mockS3, never()).putObject(any(PutObjectRequest.class), any(RequestBody.class));
    }
}
