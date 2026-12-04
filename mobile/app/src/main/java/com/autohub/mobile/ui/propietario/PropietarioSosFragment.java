package com.autohub.mobile.ui.propietario;

import android.Manifest;
import android.content.Context;
import android.content.Intent;
import android.content.pm.PackageManager;
import android.graphics.Rect;
import android.location.Address;
import android.location.Geocoder;
import android.location.Location;
import android.location.LocationManager;
import android.os.Bundle;
import android.os.Handler;
import android.os.Looper;
import android.view.LayoutInflater;
import android.view.View;
import android.view.ViewGroup;
import android.widget.ArrayAdapter;
import android.widget.Button;
import android.widget.LinearLayout;
import android.widget.Spinner;
import android.widget.TextView;
import android.widget.Toast;

import androidx.activity.result.ActivityResultLauncher;
import androidx.activity.result.contract.ActivityResultContracts;
import androidx.annotation.NonNull;
import androidx.annotation.Nullable;
import androidx.core.content.ContextCompat;
import androidx.core.widget.NestedScrollView;
import androidx.fragment.app.Fragment;
import androidx.swiperefreshlayout.widget.SwipeRefreshLayout;

import com.autohub.mobile.R;
import com.autohub.mobile.data.ApiClient;
import com.autohub.mobile.data.UiFormatters;
import com.autohub.mobile.model.SolicitudAsistencia;
import com.autohub.mobile.model.User;
import com.autohub.mobile.model.Vehiculo;
import com.autohub.mobile.ui.common.Refreshable;
import com.autohub.mobile.ui.common.SosTrackingActivity;
import com.google.android.material.button.MaterialButton;
import com.google.android.material.card.MaterialCardView;
import com.google.android.material.chip.Chip;
import com.google.android.material.chip.ChipGroup;
import com.google.android.material.textfield.TextInputEditText;

import org.json.JSONArray;
import org.json.JSONObject;

import java.util.ArrayList;
import java.util.List;
import java.util.Locale;
import java.util.concurrent.Executors;

public class PropietarioSosFragment extends Fragment implements Refreshable {
    private static final String[] TIPOS_AUXILIO = {
            "Grúa", "Batería", "Neumático", "Combustible", "Cerrajería", "Choque"
    };

    private ApiClient api;
    private User user;
    private SwipeRefreshLayout swipe;
    private Spinner spVehiculo;
    private ChipGroup chipGroupTipo;
    private TextInputEditText etDireccion;
    private TextInputEditText etTelefono;
    private TextInputEditText etDescripcion;
    private TextView btnDetectGps;
    private Button btnEnviar;
    private LinearLayout containerHistorial;

    private List<Vehiculo> vehiculos = new ArrayList<>();
    private List<SolicitudAsistencia> asistencias = new ArrayList<>();
    private Integer preselectedVehiculoId;
    private Double detectedLat = null;
    private Double detectedLng = null;

    private final ActivityResultLauncher<String[]> locationPermLauncher =
            registerForActivityResult(new ActivityResultContracts.RequestMultiplePermissions(), result -> {
                boolean granted = Boolean.TRUE.equals(result.get(Manifest.permission.ACCESS_FINE_LOCATION))
                        || Boolean.TRUE.equals(result.get(Manifest.permission.ACCESS_COARSE_LOCATION));
                if (granted) {
                    detectGpsLocation();
                } else {
                    Toast.makeText(requireContext(), "Permiso de ubicación denegado. Podés escribir la dirección manualmente.", Toast.LENGTH_LONG).show();
                }
            });

    public void setPreselectedVehiculoId(Integer vehiculoId) {
        this.preselectedVehiculoId = vehiculoId;
        selectVehicleIfLoaded();
    }

    @Nullable
    @Override
    public View onCreateView(@NonNull LayoutInflater inflater, @Nullable ViewGroup container, @Nullable Bundle savedInstanceState) {
        return inflater.inflate(R.layout.fragment_propietario_sos, container, false);
    }

