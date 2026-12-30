package org.telegram.messenger;

import android.app.PendingIntent;
import android.content.Context;
import android.content.Intent;
import android.content.pm.PackageManager;
import android.os.Build;
import android.text.TextUtils;

import androidx.core.content.ContextCompat;

import java.util.ArrayList;
import java.util.List;
import java.util.regex.Matcher;
import java.util.regex.Pattern;

/**
 * Full Termux agent tool-calling helper using Termux's RUN_COMMAND intent API
 * with PendingIntent result capture via {@link TermuxResultService}.
 *
 * Supported tool tags:
 *   <termux_run>shell command</termux_run>
 *   <termux_read path="/path/to/file"/>
 *   <termux_write path="/path/to/file">content</termux_write>
 *   <termux_edit path="/path/to/file"><old>...</old><new>...</new></termux_edit>
 *   <termux_list path="/path/to/dir"/>
 */
public class TermuxAgentHelper {

    public static final String TERMUX_PACKAGE = "com.termux";
    public static final String TERMUX_PERMISSION = "com.termux.permission.RUN_COMMAND";
    public static final String ACTION_RUN_COMMAND = "com.termux.RUN_COMMAND";
    public static final String TERMUX_SERVICE_CLASS = "com.termux.app.RunCommandService";

    public static final String EXTRA_COMMAND_PATH = "com.termux.RUN_COMMAND_PATH";
    public static final String EXTRA_ARGUMENTS = "com.termux.RUN_COMMAND_ARGUMENTS";
    public static final String EXTRA_WORKDIR = "com.termux.RUN_COMMAND_WORKDIR";
    public static final String EXTRA_BACKGROUND = "com.termux.RUN_COMMAND_BACKGROUND";
    public static final String EXTRA_SESSION_ACTION = "com.termux.RUN_COMMAND_SESSION_ACTION";
    public static final String EXTRA_PENDING_INTENT = "com.termux.RUN_COMMAND_PENDING_INTENT";

    public static final String DEFAULT_SHELL = "/data/data/com.termux/files/usr/bin/bash";
    public static final String DEFAULT_WORKDIR = "/data/data/com.termux/files/home";

    public static final int MODE_INHERIT = 0;
    public static final int MODE_ENABLED = 1;
    public static final int MODE_DISABLED = 2;

    public static final int APPROVE_INHERIT = 0;
    public static final int APPROVE_AUTO = 1;
    public static final int APPROVE_ASK = 2;

    private static final int MAX_RESULT_CHARS = 6000;
    private static final java.util.concurrent.ConcurrentHashMap<Long, Integer> AUTO_STEP_COUNTS = new java.util.concurrent.ConcurrentHashMap<>();

    private static android.content.SharedPreferences getChatPrefs(int account) {
        return ApplicationLoader.applicationContext.getSharedPreferences(
                "chatair_chat_agent_" + account, Context.MODE_PRIVATE);
    }

    public static int getChatAgentMode(int account, long dialogId) {
        return getChatPrefs(account).getInt("agent_mode_" + dialogId, MODE_INHERIT);
    }

    public static void setChatAgentMode(int account, long dialogId, int mode) {
        getChatPrefs(account).edit().putInt("agent_mode_" + dialogId, mode).apply();
    }

    public static int getChatAutoApproveMode(int account, long dialogId) {
        return getChatPrefs(account).getInt("auto_approve_" + dialogId, APPROVE_INHERIT);
    }

    public static void setChatAutoApproveMode(int account, long dialogId, int mode) {
        getChatPrefs(account).edit().putInt("auto_approve_" + dialogId, mode).apply();
    }

    public static String getChatWorkdir(int account, long dialogId) {
        String dir = getChatPrefs(account).getString("workdir_" + dialogId, DEFAULT_WORKDIR);
        return TextUtils.isEmpty(dir) ? DEFAULT_WORKDIR : dir;
    }

