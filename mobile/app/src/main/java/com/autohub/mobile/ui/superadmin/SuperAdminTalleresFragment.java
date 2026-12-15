package com.autohub.mobile.ui.superadmin;

import android.location.Address;
import android.location.Geocoder;
import android.os.Bundle;
import android.os.Handler;
import android.os.Looper;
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
import com.autohub.mobile.model.Taller;
import com.autohub.mobile.ui.common.Refreshable;
import com.google.android.material.button.MaterialButton;
import com.google.android.material.card.MaterialCardView;
import com.google.android.material.dialog.MaterialAlertDialogBuilder;

import org.json.JSONArray;
import org.json.JSONObject;

import java.io.BufferedReader;
import java.io.InputStreamReader;
import java.net.HttpURLConnection;
import java.net.URL;
import java.net.URLEncoder;
import java.nio.charset.StandardCharsets;
import java.util.ArrayList;
import java.util.List;
import java.util.Locale;
import java.util.concurrent.Executors;

public class SuperAdminTalleresFragment extends Fragment implements Refreshable {
    private static final String MAPBOX_TOKEN =
            "pk.eyJ1IjoiZ2Vyb2dpbGliZXJ0aSIsImEiOiJjbXgweHJlbDQwMGpwMnpvcXA1YTZpZXp2In0.Zmi6nwaJTPdv5fSceXGPPw";
    private static final String[] ESTADOS = {"aprobado", "pendiente", "suspendido"};
    private static final String[] ESTADOS_LABELS = {"Aprobado (Activo)", "Pendiente", "Suspendido"};

    private ApiClient api;
    private SwipeRefreshLayout swipe;
    private TextView tvTitle;
    private TextView tvSubtitle;
    private TextView tvError;
    private LinearLayout container;

    private List<Taller> allTalleres = new ArrayList<>();
    private String activeFilter = "todos";

    @Nullable
    @Override
    public View onCreateView(@NonNull LayoutInflater inflater, @Nullable ViewGroup container, @Nullable Bundle savedInstanceState) {
        return inflater.inflate(R.layout.fragment_list_with_header, container, false);
    }

    @Override
    public void onViewCreated(@NonNull View view, @Nullable Bundle savedInstanceState) {
        super.onViewCreated(view, savedInstanceState);
        api = new ApiClient(requireContext());

        swipe = view.findViewById(R.id.swipeListRoot);
        tvTitle = view.findViewById(R.id.tvListHeaderTitle);
        tvSubtitle = view.findViewById(R.id.tvListHeaderSubtitle);
        tvError = view.findViewById(R.id.tvListError);
        container = view.findViewById(R.id.containerListCards);
        LinearLayout actions = view.findViewById(R.id.layoutHeaderActions);

        tvTitle.setText("Talleres y Administradores");
        tvSubtitle.setText("Alta de talleres con usuario admin, verificación de CUIT y habilitación.");

        actions.setVisibility(View.VISIBLE);
        MaterialButton btnNew = new MaterialButton(requireContext());
        btnNew.setText("+ Nuevo taller y admin");
        btnNew.setAllCaps(false);
        btnNew.setCornerRadius(dp(12));
        btnNew.setBackgroundColor(ContextCompat.getColor(requireContext(), R.color.brand_blue));
        btnNew.setTextColor(ContextCompat.getColor(requireContext(), R.color.white));
        btnNew.setOnClickListener(v -> showTallerAdminDialog(null));
        actions.addView(btnNew, new LinearLayout.LayoutParams(
                LinearLayout.LayoutParams.MATCH_PARENT, LinearLayout.LayoutParams.WRAP_CONTENT));

        swipe.setOnRefreshListener(this::loadTalleres);
        loadTalleres();
    }

    @Override
    public void refreshData() {
        loadTalleres();
    }

    private void loadTalleres() {
        if (!isAdded()) return;
        swipe.setRefreshing(true);
        tvError.setVisibility(View.GONE);
        api.getTalleres(null, new ApiClient.Callback<JSONArray>() {
            @Override
            public void onSuccess(JSONArray data) {
                if (!isAdded()) return;
                swipe.setRefreshing(false);
                allTalleres = Taller.listFromJson(data);
                render();
            }

            @Override
            public void onError(String message) {
                if (!isAdded()) return;
                swipe.setRefreshing(false);
                tvError.setText(message);
                tvError.setVisibility(View.VISIBLE);
            }
        });
    }