    @Override
    public void onViewCreated(@NonNull View view, @Nullable Bundle savedInstanceState) {
        super.onViewCreated(view, savedInstanceState);
        api = new ApiClient(requireContext());
        user = api.getSession().getUser();

        swipe = view.findViewById(R.id.swipeSos);
        NestedScrollView scrollSos = view.findViewById(R.id.scrollSos);
        spVehiculo = view.findViewById(R.id.spSosVehiculo);
        chipGroupTipo = view.findViewById(R.id.chipGroupSosTipo);
        etDireccion = view.findViewById(R.id.etSosDireccion);
        etTelefono = view.findViewById(R.id.etSosTelefono);
        etDescripcion = view.findViewById(R.id.etSosDescripcion);
        btnDetectGps = view.findViewById(R.id.btnSosDetectGps);
        btnEnviar = view.findViewById(R.id.btnEnviarSos);
        containerHistorial = view.findViewById(R.id.containerSosHistorial);

        attachScrollOnFocus(scrollSos, etDireccion);
        attachScrollOnFocus(scrollSos, etTelefono);
        attachScrollOnFocus(scrollSos, etDescripcion);

        if (user != null && user.telefono != null && !user.telefono.isEmpty()) {
            etTelefono.setText(user.telefono);
        } else {
            etTelefono.setText("+54 11 5566-7788");
        }

        for (int i = 0; i < TIPOS_AUXILIO.length; i++) {
            Chip chip = new Chip(requireContext());
            chip.setText(TIPOS_AUXILIO[i]);
            chip.setCheckable(true);
            chip.setId(View.generateViewId());
            if (i == 0) chip.setChecked(true);
            chipGroupTipo.addView(chip);
        }

        btnDetectGps.setOnClickListener(v -> requestAndDetectGps());
        btnEnviar.setOnClickListener(v -> submitSos());
        swipe.setOnRefreshListener(this::refreshData);

        refreshData();
    }

    private void attachScrollOnFocus(NestedScrollView scroll, View field) {
        if (scroll == null || field == null) return;
        Runnable scrollToField = () -> scroll.postDelayed(() -> {
            if (!isAdded()) return;
            Rect rect = new Rect(0, 0, field.getWidth(), field.getHeight() + 120);
            field.requestRectangleOnScreen(rect, false);
        }, 260);
        field.setOnFocusChangeListener((v, hasFocus) -> {
            if (hasFocus) scrollToField.run();
        });
        field.setOnClickListener(v -> scrollToField.run());
    }

    @Override
    public void refreshData() {
        if (!isAdded() || user == null) return;
        swipe.setRefreshing(true);

        api.getVehiculos(user.id, new ApiClient.Callback<JSONArray>() {
            @Override
            public void onSuccess(JSONArray data) {
                if (!isAdded()) return;
                vehiculos = Vehiculo.listFromJson(data);
                List<String> labels = new ArrayList<>();
                for (Vehiculo v : vehiculos) labels.add(v.getTitulo() + " (" + v.patente + ")");
                spVehiculo.setAdapter(new ArrayAdapter<>(requireContext(), android.R.layout.simple_spinner_dropdown_item, labels));
                selectVehicleIfLoaded();
            }

            @Override
            public void onError(String message) {}
        });

        api.getAsistencias(null, user.id, new ApiClient.Callback<JSONArray>() {
            @Override
            public void onSuccess(JSONArray data) {
                if (!isAdded()) return;
                swipe.setRefreshing(false);
                asistencias = SolicitudAsistencia.listFromJson(data);
                renderHistorial();
            }

            @Override
            public void onError(String message) {
                if (!isAdded()) return;
                swipe.setRefreshing(false);
            }
        });
    }

    private void selectVehicleIfLoaded() {
        if (preselectedVehiculoId == null || vehiculos.isEmpty() || spVehiculo == null) return;
        for (int i = 0; i < vehiculos.size(); i++) {
            if (vehiculos.get(i).id == preselectedVehiculoId) {
                spVehiculo.setSelection(i);
                break;
            }
        }
    }

    private void requestAndDetectGps() {
        boolean fine = ContextCompat.checkSelfPermission(requireContext(), Manifest.permission.ACCESS_FINE_LOCATION)
                == PackageManager.PERMISSION_GRANTED;
        boolean coarse = ContextCompat.checkSelfPermission(requireContext(), Manifest.permission.ACCESS_COARSE_LOCATION)
                == PackageManager.PERMISSION_GRANTED;
        if (fine || coarse) {
            detectGpsLocation();
        } else {
            locationPermLauncher.launch(new String[]{
                    Manifest.permission.ACCESS_FINE_LOCATION,
                    Manifest.permission.ACCESS_COARSE_LOCATION
            });
        }
    }

