package com.autohub.mobile.ui.asistencia;

import android.content.Intent;
import android.content.res.ColorStateList;
import android.graphics.Typeface;
import android.graphics.drawable.GradientDrawable;
import android.os.Bundle;
import android.os.Handler;
import android.os.Looper;
import android.text.InputType;
import android.view.Gravity;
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
import com.autohub.mobile.model.ProveedorAsistencia;
import com.autohub.mobile.model.SolicitudAsistencia;
import com.autohub.mobile.model.User;
import com.autohub.mobile.ui.common.Refreshable;
import com.autohub.mobile.ui.common.SosTrackingActivity;
import com.google.android.material.button.MaterialButton;
import com.google.android.material.card.MaterialCardView;
import com.google.android.material.dialog.MaterialAlertDialogBuilder;

import org.json.JSONArray;
import org.json.JSONObject;

import java.util.ArrayList;
import java.util.List;
import java.util.Locale;

public class AsistenciaDashboardFragment extends Fragment implements Refreshable {
    private ApiClient api;
    private User user;
    private int provId = 1;

    private SwipeRefreshLayout swipe;
    private TextView tvTitle;
    private TextView tvSubtitle;
    private TextView tvError;
    private LinearLayout headerActions;
    private LinearLayout container;

    private ProveedorAsistencia proveedor;
    private final List<SolicitudAsistencia> asistencias = new ArrayList<>();
    private boolean isDialogOpen = false;

    private final Handler pollHandler = new Handler(Looper.getMainLooper());
    private final Runnable pollRunnable = new Runnable() {
        @Override
        public void run() {
            if (!isDialogOpen) {
                loadData(false);
            }
            pollHandler.postDelayed(this, 8000);
        }
    };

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
        provId = (user != null && user.proveedorId != null && user.proveedorId > 0) ? user.proveedorId : 1;

        swipe = view.findViewById(R.id.swipeListRoot);
        tvTitle = view.findViewById(R.id.tvListHeaderTitle);
        tvSubtitle = view.findViewById(R.id.tvListHeaderSubtitle);
        tvError = view.findViewById(R.id.tvListError);
        headerActions = view.findViewById(R.id.layoutHeaderActions);
        container = view.findViewById(R.id.containerListCards);

        tvTitle.setText("Central de Auxilio 24hs");
        tvSubtitle.setText("Cargando emergencias y unidades...");

