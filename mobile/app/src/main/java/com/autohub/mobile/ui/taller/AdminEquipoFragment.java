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
import com.autohub.mobile.model.OrdenTrabajo;
import com.autohub.mobile.model.Presupuesto;
import com.autohub.mobile.model.User;
import com.autohub.mobile.model.Vehiculo;
import com.autohub.mobile.ui.common.HistorialBottomSheet;
import com.autohub.mobile.ui.common.Refreshable;
import com.google.android.material.button.MaterialButton;
import com.google.android.material.card.MaterialCardView;
import com.google.android.material.dialog.MaterialAlertDialogBuilder;

import org.json.JSONArray;
import org.json.JSONObject;

import java.util.ArrayList;
import java.util.HashSet;
import java.util.List;
import java.util.Set;

public class AdminEquipoFragment extends Fragment implements Refreshable {
    private ApiClient api;
    private User user;
    private int tallerId;
    private SwipeRefreshLayout swipe;
    private LinearLayout container;

    private List<User> mecanicos = new ArrayList<>();
    private List<Vehiculo> vehiculos = new ArrayList<>();
    private final Set<Integer> linkedVehiculoIds = new HashSet<>();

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
        ((TextView) view.findViewById(R.id.tvListHeaderTitle)).setText("Equipo y vehículos");
        ((TextView) view.findViewById(R.id.tvListHeaderSubtitle)).setText("Alta de mecánicos del taller y consulta de historiales.");

        LinearLayout actions = view.findViewById(R.id.layoutHeaderActions);
        actions.setVisibility(View.VISIBLE);
        MaterialButton btnAddMec = new MaterialButton(requireContext());
        btnAddMec.setText("+ Alta mecánico");
        btnAddMec.setTextSize(12f);
        btnAddMec.setOnClickListener(v -> showNewMecanicoDialog());
        actions.addView(btnAddMec);

