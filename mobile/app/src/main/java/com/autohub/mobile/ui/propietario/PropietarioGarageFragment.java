package com.autohub.mobile.ui.propietario;

import android.content.Intent;
import android.os.Bundle;
import android.os.Handler;
import android.os.Looper;
import android.view.LayoutInflater;
import android.view.View;
import android.view.ViewGroup;
import android.widget.Button;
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
import com.autohub.mobile.model.NotificacionMantenimiento;
import com.autohub.mobile.model.ProveedorAsistencia;
import com.autohub.mobile.model.SolicitudAsistencia;
import com.autohub.mobile.model.Taller;
import com.autohub.mobile.model.User;
import com.autohub.mobile.model.Vehiculo;
import com.autohub.mobile.ui.common.HistorialBottomSheet;
import com.autohub.mobile.ui.common.Refreshable;
import com.autohub.mobile.ui.common.SosTrackingActivity;
import com.autohub.mobile.ui.main.MainActivity;
import com.google.android.material.button.MaterialButton;
import com.google.android.material.card.MaterialCardView;
import com.google.android.material.dialog.MaterialAlertDialogBuilder;

import org.json.JSONArray;
import org.json.JSONObject;

import java.util.ArrayList;
import java.util.List;

public class PropietarioGarageFragment extends Fragment implements Refreshable {
    private ApiClient api;
    private User user;

    private SwipeRefreshLayout swipe;
    private TextView tvGreeting;
    private TextView tvSummary;
    private TextView tvError;
    private MaterialCardView cardActiveSos;
    private TextView tvBannerBadge;
    private TextView tvBannerTitle;
    private TextView tvBannerDesc;
    private Button btnBannerTrack;
    private Button btnBannerCall;
    private LinearLayout containerNotif;
    private LinearLayout containerVehiculos;

    private List<Vehiculo> vehiculos = new ArrayList<>();
    private List<Taller> talleres = new ArrayList<>();
    private List<ProveedorAsistencia> proveedores = new ArrayList<>();
    private List<NotificacionMantenimiento> notificaciones = new ArrayList<>();
    private SolicitudAsistencia activeSos;

    private final Handler pollHandler = new Handler(Looper.getMainLooper());
    private final Runnable pollRunnable = new Runnable() {
        @Override
        public void run() {
            if (isAdded()) {
                refreshSosOnly();
                pollHandler.postDelayed(this, 8000);
            }
        }
    };

    @Nullable
    @Override
    public View onCreateView(@NonNull LayoutInflater inflater, @Nullable ViewGroup container, @Nullable Bundle savedInstanceState) {
        return inflater.inflate(R.layout.fragment_propietario_garage, container, false);
    }

    @Override
    public void onViewCreated(@NonNull View view, @Nullable Bundle savedInstanceState) {
        super.onViewCreated(view, savedInstanceState);
        api = new ApiClient(requireContext());
        user = api.getSession().getUser();

        swipe = view.findViewById(R.id.swipeGarage);
        tvGreeting = view.findViewById(R.id.tvGarageGreeting);
        tvSummary = view.findViewById(R.id.tvGarageSummary);
        tvError = view.findViewById(R.id.tvGarageError);
        cardActiveSos = view.findViewById(R.id.cardActiveSosBanner);
        tvBannerBadge = view.findViewById(R.id.tvBannerSosBadge);
        tvBannerTitle = view.findViewById(R.id.tvBannerSosTitle);
        tvBannerDesc = view.findViewById(R.id.tvBannerSosDesc);
        btnBannerTrack = view.findViewById(R.id.btnBannerTrackSos);
        btnBannerCall = view.findViewById(R.id.btnBannerCallProv);
        containerNotif = view.findViewById(R.id.containerNotificaciones);
        containerVehiculos = view.findViewById(R.id.containerVehiculos);

        if (user != null) {
            tvGreeting.setText("Hola, " + user.nombreCompleto);
        }

        swipe.setOnRefreshListener(this::refreshData);
        view.findViewById(R.id.btnGarageAddVehicle).setOnClickListener(v -> openAddVehicle());
        view.findViewById(R.id.tvGarageNewAutoLink).setOnClickListener(v -> openAddVehicle());
        view.findViewById(R.id.btnGarageQuote).setOnClickListener(v ->
                PropietarioDialogs.showRequestQuote(requireContext(), user, vehiculos, talleres, null, this::refreshData));
        view.findViewById(R.id.btnGarageRate).setOnClickListener(v ->
                PropietarioDialogs.showRateService(requireContext(), user, talleres, proveedores, this::refreshData));

        refreshData();
    }

