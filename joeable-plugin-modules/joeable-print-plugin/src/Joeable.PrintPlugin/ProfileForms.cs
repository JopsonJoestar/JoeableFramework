namespace Joeable.PrintPlugin;

internal sealed class ProfilesForm : Form
{
    public readonly DataGridView Grid = UiResources.Grid("profiles");
    public readonly Button Add, Edit, Calibration;
    public readonly Label Empty;
    public PrintProfile? Selected => Grid.SelectedRows.Count > 0 ? Grid.SelectedRows[0].Tag as PrintProfile : null;

    public ProfilesForm(string printer)
    {
        var ui = new UiResources(this);
        Text = UiResources.ProductName + " · 打印方案"; Size = new Size(940, 540); MinimumSize = new Size(800, 440);
        var layout = new TableLayoutPanel { Dock = DockStyle.Fill, ColumnCount = 1, RowCount = 4, Padding = new Padding(18) };
        layout.ColumnStyles.Add(new ColumnStyle(SizeType.Percent, 100));
        layout.RowStyles.Add(new RowStyle(SizeType.Absolute, 38)); layout.RowStyles.Add(new RowStyle(SizeType.Absolute, 48));
        layout.RowStyles.Add(new RowStyle(SizeType.Absolute, 48)); layout.RowStyles.Add(new RowStyle(SizeType.Percent, 100));
        layout.Controls.Add(new Label { Text = "打印方案 · " + printer, Font = ui.TitleFont, Dock = DockStyle.Fill, AutoEllipsis = true }, 0, 0);
        layout.Controls.Add(new Label { Text = "保存纸张、方向、供纸和偏移，供网页打印设置选择。方案变更后，请在网页重新核对保存。",
            Dock = DockStyle.Fill, ForeColor = UiResources.Muted, AutoSize = true }, 0, 1);
        var actions = new FlowLayoutPanel { Dock = DockStyle.Fill, WrapContents = false };
        Add = ui.Button("新增方案", "plus-white", "addProfile", true);
        Edit = ui.Button("编辑方案", "pencil", "editProfile");
        Calibration = ui.Button("打印标定页", "printer", "calibrate");
        actions.Controls.AddRange([Add, Edit, Calibration]); layout.Controls.Add(actions, 0, 2);
        foreach (var (name, title, width) in new[] { ("name", "方案名称", 180), ("paper", "纸张及尺寸", 220), ("direction", "方向", 70), ("source", "供纸方式", 130) })
            Grid.Columns.Add(new DataGridViewTextBoxColumn { Name = name, HeaderText = title, AutoSizeMode = DataGridViewAutoSizeColumnMode.Fill, FillWeight = width,
                MinimumWidth = name switch { "paper" => 170, "direction" => 60, _ => 100 } });
        Grid.Columns.Add(new DataGridViewTextBoxColumn { Name = "offset", HeaderText = "偏移 X / Y（mm）", AutoSizeMode = DataGridViewAutoSizeColumnMode.Fill, MinimumWidth = 150 });
        var body = new Panel { Dock = DockStyle.Fill, BackColor = Color.White };
        Empty = new Label { Name = "emptyProfiles", Text = "暂无打印方案。新增方案后，可在网页打印设置中选择使用。",
            Dock = DockStyle.Fill, TextAlign = ContentAlignment.MiddleCenter, ForeColor = UiResources.Muted };
        body.Controls.Add(Grid); body.Controls.Add(Empty); layout.Controls.Add(body, 0, 3); Controls.Add(layout);
        Grid.SelectionChanged += (_, _) => { Edit.Enabled = Calibration.Enabled = Selected is not null; };
        Grid.CellDoubleClick += (_, e) => { if (e.RowIndex >= 0) Edit.PerformClick(); };
        KeyPreview = true; KeyDown += (_, e) => { if (e.KeyCode == Keys.Escape) Close(); };
        Reload([]);
    }
    public void Reload(IEnumerable<PrintProfile> profiles, string? selectedId = null)
    {
        selectedId ??= Selected?.ProfileId; Grid.Rows.Clear();
        foreach (var p in profiles)
        {
            var row = Grid.Rows[Grid.Rows.Add(p.Name, $"{p.PaperName} · {p.Width:0.###} × {p.Height:0.###} mm", p.Landscape ? "横向" : "纵向",
                p.PaperSourceName, $"{p.OffsetX:0.#} / {p.OffsetY:0.#}")]; row.Tag = p;
        }
        Empty.Visible = Grid.RowCount == 0; Grid.Visible = !Empty.Visible; Grid.ClearSelection();
        if (Grid.RowCount > 0)
        {
            var selected = Grid.Rows.Cast<DataGridViewRow>().FirstOrDefault(r => ((PrintProfile)r.Tag!).ProfileId == selectedId) ?? Grid.Rows[0];
            Grid.CurrentCell = selected.Cells[0]; selected.Selected = true;
        }
        Edit.Enabled = Calibration.Enabled = Selected is not null;
    }
}

