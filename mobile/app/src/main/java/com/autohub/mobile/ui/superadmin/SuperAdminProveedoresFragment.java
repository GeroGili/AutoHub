package com.autohub.mobile.ui.superadmin;

import android.os.Bundle;
import android.text.InputType;
import android.view.Gravity;
import android.view.LayoutInflater;
import android.view.View;
import android.view.ViewGroup;
import android.widget.AdapterView;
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
import com.autohub.mobile.data.GeoHelper;
import com.autohub.mobile.data.UiFormatters;
import com.autohub.mobile.model.ProveedorAsistencia;
import com.autohub.mobile.model.Rubro;
import com.autohub.mobile.model.User;
import com.autohub.mobile.ui.common.Refreshable;
import com.google.android.material.button.MaterialButton;
import com.google.android.material.card.MaterialCardView;
import com.google.android.material.dialog.MaterialAlertDialogBuilder;

import org.json.JSONArray;
import org.json.JSONObject;

import java.util.ArrayList;
import java.util.List;
import java.util.Locale;

/**
 * Super Admin screen for creating, editing, and toggling roadside assistance (SOS) providers and their Rubros.
 */
public class SuperAdminProveedoresFragment extends Fragment implements Refreshable {
    private static final String[] ESTADOS = {"disponible", "ocupado", "inactivo"};
    private static final String[] ESTADOS_LABELS = {"Disponible", "Ocupado", "Inactivo"};

    private ApiClient api;
    private User currentUser;
    private SwipeRefreshLayout swipe;
    private TextView tvError;
    private LinearLayout container;

    private List<ProveedorAsistencia> allProveedores = new ArrayList<>();
    private List<Rubro> allRubros = new ArrayList<>();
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
        currentUser = api.getSession().getUser();

        swipe = view.findViewById(R.id.swipeListRoot);
        TextView tvTitle = view.findViewById(R.id.tvListHeaderTitle);
        TextView tvSubtitle = view.findViewById(R.id.tvListHeaderSubtitle);
        tvError = view.findViewById(R.id.tvListError);
        container = view.findViewById(R.id.containerListCards);
        LinearLayout actions = view.findViewById(R.id.layoutHeaderActions);

        tvTitle.setText("Prestadores SOS y Rubros");
        tvSubtitle.setText("Clasificador de rubros SOS, alta de centrales de auxilio y usuario de acceso.");

        actions.setVisibility(View.VISIBLE);
        actions.setOrientation(LinearLayout.VERTICAL);

        MaterialButton btnNew = new MaterialButton(requireContext());
        btnNew.setText("+ Nuevo prestador SOS");
        btnNew.setAllCaps(false);
        btnNew.setCornerRadius(dp(12));
        btnNew.setBackgroundColor(ContextCompat.getColor(requireContext(), R.color.sos_red));
        btnNew.setTextColor(ContextCompat.getColor(requireContext(), R.color.white));
        btnNew.setOnClickListener(v -> showProveedorDialog(null));
        actions.addView(btnNew, new LinearLayout.LayoutParams(
                LinearLayout.LayoutParams.MATCH_PARENT, LinearLayout.LayoutParams.WRAP_CONTENT));

        MaterialButton btnRubros = new MaterialButton(requireContext(), null,
                com.google.android.material.R.attr.materialButtonOutlinedStyle);
        btnRubros.setText("Clasificador de Rubros SOS");
        btnRubros.setAllCaps(false);
        btnRubros.setCornerRadius(dp(12));
        btnRubros.setTextColor(ContextCompat.getColor(requireContext(), R.color.sos_red_dark));
        LinearLayout.LayoutParams brLp = new LinearLayout.LayoutParams(
                LinearLayout.LayoutParams.MATCH_PARENT, LinearLayout.LayoutParams.WRAP_CONTENT);
        brLp.topMargin = dp(6);
        btnRubros.setLayoutParams(brLp);
        btnRubros.setOnClickListener(v -> {
            int adminId = currentUser != null ? currentUser.id : 0;
            RubrosManagerDialog.show(requireContext(), api, adminId, "prestador", this::loadAll);
        });
        actions.addView(btnRubros);

