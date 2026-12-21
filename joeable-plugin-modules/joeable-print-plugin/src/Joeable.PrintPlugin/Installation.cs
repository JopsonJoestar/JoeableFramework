using System.Security.Cryptography;
using System.Text.Json;
using System.Text.Json.Nodes;
using Microsoft.Win32;

namespace Joeable.PrintPlugin;

internal static class Installation
{
    private const string RunKey = @"Software\Microsoft\Windows\CurrentVersion\Run";
    private const string RunName = "JoeablePrintPlugin";
    public static List<TrustedSite> ReadDistributedSites(string file)
    {
        if (new FileInfo(file).Length > 256 * 1024) throw new InvalidDataException("业务连接配置过大");
        var document = JsonNode.Parse(File.ReadAllBytes(file)) as JsonArray ?? throw new InvalidDataException("业务连接配置必须为数组");
        foreach (var node in document)
        {
            if (node is not JsonObject site) throw new InvalidDataException("业务连接配置无效");
            site.Remove("authorized");
        }
        var sites = document.Deserialize<List<TrustedSite>>(Wire.Json) ?? throw new InvalidDataException("业务连接配置为空");
        if (sites.Count == 0) throw new InvalidDataException("缺少业务连接配置，请联系管理员");
        ValidateSites(sites);
        return sites;
    }
    public static void ValidateSites(List<TrustedSite> sites)
    {
        if (sites.Count > 20 || sites.Any(s => s is null) || sites.Select(s => s.Origin).Distinct().Count() != sites.Count)
            throw new InvalidDataException("业务连接配置数量无效或重复");
        foreach (var site in sites)
        {
            Wire.Origin(site.Origin);
            if (site.PublicKeyPem is null || site.PublicKeyPem.Contains("PRIVATE KEY", StringComparison.Ordinal))
                throw new InvalidDataException("业务连接配置只能包含公开密钥");
            using var key = RSA.Create(); key.ImportFromPem(site.PublicKeyPem);
            if (key.KeySize < 2048) throw new InvalidDataException("业务连接 RSA 公钥至少需要 2048 位");
        }
    }
    public static void SetAutostart(bool enabled)
    {
        using var key = Registry.CurrentUser.CreateSubKey(RunKey);
        var existing = key.GetValue(RunName) as string;
        if (existing is not null && existing != "\"" + Environment.ProcessPath + "\" --tray")
            throw new InvalidDataException("自启动项属于其他程序位置，拒绝覆盖");
        if (enabled) key.SetValue(RunName, "\"" + Environment.ProcessPath + "\" --tray");
        else
        {
            var current = key.GetValue(RunName) as string;
            if (current is not null && current != "\"" + Environment.ProcessPath + "\" --tray") throw new InvalidDataException("自启动项属于其他程序位置，拒绝覆盖");
            key.DeleteValue(RunName, false);
        }
    }
}
