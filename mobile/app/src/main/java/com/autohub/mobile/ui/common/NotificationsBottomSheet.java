package com.autohub.mobile.ui.common;

import android.app.Dialog;
import android.graphics.Typeface;
import android.os.Bundle;
import android.view.Gravity;
import android.view.LayoutInflater;
import android.view.View;
import android.view.ViewGroup;
import android.widget.FrameLayout;
import android.widget.LinearLayout;
import android.widget.TextView;

import androidx.annotation.NonNull;
import androidx.annotation.Nullable;
import androidx.core.content.ContextCompat;

import com.autohub.mobile.R;
import com.autohub.mobile.data.NotificationCenter;
import com.autohub.mobile.data.NotificationHelper;
import com.autohub.mobile.data.SessionManager;
import com.autohub.mobile.model.User;
import com.google.android.material.bottomsheet.BottomSheetBehavior;
import com.google.android.material.bottomsheet.BottomSheetDialog;
import com.google.android.material.bottomsheet.BottomSheetDialogFragment;
import com.google.android.material.card.MaterialCardView;

import java.util.List;

/**
 * Bottom sheet displaying the user's notification inbox triggered by the top-right bell icon.
 */
public class NotificationsBottomSheet extends BottomSheetDialogFragment {
    public interface Listener {
        void onInboxChanged();
        void onNotificationClicked(NotificationCenter.NotifItem item);
        void onEnableSystemNotificationsRequested();
    }

    private Listener listener;
    private User user;
    private TextView tvSubtitle;
    private View cardPermWarning;
    private View layoutActions;
    private TextView tvEmpty;
    private LinearLayout container;

    public void setListener(Listener listener) {
        this.listener = listener;
    }

    @Override
    public void onStart() {
        super.onStart();
        setCancelable(true);
        Dialog d = getDialog();
        if (d instanceof BottomSheetDialog) {
            d.setCanceledOnTouchOutside(true);
            FrameLayout bs = d.findViewById(com.google.android.material.R.id.design_bottom_sheet);
            if (bs != null) {
                BottomSheetBehavior<FrameLayout> behavior = BottomSheetBehavior.from(bs);
                behavior.setSkipCollapsed(true);
                behavior.setState(BottomSheetBehavior.STATE_EXPANDED);
            }
        }
    }

    @Nullable
    @Override
    public View onCreateView(@NonNull LayoutInflater inflater, @Nullable ViewGroup container, @Nullable Bundle savedInstanceState) {
        return inflater.inflate(R.layout.sheet_notifications, container, false);
    }

    @Override
    public void onViewCreated(@NonNull View view, @Nullable Bundle savedInstanceState) {
        super.onViewCreated(view, savedInstanceState);
        user = new SessionManager(requireContext()).getUser();
        if (user == null) {
            dismiss();
            return;
        }

        tvSubtitle = view.findViewById(R.id.tvNotifSheetSubtitle);
        cardPermWarning = view.findViewById(R.id.cardNotifPermWarning);
        layoutActions = view.findViewById(R.id.layoutNotifActions);
        tvEmpty = view.findViewById(R.id.tvNotifEmpty);
        container = view.findViewById(R.id.containerNotifItems);

        view.findViewById(R.id.btnNotifClose).setOnClickListener(v -> dismiss());
        view.findViewById(R.id.btnNotifEnableSystem).setOnClickListener(v -> {
            if (listener != null) listener.onEnableSystemNotificationsRequested();
        });
        view.findViewById(R.id.btnNotifMarkAllRead).setOnClickListener(v -> {
            NotificationCenter.markAllRead(requireContext(), user.id);
            render();
            if (listener != null) listener.onInboxChanged();
        });
        view.findViewById(R.id.btnNotifClearAll).setOnClickListener(v -> {
            NotificationCenter.clearAll(requireContext(), user.id);
            render();
            if (listener != null) listener.onInboxChanged();
        });

        render();
    }

    @Override
    public void onResume() {
        super.onResume();
        if (isAdded() && user != null) {
            render();
        }
    }

