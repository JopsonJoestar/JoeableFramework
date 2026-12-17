package com.joeableframework.core.handler;

import com.joeableframework.core.domain.page.PageQuery;
import com.joeableframework.core.domain.result.R;
import com.joeableframework.core.domain.result.ResultCode;
import com.joeableframework.core.exception.BusinessException;
import com.joeableframework.core.exception.InvalidArgumentException;
import com.joeableframework.core.exception.ServiceUnavailableException;
import jakarta.validation.Valid;
import jakarta.validation.constraints.Min;
import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.Pattern;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.params.ParameterizedTest;
import org.junit.jupiter.params.provider.CsvSource;
import org.junit.jupiter.params.provider.EnumSource;
import org.springframework.http.HttpHeaders;
import org.springframework.http.HttpStatus;
import org.springframework.http.HttpStatusCode;
import org.springframework.http.MediaType;
import org.springframework.http.ResponseEntity;
import org.springframework.mock.web.MockHttpServletRequest;
import org.springframework.mock.web.MockHttpServletResponse;
import org.springframework.test.web.servlet.MockMvc;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.RequestBody;
import org.springframework.web.bind.annotation.RequestHeader;
import org.springframework.web.bind.annotation.RequestParam;
import org.springframework.web.bind.annotation.RestController;
import org.springframework.web.context.request.ServletWebRequest;
import org.springframework.web.context.request.async.AsyncRequestTimeoutException;
import org.springframework.web.multipart.MaxUploadSizeExceededException;
import org.springframework.web.server.ResponseStatusException;

import static org.hamcrest.Matchers.containsString;
import static org.hamcrest.Matchers.not;
import static org.hamcrest.Matchers.nullValue;
import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertNull;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.get;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.post;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.content;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.header;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.jsonPath;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.status;
import static org.springframework.test.web.servlet.setup.MockMvcBuilders.standaloneSetup;

class GlobalExceptionHandlerTest {

    private final MockMvc mvc = standaloneSetup(new FailureController())
            .setControllerAdvice(new GlobalExceptionHandler()).build();

    @Test
    void returnsNonCacheableServiceErrorWithoutInternalDetails() throws Exception {
        mvc.perform(get("/unavailable"))
                .andExpect(status().isOk())
                .andExpect(header().string(HttpHeaders.CACHE_CONTROL, "no-store"))
                .andExpect(jsonPath("$.code").value(5003))
                .andExpect(jsonPath("$.message").value("服务暂不可用"))
                .andExpect(content().string(not(containsString("internal"))));
    }

    @ParameterizedTest
    @EnumSource(value = ResultCode.class, names = "SUCCESS", mode = EnumSource.Mode.EXCLUDE)
    void preservesBusinessFailureCodes(ResultCode resultCode) throws Exception {
        mvc.perform(get("/business").param("resultCode", resultCode.name()))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.code").value(resultCode.getCode()))
                .andExpect(jsonPath("$.message").value(resultCode.getMessage()));
    }

    @ParameterizedTest
    @CsvSource({
            "400, 4000", "401, 4001", "402, 4002", "403, 4003", "404, 4004", "405, 4005",
            "407, 4007", "408, 4008", "409, 4009", "410, 4010", "411, 4011", "412, 4012",
            "413, 4013", "414, 4014", "415, 4015", "416, 4016", "417, 4017", "421, 4021",
            "422, 4022", "423, 4023", "424, 4024", "425, 4025", "426, 4026", "428, 4028",
            "429, 4029", "431, 4031", "451, 4051",
            "500, 5000", "501, 5001", "502, 5002", "503, 5003", "504, 5004", "505, 5005",
            "506, 5006", "507, 5007", "508, 5008", "511, 5011",
            "418, 4000", "419, 4000", "499, 4000", "509, 5000", "510, 5000", "599, 5000"
    })
    void classifiesMvcStatusBeforeReturningHttpOk(int statusCode, int expectedCode) throws Exception {
        mvc.perform(get("/framework").param("status", Integer.toString(statusCode)))
                .andExpect(status().isOk())
                .andExpect(header().string(HttpHeaders.CACHE_CONTROL, "no-store"))
                .andExpect(jsonPath("$.code").value(expectedCode))
                .andExpect(content().string(not(containsString("internal reason"))));
    }