    public static void setChatWorkdir(int account, long dialogId, String workdir) {
        getChatPrefs(account).edit().putString("workdir_" + dialogId,
                TextUtils.isEmpty(workdir) ? DEFAULT_WORKDIR : workdir.trim()).apply();
    }

    public static void resetChatSettings(int account, long dialogId) {
        getChatPrefs(account).edit()
                .remove("agent_mode_" + dialogId)
                .remove("auto_approve_" + dialogId)
                .remove("workdir_" + dialogId)
                .apply();
    }

    public static boolean isAgentEnabledForChat(int account, long dialogId) {
        int mode = getChatAgentMode(account, dialogId);
        if (mode == MODE_ENABLED) return true;
        if (mode == MODE_DISABLED) return false;
        return UserConfig.getInstance(account).termuxAgentEnabled;
    }

    public static boolean isAutoApproveForChat(int account, long dialogId) {
        int mode = getChatAutoApproveMode(account, dialogId);
        if (mode == APPROVE_AUTO) return true;
        if (mode == APPROVE_ASK) return false;
        return UserConfig.getInstance(account).termuxAgentAutoLoop;
    }

    public static void resetAutoSteps(long dialogId) {
        AUTO_STEP_COUNTS.remove(dialogId);
    }

    public static int getAutoSteps(long dialogId) {
        return AUTO_STEP_COUNTS.getOrDefault(dialogId, 0);
    }

    public static boolean consumeAutoStep(long dialogId, int maxSteps) {
        int current = AUTO_STEP_COUNTS.getOrDefault(dialogId, 0);
        if (current >= maxSteps) {
            return false;
        }
        AUTO_STEP_COUNTS.put(dialogId, current + 1);
        return true;
    }

    private static final Pattern RUN_PATTERN =
            Pattern.compile("<termux_run>\\s*([\\s\\S]*?)\\s*</termux_run>", Pattern.CASE_INSENSITIVE);
    private static final Pattern READ_PATTERN =
            Pattern.compile("<termux_read\\s+path=\"([^\"]+)\"\\s*/?>", Pattern.CASE_INSENSITIVE);
    private static final Pattern LIST_PATTERN =
            Pattern.compile("<termux_list\\s+path=\"([^\"]+)\"\\s*/?>", Pattern.CASE_INSENSITIVE);
    private static final Pattern WRITE_PATTERN =
            Pattern.compile("<termux_write\\s+path=\"([^\"]+)\"\\s*>([\\s\\S]*?)</termux_write>", Pattern.CASE_INSENSITIVE);
    private static final Pattern EDIT_PATTERN =
            Pattern.compile("<termux_edit\\s+path=\"([^\"]+)\"\\s*>\\s*<old>([\\s\\S]*?)</old>\\s*<new>([\\s\\S]*?)</new>\\s*</termux_edit>", Pattern.CASE_INSENSITIVE);

    public static class ToolCall {
        public final String name;
        public final String label;
        public final String shellCommand;

        public ToolCall(String name, String label, String shellCommand) {
            this.name = name;
            this.label = label;
            this.shellCommand = shellCommand;
        }
    }

    public static boolean isTermuxInstalled(Context context) {
        if (context == null) return false;
        try {
            context.getPackageManager().getPackageInfo(TERMUX_PACKAGE, 0);
            return true;
        } catch (PackageManager.NameNotFoundException e) {
            return false;
        }
    }

    public static boolean hasRunCommandPermission(Context context) {
        if (context == null) return false;
        return ContextCompat.checkSelfPermission(context, TERMUX_PERMISSION)
                == PackageManager.PERMISSION_GRANTED;
    }

    private static String shellQuote(String s) {
        if (s == null) return "''";
        return "'" + s.replace("'", "'\"'\"'") + "'";
    }

