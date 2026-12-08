
package com.example.clinicpatientregister;

import android.os.Bundle;
import android.view.View;
import android.widget.AdapterView;
import android.widget.ArrayAdapter;
import android.widget.Button;
import android.widget.EditText;
import android.widget.RadioGroup;
import android.widget.Spinner;
import android.widget.Switch;
import android.widget.Toast;

import androidx.appcompat.app.AlertDialog;
import androidx.appcompat.app.AppCompatActivity;
import androidx.recyclerview.widget.LinearLayoutManager;
import androidx.recyclerview.widget.RecyclerView;

import com.google.firebase.firestore.FirebaseFirestore;
import com.google.firebase.firestore.Query;
import com.google.firebase.firestore.ListenerRegistration;

import java.util.ArrayList;
import java.util.HashMap;
import java.util.Map;

public class MainActivity extends AppCompatActivity {

    // Form fields
    EditText etPatientId, etFullName, etAge, etPhone;
    RadioGroup rgGender;
    Spinner spWard, spFilterWard;
    Switch swAdmitted, swAdmittedOnly;

    // CRUD buttons
    Button btnRegister, btnSearch, btnUpdate, btnDelete;

    // Patient list
    RecyclerView rvPatients;

    // Firebase connection
    FirebaseFirestore db;

    ArrayList<Patient> patientList = new ArrayList<>();
    PatientAdapter patientAdapter;

    // Firestore listener
    ListenerRegistration patientsListener;

    @Override
    protected void onCreate(Bundle savedInstanceState) {
        super.onCreate(savedInstanceState);
        setContentView(R.layout.activity_main);

        // Connect Java variables to XML views
        etPatientId = findViewById(R.id.etPatientId);
        etFullName = findViewById(R.id.etFullName);
        etAge = findViewById(R.id.etAge);
        etPhone = findViewById(R.id.etPhone);

        rgGender = findViewById(R.id.rgGender);
        spWard = findViewById(R.id.spWard);
        spFilterWard = findViewById(R.id.spFilterWard);

        swAdmitted = findViewById(R.id.swAdmitted);
        swAdmittedOnly = findViewById(R.id.swAdmittedOnly);

        btnRegister = findViewById(R.id.btnRegister);
        btnSearch = findViewById(R.id.btnSearch);
        btnUpdate = findViewById(R.id.btnUpdate);
        btnDelete = findViewById(R.id.btnDelete);

        rvPatients = findViewById(R.id.rvPatients);

        // Initialize Firebase
        db = FirebaseFirestore.getInstance();

        // Set upward Spinner
        ArrayAdapter<CharSequence> adapter =
                ArrayAdapter.createFromResource(
                        this,
                        R.array.ward_options,
                        android.R.layout.simple_spinner_item
                );

        adapter.setDropDownViewResource(
                android.R.layout.simple_spinner_dropdown_item
        );

        spWard.setAdapter(adapter);

        // Set up RecyclerView
        rvPatients.setLayoutManager(
                new LinearLayoutManager(this)
        );

        patientAdapter = new PatientAdapter(patientList);
        rvPatients.setAdapter(patientAdapter);

        // Listen for ward filter changes
        spFilterWard.setOnItemSelectedListener(
                new AdapterView.OnItemSelectedListener() {

                    @Override
                    public void onItemSelected(
                            AdapterView<?> parent,
                            View view,
                            int position,
                            long id) {

                        loadPatients();
                    }

                    @Override
                    public void onNothingSelected(AdapterView<?> parent) {
                    }
                }
        );

        // Listen for admitted-only switch changes
        swAdmittedOnly.setOnCheckedChangeListener(
                (buttonView, isChecked) -> loadPatients()
        );

        // Load patients initially
        loadPatients();

        // Connect all four buttons
        btnRegister.setOnClickListener(v -> registerPatient());
        btnSearch.setOnClickListener(v -> searchPatient());
        btnUpdate.setOnClickListener(v -> updatePatient());
        btnDelete.setOnClickListener(v -> deletePatient());
    }

