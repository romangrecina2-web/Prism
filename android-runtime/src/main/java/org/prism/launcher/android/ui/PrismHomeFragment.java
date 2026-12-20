package org.prism.launcher.android.ui;

import android.app.Dialog;
import android.graphics.Color;
import android.graphics.Typeface;
import android.graphics.drawable.GradientDrawable;
import android.os.Bundle;
import android.text.InputType;
import android.view.Gravity;
import android.view.LayoutInflater;
import android.view.View;
import android.view.ViewGroup;
import android.widget.Button;
import android.widget.EditText;
import android.widget.LinearLayout;
import android.widget.ScrollView;
import android.widget.TextView;
import android.widget.Toast;

import androidx.annotation.NonNull;
import androidx.annotation.Nullable;
import androidx.appcompat.app.AlertDialog;

import git.artdeell.mojo.R;
import org.prism.launcher.android.adapter.PrismInstanceDescriptor;
import org.prism.launcher.android.adapter.PrismInstanceRepository;
import org.prism.launcher.android.core.PrismCore;

import java.io.IOException;

/** Prism's native instance-management screen. It does not inherit donor UI behavior. */
public final class PrismHomeFragment extends PrismUiFragment {
    private static final int COLOR_BACKGROUND = Color.rgb(17, 17, 25);
    private static final int COLOR_SURFACE = Color.rgb(29, 29, 42);
    private static final int COLOR_SURFACE_ALT = Color.rgb(38, 37, 54);
    private static final int COLOR_ACCENT = Color.rgb(157, 124, 255);
    private static final int COLOR_TEXT = Color.rgb(244, 242, 250);
    private static final int COLOR_MUTED = Color.rgb(166, 164, 183);

    private LinearLayout instanceList;
    private PrismInstanceRepository repository;
    private TextView summary;

    @Override
    public String getNavigationSection() {
        return "instances";
    }

    @Nullable
    @Override
    public View onCreateView(@NonNull LayoutInflater inflater,
                             @Nullable ViewGroup container,
                             @Nullable Bundle savedInstanceState) {
        ScrollView scroll = new ScrollView(requireContext());
        scroll.setFillViewport(true);
        scroll.setBackgroundColor(COLOR_BACKGROUND);

        LinearLayout page = new LinearLayout(requireContext());
        page.setOrientation(LinearLayout.VERTICAL);
        page.setPadding(dp(18), dp(20), dp(18), dp(22));
        scroll.addView(page, new ScrollView.LayoutParams(
                ViewGroup.LayoutParams.MATCH_PARENT, ViewGroup.LayoutParams.WRAP_CONTENT));

        page.addView(text(getString(R.string.prism_screen_eyebrow), 11, COLOR_ACCENT, true),
                matchWrap());

        TextView title = text(getString(R.string.prism_home_title), 27, COLOR_TEXT, true);
        LinearLayout.LayoutParams titleParams = matchWrap();
        titleParams.topMargin = dp(5);
        page.addView(title, titleParams);

        TextView subtitle = text(getString(R.string.prism_home_subtitle), 13, COLOR_MUTED, false);
        LinearLayout.LayoutParams subtitleParams = matchWrap();
        subtitleParams.topMargin = dp(5);
        page.addView(subtitle, subtitleParams);

        LinearLayout actionRow = new LinearLayout(requireContext());
        actionRow.setGravity(Gravity.CENTER_VERTICAL);
        actionRow.setOrientation(LinearLayout.HORIZONTAL);
        LinearLayout.LayoutParams actionParams = matchWrap();
        actionParams.topMargin = dp(22);
        page.addView(actionRow, actionParams);

        TextView sectionTitle = text(getString(R.string.prism_instances_title), 18, COLOR_TEXT, true);
        actionRow.addView(sectionTitle, new LinearLayout.LayoutParams(0, dp(48), 1));

        Button create = button(getString(R.string.prism_create_instance));
        create.setOnClickListener(v -> showCreateDialog());
        actionRow.addView(create, new LinearLayout.LayoutParams(
                ViewGroup.LayoutParams.WRAP_CONTENT, dp(44)));

        summary = text("", 12, COLOR_MUTED, false);
        LinearLayout.LayoutParams summaryParams = matchWrap();
        summaryParams.topMargin = dp(2);
        page.addView(summary, summaryParams);

        instanceList = new LinearLayout(requireContext());
        instanceList.setOrientation(LinearLayout.VERTICAL);
        LinearLayout.LayoutParams listParams = matchWrap();
        listParams.topMargin = dp(14);
        page.addView(instanceList, listParams);
        return scroll;
    }

