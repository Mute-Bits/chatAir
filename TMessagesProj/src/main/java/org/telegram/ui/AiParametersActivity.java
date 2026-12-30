package org.telegram.ui;

import android.content.Context;
import android.content.DialogInterface;
import android.view.View;
import android.view.ViewGroup;
import android.widget.FrameLayout;
import android.widget.TextView;
import android.widget.Toast;

import org.telegram.messenger.AndroidUtilities;
import org.telegram.messenger.LocaleController;
import org.telegram.messenger.MessagesController;
import org.telegram.messenger.NotificationCenter;
import org.telegram.messenger.R;
import org.telegram.messenger.UserConfig;
import org.telegram.tgnet.AiModelBean;
import org.telegram.ui.ActionBar.ActionBar;
import org.telegram.ui.ActionBar.AlertDialog;
import org.telegram.ui.ActionBar.BaseFragment;
import org.telegram.ui.ActionBar.Theme;
import org.telegram.ui.ActionBar.ThemeDescription;
import org.telegram.ui.Cells.HeaderCell;
import org.telegram.ui.Cells.ShadowSectionCell;
import org.telegram.ui.Cells.TextCheckCell;
import org.telegram.ui.Cells.TextDetailCell;
import org.telegram.ui.Cells.TextDetailSettingsCell;
import org.telegram.ui.Cells.TextInfoPrivacyCell;
import org.telegram.ui.Cells.TextSettingsCell;
import org.telegram.ui.Components.LayoutHelper;
import org.telegram.ui.Components.RecyclerListView;

import java.util.ArrayList;
import java.util.LinkedHashMap;
import java.util.Map;

import androidx.recyclerview.widget.LinearLayoutManager;
import androidx.recyclerview.widget.RecyclerView;

/**
 * Created by flyun on 2023/7/13.
 */
public class AiParametersActivity extends BaseFragment implements NotificationCenter.NotificationCenterDelegate{

    private RecyclerListView listView;
    private ListAdapter adapter;
    private LinearLayoutManager layoutManager;

    private int aiParametersHeaderRow;
    private int aiModelRow;
    private int customModelRow;
    private int aiModelTipsRow;
    private int temperatureRow;
    private int temperatureTipsRow;
    private int contextRow;
    private int contextTipsRow;
    private int tokenLimitRow;
    private int tokenLimitTipsRow;

    private int defaultHeaderRow;
    private int defaultRow;
    private int defaultSectionRow;

    private int openAiHeaderRow;
    private int openOldAgreementAiRow;
    private int openAiSectionRow;

    private int geminiHeaderRow;
    private int geminiSafeRow;
    private int geminiThinkingBudgetRow;
    private int geminiSectionRow;

    private int dynamicModelsRow;
    private int advancedHeaderRow;
    private int topPRow;
    private int topKRow;
    private int minPRow;
    private int repeatPenaltyRow;
    private int presencePenaltyRow;
    private int frequencyPenaltyRow;
    private int seedRow;
    private int advancedSectionRow;

    private int termuxHeaderRow;
    private int termuxAgentRow;
    private int termuxAutoLoopRow;
    private int termuxMaxStepsRow;
    private int termuxSectionRow;

    private int oldAgreementRow;

    private int rowCount = 0;

    private int lastModel;

    @Override
    public boolean onFragmentCreate() {

        updateRow(true);
        NotificationCenter.getInstance(currentAccount).addObserver(this, NotificationCenter.updateInterfaces);

        return super.onFragmentCreate();
    }

    private void updateRow(boolean notify) {
        rowCount = 0;
        aiParametersHeaderRow = rowCount++;
        aiModelRow = rowCount++;
        dynamicModelsRow = rowCount++;
        if (UserConfig.getInstance(currentAccount).aiModel == 0) {
            customModelRow = rowCount++;
        } else {
            customModelRow = -1;
        }
        aiModelTipsRow = rowCount++;
        temperatureRow = rowCount++;
        temperatureTipsRow = rowCount++;
        contextRow = rowCount++;
        contextTipsRow = rowCount++;
        tokenLimitRow = rowCount++;
        tokenLimitTipsRow = rowCount++;

        advancedHeaderRow = rowCount++;
        topPRow = rowCount++;
        topKRow = rowCount++;
        minPRow = rowCount++;
        repeatPenaltyRow = rowCount++;
        presencePenaltyRow = rowCount++;
        frequencyPenaltyRow = rowCount++;
        seedRow = rowCount++;
        advancedSectionRow = rowCount++;

        defaultHeaderRow = rowCount++;
        defaultRow = rowCount++;
        defaultSectionRow = rowCount++;

        openAiHeaderRow = rowCount++;
        openOldAgreementAiRow = rowCount++;
        openAiSectionRow = rowCount++;

        geminiHeaderRow = rowCount++;
        geminiSafeRow = rowCount++;
        geminiThinkingBudgetRow = rowCount++;
        geminiSectionRow = rowCount++;

        termuxHeaderRow = rowCount++;
        termuxAgentRow = rowCount++;
        termuxAutoLoopRow = rowCount++;
        termuxMaxStepsRow = rowCount++;
        termuxSectionRow = rowCount++;

        if (notify && adapter != null) {
            adapter.notifyDataSetChanged();
        }
    }

    @Override
    public void onFragmentDestroy() {
        NotificationCenter.getInstance(currentAccount).removeObserver(this, NotificationCenter.updateInterfaces);
        super.onFragmentDestroy();
    }

