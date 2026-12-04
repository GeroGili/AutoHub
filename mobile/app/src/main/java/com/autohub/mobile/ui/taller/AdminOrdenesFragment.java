package com.autohub.mobile.ui.taller;

import android.app.DatePickerDialog;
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
import com.autohub.mobile.model.Presupuesto;
import com.autohub.mobile.model.Taller;
import com.autohub.mobile.model.User;
import com.autohub.mobile.model.Vehiculo;
import com.autohub.mobile.ui.common.HistorialBottomSheet;
import com.autohub.mobile.ui.common.Refreshable;
import com.google.android.material.button.MaterialButton;
import com.google.android.material.card.MaterialCardView;
import com.google.android.material.dialog.MaterialAlertDialogBuilder;

import org.json.JSONArray;
import org.json.JSONObject;

import java.text.SimpleDateFormat;
import java.util.ArrayList;
import java.util.Calendar;
import java.util.List;
import java.util.Locale;

public class AdminOrdenesFragment extends Fragment implements Refreshable {
    public static final String[] ESTADOS_ORDEN = {
            "Ingresado", "En Diagnostico", "En Reparacion", "Esperando Repuestos", "Finalizado", "Entregado"
    };

    private ApiClient api;
    private User user;
    private int tallerId;

    private SwipeRefreshLayout swipe;
    private TextView tvTitle;
    private TextView tvSubtitle;
    private LinearLayout container;

    private List<OrdenTrabajo> ordenes = new ArrayList<>();
    private List<Vehiculo> vehiculos = new ArrayList<>();
    private List<User> mecanicos = new ArrayList<>();
    private Taller tallerActual;
    private int pendingQuotesCount = 0;
    private int criticalStockCount = 0;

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
        tvTitle = view.findViewById(R.id.tvListHeaderTitle);
        tvSubtitle = view.findViewById(R.id.tvListHeaderSubtitle);
        container = view.findViewById(R.id.containerListCards);
        LinearLayout actions = view.findViewById(R.id.layoutHeaderActions);

        tvTitle.setText("Órdenes de trabajo");
        tvSubtitle.setText("Gestión de rampa, estados y seguimiento de vehículos.");
        actions.setVisibility(View.VISIBLE);

