using System.Drawing;
using System.Text;
using Xunit;

namespace Joeable.PrintPlugin.Tests;

public sealed class NativeTests
{
    [Fact] public void PdfiumLoadsMixedPhysicalPagesAndRendersActualContent()
    {
        using var folder = new TestDirectory();
        var file = Path.Combine(folder.Root, "中文原生样例.pdf"); File.WriteAllBytes(file, Pdf());
        using var doc = new PdfiumDocument(file);
        Assert.Equal(2, doc.PageCount);
        Assert.InRange(doc.Size(0).Width, 209.99, 210.01); Assert.InRange(doc.Size(1).Height, 149.99, 150.01);
        using var image = doc.Preview(0);
        var black = image.GetPixel((int)Math.Round(75 * 96d / 72), image.Height - (int)Math.Round(75 * 96d / 72));
        Assert.True(black.R < 50 && black.G < 50 && black.B < 50, "PDFium 必须绘制真实 PDF 内容，不能只返回白页");
        image.Save(Path.Combine(folder.Root, "render.png"));
    }
    [Fact] public void PhysicalCoordinatesUseIndependentDpiAndHardwareMarginsWithoutScaling()
    {
        var p = new PrintProfile { Width = 100, Height = 150, OffsetX = 2, OffsetY = -1 };
        var r = WindowsPrinting.PhysicalRectangle(p, 300, 600, 12, 24);
        Assert.Equal(1181, r.Width); Assert.Equal(3543, r.Height); Assert.Equal(12, r.X); Assert.Equal(-48, r.Y);
    }
    [Fact] public void CalibrationDrawsVisibleGridAndLocatorMarksWithoutPrinting()
    {
        using var bitmap = new Bitmap(500, 700); bitmap.SetResolution(96, 96);
        using var g = Graphics.FromImage(bitmap); g.Clear(Color.White); g.PageUnit = GraphicsUnit.Millimeter;
        WindowsPrinting.DrawCalibration(g, 100, 150);
        Assert.True(bitmap.GetPixel(38, 38).R < 100);
    }
    internal static byte[] Pdf()
    {
        var objects = new[] { "<< /Type /Catalog /Pages 2 0 R >>", "<< /Type /Pages /Kids [3 0 R 5 0 R] /Count 2 >>",
            "<< /Type /Page /Parent 2 0 R /MediaBox [0 0 595.2756 841.8898] /Contents 4 0 R /Resources << >> >>",
            "<< /Length 28 >>\nstream\n0 0 0 rg 50 50 100 100 re f\nendstream",
            "<< /Type /Page /Parent 2 0 R /MediaBox [0 0 283.4646 425.1969] /Contents 4 0 R /Resources << >> >>" };
        var text = new StringBuilder("%PDF-1.4\n"); var offsets = new List<int> { 0 };
        for (var i = 0; i < objects.Length; i++) { offsets.Add(Encoding.ASCII.GetByteCount(text.ToString())); text.Append($"{i + 1} 0 obj\n{objects[i]}\nendobj\n"); }
        var xref = Encoding.ASCII.GetByteCount(text.ToString()); text.Append($"xref\n0 {objects.Length + 1}\n0000000000 65535 f \n");
        foreach (var offset in offsets.Skip(1)) text.Append($"{offset:0000000000} 00000 n \n");
        text.Append($"trailer\n<< /Size {objects.Length + 1} /Root 1 0 R >>\nstartxref\n{xref}\n%%EOF"); return Encoding.ASCII.GetBytes(text.ToString());
    }
}
