package com.autohub.mobile.model;

import org.json.JSONArray;
import org.json.JSONObject;
import java.util.ArrayList;
import java.util.List;

public class ProveedorAsistencia {
    public int id;
    public String nombre;
    public String telefono;
    public String email;
    public String tiposServicio;
    public String coberturaZona;
    public String estado;
    public double latitud;
    public double longitud;
    public double calificacionPromedio;
    public int unidadesDisponibles;

    public static ProveedorAsistencia fromJson(JSONObject o) {
        ProveedorAsistencia p = new ProveedorAsistencia();
        p.id = o.optInt("id", 0);
        p.nombre = o.optString("nombre", "");
        p.telefono = o.optString("telefono", "");
        p.email = o.optString("email", "");
        p.tiposServicio = o.optString("tipos_servicio", "");
        p.coberturaZona = o.optString("cobertura_zona", "");
        p.estado = o.optString("estado", "disponible");
        p.latitud = o.optDouble("latitud", -34.6080);
        p.longitud = o.optDouble("longitud", -58.3750);
        p.calificacionPromedio = o.optDouble("calificacion_promedio", 4.9);
        p.unidadesDisponibles = o.optInt("unidades_disponibles", 4);
        return p;
    }

    public static List<ProveedorAsistencia> listFromJson(JSONArray arr) {
        List<ProveedorAsistencia> list = new ArrayList<>();
        if (arr == null) return list;
        for (int i = 0; i < arr.length(); i++) {
            JSONObject o = arr.optJSONObject(i);
            if (o != null) list.add(fromJson(o));
        }
        return list;
    }
}
