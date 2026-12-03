package com.autohub.mobile.ui.common;

import android.annotation.SuppressLint;
import android.os.Bundle;
import android.os.Handler;
import android.os.Looper;
import android.webkit.WebSettings;
import android.webkit.WebView;
import android.widget.Button;
import android.widget.ProgressBar;
import android.widget.TextView;

import androidx.appcompat.app.AppCompatActivity;

import com.autohub.mobile.R;
import com.autohub.mobile.data.ApiClient;
import com.autohub.mobile.data.UiFormatters;
import com.autohub.mobile.model.SolicitudAsistencia;

import org.json.JSONArray;

import java.util.List;
import java.util.Locale;

public class SosTrackingActivity extends AppCompatActivity {
    public static final String EXTRA_ASISTENCIA = "extra_asistencia";
    public static final String EXTRA_VISTA = "extra_vista";

    private ApiClient api;
    private SolicitudAsistencia asistencia;
    private String vista = "propietario";
    private long recibidoEnMs;

    private TextView tvEstado;
    private TextView tvTitle;
    private TextView tvSubtitle;
    private TextView tvEta;
    private TextView tvAddress;
    private TextView tvStepsLabels;
    private ProgressBar pbStep;
    private WebView webMap;
    private Button btnCall;
    private Button btnMaps;

    private boolean mapInitialized = false;
    private final Handler handler = new Handler(Looper.getMainLooper());
    private final Runnable pollRunnable = new Runnable() {
        @Override
        public void run() {
            pollAsistencia();
            handler.postDelayed(this, 5000);
        }
    };
    private final Runnable tickRunnable = new Runnable() {
        @Override
        public void run() {
            updateSimulationUi();
            handler.postDelayed(this, 1000);
        }
    };

    @SuppressLint("SetJavaScriptEnabled")
    @Override
    protected void onCreate(Bundle savedInstanceState) {
        super.onCreate(savedInstanceState);
        setContentView(R.layout.activity_sos_tracking);

        api = new ApiClient(this);
        asistencia = (SolicitudAsistencia) getIntent().getSerializableExtra(EXTRA_ASISTENCIA);
        String v = getIntent().getStringExtra(EXTRA_VISTA);
        if (v != null) vista = v;
        if (asistencia == null) {
            finish();
            return;
        }
        recibidoEnMs = System.currentTimeMillis();

        tvEstado = findViewById(R.id.tvTrackEstado);
        tvTitle = findViewById(R.id.tvTrackTitle);
        tvSubtitle = findViewById(R.id.tvTrackSubtitle);
        tvEta = findViewById(R.id.tvTrackEta);
        tvAddress = findViewById(R.id.tvTrackAddress);
        tvStepsLabels = findViewById(R.id.tvTrackStepsLabels);
        pbStep = findViewById(R.id.pbTrackStep);
        webMap = findViewById(R.id.webTrackMap);
        btnCall = findViewById(R.id.btnTrackCall);
        btnMaps = findViewById(R.id.btnTrackMaps);

        findViewById(R.id.btnTrackClose).setOnClickListener(view -> finish());

        WebSettings ws = webMap.getSettings();
        ws.setJavaScriptEnabled(true);
        ws.setDomStorageEnabled(true);

        renderStaticInfo();
        initMapHtml();
        updateSimulationUi();
    }

    @Override
    protected void onResume() {
        super.onResume();
        handler.postDelayed(pollRunnable, 5000);
        handler.postDelayed(tickRunnable, 1000);
    }

    @Override
    protected void onPause() {
        super.onPause();
        handler.removeCallbacks(pollRunnable);
        handler.removeCallbacks(tickRunnable);
    }

    private void pollAsistencia() {
        api.getAsistencias(null, asistencia.usuarioId, new ApiClient.Callback<JSONArray>() {
            @Override
            public void onSuccess(JSONArray data) {
                List<SolicitudAsistencia> list = SolicitudAsistencia.listFromJson(data);
                for (SolicitudAsistencia item : list) {
                    if (item.id == asistencia.id) {
                        asistencia = item;
                        recibidoEnMs = System.currentTimeMillis();
                        renderStaticInfo();
                        updateSimulationUi();
                        break;
                    }
                }
            }

            @Override
            public void onError(String message) {}
        });
    }

    private void renderStaticInfo() {
        tvEstado.setText(UiFormatters.formatAsistenciaEstado(asistencia.estado).toUpperCase(Locale.ROOT));
        if ("proveedor".equals(vista)) {
            tvTitle.setText(asistencia.vehiculoInfo + " • " + asistencia.usuarioNombre);
            tvSubtitle.setText("Emergencia: " + asistencia.tipoAsistencia);
            btnCall.setOnClickListener(v -> UiFormatters.dialPhone(this, asistencia.telefonoContacto));
        } else {
            tvTitle.setText(asistencia.proveedorNombre);
            tvSubtitle.setText(asistencia.vehiculoInfo + " • " + asistencia.tipoAsistencia);
            String phone = asistencia.proveedorTelefono != null && !asistencia.proveedorTelefono.isEmpty()
                    ? asistencia.proveedorTelefono : asistencia.telefonoContacto;
            btnCall.setOnClickListener(v -> UiFormatters.dialPhone(this, phone));
        }
        tvAddress.setText(asistencia.direccionIncidente);
        btnMaps.setOnClickListener(v -> UiFormatters.openDirections(this, asistencia.latitud, asistencia.longitud, asistencia.direccionIncidente));
    }

