using System.Security.AccessControl;
using System.Security.Principal;
using System.Text.Json;
using System.Text.Json.Nodes;

namespace Joeable.PrintPlugin;

public sealed class AgentStore
{
    private readonly object gate = new();
    public string Root { get; }
    public string JobsPath => Path.Combine(Root, "jobs");
    public AgentStore(string root)
    {
        Root = Path.GetFullPath(root);
        var current = new DirectoryInfo(Root);
        for (var ancestor = current; ancestor is not null; ancestor = ancestor.Parent)
            if (ancestor.Exists && ancestor.Attributes.HasFlag(FileAttributes.ReparsePoint)) throw new IOException("打印数据目录不能经过目录链接");
        Directory.CreateDirectory(Root);
        var acl = new DirectorySecurity();
        acl.SetAccessRuleProtection(true, false);
        acl.AddAccessRule(new FileSystemAccessRule(WindowsIdentity.GetCurrent().User!, FileSystemRights.FullControl,
            InheritanceFlags.ContainerInherit | InheritanceFlags.ObjectInherit, PropagationFlags.None, AccessControlType.Allow));
        current.SetAccessControl(acl);
        Directory.CreateDirectory(JobsPath);
        if (File.GetAttributes(JobsPath).HasFlag(FileAttributes.ReparsePoint)) throw new IOException("打印任务目录不能是目录链接");
    }
    public AgentSettings ReadSettings()
    {
        lock (gate)
        {
            var file = Path.Combine(Root, "settings.json");
            if (!File.Exists(file)) { var settings = new AgentSettings(); WriteSettings(settings); return settings; }
            EnsureRegular(file);
            var bytes = File.ReadAllBytes(file);
            var document = JsonNode.Parse(bytes) as JsonObject ?? throw new InvalidDataException("打印组件配置无效");
            var migrate = document["configurationVersion"] is null;
            if (!migrate && document["configurationVersion"]!.GetValue<int>() != 2)
                throw new InvalidDataException("打印组件配置版本不受支持，请联系管理员");
            if (migrate)
            {
                document.Remove("certificateThumbprint"); document.Remove("enableDevelopmentSocket");
                if (document["sites"] is JsonArray sites) foreach (var node in sites) (node as JsonObject)?.Remove("authorized");
                if (document["profiles"] is JsonArray profiles) foreach (var node in profiles)
                    if (node is JsonObject profile) { profile.Remove("origin"); profile.Remove("reportId"); profile.Remove("sheetId"); }
                document["configurationVersion"] = 2;
            }
            var result = document.Deserialize<AgentSettings>(Wire.Json)
                ?? throw new InvalidDataException("打印代理配置为空");
            if (!Wire.IsId(result.ClientId)) throw new InvalidDataException("打印客户端编号损坏");
            if (result.ConfigurationVersion != 2 || result.Sites is null || result.Profiles is null || result.HistoryClearedAt is null
                || result.Profiles.Any(p => p is null || !Wire.IsId(p.ProfileId))
                || result.Profiles.Select(p => p.ProfileId).Distinct().Count() != result.Profiles.Count)
                throw new InvalidDataException("打印组件配置版本或预设编号损坏，请联系管理员");
            Installation.ValidateSites(result.Sites);
            if (migrate)
            {
                var backup = file + ".v1.bak";
                if (File.Exists(backup)) EnsureRegular(backup);
                else
                {
                    using var stream = new FileStream(backup, FileMode.CreateNew, FileAccess.Write, FileShare.None);
                    stream.Write(bytes); stream.Flush(true);
                }
                WriteSettings(result);
            }
            return result;
        }
    }
    public void WriteSettings(AgentSettings settings) { lock (gate) Atomic(Path.Combine(Root, "settings.json"), settings); }
    public string PdfPath(string id) { CheckId(id); return Path.Combine(JobsPath, id + ".pdf"); }
    public void Save(JobRecord record) { lock (gate) { CheckId(record.RequestId); Atomic(Path.Combine(JobsPath, record.RequestId + ".json"), record); } }
    public List<JobRecord> Recover()
    {
        lock (gate)
        {
            var result = new List<JobRecord>();
            foreach (var file in Directory.EnumerateFiles(JobsPath, "*.json"))
            {
                EnsureRegular(file);
                var record = JsonSerializer.Deserialize<JobRecord>(File.ReadAllBytes(file), Wire.Json)
                    ?? throw new InvalidDataException("打印任务记录损坏");
                CheckId(record.RequestId);
                if (Path.GetFileNameWithoutExtension(file) != record.RequestId) throw new InvalidDataException("打印任务记录编号不匹配");
                if (record.State is "RECEIVED" or "QUEUED" or "SUBMITTING")
                {
                    record = record with { State = "UNKNOWN", Message = "程序中断，结果待确认；不会自动重打", UpdatedAt = DateTimeOffset.UtcNow,
                        Units = record.Units.Select(u => u.State == "SUBMITTING" ? u with { State = "UNKNOWN" } : u).ToList() };
                    Save(record);
                }
                DeletePdf(record.RequestId);
                if (record.UpdatedAt < DateTimeOffset.UtcNow.AddDays(-7)) File.Delete(file);
                else result.Add(record);
            }
            return result;
        }
    }
    public void DeletePdf(string id) { var file = PdfPath(id); if (File.Exists(file)) { EnsureRegular(file); File.Delete(file); } }
    public void DeleteJob(string id)
    {
        lock (gate)
        {
            CheckId(id); DeletePdf(id);
            var file = Path.Combine(JobsPath, id + ".json");
            if (File.Exists(file)) { EnsureRegular(file); File.Delete(file); }
        }
    }
    private static void CheckId(string id) { if (!Wire.IsId(id)) throw new InvalidDataException("任务编号无效"); }
    private static void EnsureRegular(string file) { if (File.GetAttributes(file).HasFlag(FileAttributes.ReparsePoint)) throw new IOException("打印文件不能是链接"); }
    private static void Atomic<T>(string file, T value)
    {
        if (File.Exists(file)) EnsureRegular(file);
        var temporary = file + "." + Guid.NewGuid().ToString("N") + ".tmp";
        try
        {
            using (var stream = new FileStream(temporary, FileMode.CreateNew, FileAccess.Write, FileShare.None))
            { JsonSerializer.Serialize(stream, value, Wire.Json); stream.Flush(true); }
            File.Move(temporary, file, true);
        }
        finally { if (File.Exists(temporary)) File.Delete(temporary); }
    }
}
