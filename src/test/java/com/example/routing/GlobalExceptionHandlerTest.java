package com.example.routing;

import com.example.routing.controller.RoutingController;
import com.example.routing.exception.GlobalExceptionHandler;
import com.example.routing.service.RoutingService;
import org.junit.jupiter.api.Test;
import org.springframework.test.web.servlet.MockMvc;

import static org.assertj.core.api.Assertions.assertThatThrownBy;
import static org.mockito.Mockito.mock;
import static org.mockito.Mockito.when;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.get;
import static org.springframework.test.web.servlet.setup.MockMvcBuilders.standaloneSetup;

class GlobalExceptionHandlerTest {

    @Test
    void doesNotTranslateUnexpectedUnsupportedOperationToBadRequest() {
        RoutingService routingService = mock(RoutingService.class);
        when(routingService.findRoute("CZE", "ITA"))
                .thenThrow(new UnsupportedOperationException("Unexpected implementation error"));
        MockMvc mockMvc = standaloneSetup(new RoutingController(routingService))
                .setControllerAdvice(new GlobalExceptionHandler())
                .build();

        assertThatThrownBy(() -> mockMvc.perform(get("/routing/CZE/ITA")))
                .hasRootCauseInstanceOf(UnsupportedOperationException.class);
    }
}
