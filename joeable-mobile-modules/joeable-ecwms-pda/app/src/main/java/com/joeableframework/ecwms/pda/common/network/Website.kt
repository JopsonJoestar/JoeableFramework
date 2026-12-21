package com.joeableframework.ecwms.pda.common.network

import com.google.gson.GsonBuilder
import com.google.gson.JsonDeserializer
import com.joeableframework.ecwms.pda.BuildConfig
import com.joeableframework.ecwms.pda.modules.locin.*
import com.joeableframework.ecwms.pda.modules.locner.CountApi
import com.joeableframework.ecwms.pda.modules.locner.OperationApi
import com.joeableframework.ecwms.pda.modules.locout.OutboundApi
import com.joeableframework.ecwms.pda.modules.query.QueryApi
import okhttp3.HttpUrl.Companion.toHttpUrlOrNull
import okhttp3.OkHttpClient
import okhttp3.ResponseBody
import retrofit2.Retrofit
import retrofit2.converter.gson.GsonConverterFactory
import retrofit2.http.*
import java.lang.reflect.ParameterizedType
import java.util.concurrent.TimeUnit

class BusinessFailure(val code: Int, message: String) : Exception(message)

class ResultBody<T>(val code: Int?, val data: T?, val message: String?) {
    fun check() {
        if (code != 0) throw BusinessFailure(code ?: -1, message ?: "服务器返回的数据无效")
    }

    fun requireData(): T {
        check()
        return data ?: throw BusinessFailure(-1, "服务器未返回所需数据")
    }
}

class Login(
    val status: String, val accessToken: String?, val loginTicket: String?, val rightsOptions: List<Identity>?
)

class Identity(
    val sysRightsId: String,
    val sysUserCode: String,
    val sysUserName: String,
    val sysOrgName: String,
    val sysRoleName: String,
    val sysRoleCode: String
)

class LoginContext(val currentRights: Identity, val permissions: Set<String>, val avatarFileId: String?) {
    fun allows(module: String, action: String): Boolean = currentRights.sysRoleCode == "001" ||
        "Ecwms:Pda:$module:$action" in permissions
}

class Warehouse(val warehouseId: String, val warehouseName: String, val warehouseCode: String)

suspend fun authorizedWarehouses(context: LoginContext, api: Website): List<Warehouse> = when {
    context.allows("Common", "Warehouses") -> api.commonWarehouses().requireData()
    context.allows("Locin", "Warehouses") -> api.warehouses().requireData()
    else -> emptyList()
}

class Profile(
    val sysUserName: String, val sysUserMobile: String?, val sysUserEmail: String?, val sysUserCode: String
)

interface Website : QueryApi, OperationApi, CountApi, OutboundApi {
    @POST("system/login/sign-in")
    suspend fun login(@Body credentials: Map<String, String>): ResultBody<Login>

    @GET("system/login/context")
    suspend fun context(): ResultBody<LoginContext>

    @POST("system/login/sign-out")
    suspend fun logout(): ResultBody<Any>

    @GET("system/profile/detail")
    suspend fun profile(): ResultBody<Profile>

    @GET("system/profile/avatar")
    suspend fun avatar(): ResponseBody

    @POST("system/profile/change-pwd")
    suspend fun password(@Body values: Map<String, String>): ResultBody<Any>

    @GET("pda/locin/warehouses")
    suspend fun warehouses(): ResultBody<List<Warehouse>>

    @GET("pda/common/warehouses")
    suspend fun commonWarehouses(): ResultBody<List<Warehouse>>

    @GET("pda/locin/jobs")
    suspend fun jobs(
        @Query("warehouseId") id: String, @Query("keyword") keyword: String?,
        @Query("type") type: String,
        @Query("page") page: Int, @Query("pageSize") pageSize: Int
    ): ResultBody<JobPage>

    @GET("pda/locin/scan-job")
    suspend fun scanJob(@Query("warehouseId") id: String, @Query("locinJobNo") code: String): ResultBody<InboundJob>

    @GET("pda/locin/scan-sku")
    suspend fun scanSku(@Query("locinJobId") id: String, @Query("barcode") code: String): ResultBody<List<ScanTask>>

    @GET("pda/locin/scan-pallet")
    suspend fun scanPallet(@Query("locinJobId") id: String, @Query("palletNo") pallet: String): ResultBody<List<ScanTask>>

    @GET("pda/locin/scan-bin")
    suspend fun scanBin(@Query("warehouseId") id: String, @Query("barcode") code: String): ResultBody<Bin>

    @GET("pda/locin/pending-putaway")
    suspend fun pending(
        @Query("locinJobId") id: String,
        @Query("barcode") barcode: String? = null,
        @Query("palletNo") pallet: String? = null
    ): ResultBody<List<PendingStock>>

    @GET("pda/locin/records")
    suspend fun records(@Query("locinJobId") id: String, @Query("type") type: String): ResultBody<List<RecordRow>>

    @POST("pda/locin/receive")
    suspend fun receive(@Body param: Receipt): ResultBody<String>

    @POST("pda/locin/force-complete")
    suspend fun forceComplete(@Body param: ForceComplete): ResultBody<Any>

    @POST("pda/locin/putaway")
    suspend fun putaway(@Body param: Putaway): ResultBody<String>
}

object WebsiteClient {
    // 字段校验失败时 data 是 ValidationResult，不能按业务成功时的类型解析。
    internal val json = GsonBuilder().registerTypeAdapter(ResultBody::class.java,
        JsonDeserializer<ResultBody<*>> { body, type, context ->
            val root = body.asJsonObject
            val code = root.get("code")?.asInt
            val data = root.get("data")
            val message = root.get("message")?.takeUnless { it.isJsonNull }?.asString
            if (code == 0) {
                val argument = (type as ParameterizedType).actualTypeArguments.single()
                ResultBody(code, context.deserialize<Any?>(data, argument), message)
            } else {
                val error = data?.takeIf { it.isJsonObject }?.asJsonObject?.getAsJsonArray("errors")
                    ?.firstOrNull()?.asJsonObject?.get("message")?.asString
                ResultBody(code, null, error ?: message)
            }
        }
    ).create()
    private val http = OkHttpClient.Builder()
        .followRedirects(false)
        .retryOnConnectionFailure(false)
        .callTimeout(30, TimeUnit.SECONDS)
        .build()

    fun normalize(address: String, debug: Boolean = BuildConfig.DEBUG): String {
        val url = address.trim().toHttpUrlOrNull()
        require(url != null && url.username.isEmpty() && url.password.isEmpty() &&
            url.query == null && url.fragment == null) { "请输入完整的服务地址，不要包含账号、密码、参数或片段" }
        require(debug || url.isHttps) { "正式环境需要使用 HTTPS 地址" }
        return url.toString().trimEnd('/') + "/"
    }

    fun connect(address: String, token: String? = null): Website {
        val client = if (token == null) http else http.newBuilder().addInterceptor { chain ->
            chain.proceed(chain.request().newBuilder().header("Authorization", "Bearer $token").build())
        }.build()
        // 只为查询恢复失效的空闲连接。确认收货、上架等写入由操作员按原执行键重试。
        val reader = client.newBuilder().retryOnConnectionFailure(true).build()
        return Retrofit.Builder()
            .baseUrl(normalize(address))
            .callFactory { request ->
                if (request.method == "GET") reader.newCall(request) else client.newCall(request)
            }
            .addConverterFactory(GsonConverterFactory.create(json))
            .build().create(Website::class.java)
    }
}