    private void render() {
        if (!isAdded()) return;
        container.removeAllViews();

        int countAprob = 0;
        int countPend = 0;
        int countSusp = 0;
        for (Taller t : allTalleres) {
            if ("pendiente".equalsIgnoreCase(t.estado)) countPend++;
            else if ("suspendido".equalsIgnoreCase(t.estado)) countSusp++;
            else countAprob++;
        }

        container.addView(buildFilterBar(allTalleres.size(), countAprob, countPend, countSusp));

        List<Taller> filtered = new ArrayList<>();
        for (Taller t : allTalleres) {
            if ("todos".equals(activeFilter) || activeFilter.equalsIgnoreCase(t.estado)) {
                filtered.add(t);
            }
        }

        if (filtered.isEmpty()) {
            TextView empty = new TextView(requireContext());
            empty.setText("No hay talleres para mostrar en este filtro.");
            empty.setTextSize(13f);
            empty.setTextColor(ContextCompat.getColor(requireContext(), R.color.ink_muted));
            empty.setPadding(dp(8), dp(24), dp(8), dp(24));
            empty.setGravity(Gravity.CENTER);
            container.addView(empty);
            return;
        }

        for (Taller t : filtered) {
            container.addView(buildTallerCard(t));
        }
    }

    private View buildFilterBar(int total, int aprobados, int pendientes, int suspendidos) {
        LinearLayout row = new LinearLayout(requireContext());
        row.setOrientation(LinearLayout.HORIZONTAL);
        LinearLayout.LayoutParams rlp = new LinearLayout.LayoutParams(
                LinearLayout.LayoutParams.MATCH_PARENT, LinearLayout.LayoutParams.WRAP_CONTENT);
        rlp.bottomMargin = dp(10);
        row.setLayoutParams(rlp);

        String[][] chips = {
                {"todos", "Todos (" + total + ")"},
                {"aprobado", "Aprob. (" + aprobados + ")"},
                {"pendiente", "Pend. (" + pendientes + ")"},
                {"suspendido", "Susp. (" + suspendidos + ")"}
        };
        for (int i = 0; i < chips.length; i++) {
            String key = chips[i][0];
            String label = chips[i][1];
            boolean selected = key.equals(activeFilter);

            TextView pill = new TextView(requireContext());
            pill.setText(label);
            pill.setTextSize(11f);
            pill.setTypeface(null, android.graphics.Typeface.BOLD);
            pill.setGravity(Gravity.CENTER);
            pill.setPadding(dp(10), dp(7), dp(10), dp(7));
            pill.setBackgroundResource(selected ? R.drawable.bg_pill_blue : R.drawable.bg_pill_slate);
            pill.setTextColor(ContextCompat.getColor(requireContext(),
                    selected ? R.color.brand_blue_dark : R.color.ink_secondary));
            LinearLayout.LayoutParams plp = new LinearLayout.LayoutParams(
                    0, LinearLayout.LayoutParams.WRAP_CONTENT, 1f);
            if (i < chips.length - 1) plp.rightMargin = dp(6);
            pill.setLayoutParams(plp);
            pill.setOnClickListener(v -> {
                activeFilter = key;
                render();
            });
            row.addView(pill);
        }
        return row;
    }

