package com.autohub.mobile.ui.propietario;

import android.os.Bundle;
import android.view.LayoutInflater;
import android.view.View;
import android.view.ViewGroup;
import android.widget.LinearLayout;
import android.widget.TextView;
import android.widget.Toast;

import androidx.annotation.NonNull;
import androidx.annotation.Nullable;
import androidx.core.content.ContextCompat;
import androidx.fragment.app.Fragment;
import androidx.swiperefreshlayout.widget.SwipeRefreshLayout;

import com.autohub.mobile.R;
import com.autohub.mobile.data.ApiClient;
import com.autohub.mobile.data.UiFormatters;
import com.autohub.mobile.model.Presupuesto;
import com.autohub.mobile.model.ProveedorAsistencia;
import com.autohub.mobile.model.Taller;
import com.autohub.mobile.model.User;
import com.autohub.mobile.model.Vehiculo;
import com.autohub.mobile.ui.common.Refreshable;
import com.google.android.material.button.MaterialButton;
import com.google.android.material.card.MaterialCardView;

import org.json.JSONArray;
import org.json.JSONObject;

import java.util.ArrayList;
import java.util.List;

public class PropietarioPresupuestosFragment extends Fragment implements Refreshable {
    private ApiClient api;
    private User user;
    private SwipeRefreshLayout swipe;
    private LinearLayout container;
    private TextView tvError;

    private List<Presupuesto> presupuestos = new ArrayList<>();
    private List<Vehiculo> vehiculos = new ArrayList<>();
    private List<Taller> talleres = new ArrayList<>();
    private List<ProveedorAsistencia> proveedores = new ArrayList<>();

    @Nullable
    @Override
    public View onCreateView(@NonNull LayoutInflater inflater, @Nullable ViewGroup container, @Nullable Bundle savedInstanceState) {
        return inflater.inflate(R.layout.fragment_list_with_header, container, false);
    }

    @Override
    public void onViewCreated(@NonNull View view, @Nullable Bundle savedInstanceState) {
        super.onViewCreated(view, savedInstanceState);
        api = new ApiClient(requireContext());
        user = api.getSession().getUser();

        swipe = view.findViewById(R.id.swipeListRoot);
        container = view.findViewById(R.id.containerListCards);
        tvError = view.findViewById(R.id.tvListError);

        TextView title = view.findViewById(R.id.tvListHeaderTitle);
        TextView subtitle = view.findViewById(R.id.tvListHeaderSubtitle);
        LinearLayout actions = view.findViewById(R.id.layoutHeaderActions);

        title.setText("Tus presupuestos");
        subtitle.setText("Cotizaciones de talleres para reparaciones y services.");
        actions.setVisibility(View.VISIBLE);

        float d = getResources().getDisplayMetrics().density;
        MaterialButton btnNew = new MaterialButton(requireContext());
        btnNew.setText("+ Pedir presupuesto");
        btnNew.setTextSize(12f);
        LinearLayout.LayoutParams lp1 = new LinearLayout.LayoutParams(0, ViewGroup.LayoutParams.WRAP_CONTENT, 1f);
        lp1.rightMargin = (int) (6 * d);
        btnNew.setLayoutParams(lp1);
        btnNew.setOnClickListener(v ->
                PropietarioDialogs.showRequestQuote(requireContext(), user, vehiculos, talleres, null, this::refreshData));

        MaterialButton btnRate = new MaterialButton(requireContext(), null,
                com.google.android.material.R.attr.materialButtonOutlinedStyle);
        btnRate.setText("⭐ Calificar");
        btnRate.setTextSize(12f);
        LinearLayout.LayoutParams lp2 = new LinearLayout.LayoutParams(
                ViewGroup.LayoutParams.WRAP_CONTENT, ViewGroup.LayoutParams.WRAP_CONTENT);
        btnRate.setLayoutParams(lp2);
        btnRate.setOnClickListener(v ->
                PropietarioDialogs.showRateService(requireContext(), user, talleres, proveedores, this::refreshData));

        actions.addView(btnNew);
        actions.addView(btnRate);

        swipe.setOnRefreshListener(this::refreshData);
        refreshData();
    }