    @Override
    public View createView(Context context) {
        actionBar.setBackButtonImage(R.drawable.ic_ab_back);
        actionBar.setAllowOverlayTitle(true);
        actionBar.setTitle(LocaleController.getString("GlobalAiParametersHeader", R.string.GlobalAiParametersHeader));
        actionBar.setActionBarMenuOnItemClick(new ActionBar.ActionBarMenuOnItemClick() {
            @Override
            public void onItemClick(int id) {
                if (id == -1) {
                    finishFragment();
                }
            }
        });

        fragmentView = new FrameLayout(context);
        FrameLayout frameLayout = (FrameLayout) fragmentView;
        frameLayout.setBackgroundColor(Theme.getColor(Theme.key_windowBackgroundGray));

        listView = new RecyclerListView(context);
        listView.setItemAnimator(null);
        listView.setLayoutAnimation(null);
        listView.setLayoutManager(layoutManager = new LinearLayoutManager(context, LinearLayoutManager.VERTICAL, false) {
            @Override
            public boolean supportsPredictiveItemAnimations() {
                return false;
            }
        });
        listView.setVerticalScrollBarEnabled(false);
        frameLayout.addView(listView, LayoutHelper.createFrame(LayoutHelper.MATCH_PARENT, LayoutHelper.MATCH_PARENT));
        listView.setAdapter(adapter = new ListAdapter(context));

        lastModel = UserConfig.getInstance(currentAccount).aiModel;
        //点击
        listView.setOnItemClickListener((view, position, x, y) ->{

            boolean enabled = false;
            if (getParentActivity() == null) {
                return;
            }

            if (position == aiModelRow) {
                AlertDialog.Builder builder = new AlertDialog.Builder(getParentActivity());
                builder.setTitle(LocaleController.getString("AiModelTitle", R.string.AiModelTitle));

                LinkedHashMap<Integer, AiModelBean> aiModelList
                        = UserConfig.getInstance(currentAccount).aiModelList;
                if (aiModelList != null && !aiModelList.isEmpty()) {

                    ArrayList<Integer> list = new ArrayList<>();
                    CharSequence[] charSequences = new CharSequence[aiModelList.size()];

                    int i = 0;
                    for (Map.Entry<Integer, AiModelBean> entry : aiModelList.entrySet()){
                        if (entry.getValue().isShow) {
                            list.add(entry.getKey());
                            charSequences[i] = entry.getValue().getTips();
                            i++;
                        }
                    }

                    //todo 通过listModels接口检测是否具有模型能力

                    builder.setItems(charSequences, (dialog, which) -> {
                        UserConfig.getInstance(currentAccount).aiModel = list.get(which);
                        UserConfig.getInstance(currentAccount).saveConfig(false);


//                        if (isNoUpdateCustomModel()) {
//                            adapter.notifyItemChanged(position);
//                        }else {
//                            lastModel = UserConfig.getInstance(currentAccount).aiModel;
//                            updateRow(true);
//                        }
                        lastModel = UserConfig.getInstance(currentAccount).aiModel;
                        updateRow(true);

                        NotificationCenter.getInstance(currentAccount).postNotificationName(NotificationCenter.updateInterfaces, MessagesController.UPDATE_MASK_USER_PRINT);
                        NotificationCenter.getInstance(currentAccount).postNotificationName(NotificationCenter.updateModel, lastModel);

                        AndroidUtilities.logEvent("changeAiModelUser", String.valueOf(lastModel));
                    });
                    builder.setNegativeButton(LocaleController.getString("Cancel", R.string.Cancel), null);
                    showDialog(builder.create());
                }
            } else if (position == customModelRow) {
                ChangeCustomModelActivity fragment = new ChangeCustomModelActivity(getResourceProvider());
                presentFragment(fragment);
            } else if (position == temperatureRow) {

                AlertDialog.Builder builder = new AlertDialog.Builder(getParentActivity());
                builder.setTitle(LocaleController.getString("TemperatureTitle", R.string.TemperatureTitle));

                builder.setItems(new CharSequence[]{
                        "0.0" + " ("+ LocaleController.getString("TemperatureLowValue", R.string.TemperatureLowValue)+")",
                        "0.1",
                        "0.2",
                        "0.3",
                        "0.4",
                        "0.5",
                        "0.6",
                        "0.7" + " ("+ LocaleController.getString("Default", R.string.Default)+")",
                        "0.8",
                        "0.9",
                        "1.0",
                        "1.1",
                        "1.2",
                        "1.3",
                        "1.4",
                        "1.5",
                        "1.6",
                        "1.7",
                        "1.8",
                        "1.9",
                        "2.0" + " ("+ LocaleController.getString("TemperatureHighValue", R.string.TemperatureHighValue)+")"
                }, (dialog, which) -> {
                    double type = 0;
                    if (which == 0) {
                        type = 0;
                    } else if (which == 1) {
                        type = 0.1;
                    } else if (which == 2) {
                        type = 0.2;
                    } else if (which == 3) {
                        type = 0.3;
                    } else if (which == 4) {
                        type = 0.4;
                    } else if (which == 5) {
                        type = 0.5;
                    } else if (which == 6) {
                        type = 0.6;
                    } else if (which == 7) {
                        type = 0.7;
                    } else if (which == 8) {
                        type = 0.8;
                    } else if (which == 9) {
                        type = 0.9;
                    } else if (which == 10) {
                        type = 1.0;
                    } else if (which == 11) {
                        type = 1.1;
                    } else if (which == 12) {
                        type = 1.2;
                    } else if (which == 13) {
                        type = 1.3;
                    } else if (which == 14) {
                        type = 1.4;
                    } else if (which == 15) {
                        type = 1.5;
                    } else if (which == 16) {
                        type = 1.6;
                    } else if (which == 17) {
                        type = 1.7;
                    } else if (which == 18) {
                        type = 1.8;
                    } else if (which == 19) {
                        type = 1.9;
                    } else if (which == 20) {
                        type = 2.0;
                    }

                    UserConfig.getInstance(currentAccount).temperature = type;
                    UserConfig.getInstance(currentAccount).saveConfig(false);

                    adapter.notifyItemChanged(position);
                    NotificationCenter.getInstance(currentAccount).postNotificationName(NotificationCenter.updateInterfaces, MessagesController.UPDATE_MASK_USER_PRINT);
                });
                builder.setNegativeButton(LocaleController.getString("Cancel", R.string.Cancel), null);
                showDialog(builder.create());

            } else if (position == contextRow) {


                AlertDialog.Builder builder = new AlertDialog.Builder(getParentActivity());
                builder.setTitle(LocaleController.getString("ContextTitle", R.string.ContextTitle));

                builder.setItems(new CharSequence[]{
                        "0",
                        "1",
                        "2",
                        "3",
                        "4",
                        "5",
                        "6",
                        "7",
                        "8",
                        "9",
                        "10",
                        "11",
                        "12",
                        "13",
                        "14",
                        "15",
                        "16",
                        "17",
                        "18",
                        "19",
                        "20",
                        "30",
                        "40"
                }, (dialog, which) -> {
                    int type = which;
                    if (which == 21) {
                        type = 30;
                    } else if (which == 22) {
                        type = 40;
                    }

                    UserConfig.getInstance(currentAccount).contextLimit = type;
                    UserConfig.getInstance(currentAccount).saveConfig(false);

                    adapter.notifyItemChanged(position);
                    NotificationCenter.getInstance(currentAccount).postNotificationName(NotificationCenter.updateInterfaces, MessagesController.UPDATE_MASK_USER_PRINT);
                });
                builder.setNegativeButton(LocaleController.getString("Cancel", R.string.Cancel), null);
                showDialog(builder.create());

            } else if (position == tokenLimitRow) {

                AlertDialog.Builder builder = new AlertDialog.Builder(getParentActivity());
                builder.setTitle(LocaleController.getString("TokenLimitTitle", R.string.TokenLimitTitle));

                builder.setItems(new CharSequence[]{
                        LocaleController.getString("RepeatDisabled", R.string.RepeatDisabled),
                        "256 " + LocaleController.getString("TokenText", R.string.TokenText),
                        "512 " + LocaleController.getString("TokenText", R.string.TokenText),
                        "1024 " + LocaleController.getString("TokenText", R.string.TokenText),
                        "2048 " + LocaleController.getString("TokenText", R.string.TokenText),
                        "4096 " + LocaleController.getString("TokenText", R.string.TokenText)
                }, (dialog, which) -> {
                    int type = 0;
                    if (which == 0) {
                        type = -100;
                    } else if (which == 1) {
                        type = 256;
                    } else if (which == 2) {
                        type = 512;
                    } else if (which == 3) {
                        type = 1024;
                    } else if (which == 4) {
                        type = 2048;
                    } else if (which == 5) {
                        type = 4096;
                    }

                    UserConfig.getInstance(currentAccount).tokenLimit = type;
                    UserConfig.getInstance(currentAccount).saveConfig(false);

                    adapter.notifyItemChanged(position);
                    NotificationCenter.getInstance(currentAccount).postNotificationName(NotificationCenter.updateInterfaces, MessagesController.UPDATE_MASK_USER_PRINT);
                });
                builder.setNegativeButton(LocaleController.getString("Cancel", R.string.Cancel), null);
                showDialog(builder.create());

            } else if (position == defaultRow) {

                AlertDialog.Builder builder = new AlertDialog.Builder(getParentActivity());
                builder.setTitle(LocaleController.getString("ResetAiParameters", R.string.ResetAiParameters));
                builder.setMessage(LocaleController.getString("ResetAllAiParametersTips", R.string.ResetAllAiParametersTips));
                builder.setPositiveButton(LocaleController.getString("Reset", R.string.Reset), (dialogInterface, i) -> {

                    UserConfig.getInstance(currentAccount).aiModel = UserConfig.defaultAiModel;
                    UserConfig.getInstance(currentAccount).temperature = UserConfig.defaultTemperature;
                    UserConfig.getInstance(currentAccount).contextLimit = UserConfig.defaultContextLimit;
                    UserConfig.getInstance(currentAccount).tokenLimit = UserConfig.defaultTokenLimit;
                    UserConfig.getInstance(currentAccount).customModel = UserConfig.defaultCustomModel;
                    UserConfig.getInstance(currentAccount).saveConfig(false);

                    if (isNoUpdateCustomModel()) {
                        adapter.notifyItemChanged(aiModelRow);
                        adapter.notifyItemChanged(temperatureRow);
                        adapter.notifyItemChanged(contextRow);
                        adapter.notifyItemChanged(tokenLimitRow);
                    }else {
                        lastModel = UserConfig.getInstance(currentAccount).aiModel;
                        updateRow(true);
                    }


                    if (getParentActivity() != null) {
                        Toast toast = Toast.makeText(getParentActivity(), LocaleController.getString("ResetAiParametersText", R.string.ResetAiParametersText), Toast.LENGTH_SHORT);
                        toast.show();
                    }
                    NotificationCenter.getInstance(currentAccount).postNotificationName(NotificationCenter.updateInterfaces, MessagesController.UPDATE_MASK_USER_PRINT);
                    NotificationCenter.getInstance(currentAccount).postNotificationName(NotificationCenter.updateModel, lastModel);
                });
                builder.setNegativeButton(LocaleController.getString("Cancel", R.string.Cancel), null);
                AlertDialog alertDialog = builder.create();
                showDialog(alertDialog);
                TextView button = (TextView) alertDialog.getButton(DialogInterface.BUTTON_POSITIVE);
                if (button != null) {
                    button.setTextColor(Theme.getColor(Theme.key_dialogTextRed));
                }
            } else if (position == openOldAgreementAiRow) {
                boolean isOldAgreement = getUserConfig().isOldAgreement;

                getUserConfig().isOldAgreement = !isOldAgreement;
                getUserConfig().saveConfig(false);

                if (view instanceof TextCheckCell) {
                    ((TextCheckCell) view).setChecked(getUserConfig().isOldAgreement);
                }
            } else if (position == geminiSafeRow) {
                boolean isGeminiSafe = getUserConfig().isGeminiSafe;

                getUserConfig().isGeminiSafe = !isGeminiSafe;
                getUserConfig().saveConfig(false);

                if (view instanceof TextCheckCell) {
                    ((TextCheckCell) view).setChecked(!getUserConfig().isGeminiSafe);
                }
            } else if (position == dynamicModelsRow) {
                AlertDialog.Builder providerBuilder = new AlertDialog.Builder(getParentActivity());
                providerBuilder.setTitle("Fetch Models From Provider");
                final String[] labels = new String[]{"OpenAI / Local llama.cpp", "Gemini", "Claude"};
                final String[] keys = new String[]{"openai", "gemini", "claude"};
                providerBuilder.setItems(labels, (d, which) -> {
                    String provider = keys[which];
                    UserConfig uc = UserConfig.getInstance(currentAccount);
                    String server = "gemini".equals(provider) ? uc.apiServerGoogle : ("claude".equals(provider) ? uc.apiServerClaude : uc.apiServer);
                    String apiKey = "gemini".equals(provider) ? uc.apiKeyGoogle : ("claude".equals(provider) ? uc.apiKeyClaude : uc.apiKey);
                    Toast.makeText(getParentActivity(), "Fetching models from " + labels[which] + "...", Toast.LENGTH_SHORT).show();
                    org.telegram.messenger.ModelCacheHelper.fetchModels(getParentActivity(), provider, server, apiKey, true, new org.telegram.messenger.ModelCacheHelper.ModelsCallback() {
                        @Override
                        public void onSuccess(java.util.List<String> models, boolean fromCache) {
                            if (getParentActivity() == null) return;
                            AlertDialog.Builder modelBuilder = new AlertDialog.Builder(getParentActivity());
                            modelBuilder.setTitle(labels[which] + " (" + models.size() + " models)");
                            CharSequence[] items = models.toArray(new CharSequence[0]);
                            modelBuilder.setItems(items, (md, mw) -> {
                                String selected = models.get(mw);
                                int targetModelId;
                                if ("gemini".equals(provider)) {
                                    uc.customModelGemini = selected;
                                    targetModelId = 899;
                                } else if ("claude".equals(provider)) {
                                    uc.customModelClaude = selected;
                                    targetModelId = 999;
                                } else {
                                    uc.customModel = selected;
                                    targetModelId = 0;
                                }
                                uc.aiModel = targetModelId;
                                uc.saveConfig(false);
                                lastModel = targetModelId;
                                updateRow(true);
                                NotificationCenter.getInstance(currentAccount).postNotificationName(NotificationCenter.updateInterfaces, MessagesController.UPDATE_MASK_USER_PRINT);
                                NotificationCenter.getInstance(currentAccount).postNotificationName(NotificationCenter.updateModel, targetModelId);
                                Toast.makeText(getParentActivity(), "Selected (" + labels[which] + "): " + selected, Toast.LENGTH_SHORT).show();
                            });
                            modelBuilder.setNegativeButton(LocaleController.getString("Cancel", R.string.Cancel), null);
                            showDialog(modelBuilder.create());
                        }
                        @Override
                        public void onError(String error) {
                            if (getParentActivity() == null) return;
                            Toast.makeText(getParentActivity(), "Model fetch failed: " + error, Toast.LENGTH_LONG).show();
                        }
                    });
                });
                providerBuilder.setNegativeButton(LocaleController.getString("Cancel", R.string.Cancel), null);
                showDialog(providerBuilder.create());
            } else if (position == geminiThinkingBudgetRow) {
                AlertDialog.Builder builder = new AlertDialog.Builder(getParentActivity());
                builder.setTitle("Gemini Thinking Budget");
                final CharSequence[] labels = new CharSequence[]{"Off (0)", "1024", "4096", "8000 (Default)", "16384", "24576", "Dynamic (-1)"};
                final int[] vals = new int[]{0, 1024, 4096, 8000, 16384, 24576, -1};
                builder.setItems(labels, (d, which) -> {
                    getUserConfig().geminiThinkingBudget = vals[which];
                    getUserConfig().saveConfig(false);
                    if (adapter != null) adapter.notifyItemChanged(position);
                });
                builder.setNegativeButton(LocaleController.getString("Cancel", R.string.Cancel), null);
                showDialog(builder.create());
            } else if (position == topPRow) {
                AlertDialog.Builder builder = new AlertDialog.Builder(getParentActivity());
                builder.setTitle("Top-P");
                final CharSequence[] labels = new CharSequence[]{"Default", "0.5", "0.7", "0.85", "0.9", "0.95", "1.0"};
                final double[] vals = new double[]{-1.0, 0.5, 0.7, 0.85, 0.9, 0.95, 1.0};
                builder.setItems(labels, (d, which) -> {
                    getUserConfig().topP = vals[which];
                    getUserConfig().saveConfig(false);
                    if (adapter != null) adapter.notifyItemChanged(position);
                });
                builder.setNegativeButton(LocaleController.getString("Cancel", R.string.Cancel), null);
                showDialog(builder.create());
            } else if (position == topKRow) {
                AlertDialog.Builder builder = new AlertDialog.Builder(getParentActivity());
                builder.setTitle("Top-K");
                final CharSequence[] labels = new CharSequence[]{"Default", "10", "20", "40", "64", "100"};
                final int[] vals = new int[]{-1, 10, 20, 40, 64, 100};
                builder.setItems(labels, (d, which) -> {
                    getUserConfig().topK = vals[which];
                    getUserConfig().saveConfig(false);
                    if (adapter != null) adapter.notifyItemChanged(position);
                });
                builder.setNegativeButton(LocaleController.getString("Cancel", R.string.Cancel), null);
                showDialog(builder.create());
            } else if (position == minPRow) {
                AlertDialog.Builder builder = new AlertDialog.Builder(getParentActivity());
                builder.setTitle("Min-P (llama.cpp)");
                final CharSequence[] labels = new CharSequence[]{"Default", "0.02", "0.05", "0.08", "0.1", "0.2"};
                final double[] vals = new double[]{-1.0, 0.02, 0.05, 0.08, 0.1, 0.2};
                builder.setItems(labels, (d, which) -> {
                    getUserConfig().minP = vals[which];
                    getUserConfig().saveConfig(false);
                    if (adapter != null) adapter.notifyItemChanged(position);
                });
                builder.setNegativeButton(LocaleController.getString("Cancel", R.string.Cancel), null);
                showDialog(builder.create());
            } else if (position == repeatPenaltyRow) {
                AlertDialog.Builder builder = new AlertDialog.Builder(getParentActivity());
                builder.setTitle("Repeat Penalty (llama.cpp)");
                final CharSequence[] labels = new CharSequence[]{"Default", "1.0", "1.05", "1.1", "1.15", "1.2", "1.3"};
                final double[] vals = new double[]{-1.0, 1.0, 1.05, 1.1, 1.15, 1.2, 1.3};
                builder.setItems(labels, (d, which) -> {
                    getUserConfig().repeatPenalty = vals[which];
                    getUserConfig().saveConfig(false);
                    if (adapter != null) adapter.notifyItemChanged(position);
                });
                builder.setNegativeButton(LocaleController.getString("Cancel", R.string.Cancel), null);
                showDialog(builder.create());
            } else if (position == presencePenaltyRow) {
                AlertDialog.Builder builder = new AlertDialog.Builder(getParentActivity());
                builder.setTitle("Presence Penalty");
                final CharSequence[] labels = new CharSequence[]{"Default", "0.0", "0.2", "0.5", "1.0", "1.5"};
                final double[] vals = new double[]{-100.0, 0.0, 0.2, 0.5, 1.0, 1.5};
                builder.setItems(labels, (d, which) -> {
                    getUserConfig().presencePenalty = vals[which];
                    getUserConfig().saveConfig(false);
                    if (adapter != null) adapter.notifyItemChanged(position);
                });
                builder.setNegativeButton(LocaleController.getString("Cancel", R.string.Cancel), null);
                showDialog(builder.create());
            } else if (position == frequencyPenaltyRow) {
                AlertDialog.Builder builder = new AlertDialog.Builder(getParentActivity());
                builder.setTitle("Frequency Penalty");
                final CharSequence[] labels = new CharSequence[]{"Default", "0.0", "0.2", "0.5", "1.0", "1.5"};
                final double[] vals = new double[]{-100.0, 0.0, 0.2, 0.5, 1.0, 1.5};
                builder.setItems(labels, (d, which) -> {
                    getUserConfig().frequencyPenalty = vals[which];
                    getUserConfig().saveConfig(false);
                    if (adapter != null) adapter.notifyItemChanged(position);
                });
                builder.setNegativeButton(LocaleController.getString("Cancel", R.string.Cancel), null);
                showDialog(builder.create());
            } else if (position == seedRow) {
                AlertDialog.Builder builder = new AlertDialog.Builder(getParentActivity());
                builder.setTitle("Seed");
                final CharSequence[] labels = new CharSequence[]{"Random (-1)", "0", "42", "1234", "2026"};
                final int[] vals = new int[]{-1, 0, 42, 1234, 2026};
                builder.setItems(labels, (d, which) -> {
                    getUserConfig().seed = vals[which];
                    getUserConfig().saveConfig(false);
                    if (adapter != null) adapter.notifyItemChanged(position);
                });
                builder.setNegativeButton(LocaleController.getString("Cancel", R.string.Cancel), null);
                showDialog(builder.create());
            } else if (position == termuxAgentRow) {
                getUserConfig().termuxAgentEnabled = !getUserConfig().termuxAgentEnabled;
                getUserConfig().saveConfig(false);
                if (view instanceof TextCheckCell) {
                    ((TextCheckCell) view).setChecked(getUserConfig().termuxAgentEnabled);
                }
            } else if (position == termuxAutoLoopRow) {
                getUserConfig().termuxAgentAutoLoop = !getUserConfig().termuxAgentAutoLoop;
                getUserConfig().saveConfig(false);
                if (view instanceof TextCheckCell) {
                    ((TextCheckCell) view).setChecked(getUserConfig().termuxAgentAutoLoop);
                }
            } else if (position == termuxMaxStepsRow) {
                AlertDialog.Builder builder = new AlertDialog.Builder(getParentActivity());
                builder.setTitle("Termux Agent Max Auto-Steps");
                final CharSequence[] labels = new CharSequence[]{"2", "3", "5 (Default)", "8", "10", "15", "25"};
                final int[] vals = new int[]{2, 3, 5, 8, 10, 15, 25};
                builder.setItems(labels, (d, which) -> {
                    getUserConfig().termuxAgentMaxSteps = vals[which];
                    getUserConfig().saveConfig(false);
                    if (adapter != null) adapter.notifyItemChanged(position);
                });
                builder.setNegativeButton(LocaleController.getString("Cancel", R.string.Cancel), null);
                showDialog(builder.create());
            }

            AndroidUtilities.logEvent("aiParamItemClick", String.valueOf(position));
        });

        return fragmentView;

    }

