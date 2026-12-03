package com.autohub.mobile.ui.asistencia;

import android.content.Intent;
import android.os.Bundle;
import android.os.Handler;
import android.os.Looper;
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

public class AsistenciaDispatchFragment extends Fragment implements Refreshable {
    private static final String ARG_HISTORY = "only_history";

    public static AsistenciaDispatchFragment newInstance(boolean onlyHistory) {
        AsistenciaDispatchFragment f = new AsistenciaDispatchFragment();
        Bundle b = new Bundle();
        b.putBoolean(ARG_HISTORY, onlyHistory);
        f.setArguments(b);
        return f;
    }

    private ApiClient api;
    private User user;
    private int provId;
    private boolean onlyHistory;

    private SwipeRefreshLayout swipe;
    private TextView tvTitle;
    private TextView tvSubtitle;
    private LinearLayout container;

    private List<SolicitudAsistencia> list = new ArrayList<>();
    private ProveedorAsistencia proveedor;

    private final Handler pollHandler = new Handler(Looper.getMainLooper());
    private final Runnable pollRunnable = new Runnable() {
        @Override
        public void run() {
            if (isAdded() && !onlyHistory) {
                refreshData();
                pollHandler.postDelayed(this, 8000);
            }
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
        onlyHistory = getArguments() != null && getArguments().getBoolean(ARG_HISTORY, false);
        api = new ApiClient(requireContext());
        user = api.getSession().getUser();
        provId = (user != null && user.proveedorId != null) ? user.proveedorId : 1;

        swipe = view.findViewById(R.id.swipeListRoot);
        tvTitle = view.findViewById(R.id.tvListHeaderTitle);
        tvSubtitle = view.findViewById(R.id.tvListHeaderSubtitle);
        container = view.findViewById(R.id.containerListCards);

        tvTitle.setText(onlyHistory ? "Historial de auxilios" : "Central de despacho 24 hs");
        tvSubtitle.setText(onlyHistory ? "Servicios finalizados y cerrados." : "Actualización automática cada 8 segundos.");

        swipe.setOnRefreshListener(this::refreshData);
        refreshData();
    }

    @Override
    public void onResume() {
        super.onResume();
        if (!onlyHistory) pollHandler.postDelayed(pollRunnable, 8000);
    }

    @Override
    public void onPause() {
        super.onPause();
        pollHandler.removeCallbacks(pollRunnable);
    }

    @Override
    public void refreshData() {
        if (!isAdded()) return;
        swipe.setRefreshing(true);

        api.getAsistencias(provId, null, new ApiClient.Callback<JSONArray>() {
            @Override
            public void onSuccess(JSONArray data) {
                if (!isAdded()) return;
                swipe.setRefreshing(false);
                list = SolicitudAsistencia.listFromJson(data);
                render();
            }

            @Override
            public void onError(String message) {
                if (!isAdded()) return;
                swipe.setRefreshing(false);
            }
        });

        api.getProveedores(new ApiClient.Callback<JSONArray>() {
            @Override
            public void onSuccess(JSONArray data) {
                if (!isAdded()) return;
                List<ProveedorAsistencia> provs = ProveedorAsistencia.listFromJson(data);
                for (ProveedorAsistencia p : provs) {
                    if (p.id == provId) {
                        proveedor = p;
                        break;
                    }
                }
                if (proveedor == null && !provs.isEmpty()) proveedor = provs.get(0);
                if (proveedor != null && !onlyHistory) {
                    tvTitle.setText(proveedor.nombre);
                    tvSubtitle.setText("Unidades disponibles: " + proveedor.unidadesDisponibles + " • Tel: " + proveedor.telefono);
                }
            }

            @Override public void onError(String message) {}
        });
    }

    private void render() {
        container.removeAllViews();
        List<SolicitudAsistencia> filtered = new ArrayList<>();
        for (SolicitudAsistencia a : list) {
            if (onlyHistory && !a.isActiva()) filtered.add(a);
            if (!onlyHistory && a.isActiva()) filtered.add(a);
        }

        if (filtered.isEmpty()) {
            TextView empty = new TextView(requireContext());
            empty.setText(onlyHistory
                    ? "No hay servicios finalizados todavía."
                    : "✓ Sin emergencias activas en este momento.");
            empty.setTextColor(ContextCompat.getColor(requireContext(), R.color.ink_muted));
            empty.setPadding(8, 24, 8, 24);
            container.addView(empty);
            return;
        }

        float d = getResources().getDisplayMetrics().density;
        int pad = (int) (14 * d);
        int gap = (int) (12 * d);

        for (SolicitudAsistencia a : filtered) {
            MaterialCardView card = new MaterialCardView(requireContext());
            LinearLayout.LayoutParams lp = new LinearLayout.LayoutParams(
                    ViewGroup.LayoutParams.MATCH_PARENT, ViewGroup.LayoutParams.WRAP_CONTENT);
            lp.bottomMargin = gap;
            card.setLayoutParams(lp);
            card.setRadius(14 * d);
            card.setStrokeWidth((int) (a.isActiva() ? 2 * d : d));
            card.setStrokeColor(ContextCompat.getColor(requireContext(),
                    a.isActiva() ? R.color.sos_red_border : R.color.border_slate));
            card.setCardBackgroundColor(ContextCompat.getColor(requireContext(), R.color.surface_card));

            LinearLayout col = new LinearLayout(requireContext());
            col.setOrientation(LinearLayout.VERTICAL);
            col.setPadding(pad, pad, pad, pad);

            LinearLayout top = new LinearLayout(requireContext());
            top.setOrientation(LinearLayout.HORIZONTAL);
            TextView tvBadge = new TextView(requireContext());
            tvBadge.setText(a.tipoAsistencia.toUpperCase());
            tvBadge.setTextSize(11f);
            tvBadge.setTypeface(null, android.graphics.Typeface.BOLD);
            tvBadge.setTextColor(ContextCompat.getColor(requireContext(), R.color.white));
            tvBadge.setBackgroundColor(ContextCompat.getColor(requireContext(),
                    a.isActiva() ? R.color.sos_red : R.color.ink_muted));
            tvBadge.setPadding((int) (8 * d), (int) (3 * d), (int) (8 * d), (int) (3 * d));

            TextView tvEst = new TextView(requireContext());
            tvEst.setText(UiFormatters.formatAsistenciaEstado(a.estado).toUpperCase());
            tvEst.setTextSize(11f);
            tvEst.setTypeface(null, android.graphics.Typeface.BOLD);
            tvEst.setTextColor(ContextCompat.getColor(requireContext(),
                    a.isActiva() ? R.color.sos_red : R.color.success_emerald));
            tvEst.setGravity(android.view.Gravity.END);
            tvEst.setLayoutParams(new LinearLayout.LayoutParams(0, ViewGroup.LayoutParams.WRAP_CONTENT, 1f));

            top.addView(tvBadge);
            top.addView(tvEst);
            col.addView(top);

            TextView tvVeh = new TextView(requireContext());
            tvVeh.setText(a.vehiculoInfo);
            tvVeh.setTextSize(16f);
            tvVeh.setTypeface(null, android.graphics.Typeface.BOLD);
            tvVeh.setTextColor(ContextCompat.getColor(requireContext(), R.color.ink_primary));
            tvVeh.setPadding(0, (int) (6 * d), 0, 0);
            col.addView(tvVeh);

            TextView tvDet = new TextView(requireContext());
            tvDet.setText("📍 " + a.direccionIncidente
                    + "\nConductor: " + a.usuarioNombre + " • Tel: " + a.telefonoContacto
                    + "\nDetalle: " + a.descripcion
                    + "\nPedido: " + a.fechaSolicitud + " • ETA: " + a.tiempoEstimadoMin + " min");
            tvDet.setTextSize(12f);
            tvDet.setTextColor(ContextCompat.getColor(requireContext(), R.color.ink_secondary));
            tvDet.setPadding(0, (int) (4 * d), 0, 0);
            col.addView(tvDet);

            if (a.isActiva()) {
                MaterialButton btnNext = new MaterialButton(requireContext());
                LinearLayout.LayoutParams np = new LinearLayout.LayoutParams(
                        ViewGroup.LayoutParams.MATCH_PARENT, ViewGroup.LayoutParams.WRAP_CONTENT);
                np.topMargin = (int) (10 * d);
                btnNext.setLayoutParams(np);

                final String nextEstado;
                if ("solicitada".equals(a.estado)) {
                    nextEstado = "asignada";
                    btnNext.setText("✓ Aceptar emergencia");
                    btnNext.setBackgroundTintList(ContextCompat.getColorStateList(requireContext(), R.color.success_emerald));
                } else if ("asignada".equals(a.estado)) {
                    nextEstado = "en_camino";
                    btnNext.setText("Despachar móvil / En camino");
                    btnNext.setBackgroundTintList(ContextCompat.getColorStateList(requireContext(), R.color.indigo_600));
                } else if ("en_camino".equals(a.estado)) {
                    nextEstado = "en_lugar";
                    btnNext.setText("Arribo al lugar");
                    btnNext.setBackgroundTintList(ContextCompat.getColorStateList(requireContext(), R.color.warning_amber));
                } else {
                    nextEstado = "finalizada";
                    btnNext.setText("Finalizar auxilio");
                    btnNext.setBackgroundTintList(ContextCompat.getColorStateList(requireContext(), R.color.success_emerald));
                }
                btnNext.setOnClickListener(v -> updateStatus(a.id, nextEstado));
                col.addView(btnNext);

                LinearLayout row = new LinearLayout(requireContext());
                row.setOrientation(LinearLayout.HORIZONTAL);
                row.setPadding(0, (int) (6 * d), 0, 0);

                MaterialButton btnEta = new MaterialButton(requireContext(), null,
                        com.google.android.material.R.attr.materialButtonOutlinedStyle);
                btnEta.setText("ETA");
                btnEta.setTextSize(11f);
                LinearLayout.LayoutParams ep = new LinearLayout.LayoutParams(0, ViewGroup.LayoutParams.WRAP_CONTENT, 1f);
                ep.rightMargin = (int) (4 * d);
                btnEta.setLayoutParams(ep);
                btnEta.setOnClickListener(v -> showEtaDialog(a));

                MaterialButton btnMap = new MaterialButton(requireContext(), null,
                        com.google.android.material.R.attr.materialButtonOutlinedStyle);
                btnMap.setText("Mapa");
                btnMap.setTextSize(11f);
                LinearLayout.LayoutParams mp = new LinearLayout.LayoutParams(0, ViewGroup.LayoutParams.WRAP_CONTENT, 1f);
                mp.rightMargin = (int) (4 * d);
                btnMap.setLayoutParams(mp);
                btnMap.setOnClickListener(v -> {
                    Intent intent = new Intent(requireContext(), SosTrackingActivity.class);
                    intent.putExtra(SosTrackingActivity.EXTRA_ASISTENCIA, a);
                    intent.putExtra(SosTrackingActivity.EXTRA_VISTA, "proveedor");
                    startActivity(intent);
                });

                MaterialButton btnCall = new MaterialButton(requireContext(), null,
                        com.google.android.material.R.attr.materialButtonOutlinedStyle);
                btnCall.setText("Llamar");
                btnCall.setTextSize(11f);
                LinearLayout.LayoutParams cp = new LinearLayout.LayoutParams(0, ViewGroup.LayoutParams.WRAP_CONTENT, 1f);
                btnCall.setLayoutParams(cp);
                btnCall.setOnClickListener(v -> UiFormatters.dialPhone(requireContext(), a.telefonoContacto));

                row.addView(btnEta);
                row.addView(btnMap);
                row.addView(btnCall);
                col.addView(row);
            }

            card.addView(col);
            container.addView(card);
        }
    }

    private void updateStatus(int id, String estado) {
        JSONObject body = new JSONObject();
        try {
            body.put("estado", estado);
            body.put("proveedor_id", provId);
        } catch (Exception ignored) {}
        api.updateAsistencia(id, body, new ApiClient.Callback<JSONObject>() {
            @Override
            public void onSuccess(JSONObject data) {
                if (!isAdded()) return;
                Toast.makeText(requireContext(), "Estado actualizado: " + UiFormatters.formatAsistenciaEstado(estado), Toast.LENGTH_SHORT).show();
                refreshData();
            }

            @Override
            public void onError(String message) {
                if (!isAdded()) return;
                Toast.makeText(requireContext(), message, Toast.LENGTH_SHORT).show();
            }
        });
    }

    private void showEtaDialog(SolicitudAsistencia a) {
        EditText et = new EditText(requireContext());
        et.setInputType(InputType.TYPE_CLASS_NUMBER);
        et.setText(String.valueOf(a.tiempoEstimadoMin));
        new MaterialAlertDialogBuilder(requireContext())
                .setTitle("Tiempo estimado (minutos)")
                .setView(et)
                .setNegativeButton("Cancelar", null)
                .setPositiveButton("Guardar", (d, w) -> {
                    String raw = et.getText().toString().trim();
                    int mins = UiFormatters.parseInt(raw, -1);
                    if (mins <= 0) {
                        Toast.makeText(requireContext(), "Ingresá minutos válidos", Toast.LENGTH_SHORT).show();
                        return;
                    }
                    JSONObject body = new JSONObject();
                    try { body.put("tiempo_estimado_min", mins); } catch (Exception ignored) {}
                    api.updateAsistencia(a.id, body, new ApiClient.Callback<JSONObject>() {
                        @Override
                        public void onSuccess(JSONObject data) {
                            if (isAdded()) refreshData();
                        }

                        @Override
                        public void onError(String message) {
                            if (isAdded()) Toast.makeText(requireContext(), message, Toast.LENGTH_SHORT).show();
                        }
                    });
                })
                .show();
    }
}
