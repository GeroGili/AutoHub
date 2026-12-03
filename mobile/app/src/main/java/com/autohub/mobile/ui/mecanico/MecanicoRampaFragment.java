package com.autohub.mobile.ui.mecanico;

import android.os.Bundle;
import android.view.LayoutInflater;
import android.view.View;
import android.view.ViewGroup;
import android.widget.ArrayAdapter;
import android.widget.EditText;
import android.widget.LinearLayout;
import android.widget.Spinner;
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
import com.autohub.mobile.model.InventarioItem;
import com.autohub.mobile.model.OrdenTrabajo;
import com.autohub.mobile.model.User;
import com.autohub.mobile.ui.common.Refreshable;
import com.autohub.mobile.ui.taller.AdminOrdenesFragment;
import com.google.android.material.button.MaterialButton;
import com.google.android.material.card.MaterialCardView;
import com.google.android.material.dialog.MaterialAlertDialogBuilder;

import org.json.JSONArray;
import org.json.JSONObject;

import java.util.ArrayList;
import java.util.List;

public class MecanicoRampaFragment extends Fragment implements Refreshable {
    private ApiClient api;
    private User user;
    private int tallerId;
    private SwipeRefreshLayout swipe;
    private LinearLayout container;

    private List<OrdenTrabajo> ordenes = new ArrayList<>();
    private List<InventarioItem> inventario = new ArrayList<>();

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
        tallerId = (user != null && user.tallerId != null) ? user.tallerId : 1;

        swipe = view.findViewById(R.id.swipeListRoot);
        container = view.findViewById(R.id.containerListCards);
        ((TextView) view.findViewById(R.id.tvListHeaderTitle)).setText("Puesto en rampa");
        ((TextView) view.findViewById(R.id.tvListHeaderSubtitle)).setText("Tocá una orden para cargar diagnóstico, estado e imputar repuestos.");