    private boolean isNoUpdateCustomModel() {
        if (lastModel == UserConfig.getInstance(currentAccount).aiModel) return true;
        if (lastModel == 0 || UserConfig.getInstance(currentAccount).aiModel == 0) return false;
        return true;
    }

    @Override
    public void didReceivedNotification(int id, int account, Object... args) {
        if (id == NotificationCenter.updateInterfaces) {
            int mask = (Integer) args[0];
            if ((mask & MessagesController.UPDATE_MASK_CHAT_AIR_AI_CUSTOM_MODEL) != 0) {
                if (adapter != null){
                    adapter.notifyItemChanged(customModelRow);
                }
            }
        }
    }

    private class ListAdapter extends RecyclerListView.SelectionAdapter {

        private final Context mContext;
        private final static int
                VIEW_TYPE_HEADER = 1,
                VIEW_TYPE_SELECT = 2,
                VIEW_TYPE_DETAIL_TIPS = 3,
                VIEW_TYPE_SHADOW = 4,
                VIEW_TYPE_TEXT_DETAIL = 5,
                TYPE_TEXT_CHECK = 6;

        public ListAdapter(Context context) {
            mContext = context;
        }

        @Override
        public boolean isEnabled(RecyclerView.ViewHolder holder) {
            int type = holder.getItemViewType();
            return type != VIEW_TYPE_HEADER && type != VIEW_TYPE_SHADOW;
        }

