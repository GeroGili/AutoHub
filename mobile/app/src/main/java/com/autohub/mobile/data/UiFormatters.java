package com.autohub.mobile.data;

import android.content.Context;
import android.content.Intent;
import android.net.Uri;
import android.widget.Toast;

import org.json.JSONObject;

import java.text.NumberFormat;
import java.util.Locale;

public class UiFormatters {
    private static final Locale ES_AR = new Locale("es", "AR");

    public static String safeStr(JSONObject o, String key, String fallback) {
        if (o == null || o.isNull(key)) return fallback;
        String val = o.optString(key, fallback);
        return "null".equals(val) ? fallback : val;
    }

    public static int parseInt(String raw, int fallback) {
        if (raw == null) return fallback;
        try {
            return Integer.parseInt(raw.trim());
        } catch (Exception e) {
            return fallback;
        }
    }

    public static double parseDouble(String raw, double fallback) {
        if (raw == null) return fallback;
        try {
            return Double.parseDouble(raw.trim().replace(",", "."));
        } catch (Exception e) {
            return fallback;
        }
    }

    public static String formatKm(int km) {
        NumberFormat nf = NumberFormat.getIntegerInstance(ES_AR);
        return nf.format(km) + " km";
    }

    public static String formatCurrency(double amount) {
        NumberFormat nf = NumberFormat.getNumberInstance(ES_AR);
        nf.setMaximumFractionDigits(0);
        return "$ " + nf.format(Math.round(amount));
    }

    public static String initials(String fullName) {
        if (fullName == null || fullName.trim().isEmpty()) return "AU";
        String[] parts = fullName.trim().split("\\s+");
        if (parts.length == 1) {
            return parts[0].substring(0, Math.min(2, parts[0].length())).toUpperCase(Locale.ROOT);
        }
        return ("" + parts[0].charAt(0) + parts[parts.length - 1].charAt(0)).toUpperCase(Locale.ROOT);
    }

    public static String roleLabel(String rol) {
        if (rol == null) return "Usuario";
        switch (rol) {
            case "propietario":
                return "Propietario";
            case "admin_taller":
                return "Admin de taller";
            case "mecanico":
                return "Mecánico";
            case "provedor_asistencia":
            case "proveedor_asistencia":
            case "asistencia":
                return "Auxilio vial";
            case "super_admin":
                return "Super Admin";
            default:
                return rol;
        }
    }

    public static String formatAsistenciaEstado(String estado) {
        if (estado == null) return "";
        switch (estado) {
            case "solicitada":
                return "Pendiente de confirmación";
            case "asignada":
                return "Asignada";
            case "en_camino":
                return "En camino";
            case "en_lugar":
                return "En el lugar";
            case "finalizada":
                return "Finalizada";
            case "cancelada":
                return "Cancelada";
            default:
                return estado;
        }
    }

    public static void dialPhone(Context context, String phone) {
        if (context == null || phone == null || phone.trim().isEmpty()) return;
        String sanitized = phone.replaceAll("[^0-9+]", "");
        if (sanitized.isEmpty()) return;
        Intent intent = new Intent(Intent.ACTION_DIAL, Uri.parse("tel:" + sanitized));
        try {
            context.startActivity(intent);
        } catch (Exception e) {
            Toast.makeText(context, "No se pudo abrir la app de llamadas", Toast.LENGTH_SHORT).show();
        }
    }

    public static void openDirections(Context context, double lat, double lng, String label) {
        if (context == null) return;
        String url = "https://www.google.com/maps/dir/?api=1&destination=" + lat + "," + lng;
        Intent intent = new Intent(Intent.ACTION_VIEW, Uri.parse(url));
        try {
            context.startActivity(intent);
        } catch (Exception e) {
            Toast.makeText(context, "No se encontró una app de mapas instalada", Toast.LENGTH_SHORT).show();
        }
    }
}