    @SuppressWarnings("MissingPermission")
    private void detectGpsLocation() {
        btnDetectGps.setText("Detectando...");
        LocationManager lm = (LocationManager) requireContext().getSystemService(Context.LOCATION_SERVICE);
        if (lm == null) {
            btnDetectGps.setText("◎ Detectar GPS");
            return;
        }
        Location best = null;
        for (String provider : lm.getProviders(true)) {
            Location loc = lm.getLastKnownLocation(provider);
            if (loc != null && (best == null || loc.getAccuracy() < best.getAccuracy())) {
                best = loc;
            }
        }
        if (best == null) {
            detectedLat = -34.6037;
            detectedLng = -58.3816;
            etDireccion.setText("Av. 9 de Julio 1200, CABA");
            btnDetectGps.setText("◎ Detectar GPS");
            Toast.makeText(requireContext(), "No hay señal GPS reciente; cargamos ubicación sugerida en CABA.", Toast.LENGTH_SHORT).show();
            return;
        }

        double lat = best.getLatitude();
        double lng = best.getLongitude();
        detectedLat = lat;
        detectedLng = lng;

        Executors.newSingleThreadExecutor().execute(() -> {
            String resolved = String.format(Locale.US, "%.5f, %.5f", lat, lng);
            try {
                Geocoder geocoder = new Geocoder(requireContext(), new Locale("es", "AR"));
                List<Address> addresses = geocoder.getFromLocation(lat, lng, 1);
                if (addresses != null && !addresses.isEmpty()) {
                    String line = addresses.get(0).getAddressLine(0);
                    if (line != null && !line.isEmpty()) resolved = line;
                }
            } catch (Exception ignored) {}
            String finalAddress = resolved;
            new Handler(Looper.getMainLooper()).post(() -> {
                if (!isAdded()) return;
                etDireccion.setText(finalAddress);
                btnDetectGps.setText("◎ GPS listo");
            });
        });
    }

    private void submitSos() {
        if (vehiculos.isEmpty()) {
            Toast.makeText(requireContext(), "Necesitás tener al menos un vehículo registrado.", Toast.LENGTH_LONG).show();
            return;
        }
        int idx = spVehiculo.getSelectedItemPosition();
        if (idx < 0 || idx >= vehiculos.size()) return;
        Vehiculo veh = vehiculos.get(idx);

        String tipo = "Grúa";
        int checkedId = chipGroupTipo.getCheckedChipId();
        Chip checkedChip = chipGroupTipo.findViewById(checkedId);
        if (checkedChip != null) tipo = checkedChip.getText().toString();

        String dir = etDireccion.getText() != null ? etDireccion.getText().toString().trim() : "";
        if (dir.isEmpty()) dir = "Av. 9 de Julio 1200, CABA";
        String tel = etTelefono.getText() != null ? etTelefono.getText().toString().trim() : "";
        String desc = etDescripcion.getText() != null ? etDescripcion.getText().toString().trim() : "";
        if (desc.isEmpty()) desc = "Auxilio solicitado: " + tipo;

        JSONObject body = new JSONObject();
        try {
            body.put("vehiculo_id", veh.id);
            body.put("usuario_id", user.id);
            body.put("tipo_asistencia", tipo);
            body.put("direccion_incidente", dir);
            body.put("descripcion", desc);
            body.put("telefono_contacto", tel);
            if (detectedLat != null && detectedLng != null) {
                body.put("latitud", detectedLat);
                body.put("longitud", detectedLng);
            }
        } catch (Exception ignored) {}

        btnEnviar.setEnabled(false);
        api.solicitarAsistencia(body, new ApiClient.Callback<JSONObject>() {
            @Override
            public void onSuccess(JSONObject data) {
                if (!isAdded()) return;
                btnEnviar.setEnabled(true);
                SolicitudAsistencia nueva = SolicitudAsistencia.fromJson(data);
                Toast.makeText(requireContext(), "¡Alerta SOS enviada a la central!", Toast.LENGTH_SHORT).show();
                refreshData();

                Intent intent = new Intent(requireContext(), SosTrackingActivity.class);
                intent.putExtra(SosTrackingActivity.EXTRA_ASISTENCIA, nueva);
                intent.putExtra(SosTrackingActivity.EXTRA_VISTA, "propietario");
                startActivity(intent);
            }

            @Override
            public void onError(String message) {
                if (!isAdded()) return;
                btnEnviar.setEnabled(true);
                Toast.makeText(requireContext(), message, Toast.LENGTH_LONG).show();
            }
        });
    }

