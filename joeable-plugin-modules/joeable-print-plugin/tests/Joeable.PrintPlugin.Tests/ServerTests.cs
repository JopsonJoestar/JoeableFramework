using System.Net;
using System.Net.WebSockets;
using System.Text.Json;
using Microsoft.Extensions.Logging.Abstractions;
using Xunit;

namespace Joeable.PrintPlugin.Tests;

public sealed class ServerTests
{
    [Fact] public async Task RealWsAcceptsSignedJobAndReconnectQueriesWithoutReprinting()
    {
        using var folder = new TestDirectory(); using var f = new PrintFixture();
        var backend = new QueueTests.FakeBackend();
        using var queue = new PrintQueue(new AgentStore(folder.Root), () => f.Settings, backend, NullLogger.Instance);
        await using var server = new AgentServer(() => f.Settings, queue, NullLoggerProvider.Instance, 0);
        await server.StartAsync();
        var address = new Uri(server.Addresses.Single().Replace("http://", "ws://") + "/print");
        using (var socket = Client(f.Origin))
        {
            await socket.ConnectAsync(address, CancellationToken.None);
            var hello = await Request(socket, "hello", new { }); Assert.Equal(f.Settings.ClientId, hello.GetProperty("data").GetProperty("clientId").GetString());
            var profiles = await Request(socket, "getProfiles", new { });
            Assert.True(profiles.GetProperty("ok").GetBoolean()); Assert.Equal(f.Profile.ProfileId, profiles.GetProperty("data")[0].GetProperty("profileId").GetString());
            Assert.Equal("127.0.0.1", address.Host); Assert.Equal("ws", address.Scheme);
            var response = await Request(socket, "submitPrint", f.Package()); Assert.True(response.GetProperty("ok").GetBoolean());
            await socket.CloseAsync(WebSocketCloseStatus.NormalClosure, "模拟断开", CancellationToken.None);
        }
        using var again = Client(f.Origin); await again.ConnectAsync(address, CancellationToken.None);
        JsonElement query = default;
        for (var i = 0; i < 100; i++)
        {
            query = await Request(again, "getJob", new { requestId = f.Manifest.RequestId });
            if (query.GetProperty("data").GetProperty("state").GetString() == "SUBMITTED") break;
            await Task.Delay(20);
        }
        Assert.Equal("SUBMITTED", query.GetProperty("data").GetProperty("state").GetString()); Assert.Equal(1, backend.Calls);
        await Request(again, "submitPrint", f.Package()); Assert.Equal(1, backend.Calls);
        await again.CloseAsync(WebSocketCloseStatus.NormalClosure, "完成", CancellationToken.None);
    }
    [Theory] [InlineData(null)] [InlineData("https://unknown.example.test")] [InlineData("null")]
    public async Task MissingAndUnknownOriginCannotConnect(string? origin)
    {
        using var folder = new TestDirectory(); using var f = new PrintFixture();
        using var queue = new PrintQueue(new AgentStore(folder.Root), () => f.Settings, new QueueTests.FakeBackend(), NullLogger.Instance);
        await using var server = new AgentServer(() => f.Settings, queue, NullLoggerProvider.Instance, 0);
        await server.StartAsync(); using var client = Client(origin);
        await Assert.ThrowsAsync<WebSocketException>(() => client.ConnectAsync(new Uri(server.Addresses.Single().Replace("http://", "ws://") + "/print"), CancellationToken.None));
        Assert.Equal(HttpStatusCode.Forbidden, client.HttpStatusCode);
    }
    [Fact] public async Task RevocationAlsoBlocksAlreadyEstablishedConnection()
    {
        using var folder = new TestDirectory(); using var f = new PrintFixture();
        var settings = f.Settings;
        using var queue = new PrintQueue(new AgentStore(folder.Root), () => settings, new QueueTests.FakeBackend(), NullLogger.Instance);
        await using var server = new AgentServer(() => settings, queue, NullLoggerProvider.Instance, 0);
        await server.StartAsync(); using var client = Client(f.Origin);
        await client.ConnectAsync(new Uri(server.Addresses.Single().Replace("http://", "ws://") + "/print"), CancellationToken.None);
        Assert.True((await Request(client, "hello", new { })).GetProperty("ok").GetBoolean());
        settings = settings with { Sites = [] };
        var rejected = await Request(client, "getJob", new { requestId = f.Manifest.RequestId });
        Assert.False(rejected.GetProperty("ok").GetBoolean()); Assert.Contains("移除", rejected.GetProperty("error").GetString());
        await client.CloseAsync(WebSocketCloseStatus.NormalClosure, "完成", CancellationToken.None);
    }
    private static ClientWebSocket Client(string? origin)
    {
        var socket = new ClientWebSocket(); if (origin is not null) socket.Options.SetRequestHeader("Origin", origin);
        socket.Options.CollectHttpResponseDetails = true;
        return socket;
    }
    private static async Task<JsonElement> Request(ClientWebSocket socket, string action, object payload)
    {
        using var timeout = new CancellationTokenSource(TimeSpan.FromSeconds(10));
        var bytes = JsonSerializer.SerializeToUtf8Bytes(new { protocolVersion = 1, requestId = Guid.NewGuid().ToString("N"), action, payload }, Wire.Json);
        await socket.SendAsync(bytes.AsMemory(), WebSocketMessageType.Text, true, timeout.Token);
        using var stream = new MemoryStream(); var buffer = new byte[65536];
        while (true) { var result = await socket.ReceiveAsync(buffer.AsMemory(), timeout.Token); stream.Write(buffer, 0, result.Count); if (result.EndOfMessage) break; }
        using var json = JsonDocument.Parse(stream.ToArray()); return json.RootElement.Clone();
    }
}
