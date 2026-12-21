using System.Security.Cryptography;
using System.Text;
using System.Text.Json;
using Microsoft.Extensions.Logging.Abstractions;
using Xunit;

[assembly: CollectionBehavior(DisableTestParallelization = true)]
namespace Joeable.PrintPlugin.Tests;

public sealed class ProtocolTests
{
    [Fact] public void ValidPackageBindsRawSignatureContentIdentityAndPhysicalPages()
    {
        using var f = new PrintFixture();
        var verified = PrintVerifier.Verify(f.Package(), f.Origin, f.Settings, DateTimeOffset.UtcNow);
        Assert.Equal(f.Manifest.RequestId, verified.Manifest.RequestId); Assert.Single(verified.Units); Assert.Equal(1, verified.Units[0].LastPage);
    }
    [Fact] public void ReissuingSameJobChangesExpiryButNotContentFingerprint()
    {
        using var f = new PrintFixture();
        var first = PrintVerifier.Verify(f.Package(), f.Origin, f.Settings, DateTimeOffset.UtcNow);
        var second = PrintVerifier.Verify(f.Package(f.Manifest with { IssuedAt = f.Manifest.IssuedAt + 1, ExpiresAt = f.Manifest.ExpiresAt + 1 }), f.Origin, f.Settings, DateTimeOffset.UtcNow);
        Assert.Equal(first.Fingerprint, second.Fingerprint);
    }
    [Fact] public void SignatureTamperingAndPdfTamperingAreRejected()
    {
        using var f = new PrintFixture(); var valid = f.Package();
        Assert.Throws<InvalidDataException>(() => PrintVerifier.Verify(valid with { Signature = Convert.ToBase64String(new byte[256]) }, f.Origin, f.Settings, DateTimeOffset.UtcNow));
        Assert.Throws<InvalidDataException>(() => PrintVerifier.Verify(valid with { PdfBase64 = Convert.ToBase64String("%PDF-tampered"u8.ToArray()) }, f.Origin, f.Settings, DateTimeOffset.UtcNow));
    }
    [Theory] [InlineData("client")] [InlineData("origin")] [InlineData("expired")] [InlineData("future")] [InlineData("key")] [InlineData("protocol")]
    public void ForeignOrExpiredCredentialIsRejected(string kind)
    {
        using var f = new PrintFixture();
        var m = kind switch
        {
            "client" => f.Manifest with { ClientId = Guid.NewGuid().ToString("N") },
            "origin" => f.Manifest with { Origin = "https://other.example.test" },
            "expired" => f.Manifest with { IssuedAt = f.Manifest.IssuedAt - 121, ExpiresAt = f.Manifest.ExpiresAt - 121 },
            "future" => f.Manifest with { IssuedAt = f.Manifest.IssuedAt + 121, ExpiresAt = f.Manifest.ExpiresAt + 121 },
            "key" => f.Manifest with { KeyId = new string('0', 64) },
            _ => f.Manifest with { ProtocolVersion = 2 }
        };
        Assert.Throws<InvalidDataException>(() => PrintVerifier.Verify(f.Package(m), f.Origin, f.Settings, DateTimeOffset.UtcNow));
    }
    [Fact] public void RevokedSiteChangedProfileBadCopiesAndMissingSheetAreRejected()
    {
        using var f = new PrintFixture();
        Assert.Throws<InvalidDataException>(() => PrintVerifier.Verify(f.Package(), f.Origin, f.Settings with { Sites = [] }, DateTimeOffset.UtcNow));
        foreach (var binding in new[] { f.Manifest.Bindings[0] with { ProfileHash = new string('0', 64) }, f.Manifest.Bindings[0] with { Copies = 100 } })
            Assert.Throws<InvalidDataException>(() => PrintVerifier.Verify(f.Package(f.Manifest with { Bindings = [binding] }), f.Origin, f.Settings, DateTimeOffset.UtcNow));
        Assert.Throws<InvalidDataException>(() => PrintVerifier.Verify(f.Package(f.Manifest with { Bindings = [] }), f.Origin, f.Settings, DateTimeOffset.UtcNow));
    }
    [Fact] public void MixedPaperRoutingPreservesPageSequenceAndRejectsMismatch()
    {
        using var f = new PrintFixture();
        var otherSheetId = Guid.NewGuid().ToString("N");
        var other = f.Profile with { ProfileId = Guid.NewGuid().ToString("N"), Width = 100, Height = 150 };
        var m = f.Manifest with { Pages = [f.Manifest.Pages[0], new ManifestPage(otherSheetId, 100, 150), f.Manifest.Pages[1]],
            Bindings = [f.Manifest.Bindings[0], new PrintBinding(otherSheetId, other.ProfileId, other.Digest(), 2)] };
        var units = PrintRouting.Create(m, [f.Profile, other]);
        Assert.Equal(new[] { 0, 1, 2 }, units.Select(u => u.FirstPage)); Assert.Equal(2, units[1].Copies);
        Assert.Throws<InvalidDataException>(() => PrintRouting.Create(m with { Pages = [new ManifestPage(f.SheetId, 100, 150)] }, [f.Profile, other]));
    }
    [Theory] [InlineData("https://reports.example.test/path")] [InlineData("https://reports.example.test/")] [InlineData("http://192.168.1.2")] [InlineData("null")]
    public void InvalidOriginsCannotBeTrusted(string origin) => Assert.Throws<InvalidDataException>(() => Wire.Origin(origin));
    [Fact] public void DistributedTrustContainsPublicKeysAndSupportsKnownLegacyFlag()
    {
        using var folder = new TestDirectory(); using var f = new PrintFixture();
        var file = Path.Combine(folder.Root, "trusted-sites.json");
        File.WriteAllBytes(file, JsonSerializer.SerializeToUtf8Bytes(new[] { new { origin = f.Origin, publicKeyPem = f.Key.ExportSubjectPublicKeyInfoPem(), authorized = false } }, Wire.Json));
        Assert.Equal(f.Origin, Assert.Single(Installation.ReadDistributedSites(file)).Origin);
        File.WriteAllBytes(file, JsonSerializer.SerializeToUtf8Bytes(new[] { new TrustedSite(f.Origin, f.Key.ExportPkcs8PrivateKeyPem()) }, Wire.Json));
        Assert.Throws<InvalidDataException>(() => Installation.ReadDistributedSites(file));
        File.WriteAllText(file, "[]"); Assert.Throws<InvalidDataException>(() => Installation.ReadDistributedSites(file));
        Assert.Throws<InvalidDataException>(() => WindowsPrinting.CheckPort("PORTPROMPT:"));
        Assert.Throws<InvalidDataException>(() => WindowsPrinting.CheckPort("FILE:"));
        WindowsPrinting.CheckPort("IP_192.0.2.1,USB001");
    }
    [Fact] public void IdenticalDeviceSettingsAcrossSheetsAreOneOrderedSubmission()
    {
        using var f = new PrintFixture();
        var otherSheetId = Guid.NewGuid().ToString("N");
        var other = f.Profile with { ProfileId = Guid.NewGuid().ToString("N"), Name = "另一 Sheet" };
        var manifest = f.Manifest with { Pages = [f.Manifest.Pages[0], new ManifestPage(otherSheetId, 210, 297)],
            Bindings = [f.Manifest.Bindings[0], new PrintBinding(otherSheetId, other.ProfileId, other.Digest(), 1)] };
        Assert.Single(PrintRouting.Create(manifest, [f.Profile, other]));
        Assert.Throws<InvalidDataException>(() => PrintRouting.Create(manifest with { Pages = Enumerable.Repeat(manifest.Pages[0], 501).ToList() }, [f.Profile, other]));
    }
}

