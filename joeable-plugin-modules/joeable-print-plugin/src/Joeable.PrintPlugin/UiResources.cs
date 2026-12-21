namespace Joeable.PrintPlugin;

internal sealed class UiResources
{
    public const string ProductName = "Joeable打印插件";
    public static readonly Color Background = Color.FromArgb(245, 247, 251);
    public static readonly Color TextColor = Color.FromArgb(39, 51, 70);
    public static readonly Color Muted = Color.FromArgb(100, 116, 139);
    public static readonly Color Border = Color.FromArgb(221, 227, 236);
    public static readonly Color Primary = Color.FromArgb(37, 99, 235);
    public readonly ImageList Images = new() { ColorDepth = ColorDepth.Depth32Bit };
    public readonly Icon Brand;
    public readonly Bitmap BrandImage;
    public readonly ToolTip Tips = new() { AutoPopDelay = 10000 };
    public readonly Font TitleFont = new("Microsoft YaHei UI", 15, FontStyle.Bold);
    private readonly Font font = new("Microsoft YaHei UI", 9F);
    private readonly Dictionary<string, Image> icons = new(StringComparer.Ordinal);

    public UiResources(Form form)
    {
        using var stream = Open("Joeable.ico"); Brand = new Icon(stream, new Size(32, 32)); BrandImage = Brand.ToBitmap();
        foreach (var resource in typeof(UiResources).Assembly.GetManifestResourceNames().Where(n => n.EndsWith(".png", StringComparison.Ordinal)))
        {
            var file = resource["Joeable.PrintPlugin.Assets.".Length..];
            using var imageStream = Open(file); using var bitmap = Image.FromStream(imageStream);
            icons.Add(Path.GetFileNameWithoutExtension(file), new Bitmap(bitmap));
        }
        form.Font = font; form.Icon = Brand; form.BackColor = Background; form.ForeColor = TextColor;
        form.AutoScaleMode = AutoScaleMode.Dpi; form.StartPosition = FormStartPosition.CenterParent;
        Scale(form.DeviceDpi);
        form.DpiChanged += (_, e) => Scale(e.DeviceDpiNew);
        form.Disposed += (_, _) => { Tips.Dispose(); Images.Dispose(); foreach (var image in icons.Values) image.Dispose(); BrandImage.Dispose(); Brand.Dispose(); TitleFont.Dispose(); font.Dispose(); };
    }
    private static Stream Open(string file) => typeof(UiResources).Assembly.GetManifestResourceStream("Joeable.PrintPlugin.Assets." + file)
        ?? throw new InvalidDataException("插件图标资源缺失：" + file);
    private void Scale(int dpi)
    {
        Images.Images.Clear(); Images.ImageSize = new Size(20 * dpi / 96, 20 * dpi / 96);
        foreach (var (key, image) in icons) Images.Images.Add(key, image);
    }
    public Image GetImage(string key) => icons.TryGetValue(key, out var image) ? image : throw new InvalidDataException("插件图标资源缺失：" + key);
    public Button Button(string text, string icon, string name, bool primary = false)
    {
        var button = new Button { Text = text, Name = name, AccessibleName = text, AutoSize = true,
            MinimumSize = new Size(0, 32), Padding = new Padding(9, 3, 9, 3), Margin = new Padding(0, 0, 8, 0),
            FlatStyle = FlatStyle.Flat, BackColor = primary ? Primary : Color.White, ForeColor = primary ? Color.White : TextColor,
            ImageList = Images, ImageKey = icon, TextImageRelation = TextImageRelation.ImageBeforeText, Cursor = Cursors.Hand };
        button.FlatAppearance.BorderColor = primary ? Primary : Border; return button;
    }
    public ToolStripMenuItem Menu(string text, string icon) => new(text, GetImage(icon));
    public static DataGridView Grid(string name) => new() { Dock = DockStyle.Fill, Name = name, ReadOnly = true,
        AllowUserToAddRows = false, AllowUserToDeleteRows = false, AutoGenerateColumns = false, MultiSelect = false,
        SelectionMode = DataGridViewSelectionMode.FullRowSelect, RowHeadersVisible = false, BackgroundColor = Color.White,
        BorderStyle = BorderStyle.None, GridColor = Border, EnableHeadersVisualStyles = false,
        ColumnHeadersHeight = 38, RowTemplate = { Height = 34 },
        ColumnHeadersDefaultCellStyle = new DataGridViewCellStyle { BackColor = Background, ForeColor = Muted, Padding = new Padding(6, 0, 6, 0) },
        DefaultCellStyle = new DataGridViewCellStyle { Padding = new Padding(6, 0, 6, 0), SelectionBackColor = Color.FromArgb(229, 238, 255), SelectionForeColor = TextColor } };
}