        @Override
        public int getItemCount() {
            return rowCount;
        }

        @Override
        public RecyclerView.ViewHolder onCreateViewHolder(ViewGroup parent, int viewType) {
            View view;
            switch (viewType) {
                case VIEW_TYPE_HEADER: {
                    view = new HeaderCell(mContext);
                    view.setBackgroundColor(Theme.getColor(Theme.key_windowBackgroundWhite));
                    break;
                }
                case VIEW_TYPE_SELECT: {
                    view = new TextSettingsCell(mContext);
                    view.setBackgroundColor(Theme.getColor(Theme.key_windowBackgroundWhite));
                    break;
                }
                case VIEW_TYPE_SHADOW: {
                    view = new ShadowSectionCell(mContext);
                    break;
                }
                case VIEW_TYPE_TEXT_DETAIL:
                    view = new TextDetailSettingsCell(mContext);
                    view.setBackgroundColor(Theme.getColor(Theme.key_windowBackgroundWhite));
                    break;
                case TYPE_TEXT_CHECK:
                    view = new TextCheckCell(mContext);
                    view.setBackgroundColor(Theme.getColor(Theme.key_windowBackgroundWhite));
                    break;
                default: {
                    view = new TextInfoPrivacyCell(mContext);
                    break;
                }

            }
            return new RecyclerListView.Holder(view);

        }

