package com.karius.productservice.security;

import com.karius.productservice.common.exception.AppException;
import org.junit.jupiter.api.Test;

import static org.assertj.core.api.Assertions.assertThatThrownBy;

class InternalServiceKeyVerifierTest {

    @Test
    void acceptsMatchingConfiguredKey() {
        new InternalServiceKeyVerifier("test-service-key")
                .verify("test-service-key");
    }

    @Test
    void failsClosedWhenKeyIsNotConfigured() {
        assertThatThrownBy(() ->
                new InternalServiceKeyVerifier("").verify("")
        ).isInstanceOf(AppException.class);
    }

    @Test
    void rejectsWrongKey() {
        assertThatThrownBy(() ->
                new InternalServiceKeyVerifier("expected").verify("wrong")
        ).isInstanceOf(AppException.class);
    }
}