internal sealed class ProfileForm : Form
{
    public PrintProfile? Value { get; private set; }
    public ProfileForm(PrinterInfo info, PrintProfile? previous, Action<PrintProfile> validate)
    {
        var ui = new UiResources(this);
        Text = UiResources.ProductName + (previous is null ? " · 新增打印方案" : " · 编辑打印方案");
        Size = new Size(690, Math.Min(700, Screen.FromControl(this).WorkingArea.Height - 60)); MinimumSize = new Size(620, 540);
        var layout = new TableLayoutPanel { Dock = DockStyle.Fill, ColumnCount = 1, RowCount = 3, Padding = new Padding(18) };
        layout.ColumnStyles.Add(new ColumnStyle(SizeType.Percent, 100));
        layout.RowStyles.Add(new RowStyle(SizeType.Percent, 100)); layout.RowStyles.Add(new RowStyle(SizeType.AutoSize)); layout.RowStyles.Add(new RowStyle(SizeType.AutoSize));
        var body = new Panel { Dock = DockStyle.Fill, AutoScroll = true };
        var sections = new TableLayoutPanel { Dock = DockStyle.Top, AutoSize = true, ColumnCount = 1 };
        sections.ColumnStyles.Add(new ColumnStyle(SizeType.Percent, 100)); body.Controls.Add(sections);
        TableLayoutPanel Section(string title)
        {
            var group = new GroupBox { Text = title, Dock = DockStyle.Fill, AutoSize = true, AutoSizeMode = AutoSizeMode.GrowAndShrink, Padding = new Padding(12, 20, 12, 12), Margin = new Padding(0, 0, 0, 12) };
            var panel = new TableLayoutPanel { AutoSize = true, Dock = DockStyle.Fill, ColumnCount = 2, Padding = new Padding(4) };
            panel.ColumnStyles.Add(new ColumnStyle(SizeType.Absolute, 130)); panel.ColumnStyles.Add(new ColumnStyle(SizeType.Percent, 100));
            group.Controls.Add(panel); sections.RowStyles.Add(new RowStyle(SizeType.AutoSize)); sections.Controls.Add(group, 0, sections.RowCount++); return panel;
        }
        void Row(TableLayoutPanel panel, string label, Control control)
        {
            var row = panel.RowCount++; panel.RowStyles.Add(new RowStyle(SizeType.AutoSize)); control.Dock = DockStyle.Fill;
            control.Margin = new Padding(3, 4, 3, 4);
            panel.Controls.Add(new Label { Text = label, AutoSize = true, Padding = new Padding(0, 7, 0, 0) }, 0, row); panel.Controls.Add(control, 1, row);
        }
        var basic = Section("基本打印设置");
        var name = new TextBox { Name = "profileName", Text = previous?.Name ?? "新打印方案" };
        var paper = new ComboBox { Name = "paper", DropDownStyle = ComboBoxStyle.DropDownList, DisplayMember = nameof(PaperInfo.Name) };
        paper.Items.AddRange(info.Papers.Cast<object>().ToArray()); paper.SelectedIndex = paper.Items.Count > 0 ? 0 : -1;
        var source = new ComboBox { Name = "source", DropDownStyle = ComboBoxStyle.DropDownList, DisplayMember = nameof(SourceInfo.Name) };
        source.Items.AddRange(info.Sources.Cast<object>().ToArray()); source.SelectedIndex = source.Items.Count > 0 ? 0 : -1;
        var landscape = new CheckBox { Name = "landscape", Text = "横向（不勾选为纵向）", AutoSize = true, Checked = previous?.Landscape ?? false };
        var color = new CheckBox { Name = "color", Text = info.SupportsColor ? "彩色（不勾选为黑白）" : "此打印机不支持彩色，请保持不勾选", AutoSize = true,
            Checked = previous?.Color ?? false, Enabled = info.SupportsColor || previous?.Color == true };
        var duplex = new ComboBox { Name = "duplex", DropDownStyle = ComboBoxStyle.DropDownList,
            Enabled = info.CanDuplex || previous is { Duplex: not "simplex" } };
        duplex.Items.AddRange(["单面", "长边双面", "短边双面"]);
        duplex.SelectedIndex = previous?.Duplex switch { "longEdge" => 1, "shortEdge" => 2, _ => 0 };
        if (previous is not null)
        {
            paper.SelectedItem = info.Papers.FirstOrDefault(p => p.Kind == previous.PaperKind && p.Name == previous.PaperName);
            source.SelectedItem = info.Sources.FirstOrDefault(s => s.Kind == previous.PaperSourceKind && s.Name == previous.PaperSourceName);
        }
        var dimensions = new Label { Name = "dimensions", AutoSize = true };
        void UpdateSize() => dimensions.Text = paper.SelectedItem is PaperInfo p
            ? landscape.Checked ? $"{p.Height:0.###} × {p.Width:0.###} mm" : $"{p.Width:0.###} × {p.Height:0.###} mm"
            : "请重新选择驱动纸型";
        paper.SelectedIndexChanged += (_, _) => UpdateSize(); landscape.CheckedChanged += (_, _) => UpdateSize(); UpdateSize();
        Row(basic, "方案名称", name); Row(basic, "打印机", new Label { AutoSize = true, Text = info.Name });
        Row(basic, "驱动纸型", paper); Row(basic, "纸张来源", source); Row(basic, "方向", landscape); Row(basic, "实际尺寸", dimensions);
        Row(basic, "颜色", color); Row(basic, "单双面", duplex);
        if (!info.CanDuplex) Row(basic, "设备能力", new Label { AutoSize = true, Text = "此打印机不支持自动双面打印", ForeColor = UiResources.Muted });
        var offsets = Section("标定偏移");
        var x = Number("offsetX", previous?.OffsetX ?? 0); var y = Number("offsetY", previous?.OffsetY ?? 0);
        Row(offsets, "水平偏移（mm）", x); Row(offsets, "垂直偏移（mm）", y);
        Row(offsets, "调整说明", new Label { AutoSize = true, MaximumSize = new Size(360, 0), Text = "偏右减小 X，偏下减小 Y。输出始终为 1:1，不改变系统打印默认设置。", ForeColor = UiResources.Muted });
        Row(offsets, "驱动信息", new Label { AutoSize = true, Text = info.DriverName + " / " + info.DriverVersion, ForeColor = UiResources.Muted });
        var error = new Label { Name = "error", AutoSize = true, Dock = DockStyle.Fill, ForeColor = Color.Firebrick, Padding = new Padding(0, 8, 0, 8) };
        var buttons = new FlowLayoutPanel { Dock = DockStyle.Fill, AutoSize = true, FlowDirection = FlowDirection.RightToLeft, Padding = new Padding(0, 8, 0, 0) };
        var save = ui.Button("核对并保存", "check-white", "saveProfile", true);
        var cancel = ui.Button("取消", "x", "cancel"); cancel.DialogResult = DialogResult.Cancel;
        buttons.Controls.AddRange([save, cancel]); layout.Controls.Add(body, 0, 0); layout.Controls.Add(error, 0, 1); layout.Controls.Add(buttons, 0, 2); Controls.Add(layout);
        AcceptButton = save; CancelButton = cancel;
        save.Click += (_, _) =>
        {
            try
            {
                if (paper.SelectedItem is not PaperInfo p || source.SelectedItem is not SourceInfo s || string.IsNullOrWhiteSpace(name.Text))
                    throw new InvalidDataException("请填写方案名称，并完整选择驱动纸型及纸张来源");
                var value = new PrintProfile { ProfileId = previous?.ProfileId ?? Guid.NewGuid().ToString("N"), Name = name.Text.Trim(), PrinterName = info.Name,
                    DriverName = info.DriverName, DriverVersion = info.DriverVersion, PaperKind = p.Kind, PaperName = p.Name,
                    Width = landscape.Checked ? p.Height : p.Width, Height = landscape.Checked ? p.Width : p.Height, Landscape = landscape.Checked,
                    PaperSourceKind = s.Kind, PaperSourceName = s.Name, OffsetX = (double)x.Value, OffsetY = (double)y.Value, Color = color.Checked,
                    Duplex = duplex.SelectedIndex switch { 1 => "longEdge", 2 => "shortEdge", _ => "simplex" } };
                validate(value); Value = value; DialogResult = DialogResult.OK;
            }
            catch (Exception ex) { error.Text = ex.Message; }
        };
    }
    private static NumericUpDown Number(string name, double value) => new() { Name = name, Minimum = -100, Maximum = 100, DecimalPlaces = 1, Increment = 0.1m, Value = (decimal)value };
}
