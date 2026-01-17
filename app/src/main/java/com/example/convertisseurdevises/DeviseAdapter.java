package com.example.convertisseurdevises;

import android.content.Context;
import android.view.LayoutInflater;
import android.view.View;
import android.view.ViewGroup;
import android.widget.ArrayAdapter;
import android.widget.ImageView;
import android.widget.TextView;
import androidx.annotation.NonNull;
import androidx.annotation.Nullable;

public class DeviseAdapter extends ArrayAdapter<String> {

    private Context context;
    private String[] devises;
    private int[] drapeaux;

    public DeviseAdapter(Context context, String[] devises, int[] drapeaux) {
        super(context, R.layout.spinner_item, devises);
        this.context = context;
        this.devises = devises;
        this.drapeaux = drapeaux;
    }

    @NonNull
    @Override
    public View getView(int position, @Nullable View convertView, @NonNull ViewGroup parent) {
        return createView(position, convertView, parent);
    }

    @Override
    public View getDropDownView(int position, @Nullable View convertView, @NonNull ViewGroup parent) {
        return createView(position, convertView, parent);
    }

    private View createView(int position, View convertView, ViewGroup parent) {
        if (convertView == null) {
            LayoutInflater inflater = LayoutInflater.from(context);
            convertView = inflater.inflate(R.layout.spinner_item, parent, false);
        }

        ImageView imageViewDrapeau = convertView.findViewById(R.id.imageViewDrapeau);
        TextView textViewDevise = convertView.findViewById(R.id.textViewDevise);

        imageViewDrapeau.setImageResource(drapeaux[position]);
        textViewDevise.setText(devises[position]);

        return convertView;
    }
}