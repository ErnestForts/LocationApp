package com.example.locationapp;

import android.Manifest;
import android.content.SharedPreferences;
import android.content.pm.PackageManager;
import android.location.Location;
import android.location.LocationListener;
import android.location.LocationManager;
import android.os.AsyncTask;
import android.os.Bundle;
import android.os.Handler;
import android.widget.Button;
import android.widget.TextView;
import androidx.appcompat.app.AppCompatActivity;
import androidx.core.app.ActivityCompat;
import org.json.JSONObject;
import java.io.BufferedInputStream;
import java.io.BufferedReader;
import java.io.InputStream;
import java.io.InputStreamReader;
import java.net.HttpURLConnection;
import java.net.URL;
import java.text.SimpleDateFormat;
import java.util.Date;
import java.util.Locale;

public class MainActivity extends AppCompatActivity implements LocationListener {

    private LocationManager locationManager;
    private TextView locationText, lastUpdateText, astronautsText;
    private SharedPreferences prefs;
    private Handler handler = new Handler();
    private Runnable fetchDataRunnable;

    @Override
    protected void onCreate(Bundle savedInstanceState) {
        super.onCreate(savedInstanceState);
        setContentView(R.layout.activity_main);

        locationText = findViewById(R.id.locationText);
        lastUpdateText = findViewById(R.id.lastUpdateText);
        astronautsText = findViewById(R.id.astronautsText);
        Button refreshButton = findViewById(R.id.refreshButton);

        prefs = getSharedPreferences("appPrefs", MODE_PRIVATE);
        locationManager = (LocationManager) getSystemService(LOCATION_SERVICE);

        refreshButton.setOnClickListener(v -> updateLocation());

        if (ActivityCompat.checkSelfPermission(this, Manifest.permission.ACCESS_FINE_LOCATION) != PackageManager.PERMISSION_GRANTED) {
            ActivityCompat.requestPermissions(this,
                    new String[]{Manifest.permission.ACCESS_FINE_LOCATION},
                    100);
        } else {
            updateLocation();
        }

        String lastTime = prefs.getString("lastUpdate", "Cap");
        lastUpdateText.setText("Última actualització: " + lastTime);


        fetchDataRunnable = new Runnable() {
            @Override
            public void run() {
                new FetchAstronautsTask().execute();
                handler.postDelayed(this, 600000); // 10 mins
            }
        };
        handler.post(fetchDataRunnable);
    }

    private void updateLocation() {
        if (ActivityCompat.checkSelfPermission(this, Manifest.permission.ACCESS_FINE_LOCATION) == PackageManager.PERMISSION_GRANTED)
            locationManager.requestSingleUpdate(LocationManager.GPS_PROVIDER, this, null);
    }

    @Override
    public void onLocationChanged(Location location) {
        if (location != null) {
            locationText.setText("Lat: " + location.getLatitude() + "  Lon: " + location.getLongitude());
            String now = new SimpleDateFormat("dd/MM/yyyy HH:mm:ss", Locale.getDefault()).format(new Date());
            lastUpdateText.setText("Última actualització: " + now);
            prefs.edit().putString("lastUpdate", now).apply();
        }
    }

    @Override public void onStatusChanged(String provider, int status, Bundle extras) {}
    @Override public void onProviderEnabled(String provider) {}
    @Override public void onProviderDisabled(String provider) {}

    @Override
    public void onRequestPermissionsResult(int requestCode, String[] permissions, int[] grantResults) {
        if(requestCode == 100 && grantResults.length > 0 && grantResults[0] == PackageManager.PERMISSION_GRANTED){
            updateLocation();
        }
        else{
            locationText.setText("Permís de localització denegat");
        }
    }

    private class FetchAstronautsTask extends AsyncTask<Void, Void, String> {
        @Override
        protected String doInBackground(Void... voids) {
            try {
                URL url = new URL("http://api.open-notify.org/astros.json");
                HttpURLConnection conn = (HttpURLConnection) url.openConnection();
                InputStream in = new BufferedInputStream(conn.getInputStream());
                BufferedReader reader = new BufferedReader(new InputStreamReader(in));
                StringBuilder sb = new StringBuilder();
                String line;
                while((line = reader.readLine()) != null) sb.append(line);
                JSONObject json = new JSONObject(sb.toString());
                int number = json.getInt("number");
                return "Astronautes a l'espai: " + number;
            } catch (Exception e) {
                return "Error al obtenir dades";
            }
        }
        @Override
        protected void onPostExecute(String result) {
            astronautsText.setText(result);
        }
    }

    @Override
    protected void onDestroy() {
        super.onDestroy();
        handler.removeCallbacks(fetchDataRunnable);
    }
}