        @Override
        public void onBindViewHolder(RecyclerView.ViewHolder holder, int position) {
            switch (holder.getItemViewType()) {
                case VIEW_TYPE_HEADER: {
                    HeaderCell headerCell = (HeaderCell) holder.itemView;
                    if (position == aiParametersHeaderRow) {
                        headerCell.setText(LocaleController.getString("GlobalAiParametersHeader", R.string.GlobalAiParametersHeader));
                    } else if (position == defaultHeaderRow) {
                        headerCell.setText(LocaleController.getString("Reset", R.string.Reset));
                    } else if (position == openAiHeaderRow) {
                        headerCell.setText(LocaleController.getString("OpenAI", R.string.OpenAI));
                    } else if (position == geminiHeaderRow) {
                        headerCell.setText(LocaleController.getString("Gemini", R.string.Gemini));
                    } else if (position == advancedHeaderRow) {
                        headerCell.setText("Advanced Sampling (OpenAI / llama.cpp)");
                    } else if (position == termuxHeaderRow) {
                        headerCell.setText("Termux Agent");
                    }
                    break;
                }
                case VIEW_TYPE_SELECT:
                    TextSettingsCell textSettingsCell = (TextSettingsCell) holder.itemView;
                    String selectText;
                    String selectValue;

                    UserConfig uc = UserConfig.getInstance(currentAccount);
                    if (position == aiModelRow) {
                        selectText = LocaleController.getString("AiModelTitle", R.string.AiModelTitle);

                        int aiModel = uc.aiModel;

                        if (aiModel == 899) {
                            selectValue = "Gemini: " + (uc.customModelGemini != null ? uc.customModelGemini : "");
                        } else if (aiModel == 999) {
                            selectValue = "Claude: " + (uc.customModelClaude != null ? uc.customModelClaude : "");
                        } else {
                            LinkedHashMap<Integer, AiModelBean> aiModelList
                                    = uc.aiModelList;
                            if (aiModelList != null && aiModelList.containsKey(aiModel)) {
                                AiModelBean aiModelBean = aiModelList.get(aiModel);
                                selectValue = aiModelBean != null? aiModelBean.getTips() : "";
                            } else {
                                selectValue = "";
                            }
                        }
                    } else if (position == dynamicModelsRow) {
                        selectText = "Fetch Models (Dynamic + Cached)";
                        selectValue = "Tap to load";
                    } else if (position == customModelRow){
                        selectText = LocaleController.getString("CustomModel", R.string.CustomModel);
                        selectValue = uc.customModel;
                    } else if (position == temperatureRow){
                        selectText = LocaleController.getString("TemperatureTitle", R.string.TemperatureTitle);
                        selectValue = Double.toString(uc.temperature);
                    } else if (position == contextRow){
                        selectText = LocaleController.getString("ContextTitle", R.string.ContextTitle);
                        selectValue = Integer.toString(uc.contextLimit);
                    } else if (position == tokenLimitRow){
                        selectText = LocaleController.getString("TokenLimitTitle", R.string.TokenLimitTitle);
                        int tokenLimit = uc.tokenLimit;
                        if (tokenLimit != -100) {
                            selectValue = Integer.toString(tokenLimit);
                        } else {
                            selectValue = LocaleController.getString("RepeatDisabled", R.string.RepeatDisabled);
                        }
                    } else if (position == geminiThinkingBudgetRow) {
                        selectText = "Gemini Thinking Budget";
                        selectValue = uc.geminiThinkingBudget == 0 ? "Off" : (uc.geminiThinkingBudget == -1 ? "Dynamic" : String.valueOf(uc.geminiThinkingBudget));
                    } else if (position == topPRow) {
                        selectText = "Top-P";
                        selectValue = uc.topP >= 0 ? String.valueOf(uc.topP) : "Default";
                    } else if (position == topKRow) {
                        selectText = "Top-K";
                        selectValue = uc.topK > 0 ? String.valueOf(uc.topK) : "Default";
                    } else if (position == minPRow) {
                        selectText = "Min-P";
                        selectValue = uc.minP >= 0 ? String.valueOf(uc.minP) : "Default";
                    } else if (position == repeatPenaltyRow) {
                        selectText = "Repeat Penalty";
                        selectValue = uc.repeatPenalty > 0 ? String.valueOf(uc.repeatPenalty) : "Default";
                    } else if (position == presencePenaltyRow) {
                        selectText = "Presence Penalty";
                        selectValue = (uc.presencePenalty >= -2.0 && uc.presencePenalty <= 2.0) ? String.valueOf(uc.presencePenalty) : "Default";
                    } else if (position == frequencyPenaltyRow) {
                        selectText = "Frequency Penalty";
                        selectValue = (uc.frequencyPenalty >= -2.0 && uc.frequencyPenalty <= 2.0) ? String.valueOf(uc.frequencyPenalty) : "Default";
                    } else if (position == seedRow) {
                        selectText = "Seed";
                        selectValue = uc.seed >= 0 ? String.valueOf(uc.seed) : "Random";
                    } else if (position == termuxMaxStepsRow) {
                        selectText = "Agent Max Auto-Steps";
                        selectValue = String.valueOf(uc.termuxAgentMaxSteps);
                    } else {
                        selectText = "";
                        selectValue = "";
                    }

                    textSettingsCell.setTextAndValue(selectText, selectValue, false, false);

                    break;

                case VIEW_TYPE_DETAIL_TIPS:
                    TextInfoPrivacyCell textInfoPrivacyCell = (TextInfoPrivacyCell) holder.itemView;
                    textInfoPrivacyCell.setBackground(Theme.getThemedDrawable(mContext, R.drawable.greydivider, getThemedColor(Theme.key_windowBackgroundGrayShadow)));
                    String tips;
                    if (position == aiModelTipsRow) {
                        tips = LocaleController.getString("AiModelTips", R.string.AiModelTips);
                    } else if (position == contextTipsRow) {
                        tips = LocaleController.getString("ContextTips", R.string.ContextTips);
                    } else if (position == temperatureTipsRow) {
                        tips = LocaleController.getString("TemperatureTips", R.string.TemperatureTips);
                    } else if (position == tokenLimitTipsRow) {
                        tips = LocaleController.getString("TokenLimitTips", R.string.TokenLimitTips);
                    } else {
                        tips = "";
                    }
                    textInfoPrivacyCell.setText(tips);
                    break;
                case VIEW_TYPE_SHADOW:
                    View sectionCell = holder.itemView;
                    sectionCell.setTag(position);
                    sectionCell.setBackgroundDrawable(Theme.getThemedDrawable(mContext, R.drawable.greydivider, getThemedColor(Theme.key_windowBackgroundGrayShadow)));
                    break;
                case VIEW_TYPE_TEXT_DETAIL:

                    TextDetailSettingsCell settingsCell = (TextDetailSettingsCell) holder.itemView;
                    settingsCell.setMultilineDetail(true);
                    if (position == defaultRow) {
                        settingsCell.setTextAndValue(
                                LocaleController.getString("ResetAiParameters", R.string.ResetAiParameters),
                                LocaleController.getString("ResetAllAiParametersTips", R.string.ResetAllAiParametersTips), false);
                    }
                    break;

                case TYPE_TEXT_CHECK:
                    TextCheckCell textCheckCell = (TextCheckCell) holder.itemView;
                    if(position == geminiSafeRow) {
                        textCheckCell.setTextAndValueAndCheck(LocaleController
                                .getString("GeminiSafeParametersTips",
                                        R.string.GeminiSafeParametersTips),
                                LocaleController.getString("GeminiAiSafeParametersText",
                                        R.string.GeminiAiSafeParametersText),
                                !getUserConfig().isGeminiSafe, false, false);

                    } else if(position == openOldAgreementAiRow) {
                        textCheckCell.setTextAndValueAndCheck(LocaleController.getString("OpenAiOldAgreementParametersTips", R.string.OpenAiOldAgreementParametersTips),
                                LocaleController.getString("OpenAiOldAgreementAiParametersText", R.string.OpenAiOldAgreementAiParametersText),
                                getUserConfig().isOldAgreement, false, false);
                    } else if (position == termuxAgentRow) {
                        boolean installed = org.telegram.messenger.TermuxAgentHelper.isTermuxInstalled(mContext);
                        String subtitle = installed
                                ? "Termux detected. Injects <termux_run> tool prompt."
                                : "Termux not installed (install com.termux to enable).";
                        textCheckCell.setTextAndValueAndCheck("Enable Termux Agent", subtitle,
                                getUserConfig().termuxAgentEnabled, false, false);
                    } else if (position == termuxAutoLoopRow) {
                        textCheckCell.setTextAndValueAndCheck("Auto-Loop Agent Steps",
                                "Automatically run consecutive tool results up to Max Auto-Steps.",
                                getUserConfig().termuxAgentAutoLoop, false, false);
                    }
                    break;
            }
        }