    public void render() {
        if (!isAdded() || user == null) return;
        boolean sysEnabled = NotificationHelper.areSystemNotificationsEnabled(requireContext());
        cardPermWarning.setVisibility(sysEnabled ? View.GONE : View.VISIBLE);

        List<NotificationCenter.NotifItem> items = NotificationCenter.getItems(requireContext(), user.id);
        int unread = 0;
        for (NotificationCenter.NotifItem it : items) {
            if (!it.read) unread++;
        }

        tvSubtitle.setText(unread > 0
                ? unread + (unread == 1 ? " notificación sin leer" : " notificaciones sin leer")
                : (items.isEmpty() ? "Sin notificaciones pendientes" : "Todas leídas"));

        layoutActions.setVisibility(items.isEmpty() ? View.GONE : View.VISIBLE);
        tvEmpty.setVisibility(items.isEmpty() ? View.VISIBLE : View.GONE);

        container.removeAllViews();
        float d = getResources().getDisplayMetrics().density;
        int pad = (int) (13 * d);

        for (NotificationCenter.NotifItem item : items) {
            MaterialCardView card = new MaterialCardView(requireContext());
            LinearLayout.LayoutParams lp = new LinearLayout.LayoutParams(
                    LinearLayout.LayoutParams.MATCH_PARENT, LinearLayout.LayoutParams.WRAP_CONTENT);
            lp.bottomMargin = (int) (8 * d);
            card.setLayoutParams(lp);
            card.setRadius(14 * d);
            card.setStrokeWidth((int) d);
            card.setCardBackgroundColor(ContextCompat.getColor(
                    requireContext(), item.read ? R.color.surface_card : R.color.brand_blue_soft));
            card.setStrokeColor(ContextCompat.getColor(
                    requireContext(), item.read ? R.color.border_slate : R.color.brand_blue_border));

            LinearLayout col = new LinearLayout(requireContext());
            col.setOrientation(LinearLayout.VERTICAL);
            col.setPadding(pad, pad, pad, pad);

            LinearLayout topRow = new LinearLayout(requireContext());
            topRow.setOrientation(LinearLayout.HORIZONTAL);
            topRow.setGravity(Gravity.CENTER_VERTICAL);

            TextView pill = new TextView(requireContext());
            pill.setText(item.category);
            pill.setTextSize(10f);
            pill.setTypeface(null, Typeface.BOLD);
            int bgRes = R.drawable.bg_pill_blue;
            int fgRes = R.color.brand_blue_dark;
            if ("SOS".equalsIgnoreCase(item.category)) {
                bgRes = R.drawable.bg_pill_red;
                fgRes = R.color.sos_red_dark;
            } else if ("Mantenimiento".equalsIgnoreCase(item.category)) {
                bgRes = R.drawable.bg_pill_amber;
                fgRes = R.color.warning_amber_dark;
            } else if ("Red".equalsIgnoreCase(item.category)) {
                bgRes = R.drawable.bg_pill_slate;
                fgRes = R.color.ink_secondary;
            }
            pill.setBackgroundResource(bgRes);
            pill.setTextColor(ContextCompat.getColor(requireContext(), fgRes));
            pill.setPadding((int) (8 * d), (int) (3 * d), (int) (8 * d), (int) (3 * d));
            topRow.addView(pill);

            if (!item.read) {
                TextView tvNew = new TextView(requireContext());
                tvNew.setText("• Nueva");
                tvNew.setTextSize(11f);
                tvNew.setTypeface(null, Typeface.BOLD);
                tvNew.setTextColor(ContextCompat.getColor(requireContext(), R.color.brand_blue));
                tvNew.setPadding((int) (8 * d), 0, 0, 0);
                topRow.addView(tvNew);
            }

            View spacer = new View(requireContext());
            spacer.setLayoutParams(new LinearLayout.LayoutParams(0, 1, 1f));
            topRow.addView(spacer);

            TextView tvTime = new TextView(requireContext());
            tvTime.setText(NotificationCenter.formatRelativeTime(item.timestampMs));
            tvTime.setTextSize(11f);
            tvTime.setTextColor(ContextCompat.getColor(requireContext(), R.color.ink_muted));
            topRow.addView(tvTime);

            col.addView(topRow);

            TextView tvTitle = new TextView(requireContext());
            tvTitle.setText(item.title);
            tvTitle.setTextSize(14f);
            tvTitle.setTypeface(null, Typeface.BOLD);
            tvTitle.setTextColor(ContextCompat.getColor(requireContext(), R.color.ink_primary));
            tvTitle.setPadding(0, (int) (6 * d), 0, 0);
            col.addView(tvTitle);

            TextView tvMsg = new TextView(requireContext());
            tvMsg.setText(item.message);
            tvMsg.setTextSize(12f);
            tvMsg.setTextColor(ContextCompat.getColor(requireContext(), R.color.ink_secondary));
            tvMsg.setPadding(0, (int) (2 * d), 0, 0);
            col.addView(tvMsg);

            card.setOnClickListener(v -> {
                NotificationCenter.markRead(requireContext(), user.id, item.id);
                if (listener != null) {
                    listener.onInboxChanged();
                    listener.onNotificationClicked(item);
                }
                dismiss();
            });

            card.addView(col);
            container.addView(card);
        }
    }
}
