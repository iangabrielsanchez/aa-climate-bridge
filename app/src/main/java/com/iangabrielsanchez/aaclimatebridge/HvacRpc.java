package com.iangabrielsanchez.aaclimatebridge;

import android.os.IBinder;
import android.os.Parcel;
import android.os.ServiceManager;
import android.util.Log;

/** Minimal access to the vendor RPC binder (RpcService) used by the GKUI head unit. */
final class HvacRpc {
    static final String TAG = "ClimBridge";
    private static final String SERVICE = "RpcService";
    private static final String DESC = "com.neusoft.alfus.os.IRpcService";
    private static final int TX_SEND = 5, TX_GET = 6;
    private static final int OP_GET = 1881, OP_SET = 1886;

    static IBinder binder() { return ServiceManager.getService(SERVICE); }

    static boolean send(int subcode, int value) {
        IBinder svc = binder();
        if (svc == null) return false;
        byte[] req = new byte[20];
        req[0] = (byte) subcode;
        req[1] = (byte) value;
        Parcel p = Parcel.obtain(), r = Parcel.obtain();
        try {
            p.writeInterfaceToken(DESC);
            p.writeInt(0);
            p.writeInt(OP_SET);
            p.writeByteArray(req);
            svc.transact(TX_SEND, p, r, 0);
            r.readException();
            return true;
        } catch (Throwable e) {
            Log.w(TAG, "send 1886/" + subcode + " failed", e);
            return false;
        } finally { p.recycle(); r.recycle(); }
    }

    /** Read one 25-byte snapshot group via getMessage(1881). */
    static byte[] snapshot(int group) {
        IBinder svc = binder();
        if (svc == null) return null;
        byte[] req = new byte[25];
        req[0] = (byte) group;
        Parcel p = Parcel.obtain(), r = Parcel.obtain();
        try {
            p.writeInterfaceToken(DESC);
            p.writeInt(0);
            p.writeInt(OP_GET);
            p.writeByteArray(req);
            svc.transact(TX_GET, p, r, 0);
            r.readException();
            return r.createByteArray();
        } catch (Throwable e) {
            return null;
        } finally { p.recycle(); r.recycle(); }
    }

    private HvacRpc() {}
}
