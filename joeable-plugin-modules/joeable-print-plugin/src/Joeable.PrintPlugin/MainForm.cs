using Microsoft.Extensions.Logging;

namespace Joeable.PrintPlugin;

internal sealed class MainForm : Form
{
    private readonly AgentStore store;
    private AgentSettings settings;
    private readonly FileLog logs;
    private readonly ILogger logger;
    private readonly PrintQueue queue;
    private AgentServer? server;
    private readonly UiResources ui;
    private readonly TabControl printers = new() { Dock = DockStyle.Fill, Name = "printers" };
    private readonly DataGridView jobs = UiResources.Grid("jobs");
    private readonly Button pause;
    private readonly TextBox search = new() { Name = "search", Width = 190, PlaceholderText = "输入任务编号搜索", AccessibleName = "任务编号搜索", Margin = new Padding(0, 6, 0, 0) };
    private readonly Label statistics = new() { Dock = DockStyle.Fill, TextAlign = ContentAlignment.MiddleLeft, Padding = new Padding(10, 0, 0, 0) };
    private readonly Label status = new() { Dock = DockStyle.Fill, TextAlign = ContentAlignment.MiddleLeft, Padding = new Padding(10, 0, 0, 0) };
    private readonly NotifyIcon tray;
    private readonly System.Windows.Forms.Timer refresh = new() { Interval = 2000 };
    private bool exiting, exitInProgress;
    private string connectionStatus = "正在启动" + UiResources.ProductName;
    private string? CurrentPrinter => printers.SelectedTab?.Tag as string;

