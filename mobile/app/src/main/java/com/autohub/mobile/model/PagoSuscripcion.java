package com.autohub.mobile.model;

import com.autohub.mobile.data.UiFormatters;

import org.json.JSONArray;
import org.json.JSONObject;

import java.util.ArrayList;
import java.util.List;

/**
 * Payment and plan upgrade record matching backend PagoSuscripcion.to_dict().
 */
public class PagoSuscripcion {
    public int id;
    public int usuarioId;
    public String usuarioNombre;
    public int suscripcionId;
    public String planCodigo;
    public String planNombre;
    public double monto;
    public String moneda;
    public String estado;
    public String mpOrderId;
    public String detalleEstado;
    public boolean esSimulacion;
    public String fechaCreacion;

    public static PagoSuscripcion fromJson(JSONObject o) {
        PagoSuscripcion p = new PagoSuscripcion();
        p.id = o.optInt("id", 0);
        p.usuarioId = o.optInt("usuario_id", 0);
        p.usuarioNombre = UiFormatters.safeStr(o, "usuario_nombre", "");
        p.suscripcionId = o.optInt("suscripcion_id", 0);
        p.planCodigo = UiFormatters.safeStr(o, "plan_codigo", "");
        p.planNombre = UiFormatters.safeStr(o, "plan_nombre", "");
        p.monto = o.optDouble("monto", 0.0);
        p.moneda = UiFormatters.safeStr(o, "moneda", "ARS");
        p.estado = UiFormatters.safeStr(o, "estado", "pendiente");
        p.mpOrderId = UiFormatters.safeStr(o, "mp_order_id", "");
        p.detalleEstado = UiFormatters.safeStr(o, "detalle_estado", "");
        p.esSimulacion = o.optBoolean("es_simulacion", false);
        p.fechaCreacion = UiFormatters.safeStr(o, "fecha_creacion", "");
        return p;
    }

    public static List<PagoSuscripcion> listFromJson(JSONArray arr) {
        List<PagoSuscripcion> list = new ArrayList<>();
        if (arr == null) return list;
        for (int i = 0; i < arr.length(); i++) {
            JSONObject o = arr.optJSONObject(i);
            if (o != null) list.add(fromJson(o));
        }
        return list;
    }
}
