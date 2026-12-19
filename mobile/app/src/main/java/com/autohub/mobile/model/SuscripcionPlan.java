package com.autohub.mobile.model;

import com.autohub.mobile.data.UiFormatters;

import org.json.JSONArray;
import org.json.JSONObject;

import java.util.ArrayList;
import java.util.List;

/**
 * Subscription plan model matching backend Suscripcion.to_dict().
 */
public class SuscripcionPlan {
    public int id;
    public String codigo;
    public String nombre;
    public String publico;
    public Integer limiteVehiculos;
    public Integer limiteEventosMes;
    public Integer limiteServicios;
    public boolean incluyeEstadisticas;
    public boolean incluyeSucursales;
    public boolean incluyeIntegraciones;
    public String descripcion;
    public double precioMensual;
    public boolean activo;
    public boolean soloSuperAdmin;

    public static SuscripcionPlan fromJson(JSONObject o) {
        SuscripcionPlan p = new SuscripcionPlan();
        p.id = o.optInt("id", 0);
        p.codigo = UiFormatters.safeStr(o, "codigo", "");
        p.nombre = UiFormatters.safeStr(o, "nombre", "");
        p.publico = UiFormatters.safeStr(o, "publico", "propietario");
        p.limiteVehiculos = o.isNull("limite_vehiculos") ? null : o.optInt("limite_vehiculos");
        p.limiteEventosMes = o.isNull("limite_eventos_mes") ? null : o.optInt("limite_eventos_mes");
        p.limiteServicios = o.isNull("limite_servicios") ? null : o.optInt("limite_servicios");
        p.incluyeEstadisticas = o.optBoolean("incluye_estadisticas", false);
        p.incluyeSucursales = o.optBoolean("incluye_sucursales", false);
        p.incluyeIntegraciones = o.optBoolean("incluye_integraciones", false);
        p.descripcion = UiFormatters.safeStr(o, "descripcion", "");
        p.precioMensual = o.optDouble("precio_mensual", 0.0);
        p.activo = o.optBoolean("activo", true);
        p.soloSuperAdmin = o.optBoolean("solo_super_admin", false);
        return p;
    }

    public static List<SuscripcionPlan> listFromJson(JSONArray arr) {
        List<SuscripcionPlan> list = new ArrayList<>();
        if (arr == null) return list;
        for (int i = 0; i < arr.length(); i++) {
            JSONObject o = arr.optJSONObject(i);
            if (o != null) list.add(fromJson(o));
        }
        return list;
    }

    public boolean isFreePropietario() {
        return "propietario_free".equals(codigo) && precioMensual <= 0.0;
    }

    public boolean isFeatured() {
        return "propietario_premium".equals(codigo)
                || "prestador_full".equals(codigo)
                || "enterprise".equals(codigo);
    }

    public List<String> buildFeatures() {
        List<String> feats = new ArrayList<>();
        if ("propietario".equals(publico)) {
            if (limiteVehiculos == null) {
                feats.add("Vehículos ilimitados");
            } else if (limiteVehiculos == 1) {
                feats.add("1 Vehículo");
            } else {
                feats.add("Hasta " + limiteVehiculos + " vehículos");
            }
            if (limiteEventosMes == null) {
                feats.add("Eventos mensuales ilimitados");
            } else {
                feats.add("Hasta " + limiteEventosMes + " eventos / mes");
            }
            feats.add("Historial vehicular completo");
            if ("propietario_free".equals(codigo)) {
                feats.add("Alertas básicas de service");
            } else if ("propietario_full".equals(codigo)) {
                feats.add("Uso sin límites mensuales");
            } else {
                feats.add("Presupuestos y auxilio SOS");
            }
        } else if ("prestador".equals(publico)) {
            feats.add(limiteServicios == null ? "Servicios ilimitados" : "Hasta " + limiteServicios + " servicios");
            feats.add("Perfil, ubicación y solicitudes");
            feats.add(incluyeEstadisticas ? "Estadísticas y métricas" : "Panel operativo estándar");
            feats.add(incluyeSucursales ? "Múltiples sucursales" : "1 sede / taller");
        } else {
            feats.add("Flotas, vehículos y usuarios ilimitados");
            feats.add("Panel de control y reportes");
            feats.add("Múltiples sucursales");
            feats.add(incluyeIntegraciones ? "Integración con sistemas externos" : "Soporte corporativo");
        }
        return feats;
    }
}
