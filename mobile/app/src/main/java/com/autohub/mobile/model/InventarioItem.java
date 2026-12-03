package com.autohub.mobile.model;

import org.json.JSONArray;
import org.json.JSONObject;
import java.util.ArrayList;
import java.util.List;

public class InventarioItem {
    public int id;
    public int tallerId;
    public String codigo;
    public String nombre;
    public String categoria;
    public int stockActual;
    public int stockMinimo;
    public double precioUnitario;
    public String ubicacion;
    public boolean alertaReposicion;

    public static InventarioItem fromJson(JSONObject o) {
        InventarioItem item = new InventarioItem();
        item.id = o.optInt("id", 0);
        item.tallerId = o.optInt("taller_id", 1);
        item.codigo = o.optString("codigo", "");
        item.nombre = o.optString("nombre", "");
        item.categoria = o.optString("categoria", "Mantenimiento");
        item.stockActual = o.optInt("stock_actual", 0);
        item.stockMinimo = o.optInt("stock_minimo", 5);
        item.precioUnitario = o.optDouble("precio_unitario", 0.0);
        item.ubicacion = o.optString("ubicacion", "");
        item.alertaReposicion = o.optBoolean("alerta_reposicion", item.stockActual <= item.stockMinimo);
        return item;
    }

    public static List<InventarioItem> listFromJson(JSONArray arr) {
        List<InventarioItem> list = new ArrayList<>();
        if (arr == null) return list;
        for (int i = 0; i < arr.length(); i++) {
            JSONObject o = arr.optJSONObject(i);
            if (o != null) list.add(fromJson(o));
        }
        return list;
    }
}