        @Override
        public int getItemViewType(int position) {
            if (position == aiParametersHeaderRow || position == defaultHeaderRow ||
                    position == openAiHeaderRow || position == geminiHeaderRow ||
                    position == advancedHeaderRow || position == termuxHeaderRow) {
                return VIEW_TYPE_HEADER;
            } else if (position == aiModelRow || position == dynamicModelsRow ||
                    position == temperatureRow || position == contextRow ||
                    position == tokenLimitRow || position == customModelRow ||
                    position == geminiThinkingBudgetRow || position == topPRow ||
                    position == topKRow || position == minPRow ||
                    position == repeatPenaltyRow || position == presencePenaltyRow ||
                    position == frequencyPenaltyRow || position == seedRow ||
                    position == termuxMaxStepsRow){
                return VIEW_TYPE_SELECT;
            } else if (position == aiModelTipsRow ||
                    position == temperatureTipsRow || position == contextTipsRow ||
                    position == tokenLimitTipsRow){
                return VIEW_TYPE_DETAIL_TIPS;
            } else if (position == defaultSectionRow || position == openAiSectionRow  ||
                    position == geminiSectionRow || position == advancedSectionRow ||
                    position == termuxSectionRow){
                return VIEW_TYPE_SHADOW;
            } else if (position == defaultRow){
                return VIEW_TYPE_TEXT_DETAIL;
            } else if (position == geminiSafeRow || position == openOldAgreementAiRow ||
                    position == termuxAgentRow || position == termuxAutoLoopRow){
                return TYPE_TEXT_CHECK;
            } else {
                return 0;
            }
        }
    }

