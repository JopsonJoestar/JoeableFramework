namespace Joeable.PrintPlugin;

internal static class TaskHistory
{
    public static string UnitState(string state) => state switch
    { "SUBMITTED" => "已提交", "SUBMITTING" => "提交中", "UNKNOWN" => "结果待确认", _ => "未提交" };
    public static List<JobRecord> Visible(IEnumerable<JobRecord> jobs, string printer, DateTimeOffset? clearedAt) =>
        jobs.Where(j => j.Units.Any(u => u.PrinterName == printer)
            && !(j.State is "SUBMITTED" or "FAILED" && clearedAt is { } cutoff && j.UpdatedAt <= cutoff)).ToList();

    public static string State(JobRecord job)
    {
        var partial = job.Units.Any(u => u.State == "SUBMITTED") && job.Units.Any(u => u.State != "SUBMITTED");
        return job.State switch
        {
            "UNKNOWN" => partial ? "部分已提交，待确认" : "结果待确认",
            "FAILED" => partial ? "部分已提交，后续失败" : "失败",
            "SUBMITTED" => "已提交",
            "SUBMITTING" => job.Paused ? "已暂停，部分处理中" : "提交中",
            _ => job.Paused ? "已暂停，等待继续" : "待处理"
        };
    }
}
