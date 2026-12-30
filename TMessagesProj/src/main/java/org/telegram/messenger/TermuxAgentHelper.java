package org.telegram.messenger;

import android.content.Context;
import android.content.Intent;
import android.content.pm.PackageManager;

import androidx.core.content.ContextCompat;

import java.util.ArrayList;
import java.util.List;
import java.util.regex.Matcher;
import java.util.regex.Pattern;

/**
 * Helper for invoking Termux's RUN_COMMAND intent API so ChatAir LLMs
 * can execute shell commands in a local Linux environment when Termux is installed.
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

    public static final String DEFAULT_SHELL = "/data/data/com.termux/files/usr/bin/bash";
    public static final String DEFAULT_WORKDIR = "/data/data/com.termux/files/home";

    private static final Pattern TOOL_BLOCK_PATTERN =
            Pattern.compile("<termux_run>\\s*([\\s\\S]*?)\\s*</termux_run>", Pattern.CASE_INSENSITIVE);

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

    public static Intent buildRunCommandIntent(String shellCommand, String workdir, boolean background) {
        Intent intent = new Intent();
        intent.setClassName(TERMUX_PACKAGE, TERMUX_SERVICE_CLASS);
        intent.setAction(ACTION_RUN_COMMAND);
        intent.putExtra(EXTRA_COMMAND_PATH, DEFAULT_SHELL);
        intent.putExtra(EXTRA_ARGUMENTS, new String[]{"-c", shellCommand});
        intent.putExtra(EXTRA_WORKDIR, (workdir != null && !workdir.isEmpty()) ? workdir : DEFAULT_WORKDIR);
        intent.putExtra(EXTRA_BACKGROUND, background);
        intent.putExtra(EXTRA_SESSION_ACTION, background ? "0" : "2");
        return intent;
    }

    public static boolean runCommand(Context context, String shellCommand, String workdir, boolean background) {
        if (!isTermuxInstalled(context) || shellCommand == null || shellCommand.trim().isEmpty()) {
            return false;
        }
        try {
            Intent intent = buildRunCommandIntent(shellCommand.trim(), workdir, background);
            context.startService(intent);
            return true;
        } catch (Exception e) {
            FileLog.e(e);
            return false;
        }
    }

    public static List<String> extractCommands(String text) {
        List<String> commands = new ArrayList<>();
        if (text == null || text.isEmpty()) return commands;
        Matcher matcher = TOOL_BLOCK_PATTERN.matcher(text);
        while (matcher.find()) {
            String cmd = matcher.group(1);
            if (cmd != null && !cmd.trim().isEmpty()) {
                commands.add(cmd.trim());
            }
        }
        return commands;
    }

    public static String getAgentSystemPrompt() {
        return "You have access to a local Android Termux Linux environment. "
                + "To propose a command for the user to run in Termux, wrap it in "
                + "<termux_run>command here</termux_run> tags. "
                + "Keep commands concise, safe, and explain what each command does.";
    }
}