    @Override
    public ArrayList<ThemeDescription> getThemeDescriptions() {
        ArrayList<ThemeDescription> themeDescriptions = new ArrayList<>();

        themeDescriptions.add(new ThemeDescription(listView, ThemeDescription.FLAG_CELLBACKGROUNDCOLOR, new Class[]{HeaderCell.class, TextSettingsCell.class, TextDetailSettingsCell.class}, null, null, null, Theme.key_windowBackgroundWhite));
        themeDescriptions.add(new ThemeDescription(fragmentView, ThemeDescription.FLAG_BACKGROUND, null, null, null, null, Theme.key_windowBackgroundGray));

        themeDescriptions.add(new ThemeDescription(actionBar, ThemeDescription.FLAG_BACKGROUND, null, null, null, null, Theme.key_actionBarDefault));
        themeDescriptions.add(new ThemeDescription(listView, ThemeDescription.FLAG_LISTGLOWCOLOR, null, null, null, null, Theme.key_actionBarDefault));
        themeDescriptions.add(new ThemeDescription(actionBar, ThemeDescription.FLAG_AB_ITEMSCOLOR, null, null, null, null, Theme.key_actionBarDefaultIcon));
        themeDescriptions.add(new ThemeDescription(actionBar, ThemeDescription.FLAG_AB_TITLECOLOR, null, null, null, null, Theme.key_actionBarDefaultTitle));
        themeDescriptions.add(new ThemeDescription(actionBar, ThemeDescription.FLAG_AB_SELECTORCOLOR, null, null, null, null, Theme.key_actionBarDefaultSelector));

        themeDescriptions.add(new ThemeDescription(listView, ThemeDescription.FLAG_SELECTOR, null, null, null, null, Theme.key_listSelector));

        themeDescriptions.add(new ThemeDescription(listView, 0, new Class[]{View.class}, Theme.dividerPaint, null, null, Theme.key_divider));

        themeDescriptions.add(new ThemeDescription(listView, 0, new Class[]{HeaderCell.class}, new String[]{"textView"}, null, null, null, Theme.key_windowBackgroundWhiteBlueHeader));

        themeDescriptions.add(new ThemeDescription(listView, ThemeDescription.FLAG_CELLBACKGROUNDCOLOR, new Class[]{TextSettingsCell.class}, null, null, null, Theme.key_windowBackgroundWhite));
        themeDescriptions.add(new ThemeDescription(listView, 0, new Class[]{TextSettingsCell.class}, new String[]{"textView"}, null, null, null, Theme.key_windowBackgroundWhiteBlackText));
        themeDescriptions.add(new ThemeDescription(listView, 0, new Class[]{TextSettingsCell.class}, new String[]{"valueTextView"}, null, null, null, Theme.key_windowBackgroundWhiteValueText));

        themeDescriptions.add(new ThemeDescription(listView, ThemeDescription.FLAG_BACKGROUNDFILTER, new Class[]{TextInfoPrivacyCell.class}, null, null, null, Theme.key_windowBackgroundGrayShadow));
        themeDescriptions.add(new ThemeDescription(listView, 0, new Class[]{TextInfoPrivacyCell.class}, new String[]{"textView"}, null, null, null, Theme.key_windowBackgroundWhiteGrayText4));

        themeDescriptions.add(new ThemeDescription(listView, 0, new Class[]{TextDetailCell.class}, new String[]{"textView"}, null, null, null, Theme.key_windowBackgroundWhiteBlackText));
        themeDescriptions.add(new ThemeDescription(listView, 0, new Class[]{TextDetailCell.class}, new String[]{"valueTextView"}, null, null, null, Theme.key_windowBackgroundWhiteGrayText2));

        themeDescriptions.add(new ThemeDescription(listView, 0, new Class[]{TextDetailSettingsCell.class}, new String[]{"textView"}, null, null, null, Theme.key_windowBackgroundWhiteBlackText));
        themeDescriptions.add(new ThemeDescription(listView, 0, new Class[]{TextDetailSettingsCell.class}, new String[]{"valueTextView"}, null, null, null, Theme.key_windowBackgroundWhiteGrayText2));


        return themeDescriptions;
    }


    }
