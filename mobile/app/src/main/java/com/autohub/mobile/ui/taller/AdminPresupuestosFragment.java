package com.autohub.mobile.ui.taller;

import android.os.Bundle;
import android.text.InputType;
import android.view.LayoutInflater;
import android.view.View;
import android.view.ViewGroup;
import android.widget.EditText;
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
import com.autohub.mobile.model.User;
import com.autohub.mobile.ui.common.Refreshable;
import com.google.android.material.button.MaterialButton;
import com.google.android.material.card.MaterialCardView;
import com.google.android.material.dialog.MaterialAlertDialogBuilder;

import org.json.JSONArray;
import org.json.JSONObject;

import java.util.ArrayList;
import java.util.List;

public class AdminPresupuestosFragment extends Fragment implements Refreshable {
    private ApiClient api;
    private int tallerId;
    private SwipeRefreshLayout swipe;
    private LinearLayout container;
    private List<Presupuesto> list = new ArrayList<>();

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
        tallerId = (u != null && u.tallerId != null) ? u.tallerId : 1;

        swipe = view.findViewById(R.id.swipeListRoot);
        container = view.findViewById(R.id.containerListCards);
        ((TextView) view.findViewById(R.id.tvListHeaderTitle)).setText("Presupuestos solicitados");
        ((TextView) view.findViewById(R.id.tvListHeaderSubtitle)).setText("Cotizá pedidos de clientes con detalle de mano de obra y repuestos.");

