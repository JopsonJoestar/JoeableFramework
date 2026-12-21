using System.Drawing;
using System.Drawing.Imaging;
using System.Diagnostics;
using System.Reflection;
using System.Windows.Forms;
using Xunit;

namespace Joeable.PrintPlugin.Tests;

public sealed class WindowTests
{
    [Fact] public void ProfilesExplainEmptyStateSelectSavedSchemeAndOpenSelectedEditor() => OnUi(() =>
    {
        using var f = new PrintFixture(); using var form = new ProfilesForm(f.Profile.PrinterName) { Opacity = 0, ShowInTaskbar = false };
        form.Show(); Application.DoEvents();
        Assert.Contains("Joeable打印插件", form.Text); Assert.NotNull(form.Icon);
        Assert.True(form.Empty.Visible); Assert.Contains("暂无打印方案", form.Empty.Text);
        Assert.True(form.Add.Enabled); Assert.False(form.Edit.Enabled); Assert.False(form.Calibration.Enabled);
        foreach (var button in new[] { form.Add, form.Edit, form.Calibration }) Assert.True(button.ImageList!.Images.ContainsKey(button.ImageKey));
        SaveWindow(form, "profiles-empty.png");
        var second = f.Profile with { ProfileId = Guid.NewGuid().ToString("N"), Name = "标签方案", PaperName = "100 × 150", Width = 100, Height = 150, PaperSourceName = "自动供纸" };
        form.Reload([f.Profile, second], second.ProfileId);
        Assert.False(form.Empty.Visible); Assert.Equal(second.ProfileId, form.Selected!.ProfileId);
        Assert.True(form.Edit.Enabled); Assert.True(form.Calibration.Enabled);
        Assert.Contains("100 × 150", Assert.IsType<string>(form.Grid.SelectedRows[0].Cells[1].Value));
        var opened = 0; form.Edit.Click += (_, _) => opened++;
        typeof(DataGridView).GetMethod("OnCellDoubleClick", BindingFlags.Instance | BindingFlags.NonPublic)!
            .Invoke(form.Grid, [new DataGridViewCellEventArgs(0, 1)]);
        Assert.Equal(1, opened);
        var edited = second with { Name = "标签方案（已核对）", OffsetX = 0.5 };
        form.Reload([f.Profile, edited], edited.ProfileId); Assert.Equal(edited, form.Selected);
        Assert.Equal(edited.Name, form.Grid.SelectedRows[0].Cells[0].Value);
        SaveWindow(form, "profiles-filled.png");
        form.Size = form.MinimumSize; Application.DoEvents();
        Assert.True(form.Grid.Columns.GetColumnsWidth(DataGridViewElementStates.Visible) <= form.Grid.ClientSize.Width);
        form.Reload([]); Assert.False(form.Edit.Enabled); Assert.False(form.Calibration.Enabled);
    });

