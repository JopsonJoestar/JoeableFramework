using System.Security.Cryptography;
using System.Text.Json;

namespace Joeable.PrintPlugin;

public static class PrintVerifier
{
    public static VerifiedPrint Verify(PrintPackage package, string origin, AgentSettings settings, DateTimeOffset now)
    {
        var site = settings.Sites.SingleOrDefault(s => s.Origin == origin)
            ?? throw new InvalidDataException("业务来源未配置，请联系管理员");
        if (package.Payload is null || package.Payload.Length > 256 * 1024 || package.Signature is null || package.Signature.Length > 2048
            || package.PdfBase64 is null || package.PdfBase64.Length > (Wire.MaxPdfBytes + 2L) / 3 * 4)
            throw new InvalidDataException("打印包大小无效");
        var payload = Convert.FromBase64String(package.Payload);
        using var rsa = RSA.Create();
        rsa.ImportFromPem(site.PublicKeyPem);
        if (rsa.KeySize < 2048 || !rsa.VerifyData(payload, Convert.FromBase64String(package.Signature), HashAlgorithmName.SHA256, RSASignaturePadding.Pkcs1))
            throw new InvalidDataException("打印包签名校验失败");
        var m = JsonSerializer.Deserialize<PrintManifest>(payload, Wire.Json) ?? throw new InvalidDataException("打印签名载荷为空");
        var epoch = now.ToUnixTimeSeconds();
        if (m.ProtocolVersion != 1 || m.Origin != origin || m.ClientId != settings.ClientId || !Wire.IsId(m.RequestId)
            || !Wire.IsId(m.RunId) || !Wire.IsId(m.ReportId) || string.IsNullOrWhiteSpace(m.UserId)
            || m.KeyId != Wire.Hash(rsa.ExportSubjectPublicKeyInfo()) || m.IssuedAt > epoch + 30
            || m.ExpiresAt - m.IssuedAt != 120 || m.ExpiresAt < epoch
            || m.ReprintOf is not null && (!Wire.IsId(m.ReprintOf) || m.ReprintOf == m.RequestId))
            throw new InvalidDataException("打印凭据过期、目标不符或协议无效，请重新准备打印");
        var pdf = Convert.FromBase64String(package.PdfBase64);
        if (pdf.Length is <= 0 or > Wire.MaxPdfBytes || m.PdfLength != pdf.Length || !Wire.IsHash(m.PdfSha256)
            || !CryptographicOperations.FixedTimeEquals(SHA256.HashData(pdf), Convert.FromHexString(m.PdfSha256))
            || pdf.Length < 5 || !pdf.AsSpan(0, 5).SequenceEqual("%PDF-"u8))
            throw new InvalidDataException("打印 PDF 摘要、格式或大小无效");
        var fingerprint = Wire.Hash(JsonSerializer.SerializeToUtf8Bytes(m with { IssuedAt = 0, ExpiresAt = 0 }, Wire.Json));
        return new VerifiedPrint(m, pdf, fingerprint, PrintRouting.Create(m, settings.Profiles));
    }
}