internal sealed class PrintFixture : IDisposable
{
    public RSA Key { get; } = RSA.Create(2048);
    public string Origin => "https://reports.example.test";
    public byte[] Pdf { get; } = "%PDF-1.4\nfixture"u8.ToArray();
    public string ReportId { get; } = Guid.NewGuid().ToString("N");
    public string SheetId { get; } = Guid.NewGuid().ToString("N");
    public PrintProfile Profile { get; }
    public AgentSettings Settings { get; }
    public PrintManifest Manifest { get; }
    public PrintFixture()
    {
        Profile = new PrintProfile { Name = "测试配置", PrinterName = "测试打印机", Width = 210, Height = 297 };
        Settings = new AgentSettings { Sites = [new TrustedSite(Origin, Key.ExportSubjectPublicKeyInfoPem())], Profiles = [Profile] };
        var now = DateTimeOffset.UtcNow.ToUnixTimeSeconds();
        Manifest = new PrintManifest(1, Guid.NewGuid().ToString("N"), Settings.ClientId, Origin, "fixture-user", ReportId, Guid.NewGuid().ToString("N"),
            Wire.Hash(Pdf), Pdf.Length, [new ManifestPage(SheetId, 210, 297), new ManifestPage(SheetId, 210, 297)],
            [new PrintBinding(SheetId, Profile.ProfileId, Profile.Digest(), 1)], now, now + 120, Wire.Hash(Key.ExportSubjectPublicKeyInfo()), null);
    }
    public PrintPackage Package(PrintManifest? manifest = null)
    {
        var bytes = JsonSerializer.SerializeToUtf8Bytes(manifest ?? Manifest, Wire.Json);
        return new PrintPackage(Convert.ToBase64String(bytes), Convert.ToBase64String(Key.SignData(bytes, HashAlgorithmName.SHA256, RSASignaturePadding.Pkcs1)), Convert.ToBase64String(Pdf));
    }
    public void Dispose() => Key.Dispose();
}
internal sealed class TestDirectory : IDisposable
{
    public string Root { get; } = Path.Combine(AppContext.BaseDirectory, ".testdata", Guid.NewGuid().ToString("N"));
    public TestDirectory() => Directory.CreateDirectory(Root);
    public void Dispose()
    {
        var allowed = Path.GetFullPath(Path.Combine(AppContext.BaseDirectory, ".testdata")) + Path.DirectorySeparatorChar;
        if (!Path.GetFullPath(Root).StartsWith(allowed, StringComparison.OrdinalIgnoreCase)) throw new IOException("测试目录超出边界");
        Directory.Delete(Root, true);
    }
}