    @Override
    public void onResume() {
        super.onResume();
        pollHandler.postDelayed(pollRunnable, 8000);
    }

    @Override
    public void onPause() {
        super.onPause();
        pollHandler.removeCallbacks(pollRunnable);
    }

    private void openAddVehicle() {
        if (user == null) return;
        PropietarioDialogs.showAddVehicle(requireContext(), user, this::refreshData);
    }

    @Override
    public void refreshData() {
        if (!isAdded() || user == null) return;
        swipe.setRefreshing(true);
        tvError.setVisibility(View.GONE);

        api.getVehiculos(user.id, new ApiClient.Callback<JSONArray>() {
            @Override
            public void onSuccess(JSONArray data) {
                if (!isAdded()) return;
                swipe.setRefreshing(false);
                vehiculos = Vehiculo.listFromJson(data);
                String word = vehiculos.size() == 1 ? "vehículo" : "vehículos";
                tvSummary.setText("Tenés " + vehiculos.size() + " " + word + " con historial y alertas al día.");
                renderVehiculos();
            }

            @Override
            public void onError(String message) {
                if (!isAdded()) return;
                swipe.setRefreshing(false);
                tvError.setVisibility(View.VISIBLE);
                tvError.setText(message);
            }
        });

        api.getNotificacionesMantenimiento(user.id, new ApiClient.Callback<JSONArray>() {
            @Override
            public void onSuccess(JSONArray data) {
                if (!isAdded()) return;
                notificaciones = NotificacionMantenimiento.listFromJson(data);
                renderNotificaciones();
            }

            @Override
            public void onError(String message) {}
        });

        api.getTalleres("aprobado", new ApiClient.Callback<JSONArray>() {
            @Override
            public void onSuccess(JSONArray data) {
                if (!isAdded()) return;
                talleres = Taller.listFromJson(data);
            }

            @Override
            public void onError(String message) {}
        });

        api.getProveedores(new ApiClient.Callback<JSONArray>() {
            @Override
            public void onSuccess(JSONArray data) {
                if (!isAdded()) return;
                proveedores = ProveedorAsistencia.listFromJson(data);
            }

            @Override
            public void onError(String message) {}
        });

        refreshSosOnly();
    }

    private void refreshSosOnly() {
        if (!isAdded() || user == null) return;
        api.getAsistencias(null, user.id, new ApiClient.Callback<JSONArray>() {
            @Override
            public void onSuccess(JSONArray data) {
                if (!isAdded()) return;
                List<SolicitudAsistencia> list = SolicitudAsistencia.listFromJson(data);
                activeSos = null;
                for (SolicitudAsistencia a : list) {
                    if (a.isActiva()) {
                        activeSos = a;
                        break;
                    }
                }
                renderActiveSos();
            }

            @Override
            public void onError(String message) {}
        });
    }

    private void renderActiveSos() {
        if (activeSos == null) {
            cardActiveSos.setVisibility(View.GONE);
            return;
        }
        cardActiveSos.setVisibility(View.VISIBLE);
        tvBannerBadge.setText("AUXILIO ACTIVO (" + activeSos.tipoAsistencia.toUpperCase() + ") • "
                + UiFormatters.formatAsistenciaEstado(activeSos.estado).toUpperCase());

        if ("solicitada".equals(activeSos.estado)) {
            tvBannerTitle.setText("Solicitud enviada, aguardando confirmación...");
            tvBannerDesc.setText("Lugar: " + activeSos.direccionIncidente);
            btnBannerCall.setVisibility(View.GONE);
        } else {
            tvBannerTitle.setText(activeSos.proveedorNombre + " aceptó tu solicitud");
            tvBannerDesc.setText("Lugar: " + activeSos.direccionIncidente + " • Llegada estimada: " + activeSos.tiempoEstimadoMin + " min");
            if (activeSos.proveedorTelefono != null && !activeSos.proveedorTelefono.isEmpty()) {
                btnBannerCall.setVisibility(View.VISIBLE);
                btnBannerCall.setOnClickListener(v -> UiFormatters.dialPhone(requireContext(), activeSos.proveedorTelefono));
            } else {
                btnBannerCall.setVisibility(View.GONE);
            }
        }

        btnBannerTrack.setOnClickListener(v -> {
            Intent intent = new Intent(requireContext(), SosTrackingActivity.class);
            intent.putExtra(SosTrackingActivity.EXTRA_ASISTENCIA, activeSos);
            intent.putExtra(SosTrackingActivity.EXTRA_VISTA, "propietario");
            startActivity(intent);
        });
    }

