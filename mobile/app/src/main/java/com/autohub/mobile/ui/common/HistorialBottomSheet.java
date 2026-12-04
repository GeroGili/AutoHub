package com.autohub.mobile.ui.common;

import android.app.Dialog;
import android.os.Bundle;
import android.view.LayoutInflater;
import android.view.View;
import android.view.ViewGroup;
import android.widget.FrameLayout;
import android.widget.LinearLayout;
import android.widget.ProgressBar;
import android.widget.TextView;

import androidx.annotation.NonNull;
import androidx.annotation.Nullable;
import androidx.core.content.ContextCompat;

import com.autohub.mobile.R;
import com.autohub.mobile.data.ApiClient;
import com.autohub.mobile.data.UiFormatters;
import com.autohub.mobile.model.HistorialData;
import com.google.android.material.bottomsheet.BottomSheetBehavior;
import com.google.android.material.bottomsheet.BottomSheetDialog;
import com.google.android.material.bottomsheet.BottomSheetDialogFragment;
import com.google.android.material.button.MaterialButton;
import com.google.android.material.card.MaterialCardView;
import com.google.android.material.dialog.MaterialAlertDialogBuilder;

import org.json.JSONObject;

public class HistorialBottomSheet extends BottomSheetDialogFragment {
    private static final String ARG_VEHICULO_ID = "vehiculo_id";

    public static HistorialBottomSheet newInstance(int vehiculoId) {
        HistorialBottomSheet sheet = new HistorialBottomSheet();
        Bundle args = new Bundle();
        args.putInt(ARG_VEHICULO_ID, vehiculoId);
        sheet.setArguments(args);
        return sheet;
    }

    @Nullable
    @Override
    public View onCreateView(@NonNull LayoutInflater inflater, @Nullable ViewGroup container, @Nullable Bundle savedInstanceState) {
        return inflater.inflate(R.layout.sheet_historial, container, false);
    }

    @Override
    public void onStart() {
        super.onStart();
        setCancelable(true);
        Dialog d = getDialog();
        if (d instanceof BottomSheetDialog) {
            d.setCanceledOnTouchOutside(true);
            FrameLayout bs = d.findViewById(com.google.android.material.R.id.design_bottom_sheet);
            if (bs != null) {
                BottomSheetBehavior<FrameLayout> behavior = BottomSheetBehavior.from(bs);
                behavior.setSkipCollapsed(true);
                behavior.setState(BottomSheetBehavior.STATE_EXPANDED);
            }
        }
    }

