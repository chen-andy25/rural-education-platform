package com.example.rural_education_platform.filter;

import com.fasterxml.jackson.databind.ObjectMapper;
import org.junit.jupiter.api.Test;
import org.springframework.mock.web.MockHttpServletRequest;
import org.springframework.mock.web.MockHttpServletResponse;

import static org.assertj.core.api.Assertions.assertThat;

class RateLimitFilterTest {

    @Test
    void chatRateLimitNormalizesPathAndUsesSlidingWindow() throws Exception {
        RateLimitFilter filter = new RateLimitFilter(
                new ObjectMapper(),
                "10/1m",
                "10/1m",
                "10/1m",
                "2/1s",
                "10/1m");

        MockHttpServletResponse first = invoke(filter, "/student/chat/send/", "10.0.0.8");
        MockHttpServletResponse second = invoke(filter, "/student/chat/send", "10.0.0.8");
        MockHttpServletResponse blocked = invoke(filter, "/student/chat/send", "10.0.0.8");

        assertThat(first.getStatus()).isEqualTo(204);
        assertThat(second.getStatus()).isEqualTo(204);
        assertThat(blocked.getStatus()).isEqualTo(429);
        assertThat(blocked.getHeader("Retry-After")).isEqualTo("1");

        Thread.sleep(1100L);

        MockHttpServletResponse afterWindow = invoke(filter, "/student/chat/send", "10.0.0.8");
        assertThat(afterWindow.getStatus()).isEqualTo(204);
    }

    private MockHttpServletResponse invoke(RateLimitFilter filter, String path, String remoteAddr) throws Exception {
        MockHttpServletRequest request = new MockHttpServletRequest("POST", path);
        request.setRemoteAddr(remoteAddr);
        MockHttpServletResponse response = new MockHttpServletResponse();
        filter.doFilter(request, response, (req, res) -> ((jakarta.servlet.http.HttpServletResponse) res).setStatus(204));
        return response;
    }
}
