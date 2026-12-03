package com.autohub.mobile.model;

import org.json.JSONArray;
import org.json.JSONObject;
import java.util.ArrayList;
import java.util.List;

public class NotificacionMantenimiento {
    public int vehiculoId;
    public String vehiculo;
    public String patente;
    public int kilometrajeActual;
    public List<Item> mantenimientos = new ArrayList<>();

    public static class Item {
        public int mantenimientoId;
        public String tipoServicio;
        public int proximoKilometraje;
        public int kilometrosRestantes;
        public String estado;

        public static Item fromJson(JSONObject o) {
            Item item = new Item();
            item.mantenimientoId = o.optInt("mantenimiento_id", 0);
            item.tipoServicio = o.optString("tipo_servicio", "");
            item.proximoKilometraje = o.optInt("proximo_kilometraje", 0);
            item.kilometrosRestantes = o.optInt("kilometros_restantes", 0);
            item.estado = o.optString("estado", "proximo");
            return item;
        }
    }

    public static NotificacionMantenimiento fromJson(JSONObject o) {
        NotificacionMantenimiento n = new NotificacionMantenimiento();
        n.vehiculoId = o.optInt("vehiculo_id", 0);
        n.vehiculo = o.optString("vehiculo", "");
        n.patente = o.optString("patente", "");
        n.kilometrajeActual = o.optInt("kilometraje_actual", 0);
        JSONArray arr = o.optJSONArray("mantenimientos");
        if (arr != null) {
            for (int i = 0; i < arr.length(); i++) {
                JSONObject item = arr.optJSONObject(i);
                if (item != null) n.mantenimientos.add(Item.fromJson(item));
            }
        }
        return n;
    }

    public static List<NotificacionMantenimiento> listFromJson(JSONArray arr) {
        List<NotificacionMantenimiento> list = new ArrayList<>();
        if (arr == null) return list;
        for (int i = 0; i < arr.length(); i++) {
            JSONObject o = arr.optJSONObject(i);
            if (o != null) list.add(fromJson(o));
        }
        return list;
    }
}
