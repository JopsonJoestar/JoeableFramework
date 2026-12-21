using System.Runtime.InteropServices;
using System.Text.Json;

namespace Joeable.PrintPlugin;

public sealed class PdfiumDocument : IDisposable
{
    private static bool initialized;
    private IntPtr document;
    static PdfiumDocument()
    {
        NativeLibrary.SetDllImportResolver(typeof(PdfiumDocument).Assembly, (name, _, _) =>
        {
            if (name != "pdfium") return IntPtr.Zero;
            var directory = Path.Combine(AppContext.BaseDirectory, "native");
            var manifest = JsonSerializer.Deserialize<NativeDependency>(File.ReadAllBytes(Path.Combine(directory, "dependency.json")), Wire.Json)
                ?? throw new InvalidDataException("PDFium 依赖清单缺失");
            var dll = Path.Combine(directory, "pdfium.dll");
            if (Wire.Hash(File.ReadAllBytes(dll)) != manifest.DllSha256) throw new InvalidDataException("PDFium 原生库摘要不匹配");
            return NativeLibrary.Load(dll);
        });
    }
    public PdfiumDocument(string file)
    {
        // PDFium 所有调用由单一打印线程执行；隔离验证也必须串行。
        if (!initialized) { Native.InitLibrary(); initialized = true; }
        document = Native.LoadDocument(file, null);
        if (document == IntPtr.Zero) throw new InvalidDataException("PDFium 无法读取 PDF，错误码 " + Native.GetLastError());
    }
    public int PageCount => Native.GetPageCount(document);
    public (double Width, double Height) Size(int index)
    {
        var page = OpenPage(index);
        try { return (Native.GetPageWidth(page) * 25.4 / 72, Native.GetPageHeight(page) * 25.4 / 72); }
        finally { Native.ClosePage(page); }
    }
    public void Render(int index, IntPtr dc, int x, int y, int width, int height)
    {
        var page = OpenPage(index);
        try { if (Native.RenderPage(dc, page, x, y, width, height, 0, 0x804) == 0) throw new InvalidOperationException("PDFium 页面绘制失败"); }
        finally { Native.ClosePage(page); }
    }
    public Bitmap Preview(int index, double dpi = 96)
    {
        var (w, h) = Size(index);
        var bitmap = new Bitmap(Math.Max(1, (int)Math.Round(w * dpi / 25.4)), Math.Max(1, (int)Math.Round(h * dpi / 25.4)));
        bitmap.SetResolution((float)dpi, (float)dpi);
        try
        {
            using var graphics = Graphics.FromImage(bitmap);
            graphics.Clear(Color.White);
            var dc = graphics.GetHdc();
            try { Render(index, dc, 0, 0, bitmap.Width, bitmap.Height); }
            finally { graphics.ReleaseHdc(dc); }
            return bitmap;
        }
        catch { bitmap.Dispose(); throw; }
    }
    private IntPtr OpenPage(int index)
    {
        var page = Native.LoadPage(document, index);
        if (page == IntPtr.Zero) throw new InvalidDataException("PDF 第 " + (index + 1) + " 页无效");
        return page;
    }
    public void Dispose() { if (document != IntPtr.Zero) { Native.CloseDocument(document); document = IntPtr.Zero; } }
    private sealed record NativeDependency(string Version, string ArchiveSha256, string DllSha256, string Source);
    private static class Native
    {
        [DllImport("pdfium", EntryPoint = "FPDF_InitLibrary")] internal static extern void InitLibrary();
        [DllImport("pdfium", EntryPoint = "FPDF_LoadDocument")] internal static extern IntPtr LoadDocument([MarshalAs(UnmanagedType.LPUTF8Str)] string path, [MarshalAs(UnmanagedType.LPUTF8Str)] string? password);
        [DllImport("pdfium", EntryPoint = "FPDF_GetLastError")] internal static extern uint GetLastError();
        [DllImport("pdfium", EntryPoint = "FPDF_GetPageCount")] internal static extern int GetPageCount(IntPtr document);
        [DllImport("pdfium", EntryPoint = "FPDF_LoadPage")] internal static extern IntPtr LoadPage(IntPtr document, int index);
        [DllImport("pdfium", EntryPoint = "FPDF_GetPageWidth")] internal static extern double GetPageWidth(IntPtr page);
        [DllImport("pdfium", EntryPoint = "FPDF_GetPageHeight")] internal static extern double GetPageHeight(IntPtr page);
        [DllImport("pdfium", EntryPoint = "FPDF_RenderPage")] internal static extern int RenderPage(IntPtr dc, IntPtr page, int x, int y, int width, int height, int rotate, int flags);
        [DllImport("pdfium", EntryPoint = "FPDF_ClosePage")] internal static extern void ClosePage(IntPtr page);
        [DllImport("pdfium", EntryPoint = "FPDF_CloseDocument")] internal static extern void CloseDocument(IntPtr document);
    }
}