    @Test
    void mapsUploadLimitAndAsyncTimeoutUsingSpringStatus() throws Exception {
        mvc.perform(post("/upload"))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.code").value(4013))
                .andExpect(jsonPath("$.message").value("请求内容过大"));
        mvc.perform(get("/async-timeout"))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.code").value(5003))
                .andExpect(jsonPath("$.message").value("服务暂不可用"));
    }

    @Test
    void hidesUnexpectedFailures() throws Exception {
        mvc.perform(get("/unknown")).andExpect(status().isOk())
                .andExpect(jsonPath("$.code").value(5199))
                .andExpect(content().string(not(containsString("internal"))));
    }

    @Test
    void classifiesMvcErrorsBeforeWritingTheStandardBody() throws Exception {
        mvc.perform(get("/missing")).andExpect(status().isOk())
                .andExpect(jsonPath("$.code").value(4004));
        mvc.perform(get("/page")).andExpect(status().isOk())
                .andExpect(header().string(HttpHeaders.ALLOW, containsString("POST")))
                .andExpect(jsonPath("$.code").value(4005));
        mvc.perform(post("/page").contentType(MediaType.TEXT_PLAIN).content("secret-value"))
                .andExpect(status().isOk()).andExpect(jsonPath("$.code").value(4015))
                .andExpect(content().string(not(containsString("secret-value"))));
    }

    @Test
    void preservesExplicitHttpResponsesAndNegotiationFailures() throws Exception {
        mvc.perform(get("/custom")).andExpect(status().isConflict())
                .andExpect(content().string("custom"));
        mvc.perform(get("/framework").param("status", "406"))
                .andExpect(status().isNotAcceptable()).andExpect(content().string(""));
        mvc.perform(get("/json").accept(MediaType.APPLICATION_XML))
                .andExpect(status().isNotAcceptable()).andExpect(content().string(""));
    }

    @Test
    void doesNotReplaceACommittedResponse() throws Exception {
        var response = new MockHttpServletResponse();
        response.setStatus(202);
        response.getWriter().write("already sent");
        response.flushBuffer();
        var request = new ServletWebRequest(new MockHttpServletRequest(), response);
        assertNull(new GlobalExceptionHandler().handleServiceUnavailableException(
                new ServiceUnavailableException("offline"), request));
        assertEquals(202, response.getStatus());
        assertEquals("already sent", response.getContentAsString());
    }

    @Test
    void returnsFieldPathsForBothObjectAndMethodValidation() throws Exception {
        mvc.perform(post("/page").contentType(MediaType.APPLICATION_JSON).content("""
                        {"page":0}
                        """))
                .andExpect(status().isOk()).andExpect(jsonPath("$.code").value(4000))
                .andExpect(jsonPath("$.data.errors.length()").value(2))
                .andExpect(jsonPath("$.data.errors[0].field").value("page"))
                .andExpect(jsonPath("$.data.errors[1].field").value("pageSize"));
        mvc.perform(get("/params").param("publicName", " ").param("limit", "0"))
                .andExpect(status().isOk()).andExpect(jsonPath("$.code").value(4000))
                .andExpect(jsonPath("$.data.errors.length()").value(2))
                .andExpect(jsonPath("$.data.errors[0].field").value("limit"))
                .andExpect(jsonPath("$.data.errors[1].field").value("publicName"))
                .andExpect(jsonPath("$.data.errors[1].message").value("名称不能为空"));
        mvc.perform(get("/params").param("publicName", "private-value").param("limit", "1"))
                .andExpect(status().isOk()).andExpect(jsonPath("$.code").value(4000))
                .andExpect(jsonPath("$.data.errors[0].field").value("publicName"))
                .andExpect(content().string(not(containsString("private-value"))))
                .andExpect(content().string(not(containsString("[A-Z]+"))));
    }