    @Override
    public void onViewCreated(@NonNull View view, @Nullable Bundle savedInstanceState) {
        try {
            repository = new PrismInstanceRepository(PrismCore.get().getStorage().instances);
            refreshInstances();
        } catch (IOException | IllegalStateException error) {
            showFatalStorageError(error);
        }
    }

    @Override
    public void onResume() {
        super.onResume();
        if (repository != null) refreshInstances();
    }

    private void refreshInstances() {
        if (instanceList == null || repository == null || !isAdded()) return;
        instanceList.removeAllViews();
        try {
            PrismInstanceRepository.ScanResult scan = repository.scan();
            summary.setText(getResources().getQuantityString(
                    R.plurals.prism_instance_count, scan.getInstances().size(),
                    scan.getInstances().size()));

            for (PrismInstanceDescriptor instance : scan.getInstances()) {
                instanceList.addView(createInstanceCard(instance));
            }
            for (PrismInstanceRepository.ScanProblem problem : scan.getProblems()) {
                instanceList.addView(createWarningCard(problem.getDirectoryName(),
                        problem.getMessage()));
            }
            if (scan.getInstances().isEmpty() && scan.getProblems().isEmpty()) {
                instanceList.addView(createEmptyState());
            }
        } catch (IOException error) {
            showFatalStorageError(error);
        }
    }

    private View createInstanceCard(PrismInstanceDescriptor instance) {
        LinearLayout card = new LinearLayout(requireContext());
        card.setOrientation(LinearLayout.VERTICAL);
        card.setPadding(dp(16), dp(14), dp(16), dp(14));
        card.setBackground(roundRect(COLOR_SURFACE, 18));
        LinearLayout.LayoutParams cardParams = matchWrap();
        cardParams.bottomMargin = dp(10);
        card.setLayoutParams(cardParams);

        LinearLayout heading = new LinearLayout(requireContext());
        heading.setGravity(Gravity.CENTER_VERTICAL);
        heading.setOrientation(LinearLayout.HORIZONTAL);
        card.addView(heading, matchWrap());

        TextView name = text(instance.getName(), 16, COLOR_TEXT, true);
        heading.addView(name, new LinearLayout.LayoutParams(0,
                ViewGroup.LayoutParams.WRAP_CONTENT, 1));

        TextView badge = text(getString(R.string.prism_metadata_badge), 10, COLOR_ACCENT, true);
        badge.setPadding(dp(9), dp(5), dp(9), dp(5));
        badge.setBackground(roundRect(COLOR_SURFACE_ALT, 20));
        heading.addView(badge);

        String version = instance.getMinecraftVersion();
        TextView details = text(getString(R.string.prism_instance_details,
                version == null ? getString(R.string.prism_unknown_version) : version,
                instance.getComponents().size()), 12, COLOR_MUTED, false);
        LinearLayout.LayoutParams detailsParams = matchWrap();
        detailsParams.topMargin = dp(9);
        card.addView(details, detailsParams);

        TextView status = text(getString(R.string.prism_metadata_only), 11, COLOR_MUTED, false);
        LinearLayout.LayoutParams statusParams = matchWrap();
        statusParams.topMargin = dp(5);
        card.addView(status, statusParams);
        return card;
    }

    private View createWarningCard(String folder, String message) {
        LinearLayout card = new LinearLayout(requireContext());
        card.setOrientation(LinearLayout.VERTICAL);
        card.setPadding(dp(14), dp(12), dp(14), dp(12));
        card.setBackground(roundRect(Color.rgb(56, 39, 35), 14));
        LinearLayout.LayoutParams params = matchWrap();
        params.bottomMargin = dp(8);
        card.setLayoutParams(params);
        card.addView(text(getString(R.string.prism_invalid_instance, folder),
                14, Color.rgb(255, 190, 150), true));
        card.addView(text(message, 11, COLOR_MUTED, false));
        return card;
    }

