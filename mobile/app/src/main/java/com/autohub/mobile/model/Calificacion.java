package com.autohub.mobile.model;

import org.json.JSONArray;
import org.json.JSONObject;
import java.util.ArrayList;
import java.util.List;

public class Calificacion {
    public int id;
    public int usuarioId;
    public String usuarioNombre;
    public Integer tallerId;
    public Integer proveedorId;
    public String destinoNombre;
    public String tipoEntidad;
    public int puntuacion;
    public String comentario;
    public String fecha;
    public boolean moderado;
    public boolean reportado;

    public static Calificacion fromJson(JSONObject o) {
        Calificacion c = new Calificacion();
        c.id = o.optInt("id", 0);
        c.usuarioId = o.optInt("usuario_id", 0);
        c.usuarioNombre = o.optString("usuario_nombre", "Usuario");
        c.tallerId = o.isNull("taller_id") ? null : o.optInt("taller_id");
        c.proveedorId = o.isNull("proveedor_id") ? null : o.optInt("proveedor_id");
        c.destinoNombre = o.optString("destino_nombre", "General");
        c.tipoEntidad = o.optString("tipo_entidad", "taller");
        c.puntuacion = o.optInt("puntuacion", 5);
        c.comentario = o.isNull("comentario") ? "" : o.optString("comentario", "");
        c.fecha = o.optString("fecha", "");
        c.moderado = o.optBoolean("moderado", false);
        c.reportado = o.optBoolean("reportado", false);
        return c;
    }

    public static List<Calificacion> listFromJson(JSONArray arr) {
        List<Calificacion> list = new ArrayList<>();
        if (arr == null) return list;
        for (int i = 0; i < arr.length(); i++) {
            JSONObject o = arr.optJSONObject(i);
            if (o != null) list.add(fromJson(o));
        }
        return list;
    }
}
