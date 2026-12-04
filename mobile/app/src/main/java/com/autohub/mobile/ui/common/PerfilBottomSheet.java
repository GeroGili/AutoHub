package com.autohub.mobile.ui.common;

import android.app.Dialog;
import android.os.Bundle;
import android.view.LayoutInflater;
import android.view.View;
import android.view.ViewGroup;
import android.widget.Button;
import android.widget.FrameLayout;
import android.widget.ImageButton;
import android.widget.LinearLayout;
import android.widget.TextView;

import androidx.annotation.NonNull;
import androidx.annotation.Nullable;
import androidx.core.content.ContextCompat;

import com.autohub.mobile.R;
import com.autohub.mobile.data.ApiClient;
import com.autohub.mobile.data.SessionManager;
import com.autohub.mobile.data.UiFormatters;
import com.autohub.mobile.model.User;
import com.google.android.material.bottomsheet.BottomSheetBehavior;
import com.google.android.material.bottomsheet.BottomSheetDialog;
import com.google.android.material.bottomsheet.BottomSheetDialogFragment;
import com.google.android.material.textfield.TextInputEditText;

import org.json.JSONObject;

public class PerfilBottomSheet extends BottomSheetDialogFragment {
    public interface Listener {
        void onUserUpdated(User user);
        void onLogoutRequested();
    }

    private Listener listener;
    private User user;
    private ApiClient api;
    private SessionManager session;

    public void setListener(Listener listener) {
        this.listener = listener;
    }

    @Override
    public void onStart() {
        super.onStart();
        setCancelable(true);
        Dialog d = getDialog();
        if (d instanceof BottomSheetDialog) {
            d.setCanceledOnTouchOutside(true);
            FrameLayout bs = d.findViewById(com.google.android.material.R.id.design_bottom_sheet);
            if (bs != null) {
                BottomSheetBehavior<FrameLayout> behavior = BottomSheetBehavior.from(bs);
                behavior.setSkipCollapsed(true);
                behavior.setState(BottomSheetBehavior.STATE_EXPANDED);
            }
        }
    }

    @Nullable
    @Override
    public View onCreateView(@NonNull LayoutInflater inflater, @Nullable ViewGroup container, @Nullable Bundle savedInstanceState) {
        return inflater.inflate(R.layout.sheet_perfil, container, false);
    }