    private void renderNotificaciones() {
        containerNotif.removeAllViews();
        float d = getResources().getDisplayMetrics().density;
        int pad = (int) (14 * d);
        int gap = (int) (10 * d);

        for (NotificacionMantenimiento n : notificaciones) {
            MaterialCardView card = new MaterialCardView(requireContext());
            LinearLayout.LayoutParams lp = new LinearLayout.LayoutParams(
                    ViewGroup.LayoutParams.MATCH_PARENT, ViewGroup.LayoutParams.WRAP_CONTENT);
            lp.bottomMargin = gap;
            card.setLayoutParams(lp);
            card.setRadius(14 * d);
            card.setCardBackgroundColor(ContextCompat.getColor(requireContext(), R.color.warning_soft));
            card.setStrokeColor(ContextCompat.getColor(requireContext(), R.color.warning_border));
            card.setStrokeWidth((int) d);

            LinearLayout col = new LinearLayout(requireContext());
            col.setOrientation(LinearLayout.VERTICAL);
            col.setPadding(pad, pad, pad, pad);

            TextView title = new TextView(requireContext());
            title.setText("⚠ Recordatorio: " + n.vehiculo + " (" + n.patente + ")");
            title.setTextColor(ContextCompat.getColor(requireContext(), R.color.warning_amber_dark));
            title.setTypeface(null, android.graphics.Typeface.BOLD);
            title.setTextSize(14f);
            col.addView(title);

            TextView kmTv = new TextView(requireContext());
            kmTv.setText("Kilometraje actual: " + UiFormatters.formatKm(n.kilometrajeActual));
            kmTv.setTextColor(ContextCompat.getColor(requireContext(), R.color.ink_secondary));
            kmTv.setTextSize(12f);
            col.addView(kmTv);

            JSONArray ids = new JSONArray();
            for (NotificacionMantenimiento.Item m : n.mantenimientos) {
                ids.put(m.mantenimientoId);
                TextView line = new TextView(requireContext());
                String detail = m.kilometrosRestantes <= 0
                        ? "Service vencido por " + UiFormatters.formatKm(Math.abs(m.kilometrosRestantes))
                        : "Próximo a los " + UiFormatters.formatKm(m.proximoKilometraje)
                        + " (restan " + UiFormatters.formatKm(m.kilometrosRestantes) + ")";
                line.setText("• " + m.tipoServicio + ": " + detail);
                line.setTextColor(ContextCompat.getColor(requireContext(), R.color.ink_primary));
                line.setTextSize(12f);
                line.setPadding(0, (int) (4 * d), 0, 0);
                col.addView(line);
            }

            LinearLayout btnRow = new LinearLayout(requireContext());
            btnRow.setOrientation(LinearLayout.HORIZONTAL);
            btnRow.setPadding(0, (int) (10 * d), 0, 0);

            MaterialButton btnQuote = new MaterialButton(requireContext(), null,
                    com.google.android.material.R.attr.materialButtonOutlinedStyle);
            btnQuote.setText("Pedir presupuesto");
            btnQuote.setTextSize(12f);
            btnQuote.setOnClickListener(v ->
                    PropietarioDialogs.showRequestQuote(requireContext(), user, vehiculos, talleres, null, this::refreshData));

            MaterialButton btnDone = new MaterialButton(requireContext());
            btnDone.setText("Realizado");
            btnDone.setTextSize(12f);
            btnDone.setBackgroundTintList(ContextCompat.getColorStateList(requireContext(), R.color.warning_amber));
            LinearLayout.LayoutParams dlp = new LinearLayout.LayoutParams(
                    ViewGroup.LayoutParams.WRAP_CONTENT, ViewGroup.LayoutParams.WRAP_CONTENT);
            dlp.leftMargin = (int) (8 * d);
            btnDone.setLayoutParams(dlp);
            btnDone.setOnClickListener(v -> {
                btnDone.setEnabled(false);
                api.confirmarNotificacionesMantenimiento(user.id, n.vehiculoId, ids, new ApiClient.Callback<JSONObject>() {
                    @Override
                    public void onSuccess(JSONObject data) {
                        if (!isAdded()) return;
                        Toast.makeText(requireContext(), "Recordatorio marcado como realizado", Toast.LENGTH_SHORT).show();
                        refreshData();
                    }

                    @Override
                    public void onError(String message) {
                        if (!isAdded()) return;
                        btnDone.setEnabled(true);
                        Toast.makeText(requireContext(), message, Toast.LENGTH_SHORT).show();
                    }
                });
            });

            btnRow.addView(btnQuote);
            btnRow.addView(btnDone);
            col.addView(btnRow);
            card.addView(col);
            containerNotif.addView(card);
        }
    }