    [Fact] public void EditorRetainsIdentityValidatesRawSettingsAndSupportsCancel() => OnUi(() =>
    {
        using var f = new PrintFixture();
        var info = new PrinterInfo(f.Profile.PrinterName, "隔离驱动", "1", false, false, [new PaperInfo(1, "A4", 210, 297)], [new SourceInfo(1, "自动供纸")]);
        var old = f.Profile with { PaperKind = 1, PaperName = "A4", PaperSourceKind = 1, PaperSourceName = "自动供纸" };
        var reject = true; var checks = 0;
        using var form = new ProfileForm(info, old, profile => { checks++; if (reject) throw new InvalidDataException("驱动已变化，请重新核对"); }) { Opacity = 0, ShowInTaskbar = false };
        form.Show(); Application.DoEvents();
        T Find<T>(string name) where T : Control => (T)form.Controls.Find(name, true).Single();
        Assert.Equal("210 × 297 mm", Find<Label>("dimensions").Text);
        Assert.False(Find<CheckBox>("color").Enabled); Assert.False(Find<ComboBox>("duplex").Enabled);
        Find<TextBox>("profileName").Text = " A4 套打 "; Find<CheckBox>("landscape").Checked = true;
        Assert.Equal("297 × 210 mm", Find<Label>("dimensions").Text);
        Find<NumericUpDown>("offsetX").Value = 1.2m; Find<NumericUpDown>("offsetY").Value = -0.5m;
        var save = Find<Button>("saveProfile"); Assert.Same(save, form.AcceptButton); Assert.Same(Find<Button>("cancel"), form.CancelButton);
        SaveWindow(form, "profile-editor.png");
        save.PerformClick(); Assert.Null(form.Value); Assert.Equal(DialogResult.None, form.DialogResult);
        Assert.Contains("驱动已变化", Find<Label>("error").Text); Assert.Equal(1, checks);
        var groups = form.Controls.Cast<Control>().SelectMany(Descendants).OfType<GroupBox>().ToArray();
        Assert.Equal(2, groups.Length); Assert.Equal(groups[0].Width, groups[1].Width);
        SaveWindow(form, "profile-editor-validation.png");
        form.Size = form.MinimumSize; Application.DoEvents();
        Assert.True(save.Parent!.Bottom <= save.Parent.Parent!.ClientSize.Height);
        reject = false; save.PerformClick(); Assert.Equal(2, checks); Assert.Equal(DialogResult.OK, form.DialogResult);
        Assert.Equal(old.ProfileId, form.Value!.ProfileId); Assert.Equal("A4 套打", form.Value.Name);
        Assert.Equal(297, form.Value.Width); Assert.Equal(210, form.Value.Height);
        Assert.Equal(1.2, form.Value.OffsetX); Assert.Equal(-0.5, form.Value.OffsetY); Assert.Equal("simplex", form.Value.Duplex);
        using var cancel = new ProfileForm(info, null, _ => throw new InvalidOperationException("取消不能触发保存")) { Opacity = 0, ShowInTaskbar = false };
        cancel.Show(); Application.DoEvents(); ((Button)cancel.CancelButton!).PerformClick();
        Assert.Null(cancel.Value); Assert.Equal(DialogResult.Cancel, cancel.DialogResult);
        using var missing = new ProfileForm(info with { Papers = [], Sources = [] }, old, _ => throw new InvalidOperationException("缺少纸型不能保存")) { Opacity = 0, ShowInTaskbar = false };
        missing.Show(); Application.DoEvents(); ((Button)missing.AcceptButton!).PerformClick();
        Assert.Null(missing.Value); Assert.Contains("完整选择", ((Label)missing.Controls.Find("error", true).Single()).Text);
        using var repair = new ProfileForm(info, old with { Color = true, Duplex = "longEdge" }, _ => { }) { Opacity = 0, ShowInTaskbar = false };
        repair.Show(); Application.DoEvents();
        var oldColor = (CheckBox)repair.Controls.Find("color", true).Single();
        var oldDuplex = (ComboBox)repair.Controls.Find("duplex", true).Single();
        Assert.True(oldColor.Checked); Assert.True(oldColor.Enabled); Assert.Equal(1, oldDuplex.SelectedIndex); Assert.True(oldDuplex.Enabled);
        oldColor.Checked = false; oldDuplex.SelectedIndex = 0; ((Button)repair.AcceptButton!).PerformClick();
        Assert.False(repair.Value!.Color); Assert.Equal("simplex", repair.Value.Duplex);
    });

    [Theory] [InlineData(820, 460, 1f)] [InlineData(1000, 650, 1f)] [InlineData(820, 460, 1.5f)] [InlineData(1000, 650, 1.5f)]
    public void BrandStartupCopyAndToolbarFitAtWindowSizes(int width, int height, float scale) => OnUi(() =>
    {
        using var folder = new TestDirectory(); var store = new AgentStore(folder.Root); store.WriteSettings(new AgentSettings());
        using var form = new MainForm(store, false) { Opacity = 0, ShowInTaskbar = false };
        form.Show(); Application.DoEvents(); form.Scale(new SizeF(scale, scale));
        using var font = new Font(form.Font.FontFamily, form.Font.Size * scale);
        var title = form.Controls.Find("brandTitle", true).Single();
        using var titleFont = new Font(title.Font.FontFamily, title.Font.Size * scale, title.Font.Style);
        form.Font = font; title.Font = titleFont;
        form.Size = new Size((int)(width * scale), (int)(height * scale)); Application.DoEvents();
        Assert.Equal("Joeable打印插件", form.Text); Assert.NotNull(form.Icon);
        var tools = (ToolStripMenuItem)form.MainMenuStrip!.Items[0];
        var startup = (ToolStripMenuItem)tools.DropDownItems[0];
        Assert.Equal("开机启动", startup.Text); Assert.Contains("登录 Windows 后", startup.ToolTipText); Assert.False(startup.Checked);
        foreach (ToolStripMenuItem menu in form.MainMenuStrip.Items) { Assert.NotNull(menu.Image); foreach (ToolStripItem child in menu.DropDownItems) Assert.NotNull(child.Image); }
        var pause = (Button)form.Controls.Find("pause", true).Single(); var search = form.Controls.Find("search", true).Single();
        Assert.True(search.Right <= search.Parent!.ClientSize.Width); Assert.True(pause.Bottom <= pause.Parent!.ClientSize.Height);
        Assert.True(pause.ImageList!.Images.ContainsKey("pause"));
        pause.PerformClick(); Assert.Equal("play", pause.ImageKey); pause.PerformClick(); Assert.Equal("pause", pause.ImageKey);
        var exe = Path.Combine(Path.GetDirectoryName(typeof(MainForm).Assembly.Location)!, "Joeable.PrintPlugin.exe");
        Assert.Equal("Joeable打印插件", FileVersionInfo.GetVersionInfo(exe).ProductName);
        using var icon = Icon.ExtractAssociatedIcon(exe); Assert.NotNull(icon);
        SaveWindow(form, $"main-{width}-{scale:0.0}.png");
        form.Close(); Assert.False(form.Visible); Assert.False(form.IsDisposed);
        tools.DropDownItems[1].PerformClick(); Application.DoEvents(); Assert.True(form.IsDisposed);
        Assert.False(store.ReadSettings().StartAtLogin);
    });

