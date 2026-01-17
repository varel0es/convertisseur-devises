package com.example.convertisseurdevises;

import android.content.SharedPreferences;
import android.os.Bundle;
import android.os.Handler;
import android.os.Looper;
import android.view.View;
import android.widget.ArrayAdapter;
import android.widget.Button;
import android.widget.EditText;
import android.widget.ProgressBar;
import android.widget.Spinner;
import android.widget.TextView;
import android.widget.Toast;
import androidx.appcompat.app.AppCompatActivity;
import androidx.appcompat.app.AppCompatDelegate;
import com.google.gson.Gson;
import com.google.gson.JsonObject;
import okhttp3.OkHttpClient;
import okhttp3.Request;
import okhttp3.Response;
import java.io.IOException;
import java.util.HashMap;
import java.util.concurrent.ExecutorService;
import java.util.concurrent.Executors;

public class MainActivity extends AppCompatActivity {

    // Déclaration des éléments de l'interface
    private EditText editTextMontant;
    private Spinner spinnerDeviseSource;
    private Spinner spinnerDeviseCible;
    private Button buttonConvertir;
    private TextView textViewResultat;
    private ProgressBar progressBar;
    private TextView textViewStatut;
    private Button buttonToggleTheme;

    private SharedPreferences sharedPreferences;
    private boolean isDarkMode;

    // HashMap pour stocker les taux de change en temps réel
    private HashMap<String, Double> tauxDeChange;

    // Client HTTP pour les requêtes réseau
    private OkHttpClient client;
    private ExecutorService executorService;
    private Handler mainHandler;

    // Clé API (Gratuite - 1500 requêtes/mois)
    private static final String API_KEY = "90527c48a42d66309688087b";
    private static final String API_URL = "https://v6.exchangerate-api.com/v6/" + API_KEY + "/latest/USD";

    // Liste des devises avec leur nom complet
    private String[] devisesAffichage = {
            "USD - Dollar Américain",
            "EUR - Euro",
            "GBP - Livre Sterling",
            "JPY - Yen Japonais",
            "CHF - Franc Suisse",
            "CAD - Dollar Canadien",
            "AUD - Dollar Australien",
            "CNY - Yuan Chinois",
            "INR - Roupie Indienne",
            "BRL - Real Brésilien",
            "ZAR - Rand Sud-Africain",
            "XAF - Franc CFA (CEMAC)",
            "XOF - Franc CFA (UEMOA)",
            "NGN - Naira Nigérian",
            "KES - Shilling Kenyan",
            "MAD - Dirham Marocain",
            "EGP - Livre Égyptienne",
            "AED - Dirham Émirati",
            "SAR - Riyal Saoudien",
            "TRY - Livre Turque"
    };

    // Liste des codes de devises (pour l'API)
    private String[] codesDevises = {
            "USD", "EUR", "GBP", "JPY", "CHF", "CAD", "AUD", "CNY",
            "INR", "BRL", "ZAR", "XAF", "XOF", "NGN", "KES", "MAD",
            "EGP", "AED", "SAR", "TRY"
    };

    // Tableau des drapeaux (correspondant aux devises)
    private int[] drapeaux = {
            R.drawable.flag_usd, R.drawable.flag_eur, R.drawable.flag_gbp, R.drawable.flag_jpy,
            R.drawable.flag_chf, R.drawable.flag_cad, R.drawable.flag_aud, R.drawable.flag_cny,
            R.drawable.flag_inr, R.drawable.flag_brl, R.drawable.flag_zar, R.drawable.flag_xaf,
            R.drawable.flag_xof, R.drawable.flag_ngn, R.drawable.flag_kes, R.drawable.flag_mad,
            R.drawable.flag_egp, R.drawable.flag_aed, R.drawable.flag_sar, R.drawable.flag_try
    };

