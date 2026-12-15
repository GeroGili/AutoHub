package com.autohub.mobile.ui.taller;

import android.app.DatePickerDialog;
import android.os.Bundle;
import android.text.InputType;
import android.view.Gravity;
import android.view.LayoutInflater;
import android.view.View;
import android.view.ViewGroup;
import android.widget.ArrayAdapter;
import android.widget.EditText;
import android.widget.LinearLayout;
import android.widget.ScrollView;
import android.widget.Spinner;
import android.widget.TextView;
import android.widget.Toast;

import androidx.annotation.NonNull;
import androidx.annotation.Nullable;
import androidx.appcompat.app.AlertDialog;
import androidx.core.content.ContextCompat;
import androidx.fragment.app.Fragment;
import androidx.swiperefreshlayout.widget.SwipeRefreshLayout;

import com.autohub.mobile.R;
import com.autohub.mobile.data.ApiClient;
import com.autohub.mobile.data.UiFormatters;
import com.autohub.mobile.model.OrdenTrabajo;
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

public class OrdenesTrabajoFragment extends Fragment implements Refreshable {
    private static final String ARG_CAN_CREATE = "can_create";
    public static final String[] ESTADOS_ORDEN = {
            "Ingresado", "En Diagnostico", "En Reparacion", "Esperando Repuestos", "Finalizado", "Entregado"
    };

    public static OrdenesTrabajoFragment newInstance(boolean canCreate) {
        OrdenesTrabajoFragment f = new OrdenesTrabajoFragment();
        Bundle b = new Bundle();
        b.putBoolean(ARG_CAN_CREATE, canCreate);
        f.setArguments(b);
        return f;
    }

    private ApiClient api;
    private User user;
    private int tallerId;
    private boolean canCreate;

    private SwipeRefreshLayout swipe;
    private TextView tvTitle;
    private TextView tvSubtitle;
    private LinearLayout container;

    private List<OrdenTrabajo> ordenes = new ArrayList<>();
    private List<Vehiculo> vehiculos = new ArrayList<>();
    private final List<User> mecanicos = new ArrayList<>();
    private String tallerNombre = "Taller Mecánico";

    @Nullable
    @Override
    public View onCreateView(@NonNull LayoutInflater inflater, @Nullable ViewGroup container, @Nullable Bundle savedInstanceState) {
        return inflater.inflate(R.layout.fragment_list_with_header, container, false);
    }

    @Override
    public void onViewCreated(@NonNull View view, @Nullable Bundle savedInstanceState) {
        super.onViewCreated(view, savedInstanceState);
        canCreate = getArguments() != null && getArguments().getBoolean(ARG_CAN_CREATE, false);
        api = new ApiClient(requireContext());
        user = api.getSession().getUser();
        tallerId = (user != null && user.tallerId != null) ? user.tallerId : 1;

        swipe = view.findViewById(R.id.swipeListRoot);
        tvTitle = view.findViewById(R.id.tvListHeaderTitle);
        tvSubtitle = view.findViewById(R.id.tvListHeaderSubtitle);
        container = view.findViewById(R.id.containerListCards);
        LinearLayout actions = view.findViewById(R.id.layoutHeaderActions);

        tvTitle.setText("Órdenes de trabajo");
        tvSubtitle.setText(canCreate
                ? "Creá nuevas órdenes de trabajo y actualizá su estado y diagnóstico."
                : "Editá estado, diagnóstico, repuestos y fecha estimada de las órdenes.");

        if (canCreate) {
            actions.setVisibility(View.VISIBLE);
            MaterialButton btnNew = new MaterialButton(requireContext());
            btnNew.setText("+ Nueva orden de trabajo");
            btnNew.setTextSize(12f);
            btnNew.setOnClickListener(v -> showCreateOrderDialog());
            actions.addView(btnNew);
        }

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
                updateHeaderSubtitle();
                render();
            }

