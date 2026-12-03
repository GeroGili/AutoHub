package com.autohub.mobile.model;

import org.json.JSONArray;
import org.json.JSONObject;
import java.util.ArrayList;
import java.util.List;

public class Presupuesto {
    public int id;
    public int vehiculoId;
    public String vehiculoInfo;
    public int propietarioId;
    public String propietarioNombre;
    public int tallerId;
    public String tallerNombre;
    public String descripcionProblema;
    public double montoEstimado;
    public String detalleItems;
    public String estado;
    public String fechaSolicitud;
    public String fechaRespuesta;

    public static Presupuesto fromJson(JSONObject o) {
        Presupuesto p = new Presupuesto();
        p.id = o.optInt("id", 0);
        p.vehiculoId = o.optInt("vehiculo_id", 0);
        p.vehiculoInfo = o.optString("vehiculo_info", "");
        p.propietarioId = o.optInt("propietario_id", 0);
        p.propietarioNombre = o.optString("propietario_nombre", "");
        p.tallerId = o.optInt("taller_id", 0);
        p.tallerNombre = o.optString("taller_nombre", "Taller");
        p.descripcionProblema = o.optString("descripcion_problema", "");
        p.montoEstimado = o.optDouble("monto_estimado", 0.0);
        p.detalleItems = o.isNull("detalle_items") ? "" : o.optString("detalle_items", "");
        p.estado = o.optString("estado", "pendiente");
        p.fechaSolicitud = o.optString("fecha_solicitud", "");
        p.fechaRespuesta = o.isNull("fecha_respuesta") ? "" : o.optString("fecha_respuesta", "");
        return p;
    }

    public static List<Presupuesto> listFromJson(JSONArray arr) {
        List<Presupuesto> list = new ArrayList<>();
        if (arr == null) return list;
        for (int i = 0; i < arr.length(); i++) {
            JSONObject o = arr.optJSONObject(i);
            if (o != null) list.add(fromJson(o));
        }
        return list;
    }
}