    @Override
    protected void onCreate(Bundle savedInstanceState) {
        // Charger le thème avant setContentView
        sharedPreferences = getSharedPreferences("AppSettings", MODE_PRIVATE);
        isDarkMode = sharedPreferences.getBoolean("isDarkMode", false);

        if (isDarkMode) {
            AppCompatDelegate.setDefaultNightMode(AppCompatDelegate.MODE_NIGHT_YES);
        } else {
            AppCompatDelegate.setDefaultNightMode(AppCompatDelegate.MODE_NIGHT_NO);
        }

        super.onCreate(savedInstanceState);
        setContentView(R.layout.activity_main);

        // Initialisation des éléments de l'interface
        editTextMontant = findViewById(R.id.editTextMontant);
        spinnerDeviseSource = findViewById(R.id.spinnerDeviseSource);
        spinnerDeviseCible = findViewById(R.id.spinnerDeviseCible);
        buttonConvertir = findViewById(R.id.buttonConvertir);
        textViewResultat = findViewById(R.id.textViewResultat);
        progressBar = findViewById(R.id.progressBar);
        textViewStatut = findViewById(R.id.textViewStatut);
        buttonToggleTheme = findViewById(R.id.buttonToggleTheme);

        // Initialiser le client HTTP et les gestionnaires de threads
        client = new OkHttpClient();
        executorService = Executors.newSingleThreadExecutor();
        mainHandler = new Handler(Looper.getMainLooper());

        // Initialiser la HashMap
        tauxDeChange = new HashMap<>();

        // Initialiser les Spinners avec les devises
        initialiserSpinners();

        // Charger les taux de change depuis l'API
        chargerTauxDeChangeAPI();

        // Mettre à jour l'icône du bouton thème
        updateThemeButton();

        // Action quand on clique sur le bouton Convertir
        buttonConvertir.setOnClickListener(new View.OnClickListener() {
            @Override
            public void onClick(View v) {
                convertirDevise();
            }
        });

        // Action quand on clique sur le bouton de changement de thème
        buttonToggleTheme.setOnClickListener(new View.OnClickListener() {
            @Override
            public void onClick(View v) {
                toggleTheme();
            }
        });
    }

    /**
     * Méthode pour basculer entre mode clair et sombre
     */
    private void toggleTheme() {
        isDarkMode = !isDarkMode;

        // Sauvegarder le choix
        SharedPreferences.Editor editor = sharedPreferences.edit();
        editor.putBoolean("isDarkMode", isDarkMode);
        editor.apply();

        // Appliquer le nouveau thème
        if (isDarkMode) {
            AppCompatDelegate.setDefaultNightMode(AppCompatDelegate.MODE_NIGHT_YES);
        } else {
            AppCompatDelegate.setDefaultNightMode(AppCompatDelegate.MODE_NIGHT_NO);
        }

        // Recréer l'activité pour appliquer le thème
        recreate();
    }

    /**
     * Mettre à jour l'icône du bouton thème
     */
    private void updateThemeButton() {
        if (isDarkMode) {
            buttonToggleTheme.setText("☀️");
        } else {
            buttonToggleTheme.setText("🌙");
        }
    }

    /**
     * Méthode pour initialiser les menus déroulants avec les devises
     */
    private void initialiserSpinners() {
        // Créer un adaptateur personnalisé avec drapeaux
        DeviseAdapter adapter = new DeviseAdapter(this, devisesAffichage, drapeaux);

        // Appliquer l'adaptateur aux deux Spinners
        spinnerDeviseSource.setAdapter(adapter);
        spinnerDeviseCible.setAdapter(adapter);

        // Sélectionner USD par défaut pour la source et EUR pour la cible
        spinnerDeviseSource.setSelection(0); // USD
        spinnerDeviseCible.setSelection(1);  // EUR
    }

    /**
     * Méthode pour charger les taux de change depuis l'API
     */
    private void chargerTauxDeChangeAPI() {
        // Afficher l'indicateur de chargement
        progressBar.setVisibility(View.VISIBLE);
        textViewStatut.setVisibility(View.VISIBLE);
        textViewStatut.setText("Chargement des taux de change...");
        buttonConvertir.setEnabled(false);

        // Exécuter la requête dans un thread séparé (obligatoire pour le réseau)
        executorService.execute(new Runnable() {
            @Override
            public void run() {
                try {
                    // Créer la requête HTTP
                    Request request = new Request.Builder()
                            .url(API_URL)
                            .build();

                    // Exécuter la requête et obtenir la réponse
                    Response response = client.newCall(request).execute();

                    if (response.isSuccessful() && response.body() != null) {
                        // Lire le JSON de la réponse
                        String jsonData = response.body().string();

                        // Parser le JSON avec Gson
                        Gson gson = new Gson();
                        JsonObject jsonObject = gson.fromJson(jsonData, JsonObject.class);

                        // Vérifier si la requête a réussi
                        String result = jsonObject.get("result").getAsString();

                        if (result.equals("success")) {
                            // Récupérer les taux de change
                            JsonObject rates = jsonObject.getAsJsonObject("conversion_rates");

                            // Remplir notre HashMap avec les taux
                            tauxDeChange.clear();
                            for (String code : codesDevises) {
                                if (rates.has(code)) {
                                    double taux = rates.get(code).getAsDouble();
                                    tauxDeChange.put(code, taux);
                                }
                            }

                            // Mettre à jour l'interface sur le thread principal
                            mainHandler.post(new Runnable() {
                                @Override
                                public void run() {
                                    progressBar.setVisibility(View.GONE);
                                    textViewStatut.setText("Taux mis à jour ✓");
                                    buttonConvertir.setEnabled(true);
                                    Toast.makeText(MainActivity.this,
                                            "Taux de change chargés avec succès !",
                                            Toast.LENGTH_SHORT).show();
                                }
                            });
                        } else {
                            afficherErreur("Erreur de l'API");
                        }
                    } else {
                        afficherErreur("Échec de la connexion");
                    }

                } catch (IOException e) {
                    afficherErreur("Erreur réseau : " + e.getMessage());
                } catch (Exception e) {
                    afficherErreur("Erreur : " + e.getMessage());
                }
            }
        });
    }

