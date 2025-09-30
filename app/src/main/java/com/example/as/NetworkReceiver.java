package com.example.as;


import android.content.BroadcastReceiver;
import android.content.Context;
import android.content.Intent;
import android.net.ConnectivityManager;
import android.net.NetworkInfo;
import android.widget.Toast;

public class NetworkReceiver extends BroadcastReceiver {

    @Override
    public void onReceive(Context context, Intent intent) {
        ConnectivityManager cm = (ConnectivityManager) context.getSystemService(Context.CONNECTIVITY_SERVICE);
        NetworkInfo activeNetwork = cm.getActiveNetworkInfo();

        MainActivity.isConnected = activeNetwork != null && activeNetwork.isConnectedOrConnecting();

        if (MainActivity.isConnected) {
            Toast.makeText(context, "Conexión restaurada", Toast.LENGTH_SHORT).show();
        } else {
            Toast.makeText(context, "Sin conexión: descargas bloqueadas", Toast.LENGTH_SHORT).show();
        }
    }
}

