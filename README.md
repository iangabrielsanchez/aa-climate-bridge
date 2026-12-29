# aa-climate-bridge

Small companion app for a head unit that runs a forked Open Headunit. It hands the
car's climate state to Open Headunit over a binder interface, so the Android Auto
vehicle hardware / climate stuff has something to read and write.

It is a POC and it is generic by design: no car app code here, only the bridge.
On the Geely Okavango GKUI unit the numbers come from the vendor RPC binder
(`RpcService`, opcode 1886 to set, 1881 to read).

## Layout

- `app/src/main/aidl/com/andrerinas/openheadunit/climate/IClimateBridge.aidl` - the
  service side: capabilities, listener registration, setters.
- `.../IClimateListener.aidl` - state push from the bridge back to Open Headunit.
- `app/src/main/java/com/iangabrielsanchez/aaclimatebridge/ClimateBridgeService.java` -
  the service that implements the bridge.
- `.../HvacRpc.java` - tiny helper for the RpcService binder calls.

Service action: `com.iangabrielsanchez.aaclimatebridge.CLIMATE_BRIDGE`

## State of the POC

Reads RPC 1881 group 17 (fan, airflow, left/right temp) and pushes arrays for two
zones, driver and passenger. Setters write 1886 subcodes: 12/13 temp, 6 fan, 9 airflow.
AC on/off and defrost are stubs, subcodes not confirmed yet.

No build file yet - the AIDL stubs still have to be generated and the javac-only
setup from the other app has not been ported.

Related: https://github.com/iangabrielsanchez/open-headunit/tree/poc/vehicle-climate-bridge