    private void initMapHtml() {
        double destLat = asistencia.latitud;
        double destLng = asistencia.longitud;
        double origLat = asistencia.origenLatitud != null ? asistencia.origenLatitud : destLat - 0.014;
        double origLng = asistencia.origenLongitud != null ? asistencia.origenLongitud : destLng - 0.012;

        String html = "<!DOCTYPE html><html><head><meta name='viewport' content='width=device-width,initial-scale=1'>"
                + "<link rel='stylesheet' href='https://unpkg.com/leaflet@1.9.4/dist/leaflet.css'/>"
                + "<script src='https://unpkg.com/leaflet@1.9.4/dist/leaflet.js'></script>"
                + "<style>html,body,#map{margin:0;padding:0;width:100%;height:100%;}</style></head><body>"
                + "<div id='map'></div><script>"
                + "var dest=[" + destLat + "," + destLng + "];"
                + "var orig=[" + origLat + "," + origLng + "];"
                + "var map=L.map('map').setView(dest,14);"
                + "L.tileLayer('https://{s}.tile.openstreetmap.org/{z}/{x}/{y}.png',{maxZoom:19}).addTo(map);"
                + "var destIcon=L.divIcon({html:'<div style=\"background:#dc2626;color:#fff;border:3px solid #fff;border-radius:50%;width:30px;height:30px;display:flex;align-items:center;justify-content:center;font-weight:bold;box-shadow:0 3px 8px rgba(0,0,0,.4);\">SOS</div>',className:'',iconSize:[30,30]});"
                + "var movIcon=L.divIcon({html:'<div style=\"background:#0f172a;color:#fbbf24;border:3px solid #fff;border-radius:10px;width:32px;height:32px;display:flex;align-items:center;justify-content:center;font-weight:bold;box-shadow:0 3px 8px rgba(0,0,0,.4);\">M</div>',className:'',iconSize:[32,32]});"
                + "L.marker(dest,{icon:destIcon}).addTo(map).bindPopup('Incidente');"
                + "var movMarker=L.marker(orig,{icon:movIcon}).addTo(map).bindPopup('Móvil de auxilio');"
                + "var routeLine=L.polyline([orig,dest],{color:'#2563eb',weight:4,dashArray:'8,6'}).addTo(map);"
                + "map.fitBounds([orig,dest],{padding:[40,40],maxZoom:15});"
                + "window.updateTruck=function(lat,lng,showMov){"
                + "  if(!showMov){movMarker.setOpacity(0);routeLine.setStyle({opacity:0});return;}"
                + "  movMarker.setOpacity(1);routeLine.setStyle({opacity:0.8});"
                + "  movMarker.setLatLng([lat,lng]);"
                + "  routeLine.setLatLngs([[lat,lng],dest]);"
                + "};"
                + "</script></body></html>";

        webMap.loadDataWithBaseURL("https://openstreetmap.org", html, "text/html", "UTF-8", null);
        mapInitialized = true;
    }

    private void updateSimulationUi() {
        String estado = asistencia.estado;
        double progreso = 0.0;
        long totalSeg = Math.max(60, asistencia.duracionTotalSeg);
        long restantesSeg = totalSeg;
        int stepProgress = 25;

        if ("solicitada".equals(estado)) {
            stepProgress = 25;
            tvEta.setText("Aguardando confirmación del móvil");
            tvStepsLabels.setText("● Solicitado  ○ Aceptado  ○ En camino  ○ En el lugar");
        } else if ("asignada".equals(estado)) {
            stepProgress = 50;
            tvEta.setText("Móvil asignado • Saliendo en breve (~" + asistencia.tiempoEstimadoMin + " min)");
            tvStepsLabels.setText("✓ Solicitado  ● Aceptado  ○ En camino  ○ En el lugar");
        } else if ("en_camino".equals(estado)) {
            stepProgress = 75;
            long baseSeg = asistencia.segundosEnCamino != null ? asistencia.segundosEnCamino : 0;
            long elapsed = baseSeg + ((System.currentTimeMillis() - recibidoEnMs) / 1000L);
            progreso = Math.min(1.0, (double) elapsed / (double) totalSeg);
            restantesSeg = Math.max(0L, totalSeg - elapsed);
            String etaLabel = restantesSeg <= 0 ? "Llegando ahora"
                    : restantesSeg < 60 ? "Menos de 1 min"
                    : Math.ceil(restantesSeg / 60.0) + " min";
            tvEta.setText("En camino • Llega en " + etaLabel);
            tvStepsLabels.setText("✓ Solicitado  ✓ Aceptado  ● En camino  ○ En el lugar");
        } else if ("en_lugar".equals(estado) || "finalizada".equals(estado)) {
            stepProgress = 100;
            progreso = 1.0;
            tvEta.setText("finalizada".equals(estado) ? "Auxilio finalizado" : "El móvil ya llegó al lugar");
            tvStepsLabels.setText("✓ Solicitado  ✓ Aceptado  ✓ En camino  ✓ En el lugar");
        }
        pbStep.setProgress(stepProgress);

        if (mapInitialized) {
            boolean showMov = !"solicitada".equals(estado);
            double destLat = asistencia.latitud;
            double destLng = asistencia.longitud;
            double origLat = asistencia.origenLatitud != null ? asistencia.origenLatitud : destLat - 0.014;
            double origLng = asistencia.origenLongitud != null ? asistencia.origenLongitud : destLng - 0.012;
            double curLat = origLat + (destLat - origLat) * progreso;
            double curLng = origLng + (destLng - origLng) * progreso;
            String js = String.format(Locale.US, "if(window.updateTruck){window.updateTruck(%f,%f,%s);}",
                    curLat, curLng, showMov ? "true" : "false");
            webMap.evaluateJavascript(js, null);
        }
    }
}