    private View buildTallerCard(Taller t) {
        MaterialCardView card = new MaterialCardView(requireContext());
        LinearLayout.LayoutParams clp = new LinearLayout.LayoutParams(
                LinearLayout.LayoutParams.MATCH_PARENT, LinearLayout.LayoutParams.WRAP_CONTENT);
        clp.bottomMargin = dp(12);
        card.setLayoutParams(clp);
        card.setRadius(dp(14));
        card.setStrokeWidth(dp(1));
        card.setStrokeColor(ContextCompat.getColor(requireContext(), R.color.border_slate));
        card.setCardBackgroundColor(ContextCompat.getColor(requireContext(), R.color.surface_card));

        LinearLayout body = new LinearLayout(requireContext());
        body.setOrientation(LinearLayout.VERTICAL);
        body.setPadding(dp(14), dp(14), dp(14), dp(14));

        // Top row: Name + status badge
        LinearLayout topRow = new LinearLayout(requireContext());
        topRow.setOrientation(LinearLayout.HORIZONTAL);
        topRow.setGravity(Gravity.CENTER_VERTICAL);

        TextView tvName = new TextView(requireContext());
        tvName.setText(t.nombre);
        tvName.setTextSize(15.5f);
        tvName.setTypeface(null, android.graphics.Typeface.BOLD);
        tvName.setTextColor(ContextCompat.getColor(requireContext(), R.color.ink_primary));
        tvName.setLayoutParams(new LinearLayout.LayoutParams(0, LinearLayout.LayoutParams.WRAP_CONTENT, 1f));
        topRow.addView(tvName);

        TextView tvEstado = new TextView(requireContext());
        String est = t.estado != null ? t.estado.toLowerCase(Locale.ROOT) : "aprobado";
        tvEstado.setText(est.toUpperCase(Locale.ROOT));
        tvEstado.setTextSize(10f);
        tvEstado.setTypeface(null, android.graphics.Typeface.BOLD);
        tvEstado.setPadding(dp(9), dp(4), dp(9), dp(4));
        if ("pendiente".equals(est)) {
            tvEstado.setBackgroundResource(R.drawable.bg_pill_amber);
            tvEstado.setTextColor(ContextCompat.getColor(requireContext(), R.color.warning_amber_dark));
        } else if ("suspendido".equals(est)) {
            tvEstado.setBackgroundResource(R.drawable.bg_pill_red);
            tvEstado.setTextColor(ContextCompat.getColor(requireContext(), R.color.sos_red_dark));
        } else {
            tvEstado.setBackgroundResource(R.drawable.bg_pill_emerald);
            tvEstado.setTextColor(ContextCompat.getColor(requireContext(), R.color.success_emerald));
        }
        topRow.addView(tvEstado);
        body.addView(topRow);

        // Metadata line: CUIT + Rating
        TextView tvMeta = new TextView(requireContext());
        String cuitTxt = (t.cuit != null && !t.cuit.isEmpty()) ? ("CUIT " + t.cuit) : "Sin CUIT";
        tvMeta.setText(String.format(Locale.US, "%s  •  ★ %.1f (%d op.)",
                cuitTxt, t.calificacionPromedio, t.totalCalificaciones));
        tvMeta.setTextSize(12f);
        tvMeta.setTypeface(null, android.graphics.Typeface.BOLD);
        tvMeta.setTextColor(ContextCompat.getColor(requireContext(), R.color.warning_amber_dark));
        tvMeta.setPadding(0, dp(4), 0, 0);
        body.addView(tvMeta);

        // Specialty & hours
        TextView tvSpec = new TextView(requireContext());
        tvSpec.setText(t.especialidad + (t.horarioAtencion.isEmpty() ? "" : "\n" + t.horarioAtencion));
        tvSpec.setTextSize(12f);
        tvSpec.setTextColor(ContextCompat.getColor(requireContext(), R.color.ink_secondary));
        tvSpec.setPadding(0, dp(4), 0, 0);
        body.addView(tvSpec);

        // Address & Contact
        TextView tvContact = new TextView(requireContext());
        tvContact.setText(t.direccion + "\n" + t.telefono + " • " + t.email);
        tvContact.setTextSize(11.5f);
        tvContact.setTextColor(ContextCompat.getColor(requireContext(), R.color.ink_muted));
        tvContact.setPadding(0, dp(4), 0, 0);
        body.addView(tvContact);

        // Assigned admin box
        LinearLayout adminBox = new LinearLayout(requireContext());
        adminBox.setOrientation(LinearLayout.VERTICAL);
        adminBox.setBackgroundResource(R.drawable.bg_pill_slate);
        adminBox.setPadding(dp(10), dp(8), dp(10), dp(8));
        LinearLayout.LayoutParams abLp = new LinearLayout.LayoutParams(
                LinearLayout.LayoutParams.MATCH_PARENT, LinearLayout.LayoutParams.WRAP_CONTENT);
        abLp.topMargin = dp(8);
        adminBox.setLayoutParams(abLp);

        TextView tvAdminLabel = new TextView(requireContext());
        tvAdminLabel.setText("Administrador asignado (admin_taller)");
        tvAdminLabel.setTextSize(10.5f);
        tvAdminLabel.setTypeface(null, android.graphics.Typeface.BOLD);
        tvAdminLabel.setTextColor(ContextCompat.getColor(requireContext(), R.color.indigo_600));
        adminBox.addView(tvAdminLabel);

        TextView tvAdminVal = new TextView(requireContext());
        if (t.adminUsuario != null) {
            String telExtra = (t.adminUsuario.telefono != null && !t.adminUsuario.telefono.isEmpty())
                    ? " • " + t.adminUsuario.telefono : "";
            tvAdminVal.setText(t.adminUsuario.nombreCompleto + "\n@" + t.adminUsuario.username
                    + " • " + t.adminUsuario.email + telExtra);
            tvAdminVal.setTextColor(ContextCompat.getColor(requireContext(), R.color.ink_primary));
        } else {
            tvAdminVal.setText("Sin administrador asignado (tocá Modificar para vincular uno)");
            tvAdminVal.setTextColor(ContextCompat.getColor(requireContext(), R.color.ink_muted));
        }
        tvAdminVal.setTextSize(12f);
        tvAdminVal.setPadding(0, dp(2), 0, 0);
        adminBox.addView(tvAdminVal);
        body.addView(adminBox);

        // Action buttons row
        LinearLayout actionRow = new LinearLayout(requireContext());
        actionRow.setOrientation(LinearLayout.HORIZONTAL);
        LinearLayout.LayoutParams arLp = new LinearLayout.LayoutParams(
                LinearLayout.LayoutParams.MATCH_PARENT, LinearLayout.LayoutParams.WRAP_CONTENT);
        arLp.topMargin = dp(10);
        actionRow.setLayoutParams(arLp);

        if ("aprobado".equals(est)) {
            actionRow.addView(buildActionBtn("Suspender", R.color.sos_red_dark, R.drawable.bg_pill_red,
                    () -> updateEstado(t.id, "suspendido")));
        } else if ("pendiente".equals(est)) {
            actionRow.addView(buildActionBtn("Aprobar", R.color.success_emerald, R.drawable.bg_pill_emerald,
                    () -> updateEstado(t.id, "aprobado")));
            actionRow.addView(buildActionBtn("Suspender", R.color.sos_red_dark, R.drawable.bg_pill_red,
                    () -> updateEstado(t.id, "suspendido")));
        } else {
            actionRow.addView(buildActionBtn("Reactivar", R.color.brand_blue_dark, R.drawable.bg_pill_blue,
                    () -> updateEstado(t.id, "aprobado")));
            actionRow.addView(buildActionBtn("Pendiente", R.color.warning_amber_dark, R.drawable.bg_pill_amber,
                    () -> updateEstado(t.id, "pendiente")));
        }

        actionRow.addView(buildActionBtn("Modificar", R.color.ink_primary, R.drawable.bg_pill_slate,
                () -> showTallerAdminDialog(t)));

        body.addView(actionRow);
        card.addView(body);
        return card;
    }

