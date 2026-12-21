using System.ComponentModel;
using System.Drawing.Printing;
using System.Runtime.InteropServices;

namespace Joeable.PrintPlugin;

public sealed class WindowsPrinting : IPrintBackend
{
    public static List<PrinterInfo> GetPrinters() => PrinterSettings.InstalledPrinters.Cast<string>().Select(Describe).ToList();
    public static PrinterInfo Describe(string name)
    {
        var settings = new PrinterSettings { PrinterName = name };
        if (!settings.IsValid) throw new InvalidDataException("打印机不存在：" + name);
        var driver = Driver(name);
        return new PrinterInfo(name, driver.Name, driver.Version, settings.SupportsColor, settings.CanDuplex,
            settings.PaperSizes.Cast<PaperSize>().Select(p => new PaperInfo(p.RawKind, p.PaperName, p.Width * 0.254, p.Height * 0.254)).ToList(),
            settings.PaperSources.Cast<PaperSource>().Select(p => new SourceInfo(p.RawKind, p.SourceName)).ToList());
    }
    private static (string Name, string Version) Driver(string name)
    {
        if (!OpenPrinter(name, out var handle, IntPtr.Zero)) throw new Win32Exception(Marshal.GetLastWin32Error(), "无法读取打印机驱动");
        try
        {
            GetPrinterDriver(handle, null, 6, IntPtr.Zero, 0, out var bytes);
            if (bytes is 0 or > 1024 * 1024) throw new InvalidDataException("打印机驱动信息大小无效");
            var buffer = Marshal.AllocHGlobal(checked((int)bytes));
            try
            {
                if (!GetPrinterDriver(handle, null, 6, buffer, bytes, out _)) throw new Win32Exception(Marshal.GetLastWin32Error(), "无法读取打印机驱动版本");
                var info = Marshal.PtrToStructure<DriverInfo6>(buffer);
                return (Marshal.PtrToStringUni(info.Name) ?? "", info.DriverVersion.ToString(System.Globalization.CultureInfo.InvariantCulture));
            }
            finally { Marshal.FreeHGlobal(buffer); }
        }
        finally { ClosePrinter(handle); }
    }
    public static PrinterSettings Validate(PrintProfile profile, int copies)
    {
        RequireSilentPort(profile.PrinterName);
        var info = Describe(profile.PrinterName);
        if (info.DriverName != profile.DriverName || info.DriverVersion != profile.DriverVersion)
            throw new InvalidDataException("打印驱动发生变化，请重新核对并保存打印配置");
        var printer = new PrinterSettings { PrinterName = profile.PrinterName };
        var paper = printer.PaperSizes.Cast<PaperSize>().SingleOrDefault(p => p.RawKind == profile.PaperKind && p.PaperName == profile.PaperName)
            ?? throw new InvalidDataException("驱动纸型已不存在，请在驱动中配置正确纸型");
        var width = (profile.Landscape ? paper.Height : paper.Width) * 0.254;
        var height = (profile.Landscape ? paper.Width : paper.Height) * 0.254;
        if (!double.IsFinite(profile.Width) || !double.IsFinite(profile.Height) || Math.Abs(width - profile.Width) > 0.3 || Math.Abs(height - profile.Height) > 0.3
            || !double.IsFinite(profile.OffsetX) || !double.IsFinite(profile.OffsetY) || Math.Abs(profile.OffsetX) > 100 || Math.Abs(profile.OffsetY) > 100)
            throw new InvalidDataException("纸型、方向或标定偏移无效，不能自动缩放打印");
        var source = printer.PaperSources.Cast<PaperSource>().SingleOrDefault(s => s.RawKind == profile.PaperSourceKind && s.SourceName == profile.PaperSourceName)
            ?? throw new InvalidDataException("纸张来源已变化，请重新选择");
        if (copies < 1 || copies > 99 || copies > printer.MaximumCopies) throw new InvalidDataException("打印机不支持请求的打印份数");
        if (profile.Color && !printer.SupportsColor) throw new InvalidDataException("打印机不支持彩色打印");
        if (profile.Duplex != "simplex" && !printer.CanDuplex) throw new InvalidDataException("打印机不支持双面打印");
        printer.Copies = (short)copies;
        printer.Collate = true;
        printer.Duplex = profile.Duplex switch { "simplex" => Duplex.Simplex, "longEdge" => Duplex.Vertical, "shortEdge" => Duplex.Horizontal, _ => throw new InvalidDataException("双面设置无效") };
        printer.DefaultPageSettings.PaperSize = paper;
        printer.DefaultPageSettings.PaperSource = source;
        printer.DefaultPageSettings.Landscape = profile.Landscape;
        printer.DefaultPageSettings.Color = profile.Color;
        printer.DefaultPageSettings.Margins = new Margins(0, 0, 0, 0);
        return printer;
    }
    private static void RequireSilentPort(string printer)
    {
        if (!OpenPrinter(printer, out var handle, IntPtr.Zero)) throw new Win32Exception(Marshal.GetLastWin32Error(), "无法读取打印端口");
        try
        {
            GetPrinter(handle, 5, IntPtr.Zero, 0, out var bytes);
            if (bytes is 0 or > 1024 * 1024) throw new InvalidDataException("打印端口信息无效");
            var buffer = Marshal.AllocHGlobal(checked((int)bytes));
            try
            {
                if (!GetPrinter(handle, 5, buffer, bytes, out _)) throw new Win32Exception(Marshal.GetLastWin32Error(), "无法读取打印端口");
                CheckPort(Marshal.PtrToStringUni(Marshal.PtrToStructure<PrinterInfo5>(buffer).Port) ?? "");
            }
            finally { Marshal.FreeHGlobal(buffer); }
        }
        finally { ClosePrinter(handle); }
    }
    internal static void CheckPort(string ports)
    {
        if (string.IsNullOrWhiteSpace(ports) || ports.Split(',').Any(p => p.Trim().Equals("FILE:", StringComparison.OrdinalIgnoreCase)
            || p.Trim().Equals("PORTPROMPT:", StringComparison.OrdinalIgnoreCase)))
            throw new InvalidDataException("该打印端口需要交互保存文件，不能用于静默打印；请配置实体打印机");
    }
    public void Print(string pdfPath, IReadOnlyList<PrintUnit> units, Action<int> beforeUnit, Action<int> afterUnit)
    {
        using var pdf = new PdfiumDocument(pdfPath);
        if (units.Count == 0 || pdf.PageCount != units[^1].LastPage + 1) throw new InvalidDataException("PDF 页数与签名载荷不一致");
        var printers = units.Select(u => Validate(u.Profile, u.Copies)).ToList();
        foreach (var unit in units)
            for (var page = unit.FirstPage; page <= unit.LastPage; page++)
            {
                var size = pdf.Size(page);
                if (Math.Abs(size.Width - unit.Width) > 0.1 || Math.Abs(size.Height - unit.Height) > 0.1)
                    throw new InvalidDataException("PDF 实际纸张尺寸与签名或驱动配置不一致");
            }
        for (var i = 0; i < units.Count; i++)
        {
            var unit = units[i];
            var page = unit.FirstPage;
            using var document = Document(printers[i], "Joeable " + Path.GetFileNameWithoutExtension(pdfPath) + " " + (i + 1));
            document.PrintPage += (_, args) =>
            {
                var graphics = args.Graphics ?? throw new InvalidOperationException("打印机未提供绘制设备");
                var dc = graphics.GetHdc();
                var saved = SaveDC(dc);
                try
                {
                    SetMapMode(dc, 1); SetWindowOrgEx(dc, 0, 0, IntPtr.Zero); SetViewportOrgEx(dc, 0, 0, IntPtr.Zero);
                    var dpiX = GetDeviceCaps(dc, 88); var dpiY = GetDeviceCaps(dc, 90);
                    var size = pdf.Size(page);
                    var rectangle = PhysicalRectangle(unit.Profile with { Width = size.Width, Height = size.Height }, dpiX, dpiY, GetDeviceCaps(dc, 112), GetDeviceCaps(dc, 113));
                    pdf.Render(page, dc, rectangle.X, rectangle.Y, rectangle.Width, rectangle.Height);
                }
                finally { if (saved != 0) RestoreDC(dc, saved); graphics.ReleaseHdc(dc); }
                args.HasMorePages = ++page <= unit.LastPage;
            };
            var cancelled = false;
            document.EndPrint += (_, e) => cancelled = e.Cancel;
            beforeUnit(i);
            document.Print();
            if (cancelled) throw new InvalidOperationException("驱动取消打印，提交结果待确认");
            afterUnit(i);
        }
    }
    public static Rectangle PhysicalRectangle(PrintProfile p, double dpiX, double dpiY, int hardwareX, int hardwareY)
    {
        if (dpiX <= 0 || dpiY <= 0) throw new InvalidDataException("打印设备 DPI 无效");
        return new Rectangle((int)Math.Round(p.OffsetX * dpiX / 25.4) - hardwareX, (int)Math.Round(p.OffsetY * dpiY / 25.4) - hardwareY,
            (int)Math.Round(p.Width * dpiX / 25.4), (int)Math.Round(p.Height * dpiY / 25.4));
    }
    private static PrintDocument Document(PrinterSettings printer, string name) => new()
    {
        DocumentName = name, PrinterSettings = printer, DefaultPageSettings = printer.DefaultPageSettings,
        PrintController = new StandardPrintController(), OriginAtMargins = false
    };
    public static void Calibration(PrintProfile profile)
    {
        using var document = Document(Validate(profile, 1), "Joeable 毫米标定页");
        document.PrintPage += (_, args) =>
        {
            var g = args.Graphics ?? throw new InvalidOperationException("无法创建标定页");
            g.PageUnit = GraphicsUnit.Millimeter;
            g.TranslateTransform((float)(profile.OffsetX - args.PageSettings.HardMarginX * 0.254), (float)(profile.OffsetY - args.PageSettings.HardMarginY * 0.254));
            DrawCalibration(g, profile.Width, profile.Height);
        };
        document.Print();
    }
    public static void DrawCalibration(Graphics g, double width, double height)
    {
        using var fine = new Pen(Color.LightGray, 0.1f); using var major = new Pen(Color.Black, 0.2f);
        using var font = new Font("Arial", 7);
        for (var x = 5; x < width; x += 5) g.DrawLine(x % 10 == 0 ? major : fine, x, 5, x, (float)height - 5);
        for (var y = 5; y < height; y += 5) g.DrawLine(y % 10 == 0 ? major : fine, 5, y, (float)width - 5, y);
        g.DrawRectangle(major, 0.2f, 0.2f, (float)width - 0.4f, (float)height - 0.4f);
        foreach (var (x, y) in new[] { (10d, 10d), (width - 10, 10d), (10d, height - 10), (width - 10, height - 10), (width / 2, height / 2) })
        { g.DrawLine(major, (float)x - 3, (float)y, (float)x + 3, (float)y); g.DrawLine(major, (float)x, (float)y - 3, (float)x, (float)y + 3); }
        g.DrawString($"5 mm grid / {width:0.##} x {height:0.##} mm", font, Brushes.Black, 11, 11);
    }
    [StructLayout(LayoutKind.Sequential)] private struct DriverInfo6
    {
        public uint Version; public IntPtr Name, Environment, DriverPath, DataFile, ConfigFile, HelpFile, DependentFiles, MonitorName, DefaultDataType, PreviousNames;
        public System.Runtime.InteropServices.ComTypes.FILETIME DriverDate; public ulong DriverVersion;
        public IntPtr Manufacturer, OemUrl, HardwareId, Provider;
    }
    [StructLayout(LayoutKind.Sequential)] private struct PrinterInfo5
    { public IntPtr Name, Port; public uint Attributes, DeviceTimeout, TransmissionTimeout; }
    [DllImport("winspool.drv", EntryPoint = "GetPrinterW", SetLastError = true)] [return: MarshalAs(UnmanagedType.Bool)] private static extern bool GetPrinter(IntPtr printer, uint level, IntPtr buffer, uint size, out uint needed);
    [DllImport("winspool.drv", EntryPoint = "OpenPrinterW", CharSet = CharSet.Unicode, SetLastError = true)] [return: MarshalAs(UnmanagedType.Bool)] private static extern bool OpenPrinter(string name, out IntPtr handle, IntPtr defaults);
    [DllImport("winspool.drv", EntryPoint = "GetPrinterDriverW", CharSet = CharSet.Unicode, SetLastError = true)] [return: MarshalAs(UnmanagedType.Bool)] private static extern bool GetPrinterDriver(IntPtr printer, string? environment, uint level, IntPtr buffer, uint size, out uint needed);
    [DllImport("winspool.drv")] [return: MarshalAs(UnmanagedType.Bool)] private static extern bool ClosePrinter(IntPtr printer);
    [DllImport("gdi32.dll")] private static extern int GetDeviceCaps(IntPtr dc, int index);
    [DllImport("gdi32.dll")] private static extern int SaveDC(IntPtr dc);
    [DllImport("gdi32.dll")] [return: MarshalAs(UnmanagedType.Bool)] private static extern bool RestoreDC(IntPtr dc, int saved);
    [DllImport("gdi32.dll")] private static extern int SetMapMode(IntPtr dc, int mode);
    [DllImport("gdi32.dll")] [return: MarshalAs(UnmanagedType.Bool)] private static extern bool SetWindowOrgEx(IntPtr dc, int x, int y, IntPtr previous);
    [DllImport("gdi32.dll")] [return: MarshalAs(UnmanagedType.Bool)] private static extern bool SetViewportOrgEx(IntPtr dc, int x, int y, IntPtr previous);
}