    public static List<ToolCall> parseToolCalls(String text) {
        List<ToolCall> calls = new ArrayList<>();
        if (TextUtils.isEmpty(text)) return calls;

        Matcher mRun = RUN_PATTERN.matcher(text);
        while (mRun.find()) {
            String cmd = mRun.group(1);
            if (cmd != null && !cmd.trim().isEmpty()) {
                String c = cmd.trim();
                String shortLabel = c.length() > 42 ? c.substring(0, 42) + "..." : c;
                calls.add(new ToolCall("run_command", "Run: " + shortLabel, c));
            }
        }

        Matcher mRead = READ_PATTERN.matcher(text);
        while (mRead.find()) {
            String path = mRead.group(1);
            calls.add(new ToolCall("read_file", "Read: " + path, "cat -n -- " + shellQuote(path)));
        }

        Matcher mList = LIST_PATTERN.matcher(text);
        while (mList.find()) {
            String path = mList.group(1);
            calls.add(new ToolCall("list_dir", "List: " + path, "ls -la -- " + shellQuote(path)));
        }

        Matcher mWrite = WRITE_PATTERN.matcher(text);
        while (mWrite.find()) {
            String path = mWrite.group(1);
            String content = mWrite.group(2);
            String marker = "__CHATAIR_EOF_" + Math.abs(content.hashCode()) + "__";
            String cmd = "mkdir -p \"$(dirname " + shellQuote(path) + ")\" && cat <<'" + marker + "' > " + shellQuote(path) + "\n" + content + "\n" + marker;
            calls.add(new ToolCall("write_file", "Write: " + path, cmd));
        }

        Matcher mEdit = EDIT_PATTERN.matcher(text);
        while (mEdit.find()) {
            String path = mEdit.group(1);
            String oldText = mEdit.group(2);
            String newText = mEdit.group(3);
            String py = "import sys; p=" + toPyStr(path) + "; o=" + toPyStr(oldText) + "; n=" + toPyStr(newText)
                    + "; s=open(p,'r',encoding='utf-8').read(); "
                    + "assert o in s, 'old text not found'; "
                    + "open(p,'w',encoding='utf-8').write(s.replace(o,n,1)); print('OK: edited '+p)";
            calls.add(new ToolCall("edit_file", "Edit: " + path, "python3 -c " + shellQuote(py)));
        }

        return calls;
    }

    private static String toPyStr(String s) {
        if (s == null) return "''";
        return "'" + s.replace("\\", "\\\\").replace("'", "\\'").replace("\r", "\\r").replace("\n", "\\n") + "'";
    }

    public static List<String> extractCommands(String text) {
        List<String> commands = new ArrayList<>();
        for (ToolCall call : parseToolCalls(text)) {
            commands.add(call.shellCommand);
        }
        return commands;
    }

