package com.example.clinicpatientregister;

import android.view.LayoutInflater;
import android.view.View;
import android.view.ViewGroup;
import android.widget.TextView;

import androidx.annotation.NonNull;
import androidx.recyclerview.widget.RecyclerView;

import java.util.List;

public class PatientAdapter extends RecyclerView.Adapter<PatientAdapter.PatientViewHolder> {

    private List<Patient> patientList;

    public PatientAdapter(List<Patient> patientList) {
        this.patientList = patientList;
    }

    @NonNull
    @Override
    public PatientViewHolder onCreateViewHolder(@NonNull ViewGroup parent, int viewType) {

        View view = LayoutInflater.from(parent.getContext())
                .inflate(R.layout.item_patient, parent, false);

        return new PatientViewHolder(view);
    }

    @Override
    public void onBindViewHolder(@NonNull PatientViewHolder holder, int position) {

        Patient patient = patientList.get(position);

        holder.tvPatientName.setText(patient.getFullName());
        holder.tvPatientId.setText("Patient ID: " + patient.getPatientId());

        holder.tvPatientDetails.setText(
                patient.getGender() + " | Age: " + patient.getAge()
                        + " | Phone: " + patient.getPhone()
        );

        holder.tvPatientWard.setText("Ward: " + patient.getWard());

        holder.tvPatientAdmission.setText(
                patient.isAdmitted() ? "Admitted: Yes" : "Admitted: No"
        );
    }

    @Override
    public int getItemCount() {
        return patientList.size();
    }

    public static class PatientViewHolder extends RecyclerView.ViewHolder {

        TextView tvPatientName, tvPatientId, tvPatientDetails;
        TextView tvPatientWard, tvPatientAdmission;

        public PatientViewHolder(@NonNull View itemView) {
            super(itemView);

            tvPatientName = itemView.findViewById(R.id.tvPatientName);
            tvPatientId = itemView.findViewById(R.id.tvPatientId);
            tvPatientDetails = itemView.findViewById(R.id.tvPatientDetails);
            tvPatientWard = itemView.findViewById(R.id.tvPatientWard);
            tvPatientAdmission = itemView.findViewById(R.id.tvPatientAdmission);
        }
    }
}
