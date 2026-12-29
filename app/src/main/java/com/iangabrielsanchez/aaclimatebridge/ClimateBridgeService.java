package com.iangabrielsanchez.aaclimatebridge;

import android.app.Service;
import android.content.Intent;
import android.os.Handler;
import android.os.IBinder;
import android.os.Looper;
import android.os.RemoteCallbackList;
import android.util.Log;

import com.andrerinas.openheadunit.climate.IClimateBridge;
import com.andrerinas.openheadunit.climate.IClimateListener;

/**
 * POC bridge service: reads the GKUI AC snapshot (RPC 1881 group 17) and writes through
 * 1886 subcodes (fan 6, airflow 9, left/right temp 12/13, rear power 17).
 * Zones: 0 = driver (left temp), 1 = passenger (right temp).
 */
public class ClimateBridgeService extends Service {
    private static final String TAG = "ClimBridge";
    private static final int CAPS = 1 | 2 | 4; // temperature, fan, airflow (POC)

    private final RemoteCallbackList<IClimateListener> listeners =
            new RemoteCallbackList<IClimateListener>();
    private final Handler handler = new Handler(Looper.getMainLooper());
    private boolean pushing = false;

    private final Runnable poll = new Runnable() {
        @Override public void run() {
            pushState();
            if (pushing) handler.postDelayed(this, 1000);
        }
    };

    private final IClimateBridge.Stub binder = new IClimateBridge.Stub() {
        @Override public int getCapabilities() { return CAPS; }

        @Override public void registerListener(IClimateListener l) {
            if (l != null) listeners.register(l);
            if (!pushing) { pushing = true; handler.post(poll); }
        }

        @Override public void unregisterListener(IClimateListener l) {
            listeners.unregister(l);
            if (listeners.getRegisteredCallbackCount() == 0) {
                pushing = false;
                handler.removeCallbacks(poll);
            }
        }

        @Override public void requestState() { pushState(); }

        @Override public void setTemperature(int zone, int tempCenti) {
            int step = (int) Math.round((tempCenti / 100.0 - 17.5) * 2) + 1;
            if (step < 1) step = 1;
            if (step > 29) step = 29;
            HvacRpc.send(zone == 0 ? 12 : 13, step);
        }

        @Override public void setFanSpeed(int zone, int level) {
            HvacRpc.send(6, Math.max(0, Math.min(8, level)));
        }

        @Override public void setAirflow(int zone, int mode) {
            HvacRpc.send(9, Math.max(0, Math.min(6, mode)));
        }

        @Override public void setAcOn(boolean on) { /* TODO: pick the right subcode (5?) */ }

        @Override public void setDefrost(int which, boolean on) { /* TODO: 15 front / 16 rear? */ }
    };

    @Override public IBinder onBind(Intent intent) { return binder; }

    private void pushState() {
        byte[] g17 = HvacRpc.snapshot(17);
        if (g17 == null || g17.length < 21) return;
        int fan = g17[13] & 0xFF;
        int airflow = g17[16] & 0xFF;
        int leftStep = g17[19] & 0xFF;
        int rightStep = g17[20] & 0xFF;
        int[] tempCenti = { stepToCenti(leftStep), stepToCenti(rightStep) };
        int[] fanLevels = { fan, fan };
        int[] airflows = { airflow, airflow };
        int n = listeners.beginBroadcast();
        for (int i = 0; i < n; i++) {
            try {
                listeners.getBroadcastItem(i).onClimateState(tempCenti, fanLevels, airflows, 0, 0, 0);
            } catch (Throwable e) { Log.w(TAG, "push failed", e); }
        }
        listeners.finishBroadcast();
    }

    private static int stepToCenti(int step) {
        if (step < 1 || step > 29) return -1;
        return (int) Math.round((17.5 + (step - 1) * 0.5) * 100);
    }
}