    @Override
    public void refreshData() {
        if (!isAdded() || user == null) return;
        swipe.setRefreshing(true);
        tvError.setVisibility(View.GONE);

        api.getPresupuestos(null, user.id, new ApiClient.Callback<JSONArray>() {
            @Override
            public void onSuccess(JSONArray data) {
                if (!isAdded()) return;
                swipe.setRefreshing(false);
                presupuestos = Presupuesto.listFromJson(data);
                render();
            }

            @Override
            public void onError(String message) {
                if (!isAdded()) return;
                swipe.setRefreshing(false);
                tvError.setVisibility(View.VISIBLE);
                tvError.setText(message);
            }
        });

        api.getVehiculos(user.id, new ApiClient.Callback<JSONArray>() {
            @Override public void onSuccess(JSONArray data) { if (isAdded()) vehiculos = Vehiculo.listFromJson(data); }
            @Override public void onError(String message) {}
        });
        api.getTalleres("aprobado", new ApiClient.Callback<JSONArray>() {
            @Override public void onSuccess(JSONArray data) { if (isAdded()) talleres = Taller.listFromJson(data); }
            @Override public void onError(String message) {}
        });
        api.getProveedores(new ApiClient.Callback<JSONArray>() {
            @Override public void onSuccess(JSONArray data) { if (isAdded()) proveedores = ProveedorAsistencia.listFromJson(data); }
            @Override public void onError(String message) {}
        });
    }