    @Override
    public void onViewCreated(@NonNull View view, @Nullable Bundle savedInstanceState) {
        super.onViewCreated(view, savedInstanceState);
        int vehiculoId = getArguments() != null ? getArguments().getInt(ARG_VEHICULO_ID, 0) : 0;

        view.findViewById(R.id.btnHistClose).setOnClickListener(v -> dismiss());
        view.findViewById(R.id.btnHistCerrarBottom).setOnClickListener(v -> dismiss());
        TextView tvTitle = view.findViewById(R.id.tvHistVehiculoTitle);
        TextView tvMeta = view.findViewById(R.id.tvHistVehiculoMeta);
        ProgressBar pb = view.findViewById(R.id.pbHistorial);
        TextView tvError = view.findViewById(R.id.tvHistError);
        LinearLayout layoutContent = view.findViewById(R.id.layoutHistContent);
        LinearLayout layoutAlertas = view.findViewById(R.id.layoutHistAlertas);
        TextView tvStatServ = view.findViewById(R.id.tvHistStatServicios);
        TextView tvStatOrd = view.findViewById(R.id.tvHistStatOrdenes);
        TextView tvStatSos = view.findViewById(R.id.tvHistStatSos);
        TextView tvStatGasto = view.findViewById(R.id.tvHistStatGasto);
        LinearLayout containerTimeline = view.findViewById(R.id.containerTimeline);

        ApiClient api = new ApiClient(requireContext());
        api.getHistorial(vehiculoId, new ApiClient.Callback<JSONObject>() {
            @Override
            public void onSuccess(JSONObject dataObj) {
                if (!isAdded()) return;
                pb.setVisibility(View.GONE);
                HistorialData data = HistorialData.fromJson(dataObj);
                if (data == null || data.vehiculo == null) {
                    tvError.setVisibility(View.VISIBLE);
                    tvError.setText("No se pudo cargar el historial del vehículo.");
                    return;
                }

                layoutContent.setVisibility(View.VISIBLE);
                tvTitle.setText(data.vehiculo.getTitulo() + " (" + data.vehiculo.anio + ")");
                tvMeta.setText(data.vehiculo.patente + " • " + UiFormatters.formatKm(data.vehiculo.kilometraje) + " • " + data.vehiculo.combustible);

                tvStatServ.setText(String.valueOf(data.totalServicios));
                tvStatOrd.setText(String.valueOf(data.totalReparaciones));
                tvStatSos.setText(String.valueOf(data.totalAsistencias));
                tvStatGasto.setText(UiFormatters.formatCurrency(data.gastoTotalAcumulado));

                if (!data.alertas.isEmpty()) {
                    layoutAlertas.setVisibility(View.VISIBLE);
                    layoutAlertas.removeAllViews();
                    TextView header = new TextView(requireContext());
                    header.setText("⚠ Alerta preventiva de mantenimiento");
                    header.setTextColor(ContextCompat.getColor(requireContext(), R.color.warning_amber_dark));
                    header.setTypeface(null, android.graphics.Typeface.BOLD);
                    header.setTextSize(13f);
                    layoutAlertas.addView(header);

                    for (HistorialData.Alerta al : data.alertas) {
                        TextView msg = new TextView(requireContext());
                        msg.setText("• " + al.mensaje);
                        msg.setTextColor(ContextCompat.getColor(requireContext(), R.color.ink_primary));
                        msg.setTextSize(12f);
                        layoutAlertas.addView(msg);
                    }
                }

                containerTimeline.removeAllViews();
                if (data.timeline.isEmpty()) {
                    TextView empty = new TextView(requireContext());
                    empty.setText("Aún no hay registros cargados para este vehículo.");
                    empty.setTextColor(ContextCompat.getColor(requireContext(), R.color.ink_muted));
                    empty.setPadding(0, 16, 0, 16);
                    containerTimeline.addView(empty);
                    return;
                }

                float d = getResources().getDisplayMetrics().density;
                int pad = (int) (14 * d);
                int gap = (int) (10 * d);

                for (HistorialData.TimelineItem item : data.timeline) {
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

                    LinearLayout topRow = new LinearLayout(requireContext());
                    topRow.setOrientation(LinearLayout.HORIZONTAL);
                    topRow.setGravity(android.view.Gravity.CENTER_VERTICAL);
                    TextView badge = new TextView(requireContext());
                    badge.setText(item.tipo);
                    badge.setTextSize(11f);
                    badge.setTypeface(null, android.graphics.Typeface.BOLD);
                    int badgeColor = item.tipo.contains("Preventivo") ? R.color.brand_blue_dark
                            : item.tipo.contains("Taller") ? R.color.indigo_600 : R.color.sos_red;
                    badge.setTextColor(ContextCompat.getColor(requireContext(), badgeColor));

                    TextView fecha = new TextView(requireContext());
                    fecha.setText(item.fecha);
                    fecha.setTextSize(11f);
                    fecha.setTextColor(ContextCompat.getColor(requireContext(), R.color.ink_muted));
                    fecha.setGravity(android.view.Gravity.END);
                    LinearLayout.LayoutParams flp = new LinearLayout.LayoutParams(0, ViewGroup.LayoutParams.WRAP_CONTENT, 1f);
                    fecha.setLayoutParams(flp);

                    topRow.addView(badge);
                    topRow.addView(fecha);
                    col.addView(topRow);

                    if (item.estado != null && !item.estado.isEmpty()) {
                        TextView tvEstado = new TextView(requireContext());
                        tvEstado.setText("Estado: " + item.estado);
                        tvEstado.setTextSize(11f);
                        tvEstado.setTypeface(null, android.graphics.Typeface.BOLD);
                        String estLow = item.estado.toLowerCase();
                        int estBg;
                        int estFg;
                        if (estLow.contains("finaliz") || estLow.contains("entreg") || estLow.contains("complet")) {
                            estBg = R.drawable.bg_pill_emerald;
                            estFg = R.color.success_emerald;
                        } else if (estLow.contains("espera") || estLow.contains("pendiente") || estLow.contains("diagnost")) {
                            estBg = R.drawable.bg_pill_amber;
                            estFg = R.color.warning_amber_dark;
                        } else if (estLow.contains("cancel")) {
                            estBg = R.drawable.bg_pill_red;
                            estFg = R.color.sos_red_dark;
                        } else {
                            estBg = R.drawable.bg_pill_blue;
                            estFg = R.color.brand_blue_dark;
                        }
                        tvEstado.setBackgroundResource(estBg);
                        tvEstado.setTextColor(ContextCompat.getColor(requireContext(), estFg));
                        tvEstado.setPadding((int) (8 * d), (int) (3 * d), (int) (8 * d), (int) (3 * d));
                        LinearLayout.LayoutParams elp = new LinearLayout.LayoutParams(
                                ViewGroup.LayoutParams.WRAP_CONTENT, ViewGroup.LayoutParams.WRAP_CONTENT);
                        elp.topMargin = (int) (6 * d);
                        tvEstado.setLayoutParams(elp);
                        col.addView(tvEstado);
                    }

                    TextView title = new TextView(requireContext());
                    title.setText(item.titulo);
                    title.setTextSize(15f);
                    title.setTypeface(null, android.graphics.Typeface.BOLD);
                    title.setTextColor(ContextCompat.getColor(requireContext(), R.color.ink_primary));
                    title.setPadding(0, (int) (6 * d), 0, 0);
                    col.addView(title);

                    if (item.descripcion != null && !item.descripcion.isEmpty()) {
                        TextView desc = new TextView(requireContext());
                        desc.setText(item.descripcion);
                        desc.setTextSize(13f);
                        desc.setTextColor(ContextCompat.getColor(requireContext(), R.color.ink_secondary));
                        desc.setPadding(0, (int) (4 * d), 0, 0);
                        col.addView(desc);
                    }

                    if (item.repuestos != null && !item.repuestos.isEmpty()) {
                        TextView repTv = new TextView(requireContext());
                        repTv.setText("Repuestos/Insumos: " + item.repuestos);
                        repTv.setTextSize(12f);
                        repTv.setTextColor(ContextCompat.getColor(requireContext(), R.color.ink_primary));
                        repTv.setPadding(0, (int) (4 * d), 0, 0);
                        col.addView(repTv);
                    }

                    StringBuilder meta = new StringBuilder();
                    if (item.kilometraje != null) meta.append(UiFormatters.formatKm(item.kilometraje)).append(" • ");
                    meta.append(item.entidad);
                    if (item.mecanicoNombre != null && !item.mecanicoNombre.isEmpty()) {
                        meta.append(" • Mec: ").append(item.mecanicoNombre);
                    }
                    if (item.costo > 0) {
                        meta.append(" • ").append(UiFormatters.formatCurrency(item.costo));
                    }

                    TextView metaTv = new TextView(requireContext());
                    metaTv.setText(meta.toString());
                    metaTv.setTextSize(12f);
                    metaTv.setTextColor(ContextCompat.getColor(requireContext(), R.color.ink_muted));
                    metaTv.setPadding(0, (int) (8 * d), 0, 0);
                    col.addView(metaTv);

                    if (item.detalles != null) {
                        MaterialButton btnDet = new MaterialButton(requireContext(), null,
                                com.google.android.material.R.attr.materialButtonOutlinedStyle);
                        btnDet.setText("Ver ficha completa");
                        btnDet.setTextSize(12f);
                        LinearLayout.LayoutParams blp = new LinearLayout.LayoutParams(
                                ViewGroup.LayoutParams.WRAP_CONTENT, ViewGroup.LayoutParams.WRAP_CONTENT);
                        blp.topMargin = (int) (8 * d);
                        btnDet.setLayoutParams(blp);
                        btnDet.setOnClickListener(v -> showDetailDialog(item));
                        col.addView(btnDet);
                    }

                    card.addView(col);
                    containerTimeline.addView(card);
                }
            }

            @Override
            public void onError(String message) {
                if (!isAdded()) return;
                pb.setVisibility(View.GONE);
                tvError.setVisibility(View.VISIBLE);
                tvError.setText(message);
            }
        });
    }

