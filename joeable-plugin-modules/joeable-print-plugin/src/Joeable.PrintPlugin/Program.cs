using System.Text.Json;

namespace Joeable.PrintPlugin;

internal static class Program
{
    [STAThread]
    private static int Main(string[] args)
    {
        ApplicationConfiguration.Initialize();
        if (args.Length == 2 && args[0] == "--verify-package")
        {
            var directory = Path.GetFullPath(args[1]);
            var settings = JsonSerializer.Deserialize<AgentSettings>(File.ReadAllBytes(Path.Combine(directory, "settings.json")), Wire.Json)!;
            var package = JsonSerializer.Deserialize<PrintPackage>(File.ReadAllBytes(Path.Combine(directory, "package.json")), Wire.Json)!;
            var verified = PrintVerifier.Verify(package, settings.Sites.Single().Origin, settings, DateTimeOffset.UtcNow);
            File.WriteAllBytes(Path.Combine(directory, "csharp-verification.json"), JsonSerializer.SerializeToUtf8Bytes(new
                { verified.Manifest.RequestId, verified.Manifest.PdfSha256, pages = verified.Manifest.Pages.Count, verified.Fingerprint }, Wire.Json));
            return 0;
        }
        if (args.Length >= 3 && args[0] == "--verify-pdf")
        {
            using var pdf = new PdfiumDocument(Path.GetFullPath(args[1]));
            var destination = Path.GetFullPath(args[2]); Directory.CreateDirectory(destination);
            var sizes = new List<object>();
            for (var i = 0; i < pdf.PageCount; i++)
            {
                var size = pdf.Size(i); sizes.Add(new { page = i + 1, width = size.Width, height = size.Height });
                using var bitmap = pdf.Preview(i); bitmap.Save(Path.Combine(destination, $"page-{i + 1}.png"));
            }
            File.WriteAllBytes(Path.Combine(destination, "result.json"), JsonSerializer.SerializeToUtf8Bytes(new { pdf.PageCount, sizes }, Wire.Json));
            return 0;
        }
        using var instance = new Mutex(true, @"Local\Joeable.PrintPlugin." + System.Security.Principal.WindowsIdentity.GetCurrent().User!.Value, out var first);
        if (!first) { MessageBox.Show("Joeable打印插件已在运行，请通过系统托盘打开。", UiResources.ProductName); return 1; }
        AgentStore? store = null;
        try
        {
            var root = Path.Combine(Environment.GetFolderPath(Environment.SpecialFolder.LocalApplicationData), "Joeable", "PrintPlugin");
            store = new AgentStore(root);
            Application.Run(new MainForm(store, args.Contains("--tray")));
            return 0;
        }
        catch (Exception ex) { FileLog.TryWriteStartupFailure(store, ex); MessageBox.Show(ex.Message, UiResources.ProductName + " · 启动失败", MessageBoxButtons.OK, MessageBoxIcon.Error); return 1; }
    }
}