    // CREATE: Register a new patient
    private void registerPatient() {

        String patientId = etPatientId.getText().toString().trim();
        String fullName = etFullName.getText().toString().trim();
        String ageText = etAge.getText().toString().trim();
        String phone = etPhone.getText().toString().trim();

        if (!patientId.matches("P\\d{4}")) {
            etPatientId.setError("Enter ID in format P0001");
            etPatientId.requestFocus();
            return;
        }

        if (fullName.length() < 3) {
            etFullName.setError("Name must have at least 3 characters");
            etFullName.requestFocus();
            return;
        }

        int selectedGenderId = rgGender.getCheckedRadioButtonId();

        if (selectedGenderId == -1) {
            Toast.makeText(this, "Please select gender",
                    Toast.LENGTH_SHORT).show();
            return;
        }

        String gender = selectedGenderId == R.id.rbFemale
                ? "Female" : "Male";

        int age;

        try {
            age = Integer.parseInt(ageText);

            if (age < 0 || age > 120) {
                etAge.setError("Age must be between 0 and 120");
                etAge.requestFocus();
                return;
            }

        } catch (NumberFormatException e) {
            etAge.setError("Enter a valid age");
            etAge.requestFocus();
            return;
        }

        if (!phone.matches("(07|01)\\d{8}")) {
            etPhone.setError("Enter a valid 10-digit phone number");
            etPhone.requestFocus();
            return;
        }

        String ward = spWard.getSelectedItem().toString();
        boolean admitted = swAdmitted.isChecked();

        Patient patient = new Patient(
                patientId, fullName, gender, age,
                phone, ward, admitted
        );

        db.collection("patients")
                .document(patientId)
                .get()
                .addOnSuccessListener(documentSnapshot -> {

                    if (documentSnapshot.exists()) {
                        etPatientId.setError("Patient ID already exists");
                        Toast.makeText(this,
                                "Patient already registered!",
                                Toast.LENGTH_SHORT).show();

                    } else {
                        db.collection("patients")
                                .document(patientId)
                                .set(patient)
                                .addOnSuccessListener(unused ->
                                        Toast.makeText(this,
                                                "Patient registered successfully!",
                                                Toast.LENGTH_SHORT).show()
                                )
                                .addOnFailureListener(e ->
                                        Toast.makeText(this,
                                                "Registration failed: " + e.getMessage(),
                                                Toast.LENGTH_LONG).show()
                                );
                    }
                })
                .addOnFailureListener(e ->
                        Toast.makeText(this,
                                "Error checking patient ID: " + e.getMessage(),
                                Toast.LENGTH_LONG).show()
                );
    }

    // READ: Search for a patient using patient ID
    private void searchPatient() {

        String patientId = etPatientId.getText().toString().trim();

        if (!patientId.matches("P\\d{4}")) {
            etPatientId.setError("Enter a valid patient ID");
            etPatientId.requestFocus();
            return;
        }

        db.collection("patients")
                .document(patientId)
                .get()
                .addOnSuccessListener(documentSnapshot -> {

                    if (documentSnapshot.exists()) {

                        Patient patient = documentSnapshot.toObject(Patient.class);

                        if (patient != null) {

                            etFullName.setText(patient.getFullName());
                            etAge.setText(String.valueOf(patient.getAge()));
                            etPhone.setText(patient.getPhone());

                            if ("Female".equals(patient.getGender())) {
                                rgGender.check(R.id.rbFemale);
                            } else {
                                rgGender.check(R.id.rbMale);
                            }

                            String ward = patient.getWard();

                            if (ward != null) {
                                int position = ((ArrayAdapter) spWard.getAdapter())
                                        .getPosition(ward);
                                spWard.setSelection(position);
                            }

                            swAdmitted.setChecked(patient.isAdmitted());

                            Toast.makeText(this,
                                    "Patient found!",
                                    Toast.LENGTH_SHORT).show();
                        }

                    } else {
                        Toast.makeText(this,
                                "Patient not found",
                                Toast.LENGTH_SHORT).show();
                    }
                })
                .addOnFailureListener(e ->
                        Toast.makeText(this,
                                "Search failed: " + e.getMessage(),
                                Toast.LENGTH_LONG).show()
                );
    }

