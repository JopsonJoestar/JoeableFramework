using Microsoft.Extensions.Logging.Abstractions;
using Xunit;

namespace Joeable.PrintPlugin.Tests;

public sealed class QueueTests
{
    [Fact] public void RecoveryPrunesOldTerminalRecordsButRetainsUncertainWorkAndRejectsCorruption()
    {
        using var folder = new TestDirectory(); using var f = new PrintFixture(); var store = new AgentStore(folder.Root);
        var old = new JobRecord(Guid.NewGuid().ToString("N"), f.Origin, "fingerprint", "SUBMITTED", "已提交", DateTimeOffset.UtcNow.AddDays(-8), [], null);
        var interrupted = old with { RequestId = Guid.NewGuid().ToString("N"), State = "QUEUED" };
        store.Save(old); store.Save(interrupted); File.WriteAllText(store.PdfPath(old.RequestId), "temporary PDF");
        var recovered = Assert.Single(store.Recover());
        Assert.Equal(interrupted.RequestId, recovered.RequestId); Assert.Equal("UNKNOWN", recovered.State);
        Assert.False(File.Exists(store.PdfPath(old.RequestId)));
        Assert.False(File.Exists(Path.Combine(store.JobsPath, old.RequestId + ".json")));
        File.WriteAllText(Path.Combine(store.JobsPath, Guid.NewGuid().ToString("N") + ".json"), "corrupt");
        Assert.Throws<System.Text.Json.JsonException>(() => store.Recover());
    }
    [Theory] [InlineData(false)] [InlineData(true)]
    public async Task QueueLimitAndExpiryDoNotReplayOrInvalidateAcceptedWork(bool paused)
    {
        using var folder = new TestDirectory(); using var f = new PrintFixture();
        using var started = new ManualResetEventSlim(); using var release = new ManualResetEventSlim();
        var backend = new FakeBackend { Started = started, Release = release };
        using var logs = new FileLog(Path.Combine(folder.Root, "test.log"));
        using var queue = new PrintQueue(new AgentStore(folder.Root), () => f.Settings, backend, logs.CreateLogger("容量验证"));
        queue.Submit(f.Package(), f.Origin); Assert.True(started.Wait(TimeSpan.FromSeconds(5)));
        queue.SetPaused(paused);
        var now = DateTimeOffset.UtcNow.ToUnixTimeSeconds();
        var ids = new List<string>();
        try
        {
            for (var i = 0; i < 10; i++)
            {
                var m = f.Manifest with { RequestId = Guid.NewGuid().ToString("N"), IssuedAt = now - 119, ExpiresAt = now + 1 };
                ids.Add(m.RequestId); queue.Submit(f.Package(m), f.Origin);
            }
            var rejected = f.Manifest with { RequestId = Guid.NewGuid().ToString("N") };
            Assert.Throws<InvalidOperationException>(() => queue.Submit(f.Package(rejected), f.Origin));
            Assert.Equal("FAILED", queue.Get(rejected.RequestId, f.Origin)!.State);
            await Task.Delay(2100);
        }
        finally { release.Set(); queue.SetPaused(false); }
        foreach (var id in ids) { await Finished(queue, id, f.Origin); Assert.True(queue.Get(id, f.Origin)!.State == "SUBMITTED", File.Exists(Path.Combine(folder.Root, "test.log")) ? File.ReadAllText(Path.Combine(folder.Root, "test.log")) : queue.Get(id, f.Origin)!.Message); }
        Assert.Equal(11, backend.Calls);
    }
    [Fact] public async Task RepeatedAndConcurrentSubmissionPrintsOnlyOnce()
    {
        using var folder = new TestDirectory(); using var f = new PrintFixture();
        var backend = new FakeBackend(); using var queue = new PrintQueue(new AgentStore(folder.Root), () => f.Settings, backend, NullLogger.Instance);
        var pack = f.Package();
        await Task.WhenAll(Enumerable.Range(0, 8).Select(_ => Task.Run(() => queue.Submit(pack, f.Origin))));
        await Finished(queue, f.Manifest.RequestId, f.Origin);
        Assert.Equal(1, backend.Calls); Assert.Equal("SUBMITTED", queue.Get(f.Manifest.RequestId, f.Origin)!.State);
        Assert.False(File.Exists(Path.Combine(folder.Root, "jobs", f.Manifest.RequestId + ".pdf")));
        Assert.Null(queue.Get(f.Manifest.RequestId, "https://other.example.test"));
        var changed = f.Manifest with { Bindings = [f.Manifest.Bindings[0] with { Copies = 2 }] };
        Assert.Throws<InvalidDataException>(() => queue.Submit(f.Package(changed), f.Origin));
    }
    [Fact] public async Task FailureAfterSubmissionIsUnknownAndNeverRetries()
    {
        using var folder = new TestDirectory(); using var f = new PrintFixture();
        var backend = new FakeBackend { FailAfterStart = true }; using var queue = new PrintQueue(new AgentStore(folder.Root), () => f.Settings, backend, NullLogger.Instance);
        queue.Submit(f.Package(), f.Origin); await Finished(queue, f.Manifest.RequestId, f.Origin);
        Assert.Equal("UNKNOWN", queue.Get(f.Manifest.RequestId, f.Origin)!.State);
        queue.Submit(f.Package(), f.Origin); Assert.Equal(1, backend.Calls);
    }
    [Fact] public async Task PaperOrDriverPreflightFailureDoesNotBecomeSubmitted()
    {
        using var folder = new TestDirectory(); using var f = new PrintFixture();
        var backend = new FakeBackend { FailBeforeStart = true }; using var queue = new PrintQueue(new AgentStore(folder.Root), () => f.Settings, backend, NullLogger.Instance);
        queue.Submit(f.Package(), f.Origin); await Finished(queue, f.Manifest.RequestId, f.Origin);
        Assert.Equal("FAILED", queue.Get(f.Manifest.RequestId, f.Origin)!.State);
        Assert.All(queue.Get(f.Manifest.RequestId, f.Origin)!.Units, u => Assert.Equal("NOT_SUBMITTED", u.State));
    }
    [Fact] public void RestartMarksInterruptedWorkUnknownAndDoesNotReplay()
    {
        using var folder = new TestDirectory(); using var f = new PrintFixture(); var store = new AgentStore(folder.Root);
        store.Save(new JobRecord(f.Manifest.RequestId, f.Origin, "fingerprint", "SUBMITTING", "中断", DateTimeOffset.UtcNow,
            [new UnitResult(0, 0, "fixture", "SUBMITTING"), new UnitResult(1, 1, "fixture", "NOT_SUBMITTED")], null));
        File.WriteAllText(store.PdfPath(f.Manifest.RequestId), "sensitive temporary PDF");
        var backend = new FakeBackend(); using var queue = new PrintQueue(store, () => f.Settings, backend, NullLogger.Instance);
        Assert.Equal("UNKNOWN", queue.Get(f.Manifest.RequestId, f.Origin)!.State); Assert.Equal(0, backend.Calls);
        Assert.False(File.Exists(store.PdfPath(f.Manifest.RequestId)));
    }
    [Fact] public async Task PartialSubmissionPreservesCompletedUnitsAndStopsTheRest()
    {
        using var folder = new TestDirectory(); using var f = new PrintFixture();
        var secondSheetId = Guid.NewGuid().ToString("N");
        var second = f.Profile with { ProfileId = Guid.NewGuid().ToString("N"), PrinterName = "第二台打印机" };
        var settings = f.Settings with { Profiles = [f.Profile, second] };
        var manifest = f.Manifest with { Pages = [f.Manifest.Pages[0], new ManifestPage(secondSheetId, 210, 297), f.Manifest.Pages[0]],
            Bindings = [f.Manifest.Bindings[0], new PrintBinding(secondSheetId, second.ProfileId, second.Digest(), 1)] };
        var backend = new FakeBackend { FailOnUnit = 1 }; using var queue = new PrintQueue(new AgentStore(folder.Root), () => settings, backend, NullLogger.Instance);
        queue.Submit(f.Package(manifest), f.Origin); await Finished(queue, manifest.RequestId, f.Origin);
        Assert.Equal(new[] { "SUBMITTED", "UNKNOWN", "NOT_SUBMITTED" }, queue.Get(manifest.RequestId, f.Origin)!.Units.Select(u => u.State));
    }
    private static async Task Finished(PrintQueue queue, string id, string origin)
    {
        for (var i = 0; i < 200; i++)
        {
            if (queue.Get(id, origin)?.State is "SUBMITTED" or "FAILED" or "UNKNOWN") { await Task.Delay(30); return; }
            await Task.Delay(20);
        }
        Assert.Fail("隔离打印任务未在期限内结束");
    }
    internal sealed class FakeBackend : IPrintBackend
    {
        public int Calls;
        public bool FailBeforeStart, FailAfterStart;
        public ManualResetEventSlim? Started, Release;
        public Action<int>? Completed;
        public int FailOnUnit = -1;
        public void Print(string file, IReadOnlyList<PrintUnit> units, Action<int> before, Action<int> after)
        {
            Interlocked.Increment(ref Calls);
            Started?.Set(); Release?.Wait(TimeSpan.FromSeconds(15));
            if (FailBeforeStart) throw new InvalidDataException("驱动纸型已变化");
            for (var i = 0; i < units.Count; i++)
            {
                before(i);
                if (FailAfterStart || i == FailOnUnit) throw new IOException("模拟提交中断");
                after(i);
                Completed?.Invoke(i);
            }
        }
    }
}