    private View createEmptyState() {
        LinearLayout empty = new LinearLayout(requireContext());
        empty.setOrientation(LinearLayout.VERTICAL);
        empty.setGravity(Gravity.CENTER);
        empty.setPadding(dp(22), dp(34), dp(22), dp(34));
        empty.setBackground(roundRect(COLOR_SURFACE, 18));
        empty.addView(text(getString(R.string.prism_empty_title), 17, COLOR_TEXT, true));
        TextView hint = text(getString(R.string.prism_empty_hint), 12, COLOR_MUTED, false);
        hint.setGravity(Gravity.CENTER);
        LinearLayout.LayoutParams hintParams = matchWrap();
        hintParams.topMargin = dp(8);
        empty.addView(hint, hintParams);
        return empty;
    }

    private void showCreateDialog() {
        if (repository == null) {
            showFatalStorageError(new IllegalStateException("Prism storage is not ready"));
            return;
        }

        LinearLayout fields = new LinearLayout(requireContext());
        fields.setOrientation(LinearLayout.VERTICAL);
        fields.setPadding(dp(20), dp(8), dp(20), 0);

        EditText name = new EditText(requireContext());
        name.setSingleLine(true);
        name.setHint(getString(R.string.prism_instance_name_hint));
        name.setTextColor(COLOR_TEXT);
        name.setHintTextColor(COLOR_MUTED);
        fields.addView(name, matchWrap());

        EditText version = new EditText(requireContext());
        version.setSingleLine(true);
        version.setInputType(InputType.TYPE_CLASS_TEXT);
        version.setHint(getString(R.string.prism_version_hint));
        version.setText("1.21.4");
        version.setTextColor(COLOR_TEXT);
        version.setHintTextColor(COLOR_MUTED);
        LinearLayout.LayoutParams versionParams = matchWrap();
        versionParams.topMargin = dp(8);
        fields.addView(version, versionParams);

        AlertDialog dialog = new AlertDialog.Builder(requireContext())
                .setTitle(R.string.prism_create_dialog_title)
                .setView(fields)
                .setNegativeButton(android.R.string.cancel, null)
                .setPositiveButton(R.string.prism_create_instance, null)
                .create();
        dialog.setOnShowListener(ignored -> dialog.getButton(Dialog.BUTTON_POSITIVE)
                .setOnClickListener(v -> {
                    String instanceName = name.getText().toString();
                    String minecraftVersion = version.getText().toString().trim();
                    try {
                        repository.createVanillaInstance(instanceName, minecraftVersion);
                        dialog.dismiss();
                        refreshInstances();
                        Toast.makeText(requireContext(),
                                R.string.prism_instance_created, Toast.LENGTH_SHORT).show();
                    } catch (IOException error) {
                        name.setError(error.getMessage());
                    }
                }));
        dialog.show();
    }

    private void showFatalStorageError(Exception error) {
        if (!isAdded()) return;
        Toast.makeText(requireContext(), getString(R.string.prism_storage_error,
                error.getMessage()), Toast.LENGTH_LONG).show();
    }

    private Button button(String value) {
        Button view = new Button(requireContext());
        view.setText(value);
        view.setTextColor(Color.WHITE);
        view.setTextSize(13);
        view.setAllCaps(false);
        view.setTypeface(Typeface.DEFAULT, Typeface.BOLD);
        view.setPadding(dp(14), 0, dp(14), 0);
        view.setBackground(roundRect(COLOR_ACCENT, 14));
        return view;
    }

    private TextView text(String value, int sizeSp, int color, boolean bold) {
        TextView view = new TextView(requireContext());
        view.setText(value);
        view.setTextSize(sizeSp);
        view.setTextColor(color);
        if (bold) view.setTypeface(Typeface.DEFAULT, Typeface.BOLD);
        return view;
    }

    private GradientDrawable roundRect(int color, int radiusDp) {
        GradientDrawable drawable = new GradientDrawable();
        drawable.setColor(color);
        drawable.setCornerRadius(dp(radiusDp));
        return drawable;
    }

    private LinearLayout.LayoutParams matchWrap() {
        return new LinearLayout.LayoutParams(ViewGroup.LayoutParams.MATCH_PARENT,
                ViewGroup.LayoutParams.WRAP_CONTENT);
    }
}