        swipe.setOnRefreshListener(this::refreshData);
        refreshData();
    }

    @Override
    public void refreshData() {
        if (!isAdded()) return;
        swipe.setRefreshing(true);

        api.getUsers("mecanico", tallerId, new ApiClient.Callback<JSONArray>() {
            @Override
            public void onSuccess(JSONArray data) {
                if (!isAdded()) return;
                swipe.setRefreshing(false);
                mecanicos.clear();
                for (int i = 0; i < data.length(); i++) {
                    User u = User.fromJson(data.optJSONObject(i));
                    if (u != null) mecanicos.add(u);
                }
                render();
            }

            @Override
            public void onError(String message) {
                if (!isAdded()) return;
                swipe.setRefreshing(false);
            }
        });

        api.getVehiculos(null, new ApiClient.Callback<JSONArray>() {
            @Override
            public void onSuccess(JSONArray data) {
                if (!isAdded()) return;
                vehiculos = Vehiculo.listFromJson(data);
                render();
            }

            @Override public void onError(String message) {}
        });

        linkedVehiculoIds.clear();
        api.getOrdenes(tallerId, null, new ApiClient.Callback<JSONArray>() {
            @Override
            public void onSuccess(JSONArray data) {
                if (!isAdded()) return;
                for (OrdenTrabajo o : OrdenTrabajo.listFromJson(data)) {
                    if (o.vehiculoId > 0) linkedVehiculoIds.add(o.vehiculoId);
                }
                render();
            }

            @Override public void onError(String message) {}
        });

        api.getPresupuestos(tallerId, null, new ApiClient.Callback<JSONArray>() {
            @Override
            public void onSuccess(JSONArray data) {
                if (!isAdded()) return;
                for (Presupuesto p : Presupuesto.listFromJson(data)) {
                    if (p.vehiculoId > 0) linkedVehiculoIds.add(p.vehiculoId);
                }
                render();
            }

            @Override public void onError(String message) {}
        });

        api.getMantenimientos(null, new ApiClient.Callback<JSONArray>() {
            @Override
            public void onSuccess(JSONArray data) {
                if (!isAdded()) return;
                for (int i = 0; i < data.length(); i++) {
                    JSONObject m = data.optJSONObject(i);
                    if (m != null && !m.isNull("taller_id") && m.optInt("taller_id", 0) == tallerId) {
                        int vId = m.optInt("vehiculo_id", 0);
                        if (vId > 0) linkedVehiculoIds.add(vId);
                    }
                }
                render();
            }

            @Override public void onError(String message) {}
        });
    }

    private void render() {
        container.removeAllViews();
        float d = getResources().getDisplayMetrics().density;
        int pad = (int) (14 * d);
        int gap = (int) (10 * d);

        TextView secMec = new TextView(requireContext());
        secMec.setText("Mecánicos del taller (" + mecanicos.size() + ")");
        secMec.setTextSize(14f);
        secMec.setTypeface(null, android.graphics.Typeface.BOLD);
        secMec.setTextColor(ContextCompat.getColor(requireContext(), R.color.ink_primary));
        secMec.setPadding(0, 4, 0, (int) (8 * d));
        container.addView(secMec);

        for (User m : mecanicos) {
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

            TextView tvName = new TextView(requireContext());
            tvName.setText(m.nombreCompleto + " (@" + m.username + ")");
            tvName.setTextSize(14f);
            tvName.setTypeface(null, android.graphics.Typeface.BOLD);
            tvName.setTextColor(ContextCompat.getColor(requireContext(), R.color.ink_primary));
            col.addView(tvName);

            TextView tvInfo = new TextView(requireContext());
            tvInfo.setText(m.email + (m.telefono != null && !m.telefono.isEmpty() ? " • " + m.telefono : ""));
            tvInfo.setTextSize(12f);
            tvInfo.setTextColor(ContextCompat.getColor(requireContext(), R.color.ink_secondary));
            col.addView(tvInfo);

            card.addView(col);
            container.addView(card);
        }

        List<Vehiculo> vehiculosDelTaller = new ArrayList<>();
        for (Vehiculo v : vehiculos) {
            if (linkedVehiculoIds.contains(v.id)) {
                vehiculosDelTaller.add(v);
            }
        }

        TextView secVeh = new TextView(requireContext());
        secVeh.setText("Vehículos atendidos o con historial en el taller (" + vehiculosDelTaller.size() + ")");
        secVeh.setTextSize(14f);
        secVeh.setTypeface(null, android.graphics.Typeface.BOLD);
        secVeh.setTextColor(ContextCompat.getColor(requireContext(), R.color.ink_primary));
        secVeh.setPadding(0, (int) (12 * d), 0, (int) (8 * d));
        container.addView(secVeh);

        if (vehiculosDelTaller.isEmpty()) {
            TextView emptyVeh = new TextView(requireContext());
            emptyVeh.setText("Todavía no hay vehículos con presupuestos, órdenes o services en este taller.");
            emptyVeh.setTextSize(12f);
            emptyVeh.setTextColor(ContextCompat.getColor(requireContext(), R.color.ink_muted));
            emptyVeh.setPadding(0, (int) (4 * d), 0, (int) (12 * d));
            container.addView(emptyVeh);
        }

        for (Vehiculo v : vehiculosDelTaller) {
            MaterialCardView card = new MaterialCardView(requireContext());
            LinearLayout.LayoutParams lp = new LinearLayout.LayoutParams(
                    ViewGroup.LayoutParams.MATCH_PARENT, ViewGroup.LayoutParams.WRAP_CONTENT);
            lp.bottomMargin = gap;
            card.setLayoutParams(lp);
            card.setRadius(14 * d);
            card.setStrokeWidth((int) d);
            card.setStrokeColor(ContextCompat.getColor(requireContext(), R.color.border_slate));
            card.setCardBackgroundColor(ContextCompat.getColor(requireContext(), R.color.surface_card));

            LinearLayout row = new LinearLayout(requireContext());
            row.setOrientation(LinearLayout.HORIZONTAL);
            row.setGravity(android.view.Gravity.CENTER_VERTICAL);
            row.setPadding(pad, pad, pad, pad);

            LinearLayout left = new LinearLayout(requireContext());
            left.setOrientation(LinearLayout.VERTICAL);
            left.setLayoutParams(new LinearLayout.LayoutParams(0, ViewGroup.LayoutParams.WRAP_CONTENT, 1f));

            TextView tvTitle = new TextView(requireContext());
            tvTitle.setText(v.getTitulo() + " (" + v.patente + ")");
            tvTitle.setTextSize(14f);
            tvTitle.setTypeface(null, android.graphics.Typeface.BOLD);
            tvTitle.setTextColor(ContextCompat.getColor(requireContext(), R.color.ink_primary));

            TextView tvSub = new TextView(requireContext());
            tvSub.setText(v.propietarioNombre + " • " + UiFormatters.formatKm(v.kilometraje));
            tvSub.setTextSize(12f);
            tvSub.setTextColor(ContextCompat.getColor(requireContext(), R.color.ink_secondary));

            left.addView(tvTitle);
            left.addView(tvSub);

            MaterialButton btnHist = new MaterialButton(requireContext(), null,
                    com.google.android.material.R.attr.materialButtonOutlinedStyle);
            btnHist.setText("Historial");
            btnHist.setTextSize(11f);
            btnHist.setOnClickListener(view ->
                    HistorialBottomSheet.newInstance(v.id).show(getParentFragmentManager(), "hist"));

            row.addView(left);
            row.addView(btnHist);
            card.addView(row);
            container.addView(card);
        }
    }

    private void showNewMecanicoDialog() {
        float d = getResources().getDisplayMetrics().density;
        LinearLayout form = new LinearLayout(requireContext());
        form.setOrientation(LinearLayout.VERTICAL);
        form.setPadding((int) (20 * d), (int) (8 * d), (int) (20 * d), (int) (8 * d));

        EditText etNombre = new EditText(requireContext());
        etNombre.setHint("Nombre completo");
        EditText etUser = new EditText(requireContext());
        etUser.setHint("Usuario");
        EditText etEmail = new EditText(requireContext());
        etEmail.setHint("Email");
        etEmail.setInputType(InputType.TYPE_TEXT_VARIATION_EMAIL_ADDRESS);
        EditText etTel = new EditText(requireContext());
        etTel.setHint("Teléfono");
        etTel.setInputType(InputType.TYPE_CLASS_PHONE);
        EditText etPass = new EditText(requireContext());
        etPass.setHint("Contraseña (mín. 6 caracteres)");
        etPass.setText("autohub123");

        form.addView(etNombre);
        form.addView(etUser);
        form.addView(etEmail);
        form.addView(etTel);
        form.addView(etPass);

        android.widget.ScrollView sv = new android.widget.ScrollView(requireContext());
        sv.addView(form);

        androidx.appcompat.app.AlertDialog dialog = new MaterialAlertDialogBuilder(requireContext())
                .setTitle("Alta de mecánico")
                .setView(sv)
                .setNegativeButton("Cancelar", null)
                .setPositiveButton("Registrar mecánico", null)
                .create();

        dialog.setOnShowListener(dlg -> dialog.getButton(androidx.appcompat.app.AlertDialog.BUTTON_POSITIVE).setOnClickListener(btn -> {
            String nombre = etNombre.getText().toString().trim();
            String username = etUser.getText().toString().trim();
            String email = etEmail.getText().toString().trim();
            String pass = etPass.getText().toString();
            if (nombre.isEmpty() || username.isEmpty() || email.isEmpty() || pass.length() < 6) {
                Toast.makeText(requireContext(), "Completá todos los campos (clave mín. 6 caracteres)", Toast.LENGTH_SHORT).show();
                return;
            }
            JSONObject body = new JSONObject();
            try {
                body.put("admin_user_id", user != null ? user.id : 2);
                body.put("nombre_completo", nombre);
                body.put("username", username);
                body.put("email", email);
                body.put("telefono", etTel.getText().toString().trim());
                body.put("password", pass);
            } catch (Exception ignored) {}

            btn.setEnabled(false);
            api.addMecanico(body, new ApiClient.Callback<JSONObject>() {
                @Override
                public void onSuccess(JSONObject data) {
                    if (!isAdded()) return;
                    dialog.dismiss();
                    Toast.makeText(requireContext(), data.optString("message", "Mecánico registrado"), Toast.LENGTH_SHORT).show();
                    refreshData();
                }

                @Override
                public void onError(String message) {
                    if (!isAdded()) return;
                    btn.setEnabled(true);
                    Toast.makeText(requireContext(), message, Toast.LENGTH_LONG).show();
                }
            });
        }));
        dialog.show();
    }
}
