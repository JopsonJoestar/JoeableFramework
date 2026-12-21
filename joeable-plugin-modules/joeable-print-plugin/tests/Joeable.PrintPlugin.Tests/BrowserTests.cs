using System.Diagnostics;
using System.Text.Json;
using Microsoft.Extensions.Logging.Abstractions;
using Xunit;

namespace Joeable.PrintPlugin.Tests;

public sealed class BrowserTests
{
    [Fact] public async Task ChromeAndEdgeHttpsRequireLocalAccessPermissionAndReconnectWithoutDuplicateSubmission()
    {
        using var folder = new TestDirectory(); using var f = new PrintFixture();
        var backend = new QueueTests.FakeBackend();
        using var queue = new PrintQueue(new AgentStore(folder.Root), () => f.Settings, backend, NullLogger.Instance);
        await using var server = new AgentServer(() => f.Settings, queue, NullLoggerProvider.Instance, 0); await server.StartAsync();
        var root = new DirectoryInfo(AppContext.BaseDirectory);
        while (root is not null && !Directory.Exists(Path.Combine(root.FullName, "joeable-frontend-modules"))) root = root.Parent;
        Assert.NotNull(root);
        var fixture = Path.Combine(folder.Root, "browser.json");
        await File.WriteAllBytesAsync(fixture, JsonSerializer.SerializeToUtf8Bytes(new { f.Origin, f.Settings.ClientId, f.Manifest.RequestId, package = f.Package() }, Wire.Json));
        var output = Path.Combine(AppContext.BaseDirectory, ".artifacts"); Directory.CreateDirectory(output);
        var start = new ProcessStartInfo("node") { UseShellExecute = false, RedirectStandardOutput = true, RedirectStandardError = true, CreateNoWindow = true };
        foreach (var arg in new[] { Path.Combine(root!.FullName, "joeable-plugin-modules/joeable-print-plugin/tests/https-loopback.browser.mjs"), fixture,
            server.Addresses.Single().Replace("http://", "ws://") + "/print", root.FullName, Path.Combine(output, "https-loopback.json") }) start.ArgumentList.Add(arg);
        using var process = Process.Start(start)!; var stdout = process.StandardOutput.ReadToEndAsync(); var stderr = process.StandardError.ReadToEndAsync();
        using var timeout = new CancellationTokenSource(TimeSpan.FromSeconds(55));
        try { await process.WaitForExitAsync(timeout.Token); }
        catch { process.Kill(true); throw; }
        Assert.True(process.ExitCode == 0, await stdout + await stderr); Assert.Equal(1, backend.Calls);
    }
}