        MaterialButton btnNew = new MaterialButton(requireContext());
        btnNew.setText("+ Nueva orden de trabajo");
        btnNew.setTextSize(12f);
        btnNew.setOnClickListener(v -> showNewOrdenDialog());
        actions.addView(btnNew);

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
                updateSummarySubtitle();
                render();
            }

            @Override
            public void onError(String message) {
                if (!isAdded()) return;
                swipe.setRefreshing(false);
            }
        });

        api.getVehiculos(null, new ApiClient.Callback<JSONArray>() {
            @Override public void onSuccess(JSONArray data) { if (isAdded()) vehiculos = Vehiculo.listFromJson(data); }
            @Override public void onError(String message) {}
        });

        api.getUsers("mecanico", tallerId, new ApiClient.Callback<JSONArray>() {
            @Override
            public void onSuccess(JSONArray data) {
                if (!isAdded()) return;
                mecanicos.clear();
                for (int i = 0; i < data.length(); i++) {
                    User u = User.fromJson(data.optJSONObject(i));
                    if (u != null) mecanicos.add(u);
                }
            }
            @Override public void onError(String message) {}
        });

        api.getTalleres(null, new ApiClient.Callback<JSONArray>() {
            @Override
            public void onSuccess(JSONArray data) {
                if (!isAdded()) return;
                List<Taller> list = Taller.listFromJson(data);
                for (Taller t : list) {
                    if (t.id == tallerId) {
                        tallerActual = t;
                        tvTitle.setText(t.nombre);
                        break;
                    }
                }
            }
            @Override public void onError(String message) {}
        });

        api.getPresupuestos(tallerId, null, new ApiClient.Callback<JSONArray>() {
            @Override
            public void onSuccess(JSONArray data) {
                if (!isAdded()) return;
                int pending = 0;
                for (Presupuesto p : Presupuesto.listFromJson(data)) {
                    if ("pendiente".equals(p.estado)) pending++;
                }
                pendingQuotesCount = pending;
                updateSummarySubtitle();
            }
            @Override public void onError(String message) {}
        });

        api.getInventario(tallerId, new ApiClient.Callback<JSONArray>() {
            @Override
            public void onSuccess(JSONArray invData) {
                if (!isAdded()) return;
                int crit = 0;
                for (InventarioItem it : InventarioItem.listFromJson(invData)) {
                    if (it.stockActual <= it.stockMinimo) crit++;
                }
                criticalStockCount = crit;
                updateSummarySubtitle();
            }
            @Override public void onError(String message) {}
        });
    }

    private void updateSummarySubtitle() {
        int activas = 0;
        for (OrdenTrabajo o : ordenes) {
            if (!"Finalizado".equals(o.estado) && !"Entregado".equals(o.estado)) activas++;
        }
        tvSubtitle.setText("Activas: " + activas + " • Presup. pendientes: " + pendingQuotesCount + " • Stock crítico: " + criticalStockCount);
    }

    private void render() {
        container.removeAllViews();
        if (ordenes.isEmpty()) {
            TextView empty = new TextView(requireContext());
            empty.setText("No hay órdenes de trabajo cargadas en este taller.");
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
            int estColor = ("Finalizado".equals(o.estado) || "Entregado".equals(o.estado))
                    ? R.color.success_emerald : R.color.brand_blue;
            tvEst.setTextColor(ContextCompat.getColor(requireContext(), estColor));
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

            TextView tvMeta = new TextView(requireContext());
            tvMeta.setText("Cliente: " + o.propietarioNombre + " • Mecánico: " + o.mecanicoNombre
                    + "\nProblema: " + o.descripcionProblema
                    + (o.diagnostico != null && !o.diagnostico.isEmpty() ? "\nDiagnóstico: " + o.diagnostico : "")
                    + (o.costoTotal > 0 ? "\nTotal: " + UiFormatters.formatCurrency(o.costoTotal) : ""));
            tvMeta.setTextSize(12f);
            tvMeta.setTextColor(ContextCompat.getColor(requireContext(), R.color.ink_secondary));
            tvMeta.setPadding(0, (int) (4 * d), 0, 0);
            col.addView(tvMeta);

            LinearLayout actions = new LinearLayout(requireContext());
            actions.setOrientation(LinearLayout.HORIZONTAL);
            actions.setPadding(0, (int) (10 * d), 0, 0);

            MaterialButton btnEstado = new MaterialButton(requireContext());
            btnEstado.setText("Cambiar estado");
            btnEstado.setTextSize(11f);
            LinearLayout.LayoutParams ep = new LinearLayout.LayoutParams(0, ViewGroup.LayoutParams.WRAP_CONTENT, 1f);
            ep.rightMargin = (int) (6 * d);
            btnEstado.setLayoutParams(ep);
            btnEstado.setOnClickListener(v -> showStatusPicker(o));

            MaterialButton btnHist = new MaterialButton(requireContext(), null,
                    com.google.android.material.R.attr.materialButtonOutlinedStyle);
            btnHist.setText("Historial");
            btnHist.setTextSize(11f);
            btnHist.setOnClickListener(v ->
                    HistorialBottomSheet.newInstance(o.vehiculoId).show(getParentFragmentManager(), "hist"));

            actions.addView(btnEstado);
            actions.addView(btnHist);
            col.addView(actions);

            card.addView(col);
            container.addView(card);
        }
    }

    private void showStatusPicker(OrdenTrabajo o) {
        new MaterialAlertDialogBuilder(requireContext())
                .setTitle("Estado de " + o.numeroOrden)
                .setItems(ESTADOS_ORDEN, (d, idx) -> {
                    JSONObject body = new JSONObject();
                    try { body.put("estado", ESTADOS_ORDEN[idx]); } catch (Exception ignored) {}
                    api.updateOrden(o.id, body, new ApiClient.Callback<JSONObject>() {
                        @Override
                        public void onSuccess(JSONObject data) {
                            if (!isAdded()) return;
                            Toast.makeText(requireContext(), "Estado actualizado a " + ESTADOS_ORDEN[idx], Toast.LENGTH_SHORT).show();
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

    private void showNewOrdenDialog() {
        if (vehiculos.isEmpty()) {
            Toast.makeText(requireContext(), "No hay vehículos disponibles todavía", Toast.LENGTH_SHORT).show();
            return;
        }
        float d = getResources().getDisplayMetrics().density;
        LinearLayout form = new LinearLayout(requireContext());
        form.setOrientation(LinearLayout.VERTICAL);
        form.setPadding((int) (20 * d), (int) (8 * d), (int) (20 * d), (int) (8 * d));

        Spinner spVeh = new Spinner(requireContext());
        List<String> vLabels = new ArrayList<>();
        for (Vehiculo v : vehiculos) vLabels.add(v.getTitulo() + " (" + v.patente + ")");
        spVeh.setAdapter(new ArrayAdapter<>(requireContext(), android.R.layout.simple_spinner_dropdown_item, vLabels));

        Spinner spMec = new Spinner(requireContext());
        List<String> mLabels = new ArrayList<>();
        mLabels.add("Sin asignar");
        for (User m : mecanicos) mLabels.add(m.nombreCompleto);
        spMec.setAdapter(new ArrayAdapter<>(requireContext(), android.R.layout.simple_spinner_dropdown_item, mLabels));

        EditText etProb = new EditText(requireContext());
        etProb.setHint("Descripción del problema o servicio");
        etProb.setMinLines(2);

        Calendar calEntrega = Calendar.getInstance();
        calEntrega.add(Calendar.DAY_OF_MONTH, 2); // +48hs por defecto
        SimpleDateFormat sdf = new SimpleDateFormat("yyyy-MM-dd", Locale.US);
        String defaultFecha = sdf.format(calEntrega.getTime());

        EditText etFecha = new EditText(requireContext());
        etFecha.setText(defaultFecha);
        etFecha.setFocusable(false);
        etFecha.setClickable(true);
        etFecha.setOnClickListener(view -> new DatePickerDialog(requireContext(), (dp, y, m, day) -> {
            Calendar picked = Calendar.getInstance();
            picked.set(y, m, day);
            etFecha.setText(sdf.format(picked.getTime()));
        }, calEntrega.get(Calendar.YEAR), calEntrega.get(Calendar.MONTH), calEntrega.get(Calendar.DAY_OF_MONTH)).show());

        form.addView(label("Vehículo"));
        form.addView(spVeh);
        form.addView(label("Mecánico asignado"));
        form.addView(spMec);
        form.addView(label("Problema reportado"));
        form.addView(etProb);
        form.addView(label("Fecha de entrega estimada (+48 hs sugerido)"));
        form.addView(etFecha);

        android.widget.ScrollView sv = new android.widget.ScrollView(requireContext());
        sv.addView(form);

        new MaterialAlertDialogBuilder(requireContext())
                .setTitle("Nueva orden de trabajo")
                .setView(sv)
                .setNegativeButton("Cancelar", null)
                .setPositiveButton("Crear orden", (dlg, w) -> {
                    Vehiculo v = vehiculos.get(spVeh.getSelectedItemPosition());
                    int mecPos = spMec.getSelectedItemPosition();
                    Integer mecId = mecPos > 0 ? mecanicos.get(mecPos - 1).id : null;
                    String prob = etProb.getText().toString().trim();
                    if (prob.isEmpty()) prob = "Ingreso a taller";
                    String fecha = etFecha.getText().toString().trim();
                    if (fecha.isEmpty()) fecha = defaultFecha;

                    JSONObject body = new JSONObject();
                    try {
                        body.put("taller_id", tallerId);
                        body.put("vehiculo_id", v.id);
                        if (mecId != null) body.put("mecanico_id", mecId);
                        body.put("descripcion_problema", prob);
                        body.put("fecha_estimada", fecha);
                    } catch (Exception ignored) {}

                    api.addOrden(body, new ApiClient.Callback<JSONObject>() {
                        @Override
                        public void onSuccess(JSONObject data) {
                            if (!isAdded()) return;
                            Toast.makeText(requireContext(), "Orden creada", Toast.LENGTH_SHORT).show();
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