    private void renderVehiculos() {
        containerVehiculos.removeAllViews();
        if (vehiculos.isEmpty()) {
            TextView empty = new TextView(requireContext());
            empty.setText("Todavía no tenés vehículos registrados. Tocá '+ Agregar auto' para empezar.");
            empty.setTextColor(ContextCompat.getColor(requireContext(), R.color.ink_muted));
            empty.setPadding(8, 24, 8, 24);
            containerVehiculos.addView(empty);
            return;
        }

        LayoutInflater inflater = LayoutInflater.from(requireContext());
        for (Vehiculo v : vehiculos) {
            View card = inflater.inflate(R.layout.item_vehiculo_card, containerVehiculos, false);
            TextView tvBadge = card.findViewById(R.id.tvVehMetaBadge);
            TextView tvTitle = card.findViewById(R.id.tvVehTitle);
            TextView tvPatente = card.findViewById(R.id.tvVehPatente);
            TextView tvKm = card.findViewById(R.id.tvVehKm);
            TextView tvSeguro = card.findViewById(R.id.tvVehSeguro);

            tvBadge.setText(v.combustible + " • " + v.anio);
            tvTitle.setText(v.getTitulo());
            tvPatente.setText(v.patente);
            tvKm.setText(UiFormatters.formatKm(v.kilometraje) + " ✎");
            tvSeguro.setText(v.polizaSeguro);

            tvKm.setOnClickListener(view -> PropietarioDialogs.showEditKm(requireContext(), v, this::refreshData));

            card.findViewById(R.id.btnVehHistorial).setOnClickListener(view ->
                    HistorialBottomSheet.newInstance(v.id).show(getParentFragmentManager(), "historial"));

            card.findViewById(R.id.btnVehService).setOnClickListener(view ->
                    PropietarioDialogs.showAddMaintenance(requireContext(), user, v, talleres, this::refreshData));

            card.findViewById(R.id.btnVehSos).setOnClickListener(view -> {
                if (getActivity() instanceof MainActivity) {
                    ((MainActivity) getActivity()).openPropietarioSosTab(v.id);
                }
            });

            card.findViewById(R.id.btnVehEliminar).setOnClickListener(view ->
                    new MaterialAlertDialogBuilder(requireContext())
                            .setTitle("Eliminar vehículo")
                            .setMessage("¿Seguro que querés eliminar " + v.getTitulo() + " (" + v.patente + ") de tu garage?")
                            .setNegativeButton("Cancelar", null)
                            .setPositiveButton("Eliminar", (d, w) ->
                                    api.deleteVehiculo(v.id, new ApiClient.Callback<JSONObject>() {
                                        @Override
                                        public void onSuccess(JSONObject data) {
                                            if (!isAdded()) return;
                                            Toast.makeText(requireContext(), "Vehículo eliminado", Toast.LENGTH_SHORT).show();
                                            refreshData();
                                        }

                                        @Override
                                        public void onError(String message) {
                                            if (!isAdded()) return;
                                            Toast.makeText(requireContext(), message, Toast.LENGTH_SHORT).show();
                                        }
                                    }))
                            .show());

            containerVehiculos.addView(card);
        }
    }
}
