package org.telegram.messenger;

import android.app.IntentService;
import android.content.Intent;
import android.os.Bundle;

import androidx.annotation.Nullable;

/**
 * Receives Termux RUN_COMMAND execution results (stdout, stderr, exitCode, errmsg)
 * via PendingIntent and delivers them back to ChatAir so they can be shown in the UI
 * and fed back to the LLM in a multi-turn agent loop.
 */
public class TermuxResultService extends IntentService {

    public static final String EXTRA_DIALOG_ID = "chatair_dialog_id";
    public static final String EXTRA_TOOL_NAME = "chatair_tool_name";
    public static final String EXTRA_TOOL_LABEL = "chatair_tool_label";
    public static final String EXTRA_RESULT_BUNDLE = "result";

    public interface ResultListener {
        void onTermuxResult(long dialogId, String toolName, String toolLabel,
                            int exitCode, String stdout, String stderr, String errMsg);
    }

    private static volatile ResultListener activeListener;

    public static void setResultListener(ResultListener listener) {
        activeListener = listener;
    }

    public TermuxResultService() {
        super("TermuxResultService");
    }

    @Override
    protected void onHandleIntent(@Nullable Intent intent) {
        if (intent == null) return;

        long dialogId = intent.getLongExtra(EXTRA_DIALOG_ID, 0);
        String toolName = intent.getStringExtra(EXTRA_TOOL_NAME);
        String toolLabel = intent.getStringExtra(EXTRA_TOOL_LABEL);
        Bundle resultBundle = intent.getBundleExtra(EXTRA_RESULT_BUNDLE);

        int exitCode = -1;
        String stdout = "";
        String stderr = "";
        String errMsg = null;

        if (resultBundle != null) {
            exitCode = resultBundle.getInt("exitCode", -1);
            stdout = resultBundle.getString("stdout", "");
            stderr = resultBundle.getString("stderr", "");
            errMsg = resultBundle.getString("errmsg", null);
        }

        final int fExitCode = exitCode;
        final String fStdout = stdout != null ? stdout : "";
        final String fStderr = stderr != null ? stderr : "";
        final String fErrMsg = errMsg;

        FileLog.d("TermuxResultService: dialog=" + dialogId + " tool=" + toolName + " exit=" + fExitCode);

        AndroidUtilities.runOnUIThread(() -> {
            ResultListener listener = activeListener;
            if (listener != null) {
                listener.onTermuxResult(dialogId, toolName, toolLabel, fExitCode, fStdout, fStderr, fErrMsg);
            }
        });
    }
}