    private View buildActionBtn(String text, int colorRes, int bgRes, Runnable onClick) {
        TextView btn = new TextView(requireContext());
        btn.setText(text);
        btn.setTextSize(12f);
        btn.setTypeface(null, android.graphics.Typeface.BOLD);
        btn.setGravity(Gravity.CENTER);
        btn.setPadding(dp(10), dp(8), dp(10), dp(8));
        btn.setTextColor(ContextCompat.getColor(requireContext(), colorRes));
        btn.setBackgroundResource(bgRes);
        LinearLayout.LayoutParams lp = new LinearLayout.LayoutParams(
                0, LinearLayout.LayoutParams.WRAP_CONTENT, 1f);
        lp.rightMargin = dp(6);
        btn.setLayoutParams(lp);
        btn.setOnClickListener(v -> onClick.run());
        return btn;
    }

    private void updateEstado(int tallerId, String nuevoEstado) {
        JSONObject body = new JSONObject();
        try {
            body.put("estado", nuevoEstado);
        } catch (Exception ignored) {}
        api.updateTaller(tallerId, body, new ApiClient.Callback<JSONObject>() {
            @Override
            public void onSuccess(JSONObject data) {
                if (!isAdded()) return;
                Toast.makeText(requireContext(), "Estado actualizado a " + nuevoEstado, Toast.LENGTH_SHORT).show();
                loadTalleres();
            }

            @Override
            public void onError(String message) {
                if (!isAdded()) return;
                Toast.makeText(requireContext(), message, Toast.LENGTH_LONG).show();
            }
        });
    }

