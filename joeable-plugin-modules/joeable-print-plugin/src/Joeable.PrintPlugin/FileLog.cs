using Microsoft.Extensions.Logging;

namespace Joeable.PrintPlugin;

public sealed class FileLog(string file) : ILoggerProvider
{
    private readonly string path = file;
    private readonly object gate = new();
    private bool writeFailed;
    public ILogger CreateLogger(string categoryName) => new Logger(this, categoryName);
    public void Dispose() { }
    private static string Safe(string text)
    {
        text = System.Text.RegularExpressions.Regex.Replace(text, @"(?i)\b(Bearer|Basic)\s+[A-Za-z0-9._~+/-]+=*", "$1 [已隐藏]");
        text = System.Text.RegularExpressions.Regex.Replace(text, @"(?i)([a-z][a-z0-9+.-]*://)[^\s/@]+@", "$1[已隐藏]@");
        return System.Text.RegularExpressions.Regex.Replace(text,
            @"(?i)([\w-]*(?:password|passwd|secret|token|credential|authorization|signature|api[-_]?key|access[-_]?key)[\w-]*[""']?\s*[:=]\s*)(""(?:\\.|[^""])*""|'[^']*'|[^\s,;，；&}""']+)", "$1[已隐藏]")
            .Replace("\r", "\\r").Replace("\n", "\\n");
    }
    private static string ExceptionText(Exception error)
    {
        var message = Safe(error.Message);
        var result = $"{error.GetType().FullName}: {message}{Environment.NewLine}{error.StackTrace}";
        var causes = error is AggregateException aggregate ? aggregate.InnerExceptions
            : error.InnerException is { } inner ? new[] { inner }.AsEnumerable() : Enumerable.Empty<Exception>();
        return result + string.Concat(causes.Select(cause => Environment.NewLine + "Caused by: " + ExceptionText(cause)));
    }
    public static string FailureReason(Exception error)
    {
        var first = string.IsNullOrWhiteSpace(error.Message) ? error.GetType().Name : error.Message;
        var root = error.GetBaseException();
        var last = string.IsNullOrWhiteSpace(root.Message) ? root.GetType().Name : root.Message;
        return Safe(first.Contains(last, StringComparison.Ordinal) ? first : first + "；原因：" + last);
    }
    public static bool TryWriteStartupFailure(AgentStore? store, Exception exception)
    {
        if (store is null) return false;
        try
        {
            var file = Path.Combine(store.Root, "agent.log");
            if (File.Exists(file) && File.GetAttributes(file).HasFlag(FileAttributes.ReparsePoint)) return false;
            using var provider = new FileLog(file);
            var logger = provider.CreateLogger("Startup");
            for (Exception? current = exception; current is not null; current = current.InnerException)
                logger.LogError("打印插件启动失败 stage=初始化主窗口 exceptionType={ExceptionType} stackTrace={StackTrace}", current.GetType().FullName, current.StackTrace);
            return !provider.writeFailed;
        }
        catch (Exception) { return false; }
    }
    private sealed class Logger(FileLog owner, string category) : ILogger
    {
        public IDisposable? BeginScope<TState>(TState state) where TState : notnull => null;
        public bool IsEnabled(LogLevel level) => level >= LogLevel.Debug && level < LogLevel.None;
        public void Log<TState>(LogLevel level, EventId eventId, TState state, Exception? exception, Func<TState, Exception?, string> formatter)
        {
            if (!IsEnabled(level)) return;
            try
            {
                lock (owner.gate)
                    File.AppendAllText(owner.path, $"{DateTimeOffset.Now:O} {level} {category} {Safe(formatter(state, exception))}{Environment.NewLine}{(exception is null ? "" : ExceptionText(exception))}{Environment.NewLine}");
            }
            catch (Exception failure) when (failure is IOException or UnauthorizedAccessException or System.Security.SecurityException)
            {
                owner.writeFailed = true;
                System.Diagnostics.Trace.TraceError("打印日志写入失败 exceptionType={0}", failure.GetType().FullName);
            }
        }
    }
}