    private void showDetailDialog(HistorialData.TimelineItem item) {
        HistorialData.Detalles det = item.detalles;
        StringBuilder sb = new StringBuilder();
        sb.append("Referencia: ").append(det.codigoReferencia).append("\n");
        sb.append("Tipo: ").append(det.tipoIntervencion).append("\n");
        sb.append("Estado: ").append(det.estado).append("\n\n");
        sb.append("Taller: ").append(det.tallerNombre).append("\n");
        if (!det.tallerDireccion.isEmpty()) sb.append("Dirección: ").append(det.tallerDireccion).append("\n");
        if (!det.tallerTelefono.isEmpty()) sb.append("Tel. taller: ").append(det.tallerTelefono).append("\n");
        if (!det.mecanicoNombre.isEmpty()) sb.append("Mecánico: ").append(det.mecanicoNombre).append("\n\n");
        sb.append("Problema / Motivo:\n").append(det.problemaReportado).append("\n\n");
        sb.append("Trabajo realizado:\n").append(det.trabajoRealizado).append("\n\n");
        sb.append("Repuestos / Insumos:\n").append(det.repuestosUsados).append("\n\n");
        if (det.kilometraje != null) sb.append("Kilometraje: ").append(UiFormatters.formatKm(det.kilometraje)).append("\n");
        if (det.proximoKilometraje != null) sb.append("Próximo service: ").append(UiFormatters.formatKm(det.proximoKilometraje)).append("\n");
        if (det.costoManoObra != null) sb.append("Mano de obra: ").append(UiFormatters.formatCurrency(det.costoManoObra)).append("\n");
        if (det.costoRepuestos != null) sb.append("Repuestos: ").append(UiFormatters.formatCurrency(det.costoRepuestos)).append("\n");
        sb.append("Costo total: ").append(UiFormatters.formatCurrency(det.costoTotal)).append("\n");
        sb.append("Ingreso: ").append(det.fechaIngreso);
        if (!det.fechaFinalizacion.isEmpty()) sb.append(" • Finalizado: ").append(det.fechaFinalizacion);

        new MaterialAlertDialogBuilder(requireContext())
                .setTitle(item.titulo)
                .setMessage(sb.toString())
                .setPositiveButton("Cerrar", null)
                .show();
    }
}
