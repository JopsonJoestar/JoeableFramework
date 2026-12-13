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
import org.springframework.http.HttpHeaders;
import org.springframework.http.HttpStatus;
import org.springframework.http.MediaType;
import org.springframework.test.web.servlet.MockMvc;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.RequestBody;
import org.springframework.web.bind.annotation.RequestHeader;
import org.springframework.web.bind.annotation.RequestParam;
import org.springframework.web.bind.annotation.RestController;
import org.springframework.web.server.ResponseStatusException;

import static org.hamcrest.Matchers.containsString;
import static org.hamcrest.Matchers.not;
import static org.hamcrest.Matchers.nullValue;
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
                .andExpect(status().isServiceUnavailable())
                .andExpect(header().string(HttpHeaders.CACHE_CONTROL, "no-store"))
                .andExpect(jsonPath("$.code").value(5001))
                .andExpect(jsonPath("$.message").value("服务暂不可用"))
                .andExpect(content().string(not(containsString("internal"))));
    }

    @Test
    void preservesOtherExceptionMappings() throws Exception {
        mvc.perform(get("/framework")).andExpect(status().isServiceUnavailable())
                .andExpect(jsonPath("$.code").value(5000));
        mvc.perform(get("/business")).andExpect(status().isOk())
                .andExpect(jsonPath("$.code").value(3002));
        mvc.perform(get("/unknown")).andExpect(status().isInternalServerError())
                .andExpect(jsonPath("$.code").value(9000));
    }

    @Test
    void returnsFieldPathsForBothObjectAndMethodValidation() throws Exception {
        mvc.perform(post("/page").contentType(MediaType.APPLICATION_JSON).content("""
                        {"page":0}
                        """))
                .andExpect(status().isBadRequest()).andExpect(jsonPath("$.code").value(1000))
                .andExpect(jsonPath("$.data.errors.length()").value(2))
                .andExpect(jsonPath("$.data.errors[0].field").value("page"))
                .andExpect(jsonPath("$.data.errors[1].field").value("pageSize"));
        mvc.perform(get("/params").param("publicName", " ").param("limit", "0"))
                .andExpect(status().isBadRequest()).andExpect(jsonPath("$.code").value(1000))
                .andExpect(jsonPath("$.data.errors.length()").value(2))
                .andExpect(jsonPath("$.data.errors[0].field").value("limit"))
                .andExpect(jsonPath("$.data.errors[1].field").value("publicName"))
                .andExpect(jsonPath("$.data.errors[1].message").value("名称不能为空"));
        mvc.perform(get("/params").param("publicName", "private-value").param("limit", "1"))
                .andExpect(status().isBadRequest())
                .andExpect(jsonPath("$.data.errors[0].field").value("publicName"))
                .andExpect(content().string(not(containsString("private-value"))))
                .andExpect(content().string(not(containsString("[A-Z]+"))));
    }

    @Test
    void distinguishesMissingParametersAndConversionErrorsWithoutEchoingValues() throws Exception {
        mvc.perform(get("/header"))
                .andExpect(status().isBadRequest()).andExpect(jsonPath("$.code").value(1001))
                .andExpect(jsonPath("$.data.errors[0].field").value("X-Client"));
        mvc.perform(get("/header").header("X-Client", " "))
                .andExpect(status().isBadRequest()).andExpect(jsonPath("$.code").value(1000))
                .andExpect(jsonPath("$.data.errors[0].field").value("X-Client"));
        mvc.perform(get("/params").param("limit", "2"))
                .andExpect(status().isBadRequest()).andExpect(jsonPath("$.code").value(1001))
                .andExpect(jsonPath("$.data.errors[0].field").value("publicName"));
        mvc.perform(get("/params").param("publicName", "X").param("limit", "secret-value"))
                .andExpect(status().isBadRequest()).andExpect(jsonPath("$.code").value(1000))
                .andExpect(jsonPath("$.data.errors[0].field").value("limit"))
                .andExpect(content().string(not(containsString("secret-value"))));
        mvc.perform(post("/page").contentType(MediaType.APPLICATION_JSON).content("""
                        {"page":"secret-value","pageSize":10}
                        """))
                .andExpect(status().isBadRequest()).andExpect(jsonPath("$.code").value(1000))
                .andExpect(jsonPath("$.data.errors[0].field").value("page"))
                .andExpect(content().string(not(containsString("secret-value"))));
    }

    @Test
    void handlesMalformedJsonAndExplicitFormErrors() throws Exception {
        mvc.perform(post("/page").contentType(MediaType.APPLICATION_JSON).content("{"))
                .andExpect(status().isBadRequest()).andExpect(jsonPath("$.code").value(1000))
                .andExpect(jsonPath("$.data.errors[0].field").value(nullValue()))
                .andExpect(content().string(not(containsString("Exception"))));
        mvc.perform(get("/invalid"))
                .andExpect(status().isBadRequest()).andExpect(jsonPath("$.code").value(1000))
                .andExpect(jsonPath("$.data.errors[0].field").value(nullValue()))
                .andExpect(jsonPath("$.data.errors[0].message").value("不能同时提交两种筛选条件"));
    }

    @Test
    void doesNotExposeReturnValueValidationFailures() throws Exception {
        mvc.perform(get("/invalid-return"))
                .andExpect(status().isInternalServerError())
                .andExpect(jsonPath("$.code").value(5000))
                .andExpect(jsonPath("$.data").doesNotExist());
    }

    @RestController
    static class FailureController {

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

        @GetMapping("/framework")
        R<Void> framework() {
            throw new ResponseStatusException(HttpStatus.SERVICE_UNAVAILABLE);
        }

        @GetMapping("/business")
        R<Void> business() {
            throw new BusinessException(ResultCode.RESOURCE_CONFLICT);
        }

        @GetMapping("/unknown")
        R<Void> unknown() {
            throw new IllegalStateException();
        }
    }
}
