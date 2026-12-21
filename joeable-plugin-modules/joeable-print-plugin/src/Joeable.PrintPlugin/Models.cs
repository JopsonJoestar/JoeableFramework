using System.Security.Cryptography;
using System.Text.Json;
using System.Text.Json.Serialization;

namespace Joeable.PrintPlugin;

public static class Wire
{
    public const int MaxPdfBytes = 64 * 1024 * 1024;
    public const int MaxMessageBytes = 92 * 1024 * 1024;
    public static readonly JsonSerializerOptions Json = new(JsonSerializerDefaults.Web)
    {
        PropertyNameCaseInsensitive = false,
        UnmappedMemberHandling = JsonUnmappedMemberHandling.Disallow
    };
    public static string Hash(byte[] bytes) => Convert.ToHexStringLower(SHA256.HashData(bytes));
    public static bool IsId(string? value) => value is { Length: 32 } && value.All(c => c is >= '0' and <= '9' or >= 'a' and <= 'f');
    public static bool IsHash(string? value) => value is { Length: 64 } && value.All(c => c is >= '0' and <= '9' or >= 'a' and <= 'f');
    public static string Origin(string value)
    {
        if (!Uri.TryCreate(value, UriKind.Absolute, out var uri) || uri.UserInfo.Length != 0 || uri.Query.Length != 0
            || uri.Fragment.Length != 0 || uri.AbsolutePath != "/" ||
            uri.Scheme != "https")
            throw new InvalidDataException("业务连接配置必须使用 HTTPS Origin");
        var origin = uri.GetLeftPart(UriPartial.Authority);
        if (value != origin) throw new InvalidDataException("业务站点必须使用规范 Origin，不包含路径或末尾斜杠");
        return origin;
    }
}

public sealed record TrustedSite(string Origin, string PublicKeyPem);
public sealed record PrintProfile
{
    public string ProfileId { get; init; } = Guid.NewGuid().ToString("N");
    public string Name { get; init; } = "";
    public string PrinterName { get; init; } = "";
    public string DriverName { get; init; } = "";
    public string DriverVersion { get; init; } = "";
    public int PaperKind { get; init; }
    public string PaperName { get; init; } = "";
    public double Width { get; init; }
    public double Height { get; init; }
    public bool Landscape { get; init; }
    public int PaperSourceKind { get; init; }
    public string PaperSourceName { get; init; } = "";
    public double OffsetX { get; init; }
    public double OffsetY { get; init; }
    public string Duplex { get; init; } = "simplex";
    public bool Color { get; init; }
    public string Digest() => Wire.Hash(JsonSerializer.SerializeToUtf8Bytes(this, Wire.Json));
}
public sealed record AgentSettings
{
    public string ClientId { get; init; } = Guid.NewGuid().ToString("N");
    public int ConfigurationVersion { get; init; } = 2;
    public bool StartAtLogin { get; set; }
    public List<TrustedSite> Sites { get; set; } = [];
    public List<PrintProfile> Profiles { get; set; } = [];
    public Dictionary<string, DateTimeOffset> HistoryClearedAt { get; init; } = new(StringComparer.Ordinal);
}
public sealed record PrintBinding(string SheetId, string ProfileId, string ProfileHash, int Copies);
public sealed record ManifestPage(string SheetId, double Width, double Height);
public sealed record PrintManifest(int ProtocolVersion, string RequestId, string ClientId, string Origin,
    string UserId, string ReportId, string RunId, string PdfSha256, int PdfLength, List<ManifestPage> Pages,
    List<PrintBinding> Bindings, long IssuedAt, long ExpiresAt, string KeyId, string? ReprintOf);
public sealed record PrintPackage(string Payload, string Signature, string PdfBase64);
public sealed record PrintUnit(PrintProfile Profile, int Copies, int FirstPage, int LastPage, double Width, double Height);
public sealed record UnitResult(int FirstPage, int LastPage, string PrinterName, string State = "NOT_SUBMITTED");
public sealed record JobRecord(string RequestId, string Origin, string Fingerprint, string State, string Message,
    DateTimeOffset UpdatedAt, List<UnitResult> Units, string? ReprintOf)
{
    public DateTimeOffset? ReceivedAt { get; init; }
    public bool Paused { get; init; }
}
public sealed record VerifiedPrint(PrintManifest Manifest, byte[] Pdf, string Fingerprint, List<PrintUnit> Units);
public sealed record PaperInfo(int Kind, string Name, double Width, double Height);
public sealed record SourceInfo(int Kind, string Name);
public sealed record PrinterInfo(string Name, string DriverName, string DriverVersion, bool SupportsColor,
    bool CanDuplex, List<PaperInfo> Papers, List<SourceInfo> Sources);

public static class PrintRouting
{
    public static List<PrintUnit> Create(PrintManifest manifest, IReadOnlyList<PrintProfile> profiles)
    {
        if (manifest.Pages is not { Count: > 0 and <= 500 } || manifest.Bindings is not { Count: > 0 and <= 20 })
            throw new InvalidDataException("打印页数或 Sheet 数量无效");
        var bindings = new Dictionary<string, (PrintProfile Profile, int Copies)>();
        foreach (var b in manifest.Bindings)
        {
            var profile = profiles.SingleOrDefault(p => p.ProfileId == b.ProfileId);
            if (!Wire.IsId(b.SheetId) || profile is null || profile.Digest() != b.ProfileHash
                || b.Copies is < 1 or > 99 || !bindings.TryAdd(b.SheetId, (profile, b.Copies)))
                throw new InvalidDataException("打印方案已变化或份数无效，请重新核对保存");
        }
        if (!manifest.Pages.Select(p => p.SheetId).ToHashSet().SetEquals(bindings.Keys))
            throw new InvalidDataException("打印配置未完整覆盖报表 Sheet");
        var result = new List<PrintUnit>();
        for (var i = 0; i < manifest.Pages.Count; i++)
        {
            var page = manifest.Pages[i];
            var (profile, copies) = bindings[page.SheetId];
            if (!double.IsFinite(page.Width) || !double.IsFinite(page.Height) || page.Width < 20 || page.Height < 20
                || Math.Abs(page.Width - profile.Width) > 0.3 || Math.Abs(page.Height - profile.Height) > 0.3)
                throw new InvalidDataException("报表尺寸与本机打印配置不一致，请核对纸型及方向");
            if (result.Count > 0 && SameOutput(result[^1].Profile, profile) && result[^1].Copies == copies
                && result[^1].Width == page.Width && result[^1].Height == page.Height)
                result[^1] = result[^1] with { LastPage = i };
            else result.Add(new PrintUnit(profile, copies, i, i, page.Width, page.Height));
        }
        return result;
    }
    private static bool SameOutput(PrintProfile left, PrintProfile right) =>
        left with { ProfileId = "", Name = "" } == right with { ProfileId = "", Name = "" };
}