    /**
     * Méthode pour afficher une erreur et utiliser les taux hors ligne
     */
    private void afficherErreur(final String message) {
        mainHandler.post(new Runnable() {
            @Override
            public void run() {
                progressBar.setVisibility(View.GONE);
                textViewStatut.setText("Mode hors ligne");
                buttonConvertir.setEnabled(true);
                Toast.makeText(MainActivity.this,
                        message + " - Mode hors ligne activé",
                        Toast.LENGTH_LONG).show();

                // Charger les taux hors ligne
                chargerTauxHorsLigne();
            }
        });
    }

    /**
     * Méthode de secours : taux hors ligne (en cas de problème réseau)
     */
    private void chargerTauxHorsLigne() {
        tauxDeChange.clear();
        tauxDeChange.put("USD", 1.0);
        tauxDeChange.put("EUR", 0.92);
        tauxDeChange.put("GBP", 0.79);
        tauxDeChange.put("JPY", 149.50);
        tauxDeChange.put("CHF", 0.88);
        tauxDeChange.put("CAD", 1.36);
        tauxDeChange.put("AUD", 1.52);
        tauxDeChange.put("CNY", 7.24);
        tauxDeChange.put("INR", 83.12);
        tauxDeChange.put("BRL", 4.97);
        tauxDeChange.put("ZAR", 18.65);
        tauxDeChange.put("XAF", 605.0);
        tauxDeChange.put("XOF", 605.0);
        tauxDeChange.put("NGN", 1505.0);
        tauxDeChange.put("KES", 129.0);
        tauxDeChange.put("MAD", 10.12);
        tauxDeChange.put("EGP", 48.75);
        tauxDeChange.put("AED", 3.67);
        tauxDeChange.put("SAR", 3.75);
        tauxDeChange.put("TRY", 34.15);
    }

    /**
     * Méthode pour extraire le code de devise (ex: "USD - Dollar Américain" → "USD")
     */
    private String extraireCodeDevise(String deviseAffichage) {
        // Extraire les 3 premiers caractères (le code de la devise)
        return deviseAffichage.substring(0, 3);
    }

    /**
     * Méthode principale pour convertir les devises
     */
    private void convertirDevise() {
        // Récupérer le montant saisi
        String montantTexte = editTextMontant.getText().toString();

        // Vérifier si le champ n'est pas vide
        if (montantTexte.isEmpty()) {
            Toast.makeText(this, "Veuillez entrer un montant", Toast.LENGTH_SHORT).show();
            return;
        }

        // Vérifier si les taux sont chargés
        if (tauxDeChange.isEmpty()) {
            Toast.makeText(this, "Taux de change non disponibles", Toast.LENGTH_SHORT).show();
            return;
        }

        // Convertir le texte en nombre décimal
        double montant = Double.parseDouble(montantTexte);

        // Récupérer les devises sélectionnées (avec nom complet)
        String deviseSourceAffichage = spinnerDeviseSource.getSelectedItem().toString();
        String deviseCibleAffichage = spinnerDeviseCible.getSelectedItem().toString();

        // Extraire uniquement les codes (ex: "USD" depuis "USD - Dollar Américain")
        String codeDeviseSource = extraireCodeDevise(deviseSourceAffichage);
        String codeDeviseCible = extraireCodeDevise(deviseCibleAffichage);

        // Récupérer les taux de change correspondants
        double tauxSource = tauxDeChange.get(codeDeviseSource);
        double tauxCible = tauxDeChange.get(codeDeviseCible);

        // Formule de conversion :
        // 1. Convertir le montant source en USD : montant / tauxSource
        // 2. Convertir les USD en devise cible : résultat * tauxCible
        double montantEnUSD = montant / tauxSource;
        double resultat = montantEnUSD * tauxCible;

        // Afficher le résultat formaté avec le nom complet
        String resultatFormate = String.format("%.2f %s\n= %.2f %s",
                montant, codeDeviseSource, resultat, codeDeviseCible);

        textViewResultat.setText(resultatFormate);
    }

    @Override
    protected void onDestroy() {
        super.onDestroy();
        // Arrêter le service d'exécution pour éviter les fuites mémoire
        if (executorService != null) {
            executorService.shutdown();
        }
    }
}