    private static void SaveWindow(Form form, string file)
    {
        var output = Path.Combine(AppContext.BaseDirectory, ".artifacts"); Directory.CreateDirectory(output);
        using var bitmap = new Bitmap(form.Width, form.Height); form.DrawToBitmap(bitmap, new Rectangle(Point.Empty, form.Size));
        bitmap.Save(Path.Combine(output, file), ImageFormat.Png);
    }
    private static IEnumerable<Control> Descendants(Control parent) => parent.Controls.Cast<Control>().SelectMany(child => new[] { child }.Concat(Descendants(child)));
    private static void OnUi(Action action)
    {
        Exception? failure = null;
        var thread = new Thread(() => { try { Application.EnableVisualStyles(); action(); } catch (Exception ex) { failure = ex; } }) { IsBackground = true };
        thread.SetApartmentState(ApartmentState.STA); thread.Start(); Assert.True(thread.Join(TimeSpan.FromSeconds(25)));
        if (failure is not null) System.Runtime.ExceptionServices.ExceptionDispatchInfo.Capture(failure).Throw();
    }
    [Fact] public void PrinterWindowSearchPauseClearAndTrayClosePreserveJobRecords()
    {
        Exception? failure = null;
        var thread = new Thread(() =>
        {
            try
            {
                Application.EnableVisualStyles();
                using var folder = new TestDirectory(); using var f = new PrintFixture(); var store = new AgentStore(folder.Root);
                store.WriteSettings(f.Settings with { Sites = [] });
                var submitted = new JobRecord(f.Manifest.RequestId, f.Origin, "fixture", "SUBMITTED", "已提交 Windows", DateTimeOffset.UtcNow,
                    [new UnitResult(0, 1, f.Profile.PrinterName, "SUBMITTED")], null) { ReceivedAt = DateTimeOffset.UtcNow };
                var unknown = submitted with { RequestId = Guid.NewGuid().ToString("N"), State = "UNKNOWN", Message = "请核对 Windows 队列", ReceivedAt = null };
                var failed = submitted with { RequestId = Guid.NewGuid().ToString("N"), State = "FAILED", Message = "驱动纸型已变化" };
                foreach (var job in new[] { submitted, unknown, failed }) store.Save(job);
                using var form = new MainForm(store, false) { Opacity = 0, ShowInTaskbar = false };
                form.Show(); Application.DoEvents();
                try
                {
                    var tabs = (TabControl)form.Controls.Find("printers", true).Single();
                    tabs.SelectedTab = tabs.TabPages.Cast<TabPage>().Single(p => Equals(p.Tag, f.Profile.PrinterName));
                    var grid = (DataGridView)form.Controls.Find("jobs", true).Single();
                    Assert.Equal(3, grid.RowCount); Assert.Contains(grid.Rows.Cast<DataGridViewRow>(), r => Equals(r.Cells[3].Value, "—"));
                    var pause = (Button)form.Controls.Find("pause", true).Single(); pause.PerformClick(); Assert.Equal("继续全部", pause.Text);
                    pause.PerformClick(); Assert.Equal("暂停全部", pause.Text);
                    var search = (TextBox)form.Controls.Find("search", true).Single(); search.Text = submitted.RequestId[..8].ToUpperInvariant();
                    Assert.Equal(1, grid.RowCount); search.Clear();
                    var output = Path.Combine(AppContext.BaseDirectory, ".artifacts"); Directory.CreateDirectory(output);
                    using (var bitmap = new Bitmap(form.Width, form.Height)) { form.DrawToBitmap(bitmap, form.Bounds with { X = 0, Y = 0 }); bitmap.Save(Path.Combine(output, "task-manager.png"), ImageFormat.Png); }
                    var clear = grid.Parent!.Controls.Cast<Control>().SelectMany(c => c.Controls.Cast<Control>()).OfType<Button>().Single(b => b.Text == "清理已结束任务");
                    clear.PerformClick(); Assert.Equal(1, grid.RowCount); Assert.Equal(unknown.RequestId, grid.Rows[0].Cells[0].Value);
                    Assert.Equal(3, store.Recover().Count); Assert.Contains(f.Profile.PrinterName, store.ReadSettings().HistoryClearedAt.Keys);
                    form.Close(); Assert.False(form.Visible); Assert.False(form.IsDisposed);
                }
                finally
                {
                    ((ToolStripMenuItem)form.MainMenuStrip!.Items[0]).DropDownItems[1].PerformClick(); Application.DoEvents();
                }
                Assert.True(form.IsDisposed);
            }
            catch (Exception ex) { failure = ex; }
        });
        thread.SetApartmentState(ApartmentState.STA); thread.Start(); Assert.True(thread.Join(TimeSpan.FromSeconds(20)));
        if (failure is not null) System.Runtime.ExceptionServices.ExceptionDispatchInfo.Capture(failure).Throw();
    }
}
