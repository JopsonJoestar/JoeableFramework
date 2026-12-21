using System.Collections.Concurrent;
using System.Text.Json;
using System.Text.Json.Nodes;
using Microsoft.Extensions.Logging.Abstractions;
using Xunit;

namespace Joeable.PrintPlugin.Tests;

public sealed class ManagementTests
{
    [Fact] public void LegacyConfigurationMigratesOnceWithoutChangingIdentityOrTouchingCertificates()
    {
        using var folder = new TestDirectory(); using var f = new PrintFixture(); var store = new AgentStore(folder.Root);
        var old = JsonSerializer.SerializeToNode(f.Settings, Wire.Json)!.AsObject();
        old.Remove("configurationVersion"); old.Remove("historyClearedAt"); old["certificateThumbprint"] = "legacy-thumbprint"; old["enableDevelopmentSocket"] = true;
        old["sites"]![0]!["authorized"] = false;
        old["profiles"]![0]!["origin"] = f.Origin; old["profiles"]![0]!["reportId"] = f.ReportId; old["profiles"]![0]!["sheetId"] = f.SheetId;
        var file = Path.Combine(folder.Root, "settings.json"); var original = old.ToJsonString(); File.WriteAllText(file, original);
        var migrated = store.ReadSettings(); Assert.Equal(f.Settings.ClientId, migrated.ClientId); Assert.Equal(f.Profile.ProfileId, Assert.Single(migrated.Profiles).ProfileId);
        Assert.Equal(2, migrated.ConfigurationVersion); Assert.Single(migrated.Sites); Assert.Empty(migrated.HistoryClearedAt);
        Assert.Equal(original, File.ReadAllText(file + ".v1.bak"));
        Assert.DoesNotContain("certificateThumbprint", File.ReadAllText(file)); Assert.DoesNotContain("authorized", File.ReadAllText(file));
        Assert.Equal(migrated.ClientId, store.ReadSettings().ClientId); Assert.Equal(original, File.ReadAllText(file + ".v1.bak"));
        old["configurationVersion"] = 3; File.WriteAllText(file, old.ToJsonString());
        Assert.Throws<InvalidDataException>(() => store.ReadSettings());
    }
    [Fact] public async Task PausedQueueAcceptsWorkButDoesNotSubmitUntilResumed()
    {
        using var folder = new TestDirectory(); using var f = new PrintFixture(); using var started = new ManualResetEventSlim();
        var backend = new QueueTests.FakeBackend { Started = started };
        using var queue = new PrintQueue(new AgentStore(folder.Root), () => f.Settings, backend, NullLogger.Instance);
        queue.SetPaused(true); var received = queue.Submit(f.Package(), f.Origin);
        Assert.NotNull(received.ReceivedAt); Assert.False(started.Wait(TimeSpan.FromMilliseconds(150)));
        Assert.False(queue.TryBeginExit()); Assert.True(queue.Get(received.RequestId, f.Origin)!.Paused);
        queue.Submit(f.Package(), f.Origin); queue.SetPaused(false); await Finished(queue, received.RequestId, f.Origin);
        Assert.Equal(1, backend.Calls); Assert.False(queue.Get(received.RequestId, f.Origin)!.Paused);
    }
    [Fact] public async Task PauseAtGroupBoundaryPreservesOrderAndCurrentSubmission()
    {
        using var folder = new TestDirectory(); using var f = new PrintFixture(); using var firstDone = new ManualResetEventSlim();
        var otherSheet = Guid.NewGuid().ToString("N"); var profile = f.Profile with { ProfileId = Guid.NewGuid().ToString("N"), PrinterName = "第二台打印机" };
        var settings = f.Settings with { Profiles = [f.Profile, profile] };
        var manifest = f.Manifest with { Pages = [f.Manifest.Pages[0], new ManifestPage(otherSheet, 210, 297), f.Manifest.Pages[0]],
            Bindings = [f.Manifest.Bindings[0], new PrintBinding(otherSheet, profile.ProfileId, profile.Digest(), 1)] };
        var completed = new ConcurrentQueue<int>(); PrintQueue? queue = null;
        var backend = new QueueTests.FakeBackend { Completed = i => { completed.Enqueue(i); if (i == 0) { queue!.SetPaused(true); firstDone.Set(); } } };
        using (queue = new PrintQueue(new AgentStore(folder.Root), () => settings, backend, NullLogger.Instance))
        {
            queue.Submit(f.Package(manifest), f.Origin); Assert.True(firstDone.Wait(TimeSpan.FromSeconds(5))); await Task.Delay(100);
            Assert.Equal(new[] { 0 }, completed.ToArray());
            Assert.Equal(new[] { "SUBMITTED", "NOT_SUBMITTED", "NOT_SUBMITTED" }, queue.Get(manifest.RequestId, f.Origin)!.Units.Select(u => u.State));
            queue.SetPaused(false); await Finished(queue, manifest.RequestId, f.Origin);
            Assert.Equal(new[] { 0, 1, 2 }, completed.ToArray());
        }
    }
    [Fact] public async Task ClearingCompletedHistoryKeepsUncertainWorkAndPersistentDeduplication()
    {
        using var folder = new TestDirectory(); using var f = new PrintFixture(); var store = new AgentStore(folder.Root);
        var backend = new QueueTests.FakeBackend();
        using (var queue = new PrintQueue(store, () => f.Settings, backend, NullLogger.Instance))
        {
            queue.Submit(f.Package(), f.Origin); await Finished(queue, f.Manifest.RequestId, f.Origin);
            var completed = queue.Get(f.Manifest.RequestId, f.Origin)!;
            var uncertain = completed with { RequestId = Guid.NewGuid().ToString("N"), State = "UNKNOWN" };
            var failed = completed with { RequestId = Guid.NewGuid().ToString("N"), State = "FAILED" };
            var queued = completed with { RequestId = Guid.NewGuid().ToString("N"), State = "QUEUED" };
            var another = completed with { RequestId = Guid.NewGuid().ToString("N"), Units = [new UnitResult(0, 0, "其他打印机")] };
            var rows = TaskHistory.Visible(new[] { completed, uncertain, failed, queued, another }, f.Profile.PrinterName, DateTimeOffset.UtcNow);
            Assert.Equal(new[] { uncertain.RequestId, queued.RequestId }, rows.Select(j => j.RequestId));
            queue.Submit(f.Package(), f.Origin); Assert.Equal(1, backend.Calls); Assert.Equal("SUBMITTED", queue.Get(completed.RequestId, f.Origin)!.State);
        }
        var recovered = Assert.Single(store.Recover()); Assert.NotNull(recovered.ReceivedAt);
        Assert.Empty(TaskHistory.Visible([recovered], f.Profile.PrinterName, DateTimeOffset.UtcNow));
    }
    [Fact] public void ExitAdmissionAndPresetsDoNotDependOnReportIdentity()
    {
        using var folder = new TestDirectory(); using var f = new PrintFixture();
        var sheet = Guid.NewGuid().ToString("N");
        var manifest = f.Manifest with { ReportId = Guid.NewGuid().ToString("N"), Pages = [new ManifestPage(sheet, 210, 297)],
            Bindings = [f.Manifest.Bindings[0] with { SheetId = sheet }] };
        var configuration = f.Settings with { Profiles = [f.Profile with { Width = 210.2, Height = 297.2 }] };
        manifest = manifest with { Bindings = [manifest.Bindings[0] with { ProfileHash = configuration.Profiles[0].Digest() }] };
        var unit = Assert.Single(PrintVerifier.Verify(f.Package(manifest), f.Origin, configuration, DateTimeOffset.UtcNow).Units);
        Assert.Equal(210, unit.Width); Assert.Equal(297, unit.Height);
        using var queue = new PrintQueue(new AgentStore(folder.Root), () => f.Settings, new QueueTests.FakeBackend(), NullLogger.Instance);
        queue.SetPaused(true); Assert.True(queue.TryBeginExit());
        Assert.Throws<InvalidOperationException>(() => queue.Submit(f.Package(), f.Origin));
    }
    private static async Task Finished(PrintQueue queue, string id, string origin)
    {
        for (var i = 0; i < 250; i++) { if (queue.Get(id, origin)!.State == "SUBMITTED") return; await Task.Delay(20); }
        Assert.Fail(queue.Get(id, origin)!.Message);
    }
}
