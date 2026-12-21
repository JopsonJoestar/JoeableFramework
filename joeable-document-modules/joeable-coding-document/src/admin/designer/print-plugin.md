# Windows 打印插件部署

工程为仓库根目录的 `joeable-plugin-modules/joeable-print-plugin`。插件使用 .NET 10 WinForms 与 PDFium，在 Windows x64 的交互用户会话中运行。无需插件也可从网页普通打印，有导出权限时还可下载 PDF。

## 构建与分发

从仓库根目录在 PowerShell 7 执行。插件测试包含 Chrome 和 Edge 的隔离回环验证，需安装浏览器且已安装前端工作区依赖。

```powershell
$plugin = 'joeable-plugin-modules/joeable-print-plugin'
dotnet test "$plugin/Joeable.PrintPlugin.slnx" -c Release
dotnet publish "$plugin/src/Joeable.PrintPlugin/Joeable.PrintPlugin.csproj" -c Release -r win-x64 --self-contained true -o target/print-win-x64
```

将整个发布目录复制到用户有读取权限的固定位置，保留 `native`、PDFium 清单和第三方许可。启动 `Joeable.PrintPlugin.exe` 后在托盘打开主窗口。开机启动由用户选择，当前用户的启动项为 `JoeablePrintPlugin`。配置、日志与任务保存在 `%LOCALAPPDATA%\Joeable\PrintPlugin`，其中可能包含单据 PDF，限制目录访问并按组织规定清理。

## 站点、签名和打印机

1. 为业务站点配置 HTTPS。服务端准备独立的 PKCS#8 PEM 格式 RSA 私钥，至少 2048 位。对应公钥供托盘插件使用。私钥只存放在服务器受控目录，容器只读挂载。
2. 在 Website 配置下列属性。多个允许来源用英文逗号分隔，逐项写协议、主机和非默认端口，省略路径与末尾斜杠。示例路径位于容器内。

```yaml
joeable:
  designer:
    print:
      private-key-path: /run/joeable/report-signing.pem
      allowed-origins: https://wms.example.test
```

3. 在插件登记相同的可信 HTTPS 来源和公钥，核对指纹。浏览器首次连接 `ws://127.0.0.1:19989/print` 时按站点允许本机网络访问。无需开放外网端口。未配置签名或来源不匹配时网页隐藏静默打印选项。
4. 进入打印方案与标定，选择打印机、纸张、方向、纸盒、颜色和单双面。用测试纸核对物理尺寸和偏移。回到网页预览的打印选项，逐工作表绑定方案，每张可设 1 至 99 份。更换设备、修改纸型或方案后重新核对。
5. 提交后核对托盘队列。打印包携带任务、客户端、来源、原始运行标识、纸张、方案摘要和 PDF 摘要等签名信息，有效期两分钟，PDF 最大 64 MiB。站点或公钥变更时同步更新服务端与插件。

## 排障和验收

| 现象 | 处理 |
| --- | --- |
| 看不到打印选项 | 检查当前身份、业务入口、HTTPS、允许来源、私钥挂载和读取权限。 |
| 无法连接 | 检查本机托盘、站点登记、本机网络访问许可和回环端口占用。 |
| 验签或方案不匹配 | 核对时间、公钥、客户端编号、方案及纸型，重新生成打印包。 |
| 提交后连接中断 | 重连后按原任务号查询，先看队列与 Windows 状态。插件保留七天去重记录。暂停只能阻止后续提交。 |
| 提交状态未知 | 先核对打印机和实物，确认缺页后再人工补打，保留原任务关联。 |

隔离验证可使用 Admin 的 `ReportPrintPackageTest` 临时生成签名包，在有效期内运行插件的 `--verify-package <目录>`。使用 `--verify-pdf <PDF路径> <输出目录>` 检查页数、页面尺寸和渲染图。两种模式均不提交打印队列。测试键仅用于隔离验证。现场应另验真实驱动、纸盒、方向、偏移、单双面、停纸恢复和实际出纸份数。