        swipe.setOnRefreshListener(this::refreshData);
        refreshData();
    }

    @Override
    public void refreshData() {
        if (!isAdded()) return;
        swipe.setRefreshing(true);

        api.getOrdenes(tallerId, null, new ApiClient.Callback<JSONArray>() {
            @Override
            public void onSuccess(JSONArray data) {
                if (!isAdded()) return;
                swipe.setRefreshing(false);
                ordenes = OrdenTrabajo.listFromJson(data);
                render();
            }

            @Override
            public void onError(String message) {
                if (!isAdded()) return;
                swipe.setRefreshing(false);
            }
        });

        api.getInventario(tallerId, new ApiClient.Callback<JSONArray>() {
            @Override
            public void onSuccess(JSONArray data) {
                if (isAdded()) inventario = InventarioItem.listFromJson(data);
            }
            @Override public void onError(String message) {}
        });
    }

    private void render() {
        container.removeAllViews();
        if (ordenes.isEmpty()) {
            TextView empty = new TextView(requireContext());
            empty.setText("No hay órdenes asignadas en el taller.");
            empty.setTextColor(ContextCompat.getColor(requireContext(), R.color.ink_muted));
            empty.setPadding(8, 24, 8, 24);
            container.addView(empty);
            return;
        }

        float d = getResources().getDisplayMetrics().density;
        int pad = (int) (14 * d);
        int gap = (int) (10 * d);

        for (OrdenTrabajo o : ordenes) {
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
            TextView tvNum = new TextView(requireContext());
            tvNum.setText(o.numeroOrden);
            tvNum.setTextSize(12f);
            tvNum.setTypeface(null, android.graphics.Typeface.BOLD);
            tvNum.setTextColor(ContextCompat.getColor(requireContext(), R.color.white));
            tvNum.setBackgroundResource(R.drawable.bg_plate_dark);
            tvNum.setPadding((int) (8 * d), (int) (3 * d), (int) (8 * d), (int) (3 * d));

            TextView tvEst = new TextView(requireContext());
            tvEst.setText(o.estado);
            tvEst.setTextSize(11f);
            tvEst.setTypeface(null, android.graphics.Typeface.BOLD);
            tvEst.setTextColor(ContextCompat.getColor(requireContext(), R.color.brand_blue));
            tvEst.setGravity(android.view.Gravity.END);
            tvEst.setLayoutParams(new LinearLayout.LayoutParams(0, ViewGroup.LayoutParams.WRAP_CONTENT, 1f));

            top.addView(tvNum);
            top.addView(tvEst);
            col.addView(top);

            TextView tvVeh = new TextView(requireContext());
            tvVeh.setText(o.vehiculoInfo);
            tvVeh.setTextSize(15f);
            tvVeh.setTypeface(null, android.graphics.Typeface.BOLD);
            tvVeh.setTextColor(ContextCompat.getColor(requireContext(), R.color.ink_primary));
            tvVeh.setPadding(0, (int) (6 * d), 0, 0);
            col.addView(tvVeh);

            TextView tvProb = new TextView(requireContext());
            tvProb.setText("Síntoma: " + o.descripcionProblema + "\nMecánico: " + o.mecanicoNombre);
            tvProb.setTextSize(12f);
            tvProb.setTextColor(ContextCompat.getColor(requireContext(), R.color.ink_secondary));
            tvProb.setPadding(0, (int) (4 * d), 0, 0);
            col.addView(tvProb);

            MaterialButton btnFicha = new MaterialButton(requireContext());
            btnFicha.setText("Abrir ficha técnica →");
            btnFicha.setTextSize(12f);
            LinearLayout.LayoutParams bp = new LinearLayout.LayoutParams(
                    ViewGroup.LayoutParams.MATCH_PARENT, ViewGroup.LayoutParams.WRAP_CONTENT);
            bp.topMargin = (int) (8 * d);
            btnFicha.setLayoutParams(bp);
            btnFicha.setOnClickListener(v -> showRampDialog(o));
            col.addView(btnFicha);

            card.addView(col);
            container.addView(card);
        }
    }

    private void showRampDialog(OrdenTrabajo o) {
        float d = getResources().getDisplayMetrics().density;
        LinearLayout form = new LinearLayout(requireContext());
        form.setOrientation(LinearLayout.VERTICAL);
        form.setPadding((int) (20 * d), (int) (8 * d), (int) (20 * d), (int) (8 * d));

        TextView tvProb = new TextView(requireContext());
        tvProb.setText("Queja del cliente: " + o.descripcionProblema);
        tvProb.setTextSize(12f);
        tvProb.setTextColor(ContextCompat.getColor(requireContext(), R.color.ink_secondary));
        form.addView(tvProb);

        Spinner spEstado = new Spinner(requireContext());
        spEstado.setAdapter(new ArrayAdapter<>(requireContext(), android.R.layout.simple_spinner_dropdown_item,
                AdminOrdenesFragment.ESTADOS_ORDEN));
        for (int i = 0; i < AdminOrdenesFragment.ESTADOS_ORDEN.length; i++) {
            if (AdminOrdenesFragment.ESTADOS_ORDEN[i].equals(o.estado)) {
                spEstado.setSelection(i);
                break;
            }
        }
        form.addView(label("Estado de la reparación"));
        form.addView(spEstado);

        EditText etDiag = new EditText(requireContext());
        etDiag.setHint("Diagnóstico técnico y tareas realizadas");
        etDiag.setMinLines(3);
        etDiag.setText(o.diagnostico);
        form.addView(label("Diagnóstico técnico"));
        form.addView(etDiag);

        EditText etRepuestos = new EditText(requireContext());
        etRepuestos.setHint("Repuestos / materiales imputados");
        etRepuestos.setText(o.repuestosUsados);
        form.addView(label("Repuestos usados"));
        form.addView(etRepuestos);

        if (!inventario.isEmpty()) {
            form.addView(label("Imputar desde inventario (-1 stock):"));
            int limit = Math.min(4, inventario.size());
            for (int i = 0; i < limit; i++) {
                InventarioItem item = inventario.get(i);
                MaterialButton btnUse = new MaterialButton(requireContext(), null,
                        com.google.android.material.R.attr.materialButtonOutlinedStyle);
                btnUse.setText("+ " + item.nombre + " (Stock: " + item.stockActual + " • " + UiFormatters.formatCurrency(item.precioUnitario) + ")");
                btnUse.setTextSize(11f);
                btnUse.setOnClickListener(v -> {
                    if (item.stockActual <= 0) {
                        Toast.makeText(requireContext(), "Sin stock disponible", Toast.LENGTH_SHORT).show();
                        return;
                    }
                    JSONObject invBody = new JSONObject();
                    try { invBody.put("stock_actual", item.stockActual - 1); } catch (Exception ignored) {}
                    api.updateInventario(item.id, invBody, new ApiClient.Callback<JSONObject>() {
                        @Override
                        public void onSuccess(JSONObject data) {
                            item.stockActual = item.stockActual - 1;
                            btnUse.setText("+ " + item.nombre + " (Stock: " + item.stockActual + ")");
                            String prev = etRepuestos.getText().toString().trim();
                            etRepuestos.setText(prev.isEmpty() ? item.nombre : prev + ", " + item.nombre);
                        }

                        @Override
                        public void onError(String message) {
                            Toast.makeText(requireContext(), message, Toast.LENGTH_SHORT).show();
                        }
                    });
                });
                form.addView(btnUse);
            }
        }

        android.widget.ScrollView sv = new android.widget.ScrollView(requireContext());
        sv.addView(form);

        new MaterialAlertDialogBuilder(requireContext())
                .setTitle(o.numeroOrden + " • " + o.vehiculoInfo)
                .setView(sv)
                .setNegativeButton("Cancelar", null)
                .setPositiveButton("Guardar ficha", (dlg, w) -> {
                    JSONObject body = new JSONObject();
                    try {
                        body.put("estado", AdminOrdenesFragment.ESTADOS_ORDEN[spEstado.getSelectedItemPosition()]);
                        body.put("diagnostico", etDiag.getText().toString().trim());
                        body.put("repuestos_usados", etRepuestos.getText().toString().trim());
                    } catch (Exception ignored) {}

                    api.updateOrden(o.id, body, new ApiClient.Callback<JSONObject>() {
                        @Override
                        public void onSuccess(JSONObject data) {
                            if (!isAdded()) return;
                            Toast.makeText(requireContext(), "Orden actualizada", Toast.LENGTH_SHORT).show();
                            refreshData();
                        }

                        @Override
                        public void onError(String message) {
                            if (!isAdded()) return;
                            Toast.makeText(requireContext(), message, Toast.LENGTH_SHORT).show();
                        }
                    });
                })
                .show();
    }

    private TextView label(String txt) {
        TextView tv = new TextView(requireContext());
        tv.setText(txt);
        tv.setTextSize(12f);
        tv.setTypeface(null, android.graphics.Typeface.BOLD);
        tv.setPadding(0, 14, 0, 4);
        return tv;
    }
}
