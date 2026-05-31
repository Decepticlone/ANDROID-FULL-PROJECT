package com.example.warehousemanager;

import android.content.Intent;
import android.os.Bundle;
import android.text.TextUtils;
import android.util.Patterns;
import android.view.View;
import android.widget.Button;
import android.widget.ProgressBar;

import androidx.annotation.NonNull;
import androidx.appcompat.app.AppCompatActivity;

import com.example.warehousemanager.utils.FirebaseManager;
import com.google.android.material.snackbar.Snackbar;
import com.google.android.material.textfield.TextInputEditText;
import com.google.android.material.textfield.TextInputLayout;

import java.util.HashMap;
import java.util.Map;

/**
 * Registration screen. Creates a new Firebase Auth account, writes a basic
 * user profile document to users/{uid}, then forwards to {@link HomeActivity}.
 */
public class RegisterActivity extends AppCompatActivity {

    private TextInputLayout emailLayout, passwordLayout, confirmLayout;
    private TextInputEditText emailInput, passwordInput, confirmInput;
    private Button registerButton;
    private ProgressBar progressBar;

    @Override
    protected void onCreate(Bundle savedInstanceState) {
        super.onCreate(savedInstanceState);
        setContentView(R.layout.activity_register);

        if (getSupportActionBar() != null) {
            getSupportActionBar().setDisplayHomeAsUpEnabled(true);
            getSupportActionBar().setTitle(R.string.title_register);
        }

        emailLayout = findViewById(R.id.emailLayout);
        passwordLayout = findViewById(R.id.passwordLayout);
        confirmLayout = findViewById(R.id.confirmLayout);
        emailInput = findViewById(R.id.emailInput);
        passwordInput = findViewById(R.id.passwordInput);
        confirmInput = findViewById(R.id.confirmInput);
        registerButton = findViewById(R.id.registerButton);
        progressBar = findViewById(R.id.progressBar);

        registerButton.setOnClickListener(v -> attemptRegister());
    }

    private void attemptRegister() {
        emailLayout.setError(null);
        passwordLayout.setError(null);
        confirmLayout.setError(null);

        String email = emailInput.getText() != null ? emailInput.getText().toString().trim() : "";
        String password = passwordInput.getText() != null ? passwordInput.getText().toString() : "";
        String confirm = confirmInput.getText() != null ? confirmInput.getText().toString() : "";

        boolean valid = true;
        if (TextUtils.isEmpty(email) || !Patterns.EMAIL_ADDRESS.matcher(email).matches()) {
            emailLayout.setError(getString(R.string.error_invalid_email));
            valid = false;
        }
        if (TextUtils.isEmpty(password) || password.length() < 6) {
            passwordLayout.setError(getString(R.string.error_weak_password));
            valid = false;
        }
        if (!password.equals(confirm)) {
            confirmLayout.setError(getString(R.string.error_password_mismatch));
            valid = false;
        }
        if (!valid) return;

        setLoading(true);
        FirebaseManager.auth()
                .createUserWithEmailAndPassword(email, password)
                .addOnCompleteListener(this, task -> {
                    if (task.isSuccessful()) {
                        writeUserProfile(email);
                    } else {
                        setLoading(false);
                        String msg = task.getException() != null
                                ? task.getException().getLocalizedMessage()
                                : getString(R.string.error_register_failed);
                        showError(msg);
                    }
                });
    }

    private void writeUserProfile(String email) {
        String uid = FirebaseManager.uid();
        if (uid == null) {
            setLoading(false);
            goHome();
            return;
        }
        Map<String, Object> profile = new HashMap<>();
        profile.put("email", email);
        profile.put("createdAt", com.google.firebase.firestore.FieldValue.serverTimestamp());

        FirebaseManager.db()
                .collection("users")
                .document(uid)
                .set(profile)
                .addOnCompleteListener(t -> {
                    setLoading(false);
                    // Even if profile write fails, the account exists; proceed to home.
                    goHome();
                });
    }

    private void goHome() {
        Intent intent = new Intent(this, HomeActivity.class);
        intent.setFlags(Intent.FLAG_ACTIVITY_NEW_TASK | Intent.FLAG_ACTIVITY_CLEAR_TASK);
        startActivity(intent);
        finish();
    }

    private void setLoading(boolean loading) {
        progressBar.setVisibility(loading ? View.VISIBLE : View.GONE);
        registerButton.setEnabled(!loading);
    }

    private void showError(@NonNull String message) {
        Snackbar.make(registerButton, message, Snackbar.LENGTH_LONG).show();
    }

    @Override
    public boolean onSupportNavigateUp() {
        finish();
        return true;
    }
}