        swipe.setOnRefreshListener(this::loadAll);
        loadAll();
    }

    @Override
    public void refreshData() {
        loadAll();
    }

    private void loadAll() {
        if (!isAdded()) return;
        swipe.setRefreshing(true);
        tvError.setVisibility(View.GONE);
        api.getRubros(false, "prestador", new ApiClient.Callback<JSONArray>() {
            @Override
            public void onSuccess(JSONArray data) {
                if (!isAdded()) return;
                allRubros = Rubro.listFromJson(data);
            }

            @Override
            public void onError(String message) {}
        });

        api.getProveedores(new ApiClient.Callback<JSONArray>() {
            @Override
            public void onSuccess(JSONArray data) {
                if (!isAdded()) return;
                swipe.setRefreshing(false);
                allProveedores = ProveedorAsistencia.listFromJson(data);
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

        int countDisp = 0;
        int countOcup = 0;
        int countInact = 0;
        for (ProveedorAsistencia p : allProveedores) {
            if ("ocupado".equalsIgnoreCase(p.estado)) countOcup++;
            else if ("inactivo".equalsIgnoreCase(p.estado)) countInact++;
            else countDisp++;
        }

        container.addView(buildFilterBar(allProveedores.size(), countDisp, countOcup, countInact));

        List<ProveedorAsistencia> filtered = new ArrayList<>();
        for (ProveedorAsistencia p : allProveedores) {
            if ("todos".equals(activeFilter) || activeFilter.equalsIgnoreCase(p.estado)) {
                filtered.add(p);
            }
        }

        if (filtered.isEmpty()) {
            TextView empty = new TextView(requireContext());
            empty.setText("No hay prestadores de auxilio para mostrar en este filtro.");
            empty.setTextSize(13f);
            empty.setTextColor(ContextCompat.getColor(requireContext(), R.color.ink_muted));
            empty.setPadding(dp(8), dp(24), dp(8), dp(24));
            empty.setGravity(Gravity.CENTER);
            container.addView(empty);
            return;
        }

        for (ProveedorAsistencia p : filtered) {
            container.addView(buildProveedorCard(p));
        }
    }

    private View buildFilterBar(int total, int disp, int ocup, int inact) {
        LinearLayout row = new LinearLayout(requireContext());
        row.setOrientation(LinearLayout.HORIZONTAL);
        LinearLayout.LayoutParams rlp = new LinearLayout.LayoutParams(
                LinearLayout.LayoutParams.MATCH_PARENT, LinearLayout.LayoutParams.WRAP_CONTENT);
        rlp.bottomMargin = dp(10);
        row.setLayoutParams(rlp);

        String[][] chips = {
                {"todos", "Todos (" + total + ")"},
                {"disponible", "Disp. (" + disp + ")"},
                {"ocupado", "Ocup. (" + ocup + ")"},
                {"inactivo", "Inact. (" + inact + ")"}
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
            pill.setPadding(dp(8), dp(7), dp(8), dp(7));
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

    private View buildProveedorCard(ProveedorAsistencia p) {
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

        // Header: Name + Status Pill
        LinearLayout topRow = new LinearLayout(requireContext());
        topRow.setOrientation(LinearLayout.HORIZONTAL);
        topRow.setGravity(Gravity.CENTER_VERTICAL);

        TextView tvName = new TextView(requireContext());
        tvName.setText(p.nombre);
        tvName.setTextSize(15.5f);
        tvName.setTypeface(null, android.graphics.Typeface.BOLD);
        tvName.setTextColor(ContextCompat.getColor(requireContext(), R.color.ink_primary));
        tvName.setLayoutParams(new LinearLayout.LayoutParams(0, LinearLayout.LayoutParams.WRAP_CONTENT, 1f));
        topRow.addView(tvName);

        TextView tvEstado = new TextView(requireContext());
        String est = p.estado != null ? p.estado.toLowerCase(Locale.ROOT) : "disponible";
        tvEstado.setText(est.toUpperCase(Locale.ROOT));
        tvEstado.setTextSize(10f);
        tvEstado.setTypeface(null, android.graphics.Typeface.BOLD);
        tvEstado.setPadding(dp(9), dp(4), dp(9), dp(4));
        if ("ocupado".equals(est)) {
            tvEstado.setBackgroundResource(R.drawable.bg_pill_amber);
            tvEstado.setTextColor(ContextCompat.getColor(requireContext(), R.color.warning_amber_dark));
        } else if ("inactivo".equals(est)) {
            tvEstado.setBackgroundResource(R.drawable.bg_pill_red);
            tvEstado.setTextColor(ContextCompat.getColor(requireContext(), R.color.sos_red_dark));
        } else {
            tvEstado.setBackgroundResource(R.drawable.bg_pill_emerald);
            tvEstado.setTextColor(ContextCompat.getColor(requireContext(), R.color.success_emerald));
        }
        topRow.addView(tvEstado);
        body.addView(topRow);

        // Rubro badge
        if (p.rubroNombre != null && !p.rubroNombre.isEmpty()) {
            TextView tvRubro = new TextView(requireContext());
            tvRubro.setText(p.rubroNombre);
            tvRubro.setTextSize(11f);
            tvRubro.setTypeface(null, android.graphics.Typeface.BOLD);
            tvRubro.setTextColor(ContextCompat.getColor(requireContext(), R.color.sos_red_dark));
            tvRubro.setBackgroundResource(R.drawable.bg_pill_red);
            tvRubro.setPadding(dp(8), dp(3), dp(8), dp(3));
            LinearLayout.LayoutParams rlp = new LinearLayout.LayoutParams(
                    LinearLayout.LayoutParams.WRAP_CONTENT, LinearLayout.LayoutParams.WRAP_CONTENT);
            rlp.topMargin = dp(5);
            tvRubro.setLayoutParams(rlp);
            body.addView(tvRubro);
        }

        // Metrics: Moviles disponibles
        TextView tvMeta = new TextView(requireContext());
        tvMeta.setText(p.unidadesDisponibles + " móviles disponibles");
        tvMeta.setTextSize(12f);
        tvMeta.setTypeface(null, android.graphics.Typeface.BOLD);
        tvMeta.setTextColor(ContextCompat.getColor(requireContext(), R.color.ink_secondary));
        tvMeta.setPadding(0, dp(4), 0, 0);
        body.addView(tvMeta);

        // Services
        if (!p.tiposServicio.isEmpty()) {
            TextView tvServ = new TextView(requireContext());
            tvServ.setText(p.tiposServicio);
            tvServ.setTextSize(12f);
            tvServ.setTextColor(ContextCompat.getColor(requireContext(), R.color.ink_secondary));
            tvServ.setPadding(0, dp(4), 0, 0);
            body.addView(tvServ);
        }

        // Coverage & contact
        TextView tvContact = new TextView(requireContext());
        tvContact.setText(p.coberturaZona + "\n" + p.telefono + " • " + p.email);
        tvContact.setTextSize(11.5f);
        tvContact.setTextColor(ContextCompat.getColor(requireContext(), R.color.ink_muted));
        tvContact.setPadding(0, dp(4), 0, 0);
        body.addView(tvContact);

        // Assigned user box
        LinearLayout usrBox = new LinearLayout(requireContext());
        usrBox.setOrientation(LinearLayout.VERTICAL);
        usrBox.setBackgroundResource(R.drawable.bg_pill_slate);
        usrBox.setPadding(dp(10), dp(8), dp(10), dp(8));
        LinearLayout.LayoutParams ubLp = new LinearLayout.LayoutParams(
                LinearLayout.LayoutParams.MATCH_PARENT, LinearLayout.LayoutParams.WRAP_CONTENT);
        ubLp.topMargin = dp(8);
        usrBox.setLayoutParams(ubLp);

        TextView tvUsrLabel = new TextView(requireContext());
        tvUsrLabel.setText("Usuario de acceso (provedor_asistencia)");
        tvUsrLabel.setTextSize(10.5f);
        tvUsrLabel.setTypeface(null, android.graphics.Typeface.BOLD);
        tvUsrLabel.setTextColor(ContextCompat.getColor(requireContext(), R.color.brand_blue_dark));
        usrBox.addView(tvUsrLabel);

        TextView tvUsrVal = new TextView(requireContext());
        if (p.adminUsuario != null) {
            String telExtra = (p.adminUsuario.telefono != null && !p.adminUsuario.telefono.isEmpty())
                    ? " • " + p.adminUsuario.telefono : "";
            tvUsrVal.setText(p.adminUsuario.nombreCompleto + "\n" + p.adminUsuario.email + telExtra);
            tvUsrVal.setTextColor(ContextCompat.getColor(requireContext(), R.color.ink_primary));
        } else {
            tvUsrVal.setText("Sin usuario asignado (tocá Modificar para vincular uno)");
            tvUsrVal.setTextColor(ContextCompat.getColor(requireContext(), R.color.ink_muted));
        }
        tvUsrVal.setTextSize(12f);
        tvUsrVal.setPadding(0, dp(2), 0, 0);
        usrBox.addView(tvUsrVal);
        body.addView(usrBox);

        // Action row
        LinearLayout actionRow = new LinearLayout(requireContext());
        actionRow.setOrientation(LinearLayout.HORIZONTAL);
        LinearLayout.LayoutParams arLp = new LinearLayout.LayoutParams(
                LinearLayout.LayoutParams.MATCH_PARENT, LinearLayout.LayoutParams.WRAP_CONTENT);
        arLp.topMargin = dp(10);
        actionRow.setLayoutParams(arLp);

        if ("disponible".equals(est)) {
            actionRow.addView(buildActionBtn("Desactivar", R.color.sos_red_dark, R.drawable.bg_pill_red,
                    () -> updateEstado(p.id, "inactivo")));
        } else {
            actionRow.addView(buildActionBtn("Habilitar", R.color.success_emerald, R.drawable.bg_pill_emerald,
                    () -> updateEstado(p.id, "disponible")));
        }
        actionRow.addView(buildActionBtn("Modificar", R.color.ink_primary, R.drawable.bg_pill_slate,
                () -> showProveedorDialog(p)));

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

    private void updateEstado(int proveedorId, String nuevoEstado) {
        JSONObject body = new JSONObject();
        try {
            if (currentUser != null) body.put("admin_user_id", currentUser.id);
            body.put("estado", nuevoEstado);
        } catch (Exception ignored) {}
        api.updateProveedor(proveedorId, body, new ApiClient.Callback<JSONObject>() {
            @Override
            public void onSuccess(JSONObject data) {
                if (!isAdded()) return;
                Toast.makeText(requireContext(), "Estado actualizado a " + nuevoEstado, Toast.LENGTH_SHORT).show();
                loadAll();
            }

            @Override
            public void onError(String message) {
                if (!isAdded()) return;
                Toast.makeText(requireContext(), message, Toast.LENGTH_LONG).show();
            }
        });
    }

    private void showProveedorDialog(@Nullable ProveedorAsistencia existing) {
        boolean esEdicion = existing != null;
        boolean hadUser = esEdicion && existing.adminUsuario != null;
        Integer currentRubroId = esEdicion ? existing.rubroId : null;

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

        form.addView(sectionHeader("1. Datos Operativos del Prestador SOS", R.color.sos_red_dark));

        EditText etNombre = addInput(form, "Nombre de la Empresa / Central *",
                esEdicion ? existing.nombre : "", "Ej: Grúas Express AMBA", InputType.TYPE_CLASS_TEXT);
        EditText etZona = addInput(form, "Zona de Cobertura / Base *",
                esEdicion && !existing.coberturaZona.isEmpty() ? existing.coberturaZona : "CABA y Zona Norte AMBA",
                "Ej: Av. General Paz y Panamericana, CABA", InputType.TYPE_CLASS_TEXT);
        EditText etTelefono = addInput(form, "Teléfono de Emergencias *",
                esEdicion ? existing.telefono : "", "+54 11 4555-8900", InputType.TYPE_CLASS_PHONE);
        EditText etEmail = addInput(form, "Email Comercial *",
                esEdicion ? existing.email : "", "operaciones@gruasexpress.com",
                InputType.TYPE_CLASS_TEXT | InputType.TYPE_TEXT_VARIATION_EMAIL_ADDRESS);

        // Rubro selector BEFORE Tipos de Servicio
        form.addView(fieldLabel("Rubro *"));
        Spinner spRubro = new Spinner(requireContext());
        form.addView(spRubro);

        TextView tvRubroHint = new TextView(requireContext());
        tvRubroHint.setTextSize(11f);
        tvRubroHint.setTextColor(ContextCompat.getColor(requireContext(), R.color.ink_muted));
        tvRubroHint.setPadding(0, dp(2), 0, dp(2));
        form.addView(tvRubroHint);

        List<Rubro> selectableRubros = new ArrayList<>();
        Runnable populateRubrosSpinner = () -> {
            selectableRubros.clear();
            List<String> labels = new ArrayList<>();
            labels.add("— Seleccioná un rubro —");
            int selectedPos = 0;
            for (Rubro r : allRubros) {
                boolean applies = "prestador".equalsIgnoreCase(r.tipo) || "ambos".equalsIgnoreCase(r.tipo);
                boolean isCurrent = currentRubroId != null && currentRubroId == r.id;
                if (applies && (r.activo || isCurrent)) {
                    selectableRubros.add(r);
                    labels.add(r.activo ? r.nombre : (r.nombre + " (Inactivo)"));
                    if (isCurrent) {
                        selectedPos = selectableRubros.size();
                    }
                }
            }
            ArrayAdapter<String> rubAdapter = new ArrayAdapter<>(requireContext(),
                    android.R.layout.simple_spinner_item, labels);
            rubAdapter.setDropDownViewResource(android.R.layout.simple_spinner_dropdown_item);
            spRubro.setAdapter(rubAdapter);
            spRubro.setSelection(selectedPos);
            if (selectableRubros.isEmpty()) {
                tvRubroHint.setText("No hay rubros activos. Creá uno desde el Clasificador de Rubros SOS.");
            }
        };
        populateRubrosSpinner.run();

        spRubro.setOnItemSelectedListener(new AdapterView.OnItemSelectedListener() {
            @Override
            public void onItemSelected(AdapterView<?> parent, View view, int position, long id) {
                if (position > 0 && position <= selectableRubros.size()) {
                    String desc = selectableRubros.get(position - 1).descripcion;
                    tvRubroHint.setText(desc != null && !desc.isEmpty() ? desc : "");
                } else {
                    tvRubroHint.setText(selectableRubros.isEmpty()
                            ? "No hay rubros activos. Creá uno desde el Clasificador de Rubros SOS."
                            : "Elegí primero el rubro antes de cargar los tipos de servicio.");
                }
            }

            @Override
            public void onNothingSelected(AdapterView<?> parent) {}
        });

        api.getRubros(false, "prestador", new ApiClient.Callback<JSONArray>() {
            @Override
            public void onSuccess(JSONArray data) {
                if (!isAdded()) return;
                allRubros = Rubro.listFromJson(data);
                populateRubrosSpinner.run();
            }

            @Override
            public void onError(String message) {}
        });

        EditText etServicios = addInput(form, "Tipos de Servicio *",
                esEdicion ? existing.tiposServicio : "",
                "Ej: Grúa de plataforma, Auxilio batería, Neumáticos...", InputType.TYPE_CLASS_TEXT);

        form.addView(fieldLabel("Estado"));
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

        EditText etUnidades = addInput(form, "Móviles disponibles",
                esEdicion ? String.valueOf(existing.unidadesDisponibles) : "4",
                "4", InputType.TYPE_CLASS_NUMBER);

        // Coordenadas + botón ubicar
        LinearLayout coordHeader = new LinearLayout(requireContext());
        coordHeader.setOrientation(LinearLayout.HORIZONTAL);
        coordHeader.setGravity(Gravity.CENTER_VERTICAL);
        LinearLayout.LayoutParams chLp = new LinearLayout.LayoutParams(
                LinearLayout.LayoutParams.MATCH_PARENT, LinearLayout.LayoutParams.WRAP_CONTENT);
        chLp.topMargin = dp(8);
        coordHeader.setLayoutParams(chLp);

        TextView tvCoordLbl = new TextView(requireContext());
        tvCoordLbl.setText("Base operativa (Latitud / Longitud)");
        tvCoordLbl.setTextSize(11.5f);
        tvCoordLbl.setTypeface(null, android.graphics.Typeface.BOLD);
        tvCoordLbl.setTextColor(ContextCompat.getColor(requireContext(), R.color.ink_secondary));
        tvCoordLbl.setLayoutParams(new LinearLayout.LayoutParams(0, LinearLayout.LayoutParams.WRAP_CONTENT, 1f));
        coordHeader.addView(tvCoordLbl);

        TextView btnGeo = new TextView(requireContext());
        btnGeo.setText("◎ Ubicar Lat/Lng");
        btnGeo.setTextSize(11.5f);
        btnGeo.setTypeface(null, android.graphics.Typeface.BOLD);
        btnGeo.setTextColor(ContextCompat.getColor(requireContext(), R.color.brand_blue_dark));
        btnGeo.setPadding(dp(8), dp(4), dp(8), dp(4));
        btnGeo.setBackgroundResource(R.drawable.bg_pill_blue);
        coordHeader.addView(btnGeo);
        form.addView(coordHeader);

        LinearLayout coordRow = new LinearLayout(requireContext());
        coordRow.setOrientation(LinearLayout.HORIZONTAL);
        EditText etLat = new EditText(requireContext());
        etLat.setHint("Latitud");
        etLat.setInputType(InputType.TYPE_CLASS_NUMBER | InputType.TYPE_NUMBER_FLAG_DECIMAL | InputType.TYPE_NUMBER_FLAG_SIGNED);
        etLat.setText(esEdicion ? String.format(Locale.US, "%.6f", existing.latitud) : "-34.608000");
        LinearLayout.LayoutParams latLp = new LinearLayout.LayoutParams(0, LinearLayout.LayoutParams.WRAP_CONTENT, 1f);
        latLp.rightMargin = dp(8);
        etLat.setLayoutParams(latLp);

        EditText etLng = new EditText(requireContext());
        etLng.setHint("Longitud");
        etLng.setInputType(InputType.TYPE_CLASS_NUMBER | InputType.TYPE_NUMBER_FLAG_DECIMAL | InputType.TYPE_NUMBER_FLAG_SIGNED);
        etLng.setText(esEdicion ? String.format(Locale.US, "%.6f", existing.longitud) : "-58.375000");
        etLng.setLayoutParams(new LinearLayout.LayoutParams(0, LinearLayout.LayoutParams.WRAP_CONTENT, 1f));
        coordRow.addView(etLat);
        coordRow.addView(etLng);
        form.addView(coordRow);

        btnGeo.setOnClickListener(v -> {
            String zona = etZona.getText().toString().trim();
            if (zona.isEmpty()) {
                tvDialogErr.setText("Escribí primero la zona o dirección base para buscar sus coordenadas.");
                tvDialogErr.setVisibility(View.VISIBLE);
                scroll.smoothScrollTo(0, 0);
                return;
            }
            tvDialogErr.setVisibility(View.GONE);
            btnGeo.setEnabled(false);
            btnGeo.setText("Buscando...");
            GeoHelper.geocodeAddress(requireContext(), zona, (lat, lng) -> {
                if (!isAdded()) return;
                btnGeo.setEnabled(true);
                btnGeo.setText("◎ Ubicar Lat/Lng");
                if (lat != null && lng != null) {
                    etLat.setText(String.format(Locale.US, "%.6f", lat));
                    etLng.setText(String.format(Locale.US, "%.6f", lng));
                    Toast.makeText(requireContext(), "Coordenadas completadas", Toast.LENGTH_SHORT).show();
                } else {
                    tvDialogErr.setText("No se encontraron coordenadas exactas para esa zona. Podés cargarlas manualmente.");
                    tvDialogErr.setVisibility(View.VISIBLE);
                    scroll.smoothScrollTo(0, 0);
                }
            });
        });

        // Section 2: User account (provedor_asistencia, no username per backend schema)
        String userHeader = (esEdicion && !hadUser)
                ? "2. Vincular Usuario de Acceso (Opcional)"
                : "2. Usuario de Acceso SOS (provedor_asistencia)";
        form.addView(sectionHeader(userHeader, R.color.brand_blue_dark));

        String reqStar = (!esEdicion || hadUser) ? " *" : "";
        EditText etUsrNombre = addInput(form, "Nombre y Apellido del Responsable" + reqStar,
                hadUser ? existing.adminUsuario.nombreCompleto : "",
                "Ej: Roberto Díaz", InputType.TYPE_CLASS_TEXT);
        EditText etUsrEmail = addInput(form, "Email de Acceso" + reqStar,
                hadUser ? existing.adminUsuario.email : "",
                "roberto@gruasexpress.com",
                InputType.TYPE_CLASS_TEXT | InputType.TYPE_TEXT_VARIATION_EMAIL_ADDRESS);
        EditText etUsrTel = addInput(form, "Teléfono Personal (Opcional)",
                hadUser ? existing.adminUsuario.telefono : "",
                "Usa el de la empresa si queda vacío", InputType.TYPE_CLASS_PHONE);
        EditText etUsrPass = addInput(form,
                esEdicion ? "Nueva Contraseña (Opcional, mín. 6)" : "Contraseña Inicial *",
                esEdicion ? "" : "autohub123",
                esEdicion ? "Dejar vacío para mantener" : "Mínimo 6 caracteres",
                InputType.TYPE_CLASS_TEXT | InputType.TYPE_TEXT_VARIATION_PASSWORD);

        scroll.addView(form);

        AlertDialog dialog = new MaterialAlertDialogBuilder(requireContext())
                .setTitle(esEdicion ? ("Modificar prestador: " + existing.nombre) : "Nuevo prestador SOS")
                .setView(scroll)
                .setNegativeButton("Cancelar", null)
                .setPositiveButton(esEdicion ? "Guardar" : "Crear", null)
                .create();

        dialog.setOnShowListener(dlg -> {
            android.widget.Button btnSave = dialog.getButton(AlertDialog.BUTTON_POSITIVE);
            btnSave.setOnClickListener(v -> {
                tvDialogErr.setVisibility(View.GONE);

                String nombre = etNombre.getText().toString().trim();
                String zona = etZona.getText().toString().trim();
                String tel = etTelefono.getText().toString().trim();
                String email = etEmail.getText().toString().trim();
                int rubroPos = spRubro.getSelectedItemPosition();
                Rubro selectedRubro = (rubroPos > 0 && rubroPos <= selectableRubros.size())
                        ? selectableRubros.get(rubroPos - 1) : null;
                String servicios = etServicios.getText().toString().trim();
                String estadoVal = ESTADOS[Math.max(0, spEstado.getSelectedItemPosition())];
                int unidades = UiFormatters.parseInt(etUnidades.getText().toString(), -1);
                double lat = UiFormatters.parseDouble(etLat.getText().toString(), Double.NaN);
                double lng = UiFormatters.parseDouble(etLng.getText().toString(), Double.NaN);

                String validationError = null;
                if (nombre.isEmpty() || zona.isEmpty() || tel.isEmpty() || email.isEmpty()) {
                    validationError = "Completá nombre, zona de cobertura, teléfono y email del prestador (*).";
                } else if (selectedRubro == null) {
                    validationError = "Debés seleccionar un rubro antes de cargar los tipos de servicio.";
                } else if (servicios.isEmpty()) {
                    validationError = "Los tipos de servicio del prestador son obligatorios.";
                } else if (nombre.length() > 150 || zona.length() > 150 || tel.length() > 50
                        || email.length() > 120 || servicios.length() > 255) {
                    validationError = "Alguno de los campos del prestador supera el largo máximo permitido.";
                } else if (unidades < 0) {
                    validationError = "La cantidad de móviles disponibles no puede ser negativa.";
                } else if (Double.isNaN(lat) || Double.isNaN(lng) || lat < -90 || lat > 90 || lng < -180 || lng > 180) {
                    validationError = "Ingresá coordenadas de latitud (-90 a 90) y longitud (-180 a 180) válidas.";
                }

                String uNombre = etUsrNombre.getText().toString().trim();
                String uEmail = etUsrEmail.getText().toString().trim();
                String uTel = etUsrTel.getText().toString().trim();
                String uPass = etUsrPass.getText().toString();

                boolean anyUsrEntered = !uNombre.isEmpty() || !uEmail.isEmpty() || !uPass.isEmpty();
                boolean requireUser = !esEdicion || hadUser || anyUsrEntered;

                if (validationError == null && requireUser) {
                    if (uNombre.isEmpty() || uEmail.isEmpty()) {
                        validationError = "Completá nombre y email de acceso del prestador.";
                    } else if (uNombre.length() > 120 || uEmail.length() > 120 || uTel.length() > 50) {
                        validationError = "Alguno de los campos del usuario supera el largo máximo permitido.";
                    } else if ((!esEdicion || !hadUser) && uPass.isEmpty()) {
                        validationError = "Ingresá una contraseña inicial para el usuario de acceso.";
                    } else if (!uPass.isEmpty() && uPass.length() < 6) {
                        validationError = "La contraseña debe tener al menos 6 caracteres.";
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

                JSONObject payload = new JSONObject();
                try {
                    if (currentUser != null) payload.put("admin_user_id", currentUser.id);
                    payload.put("nombre", nombre);
                    payload.put("cobertura_zona", zona);
                    payload.put("telefono", tel);
                    payload.put("email", email);
                    payload.put("rubro_id", selectedRubro.id);
                    payload.put("tipos_servicio", servicios);
                    payload.put("estado", estadoVal);
                    payload.put("unidades_disponibles", unidades);
                    payload.put("latitud", latRounded);
                    payload.put("longitud", lngRounded);

                    if (requireUser) {
                        JSONObject usrObj = new JSONObject();
                        usrObj.put("nombre_completo", uNombre);
                        usrObj.put("email", uEmail);
                        usrObj.put("telefono", uTel.isEmpty() ? tel : uTel);
                        if (!uPass.isEmpty()) {
                            usrObj.put("password", uPass);
                        }
                        payload.put("admin_usuario", usrObj);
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
                                ? "Prestador \"" + nombre + "\" actualizado."
                                : "Prestador \"" + nombre + "\" y usuario \"" + uEmail + "\" creados.";
                        Toast.makeText(requireContext(), msg, Toast.LENGTH_LONG).show();
                        loadAll();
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
                    api.updateProveedor(existing.id, payload, cb);
                } else {
                    api.addProveedor(payload, cb);
                }
            });
        });

        dialog.show();
    }

    private View sectionHeader(String text, int colorRes) {
        TextView tv = new TextView(requireContext());
        tv.setText(text);
        tv.setTextSize(13f);
        tv.setTypeface(null, android.graphics.Typeface.BOLD);
        tv.setTextColor(ContextCompat.getColor(requireContext(), colorRes));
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
