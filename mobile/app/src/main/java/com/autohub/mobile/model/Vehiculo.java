package com.autohub.mobile.model;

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
        v.propietarioNombre = o.optString("propietario_nombre", "Propietario");
        v.patente = o.optString("patente", "");
        v.marca = o.optString("marca", "");
        v.modelo = o.optString("modelo", "");
        v.anio = o.optInt("anio", 2022);
        v.kilometraje = o.optInt("kilometraje", 0);
        v.combustible = o.optString("combustible", "Nafta");
        v.polizaSeguro = o.optString("poliza_seguro", "Sin informar");
        v.color = o.optString("color", "Gris");
        v.fechaRegistro = o.optString("fecha_registro", "");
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
