package com.autohub.mobile.ui.superadmin;

import android.os.Bundle;
import android.view.LayoutInflater;
import android.view.View;
import android.view.ViewGroup;
import android.widget.LinearLayout;
import android.widget.TextView;

import androidx.annotation.NonNull;
import androidx.annotation.Nullable;
import androidx.core.content.ContextCompat;
import androidx.fragment.app.Fragment;
import androidx.swiperefreshlayout.widget.SwipeRefreshLayout;

import com.autohub.mobile.R;
import com.autohub.mobile.data.ApiClient;
import com.autohub.mobile.model.DashboardStats;
import com.autohub.mobile.model.User;
import com.autohub.mobile.ui.common.Refreshable;
import com.google.android.material.card.MaterialCardView;

import org.json.JSONObject;

public class SuperAdminResumenFragment extends Fragment implements Refreshable {
    private ApiClient api;
    private SwipeRefreshLayout swipe;
    private LinearLayout container;

    @Nullable
    @Override
    public View onCreateView(@NonNull LayoutInflater inflater, @Nullable ViewGroup container, @Nullable Bundle savedInstanceState) {
        return inflater.inflate(R.layout.fragment_list_with_header, container, false);
    }

    @Override
    public void onViewCreated(@NonNull View view, @Nullable Bundle savedInstanceState) {
        super.onViewCreated(view, savedInstanceState);
        api = new ApiClient(requireContext());
        User u = api.getSession().getUser();

        swipe = view.findViewById(R.id.swipeListRoot);
        container = view.findViewById(R.id.containerListCards);
        ((TextView) view.findViewById(R.id.tvListHeaderTitle)).setText(u != null ? u.nombreCompleto : "Supervisión AutoHub");
        ((TextView) view.findViewById(R.id.tvListHeaderSubtitle)).setText("Métricas operativas globales, red de talleres y auditoría.");

        swipe.setOnRefreshListener(this::refreshData);
        refreshData();
    }

    @Override
    public void refreshData() {
        if (!isAdded()) return;
        swipe.setRefreshing(true);
        api.getStats(new ApiClient.Callback<JSONObject>() {
            @Override
            public void onSuccess(JSONObject data) {
                if (!isAdded()) return;
                swipe.setRefreshing(false);
                renderStats(DashboardStats.fromJson(data));
            }

            @Override
            public void onError(String message) {
                if (!isAdded()) return;
                swipe.setRefreshing(false);
            }
        });
    }

    private void renderStats(DashboardStats s) {
        container.removeAllViews();
        addKpi("Vehículos activos", String.valueOf(s.totalVehiculos), "Trazabilidad digital online", R.color.brand_blue);
        addKpi("Red de talleres", String.valueOf(s.totalTalleres), s.talleresPendientes + " pendiente(s) de aprobación", R.color.indigo_600);
        addKpi("Órdenes de trabajo", String.valueOf(s.totalOrdenes), s.ordenesActivas + " en reparación actualmente", R.color.brand_blue_dark);
        addKpi("Auxilios SOS totales", String.valueOf(s.totalAsistencias), s.asistenciasActivas + " emergencia(s) en curso", R.color.sos_red);
        addKpi("Usuarios e inventario", s.totalUsuarios + " usuarios", s.totalRepuestos + " repuestos (" + s.repuestosBajoStock + " bajo stock)", R.color.success_emerald);
    }

    private void addKpi(String title, String value, String sub, int colorRes) {
        float d = getResources().getDisplayMetrics().density;
        MaterialCardView card = new MaterialCardView(requireContext());
        LinearLayout.LayoutParams lp = new LinearLayout.LayoutParams(
                ViewGroup.LayoutParams.MATCH_PARENT, ViewGroup.LayoutParams.WRAP_CONTENT);
        lp.bottomMargin = (int) (10 * d);
        card.setLayoutParams(lp);
        card.setRadius(14 * d);
        card.setStrokeWidth((int) d);
        card.setStrokeColor(ContextCompat.getColor(requireContext(), R.color.border_slate));
        card.setCardBackgroundColor(ContextCompat.getColor(requireContext(), R.color.surface_card));

        LinearLayout col = new LinearLayout(requireContext());
        col.setOrientation(LinearLayout.VERTICAL);
        int pad = (int) (16 * d);
        col.setPadding(pad, pad, pad, pad);

        TextView tvT = new TextView(requireContext());
        tvT.setText(title.toUpperCase());
        tvT.setTextSize(11f);
        tvT.setTypeface(null, android.graphics.Typeface.BOLD);
        tvT.setTextColor(ContextCompat.getColor(requireContext(), R.color.ink_muted));

        TextView tvV = new TextView(requireContext());
        tvV.setText(value);
        tvV.setTextSize(26f);
        tvV.setTypeface(null, android.graphics.Typeface.BOLD);
        tvV.setTextColor(ContextCompat.getColor(requireContext(), colorRes));

        TextView tvS = new TextView(requireContext());
        tvS.setText(sub);
        tvS.setTextSize(12f);
        tvS.setTextColor(ContextCompat.getColor(requireContext(), R.color.ink_secondary));

        col.addView(tvT);
        col.addView(tvV);
        col.addView(tvS);
        card.addView(col);
        container.addView(card);
    }
}