    @Override
    public void onViewCreated(@NonNull View view, @Nullable Bundle savedInstanceState) {
        super.onViewCreated(view, savedInstanceState);
        api = new ApiClient(requireContext());
        session = api.getSession();
        user = session.getUser();
        if (user == null) {
            dismiss();
            return;
        }

        TextView tvTitle = view.findViewById(R.id.tvPerfilTitle);
        ImageButton btnClose = view.findViewById(R.id.btnPerfilClose);
        TextView tvInitials = view.findViewById(R.id.tvPerfilInitials);
        TextView tvNombreHeader = view.findViewById(R.id.tvPerfilNombreHeader);
        TextView tvRolBadge = view.findViewById(R.id.tvPerfilRolBadge);
        TextView tvStatus = view.findViewById(R.id.tvPerfilStatus);
        LinearLayout layoutRead = view.findViewById(R.id.layoutPerfilRead);
        LinearLayout layoutEdit = view.findViewById(R.id.layoutPerfilEdit);
        TextView tvDatos = view.findViewById(R.id.tvPerfilDatos);

        TextInputEditText etNombre = view.findViewById(R.id.etPerfilNombre);
        TextInputEditText etUsername = view.findViewById(R.id.etPerfilUsername);
        TextInputEditText etEmail = view.findViewById(R.id.etPerfilEmail);
        TextInputEditText etTelefono = view.findViewById(R.id.etPerfilTelefono);

        Button btnCambiarPwd = view.findViewById(R.id.btnPerfilCambiarPwd);
        Button btnEditar = view.findViewById(R.id.btnPerfilEditar);
        Button btnServer = view.findViewById(R.id.btnPerfilServer);
        Button btnLogout = view.findViewById(R.id.btnPerfilLogout);
        Button btnCancelEdit = view.findViewById(R.id.btnPerfilCancelEdit);
        Button btnGuardar = view.findViewById(R.id.btnPerfilGuardar);

        Runnable bindUser = () -> {
            tvInitials.setText(UiFormatters.initials(user.nombreCompleto));
            tvNombreHeader.setText(user.nombreCompleto);
            tvRolBadge.setText(UiFormatters.roleLabel(user.rol));
            String fecha = (user.fechaCreacion != null && user.fechaCreacion.length() >= 10)
                    ? user.fechaCreacion.substring(0, 10) : "-";
            String tel = (user.telefono != null && !user.telefono.isEmpty()) ? user.telefono : "Sin teléfono cargado";
            tvDatos.setText("Nombre: " + user.nombreCompleto
                    + "\nUsuario: @" + user.username
                    + "\nEmail: " + user.email
                    + "\nTeléfono: " + tel
                    + "\nAlta: " + fecha);
            etNombre.setText(user.nombreCompleto);
            etUsername.setText(user.username);
            etEmail.setText(user.email);
            etTelefono.setText(user.telefono);
        };

        bindUser.run();

        api.getUser(user.id, new ApiClient.Callback<JSONObject>() {
            @Override
            public void onSuccess(JSONObject data) {
                User fresh = User.fromJson(data);
                if (fresh != null && fresh.id > 0 && isAdded()) {
                    user = fresh;
                    session.updateUser(user);
                    bindUser.run();
                }
            }

            @Override
            public void onError(String message) {}
        });

        btnClose.setOnClickListener(v -> dismiss());
        btnEditar.setOnClickListener(v -> {
            tvStatus.setVisibility(View.GONE);
            tvTitle.setText("Modificar mi información");
            layoutRead.setVisibility(View.GONE);
            layoutEdit.setVisibility(View.VISIBLE);
        });
        btnCancelEdit.setOnClickListener(v -> {
            tvStatus.setVisibility(View.GONE);
            tvTitle.setText("Mi perfil");
            layoutEdit.setVisibility(View.GONE);
            layoutRead.setVisibility(View.VISIBLE);
        });

        btnCambiarPwd.setOnClickListener(v -> CambioPasswordDialog.show(requireContext(), user.email, () -> {
            tvStatus.setVisibility(View.VISIBLE);
            tvStatus.setBackgroundResource(R.drawable.bg_pill_emerald);
            tvStatus.setTextColor(ContextCompat.getColor(requireContext(), R.color.success_emerald));
            tvStatus.setText("Contraseña actualizada con éxito.");
        }));

        btnServer.setOnClickListener(v -> ServerConfigDialog.show(requireContext(), null));
        btnLogout.setOnClickListener(v -> {
            dismiss();
            if (listener != null) listener.onLogoutRequested();
        });

        btnGuardar.setOnClickListener(v -> {
            String nombre = etNombre.getText() != null ? etNombre.getText().toString().trim() : "";
            String username = etUsername.getText() != null ? etUsername.getText().toString().trim() : "";
            String email = etEmail.getText() != null ? etEmail.getText().toString().trim() : "";
            String tel = etTelefono.getText() != null ? etTelefono.getText().toString().trim() : "";

            if (nombre.isEmpty() || username.isEmpty() || email.isEmpty()) {
                tvStatus.setVisibility(View.VISIBLE);
                tvStatus.setBackgroundResource(R.drawable.bg_pill_red);
                tvStatus.setTextColor(ContextCompat.getColor(requireContext(), R.color.sos_red_dark));
                tvStatus.setText("Nombre completo, usuario y email son obligatorios.");
                return;
            }

            JSONObject body = new JSONObject();
            try {
                body.put("nombre_completo", nombre);
                body.put("username", username);
                body.put("email", email);
                body.put("telefono", tel);
            } catch (Exception ignored) {}

            btnGuardar.setEnabled(false);
            api.updateUser(user.id, body, new ApiClient.Callback<JSONObject>() {
                @Override
                public void onSuccess(JSONObject data) {
                    if (!isAdded()) return;
                    btnGuardar.setEnabled(true);
                    User updated = User.fromJson(data.optJSONObject("user"));
                    if (updated != null) {
                        user = updated;
                        session.updateUser(user);
                        bindUser.run();
                        if (listener != null) listener.onUserUpdated(user);
                    }
                    tvTitle.setText("Mi perfil");
                    layoutEdit.setVisibility(View.GONE);
                    layoutRead.setVisibility(View.VISIBLE);
                    tvStatus.setVisibility(View.VISIBLE);
                    tvStatus.setBackgroundResource(R.drawable.bg_pill_emerald);
                    tvStatus.setTextColor(ContextCompat.getColor(requireContext(), R.color.success_emerald));
                    tvStatus.setText("Tus datos se actualizaron correctamente.");
                }

                @Override
                public void onError(String message) {
                    if (!isAdded()) return;
                    btnGuardar.setEnabled(true);
                    tvStatus.setVisibility(View.VISIBLE);
                    tvStatus.setBackgroundResource(R.drawable.bg_pill_red);
                    tvStatus.setTextColor(ContextCompat.getColor(requireContext(), R.color.sos_red_dark));
                    tvStatus.setText(message);
                }
            });
        });
    }
}
