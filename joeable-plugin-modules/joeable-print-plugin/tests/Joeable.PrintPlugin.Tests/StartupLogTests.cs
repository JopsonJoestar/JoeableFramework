using Xunit;

namespace Joeable.PrintPlugin.Tests;

public sealed class StartupLogTests
{
    [Fact] public void RuntimeLogKeepsCausesAndProtectsCredentials()
    {
        using var folder = new TestDirectory();
        var path = Path.Combine(folder.Root, "agent.log");
        using var provider = new FileLog(path);
        var logger = provider.CreateLogger("Test");
        Microsoft.Extensions.Logging.LoggerExtensions.LogError(logger,
            new InvalidOperationException("打印回执处理失败 password=PRIVATE_PASSWORD",
                new System.Text.Json.JsonException("打印份数格式无效 token=PRIVATE_BODY", null, 3, 7)),
            "打印失败 taskId=SAFE_ID https://user:password@host/path?token=PRIVATE_QUERY");
        var text = File.ReadAllText(path);
        Assert.Contains("taskId=SAFE_ID", text);
        Assert.Contains("打印回执处理失败", text);
        Assert.Contains("Caused by:", text);
        Assert.Contains("JsonException", text);
        Assert.Contains("打印份数格式无效", text);
        Assert.Contains("打印份数格式无效", FileLog.FailureReason(new InvalidOperationException("打印失败",
            new IOException("打印份数格式无效 password=PRIVATE_REASON"))));
        Assert.DoesNotContain("PRIVATE_", text);
        using var locked = new FileStream(path, FileMode.Open, FileAccess.ReadWrite, FileShare.None);
        Microsoft.Extensions.Logging.LoggerExtensions.LogError(logger, "写入被阻止仍应返回");
    }
    [Fact] public void CorruptConfigurationRecordsTypeAndStackWithoutConfigurationText()
    {
        using var folder = new TestDirectory();
        var store = new AgentStore(folder.Root);
        File.WriteAllText(Path.Combine(folder.Root, "settings.json"), "{DO-NOT-LEAK");
        var exception = Assert.ThrowsAny<System.Text.Json.JsonException>(() => store.ReadSettings());
        Assert.True(FileLog.TryWriteStartupFailure(store, exception));
        var log = File.ReadAllText(Path.Combine(folder.Root, "agent.log"));
        Assert.Contains("stage=初始化主窗口", log);
        Assert.Contains(exception.GetType().FullName!, log);
        Assert.Contains(nameof(AgentStore.ReadSettings), log);
        Assert.DoesNotContain("DO-NOT-LEAK", log);
    }

    [Fact] public void UnavailableLogDoesNotReplaceStartupError()
    {
        using var folder = new TestDirectory();
        var store = new AgentStore(folder.Root);
        using var locked = new FileStream(Path.Combine(folder.Root, "agent.log"), FileMode.Create, FileAccess.ReadWrite, FileShare.None);
        Assert.False(FileLog.TryWriteStartupFailure(store, new UnauthorizedAccessException("DO-NOT-LEAK")));
        Assert.False(FileLog.TryWriteStartupFailure(null, new IOException("DO-NOT-LEAK")));
    }
}