        swipe.setOnRefreshListener(this::refreshData);
        refreshData();
    }

    @Override
    public void onResume() {
        super.onResume();
        pollHandler.removeCallbacks(pollRunnable);
        pollHandler.postDelayed(pollRunnable, 8000);
    }

    @Override
    public void onPause() {
        super.onPause();
        pollHandler.removeCallbacks(pollRunnable);
    }

    @Override
    public void refreshData() {
        loadData(true);
    }

    private void loadData(boolean showSpinner) {
        if (!isAdded()) return;
        if (showSpinner) swipe.setRefreshing(true);

        api.getProveedores(new ApiClient.Callback<JSONArray>() {
            @Override
            public void onSuccess(JSONArray data) {
                if (!isAdded()) return;
                List<ProveedorAsistencia> list = ProveedorAsistencia.listFromJson(data);
                ProveedorAsistencia matched = null;
                for (ProveedorAsistencia p : list) {
                    if (p.id == provId) {
                        matched = p;
                        break;
                    }
                }
                if (matched == null && !list.isEmpty()) {
                    matched = list.get(0);
                }
                proveedor = matched;
                updateHeader();
            }

            @Override
            public void onError(String message) {}
        });

        api.getAsistencias(provId, null, new ApiClient.Callback<JSONArray>() {
            @Override
            public void onSuccess(JSONArray data) {
                if (!isAdded()) return;
                swipe.setRefreshing(false);
                tvError.setVisibility(View.GONE);
                asistencias.clear();
                asistencias.addAll(SolicitudAsistencia.listFromJson(data));
                updateHeader();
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
    }

    private void updateHeader() {
        if (!isAdded()) return;
        String nombreProv = (proveedor != null && !proveedor.nombre.isEmpty())
                ? proveedor.nombre : "Central de Auxilio 24hs";
        String cobertura = (proveedor != null && !proveedor.coberturaZona.isEmpty())
                ? proveedor.coberturaZona : "CABA y AMBA";
        String rubro = (proveedor != null && !proveedor.rubroNombre.isEmpty())
                ? " • " + proveedor.rubroNombre : "";
        int unidades = proveedor != null ? proveedor.unidadesDisponibles : 4;
        String tel = (proveedor != null && !proveedor.telefono.isEmpty())
                ? proveedor.telefono : "-";
        String operador = (user != null && !user.nombreCompleto.isEmpty())
                ? user.nombreCompleto : "Operador";

        tvTitle.setText(nombreProv);
        tvSubtitle.setText("Central de despacho 24 hs" + rubro + " • " + cobertura
                + "\nOperador: " + operador + " • Unidades: " + unidades + " • Tel: " + tel);

        int activasCount = 0;
        int histCount = 0;
        for (SolicitudAsistencia a : asistencias) {
            if (a.isActiva()) activasCount++;
            else histCount++;
        }

        headerActions.setVisibility(View.VISIBLE);
        headerActions.removeAllViews();
        headerActions.setGravity(Gravity.CENTER_VERTICAL);

        float d = getResources().getDisplayMetrics().density;
        headerActions.addView(makePill(
                "Activas: " + activasCount,
                R.drawable.bg_pill_red,
                R.color.sos_red_dark,
                (int) (8 * d)
        ));
        headerActions.addView(makePill(
                "Concluidos: " + histCount,
                R.drawable.bg_pill_emerald,
                R.color.success_emerald,
                (int) (8 * d)
        ));

        TextView tvSync = new TextView(requireContext());
        tvSync.setText("Auto 8s");
        tvSync.setTextSize(11f);
        tvSync.setTextColor(ContextCompat.getColor(requireContext(), R.color.ink_muted));
        headerActions.addView(tvSync);
    }

    private void render() {
        if (!isAdded()) return;
        container.removeAllViews();
        float d = getResources().getDisplayMetrics().density;

        List<SolicitudAsistencia> activas = new ArrayList<>();
        List<SolicitudAsistencia> historicas = new ArrayList<>();
        for (SolicitudAsistencia a : asistencias) {
            if (a.isActiva()) activas.add(a);
            else historicas.add(a);
        }

        container.addView(makeSectionTitle("Incidentes viales en curso (" + activas.size() + ")", d));

        if (activas.isEmpty()) {
            MaterialCardView emptyCard = makeCard(d, R.color.border_slate, 1);
            LinearLayout box = new LinearLayout(requireContext());
            box.setOrientation(LinearLayout.VERTICAL);
            box.setGravity(Gravity.CENTER);
            int pad = (int) (22 * d);
            box.setPadding(pad, pad, pad, pad);

            TextView t1 = new TextView(requireContext());
            t1.setText("Sin emergencias activas en este momento");
            t1.setTextSize(15f);
            t1.setTypeface(null, Typeface.BOLD);
            t1.setTextColor(ContextCompat.getColor(requireContext(), R.color.ink_primary));
            t1.setGravity(Gravity.CENTER);

            TextView t2 = new TextView(requireContext());
            t2.setText("Todos los pedidos de auxilio han sido completados o están a la espera de nuevas llamadas.");
            t2.setTextSize(12f);
            t2.setTextColor(ContextCompat.getColor(requireContext(), R.color.ink_muted));
            t2.setGravity(Gravity.CENTER);
            t2.setPadding(0, (int) (4 * d), 0, 0);

            box.addView(t1);
            box.addView(t2);
            emptyCard.addView(box);
            container.addView(emptyCard);
        } else {
            for (SolicitudAsistencia a : activas) {
                container.addView(buildActiveCard(a, d));
            }
        }

        container.addView(makeSectionTitle("Historial de auxilios concluidos (" + historicas.size() + ")", d));

        if (historicas.isEmpty()) {
            TextView tvEmptyHist = new TextView(requireContext());
            tvEmptyHist.setText("Todavía no hay auxilios finalizados o cancelados.");
            tvEmptyHist.setTextSize(12f);
            tvEmptyHist.setTextColor(ContextCompat.getColor(requireContext(), R.color.ink_muted));
            tvEmptyHist.setPadding(0, (int) (4 * d), 0, (int) (16 * d));
            container.addView(tvEmptyHist);
        } else {
            for (SolicitudAsistencia h : historicas) {
                container.addView(buildHistoryCard(h, d));
            }
        }
    }

    private View buildActiveCard(SolicitudAsistencia a, float d) {
        boolean isPending = "solicitada".equals(a.estado);
        int strokeColor = isPending ? R.color.sos_red : R.color.sos_red_border;
        MaterialCardView card = makeCard(d, strokeColor, isPending ? 2 : 1);

        LinearLayout box = new LinearLayout(requireContext());
        box.setOrientation(LinearLayout.VERTICAL);
        int pad = (int) (16 * d);
        box.setPadding(pad, pad, pad, pad);

        // Top badges row
        LinearLayout topRow = new LinearLayout(requireContext());
        topRow.setOrientation(LinearLayout.HORIZONTAL);
        topRow.setGravity(Gravity.CENTER_VERTICAL);

        TextView tipoPill = makeSolidPill(
                a.tipoAsistencia.toUpperCase(Locale.ROOT),
                R.color.sos_red,
                R.color.white,
                (int) (6 * d)
        );
        topRow.addView(tipoPill);

        String estadoText;
        int estadoBg;
        int estadoFg;
        switch (a.estado) {
            case "solicitada":
                estadoText = "NUEVA SOLICITUD";
                estadoBg = R.drawable.bg_pill_red;
                estadoFg = R.color.sos_red_dark;
                break;
            case "en_camino":
                estadoText = "EN CAMINO";
                estadoBg = R.drawable.bg_pill_blue;
                estadoFg = R.color.brand_blue_dark;
                break;
            case "en_lugar":
                estadoText = "EN EL LUGAR";
                estadoBg = R.drawable.bg_pill_blue;
                estadoFg = R.color.indigo_600;
                break;
            default:
                estadoText = "ASIGNADA";
                estadoBg = R.drawable.bg_pill_amber;
                estadoFg = R.color.warning_amber_dark;
                break;
        }
        topRow.addView(makePill(estadoText, estadoBg, estadoFg, 0));
        box.addView(topRow);

        if (!a.fechaSolicitud.isEmpty()) {
            TextView tvFecha = new TextView(requireContext());
            tvFecha.setText("Pedido: " + a.fechaSolicitud);
            tvFecha.setTextSize(11f);
            tvFecha.setTextColor(ContextCompat.getColor(requireContext(), R.color.ink_muted));
            tvFecha.setPadding(0, (int) (6 * d), 0, 0);
            box.addView(tvFecha);
        }

        // Vehicle & address
        TextView tvVeh = new TextView(requireContext());
        tvVeh.setText(!a.vehiculoInfo.isEmpty() ? a.vehiculoInfo : "Vehículo #" + a.vehiculoId);
        tvVeh.setTextSize(16f);
        tvVeh.setTypeface(null, Typeface.BOLD);
        tvVeh.setTextColor(ContextCompat.getColor(requireContext(), R.color.ink_primary));
        tvVeh.setPadding(0, (int) (6 * d), 0, 0);
        box.addView(tvVeh);

        TextView tvDir = new TextView(requireContext());
        tvDir.setText("Ubicación: " + a.direccionIncidente);
        tvDir.setTextSize(13f);
        tvDir.setTypeface(null, Typeface.BOLD);
        tvDir.setTextColor(ContextCompat.getColor(requireContext(), R.color.ink_secondary));
        tvDir.setPadding(0, (int) (3 * d), 0, 0);
        box.addView(tvDir);

        // Failure detail
        if (!a.descripcion.isEmpty()) {
            TextView tvDesc = new TextView(requireContext());
            tvDesc.setText("Detalle de la falla: " + a.descripcion);
            tvDesc.setTextSize(12f);
            tvDesc.setTextColor(ContextCompat.getColor(requireContext(), R.color.ink_secondary));
            GradientDrawable descBg = new GradientDrawable();
            descBg.setColor(ContextCompat.getColor(requireContext(), R.color.surface_subtle));
            descBg.setCornerRadius(10 * d);
            descBg.setStroke((int) d, ContextCompat.getColor(requireContext(), R.color.border_slate));
            tvDesc.setBackground(descBg);
            int dp = (int) (10 * d);
            tvDesc.setPadding(dp, dp, dp, dp);
            LinearLayout.LayoutParams dlp = new LinearLayout.LayoutParams(
                    LinearLayout.LayoutParams.MATCH_PARENT, LinearLayout.LayoutParams.WRAP_CONTENT);
            dlp.topMargin = (int) (8 * d);
            tvDesc.setLayoutParams(dlp);
            box.addView(tvDesc);
        }

        // Driver & phone
        TextView tvContacto = new TextView(requireContext());
        tvContacto.setText("Conductor: " + a.usuarioNombre
                + (a.telefonoContacto.isEmpty() ? "" : " • Tel: " + a.telefonoContacto));
        tvContacto.setTextSize(12f);
        tvContacto.setTextColor(ContextCompat.getColor(requireContext(), R.color.ink_secondary));
        tvContacto.setPadding(0, (int) (8 * d), 0, 0);
        box.addView(tvContacto);

        // ETA control row
        LinearLayout etaRow = new LinearLayout(requireContext());
        etaRow.setOrientation(LinearLayout.HORIZONTAL);
        etaRow.setGravity(Gravity.CENTER_VERTICAL);
        LinearLayout.LayoutParams etaLp = new LinearLayout.LayoutParams(
                LinearLayout.LayoutParams.MATCH_PARENT, LinearLayout.LayoutParams.WRAP_CONTENT);
        etaLp.topMargin = (int) (10 * d);
        etaRow.setLayoutParams(etaLp);

        TextView tvEta = new TextView(requireContext());
        tvEta.setText("ETA estimado: " + a.tiempoEstimadoMin + " min");
        tvEta.setTextSize(13f);
        tvEta.setTypeface(null, Typeface.BOLD);
        tvEta.setTextColor(ContextCompat.getColor(requireContext(), R.color.ink_primary));
        tvEta.setLayoutParams(new LinearLayout.LayoutParams(0, LinearLayout.LayoutParams.WRAP_CONTENT, 1f));
        etaRow.addView(tvEta);

        MaterialButton btnEta = new MaterialButton(requireContext(), null, com.google.android.material.R.attr.materialButtonOutlinedStyle);
        btnEta.setText("Editar ETA");
        btnEta.setTextSize(11f);
        btnEta.setOnClickListener(v -> showEditEtaDialog(a));
        etaRow.addView(btnEta);
        box.addView(etaRow);

        // Primary next-step action
        MaterialButton btnNext = new MaterialButton(requireContext());
        LinearLayout.LayoutParams nextLp = new LinearLayout.LayoutParams(
                LinearLayout.LayoutParams.MATCH_PARENT, LinearLayout.LayoutParams.WRAP_CONTENT);
        nextLp.topMargin = (int) (8 * d);
        btnNext.setLayoutParams(nextLp);
        btnNext.setTextSize(13f);
        btnNext.setCornerRadius((int) (12 * d));

        final String nextEstado;
        if ("solicitada".equals(a.estado)) {
            btnNext.setText("✓ Aceptar emergencia");
            btnNext.setBackgroundTintList(ColorStateList.valueOf(ContextCompat.getColor(requireContext(), R.color.success_emerald)));
            nextEstado = "asignada";
        } else if ("asignada".equals(a.estado)) {
            btnNext.setText("Despachar móvil / En camino");
            btnNext.setBackgroundTintList(ColorStateList.valueOf(ContextCompat.getColor(requireContext(), R.color.indigo_600)));
            nextEstado = "en_camino";
        } else if ("en_camino".equals(a.estado)) {
            btnNext.setText("Arribo al lugar");
            btnNext.setBackgroundTintList(ColorStateList.valueOf(ContextCompat.getColor(requireContext(), R.color.warning_amber)));
            nextEstado = "en_lugar";
        } else {
            btnNext.setText("✓ Finalizar auxilio");
            btnNext.setBackgroundTintList(ColorStateList.valueOf(ContextCompat.getColor(requireContext(), R.color.success_emerald)));
            nextEstado = "finalizada";
        }
        btnNext.setOnClickListener(v -> {
            btnNext.setEnabled(false);
            updateAsistenciaEstado(a, nextEstado, btnNext);
        });
        box.addView(btnNext);

        // Secondary buttons: Ver en mapa & Llamar
        LinearLayout rowActions = new LinearLayout(requireContext());
        rowActions.setOrientation(LinearLayout.HORIZONTAL);
        LinearLayout.LayoutParams rowLp = new LinearLayout.LayoutParams(
                LinearLayout.LayoutParams.MATCH_PARENT, LinearLayout.LayoutParams.WRAP_CONTENT);
        rowLp.topMargin = (int) (6 * d);
        rowActions.setLayoutParams(rowLp);

        MaterialButton btnMap = new MaterialButton(requireContext(), null, com.google.android.material.R.attr.materialButtonOutlinedStyle);
        LinearLayout.LayoutParams mapLp = new LinearLayout.LayoutParams(0, LinearLayout.LayoutParams.WRAP_CONTENT, 1f);
        mapLp.setMarginEnd((int) (6 * d));
        btnMap.setLayoutParams(mapLp);
        btnMap.setText("Ver en mapa");
        btnMap.setTextSize(12f);
        btnMap.setCornerRadius((int) (10 * d));
        btnMap.setOnClickListener(v -> {
            Intent intent = new Intent(requireContext(), SosTrackingActivity.class);
            intent.putExtra(SosTrackingActivity.EXTRA_ASISTENCIA, a);
            intent.putExtra(SosTrackingActivity.EXTRA_VISTA, "proveedor");
            startActivity(intent);
        });
        rowActions.addView(btnMap);

        MaterialButton btnCall = new MaterialButton(requireContext(), null, com.google.android.material.R.attr.materialButtonOutlinedStyle);
        btnCall.setLayoutParams(new LinearLayout.LayoutParams(0, LinearLayout.LayoutParams.WRAP_CONTENT, 1f));
        btnCall.setText("Llamar");
        btnCall.setTextSize(12f);
        btnCall.setCornerRadius((int) (10 * d));
        btnCall.setEnabled(!a.telefonoContacto.isEmpty());
        btnCall.setOnClickListener(v -> UiFormatters.dialPhone(requireContext(), a.telefonoContacto));
        rowActions.addView(btnCall);

        box.addView(rowActions);
        card.addView(box);
        return card;
    }

    private View buildHistoryCard(SolicitudAsistencia h, float d) {
        MaterialCardView card = makeCard(d, R.color.border_slate, 1);
        LinearLayout box = new LinearLayout(requireContext());
        box.setOrientation(LinearLayout.VERTICAL);
        int pad = (int) (14 * d);
        box.setPadding(pad, pad, pad, pad);

        LinearLayout top = new LinearLayout(requireContext());
        top.setOrientation(LinearLayout.HORIZONTAL);
        top.setGravity(Gravity.CENTER_VERTICAL);

        TextView tvVeh = new TextView(requireContext());
        tvVeh.setText(!h.vehiculoInfo.isEmpty() ? h.vehiculoInfo : "Vehículo #" + h.vehiculoId);
        tvVeh.setTextSize(14f);
        tvVeh.setTypeface(null, Typeface.BOLD);
        tvVeh.setTextColor(ContextCompat.getColor(requireContext(), R.color.ink_primary));
        tvVeh.setLayoutParams(new LinearLayout.LayoutParams(0, LinearLayout.LayoutParams.WRAP_CONTENT, 1f));
        top.addView(tvVeh);

        boolean canceled = "cancelada".equals(h.estado);
        top.addView(makePill(
                h.estado.toUpperCase(Locale.ROOT),
                canceled ? R.drawable.bg_pill_slate : R.drawable.bg_pill_emerald,
                canceled ? R.color.ink_secondary : R.color.success_emerald,
                0
        ));
        box.addView(top);

        TextView tvInfo = new TextView(requireContext());
        tvInfo.setText(h.tipoAsistencia + " • " + h.direccionIncidente
                + (h.fechaSolicitud.isEmpty() ? "" : "\nSolicitado: " + h.fechaSolicitud));
        tvInfo.setTextSize(12f);
        tvInfo.setTextColor(ContextCompat.getColor(requireContext(), R.color.ink_secondary));
        tvInfo.setPadding(0, (int) (4 * d), 0, 0);
        box.addView(tvInfo);

        card.addView(box);
        return card;
    }

    private void updateAsistenciaEstado(SolicitudAsistencia a, String nuevoEstado, MaterialButton btnNext) {
        JSONObject body = new JSONObject();
        try {
            body.put("estado", nuevoEstado);
            body.put("proveedor_id", provId);
        } catch (Exception ignored) {}

        api.updateAsistencia(a.id, body, new ApiClient.Callback<JSONObject>() {
            @Override
            public void onSuccess(JSONObject data) {
                if (!isAdded()) return;
                Toast.makeText(requireContext(),
                        "Estado actualizado a " + UiFormatters.formatAsistenciaEstado(nuevoEstado),
                        Toast.LENGTH_SHORT).show();
                loadData(false);
            }

            @Override
            public void onError(String message) {
                if (!isAdded()) return;
                btnNext.setEnabled(true);
                Toast.makeText(requireContext(), message, Toast.LENGTH_LONG).show();
            }
        });
    }

    private void showEditEtaDialog(SolicitudAsistencia a) {
        isDialogOpen = true;
        float d = getResources().getDisplayMetrics().density;
        LinearLayout wrap = new LinearLayout(requireContext());
        wrap.setOrientation(LinearLayout.VERTICAL);
        int p = (int) (20 * d);
        wrap.setPadding(p, (int) (12 * d), p, (int) (4 * d));

        EditText etEta = new EditText(requireContext());
        etEta.setInputType(InputType.TYPE_CLASS_NUMBER);
        etEta.setHint("Minutos estimados (ej: 15)");
        etEta.setText(String.valueOf(a.tiempoEstimadoMin));
        etEta.setSelection(etEta.getText().length());
        wrap.addView(etEta);

        new MaterialAlertDialogBuilder(requireContext())
                .setTitle("Actualizar ETA estimado (min)")
                .setView(wrap)
                .setNegativeButton("Cancelar", null)
                .setPositiveButton("Guardar", (dialog, which) -> {
                    int min = UiFormatters.parseInt(etEta.getText().toString(), a.tiempoEstimadoMin);
                    if (min < 1) min = 1;
                    JSONObject body = new JSONObject();
                    try {
                        body.put("tiempo_estimado_min", min);
                    } catch (Exception ignored) {}
                    api.updateAsistencia(a.id, body, new ApiClient.Callback<JSONObject>() {
                        @Override
                        public void onSuccess(JSONObject data) {
                            if (!isAdded()) return;
                            Toast.makeText(requireContext(), "ETA actualizado", Toast.LENGTH_SHORT).show();
                            loadData(false);
                        }

                        @Override
                        public void onError(String message) {
                            if (!isAdded()) return;
                            Toast.makeText(requireContext(), message, Toast.LENGTH_LONG).show();
                        }
                    });
                })
                .setOnDismissListener(d2 -> isDialogOpen = false)
                .show();
    }

    private TextView makeSectionTitle(String title, float d) {
        TextView tv = new TextView(requireContext());
        tv.setText(title);
        tv.setTextSize(15f);
        tv.setTypeface(null, Typeface.BOLD);
        tv.setTextColor(ContextCompat.getColor(requireContext(), R.color.ink_primary));
        tv.setPadding(0, (int) (10 * d), 0, (int) (8 * d));
        return tv;
    }

    private MaterialCardView makeCard(float d, int strokeColorRes, int strokeDp) {
        MaterialCardView card = new MaterialCardView(requireContext());
        LinearLayout.LayoutParams lp = new LinearLayout.LayoutParams(
                LinearLayout.LayoutParams.MATCH_PARENT, LinearLayout.LayoutParams.WRAP_CONTENT);
        lp.bottomMargin = (int) (10 * d);
        card.setLayoutParams(lp);
        card.setRadius(16 * d);
        card.setStrokeColor(ContextCompat.getColor(requireContext(), strokeColorRes));
        card.setStrokeWidth((int) (strokeDp * d));
        card.setCardBackgroundColor(ContextCompat.getColor(requireContext(), R.color.surface_card));
        return card;
    }

    private TextView makePill(String text, int bgRes, int fgRes, int marginEndPx) {
        float d = getResources().getDisplayMetrics().density;
        TextView tv = new TextView(requireContext());
        tv.setText(text);
        tv.setTextSize(11f);
        tv.setTypeface(null, Typeface.BOLD);
        tv.setTextColor(ContextCompat.getColor(requireContext(), fgRes));
        tv.setBackgroundResource(bgRes);
        tv.setPadding((int) (10 * d), (int) (4 * d), (int) (10 * d), (int) (4 * d));
        if (marginEndPx > 0) {
            LinearLayout.LayoutParams lp = new LinearLayout.LayoutParams(
                    LinearLayout.LayoutParams.WRAP_CONTENT, LinearLayout.LayoutParams.WRAP_CONTENT);
            lp.setMarginEnd(marginEndPx);
            tv.setLayoutParams(lp);
        }
        return tv;
    }

    private TextView makeSolidPill(String text, int bgColorRes, int fgRes, int marginEndPx) {
        float d = getResources().getDisplayMetrics().density;
        TextView tv = new TextView(requireContext());
        tv.setText(text);
        tv.setTextSize(11f);
        tv.setTypeface(null, Typeface.BOLD);
        tv.setTextColor(ContextCompat.getColor(requireContext(), fgRes));
        GradientDrawable bg = new GradientDrawable();
        bg.setColor(ContextCompat.getColor(requireContext(), bgColorRes));
        bg.setCornerRadius(999f);
        tv.setBackground(bg);
        tv.setPadding((int) (10 * d), (int) (4 * d), (int) (10 * d), (int) (4 * d));
        if (marginEndPx > 0) {
            LinearLayout.LayoutParams lp = new LinearLayout.LayoutParams(
                    LinearLayout.LayoutParams.WRAP_CONTENT, LinearLayout.LayoutParams.WRAP_CONTENT);
            lp.setMarginEnd(marginEndPx);
            tv.setLayoutParams(lp);
        }
        return tv;
    }
}
