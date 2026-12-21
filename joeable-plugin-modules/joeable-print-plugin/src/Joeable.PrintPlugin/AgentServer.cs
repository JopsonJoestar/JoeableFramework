using System.Net;
using System.Net.WebSockets;
using System.Text.Json;
using Microsoft.AspNetCore.Builder;
using Microsoft.AspNetCore.Hosting;
using Microsoft.AspNetCore.Http;
using Microsoft.Extensions.Logging;

namespace Joeable.PrintPlugin;

public sealed class AgentServer : IAsyncDisposable
{
    private readonly WebApplication app;
    private readonly SemaphoreSlim connectionLimit = new(4, 4);
    public AgentServer(Func<AgentSettings> settings, PrintQueue queue, ILoggerProvider logs, int port = 19989)
    {
        var builder = WebApplication.CreateSlimBuilder(new WebApplicationOptions { Args = [] });
        builder.Logging.ClearProviders(); builder.Logging.AddProvider(logs);
        builder.WebHost.ConfigureKestrel(k =>
        {
            k.Listen(IPAddress.Loopback, port);
        });
        app = builder.Build();
        app.UseWebSockets(new WebSocketOptions { KeepAliveInterval = TimeSpan.FromSeconds(20) });
        app.Map("/print", async context =>
        {
            var origin = context.Request.Headers.Origin.ToString();
            var config = settings();
            try { Wire.Origin(origin); }
            catch (InvalidDataException) { context.Response.StatusCode = 403; return; }
            if (!config.Sites.Any(s => s.Origin == origin) || !context.WebSockets.IsWebSocketRequest
                || context.Connection.RemoteIpAddress is not { } remote || !IPAddress.IsLoopback(remote) || !await connectionLimit.WaitAsync(0))
            { context.Response.StatusCode = 403; return; }
            try
            {
                using var socket = await context.WebSockets.AcceptWebSocketAsync();
                while (socket.State == WebSocketState.Open && !context.RequestAborted.IsCancellationRequested)
                {
                    string? requestId = null;
                    string action = "unknown", outcome = "INTERRUPTED";
                    string? taskId = null;
                    System.Diagnostics.Stopwatch? elapsed = null;
                    try
                    {
                        using var deadline = CancellationTokenSource.CreateLinkedTokenSource(context.RequestAborted);
                        deadline.CancelAfter(TimeSpan.FromMinutes(2));
                        var message = await Receive(socket, deadline.Token);
                        if (message is null) break;
                        elapsed = System.Diagnostics.Stopwatch.StartNew();
                        var request = JsonSerializer.Deserialize<SocketRequest>(message, Wire.Json) ?? throw new InvalidDataException("请求为空");
                        requestId = request.RequestId;
                        action = request.Action is "hello" or "getPrinters" or "getProfiles" or "submitPrint" or "getJob" ? request.Action : "unknown";
                        if (request.ProtocolVersion != 1 || !Wire.IsId(requestId)) throw new InvalidDataException("协议版本或请求编号无效");
                        if (!settings().Sites.Any(s => s.Origin == origin)) throw new InvalidDataException("业务来源配置已移除，请重新连接");
                        object? result = request.Action switch
                        {
                            "hello" => new { protocolVersion = 1, clientId = settings().ClientId, maxPdfBytes = Wire.MaxPdfBytes, maxPages = 500 },
                            "getPrinters" => WindowsPrinting.GetPrinters(),
                            "getProfiles" => settings().Profiles.Select(p => new { profileId = p.ProfileId, profileHash = p.Digest(), p.Name, p.PrinterName, p.Width, p.Height }).ToArray(),
                            "submitPrint" => queue.Submit(request.Payload.Deserialize<PrintPackage>(Wire.Json) ?? throw new InvalidDataException("打印包为空"), origin),
                            "getJob" => FindJob(request.Payload, queue, origin),
                            _ => throw new InvalidDataException("不支持的打印操作")
                        };
                        if (result is JobRecord job) taskId = job.RequestId;
                        await Send(socket, new { protocolVersion = 1, requestId, ok = true, data = result }, context.RequestAborted);
                        outcome = "RESPONSE_SENT";
                    }
                    catch (Exception ex) when (ex is not OperationCanceledException && ex is not WebSocketException)
                    {
                        var message = FileLog.FailureReason(ex);
                        if (ex is InvalidDataException or JsonException)
                            app.Logger.LogWarning(ex, "打印请求被拒绝 requestId={RequestId}", requestId);
                        else if (ex is FormatException)
                            app.Logger.LogWarning(ex, "打印请求被拒绝 requestId={RequestId}", requestId);
                        else app.Logger.LogError(ex, "打印代理请求失败 requestId={RequestId}", requestId);
                        await Send(socket, new { protocolVersion = 1, requestId, ok = false, error = message }, context.RequestAborted);
                        outcome = ex is InvalidDataException or FormatException or JsonException ? "BUSINESS_FAILURE" : "ERROR";
                    }
                    finally
                    {
                        if (elapsed is not null) app.Logger.Log(action == "getJob" ? LogLevel.Debug : LogLevel.Information,
                            "打印代理请求结束 requestId={RequestId} action={Action} taskId={TaskId} result={Result} costMs={CostMs}",
                            Wire.IsId(requestId) ? requestId : "invalid", action, taskId, outcome, elapsed.ElapsedMilliseconds);
                    }
                }
                if (socket.State is WebSocketState.Open or WebSocketState.CloseReceived)
                    await socket.CloseAsync(WebSocketCloseStatus.NormalClosure, "连接结束", CancellationToken.None);
            }
            catch (Exception ex) when (ex is OperationCanceledException or WebSocketException)
            { app.Logger.LogInformation("打印连接已结束 origin={Origin}", origin); }
            finally { connectionLimit.Release(); }
        });
    }
    private static JobRecord? FindJob(JsonElement payload, PrintQueue queue, string origin)
    {
        if (!payload.TryGetProperty("requestId", out var value) || !Wire.IsId(value.GetString())) throw new InvalidDataException("任务编号无效");
        return queue.Get(value.GetString()!, origin);
    }
    private static async Task<byte[]?> Receive(WebSocket socket, CancellationToken cancellation)
    {
        using var output = new MemoryStream();
        var buffer = new byte[64 * 1024];
        while (true)
        {
            var result = await socket.ReceiveAsync(buffer.AsMemory(), cancellation);
            if (result.MessageType == WebSocketMessageType.Close) return null;
            if (result.MessageType != WebSocketMessageType.Text || output.Length + result.Count > Wire.MaxMessageBytes)
            { await socket.CloseAsync(WebSocketCloseStatus.MessageTooBig, "消息格式或大小无效", cancellation); return null; }
            output.Write(buffer, 0, result.Count);
            if (result.EndOfMessage) return output.ToArray();
        }
    }
    private static Task Send(WebSocket socket, object value, CancellationToken cancellation) =>
        socket.SendAsync(JsonSerializer.SerializeToUtf8Bytes(value, Wire.Json).AsMemory(), WebSocketMessageType.Text, true, cancellation).AsTask();
    public Task StartAsync(CancellationToken cancellation = default) => app.StartAsync(cancellation);
    public IReadOnlyCollection<string> Addresses => app.Urls.ToArray();
    public async ValueTask DisposeAsync() { await app.StopAsync(); await app.DisposeAsync(); connectionLimit.Dispose(); }
    private sealed record SocketRequest(int ProtocolVersion, string RequestId, string Action, JsonElement Payload);
}
