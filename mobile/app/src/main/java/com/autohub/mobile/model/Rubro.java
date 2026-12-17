package com.autohub.mobile.model;

import com.autohub.mobile.data.UiFormatters;
import org.json.JSONArray;
import org.json.JSONObject;
import java.util.ArrayList;
import java.util.List;

/**
 * Master classifier category ("rubro") managed by Super Admin for workshops and SOS providers.
 */
public class Rubro {
    public int id;
    public String nombre;
    public String descripcion;
    public String tipo; // taller, prestador, ambos
    public boolean activo;
    public int talleresCount;
    public int proveedoresCount;
    public int usoCount;
    public String fechaCreacion;

    public static Rubro fromJson(JSONObject o) {
        Rubro r = new Rubro();
        r.id = o.optInt("id", 0);
        r.nombre = UiFormatters.safeStr(o, "nombre", "");
        r.descripcion = UiFormatters.safeStr(o, "descripcion", "");
        r.tipo = UiFormatters.safeStr(o, "tipo", "taller");
        r.activo = o.optBoolean("activo", true);
        r.talleresCount = o.optInt("talleres_count", 0);
        r.proveedoresCount = o.optInt("proveedores_count", 0);
        r.usoCount = o.optInt("uso_count", r.talleresCount + r.proveedoresCount);
        r.fechaCreacion = UiFormatters.safeStr(o, "fecha_creacion", "");
        return r;
    }

    public static List<Rubro> listFromJson(JSONArray arr) {
        List<Rubro> list = new ArrayList<>();
        if (arr == null) return list;
        for (int i = 0; i < arr.length(); i++) {
            JSONObject o = arr.optJSONObject(i);
            if (o != null) list.add(fromJson(o));
        }
        return list;
    }
}