            @Override
            public void onError(String message) {
                if (!isAdded()) return;
                swipe.setRefreshing(false);
                Toast.makeText(requireContext(), message, Toast.LENGTH_SHORT).show();
            }
        });

        api.getTalleres(null, new ApiClient.Callback<JSONArray>() {
            @Override
            public void onSuccess(JSONArray data) {
                if (!isAdded()) return;
                for (Taller t : Taller.listFromJson(data)) {
                    if (t.id == tallerId) {
                        tallerNombre = t.nombre;
                        tvTitle.setText(tallerNombre);
                        break;
                    }
                }
            }

            @Override public void onError(String message) {}
        });

        if (canCreate) {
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
        }
    }

    private void updateHeaderSubtitle() {
        int activas = 0;
        for (OrdenTrabajo o : ordenes) {
            if (!"Finalizado".equals(o.estado) && !"Entregado".equals(o.estado)) activas++;
        }
        String roleNote = canCreate ? "Admin de taller" : "Mecánico (solo edición)";
        tvSubtitle.setText(roleNote + " • Activas: " + activas + " • Total: " + ordenes.size());
    }

    private void render() {
        container.removeAllViews();
        if (ordenes.isEmpty()) {
            TextView empty = new TextView(requireContext());
            empty.setText("No hay órdenes de trabajo en este taller.");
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
            top.setGravity(Gravity.CENTER_VERTICAL);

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
                    ? R.color.success_emerald
                    : ("Esperando Repuestos".equals(o.estado) ? R.color.warning_amber_dark : R.color.brand_blue);
            tvEst.setTextColor(ContextCompat.getColor(requireContext(), estColor));
            tvEst.setGravity(Gravity.END);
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

            StringBuilder meta = new StringBuilder();
            meta.append("Cliente: ").append(o.propietarioNombre).append(" • Mecánico: ").append(o.mecanicoNombre);
            meta.append("\nProblema: ").append(o.descripcionProblema);
            if (o.diagnostico != null && !o.diagnostico.isEmpty()) {
                meta.append("\nDiagnóstico: ").append(o.diagnostico);
            }
            if (o.repuestosUsados != null && !o.repuestosUsados.isEmpty()) {
                meta.append("\nRepuestos: ").append(o.repuestosUsados);
            }
            if (o.fechaEstimada != null && !o.fechaEstimada.isEmpty()) {
                meta.append("\nEntrega estimada: ").append(o.fechaEstimada);
            }
            if (o.costoTotal > 0) {
                meta.append("\nTotal: ").append(UiFormatters.formatCurrency(o.costoTotal));
            }

            TextView tvMeta = new TextView(requireContext());
            tvMeta.setText(meta.toString());
            tvMeta.setTextSize(12f);
            tvMeta.setTextColor(ContextCompat.getColor(requireContext(), R.color.ink_secondary));
            tvMeta.setPadding(0, (int) (4 * d), 0, 0);
            col.addView(tvMeta);

            LinearLayout actions = new LinearLayout(requireContext());
            actions.setOrientation(LinearLayout.HORIZONTAL);
            actions.setPadding(0, (int) (10 * d), 0, 0);

            MaterialButton btnEdit = new MaterialButton(requireContext());
            btnEdit.setText("Editar orden");
            btnEdit.setTextSize(11f);
            LinearLayout.LayoutParams ep = new LinearLayout.LayoutParams(0, ViewGroup.LayoutParams.WRAP_CONTENT, 1f);
            ep.rightMargin = (int) (6 * d);
            btnEdit.setLayoutParams(ep);
            btnEdit.setOnClickListener(v -> showEditOrderDialog(o));

            MaterialButton btnHist = new MaterialButton(requireContext(), null,
                    com.google.android.material.R.attr.materialButtonOutlinedStyle);
            btnHist.setText("Historial");
            btnHist.setTextSize(11f);
            btnHist.setOnClickListener(v ->
                    HistorialBottomSheet.newInstance(o.vehiculoId).show(getParentFragmentManager(), "hist"));

            actions.addView(btnEdit);
            actions.addView(btnHist);
            col.addView(actions);

            card.addView(col);
            container.addView(card);
        }
    }

    private void showEditOrderDialog(OrdenTrabajo o) {
        float d = getResources().getDisplayMetrics().density;
        LinearLayout form = new LinearLayout(requireContext());
        form.setOrientation(LinearLayout.VERTICAL);
        form.setPadding((int) (20 * d), (int) (8 * d), (int) (20 * d), (int) (8 * d));

        TextView tvProblem = new TextView(requireContext());
        tvProblem.setText("Síntoma reportado: " + o.descripcionProblema);
        tvProblem.setTextSize(12f);
        tvProblem.setTextColor(ContextCompat.getColor(requireContext(), R.color.ink_secondary));
        form.addView(tvProblem);

        Spinner spEstado = new Spinner(requireContext());
        spEstado.setAdapter(new ArrayAdapter<>(requireContext(), android.R.layout.simple_spinner_dropdown_item, ESTADOS_ORDEN));
        for (int i = 0; i < ESTADOS_ORDEN.length; i++) {
            if (ESTADOS_ORDEN[i].equals(o.estado)) {
                spEstado.setSelection(i);
                break;
            }
        }
        form.addView(label("Estado"));
        form.addView(spEstado);

        Spinner spMec = null;
        if (canCreate && !mecanicos.isEmpty()) {
            spMec = new Spinner(requireContext());
            List<String> mLabels = new ArrayList<>();
            mLabels.add("Sin asignar");
            int selectedMec = 0;
            for (int i = 0; i < mecanicos.size(); i++) {
                User m = mecanicos.get(i);
                mLabels.add(m.nombreCompleto);
                if (o.mecanicoId != null && o.mecanicoId == m.id) selectedMec = i + 1;
            }
            spMec.setAdapter(new ArrayAdapter<>(requireContext(), android.R.layout.simple_spinner_dropdown_item, mLabels));
            spMec.setSelection(selectedMec);
            form.addView(label("Mecánico asignado"));
            form.addView(spMec);
        }

        EditText etDiag = new EditText(requireContext());
        etDiag.setHint("Diagnóstico técnico y tareas realizadas");
        etDiag.setMinLines(3);
        etDiag.setGravity(Gravity.TOP | Gravity.START);
        etDiag.setText(o.diagnostico);
        form.addView(label("Diagnóstico técnico"));
        form.addView(etDiag);

        EditText etRepuestos = new EditText(requireContext());
        etRepuestos.setHint("Ej: Pastillas de freno, 4L aceite 5W30...");
        etRepuestos.setText(o.repuestosUsados);
        form.addView(label("Repuestos / materiales usados"));
        form.addView(etRepuestos);

        EditText etManoObra = new EditText(requireContext());
        etManoObra.setInputType(InputType.TYPE_CLASS_NUMBER | InputType.TYPE_NUMBER_FLAG_DECIMAL);
        etManoObra.setText(o.costoManoObra > 0 ? String.valueOf((long) o.costoManoObra) : "");
        etManoObra.setHint("0");
        form.addView(label("Costo mano de obra ($ ARS)"));
        form.addView(etManoObra);

        EditText etCostoRep = new EditText(requireContext());
        etCostoRep.setInputType(InputType.TYPE_CLASS_NUMBER | InputType.TYPE_NUMBER_FLAG_DECIMAL);
        etCostoRep.setText(o.costoRepuestos > 0 ? String.valueOf((long) o.costoRepuestos) : "");
        etCostoRep.setHint("0");
        form.addView(label("Costo repuestos ($ ARS)"));
        form.addView(etCostoRep);

        Calendar cal = Calendar.getInstance();
        cal.add(Calendar.DAY_OF_MONTH, 2);
        SimpleDateFormat sdf = new SimpleDateFormat("yyyy-MM-dd", Locale.US);
        EditText etFechaEst = new EditText(requireContext());
        etFechaEst.setText(o.fechaEstimada != null && !o.fechaEstimada.isEmpty() ? o.fechaEstimada : sdf.format(cal.getTime()));
        etFechaEst.setFocusable(false);
        etFechaEst.setClickable(true);
        etFechaEst.setOnClickListener(v -> new DatePickerDialog(requireContext(), (dp, y, m, day) -> {
            Calendar picked = Calendar.getInstance();
            picked.set(y, m, day);
            etFechaEst.setText(sdf.format(picked.getTime()));
        }, cal.get(Calendar.YEAR), cal.get(Calendar.MONTH), cal.get(Calendar.DAY_OF_MONTH)).show());
        form.addView(label("Fecha de entrega estimada"));
        form.addView(etFechaEst);

        ScrollView sv = new ScrollView(requireContext());
        sv.addView(form);

        Spinner finalSpMec = spMec;
        AlertDialog dialog = new MaterialAlertDialogBuilder(requireContext())
                .setTitle("Editar " + o.numeroOrden + " • " + o.vehiculoInfo)
                .setView(sv)
                .setNegativeButton("Cancelar", null)
                .setPositiveButton("Guardar cambios", null)
                .create();

        dialog.setOnShowListener(dlg -> dialog.getButton(AlertDialog.BUTTON_POSITIVE).setOnClickListener(btn -> {
            JSONObject body = new JSONObject();
            try {
                body.put("estado", ESTADOS_ORDEN[spEstado.getSelectedItemPosition()]);
                body.put("diagnostico", etDiag.getText().toString().trim());
                body.put("repuestos_usados", etRepuestos.getText().toString().trim());
                body.put("costo_mano_obra", UiFormatters.parseDouble(etManoObra.getText().toString(), 0.0));
                body.put("costo_repuestos", UiFormatters.parseDouble(etCostoRep.getText().toString(), 0.0));
                body.put("fecha_estimada", etFechaEst.getText().toString().trim());
                if (finalSpMec != null) {
                    int pos = finalSpMec.getSelectedItemPosition();
                    if (pos > 0) body.put("mecanico_id", mecanicos.get(pos - 1).id);
                    else body.put("mecanico_id", JSONObject.NULL);
                }
            } catch (Exception ignored) {}

            btn.setEnabled(false);
            api.updateOrden(o.id, body, new ApiClient.Callback<JSONObject>() {
                @Override
                public void onSuccess(JSONObject data) {
                    if (!isAdded()) return;
                    dialog.dismiss();
                    Toast.makeText(requireContext(), "Orden actualizada", Toast.LENGTH_SHORT).show();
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

    private void showCreateOrderDialog() {
        if (!canCreate) return;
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
        etProb.setGravity(Gravity.TOP | Gravity.START);

        Calendar calEntrega = Calendar.getInstance();
        calEntrega.add(Calendar.DAY_OF_MONTH, 2);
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

        ScrollView sv = new ScrollView(requireContext());
        sv.addView(form);

        AlertDialog dialog = new MaterialAlertDialogBuilder(requireContext())
                .setTitle("Nueva orden de trabajo")
                .setView(sv)
                .setNegativeButton("Cancelar", null)
                .setPositiveButton("Crear orden", null)
                .create();

        dialog.setOnShowListener(dlg -> dialog.getButton(AlertDialog.BUTTON_POSITIVE).setOnClickListener(btn -> {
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

            btn.setEnabled(false);
            api.addOrden(body, new ApiClient.Callback<JSONObject>() {
                @Override
                public void onSuccess(JSONObject data) {
                    if (!isAdded()) return;
                    dialog.dismiss();
                    Toast.makeText(requireContext(), "Orden creada", Toast.LENGTH_SHORT).show();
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

    private TextView label(String txt) {
        TextView tv = new TextView(requireContext());
        tv.setText(txt);
        tv.setTextSize(12f);
        tv.setTypeface(null, android.graphics.Typeface.BOLD);
        tv.setPadding(0, 14, 0, 4);
        return tv;
    }
}