    private void showTallerAdminDialog(@Nullable Taller existing) {
        boolean esEdicion = existing != null;
        boolean hadAdmin = esEdicion && existing.adminUsuario != null;

        ScrollView scroll = new ScrollView(requireContext());
        LinearLayout form = new LinearLayout(requireContext());
        form.setOrientation(LinearLayout.VERTICAL);
        form.setPadding(dp(18), dp(12), dp(18), dp(12));

        TextView tvDialogErr = new TextView(requireContext());
        tvDialogErr.setBackgroundResource(R.drawable.bg_pill_red);
        tvDialogErr.setTextColor(ContextCompat.getColor(requireContext(), R.color.sos_red_dark));
        tvDialogErr.setTextSize(12f);
        tvDialogErr.setPadding(dp(10), dp(8), dp(10), dp(8));
        tvDialogErr.setVisibility(View.GONE);
        form.addView(tvDialogErr);

        form.addView(sectionHeader("1. Datos del Taller Mecánico"));

        EditText etNombre = addInput(form, "Nombre del Taller *",
                esEdicion ? existing.nombre : "", "Ej: Taller Mecánico San Martín", InputType.TYPE_CLASS_TEXT);
        EditText etCuit = addInput(form, "CUIT *",
                esEdicion ? existing.cuit : "", "Ej: 30-71458921-8", InputType.TYPE_CLASS_TEXT);
        EditText etEspecialidad = addInput(form, "Especialidad *",
                esEdicion ? existing.especialidad : "Inyección Electrónica, Frenos y Distribución",
                "Inyección, Frenos, Mecánica Integral", InputType.TYPE_CLASS_TEXT);
        EditText etHorario = addInput(form, "Horario de Atención *",
                esEdicion && !existing.horarioAtencion.isEmpty()
                        ? existing.horarioAtencion
                        : "Lun a Vie 08:00 - 18:30 / Sáb 08:30 - 13:00",
                "Lun a Vie 08:00 - 18:30", InputType.TYPE_CLASS_TEXT);
        EditText etTelefono = addInput(form, "Teléfono del Taller *",
                esEdicion ? existing.telefono : "", "+54 11 4522-8900", InputType.TYPE_CLASS_PHONE);
        EditText etEmail = addInput(form, "Email Institucional *",
                esEdicion ? existing.email : "", "contacto@taller.com.ar",
                InputType.TYPE_CLASS_TEXT | InputType.TYPE_TEXT_VARIATION_EMAIL_ADDRESS);

        form.addView(fieldLabel("Estado Inicial"));
        Spinner spEstado = new Spinner(requireContext());
        ArrayAdapter<String> estAdapter = new ArrayAdapter<>(requireContext(),
                android.R.layout.simple_spinner_item, ESTADOS_LABELS);
        estAdapter.setDropDownViewResource(android.R.layout.simple_spinner_dropdown_item);
        spEstado.setAdapter(estAdapter);
        int estIdx = 0;
        if (esEdicion && existing.estado != null) {
            for (int i = 0; i < ESTADOS.length; i++) {
                if (ESTADOS[i].equalsIgnoreCase(existing.estado)) {
                    estIdx = i;
                    break;
                }
            }
        }
        spEstado.setSelection(estIdx);
        form.addView(spEstado);

        EditText etDireccion = addInput(form, "Dirección Postal *",
                esEdicion ? existing.direccion : "", "Ej: Av. San Martín 2850, CABA", InputType.TYPE_CLASS_TEXT);

        // Coordenadas + botón geocodificar
        LinearLayout coordHeader = new LinearLayout(requireContext());
        coordHeader.setOrientation(LinearLayout.HORIZONTAL);
        coordHeader.setGravity(Gravity.CENTER_VERTICAL);
        LinearLayout.LayoutParams chLp = new LinearLayout.LayoutParams(
                LinearLayout.LayoutParams.MATCH_PARENT, LinearLayout.LayoutParams.WRAP_CONTENT);
        chLp.topMargin = dp(8);
        coordHeader.setLayoutParams(chLp);

        TextView tvCoordLbl = new TextView(requireContext());
        tvCoordLbl.setText("Ubicación (Latitud / Longitud)");
        tvCoordLbl.setTextSize(11.5f);
        tvCoordLbl.setTypeface(null, android.graphics.Typeface.BOLD);
        tvCoordLbl.setTextColor(ContextCompat.getColor(requireContext(), R.color.ink_secondary));
        tvCoordLbl.setLayoutParams(new LinearLayout.LayoutParams(0, LinearLayout.LayoutParams.WRAP_CONTENT, 1f));
        coordHeader.addView(tvCoordLbl);

        TextView btnGeo = new TextView(requireContext());
        btnGeo.setText("◎ Autocompletar Lat/Lng");
        btnGeo.setTextSize(11.5f);
        btnGeo.setTypeface(null, android.graphics.Typeface.BOLD);
        btnGeo.setTextColor(ContextCompat.getColor(requireContext(), R.color.indigo_600));
        btnGeo.setPadding(dp(8), dp(4), dp(8), dp(4));
        btnGeo.setBackgroundResource(R.drawable.bg_pill_blue);
        coordHeader.addView(btnGeo);
        form.addView(coordHeader);

        LinearLayout coordRow = new LinearLayout(requireContext());
        coordRow.setOrientation(LinearLayout.HORIZONTAL);
        EditText etLat = new EditText(requireContext());
        etLat.setHint("Latitud");
        etLat.setInputType(InputType.TYPE_CLASS_NUMBER | InputType.TYPE_NUMBER_FLAG_DECIMAL | InputType.TYPE_NUMBER_FLAG_SIGNED);
        etLat.setText(esEdicion ? String.format(Locale.US, "%.6f", existing.latitud) : "-34.594200");
        LinearLayout.LayoutParams latLp = new LinearLayout.LayoutParams(0, LinearLayout.LayoutParams.WRAP_CONTENT, 1f);
        latLp.rightMargin = dp(8);
        etLat.setLayoutParams(latLp);

        EditText etLng = new EditText(requireContext());
        etLng.setHint("Longitud");
        etLng.setInputType(InputType.TYPE_CLASS_NUMBER | InputType.TYPE_NUMBER_FLAG_DECIMAL | InputType.TYPE_NUMBER_FLAG_SIGNED);
        etLng.setText(esEdicion ? String.format(Locale.US, "%.6f", existing.longitud) : "-58.468200");
        etLng.setLayoutParams(new LinearLayout.LayoutParams(0, LinearLayout.LayoutParams.WRAP_CONTENT, 1f));
        coordRow.addView(etLat);
        coordRow.addView(etLng);
        form.addView(coordRow);

        btnGeo.setOnClickListener(v -> {
            String dir = etDireccion.getText().toString().trim();
            if (dir.isEmpty()) {
                tvDialogErr.setText("Escribí primero la dirección del taller para buscar sus coordenadas.");
                tvDialogErr.setVisibility(View.VISIBLE);
                return;
            }
            tvDialogErr.setVisibility(View.GONE);
            btnGeo.setEnabled(false);
            btnGeo.setText("Buscando...");
            geocodeDireccion(dir, (lat, lng) -> {
                if (!isAdded()) return;
                btnGeo.setEnabled(true);
                btnGeo.setText("◎ Autocompletar Lat/Lng");
                if (lat != null && lng != null) {
                    etLat.setText(String.format(Locale.US, "%.6f", lat));
                    etLng.setText(String.format(Locale.US, "%.6f", lng));
                    Toast.makeText(requireContext(), "Coordenadas completadas", Toast.LENGTH_SHORT).show();
                } else {
                    tvDialogErr.setText("No se encontraron coordenadas exactas para esa dirección. Podés cargarlas manualmente.");
                    tvDialogErr.setVisibility(View.VISIBLE);
                }
            });
        });

        LinearLayout ratingRow = new LinearLayout(requireContext());
        ratingRow.setOrientation(LinearLayout.HORIZONTAL);
        LinearLayout colCalif = new LinearLayout(requireContext());
        colCalif.setOrientation(LinearLayout.VERTICAL);
        LinearLayout.LayoutParams c1 = new LinearLayout.LayoutParams(0, LinearLayout.LayoutParams.WRAP_CONTENT, 1f);
        c1.rightMargin = dp(8);
        colCalif.setLayoutParams(c1);
        EditText etCalif = addInput(colCalif, "Calificación (1.0 - 5.0)",
                esEdicion ? String.format(Locale.US, "%.1f", existing.calificacionPromedio) : "4.9",
                "4.9", InputType.TYPE_CLASS_NUMBER | InputType.TYPE_NUMBER_FLAG_DECIMAL);

        LinearLayout colTot = new LinearLayout(requireContext());
        colTot.setOrientation(LinearLayout.VERTICAL);
        colTot.setLayoutParams(new LinearLayout.LayoutParams(0, LinearLayout.LayoutParams.WRAP_CONTENT, 1f));
        EditText etTotalCalif = addInput(colTot, "Reseñas iniciales",
                esEdicion ? String.valueOf(existing.totalCalificaciones) : "0",
                "0", InputType.TYPE_CLASS_NUMBER);

        ratingRow.addView(colCalif);
        ratingRow.addView(colTot);
        form.addView(ratingRow);

        // Section 2: Admin Usuario
        String adminHeader = (esEdicion && !hadAdmin)
                ? "2. Asignar Usuario Administrador (Opcional)"
                : "2. Usuario Administrador del Taller (admin_taller)";
        form.addView(sectionHeader(adminHeader));

        String reqStar = (!esEdicion || hadAdmin) ? " *" : "";
        EditText etAdminNombre = addInput(form, "Nombre y Apellido del Responsable" + reqStar,
                hadAdmin ? existing.adminUsuario.nombreCompleto : "",
                "Ej: Martín Rodríguez", InputType.TYPE_CLASS_TEXT);
        EditText etAdminUser = addInput(form, "Nombre de Usuario (Username)" + reqStar,
                hadAdmin ? existing.adminUsuario.username : "",
                "Ej: admin_sanmartin", InputType.TYPE_CLASS_TEXT);
        EditText etAdminEmail = addInput(form, "Email de Inicio de Sesión" + reqStar,
                hadAdmin ? existing.adminUsuario.email : "",
                "martin@tallersanmartin.com.ar",
                InputType.TYPE_CLASS_TEXT | InputType.TYPE_TEXT_VARIATION_EMAIL_ADDRESS);
        EditText etAdminTel = addInput(form, "Teléfono del Admin (Opcional)",
                hadAdmin ? existing.adminUsuario.telefono : "",
                "Usa el del taller si queda vacío", InputType.TYPE_CLASS_PHONE);
        EditText etAdminPass = addInput(form,
                esEdicion ? "Nueva Contraseña (Opcional, mín. 6)" : "Contraseña Inicial *",
                esEdicion ? "" : "autohub123",
                esEdicion ? "Dejar vacío para no cambiar" : "Mínimo 6 caracteres",
                InputType.TYPE_CLASS_TEXT | InputType.TYPE_TEXT_VARIATION_PASSWORD);

        scroll.addView(form);

        AlertDialog dialog = new MaterialAlertDialogBuilder(requireContext())
                .setTitle(esEdicion ? ("Modificar taller: " + existing.nombre) : "Nuevo taller y administrador")
                .setView(scroll)
                .setNegativeButton("Cancelar", null)
                .setPositiveButton(esEdicion ? "Guardar" : "Crear", null)
                .create();

        dialog.setOnShowListener(dlg -> {
            android.widget.Button btnSave = dialog.getButton(AlertDialog.BUTTON_POSITIVE);
            btnSave.setOnClickListener(v -> {
                tvDialogErr.setVisibility(View.GONE);

                String nombre = etNombre.getText().toString().trim();
                String cuit = etCuit.getText().toString().trim();
                String esp = etEspecialidad.getText().toString().trim();
                String horario = etHorario.getText().toString().trim();
                String tel = etTelefono.getText().toString().trim();
                String email = etEmail.getText().toString().trim();
                String dir = etDireccion.getText().toString().trim();
                String estadoVal = ESTADOS[Math.max(0, spEstado.getSelectedItemPosition())];
                double lat = UiFormatters.parseDouble(etLat.getText().toString(), Double.NaN);
                double lng = UiFormatters.parseDouble(etLng.getText().toString(), Double.NaN);
                double calif = UiFormatters.parseDouble(etCalif.getText().toString(), Double.NaN);
                int totalCalif = UiFormatters.parseInt(etTotalCalif.getText().toString(), -1);

                String validationError = null;
                if (nombre.isEmpty() || cuit.isEmpty() || esp.isEmpty() || horario.isEmpty()
                        || tel.isEmpty() || email.isEmpty() || dir.isEmpty()) {
                    validationError = "Completá todos los datos obligatorios del taller (*).";
                } else if (nombre.length() > 150 || esp.length() > 150 || dir.length() > 200
                        || cuit.length() > 30 || horario.length() > 100 || tel.length() > 50 || email.length() > 120) {
                    validationError = "Alguno de los campos del taller supera el largo máximo permitido.";
                } else if (Double.isNaN(lat) || Double.isNaN(lng) || lat < -90 || lat > 90 || lng < -180 || lng > 180) {
                    validationError = "Ingresá coordenadas de latitud (-90 a 90) y longitud (-180 a 180) válidas.";
                } else if (Double.isNaN(calif) || calif < 1.0 || calif > 5.0) {
                    validationError = "La calificación promedio debe estar entre 1.0 y 5.0.";
                } else if (totalCalif < 0) {
                    validationError = "El total de reseñas no puede ser negativo.";
                }

                String aNombre = etAdminNombre.getText().toString().trim();
                String aUser = etAdminUser.getText().toString().trim();
                String aEmail = etAdminEmail.getText().toString().trim();
                String aTel = etAdminTel.getText().toString().trim();
                String aPass = etAdminPass.getText().toString();

                boolean anyAdminEntered = !aNombre.isEmpty() || !aUser.isEmpty() || !aEmail.isEmpty() || !aPass.isEmpty();
                boolean requireAdmin = !esEdicion || hadAdmin || anyAdminEntered;

                if (validationError == null && requireAdmin) {
                    if (aNombre.isEmpty() || aUser.isEmpty() || aEmail.isEmpty()) {
                        validationError = "Completá nombre, usuario y email del administrador.";
                    } else if (aUser.length() > 80 || aNombre.length() > 120 || aEmail.length() > 120 || aTel.length() > 50) {
                        validationError = "Alguno de los campos del administrador supera el largo máximo permitido.";
                    } else if ((!esEdicion || !hadAdmin) && aPass.isEmpty()) {
                        validationError = "Ingresá una contraseña inicial para el administrador.";
                    } else if (!aPass.isEmpty() && aPass.length() < 6) {
                        validationError = "La contraseña del administrador debe tener al menos 6 caracteres.";
                    }
                }

                if (validationError != null) {
                    tvDialogErr.setText(validationError);
                    tvDialogErr.setVisibility(View.VISIBLE);
                    scroll.smoothScrollTo(0, 0);
                    return;
                }

                double latRounded = Math.round(lat * 1_000_000.0) / 1_000_000.0;
                double lngRounded = Math.round(lng * 1_000_000.0) / 1_000_000.0;
                double califRounded = Math.round(calif * 10.0) / 10.0;

                JSONObject payload = new JSONObject();
                try {
                    payload.put("nombre", nombre);
                    payload.put("cuit", cuit);
                    payload.put("especialidad", esp);
                    payload.put("horario_atencion", horario);
                    payload.put("telefono", tel);
                    payload.put("email", email);
                    payload.put("estado", estadoVal);
                    payload.put("direccion", dir);
                    payload.put("latitud", latRounded);
                    payload.put("longitud", lngRounded);
                    payload.put("calificacion_promedio", califRounded);
                    payload.put("total_calificaciones", totalCalif);

                    if (requireAdmin) {
                        JSONObject adminObj = new JSONObject();
                        adminObj.put("nombre_completo", aNombre);
                        adminObj.put("username", aUser);
                        adminObj.put("email", aEmail);
                        adminObj.put("telefono", aTel.isEmpty() ? tel : aTel);
                        if (!aPass.isEmpty()) {
                            adminObj.put("password", aPass);
                        }
                        payload.put("admin_usuario", adminObj);
                    }
                } catch (Exception ignored) {}

                btnSave.setEnabled(false);
                ApiClient.Callback<JSONObject> cb = new ApiClient.Callback<JSONObject>() {
                    @Override
                    public void onSuccess(JSONObject data) {
                        if (!isAdded()) return;
                        btnSave.setEnabled(true);
                        dialog.dismiss();
                        String msg = esEdicion
                                ? "Taller \"" + nombre + "\" actualizado."
                                : "Taller \"" + nombre + "\" y admin \"" + aUser + "\" creados.";
                        Toast.makeText(requireContext(), msg, Toast.LENGTH_LONG).show();
                        loadTalleres();
                    }

                    @Override
                    public void onError(String message) {
                        if (!isAdded()) return;
                        btnSave.setEnabled(true);
                        tvDialogErr.setText(message);
                        tvDialogErr.setVisibility(View.VISIBLE);
                        scroll.smoothScrollTo(0, 0);
                    }
                };

                if (esEdicion) {
                    api.updateTaller(existing.id, payload, cb);
                } else {
                    api.addTaller(payload, cb);
                }
            });
        });

        dialog.show();
    }

