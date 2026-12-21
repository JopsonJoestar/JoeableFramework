using System.Threading.Channels;
using Microsoft.Extensions.Logging;

namespace Joeable.PrintPlugin;

public interface IPrintBackend
{
    void Print(string pdfPath, IReadOnlyList<PrintUnit> units, Action<int> beforeUnit, Action<int> afterUnit);
}

public sealed class PrintQueue : IDisposable
{
    private readonly object gate = new();
    private readonly AgentStore store;
    private readonly Func<AgentSettings> settings;
    private readonly IPrintBackend backend;
    private readonly ILogger logger;
    private readonly Dictionary<string, JobRecord> jobs;
    private readonly Channel<Action> channel = Channel.CreateBounded<Action>(new BoundedChannelOptions(10) { SingleReader = true, FullMode = BoundedChannelFullMode.Wait });
    private readonly Thread worker;
    private readonly ManualResetEventSlim resume = new(true);
    private bool paused, closing;
    private bool calibrating;
    private DateTimeOffset nextCleanup;

    public PrintQueue(AgentStore store, Func<AgentSettings> settings, IPrintBackend backend, ILogger logger)
    {
        this.store = store; this.settings = settings; this.backend = backend; this.logger = logger;
        jobs = store.Recover().ToDictionary(j => j.RequestId);
        worker = new Thread(Consume) { IsBackground = true, Name = "Joeable PDF 打印线程" };
        worker.SetApartmentState(ApartmentState.STA);
        worker.Start();
    }
    public JobRecord Submit(PrintPackage package, string origin)
    {
        var verified = PrintVerifier.Verify(package, origin, settings(), DateTimeOffset.UtcNow);
        lock (gate)
        {
            if (closing) throw new InvalidOperationException("打印组件正在退出，不再接收新任务");
            Prune();
            if (jobs.TryGetValue(verified.Manifest.RequestId, out var previous))
            {
                if (previous.Origin != origin || previous.Fingerprint != verified.Fingerprint) throw new InvalidDataException("同一任务编号不能提交不同内容");
                logger.LogInformation("打印任务重复提交 taskId={TaskId} result={Result}", previous.RequestId, previous.State);
                return previous;
            }
            if (verified.Manifest.ReprintOf is { } prior && (!jobs.TryGetValue(prior, out var original) || original.Origin != origin))
                throw new InvalidDataException("补打的原任务不存在或不属于当前站点");
            var record = new JobRecord(verified.Manifest.RequestId, origin, verified.Fingerprint, "RECEIVED", "已接收", DateTimeOffset.UtcNow,
                verified.Units.Select(u => new UnitResult(u.FirstPage, u.LastPage, u.Profile.PrinterName)).ToList(), verified.Manifest.ReprintOf)
                { ReceivedAt = DateTimeOffset.UtcNow };
            store.Save(record);
            jobs.Add(record.RequestId, record);
            try
            {
                using (var file = new FileStream(store.PdfPath(record.RequestId), FileMode.CreateNew, FileAccess.Write, FileShare.None))
                { file.Write(verified.Pdf); file.Flush(true); }
                Update(record.RequestId, "QUEUED", "排队中");
                var work = verified with { Pdf = [] };
                if (!channel.Writer.TryWrite(() => Process(work))) throw new InvalidOperationException("打印队列已满（最多 10 个待处理任务）");
                logger.LogInformation("打印任务已入队 taskId={TaskId} units={Units}", record.RequestId, record.Units.Count);
                return jobs[record.RequestId];
            }
            catch
            {
                Update(record.RequestId, "FAILED", "任务未入队，请检查本机日志及队列容量");
                store.DeletePdf(record.RequestId);
                throw;
            }
        }
    }
    public JobRecord? Get(string id, string origin)
    { lock (gate) { Prune(); return jobs.TryGetValue(id, out var j) && j.Origin == origin ? Display(j) : null; } }
    public List<JobRecord> List() { lock (gate) { Prune(); return jobs.Values.OrderByDescending(j => j.ReceivedAt ?? j.UpdatedAt).Select(Display).ToList(); } }
    private JobRecord Display(JobRecord job) => paused && job.State is "RECEIVED" or "QUEUED" or "SUBMITTING"
        ? job with { Paused = true, Message = job.Message + "；组件已暂停，等待继续打印" } : job;
    public bool HasPending { get { lock (gate) return calibrating || jobs.Values.Any(j => j.State is "RECEIVED" or "QUEUED" or "SUBMITTING"); } }
    public bool IsPaused { get { lock (gate) return paused; } }
    public void SetPaused(bool value)
    {
        lock (gate)
        {
            if (closing) throw new InvalidOperationException("打印组件正在退出");
            paused = value;
            if (value) resume.Reset(); else resume.Set();
        }
    }
    public bool TryBeginExit()
    {
        lock (gate)
        {
            if (HasPending) return false;
            closing = true; resume.Set(); return true;
        }
    }
    private void WhenResumed(Action action)
    {
        while (true)
        {
            resume.Wait();
            lock (gate)
            {
                if (closing) throw new OperationCanceledException("打印组件关闭，未完成任务须核对");
                if (paused) continue;
                action(); return;
            }
        }
    }
    private void Prune()
    {
        var now = DateTimeOffset.UtcNow;
        if (now < nextCleanup) return;
        nextCleanup = now.AddHours(1);
        foreach (var job in jobs.Values.Where(j => j.State is "SUBMITTED" or "FAILED" or "UNKNOWN").ToArray())
        {
            try
            {
                store.DeletePdf(job.RequestId);
                if (job.UpdatedAt < now.AddDays(-7)) { store.DeleteJob(job.RequestId); jobs.Remove(job.RequestId); }
            }
            catch (Exception ex) { logger.LogError(ex, "终态任务清理失败 requestId={RequestId}", job.RequestId); }
        }
    }
    public Task Calibration(PrintProfile profile)
    {
        lock (gate)
        {
            if (HasPending || paused || closing) throw new InvalidOperationException("请先继续打印并等待队列结束，再打印标定页");
            var completion = new TaskCompletionSource(TaskCreationOptions.RunContinuationsAsynchronously);
            calibrating = true;
            if (!channel.Writer.TryWrite(() => {
                try { WhenResumed(() => { }); WindowsPrinting.Calibration(profile); completion.SetResult(); }
                catch (Exception ex) { completion.SetException(ex); }
                finally { lock (gate) calibrating = false; }
            })) { calibrating = false; throw new InvalidOperationException("打印线程已停止"); }
            return completion.Task;
        }
    }
    private void Update(string id, string state, string message, int? unitIndex = null, string? unitState = null)
    {
        lock (gate)
        {
            var j = jobs[id];
            var units = j.Units.ToList();
            if (unitIndex is { } i) units[i] = units[i] with { State = unitState! };
            var next = j with { State = state, Message = message, UpdatedAt = DateTimeOffset.UtcNow, Units = units };
            store.Save(next); jobs[id] = next;
        }
    }
    private void Consume()
    {
        while (channel.Reader.WaitToReadAsync().AsTask().GetAwaiter().GetResult())
            if (channel.Reader.TryRead(out var action)) action();
    }
    private void Process(VerifiedPrint verified)
    {
        var id = verified.Manifest.RequestId;
        var started = System.Diagnostics.Stopwatch.StartNew();
        string result = "ERROR";
        logger.LogInformation("打印任务开始 taskId={TaskId}", id);
        try
        {
            WhenResumed(() => { });
            var current = PrintRouting.Create(verified.Manifest, settings().Profiles);
            backend.Print(store.PdfPath(id), current,
                i => WhenResumed(() => {
                    var configuration = settings();
                    if (!configuration.Sites.Any(s => s.Origin == verified.Manifest.Origin)) throw new InvalidDataException("业务来源配置已移除，后续任务不再提交");
                    PrintRouting.Create(verified.Manifest, configuration.Profiles);
                    Update(id, "SUBMITTING", $"正在提交第 {i + 1} 组", i, "SUBMITTING");
                }),
                i => Update(id, "SUBMITTING", $"第 {i + 1} 组已提交", i, "SUBMITTED"));
            Update(id, "SUBMITTED", "已提交 Windows 打印队列，实际出纸请以设备为准");
            result = "SUBMITTED";
        }
        catch (Exception ex)
        {
            logger.LogError(ex, "打印任务失败 requestId={RequestId}", id);
            try
            {
                var record = Get(id, verified.Manifest.Origin)!;
                var index = record.Units.FindIndex(u => u.State == "SUBMITTING");
                result = index >= 0 || closing ? "UNKNOWN" : "FAILED";
                Update(id, result, index >= 0 || closing
                    ? "提交中断，结果待确认；已提交部分不会重打，后续组未提交"
                    : "任务未完成，请核对各组提交状态：" + ex.Message, index >= 0 ? index : null, index >= 0 ? "UNKNOWN" : null);
            }
            catch (Exception saveError) { result = "RESULT_PERSIST_FAILED"; logger.LogCritical(saveError, "无法保存打印结果 requestId={RequestId}，重启后须核对", id); }
        }
        finally
        {
            logger.LogInformation("打印任务执行结束 taskId={TaskId} result={Result} costMs={CostMs}", id, result, started.ElapsedMilliseconds);
            try { store.DeletePdf(id); }
            catch (Exception ex) { logger.LogError(ex, "打印临时文件清理失败 requestId={RequestId}", id); }
        }
    }
    public void Dispose()
    {
        lock (gate) { closing = true; resume.Set(); channel.Writer.TryComplete(); }
        if (!worker.Join(TimeSpan.FromSeconds(10))) throw new InvalidOperationException("打印线程尚未结束，请先核对正在提交的任务");
        resume.Dispose();
    }
}