    // UPDATE: Update phone, ward and admission status
    private void updatePatient() {

        String patientId = etPatientId.getText().toString().trim();
        String phone = etPhone.getText().toString().trim();
        String ward = spWard.getSelectedItem().toString();
        boolean admitted = swAdmitted.isChecked();

        if (!patientId.matches("P\\d{4}")) {
            etPatientId.setError("Enter a valid patient ID");
            etPatientId.requestFocus();
            return;
        }

        if (!phone.matches("(07|01)\\d{8}")) {
            etPhone.setError("Enter a valid 10-digit phone number");
            etPhone.requestFocus();
            return;
        }

        Map<String, Object> updates = new HashMap<>();
        updates.put("phone", phone);
        updates.put("ward", ward);
        updates.put("admitted", admitted);

        db.collection("patients")
                .document(patientId)
                .get()
                .addOnSuccessListener(documentSnapshot -> {

                    if (documentSnapshot.exists()) {

                        db.collection("patients")
                                .document(patientId)
                                .update(updates)
                                .addOnSuccessListener(unused ->
                                        Toast.makeText(this,
                                                "Patient updated successfully!",
                                                Toast.LENGTH_SHORT).show()
                                )
                                .addOnFailureListener(e ->
                                        Toast.makeText(this,
                                                "Update failed: " + e.getMessage(),
                                                Toast.LENGTH_LONG).show()
                                );

                    } else {
                        Toast.makeText(this,
                                "Patient not found",
                                Toast.LENGTH_SHORT).show();
                    }
                })
                .addOnFailureListener(e ->
                        Toast.makeText(this,
                                "Error: " + e.getMessage(),
                                Toast.LENGTH_LONG).show()
                );
    }

    // DELETE: Delete a patient after confirmation
    private void deletePatient() {

        String patientId = etPatientId.getText().toString().trim();

        if (!patientId.matches("P\\d{4}")) {
            etPatientId.setError("Enter a valid patient ID");
            etPatientId.requestFocus();
            return;
        }

        new AlertDialog.Builder(this)
                .setTitle("Delete Patient")
                .setMessage("Are you sure you want to delete patient "
                        + patientId + "?")
                .setPositiveButton("Yes", (dialog, which) -> {

                    db.collection("patients")
                            .document(patientId)
                            .get()
                            .addOnSuccessListener(documentSnapshot -> {

                                if (documentSnapshot.exists()) {

                                    db.collection("patients")
                                            .document(patientId)
                                            .delete()
                                            .addOnSuccessListener(unused ->
                                                    Toast.makeText(this,
                                                            "Patient deleted successfully!",
                                                            Toast.LENGTH_SHORT).show()
                                            )
                                            .addOnFailureListener(e ->
                                                    Toast.makeText(this,
                                                            "Delete failed: " + e.getMessage(),
                                                            Toast.LENGTH_LONG).show()
                                            );

                                } else {
                                    Toast.makeText(this,
                                            "Patient not found",
                                            Toast.LENGTH_SHORT).show();
                                }
                            })
                            .addOnFailureListener(e ->
                                    Toast.makeText(this,
                                            "Error: " + e.getMessage(),
                                            Toast.LENGTH_LONG).show()
                            );
                })
                .setNegativeButton("No", (dialog, which) -> dialog.dismiss())
                .show();
    }

    // READ ALL: Display patients with both filters in real time
    private void loadPatients() {

        // Remove previous listener
        if (patientsListener != null) {
            patientsListener.remove();
        }

        // Start with all patients
        Query query = db.collection("patients");

        // Apply ward filter
        String selectedWard = spFilterWard.getSelectedItem().toString();

        if (!selectedWard.equals("All Wards")) {
            query = query.whereEqualTo("ward", selectedWard);
        }

        // Apply admitted-only filter
        if (swAdmittedOnly.isChecked()) {
            query = query.whereEqualTo("admitted", true);
        }

        // Listen for Firestore changes
        patientsListener = query.addSnapshotListener((value, error) -> {

            if (error != null) {
                Toast.makeText(this,
                        "Error loading patients: " + error.getMessage(),
                        Toast.LENGTH_LONG).show();
                return;
            }

            if (value != null) {

                patientList.clear();

                for (com.google.firebase.firestore.DocumentSnapshot document
                        : value.getDocuments()) {

                    Patient patient = document.toObject(Patient.class);

                    if (patient != null) {
                        patientList.add(patient);
                    }
                }

                patientAdapter.notifyDataSetChanged();
            }
        });
    }

    @Override
    protected void onDestroy() {
        super.onDestroy();

        if (patientsListener != null) {
            patientsListener.remove();
        }
    }
}
