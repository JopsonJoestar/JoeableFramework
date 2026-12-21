package com.joeableframework.ecwms.pda.common.network

import com.google.gson.reflect.TypeToken
import com.joeableframework.ecwms.pda.modules.locin.InboundJob
import org.junit.Assert.*
import org.junit.Test

class WebsiteTest {
    @Test
    fun serverRootAllowsHttpOnlyForDebugAndNeverAcceptsCredentials() {
        assertEquals("https://example.org/base/", WebsiteClient.normalize("https://example.org/base", false))
        assertEquals("http://10.0.2.2:18081/", WebsiteClient.normalize("http://10.0.2.2:18081", true))
        assertThrows(IllegalArgumentException::class.java) { WebsiteClient.normalize("http://example.org", false) }
        assertThrows(IllegalArgumentException::class.java) { WebsiteClient.normalize("https://user@example.org", true) }
        assertThrows(IllegalArgumentException::class.java) { WebsiteClient.normalize("https://example.org?q=1", true) }
    }

    @Test
    fun permissionsAreScopedToTheHandheldApplication() {
        val staff = Identity("r", "u", "姓名", "组织", "岗位", "002")
        val context = LoginContext(staff, setOf("Ecwms:Locin:JobAct:Receive", "Ecwms:Pda:Locin:Putaway"), null)
        assertFalse(context.allows("Locin", "Receive"))
        assertTrue(context.allows("Locin", "Putaway"))
        assertFalse(context.allows("Locin", "ForceComplete"))
    }

    @Test
    fun serverValuesKeepPrecisionAndStringCodes() {
        val type = object : TypeToken<ResultBody<List<InboundJob>>>() {}.type
        val body = """{"code":0,"data":[{"locinJobNo":"001","taskQty":123456789012.123456,"version":2,"locinStatus":35}]}"""
        val result = WebsiteClient.json.fromJson<ResultBody<List<InboundJob>>>(body, type).requireData().single()
        assertEquals("001", result.locinJobNo)
        assertEquals("123456789012.123456", result.taskQty?.toPlainString())
        assertEquals(35, result.locinStatus)
    }

    @Test
    fun validationFailureTakesPrecedenceOverSuccessType() {
        val type = object : TypeToken<ResultBody<String>>() {}.type
        val body = """{"code":4002,"message":"参数错误","data":{"errors":[{"field":"qty","message":"数量不能为空"}]}}"""
        val result = WebsiteClient.json.fromJson<ResultBody<String>>(body, type)
        assertEquals("数量不能为空", assertThrows(BusinessFailure::class.java) { result.check() }.message)
        WebsiteClient.json.fromJson<ResultBody<String>>("""{"code":0}""", type).check()
    }
}