    @Test
    void distinguishesMissingParametersAndConversionErrorsWithoutEchoingValues() throws Exception {
        mvc.perform(get("/header"))
                .andExpect(status().isOk()).andExpect(jsonPath("$.code").value(4101))
                .andExpect(jsonPath("$.data.errors[0].field").value("X-Client"));
        mvc.perform(get("/header").header("X-Client", " "))
                .andExpect(status().isOk()).andExpect(jsonPath("$.code").value(4000))
                .andExpect(jsonPath("$.data.errors[0].field").value("X-Client"));
        mvc.perform(get("/params").param("limit", "2"))
                .andExpect(status().isOk()).andExpect(jsonPath("$.code").value(4101))
                .andExpect(jsonPath("$.data.errors[0].field").value("publicName"));
        mvc.perform(get("/params").param("publicName", "X").param("limit", "secret-value"))
                .andExpect(status().isOk()).andExpect(jsonPath("$.code").value(4000))
                .andExpect(jsonPath("$.data.errors[0].field").value("limit"))
                .andExpect(content().string(not(containsString("secret-value"))));
        mvc.perform(post("/page").contentType(MediaType.APPLICATION_JSON).content("""
                        {"page":"secret-value","pageSize":10}
                        """))
                .andExpect(status().isOk()).andExpect(jsonPath("$.code").value(4000))
                .andExpect(jsonPath("$.data.errors[0].field").value("page"))
                .andExpect(content().string(not(containsString("secret-value"))));
    }

    @Test
    void handlesMalformedJsonAndExplicitFormErrors() throws Exception {
        mvc.perform(post("/page").contentType(MediaType.APPLICATION_JSON).content("{"))
                .andExpect(status().isOk()).andExpect(jsonPath("$.code").value(4000))
                .andExpect(jsonPath("$.data.errors[0].field").value(nullValue()))
                .andExpect(content().string(not(containsString("Exception"))));
        mvc.perform(get("/invalid"))
                .andExpect(status().isOk()).andExpect(jsonPath("$.code").value(4000))
                .andExpect(jsonPath("$.data.errors[0].field").value(nullValue()))
                .andExpect(jsonPath("$.data.errors[0].message").value("不能同时提交两种筛选条件"));
    }

    @Test
    void doesNotExposeReturnValueValidationFailures() throws Exception {
        mvc.perform(get("/invalid-return"))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.code").value(5000))
                .andExpect(jsonPath("$.data").doesNotExist());
    }

    @RestController
    static class FailureController {

        @GetMapping("/custom")
        ResponseEntity<String> custom() {
            return ResponseEntity.status(HttpStatus.CONFLICT).body("custom");
        }

        @GetMapping(value = "/json", produces = MediaType.APPLICATION_JSON_VALUE)
        R<Void> json() {
            return R.ok();
        }

        @PostMapping("/page")
        R<Void> page(@Valid @RequestBody PageQuery query) {
            return R.ok();
        }

        @GetMapping("/params")
        R<Void> params(@RequestParam("publicName") @NotBlank(message = "名称不能为空") @Pattern(regexp = "[A-Z]+") String name,
                       @RequestParam("limit") @Min(1) Integer limit) {
            return R.ok();
        }

        @GetMapping("/header")
        R<Void> header(@RequestHeader("X-Client") @NotBlank String client) {
            return R.ok();
        }

        @GetMapping("/invalid")
        R<Void> invalid() {
            throw new InvalidArgumentException(null, "不能同时提交两种筛选条件");
        }

        @GetMapping("/invalid-return")
        @Min(1)
        Integer invalidReturn() {
            return 0;
        }

        @GetMapping("/unavailable")
        R<Void> unavailable() {
            throw new ServiceUnavailableException("internal service", new IllegalStateException("internal cause"));
        }

        @PostMapping("/upload")
        R<Void> upload() {
            throw new MaxUploadSizeExceededException(1024);
        }

        @GetMapping("/async-timeout")
        R<Void> asyncTimeout() {
            throw new AsyncRequestTimeoutException();
        }

        @GetMapping("/framework")
        R<Void> framework(@RequestParam("status") int status) {
            throw new ResponseStatusException(HttpStatusCode.valueOf(status), "internal reason");
        }

        @GetMapping("/business")
        R<Void> business(@RequestParam("resultCode") ResultCode resultCode) {
            throw new BusinessException(resultCode);
        }

        @GetMapping("/unknown")
        R<Void> unknown() {
            throw new IllegalStateException("internal exception");
        }
    }
}
