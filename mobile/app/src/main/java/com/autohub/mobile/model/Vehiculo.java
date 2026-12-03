package com.autohub.mobile.model;

import com.autohub.mobile.data.UiFormatters;
import org.json.JSONArray;
import org.json.JSONObject;
import java.util.ArrayList;
import java.util.List;

public class Vehiculo {
    public int id;
    public int propietarioId;
    public String propietarioNombre;
    public String patente;
    public String marca;
    public String modelo;
    public int anio;
    public int kilometraje;
    public String combustible;
    public String polizaSeguro;
    public String color;
    public String fechaRegistro;

    public static Vehiculo fromJson(JSONObject o) {
        if (o == null) return null;
        Vehiculo v = new Vehiculo();
        v.id = o.optInt("id", 0);
        v.propietarioId = o.optInt("propietario_id", 0);
        v.propietarioNombre = UiFormatters.safeStr(o, "propietario_nombre", "Propietario");
        v.patente = UiFormatters.safeStr(o, "patente", "");
        v.marca = UiFormatters.safeStr(o, "marca", "");
        v.modelo = UiFormatters.safeStr(o, "modelo", "");
        v.anio = o.optInt("anio", 2022);
        v.kilometraje = o.optInt("kilometraje", 0);
        v.combustible = UiFormatters.safeStr(o, "combustible", "Nafta");
        v.polizaSeguro = UiFormatters.safeStr(o, "poliza_seguro", "Sin informar");
        v.color = UiFormatters.safeStr(o, "color", "Gris");
        v.fechaRegistro = UiFormatters.safeStr(o, "fecha_registro", "");
        return v;
    }

    public static List<Vehiculo> listFromJson(JSONArray arr) {
        List<Vehiculo> list = new ArrayList<>();
        if (arr == null) return list;
        for (int i = 0; i < arr.length(); i++) {
            JSONObject o = arr.optJSONObject(i);
            if (o != null) list.add(fromJson(o));
        }
        return list;
    }

    public String getTitulo() {
        return (marca + " " + modelo).trim();
    }
}