        swipe.setOnRefreshListener(this::refreshData);
        refreshData();
    }

    @Override
    public void refreshData() {
        if (!isAdded()) return;
        swipe.setRefreshing(true);
        api.getPresupuestos(tallerId, null, new ApiClient.Callback<JSONArray>() {
            @Override
            public void onSuccess(JSONArray data) {
                if (!isAdded()) return;
                swipe.setRefreshing(false);
                list = Presupuesto.listFromJson(data);
                render();
            }

            @Override
            public void onError(String message) {
                if (!isAdded()) return;
                swipe.setRefreshing(false);
            }
        });
    }

    private void render() {
        container.removeAllViews();
        if (list.isEmpty()) {
            TextView empty = new TextView(requireContext());
            empty.setText("No hay solicitudes de presupuesto para este taller.");
            empty.setTextColor(ContextCompat.getColor(requireContext(), R.color.ink_muted));
            empty.setPadding(8, 24, 8, 24);
            container.addView(empty);
            return;
        }

        float d = getResources().getDisplayMetrics().density;
        int pad = (int) (14 * d);
        int gap = (int) (10 * d);

        for (Presupuesto p : list) {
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

            TextView tvTop = new TextView(requireContext());
            tvTop.setText(p.propietarioNombre + " • " + p.estado.toUpperCase());
            tvTop.setTextSize(14f);
            tvTop.setTypeface(null, android.graphics.Typeface.BOLD);
            tvTop.setTextColor(ContextCompat.getColor(requireContext(), R.color.ink_primary));
            col.addView(tvTop);

            TextView tvVeh = new TextView(requireContext());
            tvVeh.setText(p.vehiculoInfo + " • " + p.fechaSolicitud);
            tvVeh.setTextSize(12f);
            tvVeh.setTextColor(ContextCompat.getColor(requireContext(), R.color.ink_muted));
            col.addView(tvVeh);

            TextView tvProb = new TextView(requireContext());
            tvProb.setText(p.descripcionProblema);
            tvProb.setTextSize(13f);
            tvProb.setTextColor(ContextCompat.getColor(requireContext(), R.color.ink_secondary));
            tvProb.setPadding(0, (int) (6 * d), 0, 0);
            col.addView(tvProb);

            if (p.montoEstimado > 0) {
                TextView tvMonto = new TextView(requireContext());
                tvMonto.setText("Monto enviado: " + UiFormatters.formatCurrency(p.montoEstimado)
                        + (p.detalleItems != null && !p.detalleItems.isEmpty() ? "\n" + p.detalleItems : ""));
                tvMonto.setTextSize(12f);
                tvMonto.setTextColor(ContextCompat.getColor(requireContext(), R.color.success_emerald));
                tvMonto.setPadding(0, (int) (6 * d), 0, 0);
                col.addView(tvMonto);
            }

            if ("pendiente".equals(p.estado) || "cotizado".equals(p.estado)) {
                MaterialButton btnCotizar = new MaterialButton(requireContext());
                btnCotizar.setText("pendiente".equals(p.estado) ? "Cotizar ahora" : "Actualizar cotización");
                btnCotizar.setTextSize(12f);
                LinearLayout.LayoutParams bp = new LinearLayout.LayoutParams(
                        ViewGroup.LayoutParams.WRAP_CONTENT, ViewGroup.LayoutParams.WRAP_CONTENT);
                bp.topMargin = (int) (10 * d);
                btnCotizar.setLayoutParams(bp);
                btnCotizar.setOnClickListener(v -> showQuoteDialog(p));
                col.addView(btnCotizar);
            }

            card.addView(col);
            container.addView(card);
        }
    }

    private void showQuoteDialog(Presupuesto p) {
        float d = getResources().getDisplayMetrics().density;
        LinearLayout form = new LinearLayout(requireContext());
        form.setOrientation(LinearLayout.VERTICAL);
        form.setPadding((int) (20 * d), (int) (8 * d), (int) (20 * d), (int) (8 * d));

        EditText etMonto = new EditText(requireContext());
        etMonto.setHint("Monto estimado ($ ARS)");
        etMonto.setInputType(InputType.TYPE_CLASS_NUMBER | InputType.TYPE_NUMBER_FLAG_DECIMAL);
        if (p.montoEstimado > 0) etMonto.setText(String.valueOf((long) p.montoEstimado));

        EditText etDetalle = new EditText(requireContext());
        etDetalle.setHint("Detalle de ítems (repuestos, mano de obra, plazo)");
        etDetalle.setMinLines(3);
        if (p.detalleItems != null) etDetalle.setText(p.detalleItems);

        form.addView(etMonto);
        form.addView(etDetalle);

        androidx.appcompat.app.AlertDialog dialog = new MaterialAlertDialogBuilder(requireContext())
                .setTitle("Cotizar a " + p.propietarioNombre)
                .setMessage(p.vehiculoInfo)
                .setView(form)
                .setNegativeButton("Cancelar", null)
                .setPositiveButton("Enviar cotización", null)
                .create();

        dialog.setOnShowListener(dlg -> dialog.getButton(androidx.appcompat.app.AlertDialog.BUTTON_POSITIVE).setOnClickListener(btn -> {
            double monto = UiFormatters.parseDouble(etMonto.getText().toString(), -1);
            if (monto <= 0) {
                Toast.makeText(requireContext(), "Ingresá un monto válido mayor a 0", Toast.LENGTH_SHORT).show();
                return;
            }
            JSONObject body = new JSONObject();
            try {
                body.put("monto_estimado", monto);
                body.put("detalle_items", etDetalle.getText().toString().trim());
                body.put("estado", "cotizado");
            } catch (Exception ignored) {}

            btn.setEnabled(false);
            api.updatePresupuesto(p.id, body, new ApiClient.Callback<JSONObject>() {
                @Override
                public void onSuccess(JSONObject data) {
                    if (!isAdded()) return;
                    dialog.dismiss();
                    Toast.makeText(requireContext(), "Cotización enviada", Toast.LENGTH_SHORT).show();
                    refreshData();
                }

                @Override
                public void onError(String message) {
                    if (!isAdded()) return;
                    btn.setEnabled(true);
                    Toast.makeText(requireContext(), message, Toast.LENGTH_SHORT).show();
                }
            });
        }));
        dialog.show();
    }
}