    private void render() {
        container.removeAllViews();
        if (presupuestos.isEmpty()) {
            TextView empty = new TextView(requireContext());
            empty.setText("Todavía no solicitaste presupuestos.");
            empty.setTextColor(ContextCompat.getColor(requireContext(), R.color.ink_muted));
            empty.setPadding(8, 24, 8, 24);
            container.addView(empty);
            return;
        }

        float d = getResources().getDisplayMetrics().density;
        int pad = (int) (14 * d);
        int gap = (int) (10 * d);

        for (Presupuesto p : presupuestos) {
            MaterialCardView card = new MaterialCardView(requireContext());
            LinearLayout.LayoutParams lp = new LinearLayout.LayoutParams(
                    ViewGroup.LayoutParams.MATCH_PARENT, ViewGroup.LayoutParams.WRAP_CONTENT);
            lp.bottomMargin = gap;
            card.setLayoutParams(lp);
            card.setRadius(14 * d);
            card.setStrokeWidth((int) d);
            card.setStrokeColor(ContextCompat.getColor(requireContext(), R.color.border_slate));
            card.setCardBackgroundColor(ContextCompat.getColor(requireContext(), R.color.surface_card));

            LinearLayout col = new LinearLayout(requireContext());
            col.setOrientation(LinearLayout.VERTICAL);
            col.setPadding(pad, pad, pad, pad);

            LinearLayout top = new LinearLayout(requireContext());
            top.setOrientation(LinearLayout.HORIZONTAL);
            TextView tvTaller = new TextView(requireContext());
            tvTaller.setText(p.tallerNombre);
            tvTaller.setTextSize(15f);
            tvTaller.setTypeface(null, android.graphics.Typeface.BOLD);
            tvTaller.setTextColor(ContextCompat.getColor(requireContext(), R.color.ink_primary));
            tvTaller.setLayoutParams(new LinearLayout.LayoutParams(0, ViewGroup.LayoutParams.WRAP_CONTENT, 1f));

            TextView tvEstado = new TextView(requireContext());
            tvEstado.setText(p.estado.toUpperCase());
            tvEstado.setTextSize(11f);
            tvEstado.setTypeface(null, android.graphics.Typeface.BOLD);
            int colorRes = "cotizado".equals(p.estado) ? R.color.warning_amber_dark
                    : "aceptado".equals(p.estado) ? R.color.success_emerald
                    : "rechazado".equals(p.estado) ? R.color.sos_red
                    : R.color.ink_muted;
            tvEstado.setTextColor(ContextCompat.getColor(requireContext(), colorRes));

            top.addView(tvTaller);
            top.addView(tvEstado);
            col.addView(top);

            TextView tvVeh = new TextView(requireContext());
            tvVeh.setText(p.vehiculoInfo + " • " + p.fechaSolicitud);
            tvVeh.setTextSize(12f);
            tvVeh.setTextColor(ContextCompat.getColor(requireContext(), R.color.ink_muted));
            col.addView(tvVeh);

            TextView tvDesc = new TextView(requireContext());
            tvDesc.setText(p.descripcionProblema);
            tvDesc.setTextSize(13f);
            tvDesc.setTextColor(ContextCompat.getColor(requireContext(), R.color.ink_secondary));
            tvDesc.setPadding(0, (int) (6 * d), 0, 0);
            col.addView(tvDesc);

            if (p.detalleItems != null && !p.detalleItems.isEmpty()) {
                TextView tvDet = new TextView(requireContext());
                tvDet.setText("Detalle del taller:\n" + p.detalleItems);
                tvDet.setTextSize(12f);
                tvDet.setBackgroundColor(ContextCompat.getColor(requireContext(), R.color.surface_bg));
                tvDet.setTextColor(ContextCompat.getColor(requireContext(), R.color.ink_primary));
                tvDet.setPadding((int) (10 * d), (int) (8 * d), (int) (10 * d), (int) (8 * d));
                LinearLayout.LayoutParams dlp = new LinearLayout.LayoutParams(
                        ViewGroup.LayoutParams.MATCH_PARENT, ViewGroup.LayoutParams.WRAP_CONTENT);
                dlp.topMargin = (int) (8 * d);
                tvDet.setLayoutParams(dlp);
                col.addView(tvDet);
            }

            if (p.montoEstimado > 0) {
                TextView tvMonto = new TextView(requireContext());
                tvMonto.setText("Cotización: " + UiFormatters.formatCurrency(p.montoEstimado));
                tvMonto.setTextSize(16f);
                tvMonto.setTypeface(null, android.graphics.Typeface.BOLD);
                tvMonto.setTextColor(ContextCompat.getColor(requireContext(), R.color.ink_primary));
                tvMonto.setPadding(0, (int) (8 * d), 0, 0);
                col.addView(tvMonto);
            }

            if ("cotizado".equals(p.estado)) {
                LinearLayout row = new LinearLayout(requireContext());
                row.setOrientation(LinearLayout.HORIZONTAL);
                row.setPadding(0, (int) (10 * d), 0, 0);

                MaterialButton btnAccept = new MaterialButton(requireContext());
                btnAccept.setText("Aceptar");
                btnAccept.setTextSize(12f);
                btnAccept.setBackgroundTintList(ContextCompat.getColorStateList(requireContext(), R.color.success_emerald));
                LinearLayout.LayoutParams alp = new LinearLayout.LayoutParams(0, ViewGroup.LayoutParams.WRAP_CONTENT, 1f);
                alp.rightMargin = (int) (6 * d);
                btnAccept.setLayoutParams(alp);
                btnAccept.setOnClickListener(v -> updateEstado(p.id, "aceptado"));

                MaterialButton btnReject = new MaterialButton(requireContext(), null,
                        com.google.android.material.R.attr.materialButtonOutlinedStyle);
                btnReject.setText("Rechazar");
                btnReject.setTextSize(12f);
                LinearLayout.LayoutParams rlp = new LinearLayout.LayoutParams(0, ViewGroup.LayoutParams.WRAP_CONTENT, 1f);
                rlp.leftMargin = (int) (6 * d);
                btnReject.setLayoutParams(rlp);
                btnReject.setOnClickListener(v -> updateEstado(p.id, "rechazado"));

                row.addView(btnAccept);
                row.addView(btnReject);
                col.addView(row);
            }

            card.addView(col);
            container.addView(card);
        }
    }

    private void updateEstado(int id, String estado) {
        JSONObject body = new JSONObject();
        try { body.put("estado", estado); } catch (Exception ignored) {}
        api.updatePresupuesto(id, body, new ApiClient.Callback<JSONObject>() {
            @Override
            public void onSuccess(JSONObject data) {
                if (!isAdded()) return;
                Toast.makeText(requireContext(), "Presupuesto " + estado, Toast.LENGTH_SHORT).show();
                refreshData();
            }

            @Override
            public void onError(String message) {
                if (!isAdded()) return;
                Toast.makeText(requireContext(), message, Toast.LENGTH_SHORT).show();
            }
        });
    }
}
