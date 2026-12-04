package com.autohub.mobile.ui.common;

import android.app.Dialog;
import android.os.Bundle;
import android.view.LayoutInflater;
import android.view.View;
import android.view.ViewGroup;
import android.widget.FrameLayout;
import android.widget.LinearLayout;
import android.widget.TextView;

import androidx.annotation.NonNull;
import androidx.annotation.Nullable;
import androidx.core.content.ContextCompat;

import com.autohub.mobile.R;
import com.google.android.material.bottomsheet.BottomSheetBehavior;
import com.google.android.material.bottomsheet.BottomSheetDialog;
import com.google.android.material.bottomsheet.BottomSheetDialogFragment;
import com.google.android.material.card.MaterialCardView;

public class ComparativaBottomSheet extends BottomSheetDialogFragment {
    private static final String[][] ROWS = {
            {"Historial Digital Centralizado", "AutoHub acompaña al vehículo toda su vida útil y es portable entre talleres.", "Drivvo: Sí • ACA: No • TallerApp: Solo taller"},
            {"Conexión Directa con Talleres", "Los talleres cargan diagnósticos y órdenes digitales que actualizan el historial.", "Drivvo: No • ACA: No • TallerApp: Sí"},
            {"Auxilio Vial SOS en Vivo", "Botón de emergencia con geolocalización y seguimiento del móvil en el mapa.", "Drivvo: No • ACA: Sí • TallerApp: No"},
            {"Presupuestos Online", "Solicitá cotizaciones a talleres verificados y aceptá o rechazá desde la app.", "Drivvo: No • ACA: No • TallerApp: Interno"},
            {"Órdenes e Inventario de Repuestos", "Mecánicos imputan repuestos en rampa y avanzan etapas en tiempo real.", "Drivvo: No • ACA: No • TallerApp: Sí"},
            {"Alertas Predictivas por Kilometraje", "Calcula automáticamente cuándo corresponde el próximo service según el odómetro.", "Drivvo: Sí • ACA: No • TallerApp: No"},
            {"Calificaciones Auditadas", "Red de confianza moderada por Super Admin para talleres y grúas.", "Drivvo: No • ACA: No • TallerApp: No"}
    };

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

    @Nullable
    @Override
    public View onCreateView(@NonNull LayoutInflater inflater, @Nullable ViewGroup container, @Nullable Bundle savedInstanceState) {
        return inflater.inflate(R.layout.sheet_comparativa, container, false);
    }

    @Override
    public void onViewCreated(@NonNull View view, @Nullable Bundle savedInstanceState) {
        super.onViewCreated(view, savedInstanceState);
        LinearLayout container = view.findViewById(R.id.containerComparativa);
        view.findViewById(R.id.btnCloseComparativa).setOnClickListener(v -> dismiss());

        int dp12 = (int) (12 * getResources().getDisplayMetrics().density);
        int dp8 = (int) (8 * getResources().getDisplayMetrics().density);

        for (String[] row : ROWS) {
            MaterialCardView card = new MaterialCardView(requireContext());
            LinearLayout.LayoutParams lp = new LinearLayout.LayoutParams(
                    ViewGroup.LayoutParams.MATCH_PARENT, ViewGroup.LayoutParams.WRAP_CONTENT);
            lp.bottomMargin = dp8;
            card.setLayoutParams(lp);
            card.setRadius(dp12);
            card.setStrokeColor(ContextCompat.getColor(requireContext(), R.color.border_slate));
            card.setStrokeWidth((int) getResources().getDisplayMetrics().density);
            card.setCardBackgroundColor(ContextCompat.getColor(requireContext(), R.color.surface_card));

            LinearLayout inner = new LinearLayout(requireContext());
            inner.setOrientation(LinearLayout.VERTICAL);
            inner.setPadding(dp12, dp12, dp12, dp12);

            TextView title = new TextView(requireContext());
            title.setText("✓ " + row[0]);
            title.setTextColor(ContextCompat.getColor(requireContext(), R.color.brand_blue_dark));
            title.setTextSize(14f);
            title.setTypeface(null, android.graphics.Typeface.BOLD);

            TextView desc = new TextView(requireContext());
            desc.setText(row[1]);
            desc.setTextColor(ContextCompat.getColor(requireContext(), R.color.ink_secondary));
            desc.setTextSize(12f);
            desc.setPadding(0, dp8 / 2, 0, dp8 / 2);

            TextView vs = new TextView(requireContext());
            vs.setText(row[2]);
            vs.setTextColor(ContextCompat.getColor(requireContext(), R.color.ink_muted));
            vs.setTextSize(11f);

            inner.addView(title);
            inner.addView(desc);
            inner.addView(vs);
            card.addView(inner);
            container.addView(card);
        }
    }
}