    private interface GeocodeCallback {
        void onResult(@Nullable Double lat, @Nullable Double lng);
    }

    private void geocodeDireccion(String query, GeocodeCallback cb) {
        Executors.newSingleThreadExecutor().execute(() -> {
            Double lat = null;
            Double lng = null;
            try {
                String encoded = URLEncoder.encode(query, StandardCharsets.UTF_8.name());
                String urlStr = "https://api.mapbox.com/geocoding/v5/mapbox.places/" + encoded
                        + ".json?country=ar&limit=1&access_token=" + MAPBOX_TOKEN;
                HttpURLConnection conn = (HttpURLConnection) new URL(urlStr).openConnection();
                conn.setConnectTimeout(6000);
                conn.setReadTimeout(6000);
                if (conn.getResponseCode() == 200) {
                    BufferedReader br = new BufferedReader(new InputStreamReader(conn.getInputStream(), StandardCharsets.UTF_8));
                    StringBuilder sb = new StringBuilder();
                    String line;
                    while ((line = br.readLine()) != null) sb.append(line);
                    br.close();
                    JSONObject obj = new JSONObject(sb.toString());
                    JSONArray features = obj.optJSONArray("features");
                    if (features != null && features.length() > 0) {
                        JSONArray center = features.getJSONObject(0).optJSONArray("center");
                        if (center != null && center.length() >= 2) {
                            lng = center.getDouble(0);
                            lat = center.getDouble(1);
                        }
                    }
                }
                conn.disconnect();
            } catch (Exception ignored) {}

            if ((lat == null || lng == null) && isAdded()) {
                try {
                    Geocoder geocoder = new Geocoder(requireContext(), new Locale("es", "AR"));
                    List<Address> list = geocoder.getFromLocationName(query + ", Argentina", 1);
                    if (list != null && !list.isEmpty()) {
                        lat = list.get(0).getLatitude();
                        lng = list.get(0).getLongitude();
                    }
                } catch (Exception ignored) {}
            }

            Double fLat = lat;
            Double fLng = lng;
            new Handler(Looper.getMainLooper()).post(() -> cb.onResult(fLat, fLng));
        });
    }

    private View sectionHeader(String text) {
        TextView tv = new TextView(requireContext());
        tv.setText(text);
        tv.setTextSize(13f);
        tv.setTypeface(null, android.graphics.Typeface.BOLD);
        tv.setTextColor(ContextCompat.getColor(requireContext(), R.color.indigo_600));
        tv.setPadding(0, dp(14), 0, dp(4));
        return tv;
    }

    private View fieldLabel(String text) {
        TextView lbl = new TextView(requireContext());
        lbl.setText(text);
        lbl.setTextSize(11.5f);
        lbl.setTypeface(null, android.graphics.Typeface.BOLD);
        lbl.setTextColor(ContextCompat.getColor(requireContext(), R.color.ink_secondary));
        lbl.setPadding(0, dp(8), 0, dp(2));
        return lbl;
    }

    private EditText addInput(LinearLayout parent, String label, String value, String hint, int inputType) {
        parent.addView(fieldLabel(label));
        EditText et = new EditText(requireContext());
        et.setHint(hint);
        et.setInputType(inputType);
        et.setText(value != null ? value : "");
        et.setTextSize(13.5f);
        parent.addView(et);
        return et;
    }

    private int dp(int v) {
        return Math.round(v * getResources().getDisplayMetrics().density);
    }
}