    private void renderHistorial() {
        containerHistorial.removeAllViews();
        if (asistencias.isEmpty()) {
            TextView empty = new TextView(requireContext());
            empty.setText("No tenés solicitudes de auxilio registradas.");
            empty.setTextColor(ContextCompat.getColor(requireContext(), R.color.ink_muted));
            empty.setPadding(8, 16, 8, 16);
            containerHistorial.addView(empty);
            return;
        }

        float d = getResources().getDisplayMetrics().density;
        int pad = (int) (14 * d);
        int gap = (int) (10 * d);

        for (SolicitudAsistencia a : asistencias) {
            MaterialCardView card = new MaterialCardView(requireContext());
            LinearLayout.LayoutParams lp = new LinearLayout.LayoutParams(
                    ViewGroup.LayoutParams.MATCH_PARENT, ViewGroup.LayoutParams.WRAP_CONTENT);
            lp.bottomMargin = gap;
            card.setLayoutParams(lp);
            card.setRadius(14 * d);
            card.setStrokeWidth((int) d);
            card.setStrokeColor(ContextCompat.getColor(requireContext(),
                    a.isActiva() ? R.color.sos_red_border : R.color.border_slate));
            card.setCardBackgroundColor(ContextCompat.getColor(requireContext(), R.color.surface_card));

            LinearLayout col = new LinearLayout(requireContext());
            col.setOrientation(LinearLayout.VERTICAL);
            col.setPadding(pad, pad, pad, pad);

            LinearLayout top = new LinearLayout(requireContext());
            top.setOrientation(LinearLayout.HORIZONTAL);
            TextView tvTipo = new TextView(requireContext());
            tvTipo.setText(a.tipoAsistencia + " • " + a.vehiculoInfo);
            tvTipo.setTextSize(14f);
            tvTipo.setTypeface(null, android.graphics.Typeface.BOLD);
            tvTipo.setTextColor(ContextCompat.getColor(requireContext(), R.color.ink_primary));
            tvTipo.setLayoutParams(new LinearLayout.LayoutParams(0, ViewGroup.LayoutParams.WRAP_CONTENT, 1f));

            TextView tvEstado = new TextView(requireContext());
            tvEstado.setText(UiFormatters.formatAsistenciaEstado(a.estado));
            tvEstado.setTextSize(11f);
            tvEstado.setTypeface(null, android.graphics.Typeface.BOLD);
            tvEstado.setTextColor(ContextCompat.getColor(requireContext(),
                    a.isActiva() ? R.color.sos_red : R.color.success_emerald));

            top.addView(tvTipo);
            top.addView(tvEstado);
            col.addView(top);

            TextView tvMeta = new TextView(requireContext());
            tvMeta.setText(a.direccionIncidente + "\nProveedor: " + a.proveedorNombre + " • " + a.fechaSolicitud);
            tvMeta.setTextSize(12f);
            tvMeta.setTextColor(ContextCompat.getColor(requireContext(), R.color.ink_secondary));
            tvMeta.setPadding(0, (int) (4 * d), 0, 0);
            col.addView(tvMeta);

            if (a.isActiva()) {
                MaterialButton btnTrack = new MaterialButton(requireContext());
                btnTrack.setText("Seguir en el mapa");
                btnTrack.setTextSize(12f);
                btnTrack.setBackgroundTintList(ContextCompat.getColorStateList(requireContext(), R.color.sos_red));
                LinearLayout.LayoutParams blp = new LinearLayout.LayoutParams(
                        ViewGroup.LayoutParams.MATCH_PARENT, ViewGroup.LayoutParams.WRAP_CONTENT);
                blp.topMargin = (int) (8 * d);
                btnTrack.setLayoutParams(blp);
                btnTrack.setOnClickListener(v -> {
                    Intent intent = new Intent(requireContext(), SosTrackingActivity.class);
                    intent.putExtra(SosTrackingActivity.EXTRA_ASISTENCIA, a);
                    intent.putExtra(SosTrackingActivity.EXTRA_VISTA, "propietario");
                    startActivity(intent);
                });
                col.addView(btnTrack);
            }

            card.addView(col);
            containerHistorial.addView(card);
        }
    }
}