    public MainForm(AgentStore store, bool hidden)
    {
        this.store = store; settings = store.ReadSettings();
        var distributed = Path.Combine(AppContext.BaseDirectory, "trusted-sites.json");
        if (File.Exists(distributed)) { settings = settings with { Sites = Installation.ReadDistributedSites(distributed) }; store.WriteSettings(settings); }
        logs = new FileLog(Path.Combine(store.Root, "agent.log")); logger = logs.CreateLogger("打印组件");
        queue = new PrintQueue(store, Snapshot, new WindowsPrinting(), logger);
        ui = new UiResources(this); pause = ui.Button("暂停全部", "pause", "pause");
        Text = UiResources.ProductName; Width = 1000; Height = 650; MinimumSize = new Size(820, 460);
        var layout = new TableLayoutPanel { Dock = DockStyle.Fill, ColumnCount = 1, RowCount = 6, Padding = Padding.Empty, Margin = Padding.Empty };
        layout.ColumnStyles.Add(new ColumnStyle(SizeType.Percent, 100));
        foreach (var height in new[] { 64, 38, 54 }) layout.RowStyles.Add(new RowStyle(SizeType.Absolute, height));
        layout.RowStyles.Add(new RowStyle(SizeType.Percent, 100));
        layout.RowStyles.Add(new RowStyle(SizeType.Absolute, 32)); layout.RowStyles.Add(new RowStyle(SizeType.Absolute, 30));
        var header = new Panel { Dock = DockStyle.Fill, BackColor = Color.White, Margin = Padding.Empty, Padding = new Padding(14, 0, 10, 0) };
        var brand = new Panel { Dock = DockStyle.Left, Width = 310 };
        brand.Controls.Add(new Label { Name = "brandTitle", Dock = DockStyle.Fill, Text = UiResources.ProductName, Font = ui.TitleFont,
            TextAlign = ContentAlignment.MiddleLeft, Padding = new Padding(10, 0, 0, 0) });
        brand.Controls.Add(new PictureBox { Dock = DockStyle.Left, Width = 36, Image = ui.BrandImage, SizeMode = PictureBoxSizeMode.CenterImage });
        var menu = new MenuStrip { Dock = DockStyle.Fill, BackColor = header.BackColor, ForeColor = UiResources.TextColor, AutoSize = false };
        MainMenuStrip = menu;
        var tools = ui.Menu("工具", "settings");
        var startup = ui.Menu("开机启动", "power"); startup.Checked = settings.StartAtLogin;
        startup.ToolTipText = "当前用户登录 Windows 后自动启动到托盘";
        startup.Click += (_, _) => Guard(() => {
            var enabled = !startup.Checked;
            if (MessageBox.Show(this, enabled ? "启用开机启动？当前用户登录 Windows 后自动运行 Joeable打印插件并隐藏到托盘。" : "取消 Joeable打印插件的当前用户开机启动？", UiResources.ProductName + " · 开机启动", MessageBoxButtons.YesNo, MessageBoxIcon.Question) != DialogResult.Yes) return;
            Installation.SetAutostart(enabled); Save(settings with { StartAtLogin = enabled }); startup.Checked = enabled;
        });
        tools.DropDownItems.Add(startup); tools.DropDownItems.Add("退出插件", ui.GetImage("power"), (_, _) => Exit());
        var devices = ui.Menu("打印机", "printer");
        devices.DropDownItems.Add("刷新打印机", ui.GetImage("refresh-cw"), (_, _) => Guard(RefreshPrinters));
        devices.DropDownItems.Add("打印方案与标定", ui.GetImage("settings"), (_, _) => Guard(ConfigurePrinter));
        var help = ui.Menu("帮助", "help-circle");
        help.DropDownItems.Add("使用说明", ui.GetImage("help-circle"), (_, _) => MessageBox.Show(this,
            "1. 在插件中新增打印方案，保存纸张、方向、供纸方式、颜色、单双面和标定偏移。\n2. 在网页打印设置中选择方案及份数；方案变更后重新核对保存。\n3. 网页下发报表后，在插件中双击任务查看详情。\n\n首次使用时允许浏览器的本机网络访问。\n开机启动在当前用户登录 Windows 后生效，自动进入托盘。\n暂停只停止后续提交，不能撤回已进入 Windows 的任务。\n清理列表保留待确认任务和七天去重记录。\n\n客户端编号：" + settings.ClientId + "\n数据目录：" + store.Root, UiResources.ProductName + " · 使用说明", MessageBoxButtons.OK, MessageBoxIcon.Information));
        foreach (var item in new[] { tools, devices, help }) { foreach (ToolStripItem child in item.DropDownItems) child.ForeColor = Color.Black; menu.Items.Add(item); }
        header.Controls.Add(menu); header.Controls.Add(brand);
        var toolbar = new FlowLayoutPanel { Dock = DockStyle.Fill, Padding = new Padding(12, 9, 12, 0), WrapContents = false };
        pause.Click += (_, _) => Guard(() => { queue.SetPaused(!queue.IsPaused); RenderJobs(); });
        toolbar.Controls.Add(pause);
        var clear = ActionButton("清理已结束任务", "trash-2", "clearFinished", ClearFinished);
        toolbar.Controls.Add(clear); toolbar.Controls.Add(ActionButton("打印方案", "settings", "configureProfiles", ConfigurePrinter));
        toolbar.Controls.Add(new PictureBox { Image = ui.GetImage("search"), Width = 20, Height = 32, SizeMode = PictureBoxSizeMode.Zoom, Margin = new Padding(8, 0, 4, 0) });
        toolbar.Controls.Add(new Label { Text = "任务编号", AutoSize = true, Padding = new Padding(0, 8, 0, 0), Margin = new Padding(0, 0, 8, 0) }); toolbar.Controls.Add(search);
        ui.Tips.SetToolTip(pause, "暂停从下一个提交组生效，不撤回已进入 Windows 的任务。暂停期间仍可接收任务。");
        ui.Tips.SetToolTip(clear, "仅隐藏当前打印机已提交、失败的记录，保留待确认任务、七天去重记录及 Windows 队列。");
        search.TextChanged += (_, _) => RenderJobs(); printers.SelectedIndexChanged += (_, _) => RenderJobs();
        jobs.Columns.Add(new DataGridViewTextBoxColumn { Name = "id", HeaderText = "任务编号", Width = 290 });
        jobs.Columns.Add(new DataGridViewTextBoxColumn { Name = "state", HeaderText = "任务状态", Width = 190 });
        jobs.Columns.Add(new DataGridViewTextBoxColumn { Name = "pages", HeaderText = "页数", Width = 70 });
        jobs.Columns.Add(new DataGridViewTextBoxColumn { Name = "received", HeaderText = "接收时间", AutoSizeMode = DataGridViewAutoSizeColumnMode.Fill, MinimumWidth = 165 });
        jobs.Columns.Add(new DataGridViewImageColumn { Name = "stateIcon", HeaderText = "", Width = 38, DisplayIndex = 0, ImageLayout = DataGridViewImageCellLayout.Zoom });
        jobs.CellDoubleClick += (_, e) => { if (e.RowIndex >= 0 && jobs.Rows[e.RowIndex].Tag is JobRecord job) ShowJob(job); };
        jobs.Paint += (_, e) => { if (jobs.Rows.Count == 0) TextRenderer.DrawText(e.Graphics, "暂无打印任务\n在网页选择打印方案后下发报表，双击任务查看详情", Font,
            new Rectangle(0, jobs.ColumnHeadersHeight, jobs.ClientSize.Width, Math.Max(0, jobs.ClientSize.Height - jobs.ColumnHeadersHeight)), Color.Gray, TextFormatFlags.HorizontalCenter | TextFormatFlags.VerticalCenter); };
        layout.Controls.Add(header, 0, 0); layout.Controls.Add(printers, 0, 1); layout.Controls.Add(toolbar, 0, 2);
        layout.Controls.Add(jobs, 0, 3); layout.Controls.Add(statistics, 0, 4); layout.Controls.Add(status, 0, 5); Controls.Add(layout);
        tray = new NotifyIcon { Icon = ui.Brand, Text = UiResources.ProductName, Visible = true };
        var trayMenu = new ContextMenuStrip(); trayMenu.Items.Add("打开" + UiResources.ProductName, ui.GetImage("monitor"), (_, _) => ShowMain());
        trayMenu.Items.Add("退出插件", ui.GetImage("power"), (_, _) => Exit()); tray.ContextMenuStrip = trayMenu; tray.DoubleClick += (_, _) => ShowMain();
        refresh.Tick += (_, _) => Guard(RenderJobs); refresh.Start();
        Shown += async (_, _) => { if (hidden) Hide(); await StartServer(); };
        FormClosing += (_, e) => { if (!exiting) { e.Cancel = true; Hide(); } };
        FormClosed += (_, _) => { refresh.Dispose(); tray.Dispose(); queue.Dispose(); logs.Dispose(); };
        RefreshPrinters();
    }
    private AgentSettings Snapshot() => Volatile.Read(ref settings);
    private void Save(AgentSettings value) { store.WriteSettings(value); Volatile.Write(ref settings, value); RenderJobs(); }
    private Button ActionButton(string text, string icon, string name, Action action)
    {
        var button = ui.Button(text, icon, name);
        button.Click += (_, _) => Guard(action); return button;
    }
    private void Guard(Action action, IWin32Window? owner = null)
    {
        try { action(); }
        catch (Exception ex) { logger.LogError(ex, "打印插件操作失败"); MessageBox.Show(owner ?? this, ex.Message, UiResources.ProductName + " · 操作未完成", MessageBoxButtons.OK, MessageBoxIcon.Error); }
    }
    private void ShowMain() { Show(); WindowState = FormWindowState.Normal; Activate(); }
    private async Task StartServer()
    {
        if (settings.Sites.Count == 0) { connectionStatus = "缺少业务连接配置，请联系管理员"; RenderJobs(); return; }
        try
        {
            var next = new AgentServer(Snapshot, queue, logs);
            try { await next.StartAsync(); server = next; connectionStatus = "连接就绪：ws://127.0.0.1:19989/print"; }
            catch { await next.DisposeAsync(); throw; }
        }
        catch (Exception ex) { logger.LogError(ex, "本机打印通道启动失败"); connectionStatus = "连接未就绪：" + ex.Message; }
        RenderJobs();
    }
    private void RefreshPrinters()
    {
        var selected = CurrentPrinter;
        var names = System.Drawing.Printing.PrinterSettings.InstalledPrinters.Cast<string>()
            .Concat(settings.Profiles.Select(p => p.PrinterName)).Concat(queue.List().SelectMany(j => j.Units.Select(u => u.PrinterName)))
            .Distinct(StringComparer.Ordinal).Order(StringComparer.CurrentCulture).ToList();
        printers.TabPages.Clear();
        printers.ImageList = ui.Images;
        printers.ItemSize = new Size(0, 30);
        foreach (var name in names) printers.TabPages.Add(new TabPage(name) { Tag = name, ToolTipText = name, ImageKey = "printer" });
        if (names.Count == 0) printers.TabPages.Add(new TabPage("暂无打印机"));
        else printers.SelectedIndex = Math.Max(0, names.IndexOf(selected ?? ""));
        printers.ShowToolTips = true; RenderJobs();
    }
    private void RenderJobs()
    {
        if (IsDisposed) return;
        pause.Text = queue.IsPaused ? "继续全部" : "暂停全部";
        pause.ImageKey = queue.IsPaused ? "play" : "pause";
        status.Text = (queue.IsPaused ? "已暂停后续提交 · " : "") + connectionStatus;
        status.ForeColor = settings.Sites.Count == 0 ? Color.Firebrick : Color.DimGray;
        var printer = CurrentPrinter;
        var records = printer is null ? [] : TaskHistory.Visible(queue.List(), printer,
            settings.HistoryClearedAt.TryGetValue(printer, out var cleared) ? cleared : null);
        var selected = jobs.SelectedRows.Count > 0 ? jobs.SelectedRows[0].Cells[0].Value as string : null;
        var firstRow = jobs.FirstDisplayedScrollingRowIndex;
        jobs.Rows.Clear();
        foreach (var job in records.Where(j => j.RequestId.Contains(search.Text.Trim(), StringComparison.OrdinalIgnoreCase)))
        {
            var count = job.Units.Where(u => u.PrinterName == printer).Sum(u => u.LastPage - u.FirstPage + 1);
            var stateIcon = job.State switch { "SUBMITTED" => "check-circle-success", "FAILED" or "UNKNOWN" => "alert-triangle-error", "SUBMITTING" => "printer-active", _ => "clock-waiting" };
            var row = jobs.Rows[jobs.Rows.Add(job.RequestId, TaskHistory.State(job), count, job.ReceivedAt?.LocalDateTime.ToString("yyyy-MM-dd HH:mm:ss") ?? "—", ui.GetImage(stateIcon))];
            row.Tag = job; row.Cells[1].ToolTipText = job.Message;
            if (job.State is "FAILED" or "UNKNOWN") row.DefaultCellStyle.ForeColor = Color.Firebrick;
            if (job.RequestId == selected) row.Selected = true;
        }
        if (firstRow >= 0 && firstRow < jobs.RowCount) jobs.FirstDisplayedScrollingRowIndex = firstRow;
        statistics.Text = $"任务总数：{records.Count}    待处理：{records.Count(j => j.State is "RECEIVED" or "QUEUED")}    提交中：{records.Count(j => j.State == "SUBMITTING")}    已提交：{records.Count(j => j.State == "SUBMITTED")}    异常：{records.Count(j => j.State is "FAILED" or "UNKNOWN")}";
    }
    private void ClearFinished()
    {
        if (CurrentPrinter is not { } printer) return;
        var cleared = new Dictionary<string, DateTimeOffset>(settings.HistoryClearedAt, StringComparer.Ordinal) { [printer] = DateTimeOffset.UtcNow };
        Save(settings with { HistoryClearedAt = cleared });
    }
    private void ShowJob(JobRecord job) => MessageBox.Show(this,
        $"任务：{job.RequestId}\n{job.Message}\n\n" + string.Join("\n", job.Units.Select(u => $"第 {u.FirstPage + 1}–{u.LastPage + 1} 页 · {u.PrinterName} · {TaskHistory.UnitState(u.State)}")), UiResources.ProductName + " · 任务详情", MessageBoxButtons.OK, MessageBoxIcon.Information);
    private void ConfigurePrinter()
    {
        if (CurrentPrinter is not { } printer) throw new InvalidOperationException("请先安装打印驱动并刷新打印机");
        using var dialog = new ProfilesForm(printer);
        void Reload(string? selectedId = null) => dialog.Reload(settings.Profiles.Where(p => p.PrinterName == printer), selectedId);
        void Edit(bool existing)
        {
            if (queue.HasPending) throw new InvalidOperationException("请等待任务结束后再修改打印方案");
            if (existing && dialog.Selected is null) return;
            var previous = existing ? dialog.Selected : null;
            using var editor = new ProfileForm(WindowsPrinting.Describe(printer), previous, p => WindowsPrinting.Validate(p, 1));
            if (editor.ShowDialog(dialog) != DialogResult.OK) return;
            if (queue.HasPending) throw new InvalidOperationException("队列已有任务，请等待结束后重新核对保存");
            Save(settings with { Profiles = previous is null ? settings.Profiles.Append(editor.Value!).ToList()
                : settings.Profiles.Select(p => p.ProfileId == previous.ProfileId ? editor.Value! : p).ToList() }); Reload(editor.Value!.ProfileId);
        }
        dialog.Add.Click += (_, _) => Guard(() => Edit(false), dialog);
        dialog.Edit.Click += (_, _) => Guard(() => Edit(true), dialog);
        var calibration = dialog.Calibration;
        calibration.Click += async (_, _) =>
        {
            if (dialog.Selected is not { } profile) return;
            if (MessageBox.Show(dialog, $"向 {profile.PrinterName} 打印一张 {profile.Width:0.###}×{profile.Height:0.###} mm 标定页？", UiResources.ProductName + " · 打印标定页", MessageBoxButtons.YesNo, MessageBoxIcon.Question) != DialogResult.Yes) return;
            calibration.Enabled = false;
            try { await queue.Calibration(profile); }
            catch (Exception ex) { logger.LogError(ex, "标定页提交失败"); MessageBox.Show(dialog, ex.Message, UiResources.ProductName + " · 标定页提交失败", MessageBoxButtons.OK, MessageBoxIcon.Error); }
            finally { calibration.Enabled = true; }
        };
        Reload(); dialog.ShowDialog(this);
    }
    private async void Exit()
    {
        if (exitInProgress) return;
        if (!queue.TryBeginExit()) { MessageBox.Show(this, queue.IsPaused ? "还有未完成任务，请先继续全部并等待任务结束后退出。" : "还有未完成任务，请等待结束后退出。", UiResources.ProductName + " · 暂不能退出", MessageBoxButtons.OK, MessageBoxIcon.Information); return; }
        exitInProgress = true;
        try { if (server is not null) { await server.DisposeAsync(); server = null; } exiting = true; Close(); }
        catch (Exception ex) { logger.LogError(ex, "退出打印插件失败"); MessageBox.Show(this, ex.Message, UiResources.ProductName + " · 退出未完成", MessageBoxButtons.OK, MessageBoxIcon.Error); exitInProgress = false; }
    }
}