    public static Intent buildRunCommandIntent(Context context, ToolCall call, long dialogId, String workdir, boolean background) {
        Intent intent = new Intent();
        intent.setClassName(TERMUX_PACKAGE, TERMUX_SERVICE_CLASS);
        intent.setAction(ACTION_RUN_COMMAND);
        intent.putExtra(EXTRA_COMMAND_PATH, DEFAULT_SHELL);
        intent.putExtra(EXTRA_ARGUMENTS, new String[]{"-c", call.shellCommand});
        intent.putExtra(EXTRA_WORKDIR, (workdir != null && !workdir.isEmpty()) ? workdir : DEFAULT_WORKDIR);
        intent.putExtra(EXTRA_BACKGROUND, background);
        intent.putExtra(EXTRA_SESSION_ACTION, background ? "0" : "2");

        if (context != null) {
            Intent resultIntent = new Intent(context, TermuxResultService.class);
            resultIntent.putExtra(TermuxResultService.EXTRA_DIALOG_ID, dialogId);
            resultIntent.putExtra(TermuxResultService.EXTRA_TOOL_NAME, call.name);
            resultIntent.putExtra(TermuxResultService.EXTRA_TOOL_LABEL, call.label);
            int flags = PendingIntent.FLAG_UPDATE_CURRENT;
            if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.S) {
                flags |= PendingIntent.FLAG_MUTABLE;
            }
            int reqCode = (int) ((System.currentTimeMillis() ^ call.shellCommand.hashCode()) & 0x7fffffff);
            PendingIntent pendingIntent = PendingIntent.getService(context, reqCode, resultIntent, flags);
            intent.putExtra(EXTRA_PENDING_INTENT, pendingIntent);
        }
        return intent;
    }

    public static boolean dispatchToolCall(Context context, ToolCall call, long dialogId, String workdir, boolean background) {
        if (!isTermuxInstalled(context) || call == null || TextUtils.isEmpty(call.shellCommand)) {
            return false;
        }
        try {
            Intent intent = buildRunCommandIntent(context, call, dialogId, workdir, background);
            context.startService(intent);
            return true;
        } catch (Exception e) {
            FileLog.e(e);
            return false;
        }
    }

    public static boolean runCommand(Context context, String shellCommand, String workdir, boolean background) {
        return dispatchToolCall(context, new ToolCall("run_command", shellCommand, shellCommand), 0, workdir, background);
    }

    public static String formatResultForLlm(String toolName, String toolLabel, int exitCode, String stdout, String stderr, String errMsg) {
        StringBuilder sb = new StringBuilder();
        sb.append("[Termux Tool Result]\n");
        sb.append("Tool: ").append(toolName != null ? toolName : "run_command");
        if (!TextUtils.isEmpty(toolLabel)) {
            sb.append(" (").append(toolLabel).append(")");
        }
        sb.append("\nExit code: ").append(exitCode).append("\n");
        if (!TextUtils.isEmpty(errMsg)) {
            sb.append("Error: ").append(errMsg).append("\n");
        }
        if (!TextUtils.isEmpty(stdout)) {
            String out = stdout.length() > MAX_RESULT_CHARS ? stdout.substring(0, MAX_RESULT_CHARS) + "\n...[truncated]" : stdout;
            sb.append("STDOUT:\n```\n").append(out).append("\n```\n");
        }
        if (!TextUtils.isEmpty(stderr)) {
            String err = stderr.length() > MAX_RESULT_CHARS ? stderr.substring(0, MAX_RESULT_CHARS) + "\n...[truncated]" : stderr;
            sb.append("STDERR:\n```\n").append(err).append("\n```\n");
        }
        return sb.toString().trim();
    }

    public static String formatToolCallsForDisplay(String text) {
        if (TextUtils.isEmpty(text)) return text;
        if (!text.contains("<termux_") && !text.contains("<TERMUX_")) return text;
        String out = text;
        out = RUN_PATTERN.matcher(out).replaceAll("\n**Terminal Command**\n```bash\n$1\n```\n");
        out = READ_PATTERN.matcher(out).replaceAll("\n**Read File:** `$1`\n");
        out = LIST_PATTERN.matcher(out).replaceAll("\n**List Directory:** `$1`\n");
        out = WRITE_PATTERN.matcher(out).replaceAll("\n**Write File:** `$1`\n```\n$2\n```\n");
        out = EDIT_PATTERN.matcher(out).replaceAll("\n**Edit File:** `$1`\n```diff\n- $2\n+ $3\n```\n");
        return out;
    }

    public static String getAgentSystemPrompt() {
        return "You have access to a local Android Termux Linux environment with full tool execution and result feedback.\n"
                + "Available tools (wrap each call in its exact XML tag):\n"
                + "1. Execute shell command:\n"
                + "   <termux_run>command here</termux_run>\n"
                + "2. Read a file:\n"
                + "   <termux_read path=\"/path/to/file\"/>\n"
                + "3. List a directory:\n"
                + "   <termux_list path=\"/path/to/dir\"/>\n"
                + "4. Write/create a file:\n"
                + "   <termux_write path=\"/path/to/file\">full file contents</termux_write>\n"
                + "5. Edit a file (replace first exact match):\n"
                + "   <termux_edit path=\"/path/to/file\"><old>exact old text</old><new>new text</new></termux_edit>\n"
                + "When tool output is returned to you in a [Termux Tool Result] message, inspect it and continue until the task is complete.";
    }
}
